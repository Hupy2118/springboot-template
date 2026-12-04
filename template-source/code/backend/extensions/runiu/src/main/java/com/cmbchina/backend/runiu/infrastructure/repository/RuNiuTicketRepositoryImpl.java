package com.cmbchina.backend.runiu.infrastructure.repository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cmbchina.backend.runiu.domain.RuNiuTicket;
import com.cmbchina.backend.runiu.domain.repository.RuNiuTicketRepository;
import com.cmbchina.backend.runiu.infrastructure.mapper.RuNiuTicketMapper;
import com.cmbchina.backend.runiu.infrastructure.po.RuNiuTicketPO;
import org.springframework.stereotype.Component;
/**
 * 模板代码：流程系统工单存储实现
 * 基于 RuNiuTicketRepositoryImpl 裁剪生成，仅保留 createRuNiuTicket 依赖链所需的 save 方法，
 * 字段转换与裁剪后的 RuNiuTicket（仅 ticketId/ticketSn/status）保持一致
 *
 * @author 80306488
 * @date 2026-12-03 17:15:00
 */
@Component
public class RuNiuTicketRepositoryImpl extends ServiceImpl<RuNiuTicketMapper, RuNiuTicketPO> implements RuNiuTicketRepository {
    @Override
    public RuNiuTicket save(RuNiuTicket ticketDO) {
        RuNiuTicketPO po = convert2RuNiuTicketPO(ticketDO);
        this.saveOrUpdate(po);
        return ticketDO;
    }
    public RuNiuTicketPO convert2RuNiuTicketPO(RuNiuTicket ticketDO) {
        if (ticketDO == null) {
            return new RuNiuTicketPO();
        }
        RuNiuTicketPO po = new RuNiuTicketPO();
        po.setStatus(ticketDO.getStatus());
        po.setTicketId(ticketDO.getTicketId());
        po.setTicketSn(ticketDO.getTicketSn());
        return po;
    }
}



