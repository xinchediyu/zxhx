package com.skillroute.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.skillroute.domain.entity.BilibiliVideo;

/**
 * B 站视频表访问（bilibili_video）。
 */
@Mapper
public interface BilibiliVideoMapper extends BaseMapper<BilibiliVideo> {
}
