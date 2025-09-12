package com.minidb.engine;

import com.minidb.storage.FileManager;
import com.minidb.utils.Condition;
import com.minidb.utils.Helpers;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public class CatalogManager {
    private final Map<String, List<String>> tableColumns = new HashMap<>();
    private final Map<String, List<String>> tableColumnTypes = new HashMap<>();
    private final FileManager fileManager;
    private final Path catalogPath;

    public CatalogManager(FileManager fm) {
        this.fileManager = fm;
        this.catalogPath = Paths.get("./data/catalog.json");
        try { Files.createDirectories(catalogPath.getParent()); } catch (IOException ignored) {}
    }

    public boolean createTable(String table, List<String> cols, List<String> types) {
        if (tableColumns.containsKey(table)) return false;
        tableColumns.put(table, new ArrayList<>(cols));
        tableColumnTypes.put(table, new ArrayList<>(types));
        fileManager.createTableFile(table);
        return true;
    }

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

    // —— 条件评估（原逻辑保持） ——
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

    // —— 元数据持久化（简单 JSON 行格式） ——
    public void saveToDisk() {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        int i = 0, n = tableColumns.size();
        for (var e : tableColumns.entrySet()) {
            String t = e.getKey();
            List<String> cols = e.getValue();
            List<String> types = tableColumnTypes.get(t);
            sb.append("  \"").append(t).append("\": {");
            sb.append("\"columns\": ").append(toJsonArray(cols)).append(", ");
            sb.append("\"types\": ").append(toJsonArray(types)).append("}");
            if (++i < n) sb.append(",");
            sb.append("\n");
        }
        sb.append("}\n");
        try { Files.writeString(catalogPath, sb.toString()); } catch (IOException ignored) {}
    }

    public void loadFromDisk() {
        if (!Files.exists(catalogPath)) return;
        try {
            String json = Files.readString(catalogPath).trim();
            if (json.isEmpty() || json.equals("{}")) return;
            // 极简解析（不引入外部库）：按行拆解
            // 期望格式：
            // { "student": {"columns":["ID","NAME"],"types":["INT","TEXT"]}, ... }
            tableColumns.clear(); tableColumnTypes.clear();
            String body = json.substring(1, json.length()-1).trim();
            if (body.isEmpty()) return;
            for (String entry : body.split("},\\s*")) {
                if (!entry.endsWith("}")) entry = entry + "}";
                int k1 = entry.indexOf('"'); int k2 = entry.indexOf('"', k1+1);
                String table = entry.substring(k1+1, k2);
                int cStart = entry.indexOf("\"columns\":");
                int tStart = entry.indexOf("\"types\":");
                List<String> cols = parseArray(entry.substring(cStart + 10, entry.indexOf("]", cStart)+1));
                List<String> tys = parseArray(entry.substring(tStart + 8, entry.indexOf("]", tStart)+1));
                tableColumns.put(table, cols); tableColumnTypes.put(table, tys);
                // 确保表目录存在
                fileManager.createTableFile(table);
            }
        } catch (Exception ignored) {}
    }

    private static String toJsonArray(List<String> arr) {
        StringBuilder sb = new StringBuilder("[");
        for (int i=0;i<arr.size();i++) {
            sb.append("\"").append(arr.get(i)).append("\"");
            if (i < arr.size()-1) sb.append(",");
        }
        return sb.append("]").toString();
    }
    private static List<String> parseArray(String s) {
        s = s.trim();
        if (s.startsWith("[")) s = s.substring(1);
        if (s.endsWith("]")) s = s.substring(0, s.length()-1);
        List<String> out = new ArrayList<>();
        if (s.isBlank()) return out;
        for (String x : s.split(",")) {
            x = x.trim();
            if (x.startsWith("\"")) x = x.substring(1);
            if (x.endsWith("\"")) x = x.substring(0, x.length()-1);
            out.add(x);
        }
        return out;
    }
}
