package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.CourseProgress;

/**
 * 课程学习进度表访问（course_progress）。
 */
@Mapper
public interface CourseProgressMapper extends BaseMapper<CourseProgress> {
}
