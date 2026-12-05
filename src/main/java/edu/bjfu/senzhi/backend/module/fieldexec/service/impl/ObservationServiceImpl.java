package edu.bjfu.senzhi.backend.module.fieldexec.service.impl;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.ObservationCreateRequest;
import edu.bjfu.senzhi.backend.module.fieldexec.dto.ObservationQuery;
import edu.bjfu.senzhi.backend.module.fieldexec.entity.FieldObservation;
import edu.bjfu.senzhi.backend.module.fieldexec.enums.LocationSource;
import edu.bjfu.senzhi.backend.module.fieldexec.enums.ObservationStatus;
import edu.bjfu.senzhi.backend.module.fieldexec.mapper.FieldObservationMapper;
import edu.bjfu.senzhi.backend.module.fieldexec.service.ObservationService;
import edu.bjfu.senzhi.backend.module.fieldexec.vo.ObservationVO;
import edu.bjfu.senzhi.backend.module.sample.dto.SampleWriteCommand;
import edu.bjfu.senzhi.backend.module.sample.service.SampleWriteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 现场观察采集服务实现。
 *
 * <p>媒体样本通过 M4 {@link SampleWriteService} 写入，避免跨模块直接注入 M4 Mapper；
 * 一份媒体只对应一条样本，由 M4 保证幂等。</p>
 */
@Service
public class ObservationServiceImpl implements ObservationService {

    private static final Logger log = LoggerFactory.getLogger(ObservationServiceImpl.class);

    private final FieldObservationMapper mapper;
    private final SampleWriteService sampleWriteService;

    public ObservationServiceImpl(FieldObservationMapper mapper, SampleWriteService sampleWriteService) {
        this.mapper = mapper;
        this.sampleWriteService = sampleWriteService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(ObservationCreateRequest request, Long executorId) {
        if (request == null || request.getTaskId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "taskId 不能为空");
        }
        if (request.getObserveAt() == null) {
            request.setObserveAt(LocalDateTime.now());
        }
        if (request.getSource() != null && LocationSource.fromCode(request.getSource()) == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "位置来源不合法：" + request.getSource());
        }
        if (request.getSource() == null) {
            request.setSource(LocationSource.GPS_SYSTEM.getCode());
        }
        if (request.getPhotoCount() != null && request.getPhotoCount() > 20) {
            throw new BizException(ErrorCode.BAD_REQUEST, "照片数量不能超过 20 张");
        }

        // 媒体样本：经 M4 公共 Service 入库，收集样本ID（防重复计数）
        List<Long> sampleIds = new ArrayList<>();
        if (request.getMediaFiles() != null) {
            for (ObservationCreateRequest.MediaFileCommand file : request.getMediaFiles()) {
                if (file == null || file.getFileId() == null) {
                    continue;
                }
                SampleWriteCommand cmd = new SampleWriteCommand();
                cmd.setFileId(file.getFileId());
                cmd.setSampleType(file.getSampleType());
                cmd.setSourceType("OBSERVATION");
                cmd.setSpeciesId(request.getSpeciesId());
                cmd.setObservationId(request.getId());
                cmd.setObserverId(executorId);
                cmd.setCollectedAt(file.getCollectedAt() == null ? request.getObserveAt() : file.getCollectedAt());
                cmd.setRemark(file.getRemark());
                cmd.setOperatorId(executorId);
                Long sampleId = sampleWriteService.saveFromObservation(cmd);
                if (sampleId != null) {
                    sampleIds.add(sampleId);
                }
            }
        }

        boolean submit = Boolean.TRUE.equals(request.getSubmit());
        FieldObservation entity = request.getId() == null ? new FieldObservation() : mapper.selectById(request.getId());
        if (request.getId() != null && entity == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "观察记录不存在");
        }

        entity.setTaskId(request.getTaskId());
        entity.setTaskSnapshotVer(request.getTaskSnapshotVer());
        entity.setZoneId(request.getZoneId());
        entity.setSiteId(request.getSiteId());
        entity.setGpsCheckId(request.getGpsCheckId());
        entity.setUnitId(request.getUnitId());
        entity.setObserveAt(request.getObserveAt());
        entity.setHabitat(request.getHabitat());
        entity.setQuantity(request.getQuantity());
        entity.setBehaviorDesc(request.getBehaviorDesc());
        entity.setTentativeSpecies(request.getTentativeSpecies());
        entity.setSpeciesId(request.getSpeciesId());
        entity.setIdentifyStatus(request.getSpeciesId() == null ? "PENDING" : "IDENTIFIED");
        entity.setLng(scale6(request.getLng()));
        entity.setLat(scale6(request.getLat()));
        entity.setSource(request.getSource());
        entity.setPhotoCount(request.getPhotoCount() == null ? 0 : request.getPhotoCount());
        entity.setAudioCount(request.getAudioCount() == null ? 0 : request.getAudioCount());
        entity.setRemark(request.getRemark());
        if (!sampleIds.isEmpty()) {
            String ids = join(sampleIds);
            entity.setMediaSampleIds(entity.getMediaSampleIds() == null || entity.getMediaSampleIds().isEmpty()
                    ? ids : entity.getMediaSampleIds() + "," + ids);
        }
        // 状态流转：提交后才进入 SUBMITTED；编辑需补正的记录重新提交
        if (submit) {
            entity.setStatus(ObservationStatus.SUBMITTED.getCode());
        } else if (entity.getStatus() == null) {
            entity.setStatus(ObservationStatus.DRAFT.getCode());
        }

        if (request.getId() == null) {
            entity.setExecutorId(executorId);
            mapper.insert(entity);
        } else {
            mapper.update(entity);
        }
        return entity.getId();
    }

    @Override
    public PageResult<ObservationVO> page(ObservationQuery query, Long unitId, boolean admin) {
        long total = mapper.countPage(query, unitId, admin);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0L, query.getSafePage(), query.getSafePageSize());
        }
        int page = query.resolveValidPage(total);
        query.setPage(page);
        List<FieldObservation> rows = mapper.selectPage(query, unitId, admin);
        List<ObservationVO> records = new ArrayList<>(rows.size());
        for (FieldObservation row : rows) {
            records.add(toVO(row));
        }
        return PageResult.of(records, total, page, query.getSafePageSize());
    }

    @Override
    public ObservationVO detail(Long id, Long unitId, boolean admin) {
        FieldObservation entity = mapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "观察记录不存在");
        }
        if (!admin && unitId != null && !unitId.equals(entity.getUnitId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权查看其他单位的观察记录");
        }
        return toVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, Long executorId, boolean admin) {
        FieldObservation entity = mapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "观察记录不存在");
        }
        if (!admin && !executorId.equals(entity.getExecutorId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权删除他人的观察记录");
        }
        mapper.markDeleted(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchDeleteResult batchDelete(List<Long> ids, Long executorId, boolean admin) {
        BatchDeleteResult result = new BatchDeleteResult();
        if (ids == null) {
            return result;
        }
        for (Long id : ids) {
            try {
                if (id == null) {
                    result.addFailure(null, null, "记录ID为空");
                    continue;
                }
                FieldObservation entity = mapper.selectById(id);
                if (entity == null) {
                    result.addFailure(id, null, "记录不存在或已删除");
                } else if (!admin && !executorId.equals(entity.getExecutorId())) {
                    result.addFailure(id, "观察#" + id, "无权删除他人的记录");
                } else if (mapper.markDeleted(id) > 0) {
                    result.addSuccess();
                } else {
                    result.addFailure(id, "观察#" + id, "删除失败");
                }
            } catch (Exception e) {
                log.warn("批量删除观察记录 {} 失败：{}", id, e.getMessage());
                result.addFailure(id, "观察#" + id, e.getMessage() == null ? "删除失败" : e.getMessage());
            }
        }
        return result;
    }

    private BigDecimal scale6(BigDecimal value) {
        return value == null ? null : value.setScale(6, RoundingMode.HALF_UP);
    }

    private String join(List<Long> ids) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(ids.get(i));
        }
        return sb.toString();
    }

    private ObservationVO toVO(FieldObservation e) {
        ObservationVO vo = new ObservationVO();
        vo.setId(e.getId());
        vo.setTaskId(e.getTaskId());
        vo.setTaskSnapshotVer(e.getTaskSnapshotVer());
        vo.setZoneId(e.getZoneId());
        vo.setSiteId(e.getSiteId());
        vo.setGpsCheckId(e.getGpsCheckId());
        vo.setExecutorId(e.getExecutorId());
        vo.setObserveAt(e.getObserveAt());
        vo.setHabitat(e.getHabitat());
        vo.setQuantity(e.getQuantity());
        vo.setBehaviorDesc(e.getBehaviorDesc());
        vo.setTentativeSpecies(e.getTentativeSpecies());
        vo.setSpeciesId(e.getSpeciesId());
        vo.setIdentifyStatus(e.getIdentifyStatus());
        vo.setLng(e.getLng());
        vo.setLat(e.getLat());
        vo.setSource(e.getSource());
        vo.setMediaSampleIds(parseIds(e.getMediaSampleIds()));
        vo.setPhotoCount(e.getPhotoCount());
        vo.setAudioCount(e.getAudioCount());
        vo.setStatus(e.getStatus());
        ObservationStatus status = ObservationStatus.fromCode(e.getStatus());
        vo.setStatusName(status == null ? e.getStatus() : status.getDisplayName());
        vo.setRemark(e.getRemark());
        vo.setCreatedAt(e.getCreatedAt());
        return vo;
    }

    private List<Long> parseIds(String csv) {
        if (csv == null || csv.trim().isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = new ArrayList<>();
        for (String part : csv.split(",")) {
            try {
                ids.add(Long.valueOf(part.trim()));
            } catch (NumberFormatException ignored) {
                // 忽略脏数据
            }
        }
        return ids;
    }
}
