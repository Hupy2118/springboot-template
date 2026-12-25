package com.cmbchina.backend.runiu.domain.errorcode;
import com.cmb.bee.commons.errorcodes.IBizErrorCode;
import lombok.Getter;
/**
 *
 */
@Getter
public enum BasicErrorCode implements IBizErrorCode {
    SUCCEED("SUC0000", ""),
    DATA_NOT_FOUND("XCD1B14", "未找到对应数据:{0}"),
    DATA_ILLEGAL("XCD1B80", "非法数据:{0}"),
    DATA_ALREADY_EXISTED("XCD1B84", "{0}已经存在"),
    READ_FILE_ERROR("XCD1B18", "{0}文件读取异常"),
    FILE_NOT_EXIST("XCD1B97", "{0}文件不存在"),
    UNZIP_FILE_ERROR("XCD1B98", "{0}文件解压异常"),
    INVALID_FILE_ERROR("XCD1B64", "文件具有非法内容"),
    FILE_ANALYZE_ERROR("XCD1B65", "文件解析失败"),
    UPLOAD_FILE_ERROR("XCD1B19", "上传文件异常"),
    AUTHENTICATION_ERROR("XCD1B59", "权限异常"),
    PC_APP_LABEL_QUERY_ERROR("XCD1B60", "获取1.0应用标签失败"),
    REMOTE_CALL_ERROR("XCDDT01", "调用{0}服务异常:{1}"),
    FILE_PREVIEW_ERROR("XCD1B70", "请求文件预览服务错误,请联系开发者"),
    CUSTOM_MSG_ERROR("XCD1B99", "{0}"),
    INVALID_ARGUMENT("XCD1B01", "参数错误:{0}"),
    AUTH_ERROR("XCD1B01", "鉴权失败"),
    REQUEST_INVALID("XCD1B05", "请求不合法,{0}"),
    USER_NOT_FOUND("XCD1B06", "用户不存在"),
    OPERATION_FAILED("XCD1B09", "操作失败"),
    UNKNOWN_ERROR("XCD1E03", "未知错误"),
    BEE_LOCK_IN_USE("XCDDE02", "你希望获取的资源正在使用中，资源名称为：{0}，请{1}秒后稍后重试。"),
    BEE_LOCK_ADD_ERROR("XCDDE01", "获取资源信息失败：{0}，请稍后重试。"),
    RUNIU_TICKET_CREATE_ERROR("XCDDT12", "创建孺牛工单失败，原因：{0}"),
    RUNIU_TICKET_STATUS_ERROR("XCDDT13", "需要查询的孺牛工单状态不正确"),
    NOTICE_NOT_EXIST("XCD1B62", "公告{0}不存在"),
    NOTICE_ALREADY_EXIST("XCD1B63", "公告{0}已存在"),
    NOTICE_CONFIG_NOT_EXIST("XCD1B62", "{0}类型公告配置不存在"),
    HTTP_CLIENT_INIT_ERROR("XCDOSO1", "HTTP客户端初始化失败"),
    DLP_TOKEN_ENCRYPT_ERROR("XCDOSO2", "DLP扫描令牌加密失败"),
    FAILRUNIU("FAILRUNIU", "发起孺牛失败");
    private String errorCode;
    private String errorMsg;
    BasicErrorCode(String errorCode, String errorMsg) {
        this.errorCode = errorCode;
        this.errorMsg = errorMsg;
    }
    @Override
    public String getErrorMessage() {
        return errorMsg;
    }
    @Override
    public String getErrorCodeStr() {
        return errorCode;
    }
    @Override
    public String getErrorMessage(Object... params) {
        return IBizErrorCode.super.getErrorMessage(params);
    }
}

