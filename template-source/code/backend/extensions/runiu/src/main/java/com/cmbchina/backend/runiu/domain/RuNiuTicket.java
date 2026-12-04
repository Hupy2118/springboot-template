package com.cmbchina.backend.runiu.domain;
import lombok.Data;
/**
 * 模板代码：流程系统工单领域对象
 * 基于 RuNiuTicket 裁剪生成，仅保留 ticketId、ticketSn、status 三个字段
 *
 * @author 80306488
 * @date 2026-12-03 17:06:00
 */
@Data
public class RuNiuTicket {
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
    public void updateStatus(Integer status) {
        this.status = status;
    }
}

