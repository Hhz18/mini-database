package org.example.sql_compiler;

import org.example.utils.StatementType;
import org.example.utils.Condition;
import java.util.List;

public class SQLStatement {
    // Type of the SQL statement (e.g., SELECT, INSERT, CREATE_TABLE, DELETE)
    public StatementType type;
    // Target table name (for all statements that reference a table)
    public String tableName;
    // List of column names involved (SELECT projections or INSERT column list). Empty means "all columns".
    public List<String> columns;
    // List of column data types (for CREATE TABLE statements, corresponding to 'columns')
    public List<String> columnTypes;
    // List of literal values for INSERT statements (as strings)
    public List<String> values;
    // Condition for WHERE clauses in SELECT/DELETE (null if no condition)
    public Condition condition;

    public SQLStatement() {
        // Default constructor
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        if (type == StatementType.SELECT) {
            sb.append("SELECT ");
            if (columns == null || columns.isEmpty()) {
                sb.append("*");
            } else {
                sb.append(String.join(",", columns));
            }
            sb.append(" FROM ").append(tableName);
            if (condition != null) {
                sb.append(" WHERE ").append(condition);
            }
        } else if (type == StatementType.INSERT) {
            sb.append("INSERT INTO ").append(tableName);
            if (columns != null && !columns.isEmpty()) {
                sb.append("(").append(String.join(",", columns)).append(")");
            }
            sb.append(" VALUES(");
            if (values != null) {
                sb.append(String.join(",", values));
            }
            sb.append(")");
        } else if (type == StatementType.CREATE_TABLE) {
            sb.append("CREATE TABLE ").append(tableName).append(" (");
            if (columns != null && columnTypes != null) {
                for (int i = 0; i < columns.size(); i++) {
                    sb.append(columns.get(i)).append(" ").append(columnTypes.get(i));
                    if (i < columns.size() - 1) sb.append(", ");
                }
            }
            sb.append(")");
        } else if (type == StatementType.DELETE) {
            sb.append("DELETE FROM ").append(tableName);
            if (condition != null) {
                sb.append(" WHERE ").append(condition);
            }
        } else {
            sb.append("Statement{").append(type).append("}");
        }
        return sb.toString();
    }
}
