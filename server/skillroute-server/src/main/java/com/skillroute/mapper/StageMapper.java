package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.Stage;

/**
 * 阶段表访问（stage）。
 */
@Mapper
public interface StageMapper extends BaseMapper<Stage> {
}
