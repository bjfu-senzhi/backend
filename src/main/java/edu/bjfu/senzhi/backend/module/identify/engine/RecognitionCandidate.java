package edu.bjfu.senzhi.backend.module.identify.engine;

import java.math.BigDecimal;

/**
 * 单个候选识别结果（引擎内部模型，落库前再转换为 IdentifyResult）。
 */
public class RecognitionCandidate {

    private Long speciesId;
    private String speciesName;
    private String latinName;
    private BigDecimal score;
    private String bboxJson;
    private String individualCode;
    private String extraJson;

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
}
