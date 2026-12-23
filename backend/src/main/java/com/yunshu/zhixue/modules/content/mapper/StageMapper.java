package com.yunshu.zhixue.modules.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.content.entity.Stage;
import com.yunshu.zhixue.modules.content.vo.RefCountVO;
import com.yunshu.zhixue.modules.content.vo.StageRefCheckVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 阶段 Mapper（具体 SQL 见 mapper/content/StageMapper.xml）。
 */
@Mapper
public interface StageMapper extends BaseMapper<Stage> {

    /** 批量统计阶段下的刷题题目数（不区分状态） */
    List<RefCountVO> selectQuestionCounts(@Param("stageIds") Collection<Long> stageIds);

    /** 阶段删除前引用校验：题目 / 练习记录 */
    StageRefCheckVO selectRefCheck(@Param("stageId") Long stageId);
}
