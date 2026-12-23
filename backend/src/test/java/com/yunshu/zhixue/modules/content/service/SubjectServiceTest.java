package com.yunshu.zhixue.modules.content.service;

import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.modules.content.dto.SubjectSaveRequest;
import com.yunshu.zhixue.modules.content.entity.Subject;
import com.yunshu.zhixue.modules.content.mapper.SubjectMapper;
import com.yunshu.zhixue.common.vo.ContentStatusVO;
import com.yunshu.zhixue.modules.content.vo.SubjectRefCheckVO;
import com.yunshu.zhixue.modules.system.service.AdminOperationLogger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubjectServiceTest {

    private static final Long OPERATOR_ID = 1L;
    private static final String IP = "127.0.0.1";

    @Mock
    private SubjectMapper subjectMapper;
    @Mock
    private AdminOperationLogger adminOperationLogger;

    private SubjectService service;

    @BeforeEach
    void setUp() {
        service = new SubjectService(subjectMapper, adminOperationLogger);
    }

    private Subject subject(Long id, String status) {
        Subject subject = new Subject();
        subject.setId(id);
        subject.setName("Java 开发");
        subject.setStatus(status);
        return subject;
    }

    @Test
    void create_duplicateName_throwsNameExists() {
        when(subjectMapper.selectCount(any())).thenReturn(1L);
        SubjectSaveRequest request = new SubjectSaveRequest();
        request.setName(" Java 开发 ");
        request.setSortOrder(1);

        BizException ex = assertThrows(BizException.class, () -> service.create(request, OPERATOR_ID, IP));
        assertEquals(ErrorCode.SUBJECT_NAME_EXISTS, ex.getErrorCode());
        verify(subjectMapper, never()).insert(any(Subject.class));
    }

    @Test
    void update_withoutStatus_validationFails() {
        when(subjectMapper.selectById(1L)).thenReturn(subject(1L, "off"));
        SubjectSaveRequest request = new SubjectSaveRequest();
        request.setName("Java 开发");
        request.setInterviewDrawCount(5);
        request.setSortOrder(1);

        BizException ex = assertThrows(BizException.class,
                () -> service.update(1L, request, OPERATOR_ID, IP));
        assertEquals(ErrorCode.VALIDATION_ERROR, ex.getErrorCode());
    }

    @Test
    void delete_withStagesReference_throwsInUse() {
        when(subjectMapper.selectById(1L)).thenReturn(subject(1L, "off"));
        SubjectRefCheckVO refCheck = new SubjectRefCheckVO();
        refCheck.setStageCount(2L);
        refCheck.setRouteCount(0L);
        refCheck.setInterviewQuestionCount(0L);
        refCheck.setInterviewCount(0L);
        when(subjectMapper.selectRefCheck(1L)).thenReturn(refCheck);

        BizException ex = assertThrows(BizException.class, () -> service.delete(1L, OPERATOR_ID, IP));
        assertEquals(ErrorCode.SUBJECT_IN_USE, ex.getErrorCode());
        verify(subjectMapper, never()).deleteById(anyLong());
    }

    @Test
    void updateStatus_sameStatus_isIdempotentWithoutLog() {
        when(subjectMapper.selectById(1L)).thenReturn(subject(1L, "off"));

        ContentStatusVO result = service.updateStatus(1L, "off", OPERATOR_ID, IP);

        assertEquals("off", result.status());
        verify(subjectMapper, never()).update(any(), any());
        verify(adminOperationLogger, never()).record(anyLong(), any(OperationModule.class), any(), any(), any());
    }
}
