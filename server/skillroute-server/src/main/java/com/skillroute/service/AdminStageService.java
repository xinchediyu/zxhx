package com.skillroute.service;

import com.skillroute.context.AuthUser;
import com.skillroute.domain.dto.CreateStageDto;
import com.skillroute.domain.dto.UpdateStageDto;
import com.skillroute.domain.query.StageQuery;
import com.skillroute.domain.vo.StageVo;
import com.skillroute.result.PageResult;

import java.util.Map;

/**
 * B1 阶段管理服务（B-B1-05~08，BR-CONT-01/02/07，04 §4.1）。
 * 实现见 service/impl/AdminStageServiceImpl。
 */
public interface AdminStageService {

    /** B-B1-05 阶段列表（page 为空=全量，否则分页；含 subject_name） */
    PageResult<StageVo> list(StageQuery query);

    /** B-B1-06 阶段新增（subject_id 存在未删；同学科内名称唯一） */
    StageVo create(CreateStageDto request, AuthUser operator);

    /** B-B1-07 阶段修改（subject_id 不可改） */
    StageVo update(Long id, UpdateStageDto request, AuthUser operator);

    /** B-B1-08 阶段删除（已上架题目/已发布路线禁删；非关键需 confirm） */
    Map<String, Object> delete(Long id, String confirm, AuthUser operator);
}
