package com.cmbchina.backend.runiu.infrastructure.po;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.cmbchina.basic.common.entity.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
/**
 * 模板代码：流程系统工单详情表PO
 * 基于 RuNiuTicketPO 裁剪生成，仅保留 id、ticketId、ticketSn、status 字段，
 * 公共字段仍继承工程内 BaseEntity
 *
 * @author 80306488
 * @date 2026-12-03 17:15:00
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
@TableName(value = "runiu_task", autoResultMap = true)
public class RuNiuTicketPO extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Integer id;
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
}

