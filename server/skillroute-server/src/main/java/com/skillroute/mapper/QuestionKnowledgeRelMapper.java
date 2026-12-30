package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.QuestionKnowledgeRel;

/**
 * 题目-知识点关联表访问（question_knowledge_rel，批 2 仅删除引用校验）。
 */
@Mapper
public interface QuestionKnowledgeRelMapper extends BaseMapper<QuestionKnowledgeRel> {
}
