package com.yunshu.zhixue.modules.content.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yunshu.zhixue.common.enums.ContentStatus;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.modules.content.entity.Course;
import com.yunshu.zhixue.modules.content.entity.CourseSubject;
import com.yunshu.zhixue.modules.content.entity.Subject;
import com.yunshu.zhixue.modules.content.mapper.CourseMapper;
import com.yunshu.zhixue.modules.content.mapper.CourseSubjectMapper;
import com.yunshu.zhixue.modules.content.mapper.SubjectMapper;
import com.yunshu.zhixue.modules.content.vo.CourseImportFailureVO;
import com.yunshu.zhixue.modules.content.vo.CourseImportResultVO;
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
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A68 B 站课程库批量导入：解析 Excel（.xlsx / .xls），逐行校验并导入。
 *
 * <p>表头列：课程名称、所属学科（支持多学科分隔）、来源（仅 B 站）、时长（分钟）、BV号、封面、播放链接。
 * 成功行以「下架」状态入库并合并同一行的重复学科；失败行跳过并记录行号与原因。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CourseImportService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final int MAX_DATA_ROWS = 1000;
    private static final int MAX_SORT_ORDER = 999;
    private static final Pattern SUBJECT_SEPARATOR = Pattern.compile("[,，、;；]");
    private static final int COL_NAME = 0;
    private static final int COL_SUBJECTS = 1;
    private static final int COL_SOURCE = 2;
    private static final int COL_DURATION = 3;
    private static final int COL_BV = 4;
    private static final int COL_COVER = 5;
    private static final int COL_LINK = 6;

    private final CourseMapper courseMapper;
    private final CourseSubjectMapper courseSubjectMapper;
    private final SubjectMapper subjectMapper;
    private final AdminOperationLogger adminOperationLogger;

    /** 单行校验失败（仅用于在逐行解析中携带失败原因） */
    private static final class RowInvalidException extends RuntimeException {
        private RowInvalidException(String message) {
            super(message);
        }
    }

    /** A68 批量导入课程 */
    @Transactional
    public CourseImportResultVO importExcel(MultipartFile file, Long operatorId, String clientIp) {
        validateFile(file);
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!filename.endsWith(".xlsx") && !filename.endsWith(".xls")) {
            throw BizException.validation("file", "仅支持 .xlsx 或 .xls 格式的 Excel 文件");
        }

        Map<String, Long> subjectIdByName = loadSubjectIdMap();
        Set<String> knownBvIds = loadExistingBvIds();
        int sortOrder = nextSortOrder(courseMapper.selectMaxSortOrder());

        List<CourseImportFailureVO> failures = new ArrayList<>();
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
                throw BizException.validation("file", "单次最多导入 " + MAX_DATA_ROWS + " 条课程，请拆分文件后重试");
            }

            for (int rowIndex = 1; rowIndex <= lastRowNum; rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null) {
                    continue;
                }
                String courseName = cellText(row, headerColumns.get("name"), formatter, evaluator).trim();
                String subjectsText = cellText(row, headerColumns.get("subjects"), formatter, evaluator).trim();
                String source = cellText(row, headerColumns.get("source"), formatter, evaluator).trim();
                String durationText = cellText(row, headerColumns.get("duration"), formatter, evaluator).trim();
                String bvText = cellText(row, headerColumns.get("bv"), formatter, evaluator).trim();
                String cover = cellText(row, headerColumns.get("cover"), formatter, evaluator).trim();
                String linkText = cellText(row, headerColumns.get("link"), formatter, evaluator).trim();
                if (!StringUtils.hasText(courseName) && !StringUtils.hasText(subjectsText)
                        && !StringUtils.hasText(source) && !StringUtils.hasText(durationText)
                        && !StringUtils.hasText(bvText) && !StringUtils.hasText(cover)
                        && !StringUtils.hasText(linkText)) {
                    continue;
                }
                totalCount++;
                try {
                    List<Long> subjectIds = resolveSubjectIds(subjectsText, subjectIdByName);
                    validateSource(source);
                    String bvId = resolveBvId(bvText, linkText);
                    if (!knownBvIds.add(bvId)) {
                        throw new RowInvalidException("BV 号已存在：" + bvId);
                    }
                    String duration = normalizeDuration(durationText);
                    if (cover.length() > 500) {
                        throw new RowInvalidException("封面地址长度不能超过 500 个字符");
                    }

                    Course course = new Course();
                    course.setName(courseName);
                    course.setBvId(bvId);
                    course.setCoverImageUrl(normalizeCoverUrl(cover));
                    course.setDuration(duration);
                    course.setSortOrder(sortOrder);
                    course.setStatus(ContentStatus.ON.getCode());
                    courseMapper.insert(course);
                    for (Long subjectId : subjectIds) {
                        CourseSubject relation = new CourseSubject();
                        relation.setCourseId(course.getId());
                        relation.setSubjectId(subjectId);
                        courseSubjectMapper.insert(relation);
                    }
                    successCount++;
                    sortOrder = nextSortOrder(sortOrder);
                } catch (RowInvalidException ex) {
                    failures.add(new CourseImportFailureVO(rowIndex + 1, courseName, ex.getMessage()));
                } catch (BizException ex) {
                    failures.add(new CourseImportFailureVO(rowIndex + 1, courseName, ex.getMessage()));
                }
            }
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Excel 文件解析失败", ex);
            throw BizException.validation("file", "Excel 文件解析失败，请确认文件未损坏且格式正确");
        }

        if (totalCount == 0) {
            throw BizException.validation("file", "Excel 文件中没有可导入的课程数据");
        }
        int failCount = failures.size();
        CourseImportResultVO result = new CourseImportResultVO(totalCount, successCount, failCount, failures);
        adminOperationLogger.record(operatorId, OperationModule.COURSE, OperationAction.IMPORT,
                "批量导入课程（成功 " + successCount + " 条，失败 " + failCount + " 条）", clientIp);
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

    private Map<String, Long> loadSubjectIdMap() {
        Map<String, Long> map = new HashMap<>();
        for (Subject subject : subjectMapper.selectList(null)) {
            map.put(subject.getName().trim(), subject.getId());
        }
        return map;
    }

    private Set<String> loadExistingBvIds() {
        Set<String> set = new HashSet<>();
        for (Object bvId : courseMapper.selectObjs(Wrappers.<Course>query().select("bv_id"))) {
            if (bvId != null) {
                set.add(bvId.toString());
            }
        }
        return set;
    }

    private int nextSortOrder(Integer current) {
        int base = current == null ? 0 : current;
        return Math.min(base + 1, MAX_SORT_ORDER);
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
                case "课程名称" -> columns.putIfAbsent("name", cellIndex);
                case "所属学科" -> columns.putIfAbsent("subjects", cellIndex);
                case "来源" -> columns.putIfAbsent("source", cellIndex);
                case "时长(分钟)" -> columns.putIfAbsent("duration", cellIndex);
                case "bv号" -> columns.putIfAbsent("bv", cellIndex);
                case "封面" -> columns.putIfAbsent("cover", cellIndex);
                case "播放链接" -> columns.putIfAbsent("link", cellIndex);
                default -> {
                }
            }
        }
        List<String> missing = new ArrayList<>();
        if (!columns.containsKey("name")) {
            missing.add("课程名称");
        }
        if (!columns.containsKey("subjects")) {
            missing.add("所属学科");
        }
        if (!columns.containsKey("source")) {
            missing.add("来源");
        }
        if (!columns.containsKey("bv") && !columns.containsKey("link")) {
            missing.add("BV号/播放链接");
        }
        if (!missing.isEmpty()) {
            throw BizException.validation("file", "Excel 缺少必需列：" + String.join("、", missing));
        }
        for (String key : List.of("duration", "bv", "cover", "link")) {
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

    private List<Long> resolveSubjectIds(String subjectsText, Map<String, Long> subjectIdByName) {
        if (!StringUtils.hasText(subjectsText)) {
            throw new RowInvalidException("所属学科不能为空");
        }
        Set<String> names = new LinkedHashSet<>();
        for (String part : SUBJECT_SEPARATOR.split(subjectsText)) {
            String name = part.trim();
            if (!name.isEmpty()) {
                names.add(name);
            }
        }
        if (names.isEmpty()) {
            throw new RowInvalidException("所属学科不能为空");
        }
        List<String> missing = names.stream().filter(name -> !subjectIdByName.containsKey(name)).toList();
        if (!missing.isEmpty()) {
            throw new RowInvalidException("学科不存在：" + String.join("、", missing));
        }
        return names.stream().map(subjectIdByName::get).toList();
    }

    private void validateSource(String source) {
        if (!StringUtils.hasText(source)) {
            throw new RowInvalidException("来源不能为空，仅支持 B 站");
        }
        String normalized = source.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
        boolean isBilibili = normalized.contains("b站") || normalized.contains("哔哩哔哩")
                || normalized.contains("bilibili");
        if (!isBilibili) {
            throw new RowInvalidException("来源仅支持 B 站，当前为：" + source);
        }
    }

    private String resolveBvId(String bvText, String linkText) {
        if (!StringUtils.hasText(bvText) && !StringUtils.hasText(linkText)) {
            throw new RowInvalidException("BV 号与播放链接不能同时为空");
        }
        BizException last = null;
        if (StringUtils.hasText(bvText)) {
            try {
                return BilibiliLinkParser.parseBvId(bvText);
            } catch (BizException ex) {
                last = ex;
            }
        }
        if (StringUtils.hasText(linkText)) {
            try {
                return BilibiliLinkParser.parseBvId(linkText);
            } catch (BizException ex) {
                last = ex;
            }
        }
        throw new RowInvalidException(last == null ? "无法识别 B 站视频 BV 号" : "无法识别 B 站视频 BV 号");
    }

    /** 封面地址：空串存 null；B 站图片（hdslb / bilibili）统一升级为 HTTPS */
    private String normalizeCoverUrl(String cover) {
        if (!StringUtils.hasText(cover)) {
            return null;
        }
        return cover.replaceFirst("(?i)^http://([^/]*\\.(?:hdslb|bilibili)\\.com)", "https://$1");
    }

    private String normalizeDuration(String durationText) {
        if (!StringUtils.hasText(durationText)) {
            return null;
        }
        BigDecimal minutes;
        try {
            minutes = new BigDecimal(durationText.trim());
        } catch (NumberFormatException ex) {
            throw new RowInvalidException("时长（分钟）格式不正确：" + durationText);
        }
        if (minutes.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RowInvalidException("时长（分钟）必须大于 0");
        }
        String plain = minutes.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        String duration = plain + "分钟";
        if (duration.length() > 16) {
            throw new RowInvalidException("时长（分钟）超出范围");
        }
        return duration;
    }
}
