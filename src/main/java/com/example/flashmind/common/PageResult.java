package com.example.flashmind.common;

import java.util.List;

/** total 为符合条件的记录总数，records 仅包含当前页的数据。 */
public record PageResult<T>(long total, long page, long size, List<T> records) {}
