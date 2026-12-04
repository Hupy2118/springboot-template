package com.cmbchina.backend.runiu.domain.repository;
import com.cmbchina.backend.runiu.domain.RuNiuTicket;
/**
 * 模板代码：流程系统工单存储接口
 * 基于 RuNiuTicketRepository 裁剪生成，仅保留 createRuNiuTicket 依赖链所需的 save 方法
 * 实际使用时请按项目持久化框架（如 MyBatis-Plus IService）自行扩展实现
 *
 * @author 80306488
 * @date 2026-12-03 17:06:00
 */
public interface RuNiuTicketRepository {
    /**
     * 保存流程系统工单
     *
     * @param ticketDO 工单领域对象
     * @return 保存后的工单领域对象
     */
    RuNiuTicket save(RuNiuTicket ticketDO);
}

