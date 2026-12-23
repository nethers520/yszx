package com.yunshu.zhixue.modules.content.service;

import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.modules.content.entity.Course;
import com.yunshu.zhixue.modules.content.entity.CourseSubject;
import com.yunshu.zhixue.modules.content.entity.Subject;
import com.yunshu.zhixue.modules.content.mapper.CourseMapper;
import com.yunshu.zhixue.modules.content.mapper.CourseSubjectMapper;
import com.yunshu.zhixue.modules.content.mapper.SubjectMapper;
import com.yunshu.zhixue.modules.content.vo.CourseImportResultVO;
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
class CourseImportServiceTest {

    private static final Long OPERATOR_ID = 1L;
    private static final String IP = "127.0.0.1";

    @Mock
    private CourseMapper courseMapper;
    @Mock
    private CourseSubjectMapper courseSubjectMapper;
    @Mock
    private SubjectMapper subjectMapper;
    @Mock
    private AdminOperationLogger adminOperationLogger;

    private CourseImportService service;

    @BeforeEach
    void setUp() {
        service = new CourseImportService(courseMapper, courseSubjectMapper, subjectMapper, adminOperationLogger);
    }

    private Subject subject(Long id, String name) {
        Subject subject = new Subject();
        subject.setId(id);
        subject.setName(name);
        return subject;
    }

    private MockMultipartFile buildExcel() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("课程");
            Row header = sheet.createRow(0);
            String[] headers = {"课程名称", "所属学科", "来源", "时长（分钟）", "BV号", "封面", "播放链接"};
            for (int i = 0; i < headers.length; i++) {
                header.createCell(i).setCellValue(headers[i]);
            }
            addRow(sheet, 1, "课程A", "AI应用与智能体开发,AI测试", "B站", 900,
                    "BV1bbbbbbbbb", "http://cover.example.com/a.jpg", "https://www.bilibili.com/video/BV1bbbbbbbbb");
            addRow(sheet, 2, "课程B", "AI大模型开发", "B站", 10,
                    "BV1ccccccccc", "", "https://www.bilibili.com/video/BV1ccccccccc");
            addRow(sheet, 3, "课程C", "AI测试", "优酷", 10,
                    "BV1ddddddddd", "", "https://www.bilibili.com/video/BV1ddddddddd");
            addRow(sheet, 4, "课程D", "AI测试", "B站", 10,
                    "BV1aaaaaaaaa", "", "https://www.bilibili.com/video/BV1aaaaaaaaa");
            addRow(sheet, 5, "课程E", "AI测试", "B站", 10,
                    "BV1bbbbbbbbb", "", "https://www.bilibili.com/video/BV1bbbbbbbbb");
            addRow(sheet, 6, "课程F", "AI测试", "B站", "abc",
                    "BV1eeeeeeeee", "", "https://www.bilibili.com/video/BV1eeeeeeeee");
            workbook.write(out);
            return new MockMultipartFile("file", "courses.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());
        }
    }

    private void addRow(Sheet sheet, int rowIndex, String name, String subjects, String source, Object duration,
                        String bv, String cover, String link) {
        Row row = sheet.createRow(rowIndex);
        row.createCell(0).setCellValue(name);
        row.createCell(1).setCellValue(subjects);
        row.createCell(2).setCellValue(source);
        if (duration instanceof Number number) {
            row.createCell(3).setCellValue(number.doubleValue());
        } else {
            row.createCell(3).setCellValue(String.valueOf(duration));
        }
        row.createCell(4).setCellValue(bv);
        row.createCell(5).setCellValue(cover);
        row.createCell(6).setCellValue(link);
    }

    @Test
    void importExcel_validatesPerRowAndImportsValidOnes() throws Exception {
        when(subjectMapper.selectList(null)).thenReturn(List.of(
                subject(1L, "AI应用与智能体开发"),
                subject(2L, "AI测试")));
        when(courseMapper.selectObjs(any())).thenReturn(List.of("BV1aaaaaaaaa"));
        when(courseMapper.selectMaxSortOrder()).thenReturn(3);
        doAnswer(invocation -> {
            Course course = invocation.getArgument(0);
            course.setId(100L);
            return 1;
        }).when(courseMapper).insert(any(Course.class));

        CourseImportResultVO result = service.importExcel(buildExcel(), OPERATOR_ID, IP);

        assertEquals(6, result.totalCount());
        assertEquals(1, result.successCount());
        assertEquals(5, result.failCount());
        assertEquals(3, result.failures().get(0).rowNumber());
        assertTrue(result.failures().get(0).reason().contains("学科不存在"));
        assertTrue(result.failures().get(1).reason().contains("来源仅支持 B 站"));
        assertTrue(result.failures().get(2).reason().contains("BV 号已存在"));
        assertTrue(result.failures().get(3).reason().contains("BV 号已存在"));
        assertTrue(result.failures().get(4).reason().contains("时长"));

        ArgumentCaptor<Course> courseCaptor = ArgumentCaptor.forClass(Course.class);
        verify(courseMapper, times(1)).insert(courseCaptor.capture());
        Course inserted = courseCaptor.getValue();
        assertEquals("课程A", inserted.getName());
        assertEquals("BV1bbbbbbbbb", inserted.getBvId());
        assertEquals("900分钟", inserted.getDuration());
        assertEquals(4, inserted.getSortOrder());
        assertEquals("off", inserted.getStatus());

        ArgumentCaptor<CourseSubject> relationCaptor = ArgumentCaptor.forClass(CourseSubject.class);
        verify(courseSubjectMapper, times(2)).insert(relationCaptor.capture());
        assertEquals(List.of(1L, 2L), relationCaptor.getAllValues().stream().map(CourseSubject::getSubjectId).toList());
        verify(adminOperationLogger).record(eq(OPERATOR_ID), eq(OperationModule.COURSE),
                eq(OperationAction.IMPORT), any(), eq(IP));
    }
}
