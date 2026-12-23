package com.yunshu.zhixue.modules.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.content.entity.LearningRoute;
import com.yunshu.zhixue.modules.content.vo.RefCountVO;
import com.yunshu.zhixue.modules.content.vo.RouteCourseItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 学习路线 Mapper（具体 SQL 见 mapper/content/LearningRouteMapper.xml）。
 */
@Mapper
public interface LearningRouteMapper extends BaseMapper<LearningRoute> {

    /** 批量统计路线内的课程数（不区分状态） */
    List<RefCountVO> selectCourseCounts(@Param("routeIds") Collection<Long> routeIds);

    /** 查询路线内的课程列表（按路线内顺序号升序） */
    List<RouteCourseItemVO> selectRouteCourses(@Param("routeId") Long routeId);
}
