package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.SysRole;

/**
 * 角色表访问（sys_role）。
 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {
}
