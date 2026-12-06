package edu.bjfu.senzhi.backend.module.community.vo;

public class LikeResultVO {
    private final boolean liked;
    private final long likeCount;

    public LikeResultVO(boolean liked, long likeCount) {
        this.liked = liked;
        this.likeCount = likeCount;
    }

    public boolean isLiked() { return liked; }
    public long getLikeCount() { return likeCount; }
}
