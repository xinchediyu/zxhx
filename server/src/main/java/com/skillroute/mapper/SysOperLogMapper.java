package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.skillroute.domain.entity.SysOperLog;
import org.apache.ibatis.annotations.Mapper;

/** 操作日志 Mapper（MyBatis-Plus，03 §44） */
@Mapper
public interface SysOperLogMapper extends BaseMapper<SysOperLog> {
}
