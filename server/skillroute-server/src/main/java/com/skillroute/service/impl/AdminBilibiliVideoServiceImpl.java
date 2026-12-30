package com.skillroute.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.skillroute.client.BilibiliVideoClient;
import com.skillroute.utils.AliOssUtil;
import com.skillroute.context.AuthUser;
import com.skillroute.enums.ContentStatus;
import com.skillroute.enums.VideoStatus;
import com.skillroute.domain.dto.BilibiliVideoCreateDto;
import com.skillroute.domain.dto.BilibiliVideoUpdateDto;
import com.skillroute.domain.dto.ImportCommitDto;
import com.skillroute.domain.entity.BilibiliVideo;
import com.skillroute.domain.entity.Course;
import com.skillroute.domain.query.BilibiliVideoQuery;
import com.skillroute.domain.vo.BilibiliVideoVo;
import com.skillroute.domain.vo.ImportCommitVo;
import com.skillroute.domain.vo.ImportPreviewVo;
import com.skillroute.domain.vo.RecheckVo;
import com.skillroute.exception.BaseException;
import com.skillroute.mapper.BilibiliVideoMapper;
import com.skillroute.mapper.CourseMapper;
import com.skillroute.redis.BilibiliImportBatchManager;
import com.skillroute.redis.IdempotencyManager;
import com.skillroute.redis.RecheckNoticeManager;
import com.skillroute.result.PageResult;
import com.skillroute.result.R;
import com.skillroute.service.AdminBilibiliVideoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import com.skillroute.constant.BiliMessageConstant;
import com.skillroute.constant.MessageConstant;
import com.skillroute.exception.DeletionNotAllowedException;
import com.skillroute.exception.DuplicateException;
import com.skillroute.exception.ExcelRejectedException;
import com.skillroute.exception.ResourceNotFoundException;
import com.skillroute.exception.SystemException;
import com.skillroute.exception.ThirdPartyUnavailableException;

/**
 * B2 B 站课程库（B-B2-01~08，BR-BILI-01~05）：
 * 列表（失效标红+引用计数）/录入（拉元数据）/修改/删除（矩阵）/两步导入（POI 列名识别+Redis 批次）/失效检测（手动+每日定时）。
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AdminBilibiliVideoServiceImpl implements AdminBilibiliVideoService {

    /** 单次导入上限（4.9-7：课程 2000 行/次） */
    private static final int IMPORT_MAX_ROWS = 2000;
    /** 上传文件大小上限（4.9-7：≤5MB） */
    private static final long IMPORT_MAX_BYTES = 5L * 1024 * 1024;

    private final BilibiliVideoMapper bilibiliVideoMapper;
    private final CourseMapper courseMapper;
    private final BilibiliVideoClient bilibiliVideoClient;
    private final BilibiliImportBatchManager importBatchManager;
    private final IdempotencyManager idempotencyManager;
    private final OperLogServiceImpl operLogService;
    private final RecheckNoticeManager recheckNoticeManager;
    private final AliOssUtil aliOssUtil;

    /**
     * B-B2-01 视频列表（ref_course_count 批量聚合避免 N+1；失效标红由前端按 video_status 渲染）
     * @param query 筛选条件（video_status/keyword/分页）
     * @return 分页视频列表
     */
    @Override
    public PageResult<BilibiliVideoVo> list(BilibiliVideoQuery query) {
        QueryWrapper<BilibiliVideo> wrapper = new QueryWrapper<BilibiliVideo>()
                .eq("deleted", 0)
                .eq(query.getVideoStatus() != null,
                        "video_status", query.getVideoStatus())
                .and(query.getKeyword() != null && !query.getKeyword().isBlank(), w -> w
                        .like("title", (query.getKeyword() == null ? "" : query.getKeyword().trim()))
                        .or().like("bv_code", (query.getKeyword() == null ? "" : query.getKeyword().trim())))
                .orderByDesc("update_time");
        Page<BilibiliVideo> result = bilibiliVideoMapper.selectPage(new Page<>(
                Math.max(query.getPage() == null ? 1 : query.getPage(), 1),
                Math.min(Math.max(query.getPageSize() == null ? 10 : query.getPageSize(), 1), 100)),
                wrapper);
        Map<Long, Long> refCounts = refCourseCounts(result.getRecords());
        List<BilibiliVideoVo> list = result.getRecords().stream()
                .map(v -> toView(v, refCounts.getOrDefault(v.getId(), 0L))).toList();
        return new PageResult<>(list, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * B-B2-02 手工录入（BV 唯一 + 拉取 B 站元数据；拉取失败 503 code=50004）
     * @param request 录入请求体
     * @param operator 当前操作人
     * @return 新建视频（HTTP 201 由控制器包装）
     */
    @Transactional
    @Override
    public BilibiliVideoVo create(BilibiliVideoCreateDto request, AuthUser operator) {
        String bvCode = request.getBvCode().trim();
        requireBvFree(bvCode, null);
        BilibiliVideoClient.VideoMetadata meta = bilibiliVideoClient.fetchMetadata(bvCode);
        BilibiliVideo video = new BilibiliVideo();
        video.setBvCode(bvCode);
        video.setTitle(meta.titleOrDefault(request.getTitle()));
        video.setCoverUrl(transferCoverToOss(meta.coverUrl(), bvCode));
        video.setDurationSec(meta.durationSec());
        video.setUpName(meta.upName());
        video.setVideoStatus(VideoStatus.NORMAL);
        video.setLastCheckAt(LocalDateTime.now());
        video.setDeleted(0L);
        video.setCreateUser(operator.userId());
        video.setUpdateUser(operator.userId());
        bilibiliVideoMapper.insert(video);
        operLogService.success("content", "bili_video_create",
                "{\"bv_code\":\"" + bvCode + "\"}", operator);
        return toView(video, 0L);
    }

    /**
     * B-B2-03 视频修改（title 手工修正；bv_code 不可改）
     * @param id 视频 ID
     * @param request 修改请求体
     * @param operator 当前操作人
     * @return 修改后的视频
     */
    @Transactional
    @Override
    public BilibiliVideoVo update(Long id, BilibiliVideoUpdateDto request, AuthUser operator) {
        BilibiliVideo video = requireVideo(id);
        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            video.setTitle(request.getTitle().trim());
        }
        video.setUpdateUser(operator.userId());
        bilibiliVideoMapper.updateById(video);
        operLogService.success("content", "bili_video_update", "{\"id\":" + id + "}", operator);
        return toView(video, refCourseCount(id));
    }

    /**
     * B-B2-04 视频删除（矩阵 03 §4.2：已发布课程禁删；草稿课程需 confirm）
     * @param id 视频 ID
     * @param confirm 二次确认标记（有草稿课程引用时须为 true）
     * @param operator 当前操作人
     * @return 删除结果（data 为空对象）
     */
    @Transactional
    @Override
    public Map<String, Object> delete(Long id, String confirm, AuthUser operator) {
        requireVideo(id);
        long published = courseMapper.selectCount(new QueryWrapper<Course>()
                .eq("video_id", id).eq("status", ContentStatus.PUBLISHED).eq("deleted", 0));
        if (published > 0) {
            throw new DeletionNotAllowedException(String.format(BiliMessageConstant.VIDEO_REF_PUBLISHED, published));
        }
        long draft = courseMapper.selectCount(new QueryWrapper<Course>()
                .eq("video_id", id).ne("status", ContentStatus.PUBLISHED).eq("deleted", 0));
        if (draft > 0 && !"true".equalsIgnoreCase(confirm)) {
            throw new DeletionNotAllowedException(String.format(BiliMessageConstant.VIDEO_REF_DRAFT, draft));
        }
        BilibiliVideo video = requireVideo(id);
        video.setDeleted(video.getId());
        video.setUpdateUser(operator.userId());
        bilibiliVideoMapper.updateById(video);
        operLogService.success("content", "bili_video_delete", "{\"id\":" + id + "}", operator);
        return Map.of();
    }

    /**
     * B-B2-05 批量导入预检（大小/行数/格式/库内重复校验；错误整份拒绝；通过则 Redis 暂存 30 分钟）
     * @param file Excel 文件（≤5MB ≤2000 行）
     * @param operator 当前操作人
     * @return 预检结果（错误时 batchId 为 null 不可提交）
     */
    @Override
    public ImportPreviewVo preview(MultipartFile file, AuthUser operator) {
        if (file == null || file.isEmpty()) {
            throw new ExcelRejectedException(BiliMessageConstant.IMPORT_FILE_EMPTY);
        }
        if (file.getSize() > IMPORT_MAX_BYTES) {
            throw new ExcelRejectedException(BiliMessageConstant.IMPORT_FILE_TOO_LARGE);
        }
        List<RawRow> rows = parseExcel(file);
        if (rows.size() > IMPORT_MAX_ROWS) {
            throw new ExcelRejectedException(String.format(BiliMessageConstant.IMPORT_ROWS_EXCEEDED, IMPORT_MAX_ROWS));
        }
        // 库内重复 BV 一次批量查出（避免 N+1）
        Set<String> existing = existingBvCodes(rows.stream().map(RawRow::bvCode).toList());
        List<ImportPreviewVo.ImportErrorRow> errorRows = new ArrayList<>();
        List<ImportPreviewVo.ImportWarningRow> warningRows = new ArrayList<>();
        List<ImportPreviewVo.ImportItem> items = new ArrayList<>();
        int okRows = 0;
        for (RawRow row : rows) {
            int rowNo = row.rowNo();
            if (row.bvCode() == null || row.bvCode().isBlank()) {
                errorRows.add(new ImportPreviewVo.ImportErrorRow(
                        rowNo, "bv_code", "BV 号不能为空"));
                items.add(new ImportPreviewVo.ImportItem(
                        rowNo, "", row.title(), "duplicate"));
                continue;
            }
            if (!BilibiliVideoClient.isValidBvCode(row.bvCode())) {
                errorRows.add(new ImportPreviewVo.ImportErrorRow(
                        rowNo, "bv_code", "BV 号格式不正确"));
                items.add(new ImportPreviewVo.ImportItem(
                        rowNo, row.bvCode(), row.title(), "duplicate"));
                continue;
            }
            if (existing.contains(row.bvCode())) {
                errorRows.add(new ImportPreviewVo.ImportErrorRow(
                        rowNo, "bv_code", "BV 号已存在"));
                items.add(new ImportPreviewVo.ImportItem(
                        rowNo, row.bvCode(), row.title(), "duplicate"));
                continue;
            }
            if (row.title() == null || row.title().isBlank()) {
                warningRows.add(new ImportPreviewVo.ImportWarningRow(
                        rowNo, "名称为空，导入时将自动获取视频名称"));
            }
            okRows++;
            items.add(new ImportPreviewVo.ImportItem(
                    rowNo, row.bvCode(), row.title(), "new"));
        }
        // 错误阻断：整份拒绝，不生成批次
        String batchId = null;
        if (errorRows.isEmpty()) {
            List<BilibiliImportBatchManager.BatchPayload.BatchItem> batchItems = items.stream()
                    .map(i -> new BilibiliImportBatchManager.BatchPayload.BatchItem(
                            i.getRowNo(), i.getBvCode(), i.getTitle()))
                    .toList();
            batchId = importBatchManager.save(
                    new BilibiliImportBatchManager.BatchPayload(batchItems));
        }
        return new ImportPreviewVo(rows.size(), okRows, errorRows, warningRows, items, batchId);
    }

    /**
     * B-B2-06 批量导入确认（幂等键 + 批次校验 + 元数据拉取 + 整批事务回滚）
     * @param request 批次 ID
     * @param idempotencyKey 幂等票据（Idempotency-Key 请求头）
     * @param operator 当前操作人
     * @return 导入结果（失败行整批回滚后为异常，成功时 failedRows 空）
     */
    @Transactional
    @Override
    public ImportCommitVo commit(ImportCommitDto request, String idempotencyKey,
                                 AuthUser operator) {
        String payload = "bili-import:" + request.getBatchId();
        if (!idempotencyManager.tryAcquire(
                "bilibili-videos/import/commit", idempotencyKey, payload)) {
            return new ImportCommitVo(0, List.of());
        }
        BilibiliImportBatchManager.BatchPayload batch = importBatchManager.load(
                request.getBatchId(), BilibiliImportBatchManager.BatchPayload.class);
        int imported = 0;
        for (BilibiliImportBatchManager.BatchPayload.BatchItem item : batch.items()) {
            // commit 阶段再校验一次：重复或格式变化 → 抛出整批回滚
            requireBvFree(item.bvCode(), null);
            BilibiliVideoClient.VideoMetadata meta =
                    bilibiliVideoClient.fetchMetadata(item.bvCode());
            BilibiliVideo video = new BilibiliVideo();
            video.setBvCode(item.bvCode());
            video.setTitle(meta.titleOrDefault(item.title()));
            video.setCoverUrl(transferCoverToOss(meta.coverUrl(), item.bvCode()));
            video.setDurationSec(meta.durationSec());
            video.setUpName(meta.upName());
            video.setVideoStatus(VideoStatus.NORMAL);
            video.setLastCheckAt(LocalDateTime.now());
            video.setDeleted(0L);
            video.setCreateUser(operator.userId());
            video.setUpdateUser(operator.userId());
            bilibiliVideoMapper.insert(video);
            imported++;
        }
        operLogService.success("content", "bili_video_import",
                "{\"batch_id\":\"" + request.getBatchId() + "\",\"count\":" + imported + "}",
                operator);
        return new ImportCommitVo(imported, List.of());
    }

    /**
     * B-B2-07 导入模板（表头=导入列名基准：BV号、名称）
     * @return xlsx 文件字节
     */
    @Override
    public byte[] template() {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("导入模板");
            Row head = sheet.createRow(0);
            head.createCell(0).setCellValue("BV号");
            head.createCell(1).setCellValue("名称");
            try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                workbook.write(out);
                return out.toByteArray();
            }
        } catch (IOException e) {
            throw new SystemException(BiliMessageConstant.TEMPLATE_GENERATE_FAILED);
        }
    }

    /**
     * B-B2-08 失效检测-单个（手动补偿；网络不可判定时报 503 提示重试）
     * @param id 视频 ID
     * @param operator 当前操作人
     * @return 检测结果
     */
    @Transactional
    @Override
    public RecheckVo recheck(Long id, AuthUser operator) {
        BilibiliVideo video = requireVideo(id);
        Boolean reachable = bilibiliVideoClient.checkReachable(video.getBvCode());
        if (reachable == null) {
            throw new ThirdPartyUnavailableException(BiliMessageConstant.RECHECK_FAILED);
        }
        video.setVideoStatus(reachable ? VideoStatus.NORMAL : VideoStatus.INVALID);
        video.setLastCheckAt(LocalDateTime.now());
        video.setUpdateUser(operator.userId());
        bilibiliVideoMapper.updateById(video);
        return new RecheckVo(video.getId(), video.getVideoStatus(), video.getLastCheckAt());
    }

    /**
     * B-B2-08 失效检测-全量批量（手动触发；不可判定的条目跳过不改状态）
     * @param operator 当前操作人（定时任务传 null，不写操作日志）
     * @return 统计 {total, normal, invalid, skipped}
     */
    @Transactional
    @Override
    public Map<String, Object> recheckAll(AuthUser operator) {
        List<BilibiliVideo> videos = bilibiliVideoMapper.selectList(
                new QueryWrapper<BilibiliVideo>().eq("deleted", 0));
        int normal = 0;
        int invalid = 0;
        int skipped = 0;
        for (BilibiliVideo video : videos) {
            Boolean reachable = bilibiliVideoClient.checkReachable(video.getBvCode());
            if (reachable == null) {
                skipped++;
                continue;
            }
            video.setVideoStatus(reachable ? VideoStatus.NORMAL : VideoStatus.INVALID);
            video.setLastCheckAt(LocalDateTime.now());
            bilibiliVideoMapper.updateById(video);
            if (reachable) {
                normal++;
            } else {
                invalid++;
            }
        }
        if (operator != null) {
            operLogService.success("content", "bili_video_recheck_all",
                    "{\"total\":" + videos.size() + ",\"invalid\":" + invalid + "}", operator);
        }
        log.info("B 站失效批量检测完成 total={} normal={} invalid={} skipped={}",
                videos.size(), normal, invalid, skipped);
        return Map.of("total", videos.size(), "normal", normal,
                "invalid", invalid, "skipped", skipped);
    }

    /**
     * 定时检测通知（2026-12-28）：有未读返回失效数并读后即清，无通知返回 0
     * @return 失效视频数（无通知=0）
     */
    @Override
    public long getRecheckNotice() {
        return recheckNoticeManager.consume();
    }

    // ---- 内部工具 ----

    /**
     * 封面转存 OSS（2026-12-27 拍板）：下载 B 站封面 → 校验 image/* → 按 BV 固定名上传（重拉幂等覆盖）。
     * 任何失败（下载/校验/上传）降级返回原地址，绝不阻断录入/导入主流程。
     * @param remoteUrl 元数据返回的封面地址
     * @param bvCode BV 号（objectName 幂等键）
     * @return OSS 地址；失败返回原地址
     */
    private String transferCoverToOss(String remoteUrl, String bvCode) {
        if (remoteUrl == null || remoteUrl.isBlank()) {
            return remoteUrl;
        }
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(3))
                    .build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(remoteUrl))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                log.warn("封面下载失败 status={} url={}，保留原地址", response.statusCode(), remoteUrl);
                return remoteUrl;
            }
            String contentType = response.headers().firstValue("content-type").orElse("");
            if (!contentType.startsWith("image/")) {
                log.warn("封面非图片类型 contentType={} url={}，保留原地址", contentType, remoteUrl);
                return remoteUrl;
            }
            return aliOssUtil.upload(response.body(), "bilibili/cover/" + bvCode + ".jpg");
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            log.warn("封面转存被中断 url={}，保留原地址", remoteUrl);
            return remoteUrl;
        } catch (Exception e) {
            log.warn("封面转存失败 url={}，保留原地址：{}", remoteUrl, e.getMessage());
            return remoteUrl;
        }
    }

    /**
     * POI 解析 Excel（表头按列名识别、列序可变；含表头行校验）
     * @param file 上传文件
     * @return 原始行列表（rowNo 从 2 起，1 为表头）
     */
    private List<RawRow> parseExcel(MultipartFile file) {
        try (InputStream in = file.getInputStream(); Workbook workbook = WorkbookFactory.create(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            Row head = sheet.getRow(sheet.getFirstRowNum());
            if (head == null) {
                throw new ExcelRejectedException(BiliMessageConstant.EXCEL_NO_HEADER_ROW);
            }
            int bvCol = -1;
            int titleCol = -1;
            for (int c = 0; c < head.getLastCellNum(); c++) {
                String name = cellText(head.getCell(c)).trim().toLowerCase(Locale.ROOT);
                if (bvCol < 0 && name.contains("bv")) {
                    bvCol = c;
                }
                if (titleCol < 0 && (name.contains("名称") || name.contains("title"))) {
                    titleCol = c;
                }
            }
            if (bvCol < 0) {
                throw new ExcelRejectedException(BiliMessageConstant.EXCEL_NO_BV_COLUMN);
            }
            List<RawRow> rows = new ArrayList<>();
            for (int r = sheet.getFirstRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                String bv = cellText(row.getCell(bvCol)).trim();
                String title = titleCol < 0 ? "" : cellText(row.getCell(titleCol)).trim();
                if (bv.isBlank() && title.isBlank()) {
                    continue;
                }
                rows.add(new RawRow(r + 1, bv, title));
            }
            return rows;
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.warn("导入文件解析失败: {}", e.getMessage());
            throw new ExcelRejectedException(BiliMessageConstant.EXCEL_FORMAT_INVALID);
        }
    }

    /**
     * 单元格取文本（数字/公式统一转字符串）
     * @param cell 单元格（可空）
     * @return 文本值
     */
    private String cellText(Cell cell) {
        if (cell == null) {
            return "";
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            double v = cell.getNumericCellValue();
            if (v == Math.floor(v) && !Double.isInfinite(v)) {
                return String.valueOf((long) v);
            }
            return String.valueOf(v);
        }
        return cell.toString();
    }

    /**
     * 批量查库内已存在的 BV 号（deleted=0）
     * @param bvCodes BV 号列表
     * @return 已存在集合
     */
    private Set<String> existingBvCodes(List<String> bvCodes) {
        List<String> distinct = bvCodes.stream().filter(Objects::nonNull)
                .filter(b -> !b.isBlank()).distinct().toList();
        if (distinct.isEmpty()) {
            return Set.of();
        }
        return bilibiliVideoMapper.selectList(new QueryWrapper<BilibiliVideo>()
                        .select("bv_code").in("bv_code", distinct).eq("deleted", 0))
                .stream().map(BilibiliVideo::getBvCode).collect(Collectors.toSet());
    }

    /**
     * BV 号唯一校验（deleted=0 查重，排除自身）
     * @param bvCode BV 号
     * @param excludeId 排除的 ID
     */
    private void requireBvFree(String bvCode, Long excludeId) {
        QueryWrapper<BilibiliVideo> wrapper = new QueryWrapper<BilibiliVideo>()
                .eq("bv_code", bvCode).eq("deleted", 0);
        if (excludeId != null) {
            wrapper.ne("id", excludeId);
        }
        if (bilibiliVideoMapper.selectCount(wrapper) > 0) {
            throw new DuplicateException(BiliMessageConstant.BV_EXISTS);
        }
    }

    /**
     * 按 ID 取视频（不存在或已删抛 404 code=30001）
     * @param id 视频 ID
     * @return 视频实体
     */
    private BilibiliVideo requireVideo(Long id) {
        BilibiliVideo video = bilibiliVideoMapper.selectById(id);
        if (video == null || (video.getDeleted() != null && video.getDeleted() != 0)) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        return video;
    }

    /**
     * 单视频引用课程数
     * @param videoId 视频 ID
     * @return 引用课程数
     */
    private long refCourseCount(Long videoId) {
        return courseMapper.selectCount(new QueryWrapper<Course>()
                .eq("video_id", videoId).eq("deleted", 0));
    }

    /**
     * 批量聚合引用课程数
     * @param videos 视频列表
     * @return 视频 ID→引用课程数映射
     */
    private Map<Long, Long> refCourseCounts(List<BilibiliVideo> videos) {
        if (videos.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = videos.stream().map(BilibiliVideo::getId).toList();
        return courseMapper.selectMaps(new QueryWrapper<Course>()
                        .select("video_id", "count(*) as cnt")
                        .in("video_id", ids).eq("deleted", 0).groupBy("video_id"))
                .stream().collect(Collectors.toMap(
                        m -> ((Number) m.get("video_id")).longValue(),
                        m -> ((Number) m.get("cnt")).longValue()));
    }

    /**
     * 实体转视图
     * @param video 视频实体
     * @param refCount 引用课程数
     * @return 视频视图
     */
    private BilibiliVideoVo toView(BilibiliVideo video, long refCount) {
        return new BilibiliVideoVo(video.getId(), video.getBvCode(), video.getTitle(),
                video.getCoverUrl(), video.getDurationSec(), video.getUpName(),
                video.getVideoStatus(), video.getLastCheckAt(), refCount,
                video.getCreateUser(), video.getUpdateUser(), video.getDeleted(),
                video.getCreateTime(), video.getUpdateTime());
    }

    /**
     * Excel 原始行
     *
     * @param rowNo 行号（含表头，表头为 1）
     * @param bvCode BV 号
     * @param title 名称
     */
    private record RawRow(int rowNo, String bvCode, String title) {
    }
}
