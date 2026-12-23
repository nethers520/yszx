package com.yunshu.zhixue.modules.content.service;

import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.exception.FieldErrorItem;
import com.yunshu.zhixue.modules.content.entity.Course;
import com.yunshu.zhixue.modules.content.entity.CourseSubject;
import com.yunshu.zhixue.modules.content.entity.LearningRoute;
import com.yunshu.zhixue.modules.content.entity.LearningRouteCourse;
import com.yunshu.zhixue.modules.content.mapper.CourseMapper;
import com.yunshu.zhixue.modules.content.mapper.CourseSubjectMapper;
import com.yunshu.zhixue.modules.content.mapper.LearningRouteCourseMapper;
import com.yunshu.zhixue.modules.content.mapper.LearningRouteMapper;
import com.yunshu.zhixue.modules.content.mapper.SubjectMapper;
import com.yunshu.zhixue.modules.content.vo.RouteArrangeVO;
import com.yunshu.zhixue.modules.system.service.AdminOperationLogger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LearningRouteServiceTest {

    private static final Long OPERATOR_ID = 1L;
    private static final String IP = "127.0.0.1";

    @Mock
    private LearningRouteMapper learningRouteMapper;
    @Mock
    private LearningRouteCourseMapper learningRouteCourseMapper;
    @Mock
    private CourseMapper courseMapper;
    @Mock
    private CourseSubjectMapper courseSubjectMapper;
    @Mock
    private SubjectMapper subjectMapper;
    @Mock
    private AdminOperationLogger adminOperationLogger;

    private LearningRouteService service;

    @BeforeEach
    void setUp() {
        service = new LearningRouteService(learningRouteMapper, learningRouteCourseMapper,
                courseMapper, courseSubjectMapper, subjectMapper, adminOperationLogger);
        LearningRoute route = new LearningRoute();
        route.setId(1L);
        route.setSubjectId(100L);
        route.setName("Java 路线");
        when(learningRouteMapper.selectById(1L)).thenReturn(route);
    }

    private Course course(Long id, String name) {
        Course course = new Course();
        course.setId(id);
        course.setName(name);
        return course;
    }

    private CourseSubject relation(Long courseId, Long subjectId) {
        CourseSubject relation = new CourseSubject();
        relation.setCourseId(courseId);
        relation.setSubjectId(subjectId);
        return relation;
    }

    private List<String> errorFields(BizException ex) {
        return ex.getErrors() == null ? List.of() : ex.getErrors().stream().map(FieldErrorItem::field).toList();
    }

    @Test
    void arrange_duplicateCourseIds_validationFailsWithoutWriting() {
        BizException ex = assertThrows(BizException.class,
                () -> service.arrange(1L, List.of(11L, 11L), OPERATOR_ID, IP));

        assertEquals(ErrorCode.VALIDATION_ERROR, ex.getErrorCode());
        assertTrue(errorFields(ex).contains("courseIds"));
        verify(learningRouteCourseMapper, never()).delete(any());
        verify(learningRouteCourseMapper, never()).insert(any(LearningRouteCourse.class));
    }

    @Test
    void arrange_crossSubjectCourse_validationFailsWithoutWriting() {
        when(courseMapper.selectBatchIds(anyCollection())).thenReturn(List.of(
                course(11L, "课程一"),
                course(12L, "其他学科课程")));
        when(courseSubjectMapper.selectList(any())).thenReturn(List.of(relation(11L, 100L)));

        BizException ex = assertThrows(BizException.class,
                () -> service.arrange(1L, List.of(11L, 12L), OPERATOR_ID, IP));

        assertEquals(ErrorCode.VALIDATION_ERROR, ex.getErrorCode());
        assertTrue(errorFields(ex).contains("courseIds"));
        verify(learningRouteCourseMapper, never()).delete(any());
    }

    @Test
    void arrange_success_replacesOrderedCoursesAndLogs() {
        when(courseMapper.selectBatchIds(anyCollection())).thenReturn(List.of(
                course(11L, "课程一"),
                course(12L, "课程二")));
        when(courseSubjectMapper.selectList(any())).thenReturn(List.of(
                relation(11L, 100L),
                relation(12L, 100L)));

        RouteArrangeVO result = service.arrange(1L, List.of(12L, 11L), OPERATOR_ID, IP);

        assertEquals(1L, result.routeId());
        assertEquals(2, result.courses().size());
        assertEquals(12L, result.courses().get(0).getCourseId());
        assertEquals(1, result.courses().get(0).getSortOrder());
        assertEquals(11L, result.courses().get(1).getCourseId());
        assertEquals(2, result.courses().get(1).getSortOrder());

        ArgumentCaptor<LearningRouteCourse> captor = ArgumentCaptor.forClass(LearningRouteCourse.class);
        verify(learningRouteCourseMapper, times(2)).insert(captor.capture());
        assertEquals(12L, captor.getAllValues().get(0).getCourseId());
        assertEquals(1, captor.getAllValues().get(0).getSortOrder());
        assertEquals(11L, captor.getAllValues().get(1).getCourseId());
        assertEquals(2, captor.getAllValues().get(1).getSortOrder());
        verify(adminOperationLogger).record(eq(OPERATOR_ID), eq(OperationModule.ROUTE),
                eq(OperationAction.ARRANGE), any(), eq(IP));
    }

    @Test
    void arrange_emptyList_clearsCourses() {
        RouteArrangeVO result = service.arrange(1L, List.of(), OPERATOR_ID, IP);

        assertTrue(result.courses().isEmpty());
        verify(learningRouteCourseMapper, times(1)).delete(any());
        verify(learningRouteCourseMapper, never()).insert(any(LearningRouteCourse.class));
    }

    @Test
    void delete_routeNotFound_throws() {
        BizException ex = assertThrows(BizException.class, () -> service.delete(999L, OPERATOR_ID, IP));
        assertEquals(ErrorCode.ROUTE_NOT_FOUND, ex.getErrorCode());
    }
}
