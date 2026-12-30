package com.skillroute.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.skillroute.context.AuthUser;
import com.skillroute.enums.ContentStatus;
import com.skillroute.domain.dto.CreateCourseDto;
import com.skillroute.domain.dto.UpdateCourseDto;
import com.skillroute.domain.entity.BilibiliVideo;
import com.skillroute.domain.entity.Course;
import com.skillroute.domain.entity.CourseKnowledgeRel;
import com.skillroute.domain.entity.CourseProgress;
import com.skillroute.domain.entity.KnowledgePoint;
import com.skillroute.domain.entity.Route;
import com.skillroute.domain.entity.RouteStage;
import com.skillroute.domain.entity.Stage;
import com.skillroute.domain.entity.Subject;
import com.skillroute.domain.query.CourseQuery;
import com.skillroute.domain.vo.CourseDetailVo;
import com.skillroute.domain.vo.CourseVo;
import com.skillroute.domain.vo.KnowledgePointVo;
import com.skillroute.domain.vo.VideoBriefVo;
import com.skillroute.mapper.BilibiliVideoMapper;
import com.skillroute.mapper.CourseKnowledgeRelMapper;
import com.skillroute.mapper.CourseMapper;
import com.skillroute.mapper.CourseProgressMapper;
import com.skillroute.mapper.KnowledgePointMapper;
import com.skillroute.mapper.RouteMapper;
import com.skillroute.mapper.RouteStageMapper;
import com.skillroute.mapper.StageMapper;
import com.skillroute.result.PageResult;
import com.skillroute.service.AdminCourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import com.skillroute.constant.ContentMessageConstant;
import com.skillroute.constant.MessageConstant;
import com.skillroute.exception.DuplicateException;
import com.skillroute.exception.ResourceNotFoundException;
import com.skillroute.exception.ValidationException;

/**
 * B1 课程管理（B-B1-09~13，BR-CONT-01/02/07）：
 * 列表（stage_name+video 摘要，失效标红）/详情（预览）/新增改（引用与同学科校验、关联全量覆盖）/删除（矩阵 03 §4.2）。
 */
@Service
@RequiredArgsConstructor
public class AdminCourseServiceImpl implements AdminCourseService {

    private final CourseMapper courseMapper;
    private final StageMapper stageMapper;
    private final BilibiliVideoMapper bilibiliVideoMapper;
    private final KnowledgePointMapper knowledgePointMapper;
    private final CourseKnowledgeRelMapper courseKnowledgeRelMapper;
    private final RouteStageMapper routeStageMapper;
    private final RouteMapper routeMapper;
    private final CourseProgressMapper courseProgressMapper;
    private final OperLogServiceImpl operLogService;

    /**
     * B-B1-09 课程列表（含 stage_name 与 video 摘要，批量查询避免 N+1）
     * @param query 筛选条件（stage_id/subject_id/status/keyword/分页）
     * @return 分页课程列表
     */
    @Override
    public PageResult<CourseVo> list(CourseQuery query) {
        QueryWrapper<Course> wrapper = new QueryWrapper<Course>()
                .eq("deleted", 0)
                .eq(query.getStageId() != null, "stage_id", query.getStageId())
                .eq(query.getStatus() != null, "status", query.getStatus())
                .like(query.getKeyword() != null && !query.getKeyword().isBlank(),
                        "course_name", (query.getKeyword() == null ? "" : query.getKeyword().trim()))
                .orderByDesc("update_time");
        // subject_id 筛选经 stage 关联：先取同学科的 stage_id 集合
        if (query.getSubjectId() != null) {
            List<Stage> stages = stageMapper.selectList(new QueryWrapper<Stage>()
                    .eq("subject_id", query.getSubjectId()).eq("deleted", 0));
            if (stages.isEmpty()) {
                return new PageResult<>(List.of(), 0, 1, query.getPageSize() == null ? 10 : query.getPageSize());
            }
            wrapper.in("stage_id", stages.stream().map(Stage::getId).toList());
        }
        Page<Course> result = courseMapper.selectPage(new Page<>(
                Math.max(query.getPage() == null ? 1 : query.getPage(), 1),
                Math.min(Math.max(query.getPageSize() == null ? 10 : query.getPageSize(), 1), 100)), wrapper);
        List<Course> records = result.getRecords();
        Map<Long, String> stageNames = stageNamesOf(records);
        Map<Long, VideoBriefVo> videos = videoBriefsOf(records);
        List<CourseVo> list = records.stream()
                .map(c -> toListView(c, stageNames.get(c.getStageId()), videos.get(c.getVideoId()))).toList();
        return new PageResult<>(list, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * B-B1-10 课程详情（video 全字段 + knowledge_points）
     * @param id 课程 ID
     * @return 课程详情视图
     */
    @Override
    public CourseDetailVo detail(Long id) {
        Course course = requireCourse(id);
        return toDetailView(course);
    }

    /**
     * B-B1-11 课程新增（stage/video 存在未删；知识点须子级且同学科；(stage_id, course_name) 唯一）
     * @param request 新增请求体
     * @param operator 当前操作人
     * @return 新建课程详情（HTTP 201 由控制器包装）
     */
    @Transactional
    @Override
    public CourseDetailVo create(CreateCourseDto request, AuthUser operator) {
        Stage stage = requireStage(request.getStageId());
        requireVideo(request.getVideoId());
        requireNameFree(stage.getId(), request.getCourseName().trim(), null);
        List<KnowledgePoint> kps = validateKnowledgePoints(
                stage.getSubjectId(), request.getKnowledgePointIds());
        Course course = new Course();
        course.setStageId(stage.getId());
        course.setCourseName(request.getCourseName().trim());
        course.setDescription(request.getDescription());
        course.setVideoId(request.getVideoId());
        course.setStatus(ContentStatus.DRAFT);
        course.setDeleted(0L);
        course.setCreateUser(operator.userId());
        course.setUpdateUser(operator.userId());
        courseMapper.insert(course);
        replaceKnowledgePoints(course.getId(), kps);
        operLogService.success("content", "course_create",
                "{\"course_name\":\"" + course.getCourseName() + "\"}", operator);
        return toDetailView(course);
    }

    /**
     * B-B1-12 课程修改（字段选填合并；knowledge_point_ids 传入=全量覆盖关联）
     * @param id 课程 ID
     * @param request 修改请求体
     * @param operator 当前操作人
     * @return 修改后的课程详情
     */
    @Transactional
    @Override
    public CourseDetailVo update(Long id, UpdateCourseDto request, AuthUser operator) {
        Course course = requireCourse(id);
        Long stageId = course.getStageId();
        if (request.getStageId() != null && !request.getStageId().equals(course.getStageId())) {
            Stage stage = requireStage(request.getStageId());
            stageId = stage.getId();
        }
        if (request.getCourseName() != null && !request.getCourseName().isBlank()) {
            String name = request.getCourseName().trim();
            requireNameFree(stageId, name, id);
            course.setCourseName(name);
        }
        course.setStageId(stageId);
        if (request.getDescription() != null) {
            course.setDescription(request.getDescription());
        }
        if (request.getVideoId() != null && !request.getVideoId().equals(course.getVideoId())) {
            requireVideo(request.getVideoId());
            course.setVideoId(request.getVideoId());
        }
        if (request.getKnowledgePointIds() != null) {
            Stage stage = requireStage(stageId);
            List<KnowledgePoint> kps = validateKnowledgePoints(
                    stage.getSubjectId(), request.getKnowledgePointIds());
            replaceKnowledgePoints(course.getId(), kps);
        }
        course.setUpdateUser(operator.userId());
        courseMapper.updateById(course);
        operLogService.success("content", "course_update", "{\"id\":" + id + "}", operator);
        return toDetailView(course);
    }

    /**
     * B-B1-13 课程删除（无下级、无引用矩阵：二次确认后直接逻辑删除）
     * @param id 课程 ID
     * @param confirm 二次确认标记（接口向后兼容，不再强制校验）
     * @param operator 当前操作人
     * @return 删除结果（data 为空对象）
     */
    @Transactional
    @Override
    public Map<String, Object> delete(Long id, String confirm, AuthUser operator) {
        Course course = requireCourse(id);
        course.setDeleted(course.getId());
        course.setUpdateUser(operator.userId());
        courseMapper.updateById(course);
        operLogService.success("content", "course_delete", "{\"id\":" + id + "}", operator);
        return Map.of();
    }

    // ---- 内部工具 ----

    /**
     * 按 ID 取课程（不存在或已删抛 404 code=30001）
     * @param id 课程 ID
     * @return 课程实体
     */
    private Course requireCourse(Long id) {
        Course course = courseMapper.selectById(id);
        if (course == null || (course.getDeleted() != null && course.getDeleted() != 0)) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        return course;
    }

    /**
     * 按 ID 取阶段（不存在或已删抛 404）
     * @param stageId 阶段 ID
     * @return 阶段实体
     */
    private Stage requireStage(Long stageId) {
        Stage stage = stageMapper.selectById(stageId);
        if (stage == null || (stage.getDeleted() != null && stage.getDeleted() != 0)) {
            throw new ResourceNotFoundException(ContentMessageConstant.STAGE_NOT_FOUND);
        }
        return stage;
    }

    /**
     * 视频引用校验（存在未删）
     * @param videoId 视频 ID
     */
    private void requireVideo(Long videoId) {
        BilibiliVideo video = bilibiliVideoMapper.selectById(videoId);
        if (video == null || (video.getDeleted() != null && video.getDeleted() != 0)) {
            throw new ResourceNotFoundException(ContentMessageConstant.VIDEO_NOT_FOUND);
        }
    }

    /**
     * 名称唯一校验（同阶段内 deleted=0 查重，排除自身）
     * @param stageId 阶段 ID
     * @param name 课程名称
     * @param excludeId 排除的 ID
     */
    private void requireNameFree(Long stageId, String name, Long excludeId) {
        QueryWrapper<Course> wrapper = new QueryWrapper<Course>()
                .eq("stage_id", stageId).eq("course_name", name).eq("deleted", 0);
        if (excludeId != null) {
            wrapper.ne("id", excludeId);
        }
        if (courseMapper.selectCount(wrapper) > 0) {
            throw new DuplicateException(ContentMessageConstant.COURSE_NAME_EXISTS);
        }
    }

    /**
     * 知识点校验：存在未删、子级 kp_level=2、与课程所属学科一致（03 §4.4）
     * @param subjectId 课程所属学科 ID
     * @param kpIds 知识点 ID 列表（可空）
     * @return 校验通过的知识点实体列表
     */
    private List<KnowledgePoint> validateKnowledgePoints(Long subjectId, List<Long> kpIds) {
        if (kpIds == null || kpIds.isEmpty()) {
            return List.of();
        }
        List<KnowledgePoint> kps = knowledgePointMapper.selectList(new QueryWrapper<KnowledgePoint>()
                .in("id", kpIds.stream().filter(Objects::nonNull).distinct().toList()));
        if (kps.size() != kpIds.stream().filter(Objects::nonNull).distinct().count()) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new com.skillroute.result.R.FieldErrorItem("knowledge_point_ids", ContentMessageConstant.KP_NOT_EXISTS)));
        }
        for (KnowledgePoint kp : kps) {
            if (kp.getDeleted() != null && kp.getDeleted() != 0) {
                throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new com.skillroute.result.R.FieldErrorItem("knowledge_point_ids", ContentMessageConstant.KP_NOT_EXISTS)));
            }
            if (kp.getKpLevel() == null || kp.getKpLevel() != 2) {
                throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new com.skillroute.result.R.FieldErrorItem("knowledge_point_ids", ContentMessageConstant.KP_ONLY_CHILD)));
            }
            if (!subjectId.equals(kp.getSubjectId())) {
                throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new com.skillroute.result.R.FieldErrorItem("knowledge_point_ids", ContentMessageConstant.KP_SUBJECT_MISMATCH)));
            }
        }
        return kps;
    }

    /**
     * 全量覆盖课程-知识点关联
     * @param courseId 课程 ID
     * @param kps 知识点实体列表
     */
    private void replaceKnowledgePoints(Long courseId, List<KnowledgePoint> kps) {
        courseKnowledgeRelMapper.delete(
                new QueryWrapper<CourseKnowledgeRel>().eq("course_id", courseId));
        for (KnowledgePoint kp : kps) {
            CourseKnowledgeRel rel = new CourseKnowledgeRel();
            rel.setCourseId(courseId);
            rel.setKnowledgePointId(kp.getId());
            courseKnowledgeRelMapper.insert(rel);
        }
    }

    /**
     * 批量取阶段名称
     * @param courses 课程列表
     * @return 阶段 ID→名称映射
     */
    private Map<Long, String> stageNamesOf(List<Course> courses) {
        Set<Long> ids = courses.stream().map(Course::getStageId).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return stageMapper.selectList(new QueryWrapper<Stage>().in("id", ids))
                .stream().collect(Collectors.toMap(Stage::getId, Stage::getStageName));
    }

    /**
     * 批量取视频摘要
     * @param courses 课程列表
     * @return 视频 ID→摘要映射
     */
    private Map<Long, VideoBriefVo> videoBriefsOf(List<Course> courses) {
        Set<Long> ids = courses.stream().map(Course::getVideoId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return bilibiliVideoMapper.selectList(new QueryWrapper<BilibiliVideo>().in("id", ids))
                .stream().collect(Collectors.toMap(BilibiliVideo::getId, this::toVideoBrief));
    }

    /**
     * 视频实体转摘要
     * @param video 视频实体
     * @return 视频摘要
     */
    private VideoBriefVo toVideoBrief(BilibiliVideo video) {
        return new VideoBriefVo(video.getId(), video.getBvCode(), video.getTitle(),
                video.getCoverUrl(), video.getDurationSec(), video.getUpName(), video.getVideoStatus());
    }

    /**
     * 取课程详情所需的 stage_name/video/知识点（组装详情视图）
     * @param course 课程实体
     * @return 课程详情视图
     */
    private CourseDetailVo toDetailView(Course course) {
        Stage stage = stageMapper.selectById(course.getStageId());
        VideoBriefVo video = course.getVideoId() == null ? null
                : videoBriefOf(course.getVideoId());
        List<KnowledgePointVo> kps = knowledgePointsOf(course.getId());
        return new CourseDetailVo(course.getId(), course.getStageId(), course.getCourseName(),
                course.getDescription(), course.getVideoId(), course.getStatus(),
                stage == null ? null : stage.getStageName(), video, kps,
                course.getCreateUser(), course.getUpdateUser(), course.getDeleted(),
                course.getCreateTime(), course.getUpdateTime());
    }

    /**
     * 取单个视频摘要
     * @param videoId 视频 ID
     * @return 视频摘要（不存在返回 null）
     */
    private VideoBriefVo videoBriefOf(Long videoId) {
        BilibiliVideo video = bilibiliVideoMapper.selectById(videoId);
        return video == null || (video.getDeleted() != null && video.getDeleted() != 0)
                ? null : toVideoBrief(video);
    }

    /**
     * 取课程关联知识点（子级）
     * @param courseId 课程 ID
     * @return 知识点视图列表
     */
    private List<KnowledgePointVo> knowledgePointsOf(Long courseId) {
        List<CourseKnowledgeRel> rels = courseKnowledgeRelMapper.selectList(
                new QueryWrapper<CourseKnowledgeRel>().eq("course_id", courseId));
        if (rels.isEmpty()) {
            return List.of();
        }
        List<Long> kpIds = rels.stream().map(CourseKnowledgeRel::getKnowledgePointId).toList();
        return knowledgePointMapper.selectList(new QueryWrapper<KnowledgePoint>().in("id", kpIds))
                .stream().map(kp -> new KnowledgePointVo(kp.getId(), kp.getSubjectId(),
                        kp.getParentId(), kp.getKpLevel(), kp.getKpName(), kp.getDescription(),
                        kp.getStatus(), kp.getCreateUser(), kp.getUpdateUser(), kp.getDeleted(),
                        kp.getCreateTime(), kp.getUpdateTime())).toList();
    }

    /**
     * 列表视图组装
     * @param course 课程实体
     * @param stageName 阶段名称
     * @param video 视频摘要
     * @return 课程列表视图
     */
    private CourseVo toListView(Course course, String stageName, VideoBriefVo video) {
        return new CourseVo(course.getId(), course.getStageId(), course.getCourseName(),
                course.getDescription(), course.getVideoId(), course.getStatus(),
                stageName, video, course.getCreateUser(), course.getUpdateUser(), course.getDeleted(),
                course.getCreateTime(), course.getUpdateTime());
    }
}
