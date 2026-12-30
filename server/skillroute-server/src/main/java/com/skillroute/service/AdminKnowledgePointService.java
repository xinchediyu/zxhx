package com.skillroute.service;

import com.skillroute.context.AuthUser;
import com.skillroute.domain.dto.CreateKnowledgePointDto;
import com.skillroute.domain.dto.UpdateKnowledgePointDto;
import com.skillroute.domain.query.KnowledgePointQuery;
import com.skillroute.domain.vo.KnowledgePointVo;
import com.skillroute.result.PageResult;

import java.util.Map;

/**
 * B1 知识点管理服务（B-B1-14~17，BR-CONT-01/02/07，04 §4.1，DQ-6 两级挂学科）。
 * 实现见 service/impl/AdminKnowledgePointServiceImpl。
 */
public interface AdminKnowledgePointService {

    /** B-B1-14 知识点列表（subject_id 必填；page 空=全量两级平铺，否则分页） */
    PageResult<KnowledgePointVo> list(KnowledgePointQuery query);

    /** B-B1-15 知识点新增（两级约束：一级 parent_id=0，二级须同学科一级点） */
    KnowledgePointVo create(CreateKnowledgePointDto request, AuthUser operator);

    /** B-B1-16 知识点修改（层级与学科不可改） */
    KnowledgePointVo update(Long id, UpdateKnowledgePointDto request, AuthUser operator);

    /** B-B1-17 知识点删除（一级点须无子级；已上架题目禁删；非关键需 confirm） */
    Map<String, Object> delete(Long id, String confirm, AuthUser operator);
}
