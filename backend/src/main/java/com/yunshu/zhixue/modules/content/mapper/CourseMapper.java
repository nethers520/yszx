package com.yunshu.zhixue.modules.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yunshu.zhixue.modules.content.dto.CourseQuery;
import com.yunshu.zhixue.modules.content.entity.Course;
import com.yunshu.zhixue.modules.content.vo.CourseAdminItemVO;
import com.yunshu.zhixue.modules.content.vo.CourseRefCheckVO;
import com.yunshu.zhixue.modules.content.vo.CourseSubjectItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 课程 Mapper（具体 SQL 见 mapper/content/CourseMapper.xml）。
 */
@Mapper
public interface CourseMapper extends BaseMapper<Course> {

    /** A25 课程列表分页查询（按课程排序号升序，按所属学科过滤） */
    IPage<CourseAdminItemVO> selectAdminPage(IPage<CourseAdminItemVO> page, @Param("query") CourseQuery query);

    /** 批量查询课程所属学科 */
    List<CourseSubjectItemVO> selectSubjectsByCourseIds(@Param("courseIds") Collection<Long> courseIds);

    /** 当前课程最大排序号（无课程时为 0） */
    Integer selectMaxSortOrder();

    /** 课程删除前引用校验：完成记录 / 最近学习记录 / 学习路线引用 */
    CourseRefCheckVO selectRefCheck(@Param("courseId") Long courseId);
}
