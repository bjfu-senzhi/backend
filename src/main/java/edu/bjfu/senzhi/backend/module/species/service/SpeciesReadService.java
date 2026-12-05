package edu.bjfu.senzhi.backend.module.species.service;

import edu.bjfu.senzhi.backend.module.species.vo.SpeciesBriefVO;

import java.util.Collection;
import java.util.List;

/**
 * 跨模块只读接口：其他模块（M3/M4/M6/M9）通过本接口读取物种信息，
 * 禁止直接注入本模块 Mapper。
 */
public interface SpeciesReadService {

    SpeciesBriefVO getBrief(Long speciesId);

    boolean exists(Long speciesId);

    List<SpeciesBriefVO> listBriefByIds(Collection<Long> speciesIds);
}
