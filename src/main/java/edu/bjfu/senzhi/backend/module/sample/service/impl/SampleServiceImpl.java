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
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 样本中心：保存（幂等）、分页、详情、删除、统计。
 *
 * <p>核心业务规则：一个文件只能对应一条样本，靠数据库 UNIQUE(file_id) 兜底，
 * 业务代码先查一次再插，并发时捕获唯一键冲突后回查。</p>
 */
@Service
public class SampleServiceImpl implements SampleService, SampleWriteService {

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
        // 幂等：先看这个文件有没有样本，后面的介质校验要靠它推断
        SpeciesSample existed = sampleMapper.selectByFileId(request.getFileId());

        SampleType type = SampleType.fromCode(request.getSampleType());
        if (type == null) {
            if (request.getSampleType() != null && !request.getSampleType().trim().isEmpty()) {
                throw new BizException(ErrorCode.BAD_REQUEST, "不支持的样本介质类型：" + request.getSampleType());
            }
            if (existed == null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "样本介质类型不能为空");
            }
            // 给已有样本补物种时可以不传介质，直接沿用原样本的类型
            type = SampleType.fromCode(existed.getSampleType());
        }
        SampleSource source = SampleSource.fromCode(request.getSourceType());
        if (source == null) {
            source = SampleSource.UPLOAD;
        }
        if (source == SampleSource.IDENTIFY && request.getIdentifyTaskId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "识别转存样本必须携带 identifyTaskId");
        }
        if (source == SampleSource.OBSERVATION && request.getObservationId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "观察转存样本必须携带 observationId");
        }
        // 先校验识别任务（越权 403），再看媒体是否已被别人登记（409），错误顺序符合直觉
        if (request.getIdentifyTaskId() != null) {
            checkTask(request.getIdentifyTaskId(), type, userId);
        }
        if (existed != null && !existed.getCreatedBy().equals(userId)) {
            throw new BizException(ErrorCode.CONFLICT,
                    "该媒体已被其他用户登记为样本（样本 #" + existed.getId() + "）");
        }

        // 幂等：这个文件已经保存过样本，就直接返回原样本 ID
        if (existed != null) {
            return reuse(existed, request.getSpeciesId());
        }

        SpeciesSample sample = new SpeciesSample();
        sample.setFileId(request.getFileId());
        sample.setSpeciesId(request.getSpeciesId());
        sample.setSampleType(type.getCode());
        sample.setSourceType(source.getCode());
        sample.setIdentifyTaskId(request.getIdentifyTaskId());
        sample.setObservationId(request.getObservationId());
        sample.setObserverId(request.getObserverId() == null ? userId : request.getObserverId());
        sample.setCollectedAt(request.getCollectedAt() == null ? LocalDateTime.now() : request.getCollectedAt());
        sample.setRemark(request.getRemark());
        sample.setCreatedBy(userId);
        try {
            sampleMapper.insert(sample);
        } catch (DuplicateKeyException e) {
            // 两个请求同时插入同一个 file_id，后到的那个回查即可
            SpeciesSample concurrent = sampleMapper.selectByFileId(request.getFileId());
            if (concurrent != null) {
                return concurrent.getId();
            }
            throw e;
        }
        return sample.getId();
    }

    @Override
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
        List<SampleVO> records = new ArrayList<>();
        for (SpeciesSample row : sampleMapper.selectPage(query, userId, admin)) {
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
        if (sampleMapper.markDeleted(id) == 0) {
            throw new BizException(ErrorCode.NOT_FOUND, "样本不存在或已删除");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchDeleteResult batchDelete(BatchDeleteRequest request, Long userId, boolean admin) {
        BatchDeleteResult result = new BatchDeleteResult();
        for (Long id : request.getIds()) {
            if (id == null) {
                result.addFailure(null, null, "样本ID为空");
                continue;
            }
            SpeciesSample sample = sampleMapper.selectById(id);
            if (sample == null) {
                result.addFailure(id, "样本#" + id, "样本不存在或已删除");
            } else if (!admin && !userId.equals(sample.getCreatedBy())) {
                result.addFailure(id, "样本#" + id, "无权删除他人的样本");
            } else if (sampleMapper.markDeleted(id) > 0) {
                result.addSuccess();
            } else {
                result.addFailure(id, "样本#" + id, "样本已被删除");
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

        // 按物种分组：[0]=图像数，[1]=音频数；speciesId 为空的组是待鉴定
        Map<Long, long[]> grouped = new LinkedHashMap<>();
        long pendingImage = 0L;
        long pendingAudio = 0L;
        for (Map<String, Object> row : sampleMapper.countGroupBySpeciesAndType(userId, admin)) {
            Long speciesId = toLong(row.get("speciesId"));
            long count = toLong(row.get("cnt")) == null ? 0L : toLong(row.get("cnt"));
            boolean audio = SampleType.AUDIO.getCode().equals(String.valueOf(row.get("sampleType")));
            if (speciesId == null) {
                if (audio) {
                    pendingAudio += count;
                } else {
                    pendingImage += count;
                }
                continue;
            }
            long[] counts = grouped.computeIfAbsent(speciesId, k -> new long[2]);
            counts[audio ? 1 : 0] += count;
        }

        List<SpeciesSampleStatVO> speciesStats = new ArrayList<>();
        if (pendingImage + pendingAudio > 0) {
            // 待鉴定单独一行，放在最前面
            speciesStats.add(new SpeciesSampleStatVO(null, pendingImage, pendingAudio));
        }
        if (speciesIds != null && !speciesIds.isEmpty()) {
            // 调用方给了物种列表：按给定顺序输出，没有样本的物种补 0
            for (Long speciesId : speciesIds) {
                long[] counts = grouped.getOrDefault(speciesId, new long[2]);
                speciesStats.add(new SpeciesSampleStatVO(speciesId, counts[0], counts[1]));
            }
        } else {
            for (Map.Entry<Long, long[]> entry : grouped.entrySet()) {
                speciesStats.add(new SpeciesSampleStatVO(entry.getKey(), entry.getValue()[0], entry.getValue()[1]));
            }
        }
        fillStatNames(speciesStats);
        vo.setSpeciesStats(speciesStats);
        return vo;
    }

    /** 识别转存时校验：任务存在、属于本人、已成功、介质一致。 */
    private void checkTask(Long taskId, SampleType type, Long userId) {
        IdentifyTaskSnapshot task = identifyTaskLookup.find(taskId);
        if (task == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "识别任务不存在：" + taskId);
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
     * 文件已有样本时：返回原 ID。
     * 如果原来是待鉴定（speciesId 为空），允许这次补上物种；已经是别的物种则拒绝，避免同一媒体有两个身份。
     */
    private Long reuse(SpeciesSample existed, Long speciesId) {
        if (speciesId == null) {
            return existed.getId();
        }
        if (existed.getSpeciesId() == null) {
            sampleMapper.updateSpeciesIfPending(existed.getId(), speciesId);
            return existed.getId();
        }
        if (!existed.getSpeciesId().equals(speciesId)) {
            throw new BizException(ErrorCode.CONFLICT, "该媒体已保存为其他物种的样本，不能重复保存");
        }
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

    private void fillSpeciesNames(List<SampleVO> records) {
        List<Long> ids = new ArrayList<>();
        for (SampleVO vo : records) {
            if (vo.getSpeciesId() != null) {
                ids.add(vo.getSpeciesId());
            }
        }
        Map<Long, String> names = loadNames(ids);
        for (SampleVO vo : records) {
            vo.setSpeciesName(names.get(vo.getSpeciesId()));
        }
    }

    private void fillStatNames(List<SpeciesSampleStatVO> stats) {
        List<Long> ids = new ArrayList<>();
        for (SpeciesSampleStatVO row : stats) {
            if (row.getSpeciesId() != null) {
                ids.add(row.getSpeciesId());
            }
        }
        Map<Long, String> names = loadNames(ids);
        for (SpeciesSampleStatVO row : stats) {
            if (row.getSpeciesId() != null) {
                row.setSpeciesName(names.get(row.getSpeciesId()));
            }
        }
    }

    /** 一次批量查询物种名，避免每条样本都查一次数据库（N+1）。 */
    private Map<Long, String> loadNames(List<Long> speciesIds) {
        Map<Long, String> names = new HashMap<>();
        if (speciesIds.isEmpty()) {
            return names;
        }
        List<SpeciesBriefVO> briefs = speciesReadService.listBriefByIds(speciesIds);
        if (briefs != null) {
            for (SpeciesBriefVO brief : briefs) {
                if (brief != null && brief.getId() != null) {
                    names.put(brief.getId(), brief.getCnName());
                }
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

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Number ? ((Number) value).longValue() : null;
    }
}
