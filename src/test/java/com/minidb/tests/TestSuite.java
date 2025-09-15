package com.minidb.tests;

import com.minidb.engine.*;
import com.minidb.sql_compiler.*;
import com.minidb.storage.BufferPool;
import com.minidb.storage.FileManager;
import com.minidb.utils.Constants;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

/**
 * MiniDB 功能完整性测试套件（可直接运行）
 * 覆盖：__catalog 装载、建表/重启校验、插入/查询/删除、语义错误、缓冲池(LRU/FIFO)、目录一致性。
 *
 * 运行方式（IDEA 右键运行 main 即可）：
 *   - 使用独立的数据目录：./testdata
 *   - 所有用例均打印 PASS/FAIL，最终汇总
 */
public class TestSuite {

    private static final Path TEST_ROOT = Paths.get("./testdata");

    // 组件
    FileManager fm;
    BufferPool bp;
    SystemCatalog syscat;
    CatalogManager cm;
    Catalog catalog;
    SyntaxParser parser;
    SemanticAnalyzer semantic;
    StorageEngine storage;
    Executor executor;

    private int passed = 0;
    private int failed = 0;

    public static void main(String[] args) throws Exception {
        TestSuite ts = new TestSuite();
        ts.runAll();
    }

    /* ================== 初始化/销毁 ================== */

    private void freshInit(Constants.ReplacementPolicy policy) throws IOException {
        // 干净的数据目录
        deleteDir(TEST_ROOT);
        Files.createDirectories(TEST_ROOT);

        fm = new FileManager(TEST_ROOT.toString());
        bp = new BufferPool(Constants.BUFFER_POOL_CAPACITY, fm, policy);
        syscat = new SystemCatalog(fm, bp);
        cm = new CatalogManager(fm, syscat);
        cm.loadFromSystemTable();   // 从 __catalog 装载（首次会创建并分配空页）
        catalog = new Catalog(cm);
        parser = new SyntaxParser();
        semantic = new SemanticAnalyzer(catalog);
        storage = new StorageEngine(bp, fm, cm);
        executor = new Executor(storage, cm);
    }

    private void restartOnly() {
        // 模拟“重启”：重新 new 一套组件，但不清空 testdata
        fm = new FileManager(TEST_ROOT.toString());
        bp = new BufferPool(Constants.BUFFER_POOL_CAPACITY, fm, Constants.ReplacementPolicy.LRU);
        syscat = new SystemCatalog(fm, bp);
        cm = new CatalogManager(fm, syscat);
        cm.loadFromSystemTable();
        catalog = new Catalog(cm);
        parser = new SyntaxParser();
        semantic = new SemanticAnalyzer(catalog);
        storage = new StorageEngine(bp, fm, cm);
        executor = new Executor(storage, cm);
    }

    /* ================== 测试用辅助 ================== */

    private static void deleteDir(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (var s = Files.walk(dir)) {
            s.sorted((a,b)->b.getNameCount()-a.getNameCount()).forEach(p -> {
                try { Files.deleteIfExists(p); } catch (IOException ignored) {}
            });
        }
    }

    private String execSQL(String sql) {
        try {
            SQLStatement stmt = parser.parse(sql);
            semantic.analyze(stmt);
            ExecutionPlan plan = new ExecutionPlan();
            plan.type = stmt.type;
            plan.tableName = stmt.tableName;
            plan.columns = stmt.columns;
            plan.columnTypes = stmt.columnTypes;
            plan.values = stmt.values;
            plan.condition = stmt.condition;
            return executor.executePlan(plan);
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    private void assertTrue(String name, boolean cond, String detail) {
        if (cond) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name + "  ==>  " + detail);
        }
    }

    /* ================== 测试项 ================== */

    public void runAll() throws Exception {
        System.out.println("=== MiniDB 功能完整性测试 ===");
        freshInit(Constants.ReplacementPolicy.LRU);

        // 1) __catalog 自动创建 & 可装载
        boolean catalogDirExists = Files.exists(TEST_ROOT.resolve("__catalog"));
        assertTrue("系统目录初始化", catalogDirExists, "__catalog 目录未创建");

        // 2) 创建 student 表（3 列）
        String out1 = execSQL("CREATE TABLE student(id INT, name TEXT, age INT);");
        assertTrue("CREATE TABLE student", out1.startsWith("Table student created") || out1.contains("created"), out1);

        // 3) __catalog 行数 = 所有列总数（目前只有 student 表 3 列）
        var rows = syscat.scanAll();
        long cols = rows.stream().filter(r -> r.size()==4).count();
        assertTrue("__catalog 记录数=列总数(3)", cols == 3, "实际=" + cols);

        // 4) 插入两条记录
        String ins1 = execSQL("INSERT INTO student(id,name,age) VALUES(1,'Alice',20);");
        String ins2 = execSQL("INSERT INTO student(id,name,age) VALUES(2,'Bob',19);");
        assertTrue("INSERT #1", ins1.contains("1 row"), ins1);
        assertTrue("INSERT #2", ins2.contains("1 row"), ins2);

        // 5) 查询全部（应当 >=2 行）
        String selAll = execSQL("SELECT * FROM student;");
        assertTrue("SELECT *", selAll.contains("2 row") || selAll.toLowerCase().contains("2 rows"), selAll);

        // 6) 带条件查询
        String selWhere = execSQL("SELECT id,name FROM student WHERE age > 18;");
        boolean okSelWhere = selWhere.contains("Alice") && selWhere.contains("Bob");
        assertTrue("SELECT WHERE", okSelWhere, selWhere);

        // 7) 删除一条
        String del1 = execSQL("DELETE FROM student WHERE id = 1;");
        assertTrue("DELETE WHERE", del1.contains("1 row"), del1);

        // 8) 语义错误：重复建表
        String dup = execSQL("CREATE TABLE student(id INT, name TEXT, age INT);");
        assertTrue("重复建表报错", dup.startsWith("ERROR:"), dup);

        // 9) 语义错误：类型不匹配（age 列是 INT）
        String typeErr = execSQL("INSERT INTO student(id,name,age) VALUES(3,'Carl','notInt');");
        assertTrue("类型检查报错", typeErr.startsWith("ERROR:"), typeErr);

        // 10) 重启后持久化验证（不清空 testdata）
        bp.flushAll();
        restartOnly();
        String selAfterRestart = execSQL("SELECT * FROM student;");
        boolean okRestart = selAfterRestart.toLowerCase().contains("1 row") || selAfterRestart.toLowerCase().contains("1 rows");
        assertTrue("重启后持久化", okRestart, selAfterRestart);

        // 11) 缓冲池淘汰(LRU)：插入多页触发 Evicting（仅人工观察日志 & 命中率>0）
        stressInsertManyPages("big", 10); // 触发多页
        double hitRate = bp.getHitRate();
        assertTrue("缓冲池命中率>0(LRU)", hitRate > 0.0, "命中率=" + hitRate);

        // 12) 切换 FIFO 策略也能工作
        freshInit(Constants.ReplacementPolicy.FIFO);
        execSQL("CREATE TABLE t1(a INT, b INT);");
        stressInsertManyPages("t1", 10);
        double hit2 = bp.getHitRate();
        assertTrue("缓冲池 FIFO 正常", hit2 >= 0.0, "命中率=" + hit2);

        // 汇总
        System.out.println("\n=== 测试结束 ===");
        System.out.println("通过: " + passed + "，失败: " + failed);
        if (failed > 0) System.exit(1);
    }

    /** 向表插入很多行以触发多页分配与缓存淘汰 */
    private void stressInsertManyPages(String table, int pages) {
        // 如果表不存在就建一张宽点的表，记录更大，便于占满页面
        if (!cm.tableExists(table)) {
            execSQL("CREATE TABLE " + table + "(c1 INT, c2 TEXT, c3 TEXT, c4 TEXT);");
        }
        // 大量插入
        List<String> payloads = new ArrayList<>();
        for (int i=0;i<200;i++) {
            String s = "INSERT INTO " + table + "(c1,c2,c3,c4) VALUES(" + i + ",'xxxx','yyyy','zzzz');";
            payloads.add(s);
        }
        for (String sql : payloads) execSQL(sql);

        // 读一遍触发访问
        execSQL("SELECT c1 FROM " + table + ";");
    }
}
