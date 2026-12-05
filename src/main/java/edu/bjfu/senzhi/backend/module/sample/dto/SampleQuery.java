package edu.bjfu.senzhi.backend.module.sample.dto;

import edu.bjfu.senzhi.backend.common.api.PageQuery;

/**
 * 样本中心查询条件（服务端分页）。
 */
public class SampleQuery extends PageQuery {

    /** IMAGE / AUDIO。 */
    private String sampleType;

    /** 指定物种。 */
    private Long speciesId;

    /** 只看待鉴定（species_id 为空）。 */
    private Boolean pendingOnly;

    /** 备注模糊搜索。 */
    private String keyword;

    /** 观察/拍摄人过滤。 */
    private Long observerId;

    /** 来源过滤：UPLOAD / IDENTIFY / OBSERVATION。 */
    private String sourceType;

    public String getSampleType() {
        return sampleType;
    }

    public void setSampleType(String sampleType) {
        this.sampleType = sampleType;
    }

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public Boolean getPendingOnly() {
        return pendingOnly;
    }

    public void setPendingOnly(Boolean pendingOnly) {
        this.pendingOnly = pendingOnly;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Long getObserverId() {
        return observerId;
    }

    public void setObserverId(Long observerId) {
        this.observerId = observerId;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }
}
