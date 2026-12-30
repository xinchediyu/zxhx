package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.Subject;

/**
 * 学科表访问（subject）。
 */
@Mapper
public interface SubjectMapper extends BaseMapper<Subject> {
}
