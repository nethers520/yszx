package com.yunshu.zhixue.modules.content.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yunshu.zhixue.common.enums.ContentStatus;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.response.DeletedVO;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.PageUtils;
import com.yunshu.zhixue.common.vo.ContentStatusVO;
import com.yunshu.zhixue.modules.content.dto.RouteQuery;
import com.yunshu.zhixue.modules.content.dto.RouteSaveRequest;
import com.yunshu.zhixue.modules.content.entity.Course;
import com.yunshu.zhixue.modules.content.entity.CourseSubject;
import com.yunshu.zhixue.modules.content.entity.LearningRoute;
import com.yunshu.zhixue.modules.content.entity.LearningRouteCourse;
import com.yunshu.zhixue.modules.content.entity.Subject;
import com.yunshu.zhixue.modules.content.mapper.CourseMapper;
import com.yunshu.zhixue.modules.content.mapper.CourseSubjectMapper;
import com.yunshu.zhixue.modules.content.mapper.LearningRouteCourseMapper;
import com.yunshu.zhixue.modules.content.mapper.LearningRouteMapper;
import com.yunshu.zhixue.modules.content.mapper.SubjectMapper;
import com.yunshu.zhixue.modules.content.vo.RefCountVO;
import com.yunshu.zhixue.modules.content.vo.RouteAdminDetailVO;
import com.yunshu.zhixue.modules.content.vo.RouteAdminItemVO;
import com.yunshu.zhixue.modules.content.vo.RouteArrangeVO;
import com.yunshu.zhixue.modules.content.vo.RouteCourseItemVO;
import com.yunshu.zhixue.modules.system.service.AdminOperationLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * B4 学习路线管理（A18～A24）：路线按顺序直接引用课程，不再经过阶段。
 */
@Service
@RequiredArgsConstructor
public class LearningRouteService {

    private final LearningRouteMapper learningRouteMapper;
    private final LearningRouteCourseMapper learningRouteCourseMapper;
    private final CourseMapper courseMapper;
    private final CourseSubjectMapper courseSubjectMapper;
    private final SubjectMapper subjectMapper;
    private final AdminOperationLogger adminOperationLogger;

    /** A18 学习路线列表（按 sortOrder 升序，含路线内课程数） */
    public PageResult<RouteAdminItemVO> list(RouteQuery query) {
        QueryWrapper<LearningRoute> wrapper = Wrappers.query();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like("name", query.getKeyword().trim());
        }
        if (query.getSubjectId() != null) {
            wrapper.eq("subject_id", query.getSubjectId());
        }
        if (StringUtils.hasText(query.getStatus())) {
            wrapper.eq("status", query.getStatus());
        }
        wrapper.orderByAsc("sort_order").orderByAsc("id");
        Page<LearningRoute> page = PageUtils.toPage(query);
        page = learningRouteMapper.selectPage(page, wrapper);

        List<LearningRoute> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(List.of(), (int) page.getCurrent(), (int) page.getSize(), page.getTotal());
        }
        List<Long> routeIds = records.stream().map(LearningRoute::getId).toList();
        Map<Long, String> subjectNames = loadSubjectNames(records.stream().map(LearningRoute::getSubjectId).toList());
        Map<Long, Integer> courseCounts = toCountMap(learningRouteMapper.selectCourseCounts(routeIds));

        List<RouteAdminItemVO> list = records.stream()
                .map(route -> {
                    RouteAdminItemVO vo = new RouteAdminItemVO();
                    fillItemVO(vo, route,
                            subjectNames.get(route.getSubjectId()),
                            courseCounts.getOrDefault(route.getId(), 0));
                    return vo;
                })
                .toList();
        return PageResult.of(list, (int) page.getCurrent(), (int) page.getSize(), page.getTotal());
    }

    /** A20 学习路线详情（含按路线内顺序排列的课程） */
    public RouteAdminDetailVO detail(Long routeId) {
        LearningRoute route = requireRoute(routeId);
        return loadDetail(route);
    }

    /** A19 新增学习路线（状态默认 off，初始未编排课程） */
    public RouteAdminDetailVO create(RouteSaveRequest request, Long operatorId, String clientIp) {
        Subject subject = requireSubject(request.getSubjectId());
        LearningRoute route = new LearningRoute();
        route.setSubjectId(subject.getId());
        route.setName(request.getName().trim());
        route.setIcon(trimToNull(request.getIcon()));
        route.setCoverImageUrl(trimToNull(request.getCoverImageUrl()));
        route.setSortOrder(request.getSortOrder());
        route.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : ContentStatus.OFF.getCode());
        learningRouteMapper.insert(route);
        adminOperationLogger.record(operatorId, OperationModule.ROUTE, OperationAction.CREATE,
                target(route.getName()), clientIp);
        return loadDetail(requireRoute(route.getId()));
    }

    /** A21 编辑学习路线（全量提交：status 必填；修改所属学科时清空已编排课程） */
    @Transactional
    public RouteAdminDetailVO update(Long routeId, RouteSaveRequest request, Long operatorId, String clientIp) {
        LearningRoute route = requireRoute(routeId);
        if (!StringUtils.hasText(request.getStatus())) {
            throw BizException.validation("status", "请选择状态");
        }
        Subject subject = requireSubject(request.getSubjectId());
        if (!subject.getId().equals(route.getSubjectId())) {
            learningRouteCourseMapper.delete(Wrappers.<LearningRouteCourse>query().eq("route_id", routeId));
        }
        String name = request.getName().trim();
        learningRouteMapper.update(null, Wrappers.<LearningRoute>update()
                .eq("id", routeId)
                .set("subject_id", subject.getId())
                .set("name", name)
                .set("icon", trimToNull(request.getIcon()))
                .set("cover_image_url", trimToNull(request.getCoverImageUrl()))
                .set("sort_order", request.getSortOrder())
                .set("status", request.getStatus()));
        adminOperationLogger.record(operatorId, OperationModule.ROUTE, OperationAction.UPDATE,
                target(name), clientIp);
        return loadDetail(requireRoute(routeId));
    }

    /** A22 路线上架 / 下架（置为相同状态视为幂等成功，不重复记日志） */
    public ContentStatusVO updateStatus(Long routeId, String status, Long operatorId, String clientIp) {
        LearningRoute route = requireRoute(routeId);
        if (!status.equals(route.getStatus())) {
            learningRouteMapper.update(null, Wrappers.<LearningRoute>update().eq("id", routeId).set("status", status));
            OperationAction action = ContentStatus.ON.getCode().equals(status)
                    ? OperationAction.ONLINE : OperationAction.OFFLINE;
            adminOperationLogger.record(operatorId, OperationModule.ROUTE, action, target(route.getName()), clientIp);
        }
        return new ContentStatusVO(routeId, status);
    }

    /** A23 删除学习路线（不校验学员记录；同事务删除路线课程关联） */
    @Transactional
    public DeletedVO delete(Long routeId, Long operatorId, String clientIp) {
        LearningRoute route = requireRoute(routeId);
        learningRouteCourseMapper.delete(Wrappers.<LearningRouteCourse>query().eq("route_id", routeId));
        learningRouteMapper.deleteById(routeId);
        adminOperationLogger.record(operatorId, OperationModule.ROUTE, OperationAction.DELETE,
                target(route.getName()), clientIp);
        return new DeletedVO(true);
    }

    /** A24 课程编排：事务内整体替换路线课程关联（按数组顺序写入顺序号） */
    @Transactional
    public RouteArrangeVO arrange(Long routeId, List<Long> courseIds, Long operatorId, String clientIp) {
        LearningRoute route = requireRoute(routeId);
        List<Long> orderedCourseIds = courseIds == null ? List.of() : courseIds;
        Set<Long> seen = new HashSet<>();
        for (Long courseId : orderedCourseIds) {
            if (courseId == null) {
                throw BizException.validation("courseIds", "课程 ID 不能为空");
            }
            if (!seen.add(courseId)) {
                throw BizException.validation("courseIds", "课程不能重复选择");
            }
        }
        List<RouteCourseItemVO> resultCourses = new ArrayList<>();
        if (!orderedCourseIds.isEmpty()) {
            List<Course> courses = courseMapper.selectBatchIds(orderedCourseIds);
            Map<Long, Course> courseMap = new HashMap<>();
            for (Course course : courses) {
                courseMap.put(course.getId(), course);
            }
            for (Long courseId : orderedCourseIds) {
                if (!courseMap.containsKey(courseId)) {
                    throw BizException.validation("courseIds", "存在不存在的课程：" + courseId);
                }
            }
            List<CourseSubject> matches = courseSubjectMapper.selectList(Wrappers.<CourseSubject>query()
                    .eq("subject_id", route.getSubjectId())
                    .in("course_id", orderedCourseIds));
            Set<Long> subjectCourseIds = new HashSet<>();
            for (CourseSubject match : matches) {
                subjectCourseIds.add(match.getCourseId());
            }
            for (Long courseId : orderedCourseIds) {
                if (!subjectCourseIds.contains(courseId)) {
                    throw BizException.validation("courseIds",
                            "课程「" + courseMap.get(courseId).getName() + "」不属于该路线所属学科");
                }
            }
            learningRouteCourseMapper.delete(Wrappers.<LearningRouteCourse>query().eq("route_id", routeId));
            int sortOrder = 1;
            for (Long courseId : orderedCourseIds) {
                LearningRouteCourse relation = new LearningRouteCourse();
                relation.setRouteId(routeId);
                relation.setCourseId(courseId);
                relation.setSortOrder(sortOrder);
                learningRouteCourseMapper.insert(relation);
                resultCourses.add(new RouteCourseItemVO(courseId, courseMap.get(courseId).getName(), sortOrder));
                sortOrder++;
            }
        } else {
            learningRouteCourseMapper.delete(Wrappers.<LearningRouteCourse>query().eq("route_id", routeId));
        }
        adminOperationLogger.record(operatorId, OperationModule.ROUTE, OperationAction.ARRANGE,
                target(route.getName()) + "（" + resultCourses.size() + " 门课程）", clientIp);
        return new RouteArrangeVO(routeId, resultCourses);
    }

    // ---------------- 私有辅助 ----------------

    private LearningRoute requireRoute(Long routeId) {
        LearningRoute route = learningRouteMapper.selectById(routeId);
        if (route == null) {
            throw new BizException(ErrorCode.ROUTE_NOT_FOUND);
        }
        return route;
    }

    private Subject requireSubject(Long subjectId) {
        Subject subject = subjectId == null ? null : subjectMapper.selectById(subjectId);
        if (subject == null) {
            throw new BizException(ErrorCode.SUBJECT_NOT_FOUND);
        }
        return subject;
    }

    private RouteAdminDetailVO loadDetail(LearningRoute route) {
        Long routeId = route.getId();
        Map<Long, String> subjectNames = loadSubjectNames(List.of(route.getSubjectId()));
        Map<Long, Integer> courseCounts = toCountMap(learningRouteMapper.selectCourseCounts(List.of(routeId)));
        RouteAdminDetailVO vo = new RouteAdminDetailVO();
        fillItemVO(vo, route,
                subjectNames.get(route.getSubjectId()),
                courseCounts.getOrDefault(routeId, 0));
        vo.setCourses(learningRouteMapper.selectRouteCourses(routeId));
        return vo;
    }

    private void fillItemVO(RouteAdminItemVO vo, LearningRoute route, String subjectName, int courseCount) {
        vo.setId(route.getId());
        vo.setName(route.getName());
        vo.setIcon(route.getIcon());
        vo.setSubjectId(route.getSubjectId());
        vo.setSubjectName(subjectName);
        vo.setCoverImageUrl(route.getCoverImageUrl());
        vo.setSortOrder(route.getSortOrder());
        vo.setStatus(route.getStatus());
        vo.setCourseCount(courseCount);
        vo.setCreatedAt(route.getCreatedAt());
        vo.setUpdatedAt(route.getUpdatedAt());
    }

    private Map<Long, String> loadSubjectNames(List<Long> subjectIds) {
        List<Long> distinctIds = subjectIds.stream().filter(id -> id != null).distinct().toList();
        Map<Long, String> map = new HashMap<>();
        if (distinctIds.isEmpty()) {
            return map;
        }
        for (Subject subject : subjectMapper.selectBatchIds(distinctIds)) {
            map.put(subject.getId(), subject.getName());
        }
        return map;
    }

    private Map<Long, Integer> toCountMap(List<RefCountVO> counts) {
        Map<Long, Integer> map = new HashMap<>();
        for (RefCountVO count : counts) {
            map.put(count.getRefId(), count.getCount() == null ? 0 : count.getCount());
        }
        return map;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String target(String routeName) {
        return "学习路线「" + routeName + "」";
    }
}
