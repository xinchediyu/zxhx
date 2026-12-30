package com.skillroute.controller.admin;

import com.skillroute.annotation.RequirePermission;
import com.skillroute.context.AuthUser;
import com.skillroute.enums.VideoStatus;
import com.skillroute.domain.dto.BilibiliVideoCreateDto;
import com.skillroute.domain.dto.BilibiliVideoUpdateDto;
import com.skillroute.domain.dto.ImportCommitDto;
import com.skillroute.domain.query.BilibiliVideoQuery;
import com.skillroute.domain.vo.BilibiliVideoVo;
import com.skillroute.domain.vo.ImportCommitVo;
import com.skillroute.domain.vo.ImportPreviewVo;
import com.skillroute.domain.vo.RecheckVo;
import com.skillroute.result.PageResult;
import com.skillroute.result.R;
import com.skillroute.service.AdminBilibiliVideoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * B2 B 站课程库（B-B2-01~08，04 §4.2）。
 */
@RestController
@RequestMapping("/api/admin/bilibili-videos")
@Slf4j
@Tag(name = "B 站课程库")
@RequiredArgsConstructor
public class AdminBilibiliVideoController {

    private final AdminBilibiliVideoService videoService;

    /**
     * B-B2-01 视频列表（失效标红 + ref_course_count）
     *
     * @param videoStatus 状态筛选（可空 1=正常/2=已失效）
     * @param keyword 关键词（可空，匹配标题或 BV）
     * @param page 页码（从 1 起，默认 1）
     * @param pageSize 页大小（默认 10，上限 100）
     * @return 统一响应（分页视频列表）
     */
    @GetMapping
    @Operation(summary = "视频列表查询")
    public R<PageResult<BilibiliVideoVo>> list(
            @RequestParam(value = "video_status", required = false) VideoStatus videoStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long pageSize) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(pageSize, 1), 100);
        log.info("B-B2-01 视频列表 videoStatus={} keyword={} page={} pageSize={}",
                videoStatus, keyword, safePage, safeSize);
        return R.ok(videoService.list(new BilibiliVideoQuery(
                videoStatus, keyword, safePage, safeSize)));
    }

    /**
     * B-B2-02 手工录入（201；拉取 B 站元数据，失败 503 code=50004）
     *
     * @param request 录入请求体（bv_code 唯一）
     * @param operator 当前操作人
     * @return 统一响应（新建视频，HTTP 201）
     */
    @PostMapping
    @RequirePermission("bili:add")
    @Operation(summary = "手工录入视频")
    public ResponseEntity<R<BilibiliVideoVo>> create(
            @Valid @RequestBody BilibiliVideoCreateDto request,
            @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B2-02 视频录入 bvCode={} operator={}", request.getBvCode(), operator.username());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(R.ok(videoService.create(request, operator)));
    }

    /**
     * B-B2-03 视频修改（title 手工修正，bv_code 不可改）
     *
     * @param id 视频 ID
     * @param request 修改请求体（title 选填）
     * @param operator 当前操作人
     * @return 统一响应（修改后的视频）
     */
    @PutMapping("/{id}")
    @RequirePermission("bili:update")
    @Operation(summary = "修改视频")
    public R<BilibiliVideoVo> update(@PathVariable Long id,
                                     @Valid @RequestBody BilibiliVideoUpdateDto request,
                                     @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B2-03 视频修改 id={} operator={}", id, operator.username());
        return R.ok(videoService.update(id, request, operator));
    }

    /**
     * B-B2-04 视频删除（已发布课程禁删；草稿课程需 confirm=true）
     *
     * @param id 视频 ID
     * @param confirm 二次确认标记（有草稿课程引用时须为 true）
     * @param operator 当前操作人
     * @return 统一响应（删除结果，data 为空对象）
     */
    @DeleteMapping("/{id}")
    @RequirePermission("bili:delete")
    @Operation(summary = "删除视频")
    public R<Map<String, Object>> delete(@PathVariable Long id,
                                         @RequestParam(required = false) String confirm,
                                         @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B2-04 视频删除 id={} confirm={} operator={}", id, confirm, operator.username());
        return R.ok(videoService.delete(id, confirm, operator));
    }

    /**
     * B-B2-05 批量导入预检（≤5MB ≤2000 行；错误整份拒绝）
     *
     * @param file Excel 文件（multipart）
     * @param operator 当前操作人
     * @return 统一响应（预检结果；错误时 batchId 为 null）
     */
    @PostMapping("/import/preview")
    @RequirePermission("bili:add")
    @Operation(summary = "批量导入预检")
    public R<ImportPreviewVo> preview(@RequestParam("file") MultipartFile file,
                                      @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B2-05 导入预检 fileName={} size={}", file.getOriginalFilename(), file.getSize());
        return R.ok(videoService.preview(file, operator));
    }

    /**
     * B-B2-06 批量导入确认（幂等键；整批事务回滚）
     *
     * @param request 批次 ID（预检返回）
     * @param idempotencyKey 幂等票据（Idempotency-Key 请求头）
     * @param operator 当前操作人
     * @return 统一响应（导入结果）
     */
    @PostMapping("/import/commit")
    @RequirePermission("bili:add")
    @Operation(summary = "批量导入确认")
    public R<ImportCommitVo> commit(
            @Valid @RequestBody ImportCommitDto request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B2-06 导入确认 batchId={} operator={}", request.getBatchId(), operator.username());
        return R.ok(videoService.commit(request, idempotencyKey, operator));
    }

    /**
     * B-B2-07 导入模板下载（表头=导入列名基准）
     *
     * @return xlsx 文件流
     */
    @GetMapping("/import/template")
    @Operation(summary = "导入模板下载")
    public ResponseEntity<byte[]> template() {
        log.info("B-B2-07 导入模板下载");
        String encoded = URLEncoder.encode("B站视频导入模板.xlsx", StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename*=UTF-8''" + encoded)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(videoService.template());
    }

    /**
     * B-B2-08 失效检测-单个（手动补偿）
     *
     * @param id 视频 ID
     * @param operator 当前操作人
     * @return 统一响应（检测结果）
     */
    @PostMapping("/{id}/recheck")
    @RequirePermission("bili:check")
    @Operation(summary = "失效检测（单个）")
    public R<RecheckVo> recheck(@PathVariable Long id,
                                @AuthenticationPrincipal AuthUser operator) {
        log.info("B-B2-08 失效检测 id={} operator={}", id, operator.username());
        return R.ok(videoService.recheck(id, operator));
    }

    /**
     * B-B2-08 失效检测-全量批量（手动触发）
     *
     * @param operator 当前操作人
     * @return 统一响应（统计 total/normal/invalid/skipped）
     */
    @PostMapping("/recheck")
    @RequirePermission("bili:check")
    @Operation(summary = "失效检测（全量）")
    public R<Map<String, Object>> recheckAll(@AuthenticationPrincipal AuthUser operator) {
        log.info("B-B2-08 失效检测全量 operator={}", operator.username());
        return R.ok(videoService.recheckAll(operator));
    }

    /**
     * 定时检测通知（2026-12-28）：进入管理端时查询，读后即清
     *
     * @return 统一响应（invalid_count=失效视频数，无通知=0）
     */
    @GetMapping("/recheck-notice")
    @Operation(summary = "定时失效检测通知（读后即清）")
    public R<Map<String, Object>> recheckNotice() {
        long invalidCount = videoService.getRecheckNotice();
        return R.ok(Map.of("invalid_count", invalidCount));
    }
}
