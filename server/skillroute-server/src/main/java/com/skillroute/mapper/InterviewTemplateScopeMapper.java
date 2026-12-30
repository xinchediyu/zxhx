package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.InterviewTemplateScope;

/**
 * 面试模板题目范围表访问（interview_template_scope，批 2 仅删除引用校验）。
 */
@Mapper
public interface InterviewTemplateScopeMapper extends BaseMapper<InterviewTemplateScope> {
}
