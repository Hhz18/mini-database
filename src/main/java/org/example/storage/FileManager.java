package org.example.storage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class  FileManager {
    // Simulated disk storage: map of table name to list of stored Pages
    private Map<String, List<Page>> dataFiles;

    public FileManager() {
        dataFiles = new HashMap<>();
    }

    // Create a new table file (initialize an empty list of pages for that table)
    public boolean createTableFile(String tableName) {
        if (dataFiles.containsKey(tableName)) {
            return false;
        }
        dataFiles.put(tableName, new ArrayList<>());
        return true;
    }

    // Allocate a new page for the given table and return a copy for buffer pool use.
    public Page allocatePage(String tableName) {
        List<Page> pages = dataFiles.get(tableName);
        if (pages == null) {
            throw new IllegalArgumentException("Table " + tableName + " not found in FileManager");
        }
        int newPageId = pages.size();
        // Create a new empty page for storage
        Page storedPage = new Page(newPageId, com.minidb.utils.Constants.MAX_RECORDS_PER_PAGE);
        pages.add(storedPage);
        // Return an in-memory copy of the new page
        return new Page(storedPage);
    }

    // Read a page from "disk" (returns a new Page object copied from stored data)
    public Page readPage(String tableName, int pageId) {
        List<Page> pages = dataFiles.get(tableName);
        if (pages == null || pageId < 0 || pageId >= pages.size()) {
            throw new IllegalArgumentException("Page " + pageId + " not found for table " + tableName);
        }
        Page storedPage = pages.get(pageId);
        // Return a copy to ensure in-memory modifications don't directly affect storedPage
        return new Page(storedPage);
    }

    // Write (flush) a page to "disk" (copies the data from given page to the stored page list)
    public void writePage(String tableName, Page page) {
        List<Page> pages = dataFiles.get(tableName);
        if (pages == null || page.getId() < 0 || page.getId() >= pages.size()) {
            throw new IllegalArgumentException("Page " + page.getId() + " not found for table " + tableName);
        }
        // Replace the stored page content with a copy of the provided page
        pages.set(page.getId(), new Page(page));
    }

    // Get the total number of pages for a table
    public int getPageCount(String tableName) {
        List<Page> pages = dataFiles.get(tableName);
        if (pages == null) {
            return 0;
        }
        return pages.size();
    }
}
