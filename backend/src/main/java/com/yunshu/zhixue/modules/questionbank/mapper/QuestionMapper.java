package com.yunshu.zhixue.modules.questionbank.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yunshu.zhixue.modules.questionbank.dto.QuestionQuery;
import com.yunshu.zhixue.modules.questionbank.entity.Question;
import com.yunshu.zhixue.modules.questionbank.vo.QuestionAdminListItemVO;
import com.yunshu.zhixue.modules.questionbank.vo.QuestionRefCheckVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 刷题题目 Mapper（具体 SQL 见 mapper/questionbank/QuestionMapper.xml）。
 */
@Mapper
public interface QuestionMapper extends BaseMapper<Question> {

    /** A31 题目列表分页查询（联表带出阶段 / 学科名称，按学科 → 阶段 → 题目排序号升序） */
    IPage<QuestionAdminListItemVO> selectAdminPage(IPage<QuestionAdminListItemVO> page,
                                                   @Param("query") QuestionQuery query);

    /** 题目删除前引用校验：作答记录 / 错题记录 */
    QuestionRefCheckVO selectRefCheck(@Param("questionId") Long questionId);
}
