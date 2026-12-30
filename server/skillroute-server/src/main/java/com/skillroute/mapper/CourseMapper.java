package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.Course;

/**
 * 课程表访问（course）。
 */
@Mapper
public interface CourseMapper extends BaseMapper<Course> {
}
