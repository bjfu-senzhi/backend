package edu.bjfu.senzhi.backend.module.sample.vo;

/**
 * 单个物种的样本统计行。
 *
 * <p>植物没有音频样本时 audioCount 返回 0（由调用方按物种列表补齐空行，而非 SQL 里丢行）。</p>
 */
public class SpeciesSampleStatVO {

    private Long speciesId;
    private String speciesName;
    private long imageCount;
    private long audioCount;
    private long totalCount;

    public SpeciesSampleStatVO() {
    }

    public SpeciesSampleStatVO(Long speciesId, long imageCount, long audioCount) {
        this.speciesId = speciesId;
        this.imageCount = imageCount;
        this.audioCount = audioCount;
        this.totalCount = imageCount + audioCount;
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

    public long getImageCount() {
        return imageCount;
    }

    public void setImageCount(long imageCount) {
        this.imageCount = imageCount;
    }

    public long getAudioCount() {
        return audioCount;
    }

    public void setAudioCount(long audioCount) {
        this.audioCount = audioCount;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(long totalCount) {
        this.totalCount = totalCount;
    }
}
