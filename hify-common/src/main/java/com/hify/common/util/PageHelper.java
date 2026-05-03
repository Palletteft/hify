package com.hify.common.util;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hify.common.web.PageResult;

public class PageHelper {

    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    public static <T> Page<T> toPage(int page, int pageSize) {
        int size = pageSize <= 0 ? DEFAULT_SIZE : Math.min(pageSize, MAX_SIZE);
        int current = Math.max(page, 1);
        return new Page<>(current, size);
    }

    public static <T> PageResult<java.util.List<T>> toPageResult(IPage<T> iPage) {
        return PageResult.ok(
                iPage.getRecords(),
                iPage.getTotal(),
                (int) iPage.getCurrent(),
                (int) iPage.getSize()
        );
    }
}
