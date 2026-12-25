package com.cmbchina.backend.runiu.application.dto;

import com.cmbchina.backend.runiu.adapter.web.RuNiuController;
import com.cmbchina.backend.runiu.domain.errorcode.BasicErrorCode;
import lombok.Getter;
import com.fasterxml.jackson.annotation.JsonInclude;


/**
 * 流程系统接口统一响应结构，固定包含 returnCode、errorMsg、body 三个字段
 * body 恒为 null 且始终参与序列化
 */
@Getter
public class RuNiuResponse {

    /**
     * 返回码
     */
    private final String returnCode;

    /**
     * 错误信息
     */
    private final String errorMsg;

    /**
     * 业务返回体，流程系统接口固定为 null
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private final Object body;

    private RuNiuResponse(String returnCode, String errorMsg, Object body) {
        this.returnCode = returnCode;
        this.errorMsg = errorMsg;
        this.body = body;
    }

    /**
     * 构建成功响应：SUC0000 / 发起孺牛成功 / body 为 null
     *
     * @return 统一响应结构
     */
    public static RuNiuResponse success() {
        return new RuNiuResponse(BasicErrorCode.SUCCEED.getErrorCodeStr(), RuNiuController.START_SUCCESS_MSG, null);
    }

    /**
     * 构建失败响应：FAILRUNIU / 发起孺牛失败 / body 为 null
     *
     * @return 统一响应结构
     */
    public static RuNiuResponse failure() {
        return new RuNiuResponse(BasicErrorCode.FAILRUNIU.getErrorCodeStr(),
                BasicErrorCode.FAILRUNIU.getErrorMessage(), null);
    }
}
