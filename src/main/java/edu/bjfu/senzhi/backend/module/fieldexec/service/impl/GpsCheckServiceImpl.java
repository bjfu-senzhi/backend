package edu.bjfu.senzhi.backend.module.fieldexec.service.impl;

import edu.bjfu.senzhi.backend.common.api.PageQuery;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.common.util.GeoUtil;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.GpsCheckRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.entity.GpsCheckLog;
import edu.bjfu.senzhi.backend.module.fieldexec.enums.GpsCheckResult;
import edu.bjfu.senzhi.backend.module.fieldexec.enums.LocationSource;
import edu.bjfu.senzhi.backend.module.fieldexec.mapper.GpsCheckLogMapper;
import edu.bjfu.senzhi.backend.module.fieldexec.service.GpsCheckService;
import edu.bjfu.senzhi.backend.module.fieldexec.vo.GpsCheckVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * GPS 到达核验服务实现。
 *
 * <p>业务红线（任务书）：
 * 1. 坐标统一 WGS84 十进制度，6 位小数；精度不足不判到达。
 * 2. 原始实测值与人工修正值分别保存，互不覆盖。
 * 3. 人工补位/地图选点/手工输入/测试模拟一律 is_gps_actual=0，
 *    且不得仅凭修正值自动判定到达，核验结果置为 EXCEPTION 待管理者处理。
 * 4. 只有 GPS_SYSTEM 且未补位、精度达标、距离在半径内，才判 ARRIVED。</p>
 */
@Service
public class GpsCheckServiceImpl implements GpsCheckService {

    /** 到达半径允许范围（米）。 */
    private static final BigDecimal MIN_RADIUS = new BigDecimal("30");
    private static final BigDecimal MAX_RADIUS = new BigDecimal("300");
    /** 默认精度上限（米），超过视为精度不足。可由任务配置覆盖，此处取保守值。 */
    private static final BigDecimal DEFAULT_MAX_ACCURACY = new BigDecimal("100");

    private final GpsCheckLogMapper mapper;

    public GpsCheckServiceImpl(GpsCheckLogMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GpsCheckVO check(GpsCheckRequest request, Long executorId) {
        if (request == null || request.getTaskId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "taskId 不能为空");
        }

        String coordinateSystem = request.getCoordinateSystem() == null || request.getCoordinateSystem().trim().isEmpty()
                ? "WGS84" : request.getCoordinateSystem().trim();
        if (!"WGS84".equalsIgnoreCase(coordinateSystem)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "坐标系必须为 WGS84，当前为：" + coordinateSystem);
        }

        LocationSource source = LocationSource.fromCode(request.getSource());
        if (source == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "位置来源不合法：" + request.getSource());
        }

        boolean manualOverride = Boolean.TRUE.equals(request.getManualOverride());
        if (manualOverride && (request.getOverrideReason() == null || request.getOverrideReason().trim().isEmpty())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "人工补位必须填写补位原因");
        }

        // 原始实测坐标：正常上报必填；补位时允许缺省（但修正值必填）
        BigDecimal measureLng = scale6(request.getLng());
        BigDecimal measureLat = scale6(request.getLat());
        if (!manualOverride && (measureLng == null || measureLat == null)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "经纬度不能为空");
        }
        if (measureLng != null && measureLat != null
                && !GeoUtil.isValidCoordinate(measureLat.doubleValue(), measureLng.doubleValue())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "经纬度超出合法范围（纬度-90~90，经度-180~180）");
        }

        // 人工补位：修正值必填且合法
        BigDecimal correctedLng = scale6(request.getCorrectedLng());
        BigDecimal correctedLat = scale6(request.getCorrectedLat());
        if (manualOverride && (correctedLng == null || correctedLat == null)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "人工补位必须填写修正后经纬度");
        }
        if (correctedLng != null && correctedLat != null
                && !GeoUtil.isValidCoordinate(correctedLat.doubleValue(), correctedLng.doubleValue())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "修正后经纬度超出合法范围");
        }

        // 精度检查
        BigDecimal accuracy = request.getAccuracyMeters();
        boolean lowAccuracy = accuracy != null && accuracy.compareTo(DEFAULT_MAX_ACCURACY) > 0;

        // 距离与半径
        BigDecimal radius = request.getRadiusMeters();
        if (radius != null && (radius.compareTo(MIN_RADIUS) < 0 || radius.compareTo(MAX_RADIUS) > 0)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "到达半径须在 30~300 米之间");
        }
        if (radius == null) {
            radius = new BigDecimal("100");
        }

        // 计算距离：用服务端认定的坐标（补位取修正值，否则取实测值）与计划点坐标
        BigDecimal distance = null;
        boolean inRange = false;
        BigDecimal siteLng = scale6(request.getSiteLng());
        BigDecimal siteLat = scale6(request.getSiteLat());
        if (siteLng != null && siteLat != null) {
            BigDecimal useLng = manualOverride ? correctedLng : measureLng;
            BigDecimal useLat = manualOverride ? correctedLat : measureLat;
            if (useLng != null && useLat != null) {
                double meters = GeoUtil.distanceMeters(
                        useLat.doubleValue(), useLng.doubleValue(),
                        siteLat.doubleValue(), siteLng.doubleValue());
                distance = BigDecimal.valueOf(meters).setScale(2, RoundingMode.HALF_UP);
                inRange = distance.compareTo(radius) <= 0;
            }
        }

        // 判定结果：核心红线——非 GPS 实测来源 / 人工补位 / 精度不足，一律不自动判 ARRIVED
        GpsCheckResult result;
        boolean gpsActual = source.isGpsSource() && !manualOverride;
        if (manualOverride) {
            result = GpsCheckResult.EXCEPTION;
            inRange = false;   // 补位不得仅凭修正值自动判到达
        } else if (!gpsActual) {
            result = GpsCheckResult.EXCEPTION;
            inRange = false;   // 地图选点/手工输入/模拟不得冒充 GPS 实测到达
        } else if (lowAccuracy) {
            result = GpsCheckResult.LOW_ACCURACY;
            inRange = false;
        } else if (distance == null) {
            result = GpsCheckResult.PENDING;
        } else {
            result = inRange ? GpsCheckResult.ARRIVED : GpsCheckResult.NOT_ARRIVED;
        }

        GpsCheckLog log = new GpsCheckLog();
        log.setTaskId(request.getTaskId());
        log.setSiteId(request.getSiteId());
        log.setExecutorId(executorId);
        log.setUnitId(request.getUnitId());
        log.setMeasureLng(measureLng);
        log.setMeasureLat(measureLat);
        log.setAccuracyMeters(accuracy);
        log.setLocateTime(request.getLocateTime() == null ? LocalDateTime.now() : request.getLocateTime());
        log.setCoordinateSystem(coordinateSystem);
        log.setSource(source.getCode());
        log.setIsGpsActual(gpsActual ? 1 : 0);
        log.setCorrectedLng(correctedLng);
        log.setCorrectedLat(correctedLat);
        log.setIsManualOverride(manualOverride ? 1 : 0);
        log.setOverrideReason(request.getOverrideReason());
        log.setRadiusMeters(radius);
        log.setDistanceMeters(distance);
        log.setInRange(inRange ? 1 : 0);
        log.setCheckResult(result.getCode());
        log.setExceptionStatus(
                (result == GpsCheckResult.EXCEPTION || result == GpsCheckResult.LOW_ACCURACY)
                        ? "PENDING" : "NONE");
        mapper.insert(log);

        return toVO(log);
    }

    @Override
    public PageResult<GpsCheckVO> page(PageQuery query, Long taskId, String checkResult,
                                       Long executorId, Long unitId, boolean admin) {
        long total = mapper.countPage(taskId, checkResult, executorId, unitId, admin);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0L, query.getSafePage(), query.getSafePageSize());
        }
        int page = query.resolveValidPage(total);
        query.setPage(page);
        List<GpsCheckLog> rows = mapper.selectPage(query, taskId, checkResult, executorId, unitId, admin);
        List<GpsCheckVO> records = new ArrayList<>(rows.size());
        for (GpsCheckLog row : rows) {
            records.add(toVO(row));
        }
        return PageResult.of(records, total, page, query.getSafePageSize());
    }

    @Override
    public GpsCheckVO detail(Long id, Long unitId, boolean admin) {
        GpsCheckLog log = mapper.selectById(id);
        if (log == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "核验记录不存在");
        }
        if (!admin && unitId != null && !unitId.equals(log.getUnitId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权查看其他单位的核验记录");
        }
        return toVO(log);
    }

    /** 统一保留 6 位小数（不使用 GeoUtil.normalizeScale，因其实现有缺陷返回 null）。 */
    private BigDecimal scale6(BigDecimal value) {
        return value == null ? null : value.setScale(6, RoundingMode.HALF_UP);
    }

    private GpsCheckVO toVO(GpsCheckLog log) {
        GpsCheckVO vo = new GpsCheckVO();
        vo.setId(log.getId());
        vo.setTaskId(log.getTaskId());
        vo.setSiteId(log.getSiteId());
        vo.setCheckResult(log.getCheckResult());
        GpsCheckResult result = GpsCheckResult.fromCode(log.getCheckResult());
        vo.setCheckResultName(result == null ? log.getCheckResult() : result.getDisplayName());
        vo.setInRange(Integer.valueOf(1).equals(log.getInRange()));
        vo.setDistanceMeters(log.getDistanceMeters());
        vo.setRadiusMeters(log.getRadiusMeters());
        vo.setGpsActual(Integer.valueOf(1).equals(log.getIsGpsActual()));
        vo.setManualOverride(Integer.valueOf(1).equals(log.getIsManualOverride()));
        vo.setSource(log.getSource());
        LocationSource source = LocationSource.fromCode(log.getSource());
        vo.setSourceName(source == null ? log.getSource() : source.getDisplayName());
        // 展示坐标：补位取修正值，否则取原始实测值
        boolean manual = Integer.valueOf(1).equals(log.getIsManualOverride());
        vo.setLng(manual ? log.getCorrectedLng() : log.getMeasureLng());
        vo.setLat(manual ? log.getCorrectedLat() : log.getMeasureLat());
        vo.setCoordinateSystem(log.getCoordinateSystem());
        vo.setLocateTime(log.getLocateTime());
        return vo;
    }
}
