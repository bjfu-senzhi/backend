package edu.bjfu.senzhi.backend.module.fieldexec.enums;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 位置来源枚举（任务书要求：坐标必须标注来源）。
 *
 * <p>只有 GPS_SYSTEM 且未经人工补位的记录才算 GPS 实测；
 * 地图选点、手工输入、测试模拟一律不得标记为 GPS 实测或自动判到达。</p>
 */
public enum LocationSource {
    GPS_SYSTEM("GPS_SYSTEM", "设备GPS/系统定位"),
    MAP_PICK("MAP_PICK", "地图选点"),
    MANUAL("MANUAL", "手工输入"),
    SIMULATED("SIMULATED", "测试模拟");

    private static final Map<String, LocationSource> CODE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(LocationSource::getCode, Function.identity()));

    private final String code;
    private final String displayName;

    LocationSource(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static LocationSource fromCode(String code) {
        return code == null ? null : CODE_MAP.get(code);
    }

    /** 是否属于 GPS 实测来源（还需结合未被人工补位判断）。 */
    public boolean isGpsSource() {
        return this == GPS_SYSTEM;
    }
}
