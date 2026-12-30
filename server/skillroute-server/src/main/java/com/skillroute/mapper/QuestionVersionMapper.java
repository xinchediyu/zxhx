package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.QuestionVersion;

/**
 * 题目版本表访问（question_version，批 2 仅删除引用校验）。
 */
@Mapper
public interface QuestionVersionMapper extends BaseMapper<QuestionVersion> {
}
