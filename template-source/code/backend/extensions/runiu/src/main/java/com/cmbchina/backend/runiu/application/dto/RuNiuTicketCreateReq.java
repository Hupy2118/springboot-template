package com.cmbchina.backend.runiu.application.dto;
import lombok.AllArgsConstructor;
import lombok.Data;
import javax.validation.constraints.NotEmpty;
import java.util.List;
@Data
@AllArgsConstructor
public class RuNiuTicketCreateReq {
    /**
     * 流程系统工单创建所需的item字段
     */
    @NotEmpty(message = "流程系统字段不能为空")
    private List<ReleaseConfirmItem> fields;
    /**
     * 流程系统目录和服务关联的key-日间发布
     */
    @NotEmpty(message = "流程系统目录和服务关联的key不能为空")
    private String relatedKey;

}

