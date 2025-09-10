package org.example.utils;

public final class Constants {
    private Constants() {}

    // 每页最多记录条数（演示用，调小便于观察换页/淘汰）
    public static final int MAX_RECORDS_PER_PAGE = 4;

    // 缓冲池最多缓存页数
    public static final int BUFFER_POOL_CAPACITY = 3;
}
