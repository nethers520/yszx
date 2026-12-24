package com.yunshu.zhixue.modules.questionbank.service;

import com.yunshu.zhixue.common.enums.ContentStatus;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.modules.content.service.SubjectService;
import com.yunshu.zhixue.modules.content.vo.SubjectBriefVO;
import com.yunshu.zhixue.modules.questionbank.entity.InterviewQuestion;
import com.yunshu.zhixue.modules.questionbank.mapper.InterviewQuestionMapper;
import com.yunshu.zhixue.modules.questionbank.vo.InterviewQuestionImportFailureVO;
import com.yunshu.zhixue.modules.questionbank.vo.InterviewQuestionImportResultVO;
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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * A70 面试题库批量导入：解析 Excel（.xlsx / .xls），逐行校验并导入。
 *
 * <p>表头列：所属学科、题干、难度、主题、标签、参考答案；难度 / 主题 / 标签列忽略。
 * 参考答案同时写入参考答案要点与评分要点；成功行默认下架，不写配图；
 * 同属学科下题干、参考答案要点、评分要点完全一致的面试题视为重复并跳过。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewQuestionImportService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final int MAX_DATA_ROWS = 1000;
    private static final int MAX_CONTENT_LENGTH = 5000;
    private static final int MAX_POINTS_LENGTH = 10000;

    private final InterviewQuestionMapper interviewQuestionMapper;
    private final SubjectService subjectService;
    private final AdminOperationLogger adminOperationLogger;

    /** 单行校验失败（仅用于在逐行解析中携带失败原因） */
    private static final class RowInvalidException extends RuntimeException {
        private RowInvalidException(String message) {
            super(message);
        }
    }

    /** A70 批量导入面试题 */
    @Transactional
    public InterviewQuestionImportResultVO importExcel(MultipartFile file, Long operatorId, String clientIp) {
        validateFile(file);
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!filename.endsWith(".xlsx") && !filename.endsWith(".xls")) {
            throw BizException.validation("file", "仅支持 .xlsx 或 .xls 格式的 Excel 文件");
        }

        Map<String, Long> subjectIdByName = new HashMap<>();
        for (SubjectBriefVO subject : subjectService.listAllBriefs()) {
            subjectIdByName.put(subject.name().trim(), subject.id());
        }
        Set<String> existingSignatures = loadExistingSignatures();

        List<InterviewQuestionImportFailureVO> failures = new ArrayList<>();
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
                throw BizException.validation("file", "单次最多导入 " + MAX_DATA_ROWS + " 道面试题，请拆分文件后重试");
            }

            for (int rowIndex = 1; rowIndex <= lastRowNum; rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null) {
                    continue;
                }
                String subjectName = cellText(row, headerColumns.get("subject"), formatter, evaluator).trim();
                String content = cellText(row, headerColumns.get("content"), formatter, evaluator).trim();
                String reference = cellText(row, headerColumns.get("reference"), formatter, evaluator).trim();
                String levelText = cellText(row, headerColumns.get("level"), formatter, evaluator);
                String topicText = cellText(row, headerColumns.get("topic"), formatter, evaluator);
                String tagsText = cellText(row, headerColumns.get("tags"), formatter, evaluator);
                if (!StringUtils.hasText(subjectName) && !StringUtils.hasText(content)
                        && !StringUtils.hasText(reference) && !StringUtils.hasText(levelText)
                        && !StringUtils.hasText(topicText) && !StringUtils.hasText(tagsText)) {
                    continue;
                }
                totalCount++;
                try {
                    if (!StringUtils.hasText(subjectName)) {
                        throw new RowInvalidException("所属学科不能为空");
                    }
                    Long subjectId = subjectIdByName.get(subjectName);
                    if (subjectId == null) {
                        throw new RowInvalidException("学科不存在：" + subjectName);
                    }
                    if (!StringUtils.hasText(content)) {
                        throw new RowInvalidException("题干不能为空");
                    }
                    if (content.length() > MAX_CONTENT_LENGTH) {
                        throw new RowInvalidException("题干长度不能超过 5000 个字符");
                    }
                    if (!StringUtils.hasText(reference)) {
                        throw new RowInvalidException("参考答案不能为空");
                    }
                    if (reference.length() > MAX_POINTS_LENGTH) {
                        throw new RowInvalidException("参考答案长度不能超过 10000 个字符");
                    }
                    // 参考答案同时作为参考答案要点与评分要点
                    String referencePoints = reference;
                    String scoringPoints = reference;
                    String signature = InterviewQuestionSignatures.of(subjectId, content, referencePoints, scoringPoints);
                    if (existingSignatures.contains(signature)) {
                        throw new RowInvalidException("重复面试题：与已有题目或本批数据完全一致");
                    }

                    InterviewQuestion question = new InterviewQuestion();
                    question.setSubjectId(subjectId);
                    question.setContent(content);
                    question.setReferencePoints(referencePoints);
                    question.setScoringPoints(scoringPoints);
                    question.setStatus(ContentStatus.ON.getCode());
                    interviewQuestionMapper.insert(question);
                    existingSignatures.add(signature);
                    successCount++;
                } catch (RowInvalidException ex) {
                    failures.add(new InterviewQuestionImportFailureVO(rowIndex + 1, contentSummary(content), ex.getMessage()));
                } catch (BizException ex) {
                    failures.add(new InterviewQuestionImportFailureVO(rowIndex + 1, contentSummary(content), ex.getMessage()));
                }
            }
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Excel 文件解析失败", ex);
            throw BizException.validation("file", "Excel 文件解析失败，请确认文件未损坏且格式正确");
        }

        if (totalCount == 0) {
            throw BizException.validation("file", "Excel 文件中没有可导入的面试题数据");
        }
        int failCount = failures.size();
        InterviewQuestionImportResultVO result =
                new InterviewQuestionImportResultVO(totalCount, successCount, failCount, failures);
        adminOperationLogger.record(operatorId, OperationModule.INTERVIEW_Q, OperationAction.IMPORT,
                "批量导入面试题（成功 " + successCount + " 条，失败 " + failCount + " 条）", clientIp);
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

    /** 加载库中全部面试题的完整内容签名，用于导入重复校验 */
    private Set<String> loadExistingSignatures() {
        Set<String> signatures = new HashSet<>();
        for (InterviewQuestion question : interviewQuestionMapper.selectList(null)) {
            signatures.add(InterviewQuestionSignatures.fromEntity(question));
        }
        return signatures;
    }

    /** 解析表头列索引（按列名匹配，去除空白，忽略大小写） */
    private Map<String, Integer> resolveHeader(Row headerRow, DataFormatter formatter, FormulaEvaluator evaluator) {
        Map<String, Integer> columns = new HashMap<>();
        if (headerRow == null) {
            throw BizException.validation("file", "Excel 缺少表头行");
        }
        for (int cellIndex = 0; cellIndex < headerRow.getLastCellNum(); cellIndex++) {
            String header = normalizeHeader(cellText(headerRow, cellIndex, formatter, evaluator));
            switch (header) {
                case "所属学科" -> columns.putIfAbsent("subject", cellIndex);
                case "题干" -> columns.putIfAbsent("content", cellIndex);
                case "难度" -> columns.putIfAbsent("level", cellIndex);
                case "主题" -> columns.putIfAbsent("topic", cellIndex);
                case "标签" -> columns.putIfAbsent("tags", cellIndex);
                case "参考答案" -> columns.putIfAbsent("reference", cellIndex);
                default -> {
                }
            }
        }
        List<String> missing = new ArrayList<>();
        if (!columns.containsKey("subject")) {
            missing.add("所属学科");
        }
        if (!columns.containsKey("content")) {
            missing.add("题干");
        }
        if (!columns.containsKey("reference")) {
            missing.add("参考答案");
        }
        if (!missing.isEmpty()) {
            throw BizException.validation("file", "Excel 缺少必需列：" + String.join("、", missing));
        }
        for (String key : List.of("level", "topic", "tags")) {
            columns.putIfAbsent(key, -1);
        }
        return columns;
    }

    private String normalizeHeader(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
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

    private String contentSummary(String content) {
        if (content == null) {
            return "";
        }
        return content.length() <= 60 ? content : content.substring(0, 60) + "…";
    }
}
