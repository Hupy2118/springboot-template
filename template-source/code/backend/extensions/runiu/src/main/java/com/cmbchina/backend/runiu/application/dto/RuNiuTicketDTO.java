package com.cmbchina.backend.runiu.application.dto;

import lombok.Data;

/**
 * 模板代码：流程系统工单信息DTO
 * 基于 RuNiuTicketDTO 复制生成，供 createSubmitTicket 模板链使用
 *
 * @author 80306488
 * @date 2026-12-03 16:11:00
 */
@Data
public class RuNiuTicketDTO {
    /**
     * 工单号
     */
    private Integer ticketId;
    /**
     * 工单sn号
     */
    private String ticketSn;
    /**
     * 流程系统工单处理状态
     */
    private Integer status;

    public boolean isNotEmpty() {
        return this.getTicketId() != null && this.status != null;
    }
}

