package com.yunshu.zhixue.modules.questionbank.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yunshu.zhixue.common.enums.ContentStatus;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.modules.content.service.StageService;
import com.yunshu.zhixue.modules.content.service.SubjectService;
import com.yunshu.zhixue.modules.content.vo.StageBriefVO;
import com.yunshu.zhixue.modules.content.vo.SubjectBriefVO;
import com.yunshu.zhixue.modules.questionbank.entity.Question;
import com.yunshu.zhixue.modules.questionbank.entity.QuestionAnswerOption;
import com.yunshu.zhixue.modules.questionbank.entity.QuestionOption;
import com.yunshu.zhixue.modules.questionbank.mapper.QuestionAnswerOptionMapper;
import com.yunshu.zhixue.modules.questionbank.mapper.QuestionMapper;
import com.yunshu.zhixue.modules.questionbank.mapper.QuestionOptionMapper;
import com.yunshu.zhixue.modules.questionbank.vo.QuestionImportFailureVO;
import com.yunshu.zhixue.modules.questionbank.vo.QuestionImportResultVO;
import com.yunshu.zhixue.modules.system.service.AdminOperationLogger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * A69 刷题题库批量导入：解析 Excel（.xlsx / .xls），逐行校验并导入。
 *
 * <p>表头列：题干、学科、阶段、题型、难度、选项A～选项F、正确答案、解析（标签列忽略）。
 * 难度映射：简单→基础（basic），中等 / 困难→进阶（advanced）；简答题参考答案取「正确答案」列，
 * 评分要点与参考答案相同；成功行默认下架，阶段内排序号从现有最大值 + 1 递增。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionImportService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final int MAX_DATA_ROWS = 1000;
    private static final int MAX_SORT_ORDER = 999;
    private static final int MAX_STEM_LENGTH = 10000;
    private static final int MAX_OPTION_LENGTH = 500;
    private static final int MIN_OPTION_COUNT = 2;
    private static final int MAX_OPTION_COUNT = 6;
    private static final String[] OPTION_KEYS = {"A", "B", "C", "D", "E", "F"};

    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper questionOptionMapper;
    private final QuestionAnswerOptionMapper questionAnswerOptionMapper;
    private final SubjectService subjectService;
    private final StageService stageService;
    private final AdminOperationLogger adminOperationLogger;

    /** 单行校验失败（仅用于在逐行解析中携带失败原因） */
    private static final class RowInvalidException extends RuntimeException {
        private RowInvalidException(String message) {
            super(message);
        }
    }

    /** A69 批量导入刷题题目（成功行直接可用） */
    @Transactional
    public QuestionImportResultVO importExcel(MultipartFile file, Long operatorId, String clientIp) {
        validateFile(file);
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!filename.endsWith(".xlsx") && !filename.endsWith(".xls")) {
            throw BizException.validation("file", "仅支持 .xlsx 或 .xls 格式的 Excel 文件");
        }

        Map<String, Long> subjectIdByName = new HashMap<>();
        for (SubjectBriefVO subject : subjectService.listAllBriefs()) {
            subjectIdByName.put(subject.name().trim(), subject.id());
        }
        Map<String, Long> stageIdBySubjectAndName = new HashMap<>();
        Set<String> allStageNames = new HashSet<>();
        for (StageBriefVO stage : stageService.listAllBriefs()) {
            String subjectName = stage.subjectName() == null ? "" : stage.subjectName().trim();
            String stageName = stage.name().trim();
            stageIdBySubjectAndName.put(subjectName + "\u0000" + stageName, stage.id());
            allStageNames.add(stageName);
        }
        Map<Long, Integer> maxSortByStage = loadMaxSortByStage();
        Set<String> existingSignatures = loadExistingSignatures();

        List<QuestionImportFailureVO> failures = new ArrayList<>();
        int totalCount = 0;
        int successCount = 0;

        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null || sheet.getPhysicalNumberOfRows() == 0) {
                throw BizException.validation("file", "Excel 文件为空，未找到表头");
            }
            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
            Map<String, Integer> headerColumns = resolveHeader(sheet.getRow(0), formatter, evaluator);

            int lastRowNum = sheet.getLastRowNum();
            if (lastRowNum > MAX_DATA_ROWS) {
                throw BizException.validation("file", "单次最多导入 " + MAX_DATA_ROWS + " 道题目，请拆分文件后重试");
            }

            for (int rowIndex = 1; rowIndex <= lastRowNum; rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null) {
                    continue;
                }
                String stem = cellText(row, headerColumns.get("stem"), formatter, evaluator).trim();
                String subjectName = cellText(row, headerColumns.get("subject"), formatter, evaluator).trim();
                String stageName = cellText(row, headerColumns.get("stage"), formatter, evaluator).trim();
                String typeText = cellText(row, headerColumns.get("type"), formatter, evaluator).trim();
                String levelText = cellText(row, headerColumns.get("level"), formatter, evaluator).trim();
                String[] optionTexts = new String[MAX_OPTION_COUNT];
                boolean hasAnyOptionText = false;
                for (int i = 0; i < MAX_OPTION_COUNT; i++) {
                    String text = cellText(row, headerColumns.get("option" + OPTION_KEYS[i]), formatter, evaluator).trim();
                    optionTexts[i] = text;
                    if (StringUtils.hasText(text)) {
                        hasAnyOptionText = true;
                    }
                }
                String answerText = cellText(row, headerColumns.get("answer"), formatter, evaluator).trim();
                String analysis = cellText(row, headerColumns.get("analysis"), formatter, evaluator).trim();
                if (!StringUtils.hasText(stem) && !StringUtils.hasText(subjectName) && !StringUtils.hasText(stageName)
                        && !StringUtils.hasText(typeText) && !StringUtils.hasText(levelText) && !hasAnyOptionText
                        && !StringUtils.hasText(answerText) && !StringUtils.hasText(analysis)) {
                    continue;
                }
                totalCount++;
                try {
                    String type = resolveType(typeText);
                    String level = resolveLevel(levelText);
                    if (!StringUtils.hasText(stem)) {
                        throw new RowInvalidException("题干不能为空");
                    }
                    if (stem.length() > MAX_STEM_LENGTH) {
                        throw new RowInvalidException("题干长度不能超过 10000 个字符");
                    }
                    if (!StringUtils.hasText(analysis)) {
                        throw new RowInvalidException("解析不能为空");
                    }
                    if (analysis.length() > MAX_STEM_LENGTH) {
                        throw new RowInvalidException("解析长度不能超过 10000 个字符");
                    }
                    Long stageId = resolveStageId(subjectName, stageName, subjectIdByName,
                            stageIdBySubjectAndName, allStageNames);

                    List<OptionEntry> options = new ArrayList<>();
                    List<String> correctKeys = new ArrayList<>();
                    String referenceAnswer = null;
                    String scoringPoints = null;

                    if ("single".equals(type) || "multi".equals(type)) {
                        options = resolveOptions(optionTexts);
                        correctKeys = resolveChoiceKeys(answerText, options, "single".equals(type));
                    } else if ("judge".equals(type)) {
                        correctKeys = List.of(resolveJudgeKey(answerText));
                    } else {
                        referenceAnswer = answerText;
                        if (!StringUtils.hasText(referenceAnswer)) {
                            throw new RowInvalidException("简答题正确答案（参考答案）不能为空");
                        }
                        if (referenceAnswer.length() > MAX_STEM_LENGTH) {
                            throw new RowInvalidException("参考答案长度不能超过 10000 个字符");
                        }
                        // 简答题评分要点与参考答案相同
                        scoringPoints = referenceAnswer;
                    }

                    List<QuestionSignatures.OptionEntry> signatureOptions = options.stream()
                            .map(option -> new QuestionSignatures.OptionEntry(option.key(), option.content()))
                            .toList();
                    String signature = QuestionSignatures.of(type, level, stem, analysis,
                            referenceAnswer, scoringPoints, signatureOptions, correctKeys);
                    if (existingSignatures.contains(signature)) {
                        throw new RowInvalidException("重复题目：与已有题目或本批数据完全一致");
                    }

                    int sortOrder = nextSortOrder(maxSortByStage, stageId);
                    Question question = new Question();
                    question.setStageId(stageId);
                    question.setType(type);
                    question.setLevel(level);
                    question.setStem(stem);
                    question.setAnalysis(analysis);
                    question.setReferenceAnswer(referenceAnswer);
                    question.setScoringPoints(scoringPoints);
                    question.setSortOrder(sortOrder);
                    question.setStatus(ContentStatus.ON.getCode());
                    questionMapper.insert(question);
                    insertOptions(question.getId(), options, correctKeys);
                    existingSignatures.add(signature);
                    successCount++;
                } catch (RowInvalidException ex) {
                    failures.add(new QuestionImportFailureVO(rowIndex + 1, stemSummary(stem), ex.getMessage()));
                } catch (BizException ex) {
                    failures.add(new QuestionImportFailureVO(rowIndex + 1, stemSummary(stem), ex.getMessage()));
                }
            }
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Excel 文件解析失败", ex);
            throw BizException.validation("file", "Excel 文件解析失败，请确认文件未损坏且格式正确");
        }

        if (totalCount == 0) {
            throw BizException.validation("file", "Excel 文件中没有可导入的题目数据");
        }
        int failCount = failures.size();
        QuestionImportResultVO result = new QuestionImportResultVO(totalCount, successCount, failCount, failures);
        adminOperationLogger.record(operatorId, OperationModule.QUESTION, OperationAction.IMPORT,
                "批量导入题目（成功 " + successCount + " 条，失败 " + failCount + " 条）", clientIp);
        return result;
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BizException.validation("file", "请选择要导入的 Excel 文件");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw BizException.validation("file", "文件大小不能超过 10MB");
        }
    }

    /** 加载库中全部题目的完整内容签名，用于导入重复校验 */
    private Set<String> loadExistingSignatures() {
        Set<String> signatures = new HashSet<>();
        List<Question> questions = questionMapper.selectList(null);
        if (questions.isEmpty()) {
            return signatures;
        }
        Map<Long, List<QuestionOption>> optionMap = new HashMap<>();
        for (QuestionOption option : questionOptionMapper.selectList(null)) {
            optionMap.computeIfAbsent(option.getQuestionId(), key -> new ArrayList<>()).add(option);
        }
        Map<Long, List<QuestionAnswerOption>> answerMap = new HashMap<>();
        for (QuestionAnswerOption answer : questionAnswerOptionMapper.selectList(null)) {
            answerMap.computeIfAbsent(answer.getQuestionId(), key -> new ArrayList<>()).add(answer);
        }
        for (Question question : questions) {
            signatures.add(QuestionSignatures.fromEntities(question,
                    optionMap.getOrDefault(question.getId(), List.of()),
                    answerMap.getOrDefault(question.getId(), List.of())));
        }
        return signatures;
    }

    /** 查询各阶段当前题目最大排序号 */
    private Map<Long, Integer> loadMaxSortByStage() {
        Map<Long, Integer> map = new HashMap<>();
        List<Map<String, Object>> rows = questionMapper.selectMaps(Wrappers.<Question>query()
                .select("stage_id", "MAX(sort_order) AS max_sort")
                .groupBy("stage_id"));
        for (Map<String, Object> row : rows) {
            Object stageIdValue = null;
            Object maxSortValue = null;
            for (Map.Entry<String, Object> entry : row.entrySet()) {
                String key = entry.getKey().toLowerCase(Locale.ROOT);
                if ("stage_id".equals(key)) {
                    stageIdValue = entry.getValue();
                } else if ("max_sort".equals(key)) {
                    maxSortValue = entry.getValue();
                }
            }
            if (stageIdValue instanceof Number stageIdNumber && maxSortValue instanceof Number maxSortNumber) {
                map.put(stageIdNumber.longValue(), maxSortNumber.intValue());
            }
        }
        return map;
    }

    private int nextSortOrder(Map<Long, Integer> maxSortByStage, Long stageId) {
        int current = maxSortByStage.getOrDefault(stageId, 0);
        int next = Math.min(current + 1, MAX_SORT_ORDER);
        maxSortByStage.put(stageId, next);
        return next;
    }

    /** 解析表头列索引（按列名匹配，去除空白并统一括号，忽略大小写） */
    private Map<String, Integer> resolveHeader(Row headerRow, DataFormatter formatter, FormulaEvaluator evaluator) {
        Map<String, Integer> columns = new HashMap<>();
        if (headerRow == null) {
            throw BizException.validation("file", "Excel 缺少表头行");
        }
        for (int cellIndex = 0; cellIndex < headerRow.getLastCellNum(); cellIndex++) {
            String header = normalizeHeader(cellText(headerRow, cellIndex, formatter, evaluator));
            switch (header) {
                case "题干" -> columns.putIfAbsent("stem", cellIndex);
                case "学科" -> columns.putIfAbsent("subject", cellIndex);
                case "阶段" -> columns.putIfAbsent("stage", cellIndex);
                case "题型" -> columns.putIfAbsent("type", cellIndex);
                case "难度" -> columns.putIfAbsent("level", cellIndex);
                case "选项a" -> columns.putIfAbsent("optionA", cellIndex);
                case "选项b" -> columns.putIfAbsent("optionB", cellIndex);
                case "选项c" -> columns.putIfAbsent("optionC", cellIndex);
                case "选项d" -> columns.putIfAbsent("optionD", cellIndex);
                case "选项e" -> columns.putIfAbsent("optionE", cellIndex);
                case "选项f" -> columns.putIfAbsent("optionF", cellIndex);
                case "正确答案" -> columns.putIfAbsent("answer", cellIndex);
                case "解析" -> columns.putIfAbsent("analysis", cellIndex);
                default -> {
                }
            }
        }
        List<String> missing = new ArrayList<>();
        if (!columns.containsKey("stem")) {
            missing.add("题干");
        }
        if (!columns.containsKey("subject")) {
            missing.add("学科");
        }
        if (!columns.containsKey("stage")) {
            missing.add("阶段");
        }
        if (!columns.containsKey("type")) {
            missing.add("题型");
        }
        if (!columns.containsKey("level")) {
            missing.add("难度");
        }
        if (!columns.containsKey("answer")) {
            missing.add("正确答案");
        }
        if (!columns.containsKey("analysis")) {
            missing.add("解析");
        }
        if (!missing.isEmpty()) {
            throw BizException.validation("file", "Excel 缺少必需列：" + String.join("、", missing));
        }
        for (String key : List.of("optionA", "optionB", "optionC", "optionD", "optionE", "optionF")) {
            columns.putIfAbsent(key, -1);
        }
        return columns;
    }

    private String normalizeHeader(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replaceAll("\\s+", "")
                .replace('（', '(')
                .replace('）', ')')
                .toLowerCase(Locale.ROOT);
    }

    private String cellText(Row row, Integer cellIndex, DataFormatter formatter, FormulaEvaluator evaluator) {
        if (cellIndex == null || cellIndex < 0) {
            return "";
        }
        Cell cell = row.getCell(cellIndex);
        if (cell == null) {
            return "";
        }
        try {
            return formatter.formatCellValue(cell, evaluator);
        } catch (Exception ex) {
            // 单元格被误存为无效公式（如文本以 = 开头）时回退为原始文本，避免整批导入回滚
            log.warn("Excel 单元格解析失败，已回退为原始文本: {}", ex.getMessage());
            try {
                return formatter.formatCellValue(cell);
            } catch (Exception fallbackEx) {
                return "";
            }
        }
    }

    private String resolveType(String raw) {
        String text = raw == null ? "" : raw.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
        return switch (text) {
            case "判断", "判断题", "judge" -> "judge";
            case "单选", "单选题", "single" -> "single";
            case "多选", "多选题", "multi" -> "multi";
            case "简答", "简答题", "short" -> "short";
            default -> throw new RowInvalidException("无法识别的题型：" + raw + "（支持 单选/多选/判断/简答）");
        };
    }

    /** 难度映射：简单→基础；中等 / 困难→进阶 */
    private String resolveLevel(String raw) {
        String text = raw == null ? "" : raw.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
        return switch (text) {
            case "简单", "基础", "basic" -> "basic";
            case "中等", "困难", "进阶", "advanced" -> "advanced";
            default -> throw new RowInvalidException("无法识别的难度：" + raw + "（支持 简单/中等/困难）");
        };
    }

    private Long resolveStageId(String subjectName, String stageName, Map<String, Long> subjectIdByName,
                                Map<String, Long> stageIdBySubjectAndName, Set<String> allStageNames) {
        if (!StringUtils.hasText(subjectName)) {
            throw new RowInvalidException("学科不能为空");
        }
        if (!StringUtils.hasText(stageName)) {
            throw new RowInvalidException("阶段不能为空");
        }
        Long subjectId = subjectIdByName.get(subjectName);
        if (subjectId == null) {
            throw new RowInvalidException("学科不存在：" + subjectName);
        }
        Long stageId = stageIdBySubjectAndName.get(subjectName + "\u0000" + stageName);
        if (stageId == null) {
            if (allStageNames.contains(stageName)) {
                throw new RowInvalidException("阶段「" + stageName + "」不属于学科「" + subjectName + "」");
            }
            throw new RowInvalidException("阶段不存在：" + stageName);
        }
        return stageId;
    }

    /** 解析单选 / 多选选项（从 A 开始连续填写，2～6 个） */
    private List<OptionEntry> resolveOptions(String[] optionTexts) {
        int lastNonEmpty = -1;
        for (int i = 0; i < optionTexts.length; i++) {
            if (StringUtils.hasText(optionTexts[i])) {
                lastNonEmpty = i;
            }
        }
        if (lastNonEmpty < 0) {
            throw new RowInvalidException("选项不能为空");
        }
        for (int i = 0; i <= lastNonEmpty; i++) {
            if (!StringUtils.hasText(optionTexts[i])) {
                throw new RowInvalidException("选项需从 A 开始连续填写，不允许跳空");
            }
        }
        int count = lastNonEmpty + 1;
        if (count < MIN_OPTION_COUNT || count > MAX_OPTION_COUNT) {
            throw new RowInvalidException("选项数量需为 2～6 个");
        }
        List<OptionEntry> options = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String content = optionTexts[i];
            if (content.length() > MAX_OPTION_LENGTH) {
                throw new RowInvalidException("选项" + OPTION_KEYS[i] + "长度不能超过 500 个字符");
            }
            options.add(new OptionEntry(OPTION_KEYS[i], content));
        }
        return options;
    }

    /** 解析单选题 / 多选题正确答案（支持 A,B,C / A、B / ABC / A B C 等写法） */
    private List<String> resolveChoiceKeys(String answerText, List<OptionEntry> options, boolean single) {
        if (!StringUtils.hasText(answerText)) {
            throw new RowInvalidException("正确答案不能为空");
        }
        String normalized = answerText.replaceAll("[，、；;/|]+", ",").replaceAll("\\s+", ",")
                .replaceAll(",+", ",").replaceAll("^,|,$", "");
        List<String> rawParts = new ArrayList<>();
        for (String part : normalized.split(",")) {
            if (!part.isEmpty()) {
                rawParts.add(part);
            }
        }
        List<String> tokens = new ArrayList<>();
        if (rawParts.size() == 1 && rawParts.get(0).matches("(?i)^[A-F]{2,6}$")) {
            for (char c : rawParts.get(0).toUpperCase(Locale.ROOT).toCharArray()) {
                tokens.add(String.valueOf(c));
            }
        } else {
            tokens.addAll(rawParts);
        }
        Set<String> optionKeys = new LinkedHashSet<>();
        for (OptionEntry option : options) {
            optionKeys.add(option.key());
        }
        List<String> correctKeys = new ArrayList<>();
        for (String token : tokens) {
            String key = token.trim().toUpperCase(Locale.ROOT);
            if (!key.matches("^[A-F]$")) {
                throw new RowInvalidException("正确答案格式不正确：" + answerText + "（应为 A～F 的选项标识）");
            }
            if (correctKeys.contains(key)) {
                throw new RowInvalidException("正确答案选项不能重复：" + key);
            }
            if (!optionKeys.contains(key)) {
                throw new RowInvalidException("正确选项必须属于题目选项：" + key);
            }
            correctKeys.add(key);
        }
        if (correctKeys.isEmpty()) {
            throw new RowInvalidException("正确答案不能为空");
        }
        if (single && correctKeys.size() != 1) {
            throw new RowInvalidException("单选题正确答案只能有 1 个选项");
        }
        if (!single && correctKeys.size() < 2) {
            throw new RowInvalidException("多选题正确答案至少需要 2 个选项");
        }
        return correctKeys;
    }

    /** 判断题答案：正确/对/T/√ → T，错误/错/F/× → F */
    private String resolveJudgeKey(String answerText) {
        if (!StringUtils.hasText(answerText)) {
            throw new RowInvalidException("正确答案不能为空");
        }
        String text = answerText.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
        return switch (text) {
            case "正确", "对", "true", "t", "√", "a", "1" -> "T";
            case "错误", "错", "false", "f", "×", "b", "0" -> "F";
            default -> throw new RowInvalidException("判断题正确答案仅支持 正确 / 错误（或 T / F）");
        };
    }

    private void insertOptions(Long questionId, List<OptionEntry> options, List<String> correctKeys) {
        int sortOrder = 1;
        for (OptionEntry option : options) {
            QuestionOption entity = new QuestionOption();
            entity.setQuestionId(questionId);
            entity.setOptionKey(option.key());
            entity.setContent(option.content());
            entity.setSortOrder(sortOrder++);
            questionOptionMapper.insert(entity);
        }
        for (String key : correctKeys) {
            QuestionAnswerOption entity = new QuestionAnswerOption();
            entity.setQuestionId(questionId);
            entity.setOptionKey(key);
            questionAnswerOptionMapper.insert(entity);
        }
    }

    private String stemSummary(String stem) {
        if (stem == null) {
            return "";
        }
        return stem.length() <= 60 ? stem : stem.substring(0, 60) + "…";
    }

    private record OptionEntry(String key, String content) {
    }
}
