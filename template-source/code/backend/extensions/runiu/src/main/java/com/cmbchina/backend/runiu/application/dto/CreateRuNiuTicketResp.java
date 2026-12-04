package com.cmbchina.backend.runiu.application.dto;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
/**
 * 模板代码：创建流程系统工单响应体
 * 基于 CreateRuNiuTicketResp 复制生成，供 createSubmitTicket 模板链使用
 *
 * @author 80306488
 * @date 2026-12-03 16:11:00
 */
@Data
public class CreateRuNiuTicketResp {
    /**
     * 返回信息
     */
    private String message;
    /**
     * 返回状态码
     */
    private String code;
    /**
     * 成功状态
     */
    private Boolean result;
    /**
     * 返回数据
     */
    private RuNiuTicketRespInfo data;

    @Data
    public static class RuNiuTicketRespInfo {
        /**
         * 新建工单的id
         */
        private Integer id;
        /**
         * 工单sn号
         */
        private String sn;
        /**
         * 工单当前状态
         */
        @JsonProperty("current_status")
        private String currentStatus;
        /**
         * 创建时间
         */
        @JsonProperty("creator_at")
        private String creatorAt;
        /**
         * 结束时间
         */
        @JsonProperty("end_at")
        private String endAt;
    }
}