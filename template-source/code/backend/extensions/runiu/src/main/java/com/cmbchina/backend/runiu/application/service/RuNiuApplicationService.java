package com.cmbchina.backend.runiu.application.service;
import com.cmbchina.backend.runiu.application.assembler.RuNiuAssembler;
import com.cmbchina.backend.runiu.domain.support.RuNiuClient;
import com.cmbchina.backend.runiu.domain.RuNiuTicket;
import com.cmbchina.backend.runiu.application.dto.RuNiuTicketCreateReq;
import com.cmbchina.backend.runiu.application.dto.RuNiuTicketDTO;
import com.cmbchina.backend.runiu.domain.repository.RuNiuTicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
/**
 * 模板代码：流程系统应用服务
 * 基于 RuNiuApplicationService 裁剪生成，仅保留 createRuNiuTicket 方法
 *
 * @author 80306488
 * @date 2026-12-03 17:06:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RuNiuApplicationService {
    private final RuNiuClient ruNiuClient;
    private final RuNiuTicketRepository ruNiuTicketRepository;
    private final RuNiuAssembler ruNiuAssembler;
    /**
     * 创建流程系统工单
     *
     * @param request 创建请求
     * @return 流程系统工单信息
     */
    public RuNiuTicketDTO createRuNiuTicket(final RuNiuTicketCreateReq request) {
        // 1.构建流程系统工单
        RuNiuTicketDTO submitTicket = ruNiuClient.createSubmitTicket(request.getFields(), request.getRelatedKey());
        RuNiuTicket ruNiuTicket = ruNiuAssembler.formRuNiuTicketDO(submitTicket, request);
        // 2.保存请求所携带的业务数据
        ruNiuTicketRepository.save(ruNiuTicket);
        log.info("发起流程系统工单任务{},响应结果为{}", request, submitTicket);
        // 3.返回流程系统工单信息
        return submitTicket;
    }
}

