package org.example.engine;

import org.example.storage.FileManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.example.utils.Condition;
import org.example.utils.Helpers;

public class CatalogManager {
    // In-memory metadata store: table name -> list of column names
    private Map<String, List<String>> tableColumns;
    // Table name -> list of column types (parallel to tableColumns)
    private Map<String, List<String>> tableColumnTypes;
    // Reference to storage FileManager for coordinating physical table creation
    private FileManager fileManager;

    public CatalogManager(FileManager fileManager) {
        this.fileManager = fileManager;
        this.tableColumns = new HashMap<>();
        this.tableColumnTypes = new HashMap<>();
    }

    // Create a new table schema in the catalog and initialize its storage file.
    public boolean createTable(String tableName, List<String> columns, List<String> columnTypes) {
        if (tableColumns.containsKey(tableName)) {
            return false; // table already exists
        }
        // Store metadata
        tableColumns.put(tableName, new ArrayList<>(columns));
        tableColumnTypes.put(tableName, new ArrayList<>(columnTypes));
        // Initialize physical storage for the table (empty page list)
        fileManager.createTableFile(tableName);
        return true;
    }

    // Check if a table exists in the catalog
    public boolean tableExists(String tableName) {
        return tableColumns.containsKey(tableName);
    }

    // Get list of column names for a table
    public List<String> getColumns(String tableName) {
        return tableColumns.get(tableName);
    }

    // Get list of column types for a table
    public List<String> getColumnTypes(String tableName) {
        return tableColumnTypes.get(tableName);
    }

    // Get the type of a specific column (or null if not found)
    public String getColumnType(String tableName, String columnName) {
        List<String> cols = tableColumns.get(tableName);
        List<String> types = tableColumnTypes.get(tableName);
        if (cols == null) return null;
        int idx = cols.indexOf(columnName);
        if (idx == -1) {
            return null;
        }
        return types.get(idx);
    }

    // Evaluate a WHERE condition on a given record for the specified table.
    // Returns true if the record satisfies the condition.
    public boolean evaluateCondition(String tableName, Condition cond, List<String> record) {
        if (cond == null) {
            return true;
        }
        // Find index of the condition's column in the table schema
        List<String> cols = tableColumns.get(tableName);
        List<String> types = tableColumnTypes.get(tableName);
        if (cols == null) {
            throw new IllegalArgumentException("Table " + tableName + " does not exist");
        }
        int idx = cols.indexOf(cond.columnName);
        if (idx < 0) {
            throw new IllegalArgumentException("Column " + cond.columnName + " not found in table " + tableName);
        }
        String colType = types.get(idx);
        String recordValue = record.get(idx);
        String condValue = cond.value;
        String op = cond.operator;
        // Determine if column is numeric type by its type name
        boolean numericType = colType.toUpperCase().contains("INT");
        if (numericType) {
            // Compare as integers
            if (!Helpers.isNumeric(recordValue) || !Helpers.isNumeric(condValue)) {
                // If data or condition value is not numeric as expected, treat condition as false
                return false;
            }
            long rv = Long.parseLong(recordValue);
            long cv = Long.parseLong(condValue);
            switch(op) {
                case "=":  return rv == cv;
                case "!=":
                case "<>": return rv != cv;
                case "<":  return rv < cv;
                case "<=": return rv <= cv;
                case ">":  return rv > cv;
                case ">=": return rv >= cv;
                default:   return false;
            }
        } else {
            // Compare as strings (lexicographically for >, <)
            int comp = recordValue.compareTo(condValue);
            switch(op) {
                case "=":  return recordValue.equals(condValue);
                case "!=":
                case "<>": return !recordValue.equals(condValue);
                case "<":  return comp < 0;
                case "<=": return comp <= 0;
                case ">":  return comp > 0;
                case ">=": return comp >= 0;
                default:   return false;
            }
        }
    }
}
