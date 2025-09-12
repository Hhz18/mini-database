package com.minidb.storage;

import com.minidb.utils.Constants;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FileManager {
    private final Path root; // 数据根目录

    public FileManager() { this("./data"); }
    public FileManager(String rootDir) {
        this.root = Paths.get(rootDir);
        try { Files.createDirectories(root); } catch (IOException ignored) {}
    }

    private Path tableDir(String table) { return root.resolve(table); }
    private Path pagePath(String table, int id) { return tableDir(table).resolve("page_" + id + ".bin"); }

    public boolean createTableFile(String tableName) {
        Path dir = tableDir(tableName);
        try {
            if (Files.exists(dir)) return false;
            Files.createDirectories(dir);
            return true;
        } catch (IOException e) { throw new RuntimeException("创建表目录失败: " + e.getMessage()); }
    }

    public Page allocatePage(String tableName) {
        int id = getPageCount(tableName);
        Page stored = new Page(id, Constants.MAX_RECORDS_PER_PAGE);
        writePage(tableName, stored); // 立即落盘空页
        return new Page(stored);
    }

    public Page readPage(String tableName, int pageId) {
        Path p = pagePath(tableName, pageId);
        if (!Files.exists(p)) throw new IllegalArgumentException("读页失败: " + tableName + ":" + pageId);
        try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(p))) {
            Page stored = (Page) ois.readObject();
            return new Page(stored);
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException("读页IO失败: " + e.getMessage());
        }
    }

    public void writePage(String tableName, Page page) {
        Path p = pagePath(tableName, page.getId());
        try {
            Files.createDirectories(p.getParent());
            try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(p, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING))) {
                oos.writeObject(new PageSerializable(page));
            }
            // 读取时要得到 Page 对象，这里用一个简单的适配器类
            try (ObjectOutputStream oos2 = new ObjectOutputStream(Files.newOutputStream(p, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING))) {
                oos2.writeObject(page);
            }
        } catch (IOException e) {
            throw new RuntimeException("写页IO失败: " + e.getMessage());
        }
    }

    public int getPageCount(String tableName) {
        Path dir = tableDir(tableName);
        if (!Files.exists(dir)) return 0;
        try {
            try (var stream = Files.list(dir)) {
                return (int) stream.filter(f -> f.getFileName().toString().startsWith("page_")).count();
            }
        } catch (IOException e) { return 0; }
    }

    // （可选）删除整表，用于测试重置
    public void dropTable(String tableName) {
        Path dir = tableDir(tableName);
        if (!Files.exists(dir)) return;
        try {
            Files.walk(dir).sorted(Comparator.reverseOrder()).forEach(path -> {
                try { Files.deleteIfExists(path); } catch (IOException ignored) {}
            });
        } catch (IOException ignored) {}
    }

    // 为了序列化 Page，这里提供一个简单的可序列化封装（Page 本身没实现 Serializable）
    private static class PageSerializable implements Serializable {
        private final int id;
        private final int cap;
        private final List<List<String>> records;
        PageSerializable(Page p) {
            this.id = p.getId();
            this.cap = Constants.MAX_RECORDS_PER_PAGE;
            this.records = new ArrayList<>();
            for (var r : p.getRecords()) this.records.add(new ArrayList<>(r));
        }
    }
}
