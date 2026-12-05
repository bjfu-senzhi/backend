package edu.bjfu.senzhi.backend.module.species.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

import java.util.List;

/**
 * 物种分页查询条件。taxonId 在 Service 层展开为「本级 + 所有下级」。
 */
public class SpeciesQuery extends PageQuery {

    private String keyword;
    private Long taxonId;
    private Integer status;

    /** Service 内部使用，不由前端传入 */
    private List<Long> taxonIds;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Long getTaxonId() {
        return taxonId;
    }

    public void setTaxonId(Long taxonId) {
        this.taxonId = taxonId;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public List<Long> getTaxonIds() {
        return taxonIds;
    }

    public void setTaxonIds(List<Long> taxonIds) {
        this.taxonIds = taxonIds;
    }
}
