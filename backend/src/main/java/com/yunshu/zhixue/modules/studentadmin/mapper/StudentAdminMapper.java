package com.yunshu.zhixue.modules.studentadmin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.studentadmin.entity.Student;
import com.yunshu.zhixue.modules.studentadmin.vo.FinishedPracticeVO;
import com.yunshu.zhixue.modules.studentadmin.vo.InterviewQuestionDetailVO;
import com.yunshu.zhixue.modules.studentadmin.vo.InterviewQuestionImageRowVO;
import com.yunshu.zhixue.modules.studentadmin.vo.PracticeStatsRow;
import com.yunshu.zhixue.modules.studentadmin.vo.RouteProgressVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentCompletionVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentExportStatVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentInterviewVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentReportBaseVO;
import com.yunshu.zhixue.modules.studentadmin.vo.StudentSubjectRowVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 学员管理 Mapper（B8，学员相关数据只读聚合与账号状态 / 密码更新；具体 SQL 见 mapper/studentadmin/StudentAdminMapper.xml）。
 */
@Mapper
public interface StudentAdminMapper extends BaseMapper<Student> {

    /** A44 路线进度（仅上架路线，统计上架课程的去重总数与已学完数） */
    List<RouteProgressVO> selectRouteProgress(@Param("studentId") Long studentId);

    /** A44 课程完成记录（历史记录，含已下架课程） */
    List<StudentCompletionVO> selectCompletions(@Param("studentId") Long studentId);

    /** 批量查询课程所属学科 */
    List<StudentSubjectRowVO> selectSubjectsByCourseIds(@Param("courseIds") Collection<Long> courseIds);

    /** A44 已完成的练习记录（按完成时间倒序） */
    List<FinishedPracticeVO> selectFinishedPractices(@Param("studentId") Long studentId);

    /** A44 刷题统计（累计作答 / 答对 / 当前错题数） */
    PracticeStatsRow selectPracticeStats(@Param("studentId") Long studentId);

    /** A44 面试记录列表（按开始时间倒序） */
    List<StudentInterviewVO> selectInterviews(@Param("studentId") Long studentId);

    /** A45 面试报告基础信息（校验面试归属该学员） */
    StudentReportBaseVO selectReportBase(@Param("studentId") Long studentId, @Param("interviewId") Long interviewId);

    /** A45 面试报告逐题明细（按 seq 升序） */
    List<InterviewQuestionDetailVO> selectReportQuestions(@Param("interviewId") Long interviewId);

    /** A45 面试题配图（按题目分组、顺序展示） */
    List<InterviewQuestionImageRowVO> selectInterviewQuestionImages(
            @Param("questionIds") Collection<Long> questionIds);

    /** A48 批量查询学员导出统计 */
    List<StudentExportStatVO> selectExportStats(@Param("studentIds") Collection<Long> studentIds);
}
