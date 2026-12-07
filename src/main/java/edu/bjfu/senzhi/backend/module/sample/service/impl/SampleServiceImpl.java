package edu.bjfu.senzhi.backend.module.sample.service.impl;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.identify.dto.IdentifyTaskSnapshot;
import edu.bjfu.senzhi.backend.module.identify.enums.IdentifyStatus;
import edu.bjfu.senzhi.backend.module.identify.enums.IdentifyType;
import edu.bjfu.senzhi.backend.module.identify.service.IdentifyTaskLookupService;
import edu.bjfu.senzhi.backend.module.sample.dto.SampleCreateRequest;
import edu.bjfu.senzhi.backend.module.sample.dto.SampleQuery;
import edu.bjfu.senzhi.backend.module.sample.dto.SampleWriteCommand;
import edu.bjfu.senzhi.backend.module.sample.entity.SpeciesSample;
import edu.bjfu.senzhi.backend.module.sample.enums.SampleSource;
import edu.bjfu.senzhi.backend.module.sample.enums.SampleType;
import edu.bjfu.senzhi.backend.module.sample.mapper.SpeciesSampleMapper;
import edu.bjfu.senzhi.backend.module.sample.service.SampleService;
import edu.bjfu.senzhi.backend.module.sample.service.SampleWriteService;
import edu.bjfu.senzhi.backend.module.sample.vo.SampleStatsVO;
import edu.bjfu.senzhi.backend.module.sample.vo.SampleVO;
import edu.bjfu.senzhi.backend.module.sample.vo.SpeciesSampleStatVO;
import edu.bjfu.senzhi.backend.module.species.service.SpeciesReadService;
import edu.bjfu.senzhi.backend.module.species.vo.SpeciesBriefVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 样本中心服务实现。
 *
 * <p>一个文件只对应一条样本：<b>UNIQUE(file_id)</b> 是最终兜底，
 * 业务上先按 file_id 查询实现幂等，并发冲突时捕获 DuplicateKeyException 回查。</p>
 */
@Service
public class SampleServiceImpl implements SampleService, SampleWriteService {

    private static final Logger log = LoggerFactory.getLogger(SampleServiceImpl.class);

    private final SpeciesSampleMapper sampleMapper;

    private final IdentifyTaskLookupService identifyTaskLookup;

    private final SpeciesReadService speciesReadService;

    public SampleServiceImpl(SpeciesSampleMapper sampleMapper,
                             IdentifyTaskLookupService identifyTaskLookup,
                             SpeciesReadService speciesReadService) {
        this.sampleMapper = sampleMapper;
        this.identifyTaskLookup = identifyTaskLookup;
        this.speciesReadService = speciesReadService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(SampleCreateRequest request, Long userId) {
        SampleType type = SampleType.fromCode(request.getSampleType());
        if (type == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不支持的样本介质类型：" + request.getSampleType());
        }
        SampleSource source = SampleSource.fromCode(request.getSourceType());
        if (request.getSourceType() != null && source == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不支持的样本来源类型：" + request.getSourceType());
        }
        if (source == SampleSource.IDENTIFY && request.getIdentifyTaskId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "识别转存样本必须携带 identifyTaskId");
        }
        if (source == SampleSource.OBSERVATION && request.getObservationId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "观察转存样本必须携带 observationId");
        }
        if (request.getIdentifyTaskId() != null) {
            checkIdentifyTask(request, type, userId);
        }

        SpeciesSample existed = sampleMapper.selectByFileId(request.getFileId());
        if (existed != null) {
            return reuseExistingSample(existed, request);
        }

        SpeciesSample sample = new SpeciesSample();
        sample.setFileId(request.getFileId());
        sample.setSpeciesId(request.getSpeciesId());
        sample.setSampleType(type.getCode());
        sample.setSourceType(source == null ? SampleSource.UPLOAD.getCode() : source.getCode());
        sample.setIdentifyTaskId(request.getIdentifyTaskId());
        sample.setObservationId(request.getObservationId());
        sample.setObserverId(request.getObserverId() == null ? userId : request.getObserverId());
        sample.setCollectedAt(request.getCollectedAt() == null ? LocalDateTime.now() : request.getCollectedAt());
        sample.setRemark(request.getRemark());
        sample.setCreatedBy(userId);
        try {
            sampleMapper.insert(sample);
        } catch (DuplicateKeyException e) {
            // 并发下另一个请求已写入同一 file_id，回查后返回既有样本
            SpeciesSample concurrent = sampleMapper.selectByFileId(request.getFileId());
            if (concurrent != null) {
                return concurrent.getId();
            }
            throw e;
        }
        return sample.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveFromObservation(SampleWriteCommand command) {
        SampleCreateRequest request = new SampleCreateRequest();
        request.setFileId(command.getFileId());
        request.setSpeciesId(command.getSpeciesId());
        request.setSampleType(command.getSampleType());
        request.setSourceType(SampleSource.OBSERVATION.getCode());
        request.setObservationId(command.getObservationId());
        request.setObserverId(command.getObserverId());
        request.setCollectedAt(command.getCollectedAt());
        request.setRemark(command.getRemark());
        return save(request, command.getOperatorId());
    }

    @Override
    public PageResult<SampleVO> page(SampleQuery query, Long userId, boolean admin) {
        long total = sampleMapper.countPage(query, userId, admin);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0L, query.getSafePage(), query.getSafePageSize());
        }
        int page = query.resolveValidPage(total);
        query.setPage(page);
        List<SpeciesSample> rows = sampleMapper.selectPage(query, userId, admin);
        List<SampleVO> records = new ArrayList<>(rows.size());
        for (SpeciesSample row : rows) {
            records.add(toVO(row));
        }
        fillSpeciesNames(records);
        return PageResult.of(records, total, page, query.getSafePageSize());
    }

    @Override
    public SampleVO detail(Long id, Long userId, boolean admin) {
        SampleVO vo = toVO(requireAccessible(id, userId, admin));
        fillSpeciesNames(Collections.singletonList(vo));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, Long userId, boolean admin) {
        requireAccessible(id, userId, admin);
        int affected = sampleMapper.markDeleted(id);
        if (affected == 0) {
            throw new BizException(ErrorCode.NOT_FOUND, "样本不存在或已删除");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchDeleteResult batchDelete(BatchDeleteRequest request, Long userId, boolean admin) {
        BatchDeleteResult result = new BatchDeleteResult();
        for (Long id : request.getIds()) {
            try {
                if (id == null) {
                    result.addFailure(null, null, "样本ID为空");
                    continue;
                }
                SpeciesSample sample = sampleMapper.selectById(id);
                if (sample == null) {
                    result.addFailure(id, null, "样本不存在或已删除");
                    continue;
                }
                if (!admin && !userId.equals(sample.getCreatedBy())) {
                    result.addFailure(id, "样本#" + id, "无权删除他人的样本");
                    continue;
                }
                if (sampleMapper.markDeleted(id) > 0) {
                    result.addSuccess();
                } else {
                    result.addFailure(id, "样本#" + id, "样本已被删除");
                }
            } catch (Exception e) {
                log.warn("批量删除样本 {} 失败：{}", id, e.getMessage());
                result.addFailure(id, "样本#" + id, e.getMessage() == null ? "删除失败" : e.getMessage());
            }
        }
        return result;
    }

    @Override
    public SampleStatsVO stats(List<Long> speciesIds, Long userId, boolean admin) {
        SampleStatsVO vo = new SampleStatsVO();
        vo.setTotalCount(sampleMapper.countAll(userId, admin));
        vo.setImageCount(sampleMapper.countByType(SampleType.IMAGE.getCode(), userId, admin));
        vo.setAudioCount(sampleMapper.countByType(SampleType.AUDIO.getCode(), userId, admin));
        vo.setPendingCount(sampleMapper.countPending(userId, admin));

        Map<Long, long[]> grouped = new LinkedHashMap<>();
        Long pendingImage = 0L;
        Long pendingAudio = 0L;
        for (Map<String, Object> row : sampleMapper.countGroupBySpeciesAndType(userId, admin)) {
            Long speciesId = toLong(row.get("speciesId"));
            String sampleType = String.valueOf(row.get("sampleType"));
            long count = toLong(row.get("cnt")) == null ? 0L : toLong(row.get("cnt"));
            if (speciesId == null) {
                if (SampleType.AUDIO.getCode().equals(sampleType)) {
                    pendingAudio += count;
                } else {
                    pendingImage += count;
                }
                continue;
            }
            long[] counts = grouped.computeIfAbsent(speciesId, k -> new long[2]);
            if (SampleType.AUDIO.getCode().equals(sampleType)) {
                counts[1] += count;
            } else {
                counts[0] += count;
            }
        }

        List<SpeciesSampleStatVO> speciesStats = new ArrayList<>();
        if (speciesIds != null && !speciesIds.isEmpty()) {
            // 按调用方给定的物种顺序输出，缺失物种补 0（植物无音频即 0）
            for (Long speciesId : speciesIds) {
                long[] counts = grouped.getOrDefault(speciesId, new long[2]);
                speciesStats.add(new SpeciesSampleStatVO(speciesId, counts[0], counts[1]));
            }
        } else {
            for (Map.Entry<Long, long[]> entry : grouped.entrySet()) {
                speciesStats.add(new SpeciesSampleStatVO(entry.getKey(), entry.getValue()[0], entry.getValue()[1]));
            }
        }
        if (pendingImage + pendingAudio > 0) {
            SpeciesSampleStatVO pending = new SpeciesSampleStatVO(null, pendingImage, pendingAudio);
            speciesStats.add(0, pending);
        }
        fillStatNames(speciesStats);
        vo.setSpeciesStats(speciesStats);
        return vo;
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 识别转存校验：任务必须存在、属于当前用户、已识别成功，且样本介质与识别类型一致。
     *
     * <p>只读取 identify 模块提供的只读快照（{@link IdentifyTaskLookupService}），
     * 不直接注入对方 Mapper，符合模块隔离规范。</p>
     */
    private void checkIdentifyTask(SampleCreateRequest request, SampleType type, Long userId) {
        IdentifyTaskSnapshot task = identifyTaskLookup.find(request.getIdentifyTaskId());
        if (task == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "识别任务不存在：" + request.getIdentifyTaskId());
        }
        if (!task.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权使用他人的识别任务转存样本");
        }
        if (!IdentifyStatus.SUCCESS.getCode().equals(task.getStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "仅识别成功的任务可以转存样本");
        }
        SampleType expected = IdentifyType.AUDIO.getCode().equals(task.getIdentifyType())
                ? SampleType.AUDIO : SampleType.IMAGE;
        if (type != expected) {
            throw new BizException(ErrorCode.BAD_REQUEST,
                    "样本介质与识别类型不一致：任务为 " + task.getIdentifyType() + "，样本为 " + type.getCode());
        }
    }

    /**
     * 同一文件已有样本时按幂等返回。区别在于“待鉴定样本”允许在后续确认物种时补全，
     * 已确定物种的样本不允许被静默改写为另一个物种（同一媒体只对应一条样本身份）。
     */
    private Long reuseExistingSample(SpeciesSample existed, SampleCreateRequest request) {
        Long targetSpeciesId = request.getSpeciesId();
        if (targetSpeciesId != null) {
            if (existed.getSpeciesId() == null) {
                if (sampleMapper.updateSpeciesIfPending(existed.getId(), targetSpeciesId) > 0) {
                    log.info("待鉴定样本 {} 补全物种为 {}", existed.getId(), targetSpeciesId);
                }
            } else if (!existed.getSpeciesId().equals(targetSpeciesId)) {
                throw new BizException(ErrorCode.CONFLICT,
                        "该媒体已保存为物种 " + existed.getSpeciesId() + " 的样本，不能重复保存为其他物种");
            }
        }
        log.info("文件 {} 已存在样本 {}，按幂等语义直接返回", request.getFileId(), existed.getId());
        return existed.getId();
    }

    private SpeciesSample requireAccessible(Long id, Long userId, boolean admin) {
        SpeciesSample sample = sampleMapper.selectById(id);
        if (sample == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "样本不存在");
        }
        if (!admin && !sample.getCreatedBy().equals(userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权查看他人的样本");
        }
        return sample;
    }

    /** 批量补齐样本列表中的物种中文名；物种不存在时保留空值，不影响列表展示。 */
    private void fillSpeciesNames(List<SampleVO> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> speciesIds = new ArrayList<>(records.size());
        for (SampleVO vo : records) {
            if (vo.getSpeciesId() != null) {
                speciesIds.add(vo.getSpeciesId());
            }
        }
        Map<Long, String> names = loadSpeciesNames(speciesIds);
        for (SampleVO vo : records) {
            if (vo.getSpeciesId() != null) {
                vo.setSpeciesName(names.get(vo.getSpeciesId()));
            }
        }
    }

    /** 补齐统计行中的物种中文名，待鉴定行的 speciesId 为空，跳过。 */
    private void fillStatNames(List<SpeciesSampleStatVO> stats) {
        if (stats == null || stats.isEmpty()) {
            return;
        }
        List<Long> speciesIds = new ArrayList<>(stats.size());
        for (SpeciesSampleStatVO row : stats) {
            if (row.getSpeciesId() != null) {
                speciesIds.add(row.getSpeciesId());
            }
        }
        Map<Long, String> names = loadSpeciesNames(speciesIds);
        for (SpeciesSampleStatVO row : stats) {
            if (row.getSpeciesId() != null) {
                row.setSpeciesName(names.get(row.getSpeciesId()));
            }
        }
    }

    private Map<Long, String> loadSpeciesNames(List<Long> speciesIds) {
        Map<Long, String> names = new LinkedHashMap<>();
        if (speciesIds.isEmpty()) {
            return names;
        }
        List<SpeciesBriefVO> briefs = speciesReadService.listBriefByIds(speciesIds);
        if (briefs == null) {
            return names;
        }
        for (SpeciesBriefVO brief : briefs) {
            if (brief != null && brief.getId() != null) {
                names.put(brief.getId(), brief.getCnName());
            }
        }
        return names;
    }

    private SampleVO toVO(SpeciesSample sample) {
        SampleVO vo = new SampleVO();
        vo.setId(sample.getId());
        vo.setSpeciesId(sample.getSpeciesId());
        vo.setFileId(sample.getFileId());
        vo.setSampleType(sample.getSampleType());
        SampleType type = SampleType.fromCode(sample.getSampleType());
        vo.setSampleTypeName(type == null ? sample.getSampleType() : type.getDisplayName());
        vo.setSourceType(sample.getSourceType());
        SampleSource source = SampleSource.fromCode(sample.getSourceType());
        vo.setSourceTypeName(source == null ? sample.getSourceType() : source.getDisplayName());
        vo.setIdentifyTaskId(sample.getIdentifyTaskId());
        vo.setObservationId(sample.getObservationId());
        vo.setObserverId(sample.getObserverId());
        vo.setCollectedAt(sample.getCollectedAt());
        vo.setRemark(sample.getRemark());
        vo.setCreatedBy(sample.getCreatedBy());
        vo.setCreatedAt(sample.getCreatedAt());
        vo.setPending(sample.getSpeciesId() == null);
        return vo;
    }
}
