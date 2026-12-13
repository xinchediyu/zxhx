package com.skillroute.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.infrastructure.entity.SysMenu;

/**
 * 菜单/按钮权限表访问（sys_menu）。
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {
}
