package com.yunshu.zhixue.modules.questionbank.service;

import com.yunshu.zhixue.modules.questionbank.entity.Question;
import com.yunshu.zhixue.modules.questionbank.entity.QuestionAnswerOption;
import com.yunshu.zhixue.modules.questionbank.entity.QuestionOption;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 题目完整内容签名：用于判定「完全相同的题目」（同阶段下题型、难度、题干、解析、选项、正确答案、参考答案、评分要点均一致）。
 *
 * <p>题干相同但选项 / 答案不同的题目签名不同，不会被判定为重复。</p>
 */
final class QuestionSignatures {

    private static final String SEP = "\u0000";

    private QuestionSignatures() {
    }

    record OptionEntry(String key, String content) {
    }

    static String of(String type, String level, String stem, String analysis,
                     String referenceAnswer, String scoringPoints,
                     List<OptionEntry> options, List<String> correctKeys) {
        StringBuilder sb = new StringBuilder();
        sb.append(normalize(type)).append(SEP)
                .append(normalize(level)).append(SEP)
                .append(normalize(stem)).append(SEP)
                .append(normalize(analysis)).append(SEP)
                .append(normalize(referenceAnswer)).append(SEP)
                .append(normalize(scoringPoints)).append(SEP);
        List<OptionEntry> sortedOptions = options == null ? List.of() : new ArrayList<>(options);
        sortedOptions.sort(Comparator.comparing(option -> normalize(option.key()).toUpperCase(Locale.ROOT)));
        for (OptionEntry option : sortedOptions) {
            sb.append(normalize(option.key()).toUpperCase(Locale.ROOT))
                    .append('=')
                    .append(normalize(option.content()))
                    .append(SEP);
        }
        sb.append(SEP);
        Set<String> sortedKeys = new LinkedHashSet<>();
        if (correctKeys != null) {
            correctKeys.stream()
                    .map(key -> normalize(key).toUpperCase(Locale.ROOT))
                    .sorted()
                    .forEach(sortedKeys::add);
        }
        for (String key : sortedKeys) {
            sb.append(key).append(SEP);
        }
        return sb.toString();
    }

    static String fromEntities(Question question, List<QuestionOption> options, List<QuestionAnswerOption> answers) {
        List<OptionEntry> optionEntries = options == null ? List.of() : options.stream()
                .map(option -> new OptionEntry(option.getOptionKey(), option.getContent()))
                .toList();
        List<String> correctKeys = answers == null ? List.of() : answers.stream()
                .map(QuestionAnswerOption::getOptionKey)
                .toList();
        return of(question.getType(), question.getLevel(), question.getStem(), question.getAnalysis(),
                question.getReferenceAnswer(), question.getScoringPoints(), optionEntries, correctKeys);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
