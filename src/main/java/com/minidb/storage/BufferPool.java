/*
package com.minidb.storage;

import com.minidb.utils.Constants;

import java.util.*;

public class BufferPool {
    private final int capacity;
    private final FileManager fileManager;
    private final Constants.ReplacementPolicy policy;
    private final LinkedHashMap<String, Page> cache;
    private final Queue<String> fifoQueue = new LinkedList<>();
    private int hits = 0, requests = 0;

    public BufferPool(int capacity, FileManager fm, Constants.ReplacementPolicy policy) {
        this.capacity = capacity;
        this.fileManager = fm;
        this.policy = policy;
        this.cache = new LinkedHashMap<>(16, 0.75f, true);
    }

    private String key(String table, int id) { return table + ":" + id; }

    public Page getPage(String table, int id) {
        requests++;
        String k = key(table, id);
        if (cache.containsKey(k)) {
            hits++;
            return cache.get(k);
        }
        // 缓存不命中
        Page page = fileManager.readPage(table, id);
        putPage(table, page);
        return page;
    }

    public void putPage(String table, Page page) {
        String k = key(table, page.getId());
        if (cache.size() >= capacity && !cache.containsKey(k)) evict();
        cache.put(k, page);
        if (policy == Constants.ReplacementPolicy.FIFO) fifoQueue.offer(k);
    }

    private void evict() {
        String evictKey;
        if (policy == Constants.ReplacementPolicy.LRU) {
            evictKey = cache.keySet().iterator().next(); // 最旧
        } else {
            evictKey = fifoQueue.poll();
        }
        if (evictKey != null) {
            Page page = cache.remove(evictKey);
            if (page != null && page.isDirty()) {
                String[] parts = evictKey.split(":");
                fileManager.writePage(parts[0], page);
            }
            System.out.println("Evicting page " + evictKey + " (" + policy + ")");
        }
    }

    */
/** NEW: 单页刷新接口（满足 flush_page 要求） *//*

    public void flushPage(String table, int id) {
        String k = key(table, id);
        Page p = cache.get(k);
        if (p != null && p.isDirty()) {
            fileManager.writePage(table, p);
            p.setDirty(false);
        }
    }

    public void flushAll() {
        for (var e : cache.entrySet()) {
            Page p = e.getValue();
            if (p.isDirty()) {
                String[] parts = e.getKey().split(":");
                fileManager.writePage(parts[0], p);
                p.setDirty(false);
            }
        }
    }

    public double getHitRate() { return requests == 0 ? 0.0 : (double) hits / requests; }
}
*/
package com.minidb.storage;

import com.minidb.utils.Constants;

import java.util.*;

/**
 * BufferPool
 * - 支持 LRU / FIFO 两种替换策略
 * - 统计 hits / requests
 * - 提供单页刷新 flushPage 与 flushAll
 */
public class BufferPool {
    private final int capacity;
    private final FileManager fileManager;
    private final Constants.ReplacementPolicy policy;
    // LinkedHashMap 用作 LRU（accessOrder = true）
    private final LinkedHashMap<String, Page> cache;
    private final Queue<String> fifoQueue = new LinkedList<>();
    private int hits = 0, requests = 0;

    public BufferPool(int capacity, FileManager fm, Constants.ReplacementPolicy policy) {
        this.capacity = capacity;
        this.fileManager = fm;
        this.policy = policy;
        this.cache = new LinkedHashMap<>(16, 0.75f, true);
    }

    private String key(String table, int id) { return table + ":" + id; }

    public Page getPage(String table, int id) {
        requests++;
        String k = key(table, id);
        if (cache.containsKey(k)) {
            hits++;
            return cache.get(k);
        }
        // 缓存不命中，从磁盘读页并放入缓存
        Page page = fileManager.readPage(table, id);
        putPage(table, page);
        return page;
    }

    public void putPage(String table, Page page) {
        String k = key(table, page.getId());
        if (cache.size() >= capacity && !cache.containsKey(k)) evict();
        cache.put(k, page);
        if (policy == Constants.ReplacementPolicy.FIFO) fifoQueue.offer(k);
    }

    private void evict() {
        String evictKey;
        if (policy == Constants.ReplacementPolicy.LRU) {
            // LinkedHashMap 维护访问顺序，first key 是最久未使用
            Iterator<String> it = cache.keySet().iterator();
            evictKey = it.hasNext() ? it.next() : null;
        } else {
            evictKey = fifoQueue.poll();
        }
        if (evictKey != null) {
            Page page = cache.remove(evictKey);
            if (page != null && page.isDirty()) {
                String[] parts = evictKey.split(":");
                fileManager.writePage(parts[0], page);
            }
            System.out.println("Evicting page " + evictKey + " (" + policy + ")");
        }
    }

    /** NEW: 单页刷新接口（flush_page） */
    public void flushPage(String table, int id) {
        String k = key(table, id);
        Page p = cache.get(k);
        if (p != null && p.isDirty()) {
            fileManager.writePage(table, p);
            p.setDirty(false);
        }
    }

    public void flushAll() {
        for (var e : cache.entrySet()) {
            Page p = e.getValue();
            if (p.isDirty()) {
                String[] parts = e.getKey().split(":");
                fileManager.writePage(parts[0], p);
                p.setDirty(false);
            }
        }
    }

    public double getHitRate() { return requests == 0 ? 0.0 : (double) hits / requests; }
}
