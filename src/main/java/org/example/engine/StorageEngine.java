package org.example.engine;



import org.example.storage.BufferPool;
import org.example.storage.FileManager;
import org.example.storage.Page;
import org.example.utils.Condition;
import java.util.ArrayList;
import java.util.List;

public class StorageEngine {
    // References to the lower-level storage components and catalog
    private BufferPool bufferPool;
    private FileManager fileManager;
    private CatalogManager catalogManager;

    public StorageEngine(BufferPool bufferPool, FileManager fileManager, CatalogManager catalogManager) {
        this.bufferPool = bufferPool;
        this.fileManager = fileManager;
        this.catalogManager = catalogManager;
    }

    // Insert a new record (list of values) into the given table. Returns 1 if inserted, 0 if failed.
    public int insertRecord(String tableName, List<String> values, List<String> columnOrder) {
        // Ensure the table has at least one page
        if (fileManager.getPageCount(tableName) == 0) {
            Page newPage = fileManager.allocatePage(tableName);
            bufferPool.addPage(tableName, newPage);
        }
        // Get the last page in the table
        int lastPageId = fileManager.getPageCount(tableName) - 1;
        Page page = bufferPool.getPage(tableName, lastPageId);
        // If the last page is full, allocate a new page
        if (page.isFull()) {
            Page newPage = fileManager.allocatePage(tableName);
            bufferPool.addPage(tableName, newPage);
            page = newPage;
        }
        // Reorder values to match table schema if a specific column order was provided
        List<String> recordValues;
        if (columnOrder != null && !columnOrder.isEmpty()) {
            List<String> tableCols = catalogManager.getColumns(tableName);
            recordValues = new ArrayList<>(tableCols.size());
            // Initialize placeholder list
            for (int i = 0; i < tableCols.size(); i++) {
                recordValues.add(null);
            }
            for (int i = 0; i < columnOrder.size(); i++) {
                String colName = columnOrder.get(i);
                int idx = tableCols.indexOf(colName);
                recordValues.set(idx, values.get(i));
            }
            // If any unspecified columns (should not happen if insert covers all columns), set as empty
            for (int i = 0; i < recordValues.size(); i++) {
                if (recordValues.get(i) == null) {
                    recordValues.set(i, "");
                }
            }
        } else {
            // If no specific column order, assume values align with table schema order
            recordValues = new ArrayList<>(values);
        }
        boolean ok = page.addRecord(recordValues);
        return ok ? 1 : 0;
    }

    // Retrieve all records from the table (returns a list of records, each record is a list of values)
    public List<List<String>> selectAllRecords(String tableName) {
        List<List<String>> result = new ArrayList<>();
        int pageCount = fileManager.getPageCount(tableName);
        for (int pid = 0; pid < pageCount; pid++) {
            Page page = bufferPool.getPage(tableName, pid);
            for (List<String> record : page.getRecords()) {
                result.add(new ArrayList<>(record));
            }
        }
        return result;
    }

    // Delete records from the table that match the given condition. Returns number of records deleted.
    public int deleteRecords(String tableName, Condition condition) {
        int deletedCount = 0;
        int pageCount = fileManager.getPageCount(tableName);
        for (int pid = 0; pid < pageCount; pid++) {
            Page page = bufferPool.getPage(tableName, pid);
            if (condition == null) {
                // Delete all records on this page
                int count = page.getRecords().size();
                if (count > 0) {
                    page.getRecords().clear();
                    page.setDirty(true);
                    deletedCount += count;
                }
            } else {
                List<List<String>> records = page.getRecords();
                int initialSize = records.size();
                // Remove any record that satisfies the condition
                records.removeIf(rec -> catalogManager.evaluateCondition(tableName, condition, rec));
                int newSize = records.size();
                if (newSize < initialSize) {
                    page.setDirty(true);
                    deletedCount += (initialSize - newSize);
                }
            }
        }
        return deletedCount;
    }
}
