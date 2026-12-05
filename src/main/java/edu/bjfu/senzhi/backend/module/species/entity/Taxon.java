package edu.bjfu.senzhi.backend.module.species.entity;

import edu.bjfu.senzhi.backend.module.species.vo.SpeciesBriefVO;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 生物分类节点（界门纲目科属，1-6 级；第 7 级「种」由 Species 承载）。
 *
 * <p>归属模块：M2（feature-species），对应表 bio_taxon。</p>
 */
public class Taxon implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long parentId;
    private String name;
    private String latinName;
    private String taxonRank;
    private Integer treeLevel;
    private Integer sortNo;
    private String description;
    private Integer isDeleted;
    private Date createdAt;
    private Date updatedAt;

    /** 非表字段：下级分类节点（一对多） */
    private List<Taxon> children = new ArrayList<Taxon>();
    /** 非表字段：该节点下（含所有下级）的已发布物种数 */
    private int speciesCount;
    /** 非表字段：完整分类路径 */
    private String path;
    /** 非表字段：该「属」节点下的物种（第 7 级，只返回简要信息，避免大字段与 null） */
    private List<SpeciesBriefVO> speciesList = new ArrayList<SpeciesBriefVO>();

    public String getRankLabel() {
        if ("KINGDOM".equals(taxonRank)) return "界";
        if ("PHYLUM".equals(taxonRank)) return "门";
        if ("CLASS".equals(taxonRank)) return "纲";
        if ("ORDER".equals(taxonRank)) return "目";
        if ("FAMILY".equals(taxonRank)) return "科";
        if ("GENUS".equals(taxonRank)) return "属";
        return "种";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLatinName() {
        return latinName;
    }

    public void setLatinName(String latinName) {
        this.latinName = latinName;
    }

    public String getTaxonRank() {
        return taxonRank;
    }

    public void setTaxonRank(String taxonRank) {
        this.taxonRank = taxonRank;
    }

    public Integer getTreeLevel() {
        return treeLevel;
    }

    public void setTreeLevel(Integer treeLevel) {
        this.treeLevel = treeLevel;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Integer isDeleted) {
        this.isDeleted = isDeleted;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<Taxon> getChildren() {
        return children;
    }

    public void setChildren(List<Taxon> children) {
        this.children = children;
    }

    public int getSpeciesCount() {
        return speciesCount;
    }

    public void setSpeciesCount(int speciesCount) {
        this.speciesCount = speciesCount;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public List<SpeciesBriefVO> getSpeciesList() {
        return speciesList;
    }

    public void setSpeciesList(List<SpeciesBriefVO> speciesList) {
        this.speciesList = speciesList;
    }
}
