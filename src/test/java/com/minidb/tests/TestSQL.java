package com.minidb.tests;

import com.minidb.engine.CatalogManager;
import com.minidb.engine.StorageEngine;
import com.minidb.sql_compiler.LexicalAnalyzer;
import com.minidb.sql_compiler.SyntaxParser;
import com.minidb.sql_compiler.SemanticAnalyzer;
import com.minidb.sql_compiler.Planner;
import com.minidb.sql_compiler.Catalog;
import com.minidb.engine.ExecutionPlan;
import com.minidb.storage.FileManager;
import com.minidb.storage.BufferPool;
import com.minidb.engine.Executor;
import com.minidb.utils.Constants;
import java.util.List;

public class TestSQL {
    public static void main(String[] args) {
        // Initialize a minimal environment for testing the SQL compiler
        FileManager fm = new FileManager();
        BufferPool bp = new BufferPool(Constants.BUFFER_POOL_CAPACITY, fm);
        CatalogManager cm = new CatalogManager(fm);
        Catalog catalog = new Catalog(cm);
        SyntaxParser parser = new SyntaxParser();
        SemanticAnalyzer semantic = new SemanticAnalyzer(catalog);
        Planner planner = new Planner();
        StorageEngine storage = new StorageEngine(bp, fm, cm);
        Executor executor = new Executor(storage, cm);

        LexicalAnalyzer lex = new LexicalAnalyzer();
        String sql;
        List<String> tokens;
        ExecutionPlan plan;
        System.out.println("=== Test SQL Compiler ===");

        // Test CREATE TABLE
        sql = "CREATE TABLE student(id INT, name TEXT, age INT);";
        tokens = lex.tokenize(sql);
        System.out.println("SQL: " + sql);
        System.out.println("Tokens: " + tokens);
        try {
            var stmt = parser.parse(sql);
            semantic.analyze(stmt);
            System.out.println("AST: " + stmt);
            plan = planner.createPlan(stmt);
            System.out.println("Execution Plan: " + plan);
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
        System.out.println();

        // Test INSERT
        sql = "INSERT INTO student(id,name,age) VALUES(1,'Alice',20);";
        tokens = lex.tokenize(sql);
        System.out.println("SQL: " + sql);
        System.out.println("Tokens: " + tokens);
        try {
            var stmt = parser.parse(sql);
            semantic.analyze(stmt);
            System.out.println("AST: " + stmt);
            plan = planner.createPlan(stmt);
            System.out.println("Execution Plan: " + plan);
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
        System.out.println();

        // Test SELECT
        sql = "SELECT id,name FROM student WHERE age > 18;";
        tokens = lex.tokenize(sql);
        System.out.println("SQL: " + sql);
        System.out.println("Tokens: " + tokens);
        try {
            var stmt = parser.parse(sql);
            semantic.analyze(stmt);
            System.out.println("AST: " + stmt);
            plan = planner.createPlan(stmt);
            System.out.println("Execution Plan: " + plan);
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
        System.out.println();

        // Test DELETE
        sql = "DELETE FROM student WHERE id = 1;";
        tokens = lex.tokenize(sql);
        System.out.println("SQL: " + sql);
        System.out.println("Tokens: " + tokens);
        try {
            var stmt = parser.parse(sql);
            semantic.analyze(stmt);
            System.out.println("AST: " + stmt);
            plan = planner.createPlan(stmt);
            System.out.println("Execution Plan: " + plan);
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
        System.out.println();

        // Test an error scenario (column/value mismatch)
        sql = "INSERT INTO student(id,name) VALUES(2,'Bob',19);";
        tokens = lex.tokenize(sql);
        System.out.println("SQL: " + sql);
        System.out.println("Tokens: " + tokens);
        try {
            var stmt = parser.parse(sql);
            semantic.analyze(stmt);
            System.out.println("AST: " + stmt);
            plan = planner.createPlan(stmt);
            System.out.println("Execution Plan: " + plan);
        } catch (Exception e) {
            System.out.println("Expected Error: " + e.getMessage());
        }
    }
}
