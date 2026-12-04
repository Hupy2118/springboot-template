package com.cmbchina.backend.runiu.application.dto;

import com.alibaba.fastjson.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 模板代码：从流程系统查询的用户信息
 * 基于 RuNiuUserDTO 复制生成，供 createSubmitTicket 模板链使用
 *
 * @author 80306488
 * @date 2026-12-03 16:11:00
 */
@Data
public class RuNiuUserDTO {
    @JsonProperty("itc_id")
    private String itcId;
    private String status;
    @JsonProperty("org_path")
    private String orgPath;
    @JSONField(name = "chname")
    private String name;
    @JsonProperty("sap_id")
    private String sapId;
    @JsonProperty("online_status")
    private String onlineStatus;
    @JsonProperty("org_id")
    private String orgId;
    private String username;
    private String source;
    private String job;
    @JsonProperty("yst_id")
    private String ystId;
}

