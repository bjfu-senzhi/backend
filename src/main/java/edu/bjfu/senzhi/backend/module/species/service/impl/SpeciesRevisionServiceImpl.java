package edu.bjfu.senzhi.backend.module.species.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.species.dto.RevisionApplyRequest;
import edu.bjfu.senzhi.backend.module.species.dto.RevisionReviewRequest;
import edu.bjfu.senzhi.backend.module.species.entity.Species;
import edu.bjfu.senzhi.backend.module.species.entity.SpeciesRevision;
import edu.bjfu.senzhi.backend.module.species.mapper.SpeciesMapper;
import edu.bjfu.senzhi.backend.module.species.mapper.SpeciesRevisionMapper;
import edu.bjfu.senzhi.backend.module.species.service.SpeciesRevisionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 物种资料修订服务实现：提交进入 PENDING，管理员通过后回写档案。
 */
@Service
public class SpeciesRevisionServiceImpl implements SpeciesRevisionService {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String[] ALLOWED_FIELDS = {
            "cnName", "scientificName", "alias", "habitat",
            "morphology", "intro", "source", "protectedLevel"
    };

    private final SpeciesRevisionMapper revisionMapper;
    private final SpeciesMapper speciesMapper;

    public SpeciesRevisionServiceImpl(SpeciesRevisionMapper revisionMapper, SpeciesMapper speciesMapper) {
        this.revisionMapper = revisionMapper;
        this.speciesMapper = speciesMapper;
    }

    @Override
    @Transactional
    public void apply(RevisionApplyRequest request, Long applicantId) {
        if (speciesMapper.selectById(request.getSpeciesId()) == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "物种不存在");
        }
        Map<String, String> filtered = new LinkedHashMap<String, String>();
        Map<String, String> changes = request.getChanges();
        if (changes != null) {
            for (String field : ALLOWED_FIELDS) {
                String value = changes.get(field);
                if (value != null && !value.trim().isEmpty()) {
                    filtered.put(field, value.trim());
                }
            }
        }
        if (filtered.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "至少填写一项要修订的内容");
        }
        try {
            SpeciesRevision revision = new SpeciesRevision();
            revision.setSpeciesId(request.getSpeciesId());
            revision.setApplicantId(applicantId);
            revision.setReason(request.getReason().trim());
            revision.setChangesJson(MAPPER.writeValueAsString(filtered));
            revisionMapper.insert(revision);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(ErrorCode.INTERNAL_ERROR, "提交修订失败：" + e.getMessage());
        }
    }

    @Override
    public List<SpeciesRevision> listBySpecies(Long speciesId) {
        return revisionMapper.selectBySpeciesId(speciesId);
    }

    @Override
    public PageResult<SpeciesRevision> page(String status, int page, int pageSize) {
        int safePage = page < 1 ? 1 : page;
        int safeSize = pageSize < 1 ? 10 : Math.min(pageSize, 100);
        long total = revisionMapper.countPage(status);
        List<SpeciesRevision> records = total == 0
                ? java.util.Collections.<SpeciesRevision>emptyList()
                : revisionMapper.selectPage(status, (safePage - 1) * safeSize, safeSize);
        return PageResult.of(records, total, safePage, safeSize);
    }

    @Override
    @Transactional
    public void review(Long revisionId, RevisionReviewRequest request, Long reviewerId) {
        SpeciesRevision revision = revisionMapper.selectById(revisionId);
        if (revision == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "修订记录不存在");
        }
        if (!"PENDING".equals(revision.getStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "该修订已处理，不能重复审核");
        }
        boolean approve = Boolean.TRUE.equals(request.getApprove());
        if (approve) {
            Species patch = new Species();
            patch.setId(revision.getSpeciesId());
            applyChanges(patch, revision.getChangesJson());
            speciesMapper.updateSelective(patch);
        }
        int rows = revisionMapper.updateReview(revisionId,
                approve ? "APPROVED" : "REJECTED", reviewerId, request.getComment());
        if (rows == 0) {
            throw new BizException(ErrorCode.CONFLICT, "审核失败，状态已变更，请刷新后重试");
        }
    }

    private void applyChanges(Species patch, String json) {
        try {
            Map<String, String> changes = MAPPER.readValue(json,
                    new TypeReference<Map<String, String>>() { });
            patch.setCnName(changes.get("cnName"));
            patch.setScientificName(changes.get("scientificName"));
            patch.setAlias(changes.get("alias"));
            patch.setHabitat(changes.get("habitat"));
            patch.setMorphology(changes.get("morphology"));
            patch.setIntro(changes.get("intro"));
            patch.setSource(changes.get("source"));
            patch.setProtectedLevel(changes.get("protectedLevel"));
        } catch (Exception e) {
            throw new BizException(ErrorCode.INTERNAL_ERROR, "修订内容格式错误，无法回写");
        }
    }
}
