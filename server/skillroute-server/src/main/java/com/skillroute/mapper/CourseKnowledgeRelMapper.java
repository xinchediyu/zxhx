package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.CourseKnowledgeRel;

/**
 * 课程-知识点关联表访问（course_knowledge_rel）。
 */
@Mapper
public interface CourseKnowledgeRelMapper extends BaseMapper<CourseKnowledgeRel> {
}
