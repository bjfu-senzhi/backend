package edu.bjfu.senzhi.backend.module.expert.service;

import edu.bjfu.senzhi.backend.module.expert.vo.ExpertViews;
import java.util.List;

/** M4 and M8 can read reviews under the current session's M6 visibility rules. */
public interface ExpertVerificationReadService {
    List<ExpertViews.Review> forIdentification(Long resultId);
    List<ExpertViews.Review> forObservation(Long observationId);
}
