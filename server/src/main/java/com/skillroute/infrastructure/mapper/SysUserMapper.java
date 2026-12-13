package com.skillroute.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.infrastructure.entity.SysUser;

/**
 * 后台用户表访问（sys_user）。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
