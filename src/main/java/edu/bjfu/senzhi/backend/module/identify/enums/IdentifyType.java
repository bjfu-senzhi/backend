package edu.bjfu.senzhi.backend.module.identify.enums;

/**
 * 识别任务类型。
 *
 * <p>与 ai_identify_task.identify_type 字段取值一一对应，同时约定每种类型要求的上传介质，
 * 供 Service 层在创建任务时做“图片任务不能传音频”之类的前置校验。</p>
 */
public enum IdentifyType {

    /** 动物识别：上传图片，返回候选物种。 */
    ANIMAL("ANIMAL", "动物识别", "IMAGE"),

    /** 植物识别：上传图片，返回候选物种，需关联真实物种 ID。 */
    PLANT("PLANT", "植物识别", "IMAGE"),

    /** 动物个体比对：上传图片，返回个体编号。 */
    INDIVIDUAL("INDIVIDUAL", "个体比对", "IMAGE"),

    /** 无人机计数：上传航拍图，返回目标数量与矩形框。 */
    DRONE_COUNT("DRONE_COUNT", "无人机计数", "IMAGE"),

    /** 声音辨识：上传音频，返回候选物种与分值。 */
    AUDIO("AUDIO", "声音辨识", "AUDIO");

    private final String code;
    private final String displayName;
    private final String mediaCategory;

    IdentifyType(String code, String displayName, String mediaCategory) {
        this.code = code;
        this.displayName = displayName;
        this.mediaCategory = mediaCategory;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * 该识别类型要求的媒体介质分类，与 sys_file.media_category 取值一致（IMAGE / AUDIO）。
     */
    public String getMediaCategory() {
        return mediaCategory;
    }

    public static IdentifyType fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (IdentifyType type : values()) {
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
