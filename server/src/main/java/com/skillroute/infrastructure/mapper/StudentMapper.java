package com.skillroute.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.infrastructure.entity.Student;

/**
 * 学员表访问（student）。
 */
@Mapper
public interface StudentMapper extends BaseMapper<Student> {
}
