package com.cmbchina.managedb.adapter.web.controller;

import com.cmb.bee.commons.exceptions.BizException;
import com.cmb.bee.web.annotations.BeeResponseBody;
import com.cmbchina.managedb.adapter.web.dto.OperationRecoveryRequest;
import com.cmbchina.managedb.adapter.web.dto.TableOperationView;
import com.cmbchina.managedb.adapter.web.security.ActorFilter;
import com.cmbchina.managedb.application.TableOperationRecoveryService;
import com.cmbchina.managedb.application.TableOperationService;
import com.cmbchina.managedb.domain.Actor;
import com.cmbchina.managedb.domain.ResourceErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 受服务密钥保护的 Studio 后端入口，不开放绕过核对的强制释放接口。
 */
@RestController
@RequiredArgsConstructor
@BeeResponseBody
public class TableOperationRecoveryController {
    private final TableOperationRecoveryService recovery;
    private final TableOperationService operations;

    /**
     * 返回放弃操作前的确认信息，或返回提交和查询后的持久化操作状态。
     */
    @PostMapping(value = "/managed-database/datasources/{datasourceKey}/table-operations/{operationId}/recovery",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Object recover(@PathVariable String datasourceKey, @PathVariable long operationId,
                          @RequestBody OperationRecoveryRequest request, HttpServletRequest httpRequest) {
        OperationRecoveryRequest.Props props = request.getForwardedProps();
        if (props == null || props.getAction() == null) {
            throw new BizException(ResourceErrorCode.INVALID_ARGUMENT);
        }
        switch (props.getAction()) {
            case "PREVIEW":
                TableOperationView operation = operations.detail(datasourceKey, operationId);
                Map<String, Object> preview = new LinkedHashMap<>();
                preview.put("operation", operation);
                preview.put("confirmationRequired", true);
                preview.put("message", "已执行的变更不会回滚，数据不会自动恢复；未知结果需核对后才能释放占用。");
                return preview;
            case "CONFIRM":
                Actor actor = (Actor) httpRequest.getAttribute(ActorFilter.ACTOR_ATTRIBUTE);
                return recovery.requestAbandon(datasourceKey, operationId, props.getReason(),
                        Boolean.TRUE.equals(props.getConfirmed()), actor == null ? Actor.system() : actor);
            case "STATUS":
                return operations.detail(datasourceKey, operationId);
            default:
                throw new BizException(ResourceErrorCode.INVALID_ARGUMENT);
        }
    }
}
