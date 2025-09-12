package com.minidb.cli;

import com.minidb.engine.*;
import com.minidb.sql_compiler.*;
import com.minidb.storage.BufferPool;
import com.minidb.storage.FileManager;
import com.minidb.utils.Constants;
import com.minidb.utils.Helpers;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        boolean debug = false;
        for (String a : args) if ("--debug".equalsIgnoreCase(a)) debug = true;

        FileManager fm = new FileManager("./data");   // 持久化目录
        BufferPool bp = new BufferPool(Constants.BUFFER_POOL_CAPACITY, fm);
        CatalogManager cm = new CatalogManager(fm);
        cm.loadFromDisk(); // 载入 catalog.json
        Catalog catalog = new Catalog(cm);
        SyntaxParser parser = new SyntaxParser();
        SemanticAnalyzer semantic = new SemanticAnalyzer(catalog);
        Planner planner = new Planner();
        StorageEngine storage = new StorageEngine(bp, fm, cm);
        Executor executor = new Executor(storage, cm);

        // 批处理（忽略 --debug 参数本身）
        String[] files = java.util.Arrays.stream(args).filter(a -> !a.equalsIgnoreCase("--debug")).toArray(String[]::new);
        if (files.length > 0) {
            for (String path : files) {
                try {
                    List<String> sqls = Helpers.loadSQLFromFile(path);
                    for (String sql : sqls) runOnce(sql, parser, semantic, planner, executor, debug);
                } catch (IOException e) {
                    System.err.println("读取SQL文件失败: " + path);
                }
            }
            bp.flushAll(); cm.saveToDisk();
            return;
        }

        // 交互模式
        Scanner sc = new Scanner(System.in);
        System.out.println("MiniDB 已启动，输入 SQL（以分号结尾）或输入 quit 退出。");
        StringBuilder buf = new StringBuilder();
        while (true) {
            System.out.print("minidb> ");
            if (!sc.hasNextLine()) break;
            String line = sc.nextLine();
            if ("quit".equalsIgnoreCase(line.trim()) || "exit".equalsIgnoreCase(line.trim())) break;
            buf.append(line).append('\n');
            if (line.trim().endsWith(";")) {
                String sql = buf.toString().trim();
                if (sql.endsWith(";")) sql = sql.substring(0, sql.length() - 1);
                runOnce(sql, parser, semantic, planner, executor, debug);
                buf.setLength(0);
            }
        }
        bp.flushAll(); cm.saveToDisk();
    }

    private static void runOnce(String sql, SyntaxParser parser,
                                SemanticAnalyzer semantic, Planner planner, Executor executor, boolean debug) {
        try {
            if (debug) {
                var toks = new LexicalAnalyzer().tokenize(sql);
                System.out.println("TOKENS:");
                toks.forEach(t -> System.out.println("  " + t));
            }
            SQLStatement stmt = parser.parse(sql);
            if (debug) System.out.println("AST: " + stmt);

            semantic.analyze(stmt);
            if (debug) System.out.println("SEMANTIC: OK");

            ExecutionPlan plan = planner.createPlan(stmt);
            if (debug) System.out.println("PLAN: " + plan);

            String out = executor.executePlan(plan);
            System.out.println(out);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }
}
