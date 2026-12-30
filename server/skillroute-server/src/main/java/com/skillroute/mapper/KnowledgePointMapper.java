package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.KnowledgePoint;

/**
 * 知识点表访问（knowledge_point）。
 */
@Mapper
public interface KnowledgePointMapper extends BaseMapper<KnowledgePoint> {
}
