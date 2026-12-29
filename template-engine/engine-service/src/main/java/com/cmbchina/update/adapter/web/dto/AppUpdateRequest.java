package com.cmbchina.update.adapter.web.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.Getter;

import java.util.Iterator;

/**
 * Exact request object; rejects unknown fields and Jackson scalar coercion.
 */
@Getter
public class AppUpdateRequest {

    public static final String PLATFORM_WINDOWS = "windows";
    public static final String PLATFORM_LINUX = "linux";

    private final String currentVersion;
    private final String platform;

    /**
     * 解析包含必填 currentVersion 与可选 platform（默认 windows）的严格 JSON 对象。
     */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public AppUpdateRequest(JsonNode value) {
        if (value == null || !value.isObject()) {
            throw new IllegalArgumentException("request must be a JSON object");
        }
        Iterator<String> fieldNames = value.fieldNames();
        while (fieldNames.hasNext()) {
            String field = fieldNames.next();
            if (!"currentVersion".equals(field) && !"platform".equals(field)) {
                throw new IllegalArgumentException("request supports only currentVersion and optional platform");
            }
        }
        JsonNode versionNode = value.get("currentVersion");
        if (versionNode == null || !versionNode.isTextual()) {
            throw new IllegalArgumentException("currentVersion must be a string");
        }
        // 未传 platform 时默认按 windows 处理，以兼容旧版 Windows/macOS 客户端。
        JsonNode platformNode = value.get("platform");
        if (platformNode == null) {
            platform = PLATFORM_WINDOWS;
        } else {
            if (!platformNode.isTextual()) {
                throw new IllegalArgumentException("platform must be a string");
            }
            String rawPlatform = platformNode.textValue();
            if (!PLATFORM_WINDOWS.equals(rawPlatform) && !PLATFORM_LINUX.equals(rawPlatform)) {
                throw new IllegalArgumentException("platform must be windows or linux");
            }
            platform = rawPlatform;
        }
        currentVersion = versionNode.textValue();
    }
}
