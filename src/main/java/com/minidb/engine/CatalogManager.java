package com.minidb.engine;

import com.minidb.storage.FileManager;
import com.minidb.utils.Condition;
import com.minidb.utils.Helpers;
import com.minidb.utils.Constants;

import java.util.*;

/**
 * CatalogManager（基于系统表 __catalog 装载/更新）
 * - 内存里维护：表 -> 列名列表、列类型列表
 * - 启动时：从 __catalog 扫描加载
 * - 创建表：更新内存，同时向 __catalog 追加记录，并创建表的数据目录
 */
public class CatalogManager {

    private final Map<String, List<String>> tableColumns = new HashMap<>();
    private final Map<String, List<String>> tableColumnTypes = new HashMap<>();

    private final FileManager fileManager;
    private final SystemCatalog sysCatalog;

    public CatalogManager(FileManager fm, SystemCatalog sysCatalog) {
        this.fileManager = fm;
        this.sysCatalog = sysCatalog;
    }

    // —— 对上层暴露的查询接口 —— //
    public boolean tableExists(String table) { return tableColumns.containsKey(table); }

    public List<String> getColumns(String table) { return tableColumns.get(table); }

    public List<String> getColumnTypes(String table) { return tableColumnTypes.get(table); }

    public String getColumnType(String table, String col) {
        List<String> cols = tableColumns.get(table);
        List<String> types = tableColumnTypes.get(table);
        if (cols == null) return null;
        int idx = cols.indexOf(col);
        return idx < 0 ? null : types.get(idx);
    }

    /**
     * 创建表：
     * 1) 内存注册
     * 2) 创建数据目录
     * 3) 向 __catalog 追加每列元数据
     */
    public boolean createTable(String table, List<String> cols, List<String> types) {
        if (tableColumns.containsKey(table)) return false;
        if (Constants.SYSTEM_CATALOG_TABLE.equalsIgnoreCase(table))
            throw new IllegalArgumentException("禁止以用户身份创建系统表 " + Constants.SYSTEM_CATALOG_TABLE);

        tableColumns.put(table, new ArrayList<>(cols));
        tableColumnTypes.put(table, new ArrayList<>(types));

        fileManager.createTableFile(table);
        sysCatalog.initIfAbsent();
        sysCatalog.appendEntries(table, cols, types);
        return true;
    }

    /**
     * 从系统表 __catalog 装载所有元数据到内存（进程启动时调用）
     * 行格式：TABLE, COLUMN, TYPE, ORDINAL
     */
    public void loadFromSystemTable() {
        tableColumns.clear();
        tableColumnTypes.clear();

        sysCatalog.initIfAbsent();
        List<List<String>> rows = sysCatalog.scanAll();
        for (var r : rows) {
            if (r.size() < 4) continue; // 容错
            String table = r.get(0);
            String column = r.get(1);
            String type = r.get(2);
            tableColumns.computeIfAbsent(table, k -> new ArrayList<>()).add(column);
            tableColumnTypes.computeIfAbsent(table, k -> new ArrayList<>()).add(type);
        }
    }

    // —— WHERE 条件评估（沿用你原来的逻辑） —— //
    public boolean evaluateCondition(String table, Condition cond, List<String> record) {
        if (cond == null) return true;
        List<String> cols = tableColumns.get(table);
        List<String> types = tableColumnTypes.get(table);
        int idx = cols.indexOf(cond.columnName);
        if (idx < 0) throw new IllegalArgumentException("列不存在: " + cond.columnName);
        String colType = types.get(idx);
        String rv = record.get(idx), cv = cond.value, op = cond.operator;
        boolean isInt = colType.toUpperCase().contains("INT");
        if (isInt) {
            if (!Helpers.isNumeric(rv) || !Helpers.isNumeric(cv)) return false;
            long a = Long.parseLong(rv), b = Long.parseLong(cv);
            return switch (op) {
                case "=" -> a == b; case "!=", "<>" -> a != b; case "<" -> a < b;
                case "<=" -> a <= b; case ">" -> a > b; case ">=" -> a >= b; default -> false;
            };
        } else {
            int cmp = rv.compareTo(cv);
            return switch (op) {
                case "=" -> rv.equals(cv); case "!=", "<>" -> !rv.equals(cv);
                case "<" -> cmp < 0; case "<=" -> cmp <= 0; case ">" -> cmp > 0; case ">=" -> cmp >= 0; default -> false;
            };
        }
    }
}
