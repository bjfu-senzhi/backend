package edu.bjfu.senzhi.backend.module.species.vo;

import java.io.Serializable;

/**
 * 物种简要信息，供 M3/M4/M6/M9 等模块跨模块读取（通过 SpeciesReadService）。
 */
public class SpeciesBriefVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long taxonId;
    private String cnName;
    private String scientificName;
    private String protectedLevel;
    private Integer status;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTaxonId() {
        return taxonId;
    }

    public void setTaxonId(Long taxonId) {
        this.taxonId = taxonId;
    }

    public String getCnName() {
        return cnName;
    }

    public void setCnName(String cnName) {
        this.cnName = cnName;
    }

    public String getScientificName() {
        return scientificName;
    }

    public void setScientificName(String scientificName) {
        this.scientificName = scientificName;
    }

    public String getProtectedLevel() {
        return protectedLevel;
    }

    public void setProtectedLevel(String protectedLevel) {
        this.protectedLevel = protectedLevel;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
