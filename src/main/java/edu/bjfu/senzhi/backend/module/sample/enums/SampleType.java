package edu.bjfu.senzhi.backend.module.sample.enums;

/**
 * 样本介质类型，与 bio_species_sample.sample_type 对应。
 */
public enum SampleType {

    IMAGE("IMAGE", "图像"),
    AUDIO("AUDIO", "音频");

    private final String code;
    private final String displayName;

    SampleType(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static SampleType fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (SampleType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }

    public static boolean isValid(String code) {
        return fromCode(code) != null;
    }
}
