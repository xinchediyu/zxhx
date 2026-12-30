package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.RouteStage;

/**
 * 路线-阶段编排表访问（route_stage）。
 */
@Mapper
public interface RouteStageMapper extends BaseMapper<RouteStage> {
}
