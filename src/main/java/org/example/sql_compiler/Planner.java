package org.example.sql_compiler;

import org.example.engine.ExecutionPlan;
import org.example.utils.StatementType;

public class Planner {
    // Generate an execution plan (logical plan) from a semantic-checked SQLStatement.
    public ExecutionPlan createPlan(SQLStatement stmt) {
        ExecutionPlan plan = new ExecutionPlan();
        plan.type = stmt.type;
        plan.tableName = stmt.tableName;
        plan.columns = stmt.columns;
        plan.columnTypes = stmt.columnTypes;
        plan.values = stmt.values;
        plan.condition = stmt.condition;
        // Note: In a real optimizer, this is where we would choose strategies (e.g., index vs. full scan).
        // Here we simply copy the statement info into an execution plan for execution.
        return plan;
    }
}
