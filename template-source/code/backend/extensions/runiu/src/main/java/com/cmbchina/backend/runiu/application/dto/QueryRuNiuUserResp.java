package com.cmbchina.backend.runiu.application.dto;

import lombok.Data;

import java.util.List;

/**
 * 模板代码：查询流程系统用户信息响应体
 * 基于 QueryRuNiuUserResp 复制生成，供 createSubmitTicket 模板链使用
 *
 * @author 80306488
 * @date 2026-12-03 16:11:00
 */
@Data
public class QueryRuNiuUserResp {

    /**
     * 返回信息
     */
    private String message;
    /**
     * 返回状态码
     */
    private String code;
    /**
     * 成功状态
     */
    private Boolean result;
    /**
     * 返回数据
     */
    private UserData data;

    @Data
    public static class UserData {

        private Integer count;

        private List<RuNiuUserDTO> items;
    }
}