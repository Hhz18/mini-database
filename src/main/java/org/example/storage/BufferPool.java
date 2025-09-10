package org.example.storage;

import java.util.LinkedHashMap;
import java.util.Map;

public class BufferPool {
    // Maximum number of pages to hold in memory
    private int capacity;
    // Underlying storage file manager (for reading/writing pages)
    private FileManager fileManager;
    // LRU cache of pages: key is "tableName:pageId", value is Page object
    private LinkedHashMap<String, Page> cache;
    // Statistics: total page requests and cache hits
    private int hitCount;
    private int requestCount;

    public BufferPool(int capacity, FileManager fileManager) {
        this.capacity = capacity;
        this.fileManager = fileManager;
        this.hitCount = 0;
        this.requestCount = 0;
        // Initialize LRU cache with access-order
        this.cache = new LinkedHashMap<String, Page>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Page> eldest) {
                if (size() > BufferPool.this.capacity) {
                    String key = eldest.getKey();
                    Page page = eldest.getValue();
                    // If the page is dirty, write it back to disk
                    if (page.isDirty()) {
                        String[] parts = key.split(":");
                        String tableName = parts[0];
                        int pageId = Integer.parseInt(parts[1]);
                        fileManager.writePage(tableName, page);
                    }
                    // Log eviction for debugging
                    System.out.println("Evicting page " + key + " from BufferPool");
                    return true;
                }
                return false;
            }
        };
    }

    // Retrieve a page from the buffer pool, loading from FileManager if not present.
    public Page getPage(String tableName, int pageId) {
        requestCount++;
        String key = tableName + ":" + pageId;
        Page page = cache.get(key);
        if (page != null) {
            // Page found in cache (cache hit)
            hitCount++;
            return page;
        }
        // Cache miss: load page from disk into the cache
        Page diskPage = fileManager.readPage(tableName, pageId);
        cache.put(key, diskPage);
        return diskPage;
    }

    // Add a new page to the buffer pool (when a new page is allocated).
    public void addPage(String tableName, Page page) {
        String key = tableName + ":" + page.getId();
        cache.put(key, page);
    }

    // Flush all dirty pages in the buffer pool to disk.
    public void flushAll() {
        for (Map.Entry<String, Page> entry : cache.entrySet()) {
            Page page = entry.getValue();
            if (page.isDirty()) {
                String key = entry.getKey();
                String[] parts = key.split(":");
                String tableName = parts[0];
                int pageId = Integer.parseInt(parts[1]);
                fileManager.writePage(tableName, page);
                page.setDirty(false);
            }
        }
    }

    // Get total number of page requests
    public int getRequestCount() {
        return requestCount;
    }

    // Get total number of cache hits
    public int getHitCount() {
        return hitCount;
    }
}
