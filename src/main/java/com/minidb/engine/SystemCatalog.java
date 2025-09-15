package com.minidb.engine;

import com.minidb.storage.BufferPool;
import com.minidb.storage.FileManager;
import com.minidb.storage.Page;
import com.minidb.utils.Constants;

import java.util.ArrayList;
import java.util.List;

/**
 * SystemCatalog
 * - 以普通表 "__catalog" 的形式持久化系统元数据（页式存储）。
 * - 行格式固定：TABLE, COLUMN, TYPE, ORDINAL（字符串存储，ORDINAL 为字符串形式的序号）
 * - 不依赖 CatalogManager（避免循环），只用 FileManager/BufferPool 直接操作页。
 */
public class SystemCatalog {
    private final FileManager fm;
    private final BufferPool bp;

    public SystemCatalog(FileManager fm, BufferPool bp) {
        this.fm = fm;
        this.bp = bp;
    }

    /** 如果 __catalog 不存在则创建，并至少分配一个空页 */
    public void initIfAbsent() {
        if (fm.getPageCount(Constants.SYSTEM_CATALOG_TABLE) == 0) {
            fm.createTableFile(Constants.SYSTEM_CATALOG_TABLE);
            Page p0 = fm.allocatePage(Constants.SYSTEM_CATALOG_TABLE);
            bp.putPage(Constants.SYSTEM_CATALOG_TABLE, p0);
        }
    }

    /** 全量顺序扫描 __catalog，返回所有记录（每条记录长度=4） */
    public List<List<String>> scanAll() {
        List<List<String>> out = new ArrayList<>();
        int n = fm.getPageCount(Constants.SYSTEM_CATALOG_TABLE);
        for (int pid = 0; pid < n; pid++) {
            Page p = bp.getPage(Constants.SYSTEM_CATALOG_TABLE, pid);
            for (var rec : p.getRecords()) out.add(new ArrayList<>(rec));
        }
        return out;
    }

    /** 追加一条目录记录（单行） */
    public void appendEntry(String table, String column, String type, int ordinal) {
        List<String> row = List.of(table, column, type, String.valueOf(ordinal));
        appendRow(row);
    }

    /** 批量追加（用于 create table 时一次写入多列元数据） */
    public void appendEntries(String table, List<String> columns, List<String> types) {
        for (int i = 0; i < columns.size(); i++) {
            appendEntry(table, columns.get(i), types.get(i), i);
        }
    }

    /** 低层追加一条记录到 __catalog 的最后一页（必要时分配新页） */
    private void appendRow(List<String> row) {
        String table = Constants.SYSTEM_CATALOG_TABLE;
        if (fm.getPageCount(table) == 0) {
            fm.createTableFile(table);
            Page p = fm.allocatePage(table);
            bp.putPage(table, p);
        }
        int last = Math.max(0, fm.getPageCount(table) - 1);
        Page page = bp.getPage(table, last);
        if (!page.addRecord(row)) { // 页满则分配新页
            Page np = fm.allocatePage(table);
            bp.putPage(table, np);
            if (!np.addRecord(row)) throw new IllegalStateException("__catalog: 新页也无法写入记录");
        }
    }
}
