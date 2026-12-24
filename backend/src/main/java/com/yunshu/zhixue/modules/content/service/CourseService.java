package com.yunshu.zhixue.modules.content.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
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
import com.yunshu.zhixue.modules.content.dto.CourseQuery;
import com.yunshu.zhixue.modules.content.dto.CourseSaveRequest;
import com.yunshu.zhixue.modules.content.entity.Course;
import com.yunshu.zhixue.modules.content.entity.CourseSubject;
import com.yunshu.zhixue.modules.content.entity.Subject;
import com.yunshu.zhixue.modules.content.mapper.CourseMapper;
import com.yunshu.zhixue.modules.content.mapper.CourseSubjectMapper;
import com.yunshu.zhixue.modules.content.mapper.SubjectMapper;
import com.yunshu.zhixue.modules.content.vo.CourseAdminItemVO;
import com.yunshu.zhixue.modules.content.vo.CourseRefCheckVO;
import com.yunshu.zhixue.modules.content.vo.CourseSubjectItemVO;
import com.yunshu.zhixue.modules.content.vo.SubjectBriefVO;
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
import java.util.stream.Collectors;

/**
 * B5 B 站课程库管理（A25～A30），课程可归属多个学科，不再归属阶段。
 */
@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseMapper courseMapper;
    private final CourseSubjectMapper courseSubjectMapper;
    private final SubjectMapper subjectMapper;
    private final AdminOperationLogger adminOperationLogger;

    /** A25 课程列表（按课程排序号升序，可按所属学科 / 状态 / 名称筛选） */
    public PageResult<CourseAdminItemVO> list(CourseQuery query) {
        if (query.getKeyword() != null) {
            String trimmed = query.getKeyword().trim();
            query.setKeyword(trimmed.isEmpty() ? null : trimmed);
        }
        Page<CourseAdminItemVO> page = PageUtils.toPage(query);
        IPage<CourseAdminItemVO> result = courseMapper.selectAdminPage(page, query);
        List<CourseAdminItemVO> records = result.getRecords();
        fillSubjects(records);
        records.forEach(this::withVideoUrl);
        return PageResult.of(records, (int) result.getCurrent(), (int) result.getSize(), result.getTotal());
    }

    /** A27 课程详情 */
    public CourseAdminItemVO detail(Long courseId) {
        Course course = requireCourse(courseId);
        return loadItem(course);
    }

    /** A26 新增课程（规范化 B 站 BV 号，创建后直接可用） */
    @Transactional
    public CourseAdminItemVO create(CourseSaveRequest request, Long operatorId, String clientIp) {
        List<Long> subjectIds = normalizeSubjectIds(request.getSubjectIds());
        requireSubjects(subjectIds);
        String bvId = BilibiliLinkParser.parseBvId(request.getLink());

        Course course = new Course();
        course.setName(request.getName().trim());
        course.setBvId(bvId);
        course.setCoverImageUrl(normalizeCoverUrl(request.getCoverImageUrl()));
        course.setUpName(trimToNull(request.getUpName()));
        course.setDuration(trimToNull(request.getDuration()));
        course.setDescription(trimToNull(request.getDescription()));
        course.setSortOrder(request.getSortOrder());
        course.setStatus(ContentStatus.ON.getCode());
        courseMapper.insert(course);
        insertCourseSubjects(course.getId(), subjectIds);

        adminOperationLogger.record(operatorId, OperationModule.COURSE, OperationAction.CREATE,
                target(course.getName()), clientIp);
        return loadItem(requireCourse(course.getId()));
    }

    /** A28 编辑课程 */
    @Transactional
    public CourseAdminItemVO update(Long courseId, CourseSaveRequest request, Long operatorId, String clientIp) {
        Course course = requireCourse(courseId);
        List<Long> subjectIds = normalizeSubjectIds(request.getSubjectIds());
        requireSubjects(subjectIds);
        String bvId = BilibiliLinkParser.parseBvId(request.getLink());
        String name = request.getName().trim();

        courseMapper.update(null, Wrappers.<Course>update()
                .eq("id", courseId)
                .set("name", name)
                .set("bv_id", bvId)
                .set("cover_image_url", normalizeCoverUrl(request.getCoverImageUrl()))
                .set("up_name", trimToNull(request.getUpName()))
                .set("duration", trimToNull(request.getDuration()))
                .set("description", trimToNull(request.getDescription()))
                .set("sort_order", request.getSortOrder()));
        courseSubjectMapper.delete(Wrappers.<CourseSubject>query().eq("course_id", courseId));
        insertCourseSubjects(courseId, subjectIds);

        adminOperationLogger.record(operatorId, OperationModule.COURSE, OperationAction.UPDATE,
                target(name), clientIp);
        return loadItem(requireCourse(courseId));
    }

    /** A30 删除课程（存在完成记录、最近学习记录或学习路线引用时拒绝） */
    @Transactional
    public DeletedVO delete(Long courseId, Long operatorId, String clientIp) {
        Course course = requireCourse(courseId);
        CourseRefCheckVO refCheck = courseMapper.selectRefCheck(courseId);
        if (refCheck.hasAnyReference()) {
            throw new BizException(ErrorCode.COURSE_IN_USE);
        }
        courseSubjectMapper.delete(Wrappers.<CourseSubject>query().eq("course_id", courseId));
        courseMapper.deleteById(courseId);
        adminOperationLogger.record(operatorId, OperationModule.COURSE, OperationAction.DELETE,
                target(course.getName()), clientIp);
        return new DeletedVO(true);
    }

    /** A71 批量删除课程：可删除的直接删除，被引用的跳过并返回原因 */
    @Transactional
    public com.yunshu.zhixue.common.vo.BatchDeleteResultVO batchDelete(java.util.List<Long> ids,
                                                                      Long operatorId, String clientIp) {
        java.util.LinkedHashSet<Long> distinctIds = new java.util.LinkedHashSet<>();
        if (ids != null) {
            for (Long id : ids) {
                if (id != null) {
                    distinctIds.add(id);
                }
            }
        }
        int deletedCount = 0;
        java.util.List<com.yunshu.zhixue.common.vo.BatchDeleteSkippedVO> skipped = new java.util.ArrayList<>();
        for (Long courseId : distinctIds) {
            Course course = courseMapper.selectById(courseId);
            if (course == null) {
                skipped.add(new com.yunshu.zhixue.common.vo.BatchDeleteSkippedVO(courseId, null, "课程不存在"));
                continue;
            }
            CourseRefCheckVO refCheck = courseMapper.selectRefCheck(courseId);
            if (refCheck.hasAnyReference()) {
                java.util.List<String> reasons = new java.util.ArrayList<>();
                if (refCheck.getCompletionCount() != null && refCheck.getCompletionCount() > 0) {
                    reasons.add("存在学员完成记录");
                }
                if (refCheck.getRecentLearningCount() != null && refCheck.getRecentLearningCount() > 0) {
                    reasons.add("存在最近学习记录");
                }
                if (refCheck.getRouteReferenceCount() != null && refCheck.getRouteReferenceCount() > 0) {
                    reasons.add("被学习路线引用");
                }
                skipped.add(new com.yunshu.zhixue.common.vo.BatchDeleteSkippedVO(courseId, course.getName(),
                        String.join("、", reasons) + "，不能删除"));
                continue;
            }
            courseSubjectMapper.delete(Wrappers.<CourseSubject>query().eq("course_id", courseId));
            courseMapper.deleteById(courseId);
            deletedCount++;
        }
        if (deletedCount > 0) {
            adminOperationLogger.record(operatorId, OperationModule.COURSE, OperationAction.DELETE,
                    "课程（批量删除：成功 " + deletedCount + " 条，跳过 " + skipped.size() + " 条）", clientIp);
        }
        return new com.yunshu.zhixue.common.vo.BatchDeleteResultVO(deletedCount, skipped);
    }

    // ---------------- 私有辅助 ----------------

    private Course requireCourse(Long courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new BizException(ErrorCode.COURSE_NOT_FOUND);
        }
        return course;
    }

    /** 去重并保持提交顺序，空列表视为参数错误 */
    private List<Long> normalizeSubjectIds(List<Long> subjectIds) {
        if (subjectIds == null || subjectIds.isEmpty()) {
            throw BizException.validation("subjectIds", "请至少选择一个所属学科");
        }
        List<Long> distinct = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Long subjectId : subjectIds) {
            if (subjectId == null) {
                throw BizException.validation("subjectIds", "学科 ID 不能为空");
            }
            if (seen.add(subjectId)) {
                distinct.add(subjectId);
            }
        }
        return distinct;
    }

    /** 校验所有学科均存在，不存在时抛出字段级校验错误 */
    private List<Subject> requireSubjects(List<Long> subjectIds) {
        List<Subject> found = subjectMapper.selectBatchIds(subjectIds);
        Map<Long, Subject> map = new HashMap<>();
        for (Subject subject : found) {
            map.put(subject.getId(), subject);
        }
        List<Long> missing = subjectIds.stream().filter(id -> !map.containsKey(id)).toList();
        if (!missing.isEmpty()) {
            String joined = missing.stream().map(String::valueOf).collect(Collectors.joining("、"));
            throw BizException.validation("subjectIds", "存在不存在的学科：" + joined);
        }
        return found;
    }

    private void insertCourseSubjects(Long courseId, List<Long> subjectIds) {
        for (Long subjectId : subjectIds) {
            CourseSubject relation = new CourseSubject();
            relation.setCourseId(courseId);
            relation.setSubjectId(subjectId);
            courseSubjectMapper.insert(relation);
        }
    }

    private void fillSubjects(List<CourseAdminItemVO> items) {
        if (items.isEmpty()) {
            return;
        }
        List<Long> courseIds = items.stream().map(CourseAdminItemVO::getId).toList();
        List<CourseSubjectItemVO> rows = courseMapper.selectSubjectsByCourseIds(courseIds);
        Map<Long, List<SubjectBriefVO>> map = new HashMap<>();
        for (CourseSubjectItemVO row : rows) {
            map.computeIfAbsent(row.getCourseId(), key -> new ArrayList<>())
                    .add(new SubjectBriefVO(row.getSubjectId(), row.getSubjectName()));
        }
        for (CourseAdminItemVO item : items) {
            item.setSubjects(map.getOrDefault(item.getId(), List.of()));
        }
    }

    private CourseAdminItemVO loadItem(Course course) {
        CourseAdminItemVO vo = new CourseAdminItemVO();
        vo.setId(course.getId());
        vo.setName(course.getName());
        vo.setBvId(course.getBvId());
        vo.setCoverImageUrl(course.getCoverImageUrl());
        vo.setUpName(course.getUpName());
        vo.setDuration(course.getDuration());
        vo.setDescription(course.getDescription());
        vo.setSortOrder(course.getSortOrder());
        vo.setCreatedAt(course.getCreatedAt());
        vo.setUpdatedAt(course.getUpdatedAt());
        fillSubjects(List.of(vo));
        withVideoUrl(vo);
        return vo;
    }

    private void withVideoUrl(CourseAdminItemVO vo) {
        vo.setVideoUrl(BilibiliLinkParser.videoUrl(vo.getBvId()));
    }

    /** B 站封面图升级为 HTTPS（避免 HTTPS 管理端出现混合内容） */
    private String normalizeCoverUrl(String value) {
        String url = trimToNull(value);
        if (url == null) {
            return null;
        }
        return url.replaceFirst("(?i)^http://([^/]*\\.(?:hdslb|bilibili)\\.com)", "https://$1");
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String target(String courseName) {
        return "课程「" + courseName + "」";
    }
}
