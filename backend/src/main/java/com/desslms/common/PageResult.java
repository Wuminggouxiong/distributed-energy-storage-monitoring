package com.desslms.common;

import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;
import java.util.function.Function;

public record PageResult<T>(List<T> records, long total, long pageNum, long pageSize) {

    public static <E, T> PageResult<T> from(IPage<E> page, Function<E, T> mapper) {
        return new PageResult<>(
                page.getRecords().stream().map(mapper).toList(),
                page.getTotal(),
                page.getCurrent(),
                page.getSize()
        );
    }
}
