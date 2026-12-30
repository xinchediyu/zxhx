package com.skillroute.service;

import com.skillroute.context.AuthUser;
import com.skillroute.domain.dto.BilibiliVideoCreateDto;
import com.skillroute.domain.dto.BilibiliVideoUpdateDto;
import com.skillroute.domain.dto.ImportCommitDto;
import com.skillroute.domain.query.BilibiliVideoQuery;
import com.skillroute.domain.vo.BilibiliVideoVo;
import com.skillroute.domain.vo.ImportCommitVo;
import com.skillroute.domain.vo.ImportPreviewVo;
import com.skillroute.domain.vo.RecheckVo;
import com.skillroute.result.PageResult;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * B2 B 站课程库服务（B-B2-01~08，BR-BILI-01~05，04 §4.2）。
 * 实现见 service/impl/AdminBilibiliVideoServiceImpl。
 */
public interface AdminBilibiliVideoService {

    /** B-B2-01 视频列表（失效标红 + ref_course_count 计算字段） */
    PageResult<BilibiliVideoVo> list(BilibiliVideoQuery query);

    /** B-B2-02 手工录入（BV 格式校验 + 拉取 B 站元数据 + 唯一） */
    BilibiliVideoVo create(BilibiliVideoCreateDto request, AuthUser operator);

    /** B-B2-03 视频修改（title 手工修正，bv_code 不可改） */
    BilibiliVideoVo update(Long id, BilibiliVideoUpdateDto request, AuthUser operator);

    /** B-B2-04 视频删除（已发布课程禁删；草稿课程需 confirm） */
    Map<String, Object> delete(Long id, String confirm, AuthUser operator);

    /** B-B2-05 批量导入预检（≤5MB ≤2000 行，重复 BV 整份拒绝，Redis 暂存 30 分钟） */
    ImportPreviewVo preview(MultipartFile file, AuthUser operator);

    /** B-B2-06 批量导入确认（batch_id 落库含元数据拉取，幂等键，整批事务） */
    ImportCommitVo commit(ImportCommitDto request, String idempotencyKey, AuthUser operator);

    /** B-B2-07 导入模板（表头=导入列名基准） */
    byte[] template();

    /** B-B2-08 失效检测-单个（手动补偿） */
    RecheckVo recheck(Long id, AuthUser operator);

    /** B-B2-08 失效检测-全量批量（手动触发；@Scheduled 每日复用） */
    Map<String, Object> recheckAll(AuthUser operator);

    /** 定时检测通知：有未读返回失效数并读后即清，无通知返回 0（2026-12-28） */
    long getRecheckNotice();
}
