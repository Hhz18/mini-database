package com.minidb.engine;

import com.minidb.storage.BufferPool;
import com.minidb.storage.FileManager;
import com.minidb.storage.Page;
import com.minidb.utils.Condition;

import java.util.ArrayList;
import java.util.List;

/**
 * StorageEngine
 * - 对上提供基于表的插入/查询/删除接口
 * - 对下使用 FileManager + BufferPool + Page（页式持久化 + 缓存）
 */
public class StorageEngine {
    private final BufferPool bufferPool;
    private final FileManager fileManager;
    private final CatalogManager catalogManager;

    public StorageEngine(BufferPool bufferPool, FileManager fileManager, CatalogManager catalogManager) {
        this.bufferPool = bufferPool;
        this.fileManager = fileManager;
        this.catalogManager = catalogManager;
    }

    /** 插入一条记录（values），返回 1=成功，0=失败 */
    public int insertRecord(String tableName, List<String> values, List<String> columnOrder) {
        // 确保表至少有一页
        if (fileManager.getPageCount(tableName) == 0) {
            Page newPage = fileManager.allocatePage(tableName);
            bufferPool.putPage(tableName, newPage);   // ← 注意这里
        }

        // 获取最后一页
        int lastPageId = fileManager.getPageCount(tableName) - 1;
        Page page = bufferPool.getPage(tableName, lastPageId);

        // 如果最后一页满了，分配新页
        if (pageAddWouldFail(page)) {
            Page newPage = fileManager.allocatePage(tableName);
            bufferPool.putPage(tableName, newPage);   // ← 注意这里
            page = newPage;
        }

        // 根据 schema 重排列（如果提供了 columnOrder）
        List<String> toWrite;
        if (columnOrder != null && !columnOrder.isEmpty()) {
            List<String> schema = catalogManager.getColumns(tableName);
            toWrite = new ArrayList<>(schema.size());
            for (int i = 0; i < schema.size(); i++) toWrite.add("");
            for (int i = 0; i < columnOrder.size(); i++) {
                int idx = schema.indexOf(columnOrder.get(i));
                toWrite.set(idx, values.get(i));
            }
        } else {
            toWrite = new ArrayList<>(values);
        }

        boolean ok = page.addRecord(toWrite);
        return ok ? 1 : 0;
    }

    /** 全表扫描（返回所有记录的副本） */
    public List<List<String>> selectAllRecords(String tableName) {
        List<List<String>> out = new ArrayList<>();
        int n = fileManager.getPageCount(tableName);
        for (int pid = 0; pid < n; pid++) {
            Page p = bufferPool.getPage(tableName, pid);
            for (List<String> rec : p.getRecords()) out.add(new ArrayList<>(rec));
        }
        return out;
    }

    /** 条件删除，返回删除条数 */
    public int deleteRecords(String tableName, Condition cond) {
        int del = 0;
        int n = fileManager.getPageCount(tableName);
        for (int pid = 0; pid < n; pid++) {
            Page p = bufferPool.getPage(tableName, pid);
            if (cond == null) {
                int c = p.getRecords().size();
                if (c > 0) {
                    p.getRecords().clear();
                    p.setDirty(true);
                    del += c;
                }
            } else {
                var recs = p.getRecords();
                int before = recs.size();
                recs.removeIf(r -> catalogManager.evaluateCondition(tableName, cond, r));
                if (recs.size() < before) {
                    p.setDirty(true);
                    del += (before - recs.size());
                }
            }
        }
        return del;
    }

    // —— 辅助：以当前页能否再插入来近似判断“页满” ——
    private boolean pageAddWouldFail(Page p) {
        // 这里不直接暴露 Page 的“容量”，而是尝试用一个极小记录估计是否接近满。
        // 更严谨做法：让 Page 提供 isFull() 接口；如果你已实现，直接改为 p.isFull()。
        List<String> tiny = List.of("x");
        // 先尝试添加，再回滚（避免改变状态）
        boolean ok = p.addRecord(tiny);
        if (ok) {
            // 回滚
            p.getRecords().remove(p.getRecords().size() - 1);
            // 脏标记可能被置位，回退
            p.setDirty(false);
        }
        return !ok;
    }
}
