package com.cmbchina.update.application;

import com.cmbchina.update.adapter.web.dto.AppUpdateRequest;
import com.cmbchina.update.adapter.web.dto.AppUpdateResponse;
import com.cmbchina.update.infrastructure.config.AppUpdateProperties;
import com.cmbchina.common.exception.ServiceException;
import com.cmbchina.update.domain.SemanticVersion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URI;

/**
 * Stateless app update policy, independent of template capabilities and state.
 */
@Service
@RequiredArgsConstructor
public class AppUpdateService {

    private final AppUpdateProperties properties;

    /**
     * 兼容单参调用，默认按 windows 平台计算更新目录。
     */
    public AppUpdateResponse check(String currentVersion) {
        return check(currentVersion, AppUpdateRequest.PLATFORM_WINDOWS);
    }

    /**
     * 当前版本与目标版本的 SemVer 优先级不同时，按目标平台返回对应 CDN 版本目录。
     */
    public AppUpdateResponse check(String currentVersion, String platform) {
        SemanticVersion current;
        try {
            current = SemanticVersion.parse(currentVersion);
        } catch (IllegalArgumentException exception) {
            throw new ServiceException("BAD_REQUEST", "currentVersion must be valid SemVer 2.0.0", 400);
        }
        String normalizedPlatform = platform == null ? AppUpdateRequest.PLATFORM_WINDOWS : platform;
        if (!AppUpdateRequest.PLATFORM_WINDOWS.equals(normalizedPlatform)
                && !AppUpdateRequest.PLATFORM_LINUX.equals(normalizedPlatform)) {
            throw new ServiceException("BAD_REQUEST", "platform must be windows or linux", 400);
        }
        if (!properties.isConfigured()) {
            throw new ServiceException("APP_UPDATE_UNAVAILABLE", "app update release is not configured", 503);
        }
        String baseUrl;
        if (AppUpdateRequest.PLATFORM_LINUX.equals(normalizedPlatform)) {
            if (!properties.isUosConfigured()) {
                throw new ServiceException("APP_UPDATE_UNAVAILABLE", "UOS app update release is not configured", 503);
            }
            baseUrl = properties.getAppDownloadUrlUOS();
        } else {
            baseUrl = properties.getAppDownloadUrl();
        }
        String targetVersion = properties.getLatestAppVersion();
        SemanticVersion target = SemanticVersion.parse(targetVersion);
        boolean available = current.compareTo(target) != 0;
        String downloadUrl = available ? versionDirectory(baseUrl, targetVersion) : null;
        return new AppUpdateResponse(available, targetVersion, downloadUrl);
    }

    /** 将已校验的版本号追加到原始路径，保留 URL 各部分的编码。 */
    private static String versionDirectory(String baseUrl, String version) {
        URI base = URI.create(baseUrl);
        String path = base.getRawPath();
        StringBuilder url = new StringBuilder(base.getScheme()).append("://")
                .append(base.getRawAuthority()).append(path);
        if (!path.endsWith("/")) url.append('/');
        url.append(version).append('/');
        if (base.getRawQuery() != null) url.append('?').append(base.getRawQuery());
        if (base.getRawFragment() != null) url.append('#').append(base.getRawFragment());
        return url.toString();
    }
}
