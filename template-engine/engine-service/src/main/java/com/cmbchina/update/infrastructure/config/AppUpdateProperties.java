package com.cmbchina.update.infrastructure.config;

import com.cmbchina.update.domain.SemanticVersion;
import lombok.Data;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Optional app release configuration; a supplied release must be complete and valid.
 */
@Data
@ConfigurationProperties(prefix = "devagentstudio.app-update")
public class AppUpdateProperties implements InitializingBean {
    private String latestAppVersion;
    private String appDownloadUrl;
    private String appDownloadUrlUOS;

    /**
     * Missing settings disable checks without preventing template engine startup.
     */
    public boolean isConfigured() {
        return latestAppVersion != null && appDownloadUrl != null;
    }

    /**
     * 是否已配置 UOS/Linux 端 CDN 根地址（依赖基础发布版本同时生效）。
     */
    public boolean isUosConfigured() {
        return isConfigured() && appDownloadUrlUOS != null;
    }

    /**
     * Rejects partial or malformed release settings during Spring bean initialization.
     */
    @Override
    public void afterPropertiesSet() {
        if (missing(latestAppVersion) && missing(appDownloadUrl) && missing(appDownloadUrlUOS)) {
            latestAppVersion = null;
            appDownloadUrl = null;
            appDownloadUrlUOS = null;
            return;
        }
        if (!isConfigured()) {
            throw new IllegalArgumentException("devagentstudio.app-update requires both latestAppVersion and appDownloadUrl");
        }
        try {
            SemanticVersion.parse(latestAppVersion);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("devagentstudio.app-update.latestAppVersion must be valid SemVer 2.0.0", exception);
        }
        validateHttpUrl(appDownloadUrl, "appDownloadUrl");
        if (missing(appDownloadUrlUOS)) {
            appDownloadUrlUOS = null;
        } else {
            validateHttpUrl(appDownloadUrlUOS, "appDownloadUrlUOS");
        }
    }

    /**
     * 校验 CDN 根地址必须为包含 host 的绝对 HTTP/HTTPS URL。
     */
    private static void validateHttpUrl(String rawUrl, String propertyName) {
        try {
            URI url = new URI(rawUrl);
            if ((!"https".equalsIgnoreCase(url.getScheme()) && !"http".equalsIgnoreCase(url.getScheme())) || url.getHost() == null) {
                throw new URISyntaxException(rawUrl, "HTTP(S) host required");
            }
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("devagentstudio.app-update." + propertyName + " must be an absolute HTTP(S) URL with a host", exception);
        }
    }

    private static boolean missing(String value) {
        return value == null || value.isEmpty();
    }
}
