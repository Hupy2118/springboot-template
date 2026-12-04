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
    /**
     * 业务key，用以查询此业务下是否有正在进行的工单，并将其与relatedKey绑定起来
     */
    @NotEmpty(message = "业务key，用以查询此业务下是否有正在进行的工单不能为空")
    private String businessKey;
    /**
     * 当前业务所携带的数据类型，工单完成时会反到mq里，以便上游业务处理消息
     */
    private String businessDataType;
    /**
     * 当前业务所携带的数据，当流程系统工单完成后需要将data返给业务
     */
    private Object businessData;
}

