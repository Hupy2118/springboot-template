package com.cmbchina.backend.runiu.application.assembler;
import com.cmbchina.backend.runiu.application.dto.CreateRuNiuTicketResp;
import com.cmbchina.backend.runiu.domain.RuNiuTicket;
import com.cmbchina.backend.runiu.application.dto.RuNiuTicketCreateReq;
import com.cmbchina.backend.runiu.application.dto.RuNiuTicketDTO;
import com.cmbchina.backend.runiu.domain.XcodeBasicRuNiuTicketStatusEnum;
import org.springframework.stereotype.Component;
/**
 * 模板代码：RuNiuClient 转换类
 * 基于 RuNiuAssembler 裁剪生成，仅保留 createSubmitTicket 依赖链所需转换方法
 *
 * @author 80306488
 * @date 2026-12-03 16:11:00
 */
@Component
public class RuNiuAssembler {
    public RuNiuTicketDTO convertCreateRuNiuTicketResp2RuNiuTicketDTO(CreateRuNiuTicketResp resp) {
        if (resp == null || resp.getData() == null) {
            return new RuNiuTicketDTO();
        }
        CreateRuNiuTicketResp.RuNiuTicketRespInfo ticketInfo = resp.getData();
        RuNiuTicketDTO ruNiuTicketDTO = new RuNiuTicketDTO();
        ruNiuTicketDTO.setTicketId(ticketInfo.getId());
        ruNiuTicketDTO.setTicketSn(ticketInfo.getSn());
        ruNiuTicketDTO.setStatus(XcodeBasicRuNiuTicketStatusEnum.getStatus(ticketInfo.getCurrentStatus()));
        return ruNiuTicketDTO;
    }
    public RuNiuTicket formRuNiuTicketDO(RuNiuTicketDTO dto, RuNiuTicketCreateReq request) {
        if (dto == null) {
            return new RuNiuTicket();
        }
        RuNiuTicket ticketDO = new RuNiuTicket();
        ticketDO.setTicketId(dto.getTicketId());
        ticketDO.setTicketSn(dto.getTicketSn());
        ticketDO.setStatus(dto.getStatus());
        return ticketDO;
    }
}

