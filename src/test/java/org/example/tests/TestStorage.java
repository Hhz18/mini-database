package org.example.tests;

import org.example.storage.Page;
import org.example.storage.FileManager;
import org.example.storage.BufferPool;
import org.example.utils.Constants;
import java.util.Arrays;
import java.util.List;

public class TestStorage {
    public static void main(String[] args) {
        FileManager fileManager = new FileManager();
        BufferPool bufferPool = new BufferPool(Constants.BUFFER_POOL_CAPACITY, fileManager);
        String tableName = "TestTable";
        fileManager.createTableFile(tableName);
        System.out.println("=== Test Storage System ===");

        // Allocate three pages (0,1,2) and add to buffer pool
        Page p0 = fileManager.allocatePage(tableName);
        bufferPool.addPage(tableName, p0);
        Page p1 = fileManager.allocatePage(tableName);
        bufferPool.addPage(tableName, p1);
        Page p2 = fileManager.allocatePage(tableName);
        bufferPool.addPage(tableName, p2);
        System.out.println("Allocated pages 0,1,2 in buffer pool.");

        // Fill page 1 to capacity and then attempt an extra insert to test full-page handling
        List<String> dummyRecord = Arrays.asList("X", "Y", "Z");
        System.out.print("Filling Page 1... ");
        for (int i = 1; i <= Constants.MAX_RECORDS_PER_PAGE; i++) {
            boolean ok = p1.addRecord(dummyRecord);
            System.out.print(ok ? "ok " : "full ");
        }
        boolean extra = p1.addRecord(dummyRecord);
        System.out.println("\nAttempt to add one more record to Page 1: " + (extra ? "succeeded" : "failed (page full)"));

        // Add a record to page 0 and mark it dirty
        List<String> record = Arrays.asList("1", "Alice", "20");
        p0.addRecord(record);
        System.out.println("Added record to Page 0: " + p0.getRecords());

        // Allocate a fourth page to trigger eviction (BufferPool capacity = " + Constants.BUFFER_POOL_CAPACITY + ")
        Page p3 = fileManager.allocatePage(tableName);
        bufferPool.addPage(tableName, p3);
        System.out.println("Allocated page 3, this should trigger eviction of the oldest page (page 0).");

        // Access a page in the pool to simulate a cache hit
        Page hitPage = bufferPool.getPage(tableName, 3);
        System.out.println("Accessing Page 3 from buffer pool (should be a cache hit)");

        // Reload page 0 from disk to verify its data persisted through eviction
        Page p0_reloaded = bufferPool.getPage(tableName, 0);
        System.out.println("Reloaded Page 0 from disk, records: " + p0_reloaded.getRecords());

        // Print buffer pool hit ratio stats
        System.out.println("BufferPool stats: requests=" + bufferPool.getRequestCount() + ", hits=" + bufferPool.getHitCount());

        // Flush all dirty pages to disk
        bufferPool.flushAll();
        System.out.println("Flushed all dirty pages to disk.");
    }
}
