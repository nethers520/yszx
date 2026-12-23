package com.yunshu.zhixue.modules.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.content.entity.Subject;
import com.yunshu.zhixue.modules.content.vo.RefCountVO;
import com.yunshu.zhixue.modules.content.vo.SubjectRefCheckVO;
import com.yunshu.zhixue.modules.content.vo.SubjectStatsVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 学科 Mapper（具体 SQL 见 mapper/content/SubjectMapper.xml）。
 */
@Mapper
public interface SubjectMapper extends BaseMapper<Subject> {

    /** 批量统计学科下的阶段数（一次查询，避免 N+1） */
    List<RefCountVO> selectStageCounts(@Param("subjectIds") Collection<Long> subjectIds);

    /** 批量统计学科下的学习路线数 */
    List<RefCountVO> selectRouteCounts(@Param("subjectIds") Collection<Long> subjectIds);

    /** 学科删除前引用校验：阶段 / 路线 / 面试题 / 面试记录 */
    SubjectRefCheckVO selectRefCheck(@Param("subjectId") Long subjectId);

    /** A67 学科管理全局统计（一次聚合查询：学科总数 / 有阶段的学科 / 阶段总数 / 题目总数，不区分上下架） */
    SubjectStatsVO selectStats();
}
