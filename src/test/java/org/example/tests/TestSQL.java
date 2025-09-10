package org.example.tests;

import org.example.sql_compiler.LexicalAnalyzer;
import org.example.sql_compiler.SyntaxParser;
import org.example.sql_compiler.SemanticAnalyzer;
import org.example.sql_compiler.Planner;
import org.example.sql_compiler.Catalog;
import org.example.engine.CatalogManager;
import org.example.engine.ExecutionPlan;
import org.example.utils.Condition;
import org.example.storage.FileManager;
import org.example.storage.BufferPool;
import org.example.engine.StorageEngine;
import org.example.engine.Executor;
import org.example.utils.Constants;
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
