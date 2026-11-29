package com.cmbchina.managedb.adapter.web.controller;

import com.cmb.bee.commons.exceptions.BizException;
import com.cmb.bee.web.annotations.BeeResponseBody;
import com.cmbchina.managedb.adapter.web.dto.ResourceCleanupRequest;
import com.cmbchina.managedb.adapter.web.security.ActorFilter;
import com.cmbchina.managedb.application.CleanupConfirmation;
import com.cmbchina.managedb.application.ResourceCleanupService;
import com.cmbchina.managedb.domain.Actor;
import com.cmbchina.managedb.domain.ResourceErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

/**
 * 受服务密钥保护的资源清理入口。
 */
@RestController
@BeeResponseBody
@RequiredArgsConstructor
public class ResourceCleanupController {
    private final ResourceCleanupService cleanup;

    /**
     * 分别返回清理预览、异步提交回执和原操作详情。
     */
    @PostMapping(value = "/managed-database/datasources/{datasourceKey}/cleanup/run",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Object run(@PathVariable String datasourceKey, @RequestBody ResourceCleanupRequest request,
                      HttpServletRequest httpRequest) {
        ResourceCleanupRequest.Props props = request.getForwardedProps();
        if (props == null || props.getAction() == null) {
            throw new BizException(ResourceErrorCode.INVALID_ARGUMENT);
        }
        switch (props.getAction()) {
            case "PREVIEW":
                return cleanup.preview(datasourceKey, props.getScope(), props.getTableName());
            case "CONFIRM":
                Actor actor = (Actor) httpRequest.getAttribute(ActorFilter.ACTOR_ATTRIBUTE);
                try {
                    return cleanup.confirm(datasourceKey, props.getScope(), props.getTableName(),
                            new CleanupConfirmation(props.getPreviewHash(),
                                    Boolean.TRUE.equals(props.getConfirmed()),
                                    Boolean.TRUE.equals(props.getAllowDataLoss())),
                            actor == null ? Actor.system() : actor);
                } catch (BizException failure) {
                    throw failure;
                } catch (RuntimeException failure) {
                    throw new BizException(ResourceErrorCode.EXECUTION_UNKNOWN);
                }
            case "STATUS":
                return cleanup.status(datasourceKey, operationId(props.getOperationId()));
            default:
                throw new BizException(ResourceErrorCode.INVALID_ARGUMENT);
        }
    }

    /**
     * 操作编号以十进制字符串传输，拒绝溢出、浮点或空值。
     */
    private static long operationId(String value) {
        if (value == null || !value.matches("[1-9][0-9]{0,18}")) {
            throw new BizException(ResourceErrorCode.INVALID_ARGUMENT);
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new BizException(ResourceErrorCode.INVALID_ARGUMENT);
        }
    }
}
