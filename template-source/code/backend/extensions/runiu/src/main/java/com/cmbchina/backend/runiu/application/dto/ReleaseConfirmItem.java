

package com.cmbchina.backend.runiu.application.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

/**
 * 模板代码：日间发布确认项
 * 基于 ReleaseConfirmItem 复制生成，供 createSubmitTicket 模板链使用
 *
 * @author 80306488
 * @date 2026-12-03 16:11:00
 */
@Data
@Builder
public class ReleaseConfirmItem {
    private String key;
    private Object value;
    /**
     * 是否展示
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("display_field")
    private Boolean displayField;
}