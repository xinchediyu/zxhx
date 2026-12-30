package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.Route;

/**
 * 学习路线表访问（route）。
 */
@Mapper
public interface RouteMapper extends BaseMapper<Route> {
}
