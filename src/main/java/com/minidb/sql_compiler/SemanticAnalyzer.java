package com.minidb.sql_compiler;

import com.minidb.utils.Helpers;
import com.minidb.utils.StatementType;

import java.util.HashSet;
import java.util.List;

public class SemanticAnalyzer {
    private final Catalog catalog;

    public SemanticAnalyzer(Catalog catalog) { this.catalog = catalog; }

    private IllegalArgumentException error(SQLStatement s, String msg) {
        if (s.originToken != null) {
            return new IllegalArgumentException("语义错误 @(" +
                    s.originToken.line + "," + s.originToken.col + "): " + msg);
        } else {
            return new IllegalArgumentException("语义错误: " + msg);
        }
    }

    public void analyze(SQLStatement s) {
        if (s.type == StatementType.CREATE_TABLE) {
            if (catalog.tableExists(s.tableName))
                throw error(s, "表已存在 " + s.tableName);
            var set = new HashSet<>(s.columns);
            if (set.size() != s.columns.size())
                throw error(s, "列名重复");
            return;
        }

        if (!catalog.tableExists(s.tableName))
            throw error(s, "表不存在 " + s.tableName);

        if (s.type == StatementType.INSERT) {
            List<String> tableCols = catalog.getColumns(s.tableName);
            List<String> insertCols = (s.columns == null || s.columns.isEmpty()) ? tableCols : s.columns;

            for (String c : insertCols)
                if (!tableCols.contains(c)) throw error(s, "列不存在 " + c);

            if (s.values.size() != insertCols.size())
                throw error(s, "值个数与列数不匹配");

            if (insertCols.size() != tableCols.size())
                throw error(s, "不支持省略列（无默认值）");

            for (int i=0;i<insertCols.size();i++) {
                String col = insertCols.get(i);
                String type = catalog.getColumnType(s.tableName, col);
                boolean isInt = type.toUpperCase().contains("INT");
                String val = s.values.get(i);
                if (isInt && !Helpers.isNumeric(val))
                    throw error(s, "列 "+col+" 需要数字，得到 "+val);
                if (!isInt && Helpers.isNumeric(val))
                    throw error(s, "列 "+col+" 需要字符串，请加引号");
            }
        }
        // SELECT/DELETE 的检查逻辑保持不变，只是抛错时用 error()
    }
}
