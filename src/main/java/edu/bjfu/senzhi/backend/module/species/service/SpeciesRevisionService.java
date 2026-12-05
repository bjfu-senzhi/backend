package edu.bjfu.senzhi.backend.module.species.service;

import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.module.species.dto.RevisionApplyRequest;
import edu.bjfu.senzhi.backend.module.species.dto.RevisionReviewRequest;
import edu.bjfu.senzhi.backend.module.species.entity.SpeciesRevision;

import java.util.List;

/**
 * 物种资料修订服务（M2）。
 */
public interface SpeciesRevisionService {

    void apply(RevisionApplyRequest request, Long applicantId);

    List<SpeciesRevision> listBySpecies(Long speciesId);

    PageResult<SpeciesRevision> page(String status, int page, int pageSize);

    /** 审核：通过则回写物种档案，驳回只留痕 */
    void review(Long revisionId, RevisionReviewRequest request, Long reviewerId);
}
