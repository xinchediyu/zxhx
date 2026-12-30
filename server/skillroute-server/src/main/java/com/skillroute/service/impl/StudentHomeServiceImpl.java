package com.skillroute.service.impl;

import com.skillroute.enums.VideoStatus;
import com.skillroute.enums.MasteryStatus;
import com.skillroute.enums.ContentStatus;
import com.skillroute.enums.RouteJoinStatus;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skillroute.context.AuthUser;
import com.skillroute.domain.entity.BilibiliVideo;
import com.skillroute.domain.entity.Course;
import com.skillroute.domain.entity.InterviewSession;
import com.skillroute.domain.entity.PracticeSession;
import com.skillroute.domain.entity.Question;
import com.skillroute.domain.entity.QuestionVersion;
import com.skillroute.domain.entity.Route;
import com.skillroute.domain.entity.RouteStage;
import com.skillroute.domain.entity.Stage;
import com.skillroute.domain.entity.StudentRouteRel;
import com.skillroute.domain.entity.WrongQuestion;
import com.skillroute.domain.vo.AiInterviewVo;
import com.skillroute.domain.vo.ContinueLearningVo;
import com.skillroute.domain.vo.HomeVo;
import com.skillroute.domain.vo.LearningStatsVo;
import com.skillroute.domain.vo.LoginRequiredVo;
import com.skillroute.domain.vo.RecommendationItemVo;
import com.skillroute.domain.vo.RecommendationListVo;
import com.skillroute.domain.vo.StudentRouteVo;
import com.skillroute.domain.vo.WrongReviewVo;
import com.skillroute.mapper.BilibiliVideoMapper;
import com.skillroute.mapper.CourseMapper;
import com.skillroute.mapper.InterviewSessionMapper;
import com.skillroute.mapper.PracticeSessionMapper;
import com.skillroute.mapper.QuestionMapper;
import com.skillroute.mapper.QuestionVersionMapper;
import com.skillroute.mapper.RouteMapper;
import com.skillroute.mapper.RouteStageMapper;
import com.skillroute.mapper.StageMapper;
import com.skillroute.mapper.StudentRouteRelMapper;
import com.skillroute.mapper.WrongQuestionMapper;
import com.skillroute.service.StudentHomeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * C 端首页聚合（C-A2-01）：
 * 五个个性化区块登录态才查库（FR-AUTH-05），未登录统一 {login_required:true}；
 * 轻推荐批 2=规则兜底 Top5（source=rule，批 5 升级 AI）；公开路线访客也返回。
 */
@Service
@RequiredArgsConstructor
public class StudentHomeServiceImpl implements StudentHomeService {

    /** 今日面试配额上限（FR-INT-09 每日 5 次，与 C-A6-03 同口径） */
    private static final long DAILY_INTERVIEW_QUOTA = 5;
    /** 错题复习提醒间隔天数（入本固定 3 天口径，C-A2-03 同源） */
    private static final int REVIEW_INTERVAL_DAYS = 3;
    /** 业务时区（东八区业务日，D21） */
    private static final ZoneId BIZ_ZONE = ZoneId.of("Asia/Shanghai");
    /** 业务日格式 */
    private static final DateTimeFormatter BIZ_DAY = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final RouteMapper routeMapper;
    private final RouteStageMapper routeStageMapper;
    private final StageMapper stageMapper;
    private final CourseMapper courseMapper;
    private final BilibiliVideoMapper bilibiliVideoMapper;
    private final WrongQuestionMapper wrongQuestionMapper;
    private final QuestionMapper questionMapper;
    private final QuestionVersionMapper questionVersionMapper;
    private final InterviewSessionMapper interviewSessionMapper;
    private final PracticeSessionMapper practiceSessionMapper;
    private final StudentRouteRelMapper studentRouteRelMapper;
    private final StudentRouteServiceImpl studentRouteService;

    /**
     * C-A2-01 首页聚合
     * @param user 当前登录学员（可空=访客）
     * @return 首页聚合数据
     */
    @Override
    public HomeVo home(AuthUser user) {
        boolean login = user != null;
        List<StudentRouteVo> publicRoutes = publicRoutes();
        if (!login) {
            LoginRequiredVo need = new LoginRequiredVo();
            return new HomeVo(false, need, need, need, need, need, publicRoutes);
        }
        Long studentId = user.userId();
        return new HomeVo(true,
                continueLearning(studentId),
                recommendations(),
                wrongReview(studentId),
                aiInterview(studentId),
                learningStats(studentId),
                publicRoutes);
    }

    // ---- 五个个性化区块 ----

    /**
     * 继续学习：最近活动的 course_progress → 课程/阶段/路线（03 口径：默认最近学习路线）
     * 路线归属：该阶段被本人在学（joined）的编排中取最近加入的一条；无在学编排时回退首条已发布（2026-12-30 修正）
     * @param studentId 学员 ID
     * @return 继续学习区块（无记录返回 null）
     */
    private ContinueLearningVo continueLearning(Long studentId) {
        List<com.skillroute.domain.entity.CourseProgress> recents =
                studentRouteService.recentProgress(studentId, 1);
        if (recents.isEmpty()) {
            return null;
        }
        com.skillroute.domain.entity.CourseProgress latest = recents.get(0);
        Course course = courseMapper.selectById(latest.getCourseId());
        if (course == null || course.getDeleted() != null && course.getDeleted() != 0) {
            return null;
        }
        Stage stage = stageMapper.selectById(course.getStageId());
        List<RouteStage> refs = routeStageMapper.selectList(new QueryWrapper<RouteStage>()
                .eq("stage_id", course.getStageId()));
        if (stage == null || refs.isEmpty()) {
            return null;
        }
        Set<Long> routeIds = refs.stream().map(RouteStage::getRouteId).collect(Collectors.toSet());
        List<Route> routes = routeMapper.selectList(new QueryWrapper<Route>()
                .in("id", routeIds).eq("deleted", 0).eq("status", ContentStatus.PUBLISHED));
        if (routes.isEmpty()) {
            return null;
        }
        Route route = pickContinueRoute(studentId, routes);
        return new ContinueLearningVo(route.getId(), route.getRouteName(),
                stage.getId(), stage.getStageName(),
                course.getId(), course.getCourseName(), latest.getStatus());
    }

    /**
     * 继续学习的路线挑选：候选（编排该阶段的已发布路线）中优先本人在学（joined）的，
     * 多条在学取 join_time 最近加入的一条；无在学回退首条。
     */
    private Route pickContinueRoute(Long studentId, List<Route> candidates) {
        Set<Long> candidateIds = candidates.stream().map(Route::getId).collect(Collectors.toSet());
        List<StudentRouteRel> joins = studentRouteRelMapper.selectList(new QueryWrapper<StudentRouteRel>()
                .eq("student_id", studentId)
                .eq("status", RouteJoinStatus.JOINED)
                .in("route_id", candidateIds));
        if (joins.isEmpty()) {
            return candidates.get(0);
        }
        joins.sort(Comparator.comparing(StudentRouteRel::getJoinTime,
                Comparator.nullsLast(Comparator.reverseOrder())));
        Long chosenId = joins.get(0).getRouteId();
        return candidates.stream()
                .filter(r -> r.getId().equals(chosenId))
                .findFirst()
                .orElse(candidates.get(0));
    }

    /**
     * 轻推荐（批 2 规则兜底：published 路线 Top5，source=rule；批 5 升级错题关联+AI）
     * @return 推荐区块
     */
    private RecommendationListVo recommendations() {
        List<Route> routes = routeMapper.selectList(new QueryWrapper<Route>()
                .eq("deleted", 0).eq("status", ContentStatus.PUBLISHED)
                .orderByAsc("id").last("LIMIT 5"));
        List<RecommendationItemVo> items = routes.stream()
                .map(r -> new RecommendationItemVo("route", r.getId(), r.getRouteName(),
                        "/routes/" + r.getId(), "热门学习路线", "rule"))
                .collect(Collectors.toList());
        return new RecommendationListVo(items, "rule");
    }

    /**
     * 待复习错题：weak 且入本满 3 天（today_count 到期数，top_items 到期 Top3）
     * @param studentId 学员 ID
     * @return 错题复习区块
     */
    private WrongReviewVo wrongReview(Long studentId) {
        LocalDateTime dueBefore = LocalDateTime.now().minusDays(REVIEW_INTERVAL_DAYS);
        List<WrongQuestion> due = wrongQuestionMapper.selectList(new QueryWrapper<WrongQuestion>()
                .eq("student_id", studentId).eq("mastery_status", MasteryStatus.WEAK)
                .le("last_wrong_at", dueBefore).eq("deleted", 0)
                .orderByAsc("last_wrong_at"));
        if (due.isEmpty()) {
            return new WrongReviewVo(0L, List.of());
        }
        // 题干摘要：question → current_version → content（批量避免 N+1）
        Set<Long> questionIds = due.stream().map(WrongQuestion::getQuestionId)
                .collect(Collectors.toSet());
        Map<Long, String> contentOf = questionSummaries(questionIds);
        List<WrongReviewVo.WrongReviewItemVo> topItems = due.stream().limit(3)
                .map(w -> new WrongReviewVo.WrongReviewItemVo(w.getQuestionId(),
                        contentOf.getOrDefault(w.getQuestionId(), ""), w.getMasteryStatus()))
                .collect(Collectors.toList());
        return new WrongReviewVo((long) due.size(), topItems);
    }

    /**
     * 近期面试：今日剩余配额（东八区业务日）+ 最近一场
     * @param studentId 学员 ID
     * @return 面试区块
     */
    private AiInterviewVo aiInterview(Long studentId) {
        LocalDateTime dayStart = LocalDate.now(BIZ_ZONE).atStartOfDay(BIZ_ZONE)
                .withZoneSameInstant(java.time.ZoneOffset.UTC).toLocalDateTime();
        long used = interviewSessionMapper.selectCount(new QueryWrapper<InterviewSession>()
                .eq("student_id", studentId)
                .ge("started_at", dayStart));
        InterviewSession last = interviewSessionMapper.selectOne(new QueryWrapper<InterviewSession>()
                .eq("student_id", studentId).isNotNull("overall_score")
                .orderByDesc("started_at").last("LIMIT 1"));
        return new AiInterviewVo(Math.max(0, DAILY_INTERVIEW_QUOTA - used),
                last == null ? null : last.getId(),
                last == null || last.getOverallScore() == null ? null : last.getOverallScore().intValue());
    }

    /**
     * 学习进度统计（计算字段五项计数）
     * @param studentId 学员 ID
     * @return 统计区块
     */
    private LearningStatsVo learningStats(Long studentId) {
        long learnedCount = studentRouteService.countCompleted(studentId);
        long total = visibleCourseTotal();
        long practice = practiceSessionMapper.selectCount(new QueryWrapper<PracticeSession>()
                .eq("student_id", studentId));
        long wrong = wrongQuestionMapper.selectCount(new QueryWrapper<WrongQuestion>()
                .eq("student_id", studentId).eq("deleted", 0));
        long interview = interviewSessionMapper.selectCount(new QueryWrapper<InterviewSession>()
                .eq("student_id", studentId));
        return new LearningStatsVo(learnedCount, total, practice, wrong, interview);
    }

    // ---- 公开区块与工具 ----

    /**
     * 公开路线 Top5（published，访客可见）
     * @return 路线卡片列表
     */
    private List<StudentRouteVo> publicRoutes() {
        List<Route> routes = routeMapper.selectList(new QueryWrapper<Route>()
                .eq("deleted", 0).eq("status", ContentStatus.PUBLISHED)
                .orderByAsc("id").last("LIMIT 5"));
        if (routes.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> stageCounts = studentRouteService.visibleStageCountMap(routes);
        Map<Long, Long> courseCounts = studentRouteService.visibleCourseCountMap(routes);
        List<StudentRouteVo> list = new ArrayList<>();
        for (Route r : routes) {
            list.add(new StudentRouteVo(r.getId(), r.getRouteName(), r.getDescription(),
                    r.getCoverUrl(), r.getStatus(),
                    stageCounts.getOrDefault(r.getId(), 0L),
                    courseCounts.getOrDefault(r.getId(), 0L)));
        }
        return list;
    }

    /**
     * 可见课程总数（published 链口径）
     * @return 课程总数
     */
    private long visibleCourseTotal() {
        List<Course> courses = courseMapper.selectList(new QueryWrapper<Course>()
                .eq("deleted", 0).eq("status", ContentStatus.PUBLISHED));
        if (courses.isEmpty()) {
            return 0;
        }
        Set<Long> stageIds = courses.stream().map(Course::getStageId).collect(Collectors.toSet());
        Set<Long> publishedStages = stageMapper.selectList(new QueryWrapper<Stage>()
                        .in("id", stageIds).eq("status", ContentStatus.PUBLISHED).eq("deleted", 0))
                .stream().map(Stage::getId).collect(Collectors.toSet());
        Set<Long> videoIds = courses.stream().map(Course::getVideoId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> normalVideos = videoIds.isEmpty() ? Set.of()
                : bilibiliVideoMapper.selectList(new QueryWrapper<BilibiliVideo>()
                        .in("id", videoIds).eq("video_status", VideoStatus.NORMAL))
                        .stream().map(BilibiliVideo::getId).collect(Collectors.toSet());
        return courses.stream()
                .filter(c -> publishedStages.contains(c.getStageId()))
                .filter(c -> c.getVideoId() != null && normalVideos.contains(c.getVideoId()))
                .count();
    }

    /**
     * 题干摘要批量取（current_version 优先，回退任意未删版本）
     * @param questionIds 题目 ID 集合
     * @return 题目 ID→题干摘要映射
     */
    private Map<Long, String> questionSummaries(Set<Long> questionIds) {
        List<Question> questions = questionMapper.selectList(new QueryWrapper<Question>()
                .in("id", questionIds).eq("deleted", 0));
        if (questions.isEmpty()) {
            return Map.of();
        }
        Set<Long> versionIds = questions.stream().map(Question::getCurrentVersionId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> byVersion = versionIds.isEmpty() ? Map.of()
                : questionVersionMapper.selectList(new QueryWrapper<QuestionVersion>()
                        .in("id", versionIds)).stream()
                        .collect(Collectors.toMap(QuestionVersion::getId, v -> summarize(v.getContent())));
        Map<Long, String> result = new java.util.HashMap<>();
        for (Question q : questions) {
            String content = q.getCurrentVersionId() == null ? null
                    : byVersion.get(q.getCurrentVersionId());
            result.put(q.getId(), content == null ? "" : content);
        }
        return result;
    }

    /**
     * 题干摘要（超 60 字截断）
     * @param content 题干全文
     * @return 摘要
     */
    private String summarize(String content) {
        if (content == null) {
            return "";
        }
        String plain = content.replaceAll("\\s+", " ").trim();
        return plain.length() <= 60 ? plain : plain.substring(0, 60) + "…";
    }
}
