package edu.bjfu.senzhi.backend.module.species.service.impl;

import edu.bjfu.senzhi.backend.module.species.entity.Species;
import edu.bjfu.senzhi.backend.module.species.mapper.SpeciesMapper;
import edu.bjfu.senzhi.backend.module.species.service.SpeciesReadService;
import edu.bjfu.senzhi.backend.module.species.vo.SpeciesBriefVO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * 跨模块只读服务实现：只暴露物种简要信息，不暴露 Mapper 与写能力。
 */
@Service
public class SpeciesReadServiceImpl implements SpeciesReadService {

    private final SpeciesMapper speciesMapper;

    public SpeciesReadServiceImpl(SpeciesMapper speciesMapper) {
        this.speciesMapper = speciesMapper;
    }

    @Override
    public SpeciesBriefVO getBrief(Long speciesId) {
        if (speciesId == null) {
            return null;
        }
        return toBrief(speciesMapper.selectById(speciesId));
    }

    @Override
    public boolean exists(Long speciesId) {
        return getBrief(speciesId) != null;
    }

    @Override
    public List<SpeciesBriefVO> listBriefByIds(Collection<Long> speciesIds) {
        if (speciesIds == null || speciesIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<SpeciesBriefVO> result = new ArrayList<SpeciesBriefVO>();
        for (Species species : speciesMapper.selectBriefByIds(speciesIds)) {
            result.add(toBrief(species));
        }
        return result;
    }

    private SpeciesBriefVO toBrief(Species species) {
        if (species == null) {
            return null;
        }
        SpeciesBriefVO vo = new SpeciesBriefVO();
        vo.setId(species.getId());
        vo.setTaxonId(species.getTaxonId());
        vo.setCnName(species.getCnName());
        vo.setScientificName(species.getScientificName());
        vo.setProtectedLevel(species.getProtectedLevel());
        vo.setStatus(species.getStatus());
        return vo;
    }
}
