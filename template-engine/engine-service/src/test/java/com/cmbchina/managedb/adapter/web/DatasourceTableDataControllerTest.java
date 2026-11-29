package com.cmbchina.managedb.adapter.web;

import com.cmb.bee.commons.exceptions.BizException;
import com.cmb.bee.web.support.MockBeeResponseAdvice;
import com.cmbchina.managedb.common.exception.BaseExceptionHandler;
import com.cmbchina.managedb.domain.ResourceErrorCode;
import com.cmbchina.managedb.adapter.web.controller.DatasourceTableDataController;
import com.cmbchina.managedb.adapter.web.security.ServiceKeyFilter;
import com.cmbchina.managedb.application.DatasourceTableDataService;
import com.cmbchina.managedb.adapter.web.dto.TableDataView;
import com.cmbchina.managedb.domain.TableDataPage;
import com.cmbchina.managedb.domain.TableDataQuery;
import com.cmbchina.managedb.domain.TableMetadata;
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
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证分页 JSON 合同、严格输入和服务密钥。
 */
class DatasourceTableDataControllerTest {
    private static final String APP = "12ab34cd56ef", TABLE = APP + "_orders";
    private static final String URL = "/managed-database/datasources/" + APP + "/tables/" + TABLE + "/data/run";
    private DatasourceTableDataService service;
    private ObjectMapper mapper;
    private MockMvc mvc;

    /**
     * 只装配 Controller、JSON 解析和原认证过滤器。
     */
    @BeforeEach
    void setUp() {
        service = mock(DatasourceTableDataService.class);
        mapper = new ObjectMapper().findAndRegisterModules();
        mvc = MockMvcBuilders.standaloneSetup(new DatasourceTableDataController(service, mapper))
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
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Cache-Control", "no-store")).andReturn();
        JsonNode payload = mapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(3, payload.size());
        assertEquals(expectedCode, payload.path("returnCode").asText());
        return payload;
    }

    /**
     * 缺省分页调用同一查询意图，空表保留字段和 hasMore。
     */
    @Test
    void returnsActualPageContract() throws Exception {
        when(service.query(eq(APP), eq(TABLE), any())).thenAnswer(call -> {
            TableDataQuery query = call.getArgument(2);
            assertEquals(1, query.getPageNumber());
            assertEquals(20, query.getPageSize());
            TableMetadata table = new TableMetadata(TABLE, "订单",
                    Collections.singletonList(new TableMetadata.Column("id", "bigint", false, true, true, null, "主键")));
            return new TableDataView(APP, table, query,
                    new TableDataPage(Collections.emptyList(), Collections.singletonMap("id", "TEXT"), false, false));
        });
        JsonNode payload = reply("{\"action\":\"QUERY\"}", 200, "SUC0000").path("body");
        assertEquals("SUCCEEDED", payload.path("status").asText());
        assertEquals(TABLE, payload.path("tableName").asText());
        assertEquals(1, payload.path("columns").size());
        assertEquals(0, payload.path("rows").size());
        assertFalse(payload.path("filteringSupported").asBoolean());
    }

    /**
     * 资源占用以冲突状态和原业务码返回。
     */
    @Test
    void busyTableReturnsConflict() throws Exception {
        when(service.query(eq(APP), eq(TABLE), any())).thenThrow(new BizException(ResourceErrorCode.RESOURCE_BUSY));
        JsonNode payload = reply("{\"action\":\"QUERY\"}", 409, "RESOURCE_BUSY");
        assertEquals(ResourceErrorCode.RESOURCE_BUSY.getErrorMessage(), payload.path("errorMsg").asText());
        assertTrue(payload.path("body").isNull());
    }

    /**
     * 非空预留条件返回明确不支持，不能悄悄变成无条件查询。
     */
    @Test
    void nonEmptyFilterFailsExplicitly() throws Exception {
        when(service.query(eq(APP), eq(TABLE), any())).thenAnswer(call -> {
            ((TableDataQuery)call.getArgument(2)).requireUnfiltered();
            return null;
        });
        reply("{\"action\":\"QUERY\",\"query\":{\"filter\":{\"logic\":\"AND\",\"conditions\":[{\"field\":\"leave_type\",\"operator\":\"EQ\",\"values\":[\"年假\"]}]}}}",
                400, "QUERY_FILTER_UNSUPPORTED");
    }

    /**
     * 非整数、超限、显式 null 和未知 SQL 参数在应用服务之前拒绝。
     */
    @Test
    void rejectsInvalidAndUnknownQueryFields() throws Exception {
        for (String query : Arrays.asList("{\"pageSize\":101}", "{\"pageNumber\":\"1\"}", "{\"pageSize\":1.5}", "{\"pageSize\":null}",
                "{\"sql\":\"SELECT 1\"}", "{\"filter\":null}", "null")) {
            reply("{\"action\":\"QUERY\",\"query\":" + query + "}", 400, "INVALID_ARGUMENT");
        }
        verifyNoInteractions(service);
    }

    /**
     * 服务异常只返回安全错误，不透出原始连接信息。
     */
    @Test
    void unexpectedFailureIsSanitized() throws Exception {
        when(service.query(eq(APP), eq(TABLE), any())).thenThrow(new IllegalStateException("password=private"));
        JsonNode result = reply("{\"action\":\"QUERY\"}", 500, "TABLE_DATA_QUERY_FAILED");
        assertFalse(result.toString().contains("private"));
    }

    /**
     * 鉴权失败在解析查询之前返回 401，不运行任何业务。
     */
    @Test
    void requiresServiceKey() throws Exception {
        mvc.perform(post(URL).servletPath(URL).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
}
