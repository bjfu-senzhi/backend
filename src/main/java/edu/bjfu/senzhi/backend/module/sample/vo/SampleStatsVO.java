package edu.bjfu.senzhi.backend.module.sample.vo;

import java.util.List;

/**
 * 样本统计汇总。
 *
 * <p>统计口径：只计 is_deleted=0 的有效样本，一份媒体只按一条样本计数，
 * 识别任务与上传动作本身不计入样本数。</p>
 */
public class SampleStatsVO {

    private long totalCount;
    private long imageCount;
    private long audioCount;
    /** 待鉴定样本数（species_id 为空）。 */
    private long pendingCount;
    /** 按物种聚合的明细，含待鉴定（speciesId 为空）一行。 */
    private List<SpeciesSampleStatVO> speciesStats;

    public long getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(long totalCount) {
        this.totalCount = totalCount;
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

    public long getPendingCount() {
        return pendingCount;
    }

    public void setPendingCount(long pendingCount) {
        this.pendingCount = pendingCount;
    }

    public List<SpeciesSampleStatVO> getSpeciesStats() {
        return speciesStats;
    }

    public void setSpeciesStats(List<SpeciesSampleStatVO> speciesStats) {
        this.speciesStats = speciesStats;
    }
}
