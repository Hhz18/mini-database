package com.minidb.utils;

public enum TokenType {
    KEYWORD,       // 关键字
    IDENTIFIER,    // 标识符（表名/列名/类型名）
    CONST_STRING,  // 字符串常量
    CONST_NUMBER,  // 数值常量
    OPERATOR,      // 运算符 = != <> < <= > >= !
    DELIMITER,     // 分隔符 (, ) , ; *
    EOF            // 结束
}
