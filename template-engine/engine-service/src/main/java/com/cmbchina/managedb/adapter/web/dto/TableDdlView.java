package com.cmbchina.managedb.adapter.web.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 返回受管表的实际建表语句和资源身份。
 */
@Getter
@RequiredArgsConstructor
public final class TableDdlView {
    private final String datasourceKey;
    private final String tableName;
    private final String sql;
}
