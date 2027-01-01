package com.skillroute.service.impl;

import com.skillroute.enums.VideoStatus;
import com.skillroute.enums.ContentStatus;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.skillroute.context.AuthUser;
import com.skillroute.enums.CourseProgressStatus;
import com.skillroute.enums.RouteJoinStatus;
import com.skillroute.domain.entity.BilibiliVideo;
import com.skillroute.domain.entity.Course;
import com.skillroute.domain.entity.CourseKnowledgeRel;
import com.skillroute.domain.entity.CourseProgress;
import com.skillroute.domain.entity.KnowledgePoint;
import com.skillroute.domain.entity.Route;
import com.skillroute.domain.entity.RouteStage;
import com.skillroute.domain.entity.Stage;
import com.skillroute.domain.entity.StudentRouteRel;
import com.skillroute.domain.entity.UserBehaviorLog;
import com.skillroute.domain.query.MyRouteQuery;
import com.skillroute.domain.query.StudentRouteQuery;
import com.skillroute.domain.vo.CourseProgressMarkVo;
import com.skillroute.domain.vo.LoginRequiredVo;
import com.skillroute.domain.vo.MyRouteVo;
import com.skillroute.domain.vo.RouteJoinVo;
import com.skillroute.domain.vo.StudentCourseDetailVo;
import com.skillroute.domain.vo.StudentCourseVo;
import com.skillroute.domain.vo.StudentKnowledgePointVo;
import com.skillroute.domain.vo.StudentProgressVo;
import com.skillroute.domain.vo.StudentRouteDetailVo;
import com.skillroute.domain.vo.StudentRouteVo;
import com.skillroute.domain.vo.StudentStageVo;
import com.skillroute.domain.vo.StudentVideoVo;
import com.skillroute.domain.entity.Subject;
import com.skillroute.mapper.BilibiliVideoMapper;
import com.skillroute.mapper.CourseKnowledgeRelMapper;
import com.skillroute.mapper.CourseMapper;
import com.skillroute.mapper.CourseProgressMapper;
import com.skillroute.mapper.KnowledgePointMapper;
import com.skillroute.mapper.RouteMapper;
import com.skillroute.mapper.RouteStageMapper;
import com.skillroute.mapper.StageMapper;
import com.skillroute.mapper.StudentRouteRelMapper;
import com.skillroute.mapper.SubjectMapper;
import com.skillroute.mapper.UserBehaviorLogMapper;
import com.skillroute.result.PageResult;
import com.skillroute.service.StudentRouteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import com.skillroute.constant.ContentMessageConstant;
import com.skillroute.constant.MessageConstant;
import com.skillroute.exception.BaseException;
import com.skillroute.exception.ResourceNotFoundException;

/**
 * C 端学习路线与课程（C-A3-01~08，FR-ROUTE-01~08）：
 * 口径=仅 published 链可见、失效视频课程隐藏（FR-ROUTE-06）、进度与加入状态随登录态、幂等写操作。
 */
@Service
@RequiredArgsConstructor
public class StudentRouteServiceImpl implements StudentRouteService {

    private final RouteMapper routeMapper;
    private final RouteStageMapper routeStageMapper;
    private final StageMapper stageMapper;
    private final SubjectMapper subjectMapper;
    private final CourseMapper courseMapper;
    private final BilibiliVideoMapper bilibiliVideoMapper;
    private final KnowledgePointMapper knowledgePointMapper;
    private final CourseKnowledgeRelMapper courseKnowledgeRelMapper;
    private final StudentRouteRelMapper studentRouteRelMapper;
    private final CourseProgressMapper courseProgressMapper;
    private final UserBehaviorLogMapper userBehaviorLogMapper;
    private final OperLogServiceImpl operLogService;

    /**
     * C-A3-01 路线列表（匿名；仅 published；keyword 匹配路线名；计算字段按可见口径）
     * @param query 筛选条件（subject_id/keyword/分页）
     * @return 分页路线卡片列表
     */
    @Override
    public PageResult<StudentRouteVo> listRoutes(StudentRouteQuery query) {
        QueryWrapper<Route> wrapper = new QueryWrapper<Route>()
                .eq("deleted", 0).eq("status", ContentStatus.PUBLISHED)
                .like(query.getKeyword() != null && !query.getKeyword().isBlank(),
                        "route_name", (query.getKeyword() == null ? "" : query.getKeyword().trim()))
                .orderByDesc("update_time");
        if (query.getSubjectId() != null) {
            // 学科筛选：经 编排阶段→subject 关联
            List<Long> stageIds = stageMapper.selectList(new QueryWrapper<Stage>()
                            .eq("subject_id", query.getSubjectId()).eq("deleted", 0))
                    .stream().map(Stage::getId).toList();
            if (stageIds.isEmpty()) {
                return new PageResult<>(List.of(), 0, 1,
                        query.getPageSize() == null ? 10 : query.getPageSize());
            }
            Set<Long> routeIds = routeStageMapper.selectList(new QueryWrapper<RouteStage>()
                            .in("stage_id", stageIds)).stream()
                    .map(RouteStage::getRouteId).collect(Collectors.toSet());
            if (routeIds.isEmpty()) {
                return new PageResult<>(List.of(), 0, 1,
                        query.getPageSize() == null ? 10 : query.getPageSize());
            }
            wrapper.in("id", routeIds);
        }
        Page<Route> result = routeMapper.selectPage(new Page<>(
                Math.max(query.getPage() == null ? 1 : query.getPage(), 1),
                Math.min(Math.max(query.getPageSize() == null ? 10 : query.getPageSize(), 1), 100)),
                wrapper);
        List<Route> records = result.getRecords();
        Map<Long, Long> stageCounts = visibleStageCountMap(records);
        Map<Long, Long> courseCounts = visibleCourseCountMap(records);
        List<StudentRouteVo> list = records.stream().map(r -> new StudentRouteVo(
                r.getId(), r.getRouteName(), r.getDescription(), r.getCoverUrl(), r.getStatus(),
                stageCounts.getOrDefault(r.getId(), 0L),
                courseCounts.getOrDefault(r.getId(), 0L))).toList();
        return new PageResult<>(list, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * C-A3-02 路线详情（匿名；published 链过滤；登录态附本人进度与 join_status）
     * @param id 路线 ID
     * @param user 当前登录学员（可空=访客）
     * @return 路线详情
     */
    @Override
    public StudentRouteDetailVo routeDetail(Long id, AuthUser user) {
        Route route = requirePublishedRoute(id);
        // 编排阶段（仅 published，按 sort_order）
        List<RouteStage> refs = routeStageMapper.selectList(new QueryWrapper<RouteStage>()
                .eq("route_id", id).orderByAsc("sort_order"));
        Map<Long, Integer> sortOrderOf = refs.stream().collect(Collectors.toMap(
                RouteStage::getStageId, RouteStage::getSortOrder, (a, b) -> a));
        // 空集合守卫：路线未编排阶段时跳过查询（MP 空 in 会生成 IN () 非法 SQL）
        Map<Long, Stage> stages = refs.isEmpty() ? Map.of()
                : stageMapper.selectList(new QueryWrapper<Stage>()
                        .in("id", refs.stream().map(RouteStage::getStageId).toList())
                        .eq("status", ContentStatus.PUBLISHED).eq("deleted", 0))
                .stream().collect(Collectors.toMap(Stage::getId, s -> s));
        List<StudentStageVo> stageVos = new ArrayList<>();
        Map<Long, List<Long>> courseIdsByStage = new HashMap<>();
        if (!stages.isEmpty()) {
            List<Long> stageIds = stages.keySet().stream().sorted(
                    Comparator.comparingInt(sortOrderOf::get)).toList();
            // 批量查学科名（阶段头展示归属学科，2026-12-30）
            Set<Long> subjectIds = stages.values().stream()
                    .map(Stage::getSubjectId).filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            Map<Long, String> subjectNames = subjectIds.isEmpty() ? Map.of()
                    : subjectMapper.selectList(new QueryWrapper<Subject>()
                            .in("id", subjectIds))
                            .stream().collect(Collectors.toMap(
                                    Subject::getId, Subject::getSubjectName, (a, b) -> a));
            Map<Long, Course> visibleCourses = visibleCoursesOfStages(stageIds);
            Map<Long, List<StudentProgressVo>> progressByCourse = user == null ? Map.of()
                    : progressMap(user.userId(),
                            visibleCourses.values().stream().map(Course::getId).toList());
            Map<Long, List<StudentKnowledgePointVo>> kpCache = new HashMap<>();
            for (Long stageId : stageIds) {
                Stage stage = stages.get(stageId);
                List<Course> courses = visibleCourses.values().stream()
                        .filter(c -> c.getStageId().equals(stageId)).toList();
                List<StudentCourseVo> courseVos = courses.stream()
                        .map(c -> toStudentCourse(c, user, progressByCourse, kpCache)).toList();
                courseIdsByStage.put(stageId, courses.stream().map(Course::getId).toList());
                stageVos.add(new StudentStageVo(stage.getId(), stage.getStageName(),
                        stage.getDescription(), sortOrderOf.get(stageId),
                        stage.getSubjectId(),
                        subjectNames.get(stage.getSubjectId()), courseVos));
            }
        }
        Object joinStatus = user == null ? new LoginRequiredVo()
                : joinStatusOf(user.userId(), id);
        return new StudentRouteDetailVo(route.getId(), route.getRouteName(), route.getDescription(),
                route.getCoverUrl(), route.getStatus(), stageVos, joinStatus);
    }

    /**
     * C-A3-03 课程详情（匿名；失效课程/非 published 链 404 code=30001）
     * @param id 课程 ID
     * @param user 当前登录学员（可空=访客）
     * @return 课程详情
     */
    @Override
    public StudentCourseDetailVo courseDetail(Long id, AuthUser user) {
        Course course = courseMapper.selectById(id);
        if (course == null || isDeleted(course.getDeleted())) {
            throw notFound();
        }
        Stage stage = stageMapper.selectById(course.getStageId());
        if (stage == null || isDeleted(stage.getDeleted())
                || stage.getStatus() != ContentStatus.PUBLISHED) {
            throw notFound();
        }
        if (course.getStatus() != ContentStatus.PUBLISHED) {
            throw notFound();
        }
        BilibiliVideo video = course.getVideoId() == null ? null
                : bilibiliVideoMapper.selectById(course.getVideoId());
        if (video == null || isDeleted(video.getDeleted())
                || video.getVideoStatus() != VideoStatus.NORMAL) {
            // 失效视频课程 C 端直接隐藏（FR-ROUTE-06）
            throw notFound();
        }
        Map<Long, List<StudentProgressVo>> progressByCourse = user == null ? Map.of()
                : progressMap(user.userId(), List.of(id)).entrySet().stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue()));
        Object progress = user == null ? new LoginRequiredVo()
                : firstOrNull(progressByCourse.get(id));
        return new StudentCourseDetailVo(course.getId(), course.getCourseName(),
                course.getDescription(), course.getStatus(),
                course.getStageId(), toStudentVideo(video), knowledgePointsOf(course.getId()),
                progress);
    }

    /**
     * C-A3-04 加入路线（仅 published 可加入；joined 幂等；exited 翻回 joined 进度延续）
     * @param id 路线 ID
     * @param user 当前登录学员
     * @return 在学关系主体
     */
    @Transactional
    @Override
    public RouteJoinVo join(Long id, AuthUser user) {
        Route route = requirePublishedRoute(id);
        StudentRouteRel rel = studentRouteRelMapper.selectOne(new QueryWrapper<StudentRouteRel>()
                .eq("student_id", user.userId()).eq("route_id", id));
        LocalDateTime now = LocalDateTime.now();
        if (rel == null) {
            rel = new StudentRouteRel();
            rel.setStudentId(user.userId());
            rel.setRouteId(route.getId());
            rel.setStatus(RouteJoinStatus.JOINED);
            rel.setJoinTime(now);
            studentRouteRelMapper.insert(rel);
        } else if (rel.getStatus() == RouteJoinStatus.EXITED) {
            rel.setStatus(RouteJoinStatus.JOINED);
            rel.setJoinTime(now);
            rel.setExitTime(null);
            studentRouteRelMapper.updateById(rel);
        }
        return toJoinVo(rel);
    }

    /**
     * C-A3-05 退出路线（进度保留；未加入过 404；重复退出幂等；写埋点）
     * @param id 路线 ID
     * @param user 当前登录学员
     * @return 在学关系主体
     */
    @Transactional
    @Override
    public RouteJoinVo exit(Long id, AuthUser user) {
        StudentRouteRel rel = studentRouteRelMapper.selectOne(new QueryWrapper<StudentRouteRel>()
                .eq("student_id", user.userId()).eq("route_id", id));
        if (rel == null) {
            throw new ResourceNotFoundException(ContentMessageConstant.NOT_IN_ROUTE);
        }
        if (rel.getStatus() == RouteJoinStatus.EXITED) {
            return toJoinVo(rel);
        }
        rel.setStatus(RouteJoinStatus.EXITED);
        rel.setExitTime(LocalDateTime.now());
        studentRouteRelMapper.updateById(rel);
        writeBehavior(user.userId(), "learning", "route", id);
        return toJoinVo(rel);
    }

    /**
     * C-A3-06 我的在学路线（仅本人；1=在学/2=已退出 筛选（缺省=全部）；进度=可见课程完成比例）
     * @param query 筛选条件（status/page/pageSize）
     * @param user 当前登录学员
     * @return 分页在学路线列表
     */
    @Override
    public PageResult<MyRouteVo> myRoutes(MyRouteQuery query, AuthUser user) {
        QueryWrapper<StudentRouteRel> wrapper = new QueryWrapper<StudentRouteRel>()
                .eq("student_id", user.userId())
                .orderByDesc("join_time");
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus());
        }
        Page<StudentRouteRel> result = studentRouteRelMapper.selectPage(new Page<>(
                Math.max(query.getPage() == null ? 1 : query.getPage(), 1),
                Math.min(Math.max(query.getPageSize() == null ? 10 : query.getPageSize(), 1), 100)),
                wrapper);
        List<StudentRouteRel> rels = result.getRecords();
        if (rels.isEmpty()) {
            return new PageResult<>(List.of(), 0, result.getCurrent(), result.getSize());
        }
        // 路线信息（已删路线跳过，避免死链）
        List<Long> routeIds = rels.stream().map(StudentRouteRel::getRouteId).toList();
        Map<Long, Route> routes = routeMapper.selectList(new QueryWrapper<Route>()
                        .in("id", routeIds).eq("deleted", 0)).stream()
                .collect(Collectors.toMap(Route::getId, r -> r));
        // 进度聚合：一次拉全部可见课程与本人完成记录，内存计算（避免 N+1）
        Map<Long, Long> progressStats = visibleCourseStats(routes.keySet());
        Map<Long, Set<Long>> completedByRoute = completedCoursesOf(
                user.userId(), routes.keySet());
        List<MyRouteVo> list = new ArrayList<>();
        for (StudentRouteRel rel : rels) {
            Route route = routes.get(rel.getRouteId());
            if (route == null) {
                continue;
            }
            long total = progressStats.getOrDefault(rel.getRouteId(), 0L);
            long completed = completedByRoute.getOrDefault(rel.getRouteId(), Set.of()).size();
            double rate = total == 0 ? 0.0 :
                    Math.round(completed * 10000.0 / total) / 10000.0;
            list.add(new MyRouteVo(rel.getId(), rel.getStatus(), rel.getJoinTime(),
                    rel.getExitTime(),
                    new MyRouteVo.RouteBrief(route.getId(), route.getRouteName(), route.getCoverUrl()),
                    new MyRouteVo.Progress(completed, total, rate)));
        }
        return new PageResult<>(list, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * C-A3-07 标记课程已开始（幂等：已 1=开始/2=学完 不改状态不覆盖 start_time；写埋点）
     * @param courseId 课程 ID
     * @param user 当前登录学员
     * @return 进度主体
     */
    @Transactional
    @Override
    public CourseProgressMarkVo markStart(Long courseId, AuthUser user) {
        requireCourseExists(courseId);
        CourseProgress progress = courseProgressMapper.selectOne(new QueryWrapper<CourseProgress>()
                .eq("student_id", user.userId()).eq("course_id", courseId));
        if (progress != null) {
            // 点开即最近活动：已有记录也刷新 update_time（start_time/status 不动，
            // 否则「继续学习」按 update_time 排序会漏掉重复点开的课程，2026-12-30 拍板）
            courseProgressMapper.update(null, new UpdateWrapper<CourseProgress>()
                    .eq("id", progress.getId())
                    .setSql("update_time = CURRENT_TIMESTAMP"));
            progress = courseProgressMapper.selectById(progress.getId());
            return toMarkVo(progress);
        }
        LocalDateTime now = LocalDateTime.now();
        progress = new CourseProgress();
        progress.setStudentId(user.userId());
        progress.setCourseId(courseId);
        progress.setStatus(CourseProgressStatus.STARTED);
        progress.setStartTime(now);
        courseProgressMapper.insert(progress);
        writeBehavior(user.userId(), "learning", "course", courseId);
        return toMarkVo(progress);
    }

    /**
     * C-A3-08 标记课程已学完（started→completed；未开始补建 start=complete=now；已学完幂等；写埋点）
     * @param courseId 课程 ID
     * @param user 当前登录学员
     * @return 进度主体
     */
    @Transactional
    @Override
    public CourseProgressMarkVo markComplete(Long courseId, AuthUser user) {
        requireCourseExists(courseId);
        CourseProgress progress = courseProgressMapper.selectOne(new QueryWrapper<CourseProgress>()
                .eq("student_id", user.userId()).eq("course_id", courseId));
        LocalDateTime now = LocalDateTime.now();
        if (progress == null) {
            progress = new CourseProgress();
            progress.setStudentId(user.userId());
            progress.setCourseId(courseId);
            progress.setStatus(CourseProgressStatus.COMPLETED);
            progress.setStartTime(now);
            progress.setCompleteTime(now);
            courseProgressMapper.insert(progress);
            writeBehavior(user.userId(), "learning", "course", courseId);
            return toMarkVo(progress);
        }
        if (progress.getStatus() == CourseProgressStatus.COMPLETED) {
            return toMarkVo(progress);
        }
        progress.setStatus(CourseProgressStatus.COMPLETED);
        progress.setCompleteTime(now);
        courseProgressMapper.updateById(progress);
        writeBehavior(user.userId(), "learning", "course", courseId);
        return toMarkVo(progress);
    }

    /**
     * 本人最近学习进度记录（首页"继续学习"区块数据源，按活动时间倒序）
     * @param studentId 学员 ID
     * @param limit 返回条数
     * @return 最近进度列表（update_time 倒序）
     */
    public List<CourseProgress> recentProgress(Long studentId, int limit) {
        return courseProgressMapper.selectList(new QueryWrapper<CourseProgress>()
                .eq("student_id", studentId)
                .orderByDesc("update_time")
                .last("LIMIT " + Math.max(limit, 1)));
    }

    /**
     * 本人已学完课程数（首页学习进度统计）
     * @param studentId 学员 ID
     * @return completed 计数
     */
    public long countCompleted(Long studentId) {
        return courseProgressMapper.selectCount(new QueryWrapper<CourseProgress>()
                .eq("student_id", studentId).eq("status", CourseProgressStatus.COMPLETED));
    }

    // ---- 内部工具 ----

    /**
     * 取 published 路线（否则 404 code=30001，C 端不可见）
     * @param id 路线 ID
     * @return 路线实体
     */
    private Route requirePublishedRoute(Long id) {
        Route route = routeMapper.selectById(id);
        if (route == null || isDeleted(route.getDeleted())
                || route.getStatus() != ContentStatus.PUBLISHED) {
            throw notFound();
        }
        return route;
    }

    /**
     * 课程存在性校验（进度标记用，存在未删即可）
     * @param courseId 课程 ID
     */
    private void requireCourseExists(Long courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null || isDeleted(course.getDeleted())) {
            throw notFound();
        }
    }

    /**
     * 可见课程判定（课程+阶段 published 且视频正常，FR-ROUTE-06）
     * @param course 课程
     * @param stage 阶段
     * @param video 视频（可空）
     * @return 是否 C 端可见
     */
    private boolean isVisible(Course course, Stage stage, BilibiliVideo video) {
        return stage != null && stage.getStatus() == ContentStatus.PUBLISHED
                && course.getStatus() == ContentStatus.PUBLISHED
                && video != null && video.getVideoStatus() == VideoStatus.NORMAL;
    }

    /**
     * 批量取阶段下可见课程（published 链 + 视频正常）
     * @param stageIds 阶段 ID 列表
     * @return 可见课程列表
     */
    private Map<Long, Course> visibleCoursesOfStages(List<Long> stageIds) {
        if (stageIds.isEmpty()) {
            return Map.of();
        }
        List<Course> courses = courseMapper.selectList(new QueryWrapper<Course>()
                .in("stage_id", stageIds).eq("status", ContentStatus.PUBLISHED).eq("deleted", 0));
        if (courses.isEmpty()) {
            return Map.of();
        }
        Map<Long, Stage> stages = stageMapper.selectList(new QueryWrapper<Stage>()
                        .in("id", stageIds)).stream()
                .collect(Collectors.toMap(Stage::getId, s -> s));
        List<Long> videoIds = courses.stream().map(Course::getVideoId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, BilibiliVideo> videos = videoIds.isEmpty() ? Map.of()
                : bilibiliVideoMapper.selectList(new QueryWrapper<BilibiliVideo>()
                        .in("id", videoIds).eq("video_status", VideoStatus.NORMAL)).stream()
                        .collect(Collectors.toMap(BilibiliVideo::getId, v -> v));
        Map<Long, Course> visible = new LinkedHashMap<>();
        for (Course c : courses) {
            Stage stage = stages.get(c.getStageId());
            BilibiliVideo video = c.getVideoId() == null ? null : videos.get(c.getVideoId());
            if (isVisible(c, stage, video)) {
                visible.put(c.getId(), c);
            }
        }
        return visible;
    }

    /**
     * 本人进度映射（courseId → 进度列表，正常仅 1 条）
     * @param studentId 学员 ID
     * @param courseIds 课程 ID 列表
     * @return 课程 ID→进度列表映射
     */
    private Map<Long, List<StudentProgressVo>> progressMap(Long studentId, List<Long> courseIds) {
        if (courseIds.isEmpty()) {
            return Map.of();
        }
        return courseProgressMapper.selectList(new QueryWrapper<CourseProgress>()
                        .eq("student_id", studentId).in("course_id", courseIds)).stream()
                .collect(Collectors.groupingBy(CourseProgress::getCourseId,
                        Collectors.mapping(this::toProgressVo, Collectors.toList())));
    }

    /**
     * 路线可见阶段数（计算字段）
     * @param routes 路线列表
     * @return 路线 ID→可见阶段数映射
     */
    public Map<Long, Long> visibleStageCountMap(List<Route> routes) {
        if (routes.isEmpty()) {
            return Map.of();
        }
        List<Long> routeIds = routes.stream().map(Route::getId).toList();
        Map<Long, List<RouteStage>> refsByRoute = routeStageMapper.selectList(
                        new QueryWrapper<RouteStage>().in("route_id", routeIds)).stream()
                .collect(Collectors.groupingBy(RouteStage::getRouteId));
        List<Long> allStageIds = refsByRoute.values().stream().flatMap(List::stream)
                .map(RouteStage::getStageId).distinct().toList();
        if (allStageIds.isEmpty()) {
            return Map.of();
        }
        Set<Long> publishedStages = stageMapper.selectList(new QueryWrapper<Stage>()
                        .in("id", allStageIds).eq("status", ContentStatus.PUBLISHED).eq("deleted", 0))
                .stream().map(Stage::getId).collect(Collectors.toSet());
        Map<Long, Long> counts = new HashMap<>();
        refsByRoute.forEach((routeId, refs) -> counts.put(routeId,
                refs.stream().filter(r -> publishedStages.contains(r.getStageId())).count()));
        return counts;
    }

    /**
     * 路线可见课程数（计算字段，失效隐藏不计）
     * @param routes 路线列表
     * @return 路线 ID→可见课程数映射
     */
    public Map<Long, Long> visibleCourseCountMap(List<Route> routes) {
        Map<Long, Long> stageCounts = visibleStageCountMap(routes);
        if (stageCounts.isEmpty()) {
            return Map.of();
        }
        // 反查：阶段→路线（多路线共享阶段）
        List<Long> routeIds = routes.stream().map(Route::getId).toList();
        Map<Long, List<Long>> routesByStage = routeStageMapper.selectList(
                        new QueryWrapper<RouteStage>().in("route_id", routeIds)).stream()
                .collect(Collectors.groupingBy(RouteStage::getStageId,
                        Collectors.mapping(RouteStage::getRouteId, Collectors.toList())));
        List<Long> stageIds = routesByStage.keySet().stream().toList();
        Map<Long, Long> courseCountByStage = visibleCoursesOfStages(stageIds).values().stream()
                .collect(Collectors.groupingBy(Course::getStageId, Collectors.counting()));
        Map<Long, Long> counts = new HashMap<>();
        routesByStage.forEach((stageId, rIds) -> {
            long c = courseCountByStage.getOrDefault(stageId, 0L);
            rIds.forEach(rid -> counts.merge(rid, c, Long::sum));
        });
        return counts;
    }

    /**
     * 各路线可见课程统计（total）
     * @param routeIds 路线 ID 集合
     * @return 路线 ID→{total: n} 映射
     */
    private Map<Long, Long> visibleCourseStats(Set<Long> routeIds) {
        if (routeIds.isEmpty()) {
            return Map.of();
        }
        List<RouteStage> refs = routeStageMapper.selectList(new QueryWrapper<RouteStage>()
                .in("route_id", routeIds));
        if (refs.isEmpty()) {
            return Map.of();
        }
        List<Long> stageIds = refs.stream().map(RouteStage::getStageId).distinct().toList();
        Map<Long, Long> courseCountByStage = visibleCoursesOfStages(stageIds).values().stream()
                .collect(Collectors.groupingBy(Course::getStageId, Collectors.counting()));
        Map<Long, Long> totalByRoute = new HashMap<>();
        for (RouteStage ref : refs) {
            long c = courseCountByStage.getOrDefault(ref.getStageId(), 0L);
            totalByRoute.merge(ref.getRouteId(), c, Long::sum);
        }
        return totalByRoute;
    }

    /**
     * 各路线本人已学完课程 ID 集合（失效隐藏课程的完成记录不计）
     * @param studentId 学员 ID
     * @param routeIds 路线 ID 集合
     * @return 路线 ID→已完成课程 ID 集合映射
     */
    private Map<Long, Set<Long>> completedCoursesOf(Long studentId, Set<Long> routeIds) {
        if (routeIds.isEmpty()) {
            return Map.of();
        }
        List<RouteStage> refs = routeStageMapper.selectList(new QueryWrapper<RouteStage>()
                .in("route_id", routeIds));
        if (refs.isEmpty()) {
            return Map.of();
        }
        List<Long> stageIds = refs.stream().map(RouteStage::getStageId).distinct().toList();
        Set<Long> visibleCourseIds = visibleCoursesOfStages(stageIds).keySet();
        if (visibleCourseIds.isEmpty()) {
            return Map.of();
        }
        Set<Long> completed = courseProgressMapper.selectList(new QueryWrapper<CourseProgress>()
                        .eq("student_id", studentId).eq("status", CourseProgressStatus.COMPLETED)
                        .in("course_id", visibleCourseIds)).stream()
                .map(CourseProgress::getCourseId).collect(Collectors.toSet());
        Map<Long, Set<Long>> byRoute = new HashMap<>();
        // stage→courses 归属：按可见课程的 stage 归入各路线
        Map<Long, List<Long>> stagesByRoute = refs.stream().collect(
                Collectors.groupingBy(RouteStage::getRouteId,
                        Collectors.mapping(RouteStage::getStageId, Collectors.toList())));
        // 空集合守卫：一门未学完时跳过查询（MP 空 in 会生成 IN () 非法 SQL，2027-01-01 线上 500）
        Map<Long, Long> stageOfCourse = completed.isEmpty() ? Map.of()
                : courseMapper.selectList(new QueryWrapper<Course>()
                        .in("id", completed)).stream()
                .collect(Collectors.toMap(Course::getId, Course::getStageId));
        stagesByRoute.forEach((routeId, stages) -> {
            Set<Long> done = new java.util.HashSet<>();
            for (Long courseId : completed) {
                Long stageId = stageOfCourse.get(courseId);
                if (stageId != null && stages.contains(stageId)) {
                    done.add(courseId);
                }
            }
            byRoute.put(routeId, done);
        });
        return byRoute;
    }

    /**
     * 课程知识点标签
     * @param courseId 课程 ID
     * @return 知识点标签列表
     */
    private List<StudentKnowledgePointVo> knowledgePointsOf(Long courseId) {
        List<CourseKnowledgeRel> rels = courseKnowledgeRelMapper.selectList(
                new QueryWrapper<CourseKnowledgeRel>().eq("course_id", courseId));
        if (rels.isEmpty()) {
            return List.of();
        }
        List<Long> kpIds = rels.stream().map(CourseKnowledgeRel::getKnowledgePointId).toList();
        return knowledgePointMapper.selectList(new QueryWrapper<KnowledgePoint>()
                        .in("id", kpIds).eq("deleted", 0))
                .stream().map(kp -> new StudentKnowledgePointVo(kp.getId(), kp.getKpName()))
                .toList();
    }

    /**
     * 组装 C 端课程条目
     * @param course 课程实体
     * @param user 登录学员（可空）
     * @param progressByCourse 进度缓存
     * @param kpCache 知识点缓存
     * @return 课程条目
     */
    private StudentCourseVo toStudentCourse(Course course, AuthUser user,
                                            Map<Long, List<StudentProgressVo>> progressByCourse,
                                            Map<Long, List<StudentKnowledgePointVo>> kpCache) {
        BilibiliVideo video = course.getVideoId() == null ? null
                : bilibiliVideoMapper.selectById(course.getVideoId());
        Object progress = user == null ? new LoginRequiredVo()
                : firstOrNull(progressByCourse.get(course.getId()));
        return new StudentCourseVo(course.getId(), course.getCourseName(), course.getDescription(),
                video == null ? null : toStudentVideo(video),
                kpCache.computeIfAbsent(course.getId(), this::knowledgePointsOf), progress);
    }

    /**
     * 视频实体转 C 端视图
     * @param video 视频实体
     * @return 视频视图
     */
    private StudentVideoVo toStudentVideo(BilibiliVideo video) {
        return new StudentVideoVo(video.getBvCode(), video.getTitle(), video.getCoverUrl(),
                video.getDurationSec(), video.getUpName(), video.getVideoStatus());
    }

    /**
     * 本人加入状态（1=在学/2=已退出/null）
     * @param studentId 学员 ID
     * @param routeId 路线 ID
     * @return 状态值
     */
    private RouteJoinStatus joinStatusOf(Long studentId, Long routeId) {
        StudentRouteRel rel = studentRouteRelMapper.selectOne(new QueryWrapper<StudentRouteRel>()
                .eq("student_id", studentId).eq("route_id", routeId));
        return rel == null ? null : rel.getStatus();
    }

    /**
     * 进度实体转视图
     * @param progress 进度实体
     * @return 进度视图
     */
    private StudentProgressVo toProgressVo(CourseProgress progress) {
        return new StudentProgressVo(progress.getStatus(), progress.getStartTime(),
                progress.getCompleteTime());
    }

    /**
     * 进度标记结果转视图
     * @param progress 进度实体
     * @return 标记结果
     */
    private CourseProgressMarkVo toMarkVo(CourseProgress progress) {
        return new CourseProgressMarkVo(progress.getId(), progress.getStudentId(),
                progress.getCourseId(), progress.getStatus(), progress.getStartTime(),
                progress.getCompleteTime());
    }

    /**
     * 在学关系转视图
     * @param rel 在学关系
     * @return 视图
     */
    private RouteJoinVo toJoinVo(StudentRouteRel rel) {
        return new RouteJoinVo(rel.getId(), rel.getStudentId(), rel.getRouteId(), rel.getStatus(),
                rel.getJoinTime(), rel.getExitTime());
    }

    /**
     * 写行为埋点（learning 流水）
     * @param studentId 学员 ID
     * @param behaviorType 行为类型
     * @param refType 关联对象类型
     * @param refId 关联对象 ID
     */
    private void writeBehavior(Long studentId, String behaviorType, String refType, Long refId) {
        UserBehaviorLog log = new UserBehaviorLog();
        log.setStudentId(studentId);
        log.setBehaviorType(behaviorType);
        log.setRefType(refType);
        log.setRefId(refId);
        userBehaviorLogMapper.insert(log);
    }

    /**
     * 取列表首项（无则 null）
     * @param list 列表
     * @return 首项或 null
     */
    private StudentProgressVo firstOrNull(List<StudentProgressVo> list) {
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    /**
     * 404 异常（C 端资源不可见统一口径）
     * @return BaseException 404 code=30001
     */
    private BaseException notFound() {
        return new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
    }

    /**
     * 已删判定（A 类 deleted=id / B 类 1）
     * @param deleted deleted 值
     * @return 是否已删
     */
    private boolean isDeleted(Long deleted) {
        return deleted != null && deleted != 0;
    }

}
