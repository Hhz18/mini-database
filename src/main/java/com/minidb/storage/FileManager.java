package com.minidb.storage;

import com.minidb.utils.Constants;

import java.io.IOException;
import java.nio.file.*;

public class FileManager {
    private final Path root;

    public FileManager(String rootDir) {
        this.root = Paths.get(rootDir);
        try { Files.createDirectories(root); } catch (IOException ignored) {}
    }

    private Path tableDir(String table) { return root.resolve(table); }
    private Path pagePath(String table, int id) { return tableDir(table).resolve("page_" + id + ".bin"); }

    public boolean createTableFile(String table) {
        try {
            Path dir = tableDir(table);
            if (Files.exists(dir)) return false;
            Files.createDirectories(dir);
            return true;
        } catch (IOException e) {
            throw new RuntimeException("创建表失败: " + e.getMessage());
        }
    }

    public Page allocatePage(String table) {
        int id = getPageCount(table);
        Page page = new Page(id, table);
        writePage(table, page);
        return page;
    }

    public Page readPage(String table, int id) {
        try {
            byte[] bytes = Files.readAllBytes(pagePath(table, id));
            return Page.fromBytes(bytes, table);
        } catch (IOException e) {
            throw new RuntimeException("读页失败: " + e.getMessage());
        }
    }

    public void writePage(String table, Page page) {
        try {
            Files.createDirectories(tableDir(table));
            Files.write(pagePath(table, page.getId()), page.toBytes(),
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("写页失败: " + e.getMessage());
        }
    }

    public void freePage(String table, int id) {
        try { Files.deleteIfExists(pagePath(table, id)); }
        catch (IOException ignored) {}
    }

    public int getPageCount(String table) {
        Path dir = tableDir(table);
        if (!Files.exists(dir)) return 0;
        try (var stream = Files.list(dir)) {
            return (int) stream.filter(f -> f.getFileName().toString().startsWith("page_")).count();
        } catch (IOException e) { return 0; }
    }
}
