package com.cmbchina.managedb.infrastructure.sql;

import com.cmb.bee.commons.exceptions.BizException;
import com.cmbchina.managedb.domain.ParsedCreateTable;
import com.cmbchina.managedb.domain.ResourceErrorCode;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 限定单表单条 ALTER，并复用 CREATE 解析器约束列定义。 */
final class MySqlAlterTableParser {
    private static final String NAME = "(?:[a-z_][a-z0-9_]*|`[a-z0-9_]+`)";
    private static final Pattern HEADER = Pattern.compile("(?is)\\s*ALTER\\s+TABLE\\s+(" + NAME + ")\\s+");
    private static final Pattern TOKEN = Pattern.compile("(?is)\\s++|`[a-z0-9_]+`|'(?:[^']|'')*+'"
            + "|[a-z0-9_]++|[(),.;+\\-]");
    private static final Pattern COLUMN = Pattern.compile("(?is)(?:ADD|MODIFY)\\s+COLUMN\\s+" + NAME + "\\s+.+");
    private static final Pattern DROP_COLUMN = Pattern.compile("(?i)DROP\\s+COLUMN\\s+" + NAME);
    private static final Pattern INDEX = Pattern.compile("(?i)ADD\\s+(?:UNIQUE\\s+)?(?:INDEX|KEY)\\s+" + NAME
            + "\\s*\\(\\s*" + NAME + "(?:\\s*,\\s*" + NAME + ")*\\s*\\)");

    private MySqlAlterTableParser() {}

    /** 返回待执行的未限定表名，拒绝注释、分号后的语句及跨表动作。 */
    static String tableName(String sql, MySqlCreateTableParser createParser, boolean allowColumnRemoval) {
        if (sql == null || sql.indexOf('\\') >= 0) {
            throw unsupported();
        }
        Matcher header = HEADER.matcher(sql);
        if (!header.lookingAt()) {
            throw unsupported();
        }
        Matcher tokens = TOKEN.matcher(sql);
        int start = header.end();
        int position = start;
        int depth = 0;
        while (position < sql.length()) {
            tokens.region(position, sql.length());
            if (sql.startsWith("--", position) || !tokens.lookingAt()) {
                throw unsupported();
            }
            String token = tokens.group();
            if ("(".equals(token)) {
                depth++;
            } else if (")".equals(token) && --depth < 0) {
                throw unsupported();
            } else if (depth == 0 && ",".equals(token)) {
                requireClause(sql.substring(start, position), createParser, allowColumnRemoval);
                start = tokens.end();
            } else if (";".equals(token)) {
                if (depth != 0 || !sql.substring(tokens.end()).trim().isEmpty()) {
                    throw unsupported();
                }
                requireClause(sql.substring(start, position), createParser, allowColumnRemoval);
                return MySqlCreateTableParser.identifier(header.group(1));
            }
            position = tokens.end();
        }
        if (depth != 0) {
            throw unsupported();
        }
        requireClause(sql.substring(start), createParser, allowColumnRemoval);
        return MySqlCreateTableParser.identifier(header.group(1));
    }

    /** 限定可执行动作，列定义不能附带表选项、主键或外键。 */
    private static void requireClause(String raw, MySqlCreateTableParser createParser, boolean allowColumnRemoval) {
        String clause = raw.trim();
        if (INDEX.matcher(clause).matches() || (allowColumnRemoval && DROP_COLUMN.matcher(clause).matches())) {
            return;
        }
        if (!COLUMN.matcher(clause).matches()) {
            throw unsupported();
        }
        String definition = clause.split("\\s+", 3)[2];
        ParsedCreateTable parsed = createParser.parse("CREATE TABLE alter_column_check (" + definition + ")");
        if (parsed.getStructure().getColumns().size() != 1 || !parsed.getStructure().getIndexes().isEmpty()
                || !parsed.getStructure().getForeignKeys().isEmpty() || !parsed.getStructure().getOptions().isEmpty()) {
            throw unsupported();
        }
    }

    /** 仅向调用方返回固定业务错误码。 */
    private static BizException unsupported() {
        return new BizException(ResourceErrorCode.SQL_UNSUPPORTED);
    }
}
