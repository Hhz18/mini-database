package org.example.sql_compiler;

import org.example.utils.Helpers;
import org.example.utils.StatementType;
import org.example.utils.Condition;
import java.util.HashSet;
import java.util.List;

public class SemanticAnalyzer {
    private Catalog catalog;

    public SemanticAnalyzer(Catalog catalog) {
        this.catalog = catalog;
    }

    // Perform semantic checks on a parsed SQLStatement. Throws IllegalArgumentException on any semantic error.
    public void analyze(SQLStatement stmt) {
        StatementType type = stmt.type;
        if (type == StatementType.CREATE_TABLE) {
            // Table must not already exist
            if (catalog.tableExists(stmt.tableName)) {
                throw new IllegalArgumentException("Semantic error: Table " + stmt.tableName + " already exists");
            }
            // Ensure no duplicate column names in table definition
            List<String> cols = stmt.columns;
            HashSet<String> colSet = new HashSet<>(cols);
            if (colSet.size() != cols.size()) {
                throw new IllegalArgumentException("Semantic error: Duplicate column name in table definition");
            }
        } else if (type == StatementType.INSERT) {
            // Table must exist
            if (!catalog.tableExists(stmt.tableName)) {
                throw new IllegalArgumentException("Semantic error: Table " + stmt.tableName + " does not exist");
            }
            List<String> tableCols = catalog.getColumns(stmt.tableName);
            // Determine target columns for insert
            List<String> insertCols;
            if (stmt.columns == null || stmt.columns.isEmpty()) {
                insertCols = tableCols;
            } else {
                insertCols = stmt.columns;
                // All specified columns must exist in the table
                for (String col : insertCols) {
                    if (!tableCols.contains(col)) {
                        throw new IllegalArgumentException("Semantic error: Column " + col + " does not exist in table " + stmt.tableName);
                    }
                }
            }
            // Number of values must match number of target columns
            if (stmt.values.size() != insertCols.size()) {
                throw new IllegalArgumentException("Semantic error: Number of values does not match number of columns");
            }
            // If not all columns are provided and table has more columns than provided, we do not allow that (no default values handled)
            if (insertCols.size() != tableCols.size()) {
                throw new IllegalArgumentException("Semantic error: Incomplete values for insert (missing columns not allowed)");
            }
            // Type consistency check for each value
            for (int i = 0; i < insertCols.size(); i++) {
                String colName = insertCols.get(i);
                String colType = catalog.getColumnType(stmt.tableName, colName);
                String val = stmt.values.get(i);
                boolean isNumericType = colType.toUpperCase().contains("INT");
                if (isNumericType) {
                    // Expect numeric value for INT columns
                    if (!Helpers.isNumeric(val)) {
                        throw new IllegalArgumentException("Semantic error: Value " + val + " is not a valid number for column " + colName);
                    }
                } else {
                    // Expect non-numeric (string) value for text columns
                    if (Helpers.isNumeric(val)) {
                        throw new IllegalArgumentException("Semantic error: Value " + val + " is not a valid string for column " + colName);
                    }
                }
            }
        } else if (type == StatementType.SELECT) {
            // Table must exist
            if (!catalog.tableExists(stmt.tableName)) {
                throw new IllegalArgumentException("Semantic error: Table " + stmt.tableName + " does not exist");
            }
            List<String> tableCols = catalog.getColumns(stmt.tableName);
            // Check that all requested columns in SELECT exist
            if (stmt.columns != null && !stmt.columns.isEmpty()) {
                for (String col : stmt.columns) {
                    if (!tableCols.contains(col) && !col.equals("*")) {
                        throw new IllegalArgumentException("Semantic error: Column " + col + " does not exist in table " + stmt.tableName);
                    }
                }
            }
            // If there's a WHERE clause, check the column and type of the condition
            if (stmt.condition != null) {
                String condCol = stmt.condition.columnName;
                if (!tableCols.contains(condCol)) {
                    throw new IllegalArgumentException("Semantic error: Column " + condCol + " does not exist in table " + stmt.tableName);
                }
                String colType = catalog.getColumnType(stmt.tableName, condCol);
                boolean isNumericType = colType.toUpperCase().contains("INT");
                String condVal = stmt.condition.value;
                if (isNumericType) {
                    if (!Helpers.isNumeric(condVal)) {
                        throw new IllegalArgumentException("Semantic error: Value " + condVal + " is not a valid number for column " + condCol);
                    }
                } else {
                    if (Helpers.isNumeric(condVal)) {
                        throw new IllegalArgumentException("Semantic error: Value " + condVal + " is not a valid string for column " + condCol);
                    }
                }
            }
        } else if (type == StatementType.DELETE) {
            // Table must exist
            if (!catalog.tableExists(stmt.tableName)) {
                throw new IllegalArgumentException("Semantic error: Table " + stmt.tableName + " does not exist");
            }
            if (stmt.condition != null) {
                List<String> tableCols = catalog.getColumns(stmt.tableName);
                String condCol = stmt.condition.columnName;
                if (!tableCols.contains(condCol)) {
                    throw new IllegalArgumentException("Semantic error: Column " + condCol + " does not exist in table " + stmt.tableName);
                }
                String colType = catalog.getColumnType(stmt.tableName, condCol);
                boolean isNumericType = colType.toUpperCase().contains("INT");
                String condVal = stmt.condition.value;
                if (isNumericType) {
                    if (!Helpers.isNumeric(condVal)) {
                        throw new IllegalArgumentException("Semantic error: Value " + condVal + " is not a valid number for column " + condCol);
                    }
                } else {
                    if (Helpers.isNumeric(condVal)) {
                        throw new IllegalArgumentException("Semantic error: Value " + condVal + " is not a valid string for column " + condCol);
                    }
                }
            }
        }
    }
}
