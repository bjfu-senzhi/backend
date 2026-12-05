package edu.bjfu.senzhi.backend.module.identify.enums;

/**
 * 识别引擎类型。
 *
 * <p>MOCK 表示本地可复现的模拟引擎，结果必须带 mock_flag=1 并由前端显著标注；
 * REMOTE 预留给 OpenAI 兼容的视觉/音频接口，接入时不得把 API Key 写进日志或返回前端。</p>
 */
public enum IdentifyEngine {

    MOCK("MOCK", "本地模拟", true),
    REMOTE("REMOTE", "外部接口", false);

    private final String code;
    private final String displayName;
    private final boolean mock;

    IdentifyEngine(String code, String displayName, boolean mock) {
        this.code = code;
        this.displayName = displayName;
        this.mock = mock;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isMock() {
        return mock;
    }

    public static IdentifyEngine fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (IdentifyEngine engine : values()) {
            if (engine.code.equals(code)) {
                return engine;
            }
        }
        return null;
    }
}
