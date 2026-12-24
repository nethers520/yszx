package com.yunshu.zhixue.modules.questionbank.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yunshu.zhixue.common.enums.ContentStatus;
import com.yunshu.zhixue.common.enums.DifficultyLevel;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.enums.QuestionType;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.exception.FieldErrorItem;
import com.yunshu.zhixue.common.response.DeletedVO;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.vo.ContentStatusVO;
import com.yunshu.zhixue.modules.content.service.StageService;
import com.yunshu.zhixue.modules.content.vo.StageBriefVO;
import com.yunshu.zhixue.modules.questionbank.dto.QuestionAssetsRequest;
import com.yunshu.zhixue.modules.questionbank.dto.QuestionOptionRequest;
import com.yunshu.zhixue.modules.questionbank.dto.QuestionQuery;
import com.yunshu.zhixue.modules.questionbank.dto.QuestionSaveRequest;
import com.yunshu.zhixue.modules.questionbank.entity.Question;
import com.yunshu.zhixue.modules.questionbank.entity.QuestionAnswerOption;
import com.yunshu.zhixue.modules.questionbank.entity.QuestionAsset;
import com.yunshu.zhixue.modules.questionbank.entity.QuestionOption;
import com.yunshu.zhixue.modules.questionbank.mapper.QuestionAnswerOptionMapper;
import com.yunshu.zhixue.modules.questionbank.mapper.QuestionAssetMapper;
import com.yunshu.zhixue.modules.questionbank.mapper.QuestionMapper;
import com.yunshu.zhixue.modules.questionbank.mapper.QuestionOptionMapper;
import com.yunshu.zhixue.modules.questionbank.vo.QuestionAdminDetailVO;
import com.yunshu.zhixue.modules.questionbank.vo.QuestionAdminListItemVO;
import com.yunshu.zhixue.modules.questionbank.vo.QuestionAssetsVO;
import com.yunshu.zhixue.modules.questionbank.vo.QuestionOptionVO;
import com.yunshu.zhixue.modules.questionbank.vo.QuestionRefCheckVO;
import com.yunshu.zhixue.modules.system.service.AdminOperationLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * B6 刷题题库管理（A31～A36）。
 */
@Service
@RequiredArgsConstructor
public class QuestionService {

    private static final String FIELD_TYPE_STEM = "stem";
    private static final String FIELD_TYPE_OPTION = "option";
    private static final String FIELD_TYPE_ANALYSIS = "analysis";
    private static final String FIELD_TYPE_REFERENCE = "reference";
    private static final String FIELD_TYPE_POINTS = "points";

    private static final int MIN_OPTION_COUNT = 2;
    private static final int MAX_OPTION_COUNT = 6;
    private static final int MAX_IMAGES_PER_FIELD = 20;
    private static final int MAX_IMAGE_URL_LENGTH = 500;

    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper questionOptionMapper;
    private final QuestionAnswerOptionMapper questionAnswerOptionMapper;
    private final QuestionAssetMapper questionAssetMapper;
    private final StageService stageService;
    private final AdminOperationLogger adminOperationLogger;

    /** A31 题目列表（按学科 → 阶段 → 题目排序号升序） */
    public PageResult<QuestionAdminListItemVO> list(QuestionQuery query) {
        if (query.getKeyword() != null) {
            String trimmed = query.getKeyword().trim();
            query.setKeyword(trimmed.isEmpty() ? null : trimmed);
        }
        Page<QuestionAdminListItemVO> page = new Page<>(query.getPage(), query.getSize());
        IPage<QuestionAdminListItemVO> result = questionMapper.selectAdminPage(page, query);
        return PageResult.of(result.getRecords(), (int) result.getCurrent(), (int) result.getSize(), result.getTotal());
    }

    /** A33 题目详情 */
    public QuestionAdminDetailVO detail(Long questionId) {
        return loadDetail(requireQuestion(questionId));
    }

    /** A32 新增题目（按题型校验，同事务写入题目及选项 / 正确答案项 / 配图） */
    @Transactional
    public QuestionAdminDetailVO create(QuestionSaveRequest request, Long operatorId, String clientIp) {
        stageService.requireStageBrief(request.getStageId());
        NormalizedQuestion normalized = validateAndNormalize(request);
        ensureNotDuplicate(request.getStageId(), normalized, null);

        Question question = new Question();
        question.setStageId(request.getStageId());
        question.setType(normalized.type());
        question.setLevel(normalized.level());
        question.setStem(normalized.stem());
        question.setAnalysis(normalized.analysis());
        question.setReferenceAnswer(normalized.referenceAnswer());
        question.setScoringPoints(normalized.scoringPoints());
        question.setSortOrder(request.getSortOrder());
        question.setStatus(ContentStatus.ON.getCode());
        questionMapper.insert(question);
        insertChildren(question.getId(), normalized);

        adminOperationLogger.record(operatorId, OperationModule.QUESTION, OperationAction.CREATE,
                target(question.getStem()), clientIp);
        return loadDetail(requireQuestion(question.getId()));
    }

    /** A34 编辑题目（允许修改题型；按新题型整体重建选项 / 正确答案项 / 配图） */
    @Transactional
    public QuestionAdminDetailVO update(Long questionId, QuestionSaveRequest request, Long operatorId, String clientIp) {
        Question question = requireQuestion(questionId);
        stageService.requireStageBrief(request.getStageId());
        NormalizedQuestion normalized = validateAndNormalize(request);
        ensureNotDuplicate(request.getStageId(), normalized, questionId);

        questionMapper.update(null, Wrappers.<Question>update()
                .eq("id", questionId)
                .set("stage_id", request.getStageId())
                .set("type", normalized.type())
                .set("level", normalized.level())
                .set("stem", normalized.stem())
                .set("analysis", normalized.analysis())
                .set("reference_answer", normalized.referenceAnswer())
                .set("scoring_points", normalized.scoringPoints())
                .set("sort_order", request.getSortOrder()));
        deleteChildren(questionId);
        insertChildren(questionId, normalized);

        adminOperationLogger.record(operatorId, OperationModule.QUESTION, OperationAction.UPDATE,
                target(normalized.stem()), clientIp);
        return loadDetail(requireQuestion(questionId));
    }

    /** A36 删除题目（存在作答或错题记录时拒绝；否则同事务删除题目及其选项 / 正确答案项 / 配图） */
    @Transactional
    public DeletedVO delete(Long questionId, Long operatorId, String clientIp) {
        Question question = requireQuestion(questionId);
        QuestionRefCheckVO refCheck = questionMapper.selectRefCheck(questionId);
        if (refCheck.hasAnyReference()) {
            throw new BizException(ErrorCode.QUESTION_IN_USE);
        }
        deleteChildren(questionId);
        questionMapper.deleteById(questionId);
        adminOperationLogger.record(operatorId, OperationModule.QUESTION, OperationAction.DELETE,
                target(question.getStem()), clientIp);
        return new DeletedVO(true);
    }

    /** A72 批量删除题目：可删除的直接删除，被作答/错题引用的跳过并返回原因 */
    @Transactional
    public com.yunshu.zhixue.common.vo.BatchDeleteResultVO batchDelete(java.util.List<Long> ids,
                                                                      Long operatorId, String clientIp) {
        java.util.LinkedHashSet<Long> distinctIds = new java.util.LinkedHashSet<>();
        if (ids != null) {
            for (Long id : ids) {
                if (id != null) {
                    distinctIds.add(id);
                }
            }
        }
        int deletedCount = 0;
        java.util.List<com.yunshu.zhixue.common.vo.BatchDeleteSkippedVO> skipped = new java.util.ArrayList<>();
        for (Long questionId : distinctIds) {
            Question question = questionMapper.selectById(questionId);
            if (question == null) {
                skipped.add(new com.yunshu.zhixue.common.vo.BatchDeleteSkippedVO(questionId, null, "题目不存在"));
                continue;
            }
            QuestionRefCheckVO refCheck = questionMapper.selectRefCheck(questionId);
            if (refCheck.hasAnyReference()) {
                java.util.List<String> reasons = new java.util.ArrayList<>();
                if (refCheck.getAnswerCount() != null && refCheck.getAnswerCount() > 0) {
                    reasons.add("已存在作答记录");
                }
                if (refCheck.getWrongQuestionCount() != null && refCheck.getWrongQuestionCount() > 0) {
                    reasons.add("已被错题本收录");
                }
                skipped.add(new com.yunshu.zhixue.common.vo.BatchDeleteSkippedVO(questionId, question.getStem(),
                        String.join("、", reasons) + "，不能删除"));
                continue;
            }
            deleteChildren(questionId);
            questionMapper.deleteById(questionId);
            deletedCount++;
        }
        if (deletedCount > 0) {
            adminOperationLogger.record(operatorId, OperationModule.QUESTION, OperationAction.DELETE,
                    "题目（批量删除：成功 " + deletedCount + " 条，跳过 " + skipped.size() + " 条）", clientIp);
        }
        return new com.yunshu.zhixue.common.vo.BatchDeleteResultVO(deletedCount, skipped);
    }

    // ---------------- 题型校验与标准化 ----------------

    private NormalizedQuestion validateAndNormalize(QuestionSaveRequest request) {
        List<FieldErrorItem> errors = new ArrayList<>();
        String type = request.getType();
        boolean isJudge = QuestionType.JUDGE.getCode().equals(type);
        boolean isSingle = QuestionType.SINGLE.getCode().equals(type);
        boolean isMulti = QuestionType.MULTI.getCode().equals(type);
        boolean isShort = QuestionType.SHORT.getCode().equals(type);
        boolean hasOptions = isSingle || isMulti;

        String level = StringUtils.hasText(request.getLevel()) ? request.getLevel() : DifficultyLevel.BASIC.getCode();
        String stem = request.getStem().trim();
        String analysis = request.getAnalysis().trim();
        String referenceAnswer = trimToNull(request.getReferenceAnswer());
        String scoringPoints = trimToNull(request.getScoringPoints());

        List<QuestionOptionRequest> rawOptions = request.getOptions() == null ? List.of() : request.getOptions();
        List<String> rawCorrectKeys = request.getCorrectOptionKeys() == null
                ? List.of() : request.getCorrectOptionKeys();

        // ---- 选项 ----
        List<QuestionOptionVO> options = new ArrayList<>();
        Set<String> optionKeys = new LinkedHashSet<>();
        if (hasOptions) {
            if (rawOptions.size() < MIN_OPTION_COUNT || rawOptions.size() > MAX_OPTION_COUNT) {
                errors.add(new FieldErrorItem("options", "选项数量需为 2～6 个"));
            }
            int index = 1;
            for (QuestionOptionRequest option : rawOptions) {
                if (option == null) {
                    errors.add(new FieldErrorItem("options", "选项不能为空"));
                    index++;
                    continue;
                }
                String key = option.getOptionKey() == null ? null : option.getOptionKey().trim().toUpperCase(Locale.ROOT);
                if (key == null || !key.matches("^[A-F]$")) {
                    errors.add(new FieldErrorItem("options", "选项标识只能为 A～F"));
                } else if (!optionKeys.add(key)) {
                    errors.add(new FieldErrorItem("options", "选项标识不能重复：" + key));
                }
                String content = option.getContent() == null ? null : option.getContent().trim();
                if (!StringUtils.hasText(content)) {
                    errors.add(new FieldErrorItem("options", "选项文本不能为空"));
                } else {
                    options.add(new QuestionOptionVO(key, content, index));
                }
                index++;
            }
        } else if (!rawOptions.isEmpty()) {
            errors.add(new FieldErrorItem("options", isJudge ? "判断题不支持选项" : "简答题不支持选项"));
        }

        // ---- 正确选项 ----
        List<String> correctKeys = new ArrayList<>();
        for (String rawKey : rawCorrectKeys) {
            if (rawKey == null || rawKey.isBlank()) {
                errors.add(new FieldErrorItem("correctOptionKeys", "正确选项标识不能为空"));
                continue;
            }
            String key = rawKey.trim().toUpperCase(Locale.ROOT);
            if (correctKeys.contains(key)) {
                errors.add(new FieldErrorItem("correctOptionKeys", "正确选项标识不能重复：" + key));
            } else {
                correctKeys.add(key);
            }
        }
        if (isJudge) {
            if (correctKeys.size() != 1 || !("T".equals(correctKeys.get(0)) || "F".equals(correctKeys.get(0)))) {
                errors.add(new FieldErrorItem("correctOptionKeys", "判断题需选择 1 个正确答案（T 或 F）"));
            }
        } else if (isSingle) {
            if (correctKeys.size() != 1) {
                errors.add(new FieldErrorItem("correctOptionKeys", "单选题需选择 1 个正确选项"));
            } else if (optionKeys.contains(correctKeys.get(0))) {
                // 正确
            } else {
                errors.add(new FieldErrorItem("correctOptionKeys", "正确选项必须属于题目选项"));
            }
        } else if (isMulti) {
            if (correctKeys.size() < 2) {
                errors.add(new FieldErrorItem("correctOptionKeys", "多选题至少选择 2 个正确选项"));
            }
            for (String key : correctKeys) {
                if (!optionKeys.contains(key)) {
                    errors.add(new FieldErrorItem("correctOptionKeys", "正确选项必须属于题目选项：" + key));
                }
            }
        } else if (isShort) {
            if (!rawCorrectKeys.isEmpty()) {
                errors.add(new FieldErrorItem("correctOptionKeys", "简答题不支持正确选项标识"));
            }
        }

        // ---- 简答 / 客观互斥字段 ----
        if (isShort) {
            if (referenceAnswer == null) {
                errors.add(new FieldErrorItem("referenceAnswer", "请输入参考答案"));
            }
            if (scoringPoints == null) {
                errors.add(new FieldErrorItem("scoringPoints", "请输入评分要点"));
            }
        } else {
            if (referenceAnswer != null) {
                errors.add(new FieldErrorItem("referenceAnswer", "仅简答题可填写参考答案"));
            }
            if (scoringPoints != null) {
                errors.add(new FieldErrorItem("scoringPoints", "仅简答题可填写评分要点"));
            }
        }

        // ---- 配图 ----
        List<AssetEntry> assets = new ArrayList<>();
        QuestionAssetsRequest assetsRequest = request.getAssets();
        if (assetsRequest != null) {
            collectImages(errors, "assets.stem", assetsRequest.getStem(), FIELD_TYPE_STEM, null, assets);
            collectImages(errors, "assets.analysis", assetsRequest.getAnalysis(), FIELD_TYPE_ANALYSIS, null, assets);
            if (isShort) {
                collectImages(errors, "assets.reference", assetsRequest.getReference(), FIELD_TYPE_REFERENCE, null, assets);
                collectImages(errors, "assets.points", assetsRequest.getPoints(), FIELD_TYPE_POINTS, null, assets);
            } else {
                if (notEmpty(assetsRequest.getReference())) {
                    errors.add(new FieldErrorItem("assets.reference", "仅简答题可配置参考答案配图"));
                }
                if (notEmpty(assetsRequest.getPoints())) {
                    errors.add(new FieldErrorItem("assets.points", "仅简答题可配置评分要点配图"));
                }
            }
            Map<String, List<String>> optionAssets = assetsRequest.getOptions();
            if (optionAssets != null && !optionAssets.isEmpty()) {
                if (!hasOptions) {
                    errors.add(new FieldErrorItem("assets.options", "仅单选题、多选题可配置选项配图"));
                } else {
                    for (Map.Entry<String, List<String>> entry : optionAssets.entrySet()) {
                        String key = entry.getKey() == null ? "" : entry.getKey().trim().toUpperCase(Locale.ROOT);
                        if (!optionKeys.contains(key)) {
                            errors.add(new FieldErrorItem("assets.options", "配图对应的选项不存在：" + entry.getKey()));
                            continue;
                        }
                        collectImages(errors, "assets.options." + key, entry.getValue(), FIELD_TYPE_OPTION, key, assets);
                    }
                }
            }
        }

        if (!errors.isEmpty()) {
            throw BizException.validation(errors);
        }
        return new NormalizedQuestion(type, level, stem, analysis,
                isShort ? referenceAnswer : null,
                isShort ? scoringPoints : null,
                options, correctKeys, assets);
    }

    /** 同阶段内存在完整内容完全相同的题目时拒绝保存（编辑时排除自身） */
    private void ensureNotDuplicate(Long stageId, NormalizedQuestion normalized, Long excludeQuestionId) {
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Question> wrapper = Wrappers.<Question>query()
                .eq("stage_id", stageId)
                .eq("stem", normalized.stem());
        if (excludeQuestionId != null) {
            wrapper.ne("id", excludeQuestionId);
        }
        List<Question> candidates = questionMapper.selectList(wrapper);
        if (candidates.isEmpty()) {
            return;
        }
        List<Long> candidateIds = candidates.stream().map(Question::getId).toList();
        Map<Long, List<QuestionOption>> optionMap = questionOptionMapper.selectList(
                        Wrappers.<QuestionOption>query().in("question_id", candidateIds))
                .stream()
                .collect(Collectors.groupingBy(QuestionOption::getQuestionId));
        Map<Long, List<QuestionAnswerOption>> answerMap = questionAnswerOptionMapper.selectList(
                        Wrappers.<QuestionAnswerOption>query().in("question_id", candidateIds))
                .stream()
                .collect(Collectors.groupingBy(QuestionAnswerOption::getQuestionId));
        List<QuestionSignatures.OptionEntry> optionEntries = normalized.options().stream()
                .map(option -> new QuestionSignatures.OptionEntry(option.getOptionKey(), option.getContent()))
                .toList();
        String signature = QuestionSignatures.of(normalized.type(), normalized.level(), normalized.stem(),
                normalized.analysis(), normalized.referenceAnswer(), normalized.scoringPoints(),
                optionEntries, normalized.correctOptionKeys());
        for (Question candidate : candidates) {
            String candidateSignature = QuestionSignatures.fromEntities(candidate,
                    optionMap.getOrDefault(candidate.getId(), List.of()),
                    answerMap.getOrDefault(candidate.getId(), List.of()));
            if (signature.equals(candidateSignature)) {
                throw BizException.validation("stem", "已存在完全相同的题目");
            }
        }
    }

    private void collectImages(List<FieldErrorItem> errors, String field, List<String> urls,
                               String fieldType, String optionKey, List<AssetEntry> out) {
        if (urls == null || urls.isEmpty()) {
            return;
        }
        if (urls.size() > MAX_IMAGES_PER_FIELD) {
            errors.add(new FieldErrorItem(field, "图片数量不能超过 " + MAX_IMAGES_PER_FIELD + " 张"));
            return;
        }
        int sortOrder = 1;
        for (String url : urls) {
            String trimmed = url == null ? null : url.trim();
            if (!StringUtils.hasText(trimmed)) {
                errors.add(new FieldErrorItem(field, "图片地址不能为空"));
            } else if (trimmed.length() > MAX_IMAGE_URL_LENGTH) {
                errors.add(new FieldErrorItem(field, "图片地址长度不能超过 " + MAX_IMAGE_URL_LENGTH + " 个字符"));
            } else {
                out.add(new AssetEntry(fieldType, optionKey, trimmed, sortOrder));
            }
            sortOrder++;
        }
    }

    private boolean notEmpty(List<String> list) {
        return list != null && !list.isEmpty();
    }

    // ---------------- 读写辅助 ----------------

    private Question requireQuestion(Long questionId) {
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            throw new BizException(ErrorCode.QUESTION_NOT_FOUND);
        }
        return question;
    }

    private void insertChildren(Long questionId, NormalizedQuestion normalized) {
        for (QuestionOptionVO option : normalized.options()) {
            QuestionOption entity = new QuestionOption();
            entity.setQuestionId(questionId);
            entity.setOptionKey(option.getOptionKey());
            entity.setContent(option.getContent());
            entity.setSortOrder(option.getSortOrder());
            questionOptionMapper.insert(entity);
        }
        for (String key : normalized.correctOptionKeys()) {
            QuestionAnswerOption entity = new QuestionAnswerOption();
            entity.setQuestionId(questionId);
            entity.setOptionKey(key);
            questionAnswerOptionMapper.insert(entity);
        }
        for (AssetEntry entry : normalized.assets()) {
            QuestionAsset entity = new QuestionAsset();
            entity.setQuestionId(questionId);
            entity.setFieldType(entry.fieldType());
            entity.setOptionKey(entry.optionKey());
            entity.setImageUrl(entry.imageUrl());
            entity.setSortOrder(entry.sortOrder());
            questionAssetMapper.insert(entity);
        }
    }

    private void deleteChildren(Long questionId) {
        questionOptionMapper.delete(Wrappers.<QuestionOption>query().eq("question_id", questionId));
        questionAnswerOptionMapper.delete(Wrappers.<QuestionAnswerOption>query().eq("question_id", questionId));
        questionAssetMapper.delete(Wrappers.<QuestionAsset>query().eq("question_id", questionId));
    }

    private QuestionAdminDetailVO loadDetail(Question question) {
        Long questionId = question.getId();
        StageBriefVO stage = stageService.requireStageBrief(question.getStageId());

        List<QuestionOption> optionEntities = questionOptionMapper.selectList(Wrappers.<QuestionOption>query()
                .eq("question_id", questionId)
                .orderByAsc("sort_order")
                .orderByAsc("id"));
        List<QuestionOptionVO> options = optionEntities.stream()
                .map(option -> new QuestionOptionVO(option.getOptionKey(), option.getContent(), option.getSortOrder()))
                .toList();

        List<QuestionAnswerOption> answerEntities = questionAnswerOptionMapper.selectList(
                Wrappers.<QuestionAnswerOption>query().eq("question_id", questionId));
        List<String> correctOptionKeys = orderCorrectKeys(answerEntities, optionEntities);

        boolean isShort = QuestionType.SHORT.getCode().equals(question.getType());
        QuestionAdminDetailVO vo = new QuestionAdminDetailVO();
        vo.setId(questionId);
        vo.setStageId(question.getStageId());
        vo.setStageName(stage.name());
        vo.setSubjectId(stage.subjectId());
        vo.setSubjectName(stage.subjectName());
        vo.setType(question.getType());
        vo.setLevel(question.getLevel());
        vo.setStem(question.getStem());
        vo.setAnalysis(question.getAnalysis());
        vo.setReferenceAnswer(isShort ? question.getReferenceAnswer() : null);
        vo.setScoringPoints(isShort ? question.getScoringPoints() : null);
        vo.setAssets(loadAssets(questionId));
        vo.setOptions(options);
        vo.setCorrectOptionKeys(correctOptionKeys);
        vo.setSortOrder(question.getSortOrder());
        vo.setCreatedAt(question.getCreatedAt());
        vo.setUpdatedAt(question.getUpdatedAt());
        return vo;
    }

    private List<String> orderCorrectKeys(List<QuestionAnswerOption> answerEntities, List<QuestionOption> optionEntities) {
        Set<String> remaining = answerEntities.stream()
                .map(QuestionAnswerOption::getOptionKey)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<String> ordered = new ArrayList<>();
        for (QuestionOption option : optionEntities) {
            if (remaining.remove(option.getOptionKey())) {
                ordered.add(option.getOptionKey());
            }
        }
        new ArrayList<>(remaining).stream().sorted().forEach(ordered::add);
        return ordered;
    }

    private QuestionAssetsVO loadAssets(Long questionId) {
        List<QuestionAsset> assetEntities = questionAssetMapper.selectList(Wrappers.<QuestionAsset>query()
                .eq("question_id", questionId)
                .orderByAsc("sort_order")
                .orderByAsc("id"));
        QuestionAssetsVO vo = new QuestionAssetsVO();
        for (QuestionAsset asset : assetEntities) {
            String fieldType = asset.getFieldType();
            if (FIELD_TYPE_STEM.equals(fieldType)) {
                vo.getStem().add(asset.getImageUrl());
            } else if (FIELD_TYPE_ANALYSIS.equals(fieldType)) {
                vo.getAnalysis().add(asset.getImageUrl());
            } else if (FIELD_TYPE_REFERENCE.equals(fieldType)) {
                vo.getReference().add(asset.getImageUrl());
            } else if (FIELD_TYPE_POINTS.equals(fieldType)) {
                vo.getPoints().add(asset.getImageUrl());
            } else if (FIELD_TYPE_OPTION.equals(fieldType) && asset.getOptionKey() != null) {
                vo.getOptions().computeIfAbsent(asset.getOptionKey(), key -> new ArrayList<>())
                        .add(asset.getImageUrl());
            }
        }
        return vo;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String target(String stem) {
        return "题目「" + stem + "」";
    }

    // ---------------- 内部结构 ----------------

    private record AssetEntry(String fieldType, String optionKey, String imageUrl, int sortOrder) {
    }

    private record NormalizedQuestion(
            String type,
            String level,
            String stem,
            String analysis,
            String referenceAnswer,
            String scoringPoints,
            List<QuestionOptionVO> options,
            List<String> correctOptionKeys,
            List<AssetEntry> assets) {
    }
}
