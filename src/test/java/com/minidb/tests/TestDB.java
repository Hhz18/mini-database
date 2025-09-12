package com.minidb.tests;

import com.minidb.engine.CatalogManager;
import com.minidb.engine.StorageEngine;
import com.minidb.sql_compiler.Catalog;
import com.minidb.sql_compiler.Planner;
import com.minidb.sql_compiler.SemanticAnalyzer;
import com.minidb.sql_compiler.SyntaxParser;
import com.minidb.storage.FileManager;
import com.minidb.storage.BufferPool;
import com.minidb.engine.Executor;
import org.example.sql_compiler.*;
import com.minidb.utils.Constants;

public class TestDB {
    public static void main(String[] args) {
        // Initialize all components
        FileManager fileManager = new FileManager();
        BufferPool bufferPool = new BufferPool(Constants.BUFFER_POOL_CAPACITY, fileManager);
        CatalogManager catalogManager = new CatalogManager(fileManager);
        Catalog catalog = new Catalog(catalogManager);
        StorageEngine storageEngine = new StorageEngine(bufferPool, fileManager, catalogManager);
        Executor executor = new Executor(storageEngine, catalogManager);
        SyntaxParser parser = new SyntaxParser();
        SemanticAnalyzer semantic = new SemanticAnalyzer(catalog);
        Planner planner = new Planner();

        System.out.println("=== Test Database System ===");
        try {
            // 1. Create a new table
            String sql1 = "CREATE TABLE student(id INT, name TEXT, age INT);";
            var stmt1 = parser.parse(sql1);
            semantic.analyze(stmt1);
            var plan1 = planner.createPlan(stmt1);
            System.out.println("SQL: " + sql1);
            System.out.println(executor.executePlan(plan1));

            // 2. Insert two records
            String sql2 = "INSERT INTO student(id,name,age) VALUES(1,'Alice',20);";
            var stmt2 = parser.parse(sql2);
            semantic.analyze(stmt2);
            var plan2 = planner.createPlan(stmt2);
            System.out.println("SQL: " + sql2);
            System.out.println(executor.executePlan(plan2));

            String sql3 = "INSERT INTO student(id,name,age) VALUES(2,'Bob',19);";
            var stmt3 = parser.parse(sql3);
            semantic.analyze(stmt3);
            var plan3 = planner.createPlan(stmt3);
            System.out.println("SQL: " + sql3);
            System.out.println(executor.executePlan(plan3));

            // 3. Select all records (after inserts)
            String sql4 = "SELECT * FROM student;";
            var stmt4 = parser.parse(sql4);
            semantic.analyze(stmt4);
            var plan4 = planner.createPlan(stmt4);
            System.out.println("SQL: " + sql4);
            System.out.println(executor.executePlan(plan4));

            // 4. Delete one record (WHERE id = 1)
            String sql5 = "DELETE FROM student WHERE id = 1;";
            var stmt5 = parser.parse(sql5);
            semantic.analyze(stmt5);
            var plan5 = planner.createPlan(stmt5);
            System.out.println("SQL: " + sql5);
            System.out.println(executor.executePlan(plan5));

            // 5. Select all records again to verify deletion
            String sql6 = "SELECT * FROM student;";
            var stmt6 = parser.parse(sql6);
            semantic.analyze(stmt6);
            var plan6 = planner.createPlan(stmt6);
            System.out.println("SQL: " + sql6);
            System.out.println(executor.executePlan(plan6));
        } catch (Exception e) {
            System.out.println("Error during DB test: " + e.getMessage());
        }
    }
}
