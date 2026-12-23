package com.yunshu.zhixue.modules.questionbank.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yunshu.zhixue.modules.questionbank.dto.InterviewQuestionQuery;
import com.yunshu.zhixue.modules.questionbank.entity.InterviewQuestion;
import com.yunshu.zhixue.modules.questionbank.vo.InterviewQuestionAdminListItemVO;
import com.yunshu.zhixue.modules.questionbank.vo.InterviewQuestionRefCheckVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 面试题 Mapper（具体 SQL 见 mapper/questionbank/InterviewQuestionMapper.xml）。
 */
@Mapper
public interface InterviewQuestionMapper extends BaseMapper<InterviewQuestion> {

    /** A37 面试题列表分页查询（按学科排序号升序，其次 id 升序） */
    IPage<InterviewQuestionAdminListItemVO> selectAdminPage(IPage<InterviewQuestionAdminListItemVO> page,
                                                            @Param("query") InterviewQuestionQuery query);

    /** 面试题删除前引用校验：面试题目明细 */
    InterviewQuestionRefCheckVO selectRefCheck(@Param("questionId") Long questionId);
}
