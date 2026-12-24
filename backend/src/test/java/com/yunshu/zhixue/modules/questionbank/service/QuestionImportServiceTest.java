package com.yunshu.zhixue.modules.questionbank.service;

import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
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
import com.yunshu.zhixue.modules.questionbank.vo.QuestionImportResultVO;
import com.yunshu.zhixue.modules.system.service.AdminOperationLogger;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class QuestionImportServiceTest {

    private static final Long OPERATOR_ID = 1L;
    private static final String IP = "127.0.0.1";

    @Mock
    private QuestionMapper questionMapper;
    @Mock
    private QuestionOptionMapper questionOptionMapper;
    @Mock
    private QuestionAnswerOptionMapper questionAnswerOptionMapper;
    @Mock
    private SubjectService subjectService;
    @Mock
    private StageService stageService;
    @Mock
    private AdminOperationLogger adminOperationLogger;

    private QuestionImportService service;

    @BeforeEach
    void setUp() {
        service = new QuestionImportService(questionMapper, questionOptionMapper, questionAnswerOptionMapper,
                subjectService, stageService, adminOperationLogger);
        when(subjectService.listAllBriefs()).thenReturn(List.of(
                new SubjectBriefVO(1L, "AI应用与智能体开发"),
                new SubjectBriefVO(2L, "AI大模型开发")));
        when(stageService.listAllBriefs()).thenReturn(List.of(
                new StageBriefVO(10L, 1L, "AI工程化-基础与项目实战", "AI应用与智能体开发"),
                new StageBriefVO(20L, 2L, "Python基础", "AI大模型开发")));
        when(questionMapper.selectMaps(any())).thenReturn(List.of(
                new java.util.HashMap<>(Map.of("stage_id", 10L, "max_sort", 7))));
        when(questionMapper.selectList(any())).thenReturn(List.of());
        when(questionOptionMapper.selectList(any())).thenReturn(List.of());
        when(questionAnswerOptionMapper.selectList(any())).thenReturn(List.of());
        AtomicLong idSeq = new AtomicLong(100);
        doAnswer(invocation -> {
            Question question = invocation.getArgument(0);
            question.setId(idSeq.incrementAndGet());
            return 1;
        }).when(questionMapper).insert(any(Question.class));
    }

    private MockMultipartFile buildExcel() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("题库");
            String[] headers = {"题干", "学科", "阶段", "题型", "难度", "选项A", "选项B", "选项C", "选项D",
                    "选项E", "选项F", "正确答案", "解析", "标签"};
            Row header = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                header.createCell(i).setCellValue(headers[i]);
            }
            // Excel 第 2 行：单选题，简单 → 基础
            writeRow(sheet, 1, "单选测试", "AI应用与智能体开发", "AI工程化-基础与项目实战", "单选", "简单",
                    "List", "Set", "Map", "Queue", null, null, "C", "单选解析", "JavaSE基础");
            // Excel 第 3 行：多选题，中等 → 进阶
            writeRow(sheet, 2, "多选测试", "AI应用与智能体开发", "AI工程化-基础与项目实战", "多选", "中等",
                    "甲", "乙", "丙", "丁", null, null, "A,B,C", "多选解析", "python核心");
            // Excel 第 4 行：判断题
            writeRow(sheet, 3, "判断测试", "AI应用与智能体开发", "AI工程化-基础与项目实战", "判断题", "简单",
                    null, null, null, null, null, null, "正确", "判断解析", "JavaSE基础");
            // Excel 第 5 行：简答题，困难 → 进阶
            writeRow(sheet, 4, "简答测试", "AI应用与智能体开发", "AI工程化-基础与项目实战", "简答题", "困难",
                    null, null, null, null, null, null, "参考答案内容", "简答解析", "JavaSE基础");
            // Excel 第 6 行：学科不存在
            writeRow(sheet, 5, "学科不存在测试", "不存在的学科", "AI工程化-基础与项目实战", "单选", "简单",
                    "甲", "乙", "丙", "丁", null, null, "A", "解析", null);
            // Excel 第 7 行：单选多个正确答案
            writeRow(sheet, 6, "单选多答案测试", "AI应用与智能体开发", "AI工程化-基础与项目实战", "单选", "简单",
                    "甲", "乙", "丙", "丁", null, null, "A,B", "解析", null);
            // Excel 第 8 行：阶段不属于该学科
            writeRow(sheet, 7, "跨学科阶段测试", "AI应用与智能体开发", "Python基础", "单选", "简单",
                    "甲", "乙", "丙", "丁", null, null, "A", "解析", null);
            // Excel 第 9 行：与第 2 行完全重复
            writeRow(sheet, 8, "单选测试", "AI应用与智能体开发", "AI工程化-基础与项目实战", "单选", "简单",
                    "List", "Set", "Map", "Queue", null, null, "C", "单选解析", "JavaSE基础");
            workbook.write(out);
            return new MockMultipartFile("file", "questions.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());
        }
    }

    private void writeRow(Sheet sheet, int rowIndex, String... values) {
        Row row = sheet.createRow(rowIndex);
        for (int i = 0; i < values.length; i++) {
            if (values[i] != null) {
                row.createCell(i).setCellValue(values[i]);
            }
        }
    }

    @Test
    void importExcel_mapsFourQuestionTypesAndValidatesRows() throws Exception {
        QuestionImportResultVO result = service.importExcel(buildExcel(), OPERATOR_ID, IP);

        assertEquals(8, result.totalCount());
        assertEquals(4, result.successCount());
        assertEquals(4, result.failCount());
        assertEquals(6, result.failures().get(0).rowNumber());
        assertTrue(result.failures().get(0).reason().contains("学科不存在"));
        assertEquals(7, result.failures().get(1).rowNumber());
        assertTrue(result.failures().get(1).reason().contains("单选题正确答案只能有 1 个选项"));
        assertEquals(8, result.failures().get(2).rowNumber());
        assertTrue(result.failures().get(2).reason().contains("不属于学科"));
        assertEquals(9, result.failures().get(3).rowNumber());
        assertTrue(result.failures().get(3).reason().contains("重复题目"));

        ArgumentCaptor<Question> questionCaptor = ArgumentCaptor.forClass(Question.class);
        verify(questionMapper, times(4)).insert(questionCaptor.capture());
        List<Question> questions = questionCaptor.getAllValues();

        Question single = questions.get(0);
        assertEquals(10L, single.getStageId());
        assertEquals("single", single.getType());
        assertEquals("basic", single.getLevel());
        assertEquals(8, single.getSortOrder());
        assertEquals("on", single.getStatus());
        assertNull(single.getReferenceAnswer());

        Question multi = questions.get(1);
        assertEquals("multi", multi.getType());
        assertEquals("advanced", multi.getLevel());
        assertEquals(9, multi.getSortOrder());
        assertEquals("多选测试", multi.getStem());

        Question judge = questions.get(2);
        assertEquals("judge", judge.getType());
        assertEquals("basic", judge.getLevel());

        Question shortQuestion = questions.get(3);
        assertEquals("short", shortQuestion.getType());
        assertEquals("advanced", shortQuestion.getLevel());
        assertEquals("参考答案内容", shortQuestion.getReferenceAnswer());
        assertEquals("参考答案内容", shortQuestion.getScoringPoints());
        assertEquals("简答解析", shortQuestion.getAnalysis());

        ArgumentCaptor<QuestionOption> optionCaptor = ArgumentCaptor.forClass(QuestionOption.class);
        verify(questionOptionMapper, times(8)).insert(optionCaptor.capture());
        assertEquals("A", optionCaptor.getAllValues().get(0).getOptionKey());
        assertEquals("List", optionCaptor.getAllValues().get(0).getContent());

        ArgumentCaptor<QuestionAnswerOption> answerCaptor = ArgumentCaptor.forClass(QuestionAnswerOption.class);
        verify(questionAnswerOptionMapper, times(5)).insert(answerCaptor.capture());
        assertEquals(List.of("C", "A", "B", "C", "T"),
                answerCaptor.getAllValues().stream().map(QuestionAnswerOption::getOptionKey).toList());

        verify(adminOperationLogger).record(eq(OPERATOR_ID), eq(OperationModule.QUESTION),
                eq(OperationAction.IMPORT), any(), eq(IP));
    }
}
