package org.example.cli;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Scanner;
import org.example.engine.CatalogManager;
import org.example.engine.ExecutionPlan;
import org.example.engine.StorageEngine;
import org.example.engine.Executor;
import org.example.sql_compiler.*;
import org.example.storage.BufferPool;
import org.example.storage.FileManager;
import org.example.utils.Constants;
import org.example.utils.Helpers;

public class Main {
    public static void main(String[] args) {
        // Initialize components
        FileManager fileManager = new FileManager();
        BufferPool bufferPool = new BufferPool(Constants.BUFFER_POOL_CAPACITY, fileManager);
        CatalogManager catalogManager = new CatalogManager(fileManager);
        Catalog schemaCatalog = new Catalog(catalogManager);
        SyntaxParser parser = new SyntaxParser();
        SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer(schemaCatalog);
        Planner planner = new Planner();
        StorageEngine storageEngine = new StorageEngine(bufferPool, fileManager, catalogManager);
        Executor executor = new Executor(storageEngine, catalogManager);

        if (args.length > 0) {
            // Batch mode: execute SQL files provided as arguments
            for (String filePath : args) {
                try {
                    List<String> statements = Helpers.loadSQLFromFile(filePath);
                    for (String sql : statements) {
                        executeStatement(sql, parser, semanticAnalyzer, planner, executor);
                    }
                } catch (IOException e) {
                    System.err.println("Failed to read SQL file: " + filePath);
                }
            }
            // Flush all pages to disk after processing files
            bufferPool.flushAll();
        } else {
            // Interactive mode
            Scanner scanner = new Scanner(System.in);
            System.out.println("Welcome to MiniDB. Enter SQL statements (end with ;), or type 'quit' to exit.");
            while (true) {
                System.out.print("minidb> ");
                if (!scanner.hasNextLine()) break;
                String line = scanner.nextLine().trim();
                if (line.equalsIgnoreCase("quit") || line.equalsIgnoreCase("exit")) {
                    break;
                }
                if (line.isEmpty()) {
                    continue;
                }
                // If the line ends with semicolon, remove it for processing (parser doesn't require it)
                String sql = line;
                if (sql.endsWith(";")) {
                    sql = sql.substring(0, sql.length() - 1);
                }
                executeStatement(sql, parser, semanticAnalyzer, planner, executor);
            }
            // Flush all changes to disk on exit
            bufferPool.flushAll();
            scanner.close();
        }
    }

    // Helper to process a single SQL statement through the compiler and executor
    private static void executeStatement(String sql, SyntaxParser parser, SemanticAnalyzer semanticAnalyzer, Planner planner, Executor executor) {
        try {
            SQLStatement stmt = parser.parse(sql);
            semanticAnalyzer.analyze(stmt);
            ExecutionPlan plan = planner.createPlan(stmt);
            String result = executor.executePlan(plan);
            System.out.println(result);
        } catch (Exception e) {
            // Print any error (syntax, semantic, or runtime) to the console
            System.out.println(e.getMessage());
        }
    }
}
