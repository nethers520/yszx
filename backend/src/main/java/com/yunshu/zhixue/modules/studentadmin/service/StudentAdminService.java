package com.yunshu.zhixue.modules.studentadmin.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.PageUtils;
import com.yunshu.zhixue.modules.studentadmin.dto.StudentQuery;
import com.yunshu.zhixue.modules.studentadmin.entity.Student;
import com.yunshu.zhixue.modules.studentadmin.mapper.StudentAdminMapper;
import com.yunshu.zhixue.modules.studentadmin.vo.FinishedPracticeVO;
import com.yunshu.zhixue.modules.studentadmin.vo.InterviewQuestionDetailVO;
import com.yunshu.zhixue.modules.studentadmin.vo.InterviewQuestionImageRowVO;
import com.yunshu.zhixue.modules.studentadmin.vo.InterviewReportVO;
import com.yunshu.zhixue.modules.studentadmin.vo.PracticeStatsRow;
import com.yunshu.zhixue.modules.studentadmin.vo.RouteProgressVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentAdminItemVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentBasicVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentCompletionVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentDetailVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentExportRowVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentExportStatVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentLearningVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentPasswordResetVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentPracticeVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentReportBaseVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentStatusVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentSubjectRefVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentSubjectRowVO;
import com.yunshu.zhixue.modules.system.service.AdminOperationLogger;
import com.yunshu.zhixue.security.Realm;
import com.yunshu.zhixue.security.SessionManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * B8 学员管理（A43～A48）。
 *
 * <p>学员端账号体系与后台隔离；列表 / 详情 / 面试报告为只读聚合，启用禁用与重置密码会同步撤销学员会话。</p>
 */
@Service
@RequiredArgsConstructor
public class StudentAdminService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final String STATUS_ENABLED = "enabled";
    private static final String STATUS_DISABLED = "disabled";
    private static final String INTERVIEW_DONE = "done";

    private final StudentAdminMapper studentAdminMapper;
    private final PasswordEncoder passwordEncoder;
    private final SessionManager sessionManager;
    private final AdminOperationLogger adminOperationLogger;

    /** A43 学员列表（按注册时间倒序分页） */
    public PageResult<StudentAdminItemVO> list(StudentQuery query) {
        if (query.getKeyword() != null) {
            String trimmed = query.getKeyword().trim();
            query.setKeyword(trimmed.isEmpty() ? null : trimmed);
        }
        QueryWrapper<Student> wrapper = buildQueryWrapper(query);
        wrapper.orderByDesc("created_at").orderByDesc("id");
        Page<Student> page = studentAdminMapper.selectPage(PageUtils.toPage(query), wrapper);
        List<StudentAdminItemVO> list = page.getRecords().stream().map(this::toItemVO).toList();
        return PageResult.of(list, (int) page.getCurrent(), (int) page.getSize(), page.getTotal());
    }

    /** A44 学员详情（基本信息和学习 / 刷题 / 面试数据聚合） */
    public StudentDetailVO detail(Long studentId) {
        Student student = requireStudent(studentId);

        StudentDetailVO detail = new StudentDetailVO();
        detail.setBasic(toBasicVO(student));

        // ---- 学习完成记录与路线进度 ----
        List<RouteProgressVO> routeProgress = studentAdminMapper.selectRouteProgress(studentId);
        for (RouteProgressVO progress : routeProgress) {
            progress.setPercent(percent(progress.getCompletedCourseCount(), progress.getTotalCourseCount()));
        }
        List<StudentCompletionVO> completions = studentAdminMapper.selectCompletions(studentId);
        attachCompletionSubjects(completions);
        StudentLearningVO learning = new StudentLearningVO();
        learning.setCompletedCourseCount(completions.size());
        learning.setRouteProgress(routeProgress);
        learning.setCompletions(completions);
        detail.setLearning(learning);

        // ---- 刷题统计与已完成练习记录 ----
        PracticeStatsRow stats = studentAdminMapper.selectPracticeStats(studentId);
        int totalAnswers = stats == null || stats.getTotalAnswers() == null ? 0 : stats.getTotalAnswers();
        int correctAnswers = stats == null || stats.getCorrectAnswers() == null ? 0 : stats.getCorrectAnswers();
        int wrongQuestionCount = stats == null || stats.getWrongQuestionCount() == null
                ? 0 : stats.getWrongQuestionCount();
        List<FinishedPracticeVO> finishedPractices = studentAdminMapper.selectFinishedPractices(studentId);
        for (FinishedPracticeVO practice : finishedPractices) {
            practice.setCorrectRate(percent(practice.getCorrectCount(), practice.getTotalCount()));
        }
        StudentPracticeVO practiceVO = new StudentPracticeVO();
        practiceVO.setTotalAnswers(totalAnswers);
        practiceVO.setCorrectAnswers(correctAnswers);
        practiceVO.setCorrectRate(totalAnswers == 0 ? null : percent(correctAnswers, totalAnswers));
        practiceVO.setWrongQuestionCount(wrongQuestionCount);
        practiceVO.setFinishedPractices(finishedPractices);
        detail.setPractice(practiceVO);

        detail.setInterviews(studentAdminMapper.selectInterviews(studentId));
        return detail;
    }

    /** A45 查看学员面试报告（只读；仅 done 状态返回逐题评分与参考答案要点） */
    public InterviewReportVO report(Long studentId, Long interviewId) {
        requireStudent(studentId);
        StudentReportBaseVO base = studentAdminMapper.selectReportBase(studentId, interviewId);
        if (base == null) {
            throw new BizException(ErrorCode.INTERVIEW_NOT_FOUND);
        }
        List<InterviewQuestionDetailVO> questions = studentAdminMapper.selectReportQuestions(interviewId);
        if (!questions.isEmpty()) {
            List<Long> questionIds = questions.stream()
                    .map(InterviewQuestionDetailVO::getInterviewQuestionId)
                    .filter(id -> id != null)
                    .distinct()
                    .toList();
            Map<Long, List<String>> imageMap = new HashMap<>();
            if (!questionIds.isEmpty()) {
                for (InterviewQuestionImageRowVO row : studentAdminMapper.selectInterviewQuestionImages(questionIds)) {
                    imageMap.computeIfAbsent(row.getInterviewQuestionId(), key -> new ArrayList<>())
                            .add(row.getImageUrl());
                }
            }
            boolean done = INTERVIEW_DONE.equals(base.getStatus());
            for (InterviewQuestionDetailVO question : questions) {
                question.setImages(imageMap.getOrDefault(question.getInterviewQuestionId(), List.of()));
                if (!done) {
                    question.setScore(null);
                    question.setComment(null);
                    question.setReferencePoints(null);
                }
            }
        }

        InterviewReportVO report = new InterviewReportVO();
        report.setInterviewId(base.getInterviewId());
        report.setSubjectId(base.getSubjectId());
        report.setSubjectName(base.getSubjectName());
        report.setStatus(base.getStatus());
        report.setStartedAt(base.getStartedAt());
        report.setExpireAt(base.getExpireAt());
        report.setSubmittedAt(base.getSubmittedAt());
        report.setFinishedAt(base.getFinishedAt());
        report.setTotalScore(base.getTotalScore());
        report.setGrade(base.getGrade());
        report.setSummary(base.getSummary());
        report.setFailReason(base.getFailReason());
        report.setQuestions(questions);
        return report;
    }

    /** A46 启用 / 禁用学员（置为相同状态视为幂等成功，不重复记日志；禁用时撤销全部学员端会话） */
    public StudentStatusVO updateStatus(Long studentId, String status, Long operatorId, String clientIp) {
        Student student = requireStudent(studentId);
        if (status.equals(student.getStatus())) {
            return new StudentStatusVO(studentId, status);
        }
        boolean disabling = STATUS_DISABLED.equals(status);
        studentAdminMapper.update(null, Wrappers.<Student>update()
                .eq("id", studentId)
                .set("status", status));
        if (disabling) {
            sessionManager.revokeAllSessions(Realm.STUDENT, studentId);
        }
        adminOperationLogger.record(operatorId, OperationModule.STUDENT,
                disabling ? OperationAction.DISABLE : OperationAction.ENABLE,
                target(student), clientIp);
        return new StudentStatusVO(studentId, status);
    }

    /** A47 重置学员密码（写入新哈希并使该学员全部现有会话失效） */
    public StudentPasswordResetVO resetPassword(Long studentId, String newPassword, Long operatorId,
                                                String clientIp) {
        Student student = requireStudent(studentId);
        studentAdminMapper.update(null, Wrappers.<Student>update()
                .eq("id", studentId)
                .set("password_hash", passwordEncoder.encode(newPassword)));
        sessionManager.revokeAllSessions(Realm.STUDENT, studentId);
        adminOperationLogger.record(operatorId, OperationModule.STUDENT, OperationAction.RESET_PASSWORD,
                target(student), clientIp);
        return new StudentPasswordResetVO(true);
    }

    /** A48 导出学员列表（按当前筛选导出全部，不分页；记录导出日志） */
    public List<StudentExportRowVO> export(StudentQuery query, Long operatorId, String clientIp) {
        QueryWrapper<Student> wrapper = buildQueryWrapper(query);
        wrapper.orderByDesc("created_at").orderByDesc("id");
        List<Student> students = studentAdminMapper.selectList(wrapper);

        Map<Long, StudentExportStatVO> statMap = new HashMap<>();
        if (!students.isEmpty()) {
            List<Long> studentIds = students.stream().map(Student::getId).toList();
            for (StudentExportStatVO stat : studentAdminMapper.selectExportStats(studentIds)) {
                statMap.put(stat.getStudentId(), stat);
            }
        }
        List<StudentExportRowVO> rows = new ArrayList<>();
        for (Student student : students) {
            StudentExportStatVO stat = statMap.get(student.getId());
            int completed = stat == null || stat.getCompletedCourseCount() == null ? 0 : stat.getCompletedCourseCount();
            int totalAnswers = stat == null || stat.getTotalAnswers() == null ? 0 : stat.getTotalAnswers();
            int correctAnswers = stat == null || stat.getCorrectAnswers() == null ? 0 : stat.getCorrectAnswers();
            int interviewCount = stat == null || stat.getInterviewCount() == null ? 0 : stat.getInterviewCount();
            StudentExportRowVO row = new StudentExportRowVO();
            row.setPhone(student.getPhone());
            row.setNickname(student.getNickname());
            row.setStatus(student.getStatus());
            row.setCreatedAt(student.getCreatedAt());
            row.setLastLoginAt(student.getLastLoginAt());
            row.setCompletedCourseCount(completed);
            row.setTotalAnswers(totalAnswers);
            row.setCorrectRate(totalAnswers == 0 ? null : percent(correctAnswers, totalAnswers));
            row.setInterviewCount(interviewCount);
            rows.add(row);
        }
        adminOperationLogger.record(operatorId, OperationModule.STUDENT, OperationAction.EXPORT,
                "导出学员列表（" + rows.size() + " 条）", clientIp);
        return rows;
    }

    // ---------------- 私有辅助 ----------------

    private Student requireStudent(Long studentId) {
        Student student = studentId == null ? null : studentAdminMapper.selectById(studentId);
        if (student == null) {
            throw new BizException(ErrorCode.STUDENT_NOT_FOUND);
        }
        return student;
    }

    /** 构建筛选条件：手机号 / 昵称模糊、状态、注册自然日范围（Asia/Shanghai，含边界） */
    private QueryWrapper<Student> buildQueryWrapper(StudentQuery query) {
        LocalDate from = query.getRegisteredFrom();
        LocalDate to = query.getRegisteredTo();
        if (from != null && to != null && from.isAfter(to)) {
            throw BizException.validation("registeredFrom", "开始日期不能晚于结束日期");
        }
        QueryWrapper<Student> wrapper = Wrappers.query();
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like("phone", keyword).or().like("nickname", keyword));
        }
        if (StringUtils.hasText(query.getStatus())) {
            wrapper.eq("status", query.getStatus());
        }
        if (from != null) {
            wrapper.ge("created_at", startOfDayUtc(from));
        }
        if (to != null) {
            wrapper.lt("created_at", startOfDayUtc(to.plusDays(1)));
        }
        return wrapper;
    }

    /** 指定自然日的 00:00（Asia/Shanghai）对应的 UTC 时间 */
    private LocalDateTime startOfDayUtc(LocalDate date) {
        return date.atStartOfDay(BUSINESS_ZONE)
                .withZoneSameInstant(ZoneOffset.UTC)
                .toLocalDateTime();
    }

    private void attachCompletionSubjects(List<StudentCompletionVO> completions) {
        if (completions.isEmpty()) {
            return;
        }
        List<Long> courseIds = completions.stream().map(StudentCompletionVO::getCourseId).distinct().toList();
        Map<Long, List<StudentSubjectRefVO>> subjectMap = new HashMap<>();
        for (StudentSubjectRowVO row : studentAdminMapper.selectSubjectsByCourseIds(courseIds)) {
            subjectMap.computeIfAbsent(row.getCourseId(), key -> new ArrayList<>())
                    .add(new StudentSubjectRefVO(row.getSubjectId(), row.getSubjectName()));
        }
        for (StudentCompletionVO completion : completions) {
            completion.setSubjects(subjectMap.getOrDefault(completion.getCourseId(), List.of()));
        }
    }

    private StudentAdminItemVO toItemVO(Student student) {
        StudentAdminItemVO vo = new StudentAdminItemVO();
        vo.setId(student.getId());
        vo.setPhone(student.getPhone());
        vo.setNickname(student.getNickname());
        vo.setAvatarUrl(student.getAvatarUrl());
        vo.setStatus(student.getStatus());
        vo.setCreatedAt(student.getCreatedAt());
        vo.setLastLoginAt(student.getLastLoginAt());
        return vo;
    }

    private StudentBasicVO toBasicVO(Student student) {
        StudentBasicVO vo = new StudentBasicVO();
        vo.setId(student.getId());
        vo.setPhone(student.getPhone());
        vo.setNickname(student.getNickname());
        vo.setAvatarUrl(student.getAvatarUrl());
        vo.setStatus(student.getStatus());
        vo.setCreatedAt(student.getCreatedAt());
        vo.setLastLoginAt(student.getLastLoginAt());
        return vo;
    }

    /** 百分比（0～100，四舍五入；分母 ≤ 0 时返回 0） */
    private int percent(Integer numerator, Integer denominator) {
        int num = numerator == null ? 0 : numerator;
        int den = denominator == null ? 0 : denominator;
        if (den <= 0) {
            return 0;
        }
        return (int) Math.round(num * 100.0 / den);
    }

    private String target(Student student) {
        return "学员 " + student.getPhone() + " " + student.getNickname();
    }
}
