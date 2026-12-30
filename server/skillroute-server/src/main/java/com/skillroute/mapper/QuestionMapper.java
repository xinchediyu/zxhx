package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.Question;

/**
 * 逻辑题目表访问（question，批 2 仅错题摘要链路用）。
 */
@Mapper
public interface QuestionMapper extends BaseMapper<Question> {
}
