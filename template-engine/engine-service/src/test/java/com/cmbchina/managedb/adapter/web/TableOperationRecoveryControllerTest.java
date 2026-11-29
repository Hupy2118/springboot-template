package com.cmbchina.managedb.adapter.web;

import com.cmb.bee.commons.exceptions.BizException;
import com.cmb.bee.web.support.MockBeeResponseAdvice;
import com.cmbchina.managedb.domain.Actor;

import com.cmbchina.managedb.adapter.web.controller.TableOperationRecoveryController;
import com.cmbchina.managedb.adapter.web.security.ServiceKeyFilter;
import com.cmbchina.managedb.application.TableOperationRecoveryService;
import com.cmbchina.managedb.application.TableOperationService;
import com.cmbchina.managedb.adapter.web.dto.TableOperationView;
import com.cmbchina.managedb.common.exception.BaseExceptionHandler;
import com.cmbchina.managedb.domain.ResourceErrorCode;
import com.cmbchina.managedb.domain.TableOperation;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证 JSON 确认信息、持久化处置状态和服务密钥。
 */
class TableOperationRecoveryControllerTest {
    private static final String APP = "b0ddb23acc91";
    private static final String URL = "/managed-database/datasources/" + APP + "/table-operations/101/recovery";
    private TableOperationRecoveryService recovery;
    private TableOperationService operations;
    private MockMvc mvc;
    private ObjectMapper mapper;

    /**
     * 仅装配协议和过滤器，不启动服务或连接数据库。
     */
    @BeforeEach
    void setUp() {
        recovery = mock(TableOperationRecoveryService.class);
        operations = mock(TableOperationService.class);
        mapper = new ObjectMapper().findAndRegisterModules();
        mvc = MockMvcBuilders.standaloneSetup(new TableOperationRecoveryController(recovery, operations))
                .setControllerAdvice(new BaseExceptionHandler(), new MockBeeResponseAdvice())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(mapper))
                .addFilters(new ServiceKeyFilter("test-only-key", mapper)).build();
    }

    /**
     * 读取一次 JSON 响应，校验 Bee 包装和 HTTP 状态。
     */
    private JsonNode reply(String props, int expectedStatus, String expectedCode) throws Exception {
        MvcResult result = mvc.perform(post(URL).servletPath(URL).header("Authorization", "Bearer test-only-key")
                        .contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON)
                        .content("{\"forwardedProps\":" + props + "}"))
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)).andReturn();
        JsonNode payload = mapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(3, payload.size());
        assertEquals(expectedCode, payload.path("returnCode").asText());
        return payload;
    }

    /**
     * 预览只展示确认信息，不能申请或释放。
     */
    @Test
    void previewRequiresConfirmationWithoutMutation() throws Exception {
        TableOperation op = TableOperation.start(101L, APP, 1L, "orders", "CREATE TABLE orders(id bigint)", TableOperation.Mode.CREATE, false, Actor.system());
        when(operations.detail(APP, 101L)).thenReturn(new TableOperationView(op));
        JsonNode preview = reply("{\"action\":\"PREVIEW\"}", 200, "SUC0000").path("body");
        assertTrue(preview.path("confirmationRequired").asBoolean());
        assertTrue(preview.path("message").isTextual());
        assertEquals("101", preview.path("operation").path("operationId").asText());
        verifyNoInteractions(recovery);
    }

    /**
     * UNKNOWN 申请受理仍显示人工待处置，不误报占用已释放。
     */
    @Test
    void confirmedUnknownShowsManualRequired() throws Exception {
        TableOperation op = TableOperation.start(101L, APP, 1L, "orders", "CREATE TABLE orders(id bigint)", TableOperation.Mode.CREATE, false, Actor.system());
        op.finish(TableOperation.Status.UNKNOWN, "EXECUTION_UNKNOWN");
        op.requestAbandon("停止", Actor.system());
        when(recovery.requestAbandon(APP, 101L, "停止", true, Actor.system())).thenReturn(new TableOperationView(op));
        JsonNode operation = reply("{\"action\":\"CONFIRM\",\"reason\":\"停止\",\"confirmed\":true}", 200, "SUC0000").path("body");
        assertEquals("MANUAL_REQUIRED", operation.path("executionResult").path("recoveryState").asText());
    }

    /**
     * 拒绝申请时返回明确 JSON 错误。
     */
    @Test
    void rejectedConfirmationReturnsJsonError() throws Exception {
        when(recovery.requestAbandon(APP, 101L, "停止", false, Actor.system())).thenThrow(new BizException(ResourceErrorCode.INVALID_ARGUMENT));
        JsonNode result = reply("{\"action\":\"CONFIRM\",\"reason\":\"停止\"}", 400, "INVALID_ARGUMENT");
        assertTrue(result.path("body").isNull());
    }

    /**
     * 未认证请求在进入处置用例前被拒绝。
     */
    @Test
    void credentialsAreRequired() throws Exception {
        mvc.perform(post(URL).servletPath(URL).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(recovery, operations);
    }
}
