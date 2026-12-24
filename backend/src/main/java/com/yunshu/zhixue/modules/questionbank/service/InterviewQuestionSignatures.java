package com.yunshu.zhixue.modules.questionbank.service;

import com.yunshu.zhixue.modules.questionbank.entity.InterviewQuestion;

/**
 * 面试题完整内容签名：用于判定「完全相同的面试题」（同属学科下题干、参考答案要点、评分要点均一致）。
 */
final class InterviewQuestionSignatures {

    private static final String SEP = "\u0000";

    private InterviewQuestionSignatures() {
    }

    static String of(Long subjectId, String content, String referencePoints, String scoringPoints) {
        return (subjectId == null ? "" : subjectId) + SEP
                + normalize(content) + SEP
                + normalize(referencePoints) + SEP
                + normalize(scoringPoints);
    }

    static String fromEntity(InterviewQuestion question) {
        return of(question.getSubjectId(), question.getContent(),
                question.getReferencePoints(), question.getScoringPoints());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
