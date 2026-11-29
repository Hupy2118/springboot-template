package com.cmbchina.managedb.adapter.web;

import com.cmb.bee.commons.exceptions.BizException;
import com.cmb.bee.web.support.MockBeeResponseAdvice;
import com.cmbchina.managedb.domain.Actor;

import com.cmbchina.managedb.adapter.web.controller.ResourceCleanupController;
import com.cmbchina.managedb.adapter.web.security.ServiceKeyFilter;
import com.cmbchina.managedb.application.CleanupConfirmation;
import com.cmbchina.managedb.application.ResourceCleanupService;
import com.cmbchina.managedb.adapter.web.dto.ResourceCleanupPreview;
import com.cmbchina.managedb.common.exception.BaseExceptionHandler;
import com.cmbchina.managedb.domain.ResourceErrorCode;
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

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证清理 API 的 JSON 回执、明确错误和服务密钥。
 */
class ResourceCleanupControllerTest {
    private static final String APP = "12ab34cd56ef", URL = "/managed-database/datasources/" + APP + "/cleanup/run";
    private ResourceCleanupService service;
    private MockMvc mvc;
    private ObjectMapper mapper;

    /**
     * 只装配协议和过滤器，不启动应用、不连接数据库。
     */
    @BeforeEach
    void setUp() {
        service = mock(ResourceCleanupService.class);
        mapper = new ObjectMapper().findAndRegisterModules();
        mvc = MockMvcBuilders.standaloneSetup(new ResourceCleanupController(service))
                .setControllerAdvice(new BaseExceptionHandler(), new MockBeeResponseAdvice())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(mapper)).addFilters(new ServiceKeyFilter("test-only-key", mapper))
                .build();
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
     * 预览仅返回确认清单，不触发清理提交。
     */
    @Test
    void previewsWithoutMutation() throws Exception {
        when(service.preview(APP, "DATASOURCE", null)).thenReturn(
                new ResourceCleanupPreview(APP, "DATASOURCE", Collections.singletonList("orders"), String.join("", Collections.nCopies(64, "a"))));
        JsonNode preview = reply("{\"action\":\"PREVIEW\",\"scope\":\"DATASOURCE\"}", 200, "SUC0000").path("body");
        assertEquals("orders", preview.path("tableNames").get(0).asText());
        assertEquals(64, preview.path("previewHash").asText().length());
        verify(service).preview(APP, "DATASOURCE", null);
        verifyNoMoreInteractions(service);
    }

    /**
     * 业务拒绝返回原业务码和相应 HTTP 状态。
     */
    @Test
    void businessFailureReturnsJsonError() throws Exception {
        when(service.confirm(eq(APP), eq("DATASOURCE"), isNull(),
                any(CleanupConfirmation.class), eq(Actor.system()))).thenThrow(
                new BizException(ResourceErrorCode.INVALID_ARGUMENT));
        JsonNode result = reply("{\"action\":\"CONFIRM\",\"scope\":\"DATASOURCE\",\"previewHash\":\"x\"}",
                400, "INVALID_ARGUMENT");
        assertTrue(result.path("body").isNull());
    }

    /**
     * 操作 ID 溢出和非法格式在协议边界拒绝，不能查任意记录。
     */
    @Test
    void rejectsInvalidOperationId() throws Exception {
        reply("{\"action\":\"STATUS\",\"operationId\":\"9999999999999999999\"}", 400, "INVALID_ARGUMENT");
        verifyNoInteractions(service);
    }

    /**
     * 认证失败发生在业务用例之前。
     */
    @Test
    void requiresServiceKey() throws Exception {
        mvc.perform(post(URL).servletPath(URL).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
}
