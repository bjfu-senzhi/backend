package edu.bjfu.senzhi.backend.module.species.service.impl;

import edu.bjfu.senzhi.backend.common.api.BatchDeleteResult;
import edu.bjfu.senzhi.backend.common.api.PageResult;
import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import edu.bjfu.senzhi.backend.module.species.dto.SpeciesQuery;
import edu.bjfu.senzhi.backend.module.species.dto.SpeciesSaveRequest;
import edu.bjfu.senzhi.backend.module.species.entity.Species;
import edu.bjfu.senzhi.backend.module.species.entity.Taxon;
import edu.bjfu.senzhi.backend.module.species.mapper.SpeciesFavoriteMapper;
import edu.bjfu.senzhi.backend.module.species.mapper.SpeciesMapper;
import edu.bjfu.senzhi.backend.module.species.mapper.TaxonMapper;
import edu.bjfu.senzhi.backend.module.species.service.SpeciesService;
import edu.bjfu.senzhi.backend.module.species.service.TaxonService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 物种图鉴服务实现。
 */
@Service
public class SpeciesServiceImpl implements SpeciesService {

    private final SpeciesMapper speciesMapper;
    private final TaxonMapper taxonMapper;
    private final SpeciesFavoriteMapper favoriteMapper;
    private final TaxonService taxonService;

    public SpeciesServiceImpl(SpeciesMapper speciesMapper,
                              TaxonMapper taxonMapper,
                              SpeciesFavoriteMapper favoriteMapper,
                              TaxonService taxonService) {
        this.speciesMapper = speciesMapper;
        this.taxonMapper = taxonMapper;
        this.favoriteMapper = favoriteMapper;
        this.taxonService = taxonService;
    }

    @Override
    public PageResult<Species> page(SpeciesQuery query) {
        SpeciesQuery q = query == null ? new SpeciesQuery() : query;
        if (q.getTaxonId() != null) {
            q.setTaxonIds(taxonService.getSelfAndDescendants(q.getTaxonId()));
        }
        long total = speciesMapper.countPage(q);
        List<Species> records = total == 0
                ? java.util.Collections.<Species>emptyList()
                : speciesMapper.selectPage(q);
        return PageResult.of(records, total, q.getSafePage(), q.getSafePageSize());
    }

    @Override
    public Species getDetail(Long id, Long userId) {
        Species species = speciesMapper.selectById(id);
        if (species == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "物种不存在或已删除");
        }
        species.setFavoriteCount(favoriteMapper.countBySpecies(id));
        if (userId != null) {
            species.setFavorited(favoriteMapper.exists(userId, id) > 0);
        }
        speciesMapper.increaseViewCount(id);
        return species;
    }

    @Override
    public Species getById(Long id) {
        Species species = speciesMapper.selectById(id);
        if (species == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "物种不存在或已删除");
        }
        return species;
    }

    @Override
    @Transactional
    public Long create(SpeciesSaveRequest request, Long operatorId) {
        validateTaxon(request.getTaxonId());
        Species species = new Species();
        applyRequest(species, request);
        species.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        species.setCreatedBy(operatorId);
        speciesMapper.insert(species);
        return species.getId();
    }

    @Override
    @Transactional
    public void update(Long id, SpeciesSaveRequest request, Long operatorId) {
        getById(id);
        validateTaxon(request.getTaxonId());
        Species species = new Species();
        species.setId(id);
        applyRequest(species, request);
        species.setStatus(request.getStatus());
        speciesMapper.updateSelective(species);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Species species = speciesMapper.selectById(id);
        if (species == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "物种不存在或已删除");
        }
        if (speciesMapper.logicDelete(id) == 0) {
            throw new BizException(ErrorCode.CONFLICT, "记录已被删除，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public BatchDeleteResult batchDelete(List<Long> ids) {
        BatchDeleteResult result = new BatchDeleteResult();
        if (ids == null || ids.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请至少选择一条待删记录");
        }
        Map<Long, String> names = new HashMap<Long, String>();
        for (Species s : speciesMapper.selectBriefByIds(ids)) {
            names.put(s.getId(), s.getCnName());
        }
        for (Long id : ids) {
            if (id == null) {
                continue;
            }
            int rows = speciesMapper.logicDelete(id);
            if (rows > 0) {
                result.addSuccess();
            } else {
                result.addFailure(id, names.get(id), "记录不存在或已删除");
            }
        }
        return result;
    }

    @Override
    @Transactional
    public boolean toggleFavorite(Long userId, Long speciesId) {
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (speciesMapper.selectById(speciesId) == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "物种不存在");
        }
        if (favoriteMapper.exists(userId, speciesId) > 0) {
            favoriteMapper.delete(userId, speciesId);
            return false;
        }
        favoriteMapper.insertIgnore(userId, speciesId);
        return true;
    }

    @Override
    public List<Species> listFavorites(Long userId) {
        return favoriteMapper.selectByUser(userId);
    }

    private void validateTaxon(Long taxonId) {
        if (taxonId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请选择所属分类（属）");
        }
        Taxon taxon = taxonMapper.selectById(taxonId);
        if (taxon == null || !"GENUS".equals(taxon.getTaxonRank())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "所属分类必须是「属」级节点");
        }
    }

    private void applyRequest(Species species, SpeciesSaveRequest request) {
        species.setTaxonId(request.getTaxonId());
        species.setCnName(trim(request.getCnName()));
        species.setScientificName(trim(request.getScientificName()));
        species.setAlias(trim(request.getAlias()));
        species.setHabitat(trim(request.getHabitat()));
        species.setMorphology(request.getMorphology());
        species.setIntro(request.getIntro());
        species.setSource(trim(request.getSource()));
        species.setImageFileId(request.getImageFileId());
        species.setProtectedLevel(trim(request.getProtectedLevel()));
    }

    private String trim(String s) {
        return s == null ? null : s.trim();
    }
}
