package com.skillroute.result;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分页信封（04 §2.3：page 从 1 起，默认 10 最大 100）。
 *
 * @param <T> 列表元素类型
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {

    /** 当前页数据 */
    private List<T> list;
    /** 满足筛选的总条数 */
    private long total;
    /** 当前页码（从 1 起） */
    private long page;
    /** 页大小（默认 10，上限 100） */
    private long pageSize;
}
