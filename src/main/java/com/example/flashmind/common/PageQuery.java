package com.example.flashmind.common;

/** 卡组和闪卡列表从第 1 页开始，每页最多 100 条。生成历史单独使用从 0 开始的页码。 */
public record PageQuery(long page, long size) {
    public PageQuery {
        if (page < 1) page = 1;
        if (size < 1) size = 10;
        if (size > 100) size = 100;
    }
    public long offset() { return (page - 1) * size; }
}
