package com.cmbchina.versioneffort.application;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/** 保存单个应用版本首次确认推送时的耗时。 */
@Value
public class VersionEffort {
    private static final Pattern PERSON_DAYS = Pattern.compile("[0-9]{1,9}(?:\\.[05])?");
    private static final Pattern BEIJING_TIME = Pattern.compile(
            "[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}\\.[0-9]{3}\\+08:00");

    String applicationId;
    String versionKey;
    String releaseType;
    BigDecimal studioPersonDays;
    BigDecimal baselinePersonDays;
    String baselineMethod;
    LocalDateTime publishedAt;

    /** 在数据库精度转换前校验上报的原始值。 */
    public static VersionEffort parse(JsonNode input) {
        if (!input.isObject() || input.size() != 8 || !"record".equals(input.path("action").textValue())) {
            throw new IllegalArgumentException("版本耗时请求必须包含记录动作及全部字段。");
        }
        String releaseType = text(input, "releaseType", 16);
        if (!"initial".equals(releaseType) && !"iteration".equals(releaseType)) {
            throw new IllegalArgumentException("版本类型必须为首版或迭代。");
        }
        String baselineMethod = text(input, "baselineMethod", 16);
        if (!"traditional".equals(baselineMethod) && !"low_code".equals(baselineMethod)) {
            throw new IllegalArgumentException("以往开发方式必须为传统编码或低代码。");
        }
        return new VersionEffort(
                text(input, "applicationId", 128),
                text(input, "versionKey", 255),
                releaseType,
                personDays(input, "studioPersonDays"),
                personDays(input, "baselinePersonDays"),
                baselineMethod,
                publishedAt(input));
    }

    /** 只接受非空文本并按字符限制数据库字段长度。 */
    private static String text(JsonNode input, String key, int limit) {
        String value = input.path(key).textValue();
        if (value == null || value.isEmpty() || !value.equals(value.trim())
                || value.codePointCount(0, value.length()) > limit
                || value.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("版本耗时字段无效：" + key);
        }
        return value;
    }

    /** 只接受正整数或末位为 .0、.5 的一位小数。 */
    private static BigDecimal personDays(JsonNode input, String key) {
        String raw = text(input, key, 11);
        if (!PERSON_DAYS.matcher(raw).matches()) {
            throw new IllegalArgumentException("请输入以 0.5 为单位的人天。");
        }
        BigDecimal value = new BigDecimal(raw).setScale(1);
        if (value.signum() <= 0) {
            throw new IllegalArgumentException("开发耗时最小为 0.5 人天。");
        }
        return value;
    }

    /** 显式验证北京时间偏移，并把钟面时间原样保存到 DATETIME(3)。 */
    private static LocalDateTime publishedAt(JsonNode input) {
        String raw = text(input, "publishedAt", 29);
        if (!BEIJING_TIME.matcher(raw).matches()) {
            throw new IllegalArgumentException("推送确认时间必须为毫秒精度的北京时间。");
        }
        try {
            LocalDateTime value = OffsetDateTime.parse(raw).toLocalDateTime();
            if (value.getYear() >= 1000) {
                return value;
            }
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("推送确认时间无效。", exception);
        }
        throw new IllegalArgumentException("推送确认时间无效。");
    }
}
