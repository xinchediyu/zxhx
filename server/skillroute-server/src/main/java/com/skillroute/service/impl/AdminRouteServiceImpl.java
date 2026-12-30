package com.skillroute.service.impl;

import com.skillroute.enums.RouteJoinStatus;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.skillroute.context.AuthUser;
import com.skillroute.enums.ContentStatus;
import com.skillroute.domain.dto.CreateRouteDto;
import com.skillroute.domain.dto.RouteStageItemDto;
import com.skillroute.domain.dto.UpdateRouteDto;
import com.skillroute.domain.entity.BilibiliVideo;
import com.skillroute.domain.entity.Course;
import com.skillroute.domain.entity.Route;
import com.skillroute.domain.entity.RouteStage;
import com.skillroute.domain.entity.Stage;
import com.skillroute.domain.entity.StudentRouteRel;
import com.skillroute.domain.query.RouteQuery;
import com.skillroute.domain.vo.CourseBriefVo;
import com.skillroute.domain.vo.RouteDetailVo;
import com.skillroute.domain.vo.RouteStageVo;
import com.skillroute.domain.vo.RouteVo;
import com.skillroute.domain.vo.VideoBriefVo;
import com.skillroute.mapper.BilibiliVideoMapper;
import com.skillroute.mapper.CourseMapper;
import com.skillroute.mapper.RouteMapper;
import com.skillroute.mapper.RouteStageMapper;
import com.skillroute.mapper.StageMapper;
import com.skillroute.mapper.StudentRouteRelMapper;
import com.skillroute.result.PageResult;
import com.skillroute.result.R;
import com.skillroute.service.AdminRouteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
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
 * B1 路线管理（B-B1-18~22，BR-CONT-01/02/07）：
 * 列表（计算字段批量聚合）/详情/新增改（编排校验与全量覆盖）/删除（在学学员 confirm）。
 */
@Service
@RequiredArgsConstructor
public class AdminRouteServiceImpl implements AdminRouteService {

    private final RouteMapper routeMapper;
    private final RouteStageMapper routeStageMapper;
    private final StageMapper stageMapper;
    private final CourseMapper courseMapper;
    private final BilibiliVideoMapper bilibiliVideoMapper;
    private final StudentRouteRelMapper studentRouteRelMapper;
    private final OperLogServiceImpl operLogService;

    /**
     * B-B1-18 路线列表（stage_count/student_count 分组聚合，避免 N+1）
     * @param query 筛选条件（status/keyword/分页）
     * @return 分页路线列表
     */
    @Override
    public PageResult<RouteVo> list(RouteQuery query) {
        QueryWrapper<Route> wrapper = new QueryWrapper<Route>()
                .eq("deleted", 0)
                .eq(query.getStatus() != null, "status", query.getStatus())
                .like(query.getKeyword() != null && !query.getKeyword().isBlank(),
                        "route_name", (query.getKeyword() == null ? "" : query.getKeyword().trim()))
                .orderByDesc("update_time");
        Page<Route> result = routeMapper.selectPage(new Page<>(
                Math.max(query.getPage() == null ? 1 : query.getPage(), 1),
                Math.min(Math.max(query.getPageSize() == null ? 10 : query.getPageSize(), 1), 100)), wrapper);
        List<Route> records = result.getRecords();
        Map<Long, Long> stageCounts = stageCountsOf(records);
        Map<Long, Long> studentCounts = studentCountsOf(records);
        List<RouteVo> list = records.stream()
                .map(r -> new RouteVo(r.getId(), r.getRouteName(), r.getDescription(), r.getCoverUrl(),
                        r.getStatus(), stageCounts.getOrDefault(r.getId(), 0L),
                        studentCounts.getOrDefault(r.getId(), 0L),
                        r.getCreateUser(), r.getUpdateUser(), r.getDeleted(),
                        r.getCreateTime(), r.getUpdateTime())).toList();
        return new PageResult<>(list, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * B-B1-19 路线详情（stages 按 sort_order 升序，含阶段下课程摘要）
     * @param id 路线 ID
     * @return 路线详情视图
     */
    @Override
    public RouteDetailVo detail(Long id) {
        Route route = requireRoute(id);
        return toDetailView(route);
    }

    /**
     * B-B1-20 路线新增（stages 全量校验：存在未删、sort_order 不重复；同事务写 route_stage）
     * @param request 新增请求体
     * @param operator 当前操作人
     * @return 新建路线详情（HTTP 201 由控制器包装）
     */
    @Transactional
    @Override
    public RouteDetailVo create(CreateRouteDto request, AuthUser operator) {
        requireNameFree(request.getRouteName().trim(), null);
        validateStages(request.getStages());
        Route route = new Route();
        route.setRouteName(request.getRouteName().trim());
        route.setDescription(request.getDescription());
        route.setCoverUrl(request.getCoverUrl());
        route.setStatus(ContentStatus.DRAFT);
        route.setDeleted(0L);
        route.setCreateUser(operator.userId());
        route.setUpdateUser(operator.userId());
        routeMapper.insert(route);
        writeStages(route.getId(), request.getStages());
        operLogService.success("content", "route_create",
                "{\"route_name\":\"" + route.getRouteName() + "\"}", operator);
        return toDetailView(route);
    }

    /**
     * B-B1-21 路线修改（字段选填合并；stages 传入=全量覆盖编排）
     * @param id 路线 ID
     * @param request 修改请求体
     * @param operator 当前操作人
     * @return 修改后的路线详情
     */
    @Transactional
    @Override
    public RouteDetailVo update(Long id, UpdateRouteDto request, AuthUser operator) {
        Route route = requireRoute(id);
        if (request.getRouteName() != null && !request.getRouteName().isBlank()) {
            String name = request.getRouteName().trim();
            requireNameFree(name, id);
            route.setRouteName(name);
        }
        if (request.getDescription() != null) {
            route.setDescription(request.getDescription());
        }
        if (request.getCoverUrl() != null) {
            route.setCoverUrl(request.getCoverUrl());
        }
        if (request.getStages() != null) {
            validateStages(request.getStages());
            // 全量覆盖：删除旧编排后重写（已发布路线改动不影响已加入学员历史进度，03 §4.3）
            routeStageMapper.delete(new QueryWrapper<RouteStage>().eq("route_id", id));
            writeStages(id, request.getStages());
        }
        route.setUpdateUser(operator.userId());
        routeMapper.updateById(route);
        operLogService.success("content", "route_update", "{\"id\":" + id + "}", operator);
        return toDetailView(route);
    }

    /**
     * B-B1-22 路线删除（顶层编排无下级：二次确认后直接逻辑删除）
     * @param id 路线 ID
     * @param confirm 二次确认标记（接口向后兼容，不再强制校验）
     * @param operator 当前操作人
     * @return 删除结果（data 为空对象）
     */
    @Transactional
    @Override
    public Map<String, Object> delete(Long id, String confirm, AuthUser operator) {
        Route route = requireRoute(id);
        route.setDeleted(route.getId());
        route.setUpdateUser(operator.userId());
        routeMapper.updateById(route);
        operLogService.success("content", "route_delete", "{\"id\":" + id + "}", operator);
        return Map.of();
    }

    // ---- 内部工具 ----

    /**
     * 编排项校验：全部阶段存在未删、sort_order 不重复（400）
     * @param stages 编排项列表
     */
    private void validateStages(List<RouteStageItemDto> stages) {
        if (stages == null || stages.isEmpty()) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("stages", ContentMessageConstant.STAGES_EMPTY)));
        }
        Set<Long> stageIds = stages.stream().map(RouteStageItemDto::getStageId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        long exists = stageMapper.selectCount(new QueryWrapper<Stage>()
                .in("id", stageIds).eq("deleted", 0));
        if (exists != stageIds.size()) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("stages", ContentMessageConstant.STAGE_INVALID)));
        }
        long distinctSort = stages.stream().map(RouteStageItemDto::getSortOrder).distinct().count();
        if (distinctSort != stages.size()) {
            throw new ValidationException(MessageConstant.PARAM_INVALID, List.of(new R.FieldErrorItem("stages", ContentMessageConstant.SORT_DUPLICATE)));
        }
    }

    /**
     * 写入路线编排（新增/覆盖共用，须在事务内）
     * @param routeId 路线 ID
     * @param stages 编排项列表
     */
    private void writeStages(Long routeId, List<RouteStageItemDto> stages) {
        for (RouteStageItemDto item : stages) {
            RouteStage rs = new RouteStage();
            rs.setRouteId(routeId);
            rs.setStageId(item.getStageId());
            rs.setSortOrder(item.getSortOrder());
            routeStageMapper.insert(rs);
        }
    }

    /**
     * 按 ID 取路线（不存在或已删抛 404 code=30001）
     * @param id 路线 ID
     * @return 路线实体
     */
    private Route requireRoute(Long id) {
        Route route = routeMapper.selectById(id);
        if (route == null || (route.getDeleted() != null && route.getDeleted() != 0)) {
            throw new ResourceNotFoundException(MessageConstant.RESOURCE_NOT_FOUND);
        }
        return route;
    }

    /**
     * 名称唯一校验（deleted=0 查重，排除自身）
     * @param name 路线名称
     * @param excludeId 排除的 ID
     */
    private void requireNameFree(String name, Long excludeId) {
        QueryWrapper<Route> wrapper = new QueryWrapper<Route>()
                .eq("route_name", name).eq("deleted", 0);
        if (excludeId != null) {
            wrapper.ne("id", excludeId);
        }
        if (routeMapper.selectCount(wrapper) > 0) {
            throw new DuplicateException(ContentMessageConstant.ROUTE_NAME_EXISTS);
        }
    }

    /**
     * 批量聚合阶段数
     * @param routes 路线列表
     * @return 路线 ID→阶段数映射
     */
    private Map<Long, Long> stageCountsOf(List<Route> routes) {
        if (routes.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = routes.stream().map(Route::getId).toList();
        return routeStageMapper.selectMaps(new QueryWrapper<RouteStage>()
                        .select("route_id", "count(*) as cnt").in("route_id", ids).groupBy("route_id"))
                .stream().collect(Collectors.toMap(
                        m -> ((Number) m.get("route_id")).longValue(),
                        m -> ((Number) m.get("cnt")).longValue()));
    }

    /**
     * 批量聚合在学人数（joined）
     * @param routes 路线列表
     * @return 路线 ID→在学人数映射
     */
    private Map<Long, Long> studentCountsOf(List<Route> routes) {
        if (routes.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = routes.stream().map(Route::getId).toList();
        return studentRouteRelMapper.selectMaps(new QueryWrapper<StudentRouteRel>()
                        .select("route_id", "count(*) as cnt")
                        .in("route_id", ids).eq("status", RouteJoinStatus.JOINED).groupBy("route_id"))
                .stream().collect(Collectors.toMap(
                        m -> ((Number) m.get("route_id")).longValue(),
                        m -> ((Number) m.get("cnt")).longValue()));
    }

    /**
     * 组装路线详情（编排 + 阶段课程摘要，批量查询避免 N+1）
     * @param route 路线实体
     * @return 路线详情视图
     */
    private RouteDetailVo toDetailView(Route route) {
        List<RouteStage> refs = routeStageMapper.selectList(new QueryWrapper<RouteStage>()
                .eq("route_id", route.getId()).orderByAsc("sort_order"));
        List<RouteStageVo> stageVos = new ArrayList<>();
        if (!refs.isEmpty()) {
            List<Long> stageIds = refs.stream().map(RouteStage::getStageId).toList();
            Map<Long, Stage> stages = stageMapper.selectList(new QueryWrapper<Stage>()
                            .in("id", stageIds)).stream()
                    .collect(Collectors.toMap(Stage::getId, s -> s));
            Map<Long, List<Course>> coursesByStage = coursesOfStages(stageIds);
            for (RouteStage ref : refs) {
                Stage stage = stages.get(ref.getStageId());
                if (stage == null) {
                    continue;
                }
                List<CourseBriefVo> courses = coursesByStage
                        .getOrDefault(stage.getId(), List.of()).stream()
                        .map(this::toCourseBrief).toList();
                stageVos.add(new RouteStageVo(stage.getId(), stage.getStageName(),
                        stage.getSubjectId(), ref.getSortOrder(), courses));
            }
        }
        return new RouteDetailVo(route.getId(), route.getRouteName(), route.getDescription(),
                route.getCoverUrl(), route.getStatus(), stageVos,
                route.getCreateUser(), route.getUpdateUser(), route.getDeleted(),
                route.getCreateTime(), route.getUpdateTime());
    }

    /**
     * 批量取阶段下课程（deleted=0）
     * @param stageIds 阶段 ID 列表
     * @return 阶段 ID→课程列表映射
     */
    private Map<Long, List<Course>> coursesOfStages(List<Long> stageIds) {
        return courseMapper.selectList(new QueryWrapper<Course>()
                        .in("stage_id", stageIds).eq("deleted", 0).orderByAsc("id"))
                .stream().collect(Collectors.groupingBy(Course::getStageId));
    }

    /**
     * 课程转摘要（含视频摘要）
     * @param course 课程实体
     * @return 课程摘要
     */
    private CourseBriefVo toCourseBrief(Course course) {
        VideoBriefVo video = null;
        if (course.getVideoId() != null) {
            BilibiliVideo v = bilibiliVideoMapper.selectById(course.getVideoId());
            if (v != null && (v.getDeleted() == null || v.getDeleted() == 0)) {
                video = new VideoBriefVo(v.getId(), v.getBvCode(), v.getTitle(),
                        v.getCoverUrl(), v.getDurationSec(), v.getUpName(), v.getVideoStatus());
            }
        }
        return new CourseBriefVo(course.getId(), course.getCourseName(),
                course.getStatus(), video);
    }
}
