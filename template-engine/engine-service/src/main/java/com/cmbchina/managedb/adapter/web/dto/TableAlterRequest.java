package com.cmbchina.managedb.adapter.web.dto;

import lombok.Getter;
import lombok.Setter;

/** 接收已确认的单表 ALTER 及其目标表名。 */
@Getter
@Setter
public class TableAlterRequest {
    private String tableName;
    private String sql;
    private Boolean confirmed;
    private Boolean allowColumnRemoval;
}
