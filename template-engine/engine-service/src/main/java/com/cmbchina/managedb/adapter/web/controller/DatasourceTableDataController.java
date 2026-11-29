package com.cmbchina.managedb.adapter.web.controller;

import com.cmb.bee.commons.exceptions.BizException;
import com.cmb.bee.web.annotations.BeeResponseBody;
import com.cmbchina.managedb.adapter.web.dto.TableDataRequest;
import com.cmbchina.managedb.adapter.web.dto.TableDataView;
import com.cmbchina.managedb.application.DatasourceTableDataService;
import com.cmbchina.managedb.domain.ResourceErrorCode;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;

/**
 * 受服务密钥保护的表数据分页查询入口。
 */
@RestController
@BeeResponseBody
@RequiredArgsConstructor
public class DatasourceTableDataController {
    private final DatasourceTableDataService data;
    private final ObjectMapper mapper;

    /**
     * 一次只读查询一页，使用统一 JSON 包装返回结果。
     */
    @PostMapping(value = "/managed-database/datasources/{datasourceKey}/tables/{tableName}/data/run",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public TableDataView query(@PathVariable String datasourceKey, @PathVariable String tableName,
                               @RequestBody JsonNode input, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        TableDataRequest.Props props = parse(input).getForwardedProps();
        if (props == null || !"QUERY".equals(props.getAction()) || props.getQuery() == null) {
            throw new BizException(ResourceErrorCode.INVALID_ARGUMENT);
        }
        try {
            return data.query(datasourceKey, tableName, props.getQuery().toDomain());
        } catch (BizException failure) {
            throw failure;
        } catch (RuntimeException failure) {
            throw new BizException(ResourceErrorCode.TABLE_DATA_QUERY_FAILED);
        }
    }

    /**
     * 拒绝未知业务字段、浮点及字符串分页；顶层只读取 forwardedProps 中的业务参数。
     */
    private TableDataRequest parse(JsonNode input) {
        if (input == null || !input.isObject()) {
            throw new BizException(ResourceErrorCode.INVALID_ARGUMENT);
        }
        JsonNode query = input.path("forwardedProps").path("query");
        for (String key : Arrays.asList("pageNumber", "pageSize")) {
            if (query.has(key) && (!query.get(key).isIntegralNumber() || !query.get(key).canConvertToInt())) {
                throw new BizException(ResourceErrorCode.INVALID_ARGUMENT);
            }
        }
        try {
            return mapper.readerFor(TableDataRequest.class).with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .without(DeserializationFeature.ACCEPT_FLOAT_AS_INT).readValue(input.traverse(mapper));
        } catch (IOException failure) {
            throw new BizException(ResourceErrorCode.INVALID_ARGUMENT);
        }
    }
}
