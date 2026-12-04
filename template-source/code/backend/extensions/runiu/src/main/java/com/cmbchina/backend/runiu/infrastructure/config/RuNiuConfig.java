package com.cmbchina.backend.runiu.infrastructure.config;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
/**
 * 模板代码：对接流程系统创建提交工单相关的配置项
 * 基于 RuNiuConfig 裁剪生成，仅保留 createSubmitTicket 依赖链所需配置
 *
 * @author 80306488
 * @date 2026-12-03 16:11:00
 */
@Data
@Component
@ConfigurationProperties(prefix = "runiu.template")
public class RuNiuConfig {
    /**
     * 流程系统创建工单URL
     */
    private String createRuNiuTicketUrl;
    /**
     * 流程系统查询用户信息URL
     */
    private String queryUserUrl;
}

