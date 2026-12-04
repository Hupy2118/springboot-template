package com.cmbchina.backend.runiu.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum XcodeBasicRuNiuTicketStatusEnum {
    RUNNING("RUNNING", 0, "处理中"),
    SUSPEND("SUSPEND", 1, "挂起"),
    FINISHED("FINISHED", 2, "已结束"),
    TERMINATION("TERMINATION", 3, "已拒绝"),
    CANCELED("CANCELED", 4, "已撤销"),
    WITHDRAW("WITHDRAW", 5, "已撤销");
    private final String code;
    private final Integer status;
    private final String desc;

    public static boolean checkCode(String code) {
        for (XcodeBasicRuNiuTicketStatusEnum value : XcodeBasicRuNiuTicketStatusEnum.values()) {
            if (value.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }

    public static boolean checkStatus(Integer status) {
        for (XcodeBasicRuNiuTicketStatusEnum value : XcodeBasicRuNiuTicketStatusEnum.values()) {
            if (value.getStatus().equals(status)) {
                return true;
            }
        }
        return false;
    }

    public static Integer getStatus(String code) {
        for (XcodeBasicRuNiuTicketStatusEnum value : XcodeBasicRuNiuTicketStatusEnum.values()) {
            if (value.getCode().equals(code)) {
                return value.getStatus();
            }
        }
        return null;
    }

    public static String getCode(Integer status) {
        for (XcodeBasicRuNiuTicketStatusEnum value : XcodeBasicRuNiuTicketStatusEnum.values()) {
            if (value.getStatus().equals(status)) {
                return value.getCode();
            }
        }
        return null;
    }
}

