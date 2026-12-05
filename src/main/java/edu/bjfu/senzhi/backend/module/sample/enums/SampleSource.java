package edu.bjfu.senzhi.backend.module.sample.enums;

/**
 * 样本来源，与 bio_species_sample.source_type 对应。
 */
public enum SampleSource {

    /** 直接上传样本。 */
    UPLOAD("UPLOAD", "直接上传"),
    /** 由识别任务“保存观察/转存样本”产生。 */
    IDENTIFY("IDENTIFY", "识别转存"),
    /** 由 M8 现场观察转存产生。 */
    OBSERVATION("OBSERVATION", "观察转存");

    private final String code;
    private final String displayName;

    SampleSource(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static SampleSource fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (SampleSource source : values()) {
            if (source.code.equals(code)) {
                return source;
            }
        }
        return null;
    }

    public static boolean isValid(String code) {
        return fromCode(code) != null;
    }
}
