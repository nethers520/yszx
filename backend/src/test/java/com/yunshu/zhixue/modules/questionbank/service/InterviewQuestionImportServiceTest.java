package com.yunshu.zhixue.modules.questionbank.service;

import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.modules.content.service.SubjectService;
import com.yunshu.zhixue.modules.content.vo.SubjectBriefVO;
import com.yunshu.zhixue.modules.questionbank.entity.InterviewQuestion;
import com.yunshu.zhixue.modules.questionbank.mapper.InterviewQuestionMapper;
import com.yunshu.zhixue.modules.questionbank.vo.InterviewQuestionImportResultVO;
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
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InterviewQuestionImportServiceTest {

    private static final Long OPERATOR_ID = 1L;
    private static final String IP = "127.0.0.1";

    @Mock
    private InterviewQuestionMapper interviewQuestionMapper;
    @Mock
    private SubjectService subjectService;
    @Mock
    private AdminOperationLogger adminOperationLogger;

    private InterviewQuestionImportService service;

    @BeforeEach
    void setUp() {
        service = new InterviewQuestionImportService(interviewQuestionMapper, subjectService, adminOperationLogger);
        when(subjectService.listAllBriefs()).thenReturn(List.of(
                new SubjectBriefVO(5L, "AI应用与智能体开发")));
        when(interviewQuestionMapper.selectList(any())).thenReturn(List.of());
        AtomicLong idSeq = new AtomicLong(100);
        doAnswer(invocation -> {
            InterviewQuestion question = invocation.getArgument(0);
            question.setId(idSeq.incrementAndGet());
            return 1;
        }).when(interviewQuestionMapper).insert(any(InterviewQuestion.class));
    }

    private MockMultipartFile buildExcel() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("面试题");
            String[] headers = {"所属学科", "题干", "难度", "主题", "标签", "参考答案"};
            Row header = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                header.createCell(i).setCellValue(headers[i]);
            }
            writeRow(sheet, 1, "AI应用与智能体开发", "ollama是什么，有什么作用？", "中等", "大模型与本地部署",
                    "Ollama, 本地部署", "Ollama 是一个轻量级的本地大模型部署工具");
            writeRow(sheet, 2, "AI应用与智能体开发", "ollama是怎么部署大模型的？", "中等", "大模型与本地部署",
                    "Ollama, 本地部署", "Ollama 通过以下方式部署模型");
            writeRow(sheet, 3, "不存在的学科", "学科不存在测试", "中等", "主题", "标签", "参考答案");
            writeRow(sheet, 4, "AI应用与智能体开发", "参考答案为空测试", "中等", "主题", "标签", "");
            writeRow(sheet, 5, "AI应用与智能体开发", "ollama是什么，有什么作用？", "简单", "其他主题",
                    "其他标签", "Ollama 是一个轻量级的本地大模型部署工具");
            workbook.write(out);
            return new MockMultipartFile("file", "interview-questions.xlsx",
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
    void importExcel_importsValidRowsAndSkipsFailures() throws Exception {
        InterviewQuestionImportResultVO result = service.importExcel(buildExcel(), OPERATOR_ID, IP);

        assertEquals(5, result.totalCount());
        assertEquals(2, result.successCount());
        assertEquals(3, result.failCount());
        assertEquals(4, result.failures().get(0).rowNumber());
        assertTrue(result.failures().get(0).reason().contains("学科不存在"));
        assertEquals(5, result.failures().get(1).rowNumber());
        assertTrue(result.failures().get(1).reason().contains("参考答案不能为空"));
        assertEquals(6, result.failures().get(2).rowNumber());
        assertTrue(result.failures().get(2).reason().contains("重复面试题"));

        ArgumentCaptor<InterviewQuestion> captor = ArgumentCaptor.forClass(InterviewQuestion.class);
        verify(interviewQuestionMapper, times(2)).insert(captor.capture());
        InterviewQuestion first = captor.getAllValues().get(0);
        assertEquals(5L, first.getSubjectId());
        assertEquals("ollama是什么，有什么作用？", first.getContent());
        assertEquals("Ollama 是一个轻量级的本地大模型部署工具", first.getReferencePoints());
        assertEquals("Ollama 是一个轻量级的本地大模型部署工具", first.getScoringPoints());
        assertEquals("on", first.getStatus());

        verify(adminOperationLogger).record(eq(OPERATOR_ID), eq(OperationModule.INTERVIEW_Q),
                eq(OperationAction.IMPORT), any(), eq(IP));
    }
}
