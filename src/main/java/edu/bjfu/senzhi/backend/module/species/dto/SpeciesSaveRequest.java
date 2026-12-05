package edu.bjfu.senzhi.backend.module.species.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 新增/编辑物种档案请求体。
 */
public class SpeciesSaveRequest {

    @NotNull(message = "所属分类（属）不能为空")
    private Long taxonId;

    @NotBlank(message = "中文名不能为空")
    @Size(max = 100, message = "中文名长度不能超过 100")
    private String cnName;

    @NotBlank(message = "学名不能为空")
    @Size(max = 150, message = "学名长度不能超过 150")
    private String scientificName;

    @Size(max = 100, message = "别名长度不能超过 100")
    private String alias;

    @Size(max = 255, message = "生境长度不能超过 255")
    private String habitat;

    private String morphology;
    private String intro;

    @Size(max = 255, message = "资料来源长度不能超过 255")
    private String source;

    private Long imageFileId;

    @Size(max = 32, message = "保护级别长度不能超过 32")
    private String protectedLevel;

    private Integer status;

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

    public String getAlias() {
        return alias;
    }

    public void setAlias(String alias) {
        this.alias = alias;
    }

    public String getHabitat() {
        return habitat;
    }

    public void setHabitat(String habitat) {
        this.habitat = habitat;
    }

    public String getMorphology() {
        return morphology;
    }

    public void setMorphology(String morphology) {
        this.morphology = morphology;
    }

    public String getIntro() {
        return intro;
    }

    public void setIntro(String intro) {
        this.intro = intro;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Long getImageFileId() {
        return imageFileId;
    }

    public void setImageFileId(Long imageFileId) {
        this.imageFileId = imageFileId;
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
