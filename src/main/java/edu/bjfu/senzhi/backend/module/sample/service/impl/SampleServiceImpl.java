package edu.bjfu.senzhi.backend.module.sample.service.impl;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteRequest;
import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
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

    public SampleServiceImpl(SpeciesSampleMapper sampleMapper) {
        this.sampleMapper = sampleMapper;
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

        SpeciesSample existed = sampleMapper.selectByFileId(request.getFileId());
        if (existed != null) {
            log.info("文件 {} 已存在样本 {}，按幂等语义直接返回", request.getFileId(), existed.getId());
            return existed.getId();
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
        return PageResult.of(records, total, page, query.getSafePageSize());
    }

    @Override
    public SampleVO detail(Long id, Long userId, boolean admin) {
        return toVO(requireAccessible(id, userId, admin));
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
    public SampleStatsVO stats(List<Long> speciesIds) {
        SampleStatsVO vo = new SampleStatsVO();
        vo.setTotalCount(sampleMapper.countAll());
        vo.setImageCount(sampleMapper.countByType(SampleType.IMAGE.getCode()));
        vo.setAudioCount(sampleMapper.countByType(SampleType.AUDIO.getCode()));
        vo.setPendingCount(sampleMapper.countPending());

        Map<Long, long[]> grouped = new LinkedHashMap<>();
        Long pendingImage = 0L;
        Long pendingAudio = 0L;
        for (Map<String, Object> row : sampleMapper.countGroupBySpeciesAndType()) {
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
