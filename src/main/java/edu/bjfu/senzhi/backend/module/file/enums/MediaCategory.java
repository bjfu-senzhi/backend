package edu.bjfu.senzhi.backend.module.file.enums;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 介质分类，取值与 sys_file.media_category 一致。
 */
public enum MediaCategory {

    IMAGE("IMAGE"),
    AUDIO("AUDIO"),
    DOC("DOC"),
    OTHER("OTHER");

    private static final Map<String, MediaCategory> CODE_MAP = Collections.unmodifiableMap(
            Arrays.stream(values()).collect(Collectors.toMap(MediaCategory::getCode, Function.identity())));

    private final String code;

    MediaCategory(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static MediaCategory fromCode(String code) {
        return code == null ? null : CODE_MAP.get(code);
    }
}
