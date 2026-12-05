package edu.bjfu.senzhi.backend.module.identify.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 识别候选结果实体，对应表 ai_identify_result（M4 独享写入）。
 *
 * <p>一行 = 一个候选物种 / 一个计数目标；同一任务内按 rankNo 升序展示。</p>
 */
public class IdentifyResult {

    private Long id;
    private Long taskId;
    private Integer rankNo;
    private Long speciesId;
    private String speciesName;
    private String latinName;
    /** 置信度分值 0.00 - 100.00。 */
    private BigDecimal score;
    /** 目标框/计数框坐标 JSON，仅计数与个体比对使用。 */
    private String bboxJson;
    private String individualCode;
    private String extraJson;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public Integer getRankNo() {
        return rankNo;
    }

    public void setRankNo(Integer rankNo) {
        this.rankNo = rankNo;
    }

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public String getSpeciesName() {
        return speciesName;
    }

    public void setSpeciesName(String speciesName) {
        this.speciesName = speciesName;
    }

    public String getLatinName() {
        return latinName;
    }

    public void setLatinName(String latinName) {
        this.latinName = latinName;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public String getBboxJson() {
        return bboxJson;
    }

    public void setBboxJson(String bboxJson) {
        this.bboxJson = bboxJson;
    }

    public String getIndividualCode() {
        return individualCode;
    }

    public void setIndividualCode(String individualCode) {
        this.individualCode = individualCode;
    }

    public String getExtraJson() {
        return extraJson;
    }

    public void setExtraJson(String extraJson) {
        this.extraJson = extraJson;
    }

    public Integer getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Integer isDeleted) {
        this.isDeleted = isDeleted;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
