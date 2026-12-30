package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.StudentRouteRel;

/**
 * 学员-路线在学关系表访问（student_route_rel）。
 */
@Mapper
public interface StudentRouteRelMapper extends BaseMapper<StudentRouteRel> {
}
