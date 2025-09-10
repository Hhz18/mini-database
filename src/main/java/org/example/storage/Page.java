package org.example.storage;

import java.util.ArrayList;
import java.util.List;

public class Page {
    // Unique page identifier within its table
    private int id;
    // Maximum number of records this page can hold (capacity in number of records)
    private int capacity;
    // List of records stored in this page (each record is a list of column values)
    private List<List<String>> records;
    // Dirty flag indicating if the page has been modified in memory
    private boolean dirty;

    // Constructor for a new empty page with given id and capacity
    public Page(int id, int capacity) {
        this.id = id;
        this.capacity = capacity;
        this.records = new ArrayList<>();
        this.dirty = false;
    }

    // Copy constructor: create a new Page as a deep copy of an existing page
    public Page(Page other) {
        this.id = other.id;
        this.capacity = other.capacity;
        this.records = new ArrayList<>();
        for (List<String> rec : other.records) {
            // Copy each record (list of values)
            this.records.add(new ArrayList<>(rec));
        }
        // New copy is considered clean
        this.dirty = false;
    }

    // Add a new record to this page. Returns true if successful, false if page is already full.
    public boolean addRecord(List<String> record) {
        if (records.size() >= capacity) {
            return false;
        }
        records.add(new ArrayList<>(record));
        this.dirty = true;
        return true;
    }

    // Check if the page is full (no more records can be added)
    public boolean isFull() {
        return records.size() >= capacity;
    }

    // Mark this page as dirty or clean
    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    // Check if this page has unflushed modifications
    public boolean isDirty() {
        return dirty;
    }

    // Get this page's id
    public int getId() {
        return id;
    }

    // Get all records stored in this page
    public List<List<String>> getRecords() {
        return records;
    }
}
