package com.yunshu.zhixue.modules.questionbank.service;

import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.exception.FieldErrorItem;
import com.yunshu.zhixue.modules.content.service.StageService;
import com.yunshu.zhixue.modules.content.vo.StageBriefVO;
import com.yunshu.zhixue.modules.questionbank.dto.QuestionOptionRequest;
import com.yunshu.zhixue.modules.questionbank.dto.QuestionSaveRequest;
import com.yunshu.zhixue.modules.questionbank.entity.Question;
import com.yunshu.zhixue.modules.questionbank.entity.QuestionAnswerOption;
import com.yunshu.zhixue.modules.questionbank.mapper.QuestionAnswerOptionMapper;
import com.yunshu.zhixue.modules.questionbank.mapper.QuestionAssetMapper;
import com.yunshu.zhixue.modules.questionbank.mapper.QuestionMapper;
import com.yunshu.zhixue.modules.questionbank.mapper.QuestionOptionMapper;
import com.yunshu.zhixue.modules.questionbank.vo.QuestionAdminDetailVO;
import com.yunshu.zhixue.modules.system.service.AdminOperationLogger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class QuestionServiceTest {

    private static final Long OPERATOR_ID = 1L;
    private static final String IP = "127.0.0.1";
    private static final Long STAGE_ID = 10L;

    @Mock
    private QuestionMapper questionMapper;
    @Mock
    private QuestionOptionMapper questionOptionMapper;
    @Mock
    private QuestionAnswerOptionMapper questionAnswerOptionMapper;
    @Mock
    private QuestionAssetMapper questionAssetMapper;
    @Mock
    private StageService stageService;
    @Mock
    private AdminOperationLogger adminOperationLogger;

    private QuestionService service;

    @BeforeEach
    void setUp() {
        service = new QuestionService(questionMapper, questionOptionMapper, questionAnswerOptionMapper,
                questionAssetMapper, stageService, adminOperationLogger);
        when(stageService.requireStageBrief(STAGE_ID))
                .thenReturn(new StageBriefVO(STAGE_ID, 100L, "Java 基础", "Java 开发"));
    }

    private QuestionSaveRequest baseRequest(String type) {
        QuestionSaveRequest request = new QuestionSaveRequest();
        request.setStageId(STAGE_ID);
        request.setType(type);
        request.setStem("题干");
        request.setAnalysis("解析");
        request.setSortOrder(1);
        return request;
    }

    private QuestionOptionRequest option(String key, String content) {
        QuestionOptionRequest option = new QuestionOptionRequest();
        option.setOptionKey(key);
        option.setContent(content);
        return option;
    }

    private List<String> errorFields(BizException ex) {
        return ex.getErrors() == null ? List.of() : ex.getErrors().stream().map(FieldErrorItem::field).toList();
    }

    @Test
    void create_judgeWithOptions_validationFails() {
        QuestionSaveRequest request = baseRequest("judge");
        request.setOptions(List.of(option("A", "是")));
        request.setCorrectOptionKeys(List.of("T"));

        BizException ex = assertThrows(BizException.class,
                () -> service.create(request, OPERATOR_ID, IP));
        assertEquals(ErrorCode.VALIDATION_ERROR, ex.getErrorCode());
        assertTrue(errorFields(ex).contains("options"));
    }

    @Test
    void create_singleWithOneOption_validationFails() {
        QuestionSaveRequest request = baseRequest("single");
        request.setOptions(List.of(option("A", "选项一")));
        request.setCorrectOptionKeys(List.of("A"));

        BizException ex = assertThrows(BizException.class,
                () -> service.create(request, OPERATOR_ID, IP));
        assertTrue(errorFields(ex).contains("options"));
    }

    @Test
    void create_singleWithDuplicateOptionKeys_validationFails() {
        QuestionSaveRequest request = baseRequest("single");
        request.setOptions(List.of(option("A", "选项一"), option("A", "选项二")));
        request.setCorrectOptionKeys(List.of("A"));

        BizException ex = assertThrows(BizException.class,
                () -> service.create(request, OPERATOR_ID, IP));
        assertTrue(errorFields(ex).contains("options"));
    }

    @Test
    void create_singleWithUnknownCorrectKey_validationFails() {
        QuestionSaveRequest request = baseRequest("single");
        request.setOptions(List.of(option("A", "选项一"), option("B", "选项二")));
        request.setCorrectOptionKeys(List.of("C"));

        BizException ex = assertThrows(BizException.class,
                () -> service.create(request, OPERATOR_ID, IP));
        assertTrue(errorFields(ex).contains("correctOptionKeys"));
    }

    @Test
    void create_multiWithOneCorrectKey_validationFails() {
        QuestionSaveRequest request = baseRequest("multi");
        request.setOptions(List.of(option("A", "选项一"), option("B", "选项二")));
        request.setCorrectOptionKeys(List.of("A"));

        BizException ex = assertThrows(BizException.class,
                () -> service.create(request, OPERATOR_ID, IP));
        assertTrue(errorFields(ex).contains("correctOptionKeys"));
    }

    @Test
    void create_shortMissingReference_validationFails() {
        QuestionSaveRequest request = baseRequest("short");
        request.setScoringPoints("评分要点");

        BizException ex = assertThrows(BizException.class,
                () -> service.create(request, OPERATOR_ID, IP));
        assertTrue(errorFields(ex).contains("referenceAnswer"));
    }

    @Test
    void create_objectiveWithReferenceAnswer_validationFails() {
        QuestionSaveRequest request = baseRequest("judge");
        request.setCorrectOptionKeys(List.of("T"));
        request.setReferenceAnswer("答案");

        BizException ex = assertThrows(BizException.class,
                () -> service.create(request, OPERATOR_ID, IP));
        assertTrue(errorFields(ex).contains("referenceAnswer"));
    }

    @Test
    void create_judgeSuccess_persistsQuestionAndAnswerAndLogs() {
        QuestionSaveRequest request = baseRequest("judge");
        request.setCorrectOptionKeys(List.of("T"));

        AtomicReference<Question> stored = new AtomicReference<>();
        when(questionMapper.insert(any(Question.class))).thenAnswer(invocation -> {
            Question question = invocation.getArgument(0);
            question.setId(66L);
            stored.set(question);
            return 1;
        });
        when(questionMapper.selectById(66L)).thenAnswer(invocation -> stored.get());
        when(questionOptionMapper.selectList(any())).thenReturn(new ArrayList<>());
        QuestionAnswerOption answerOption = new QuestionAnswerOption();
        answerOption.setQuestionId(66L);
        answerOption.setOptionKey("T");
        when(questionAnswerOptionMapper.selectList(any())).thenReturn(List.of(answerOption));
        when(questionAssetMapper.selectList(any())).thenReturn(new ArrayList<>());

        QuestionAdminDetailVO result = service.create(request, OPERATOR_ID, IP);

        assertEquals("judge", result.getType());
        assertEquals("basic", result.getLevel());
        assertEquals("on", stored.get().getStatus());
        assertEquals(List.of("T"), result.getCorrectOptionKeys());
        assertTrue(result.getOptions().isEmpty());
        assertNull(result.getReferenceAnswer());
        assertTrue(result.getAssets().getStem().isEmpty());
        verify(questionAnswerOptionMapper, times(1)).insert(any(QuestionAnswerOption.class));
        verify(adminOperationLogger).record(eq(OPERATOR_ID), eq(OperationModule.QUESTION),
                eq(OperationAction.CREATE), any(), eq(IP));
    }

    @Test
    void create_shortSuccess_setsReferenceAndScoringPoints() {
        QuestionSaveRequest request = baseRequest("short");
        request.setReferenceAnswer("参考答案");
        request.setScoringPoints("评分要点");

        AtomicReference<Question> stored = new AtomicReference<>();
        when(questionMapper.insert(any(Question.class))).thenAnswer(invocation -> {
            Question question = invocation.getArgument(0);
            question.setId(77L);
            stored.set(question);
            return 1;
        });
        when(questionMapper.selectById(77L)).thenAnswer(invocation -> stored.get());
        when(questionOptionMapper.selectList(any())).thenReturn(new ArrayList<>());
        when(questionAnswerOptionMapper.selectList(any())).thenReturn(new ArrayList<>());
        when(questionAssetMapper.selectList(any())).thenReturn(new ArrayList<>());

        QuestionAdminDetailVO result = service.create(request, OPERATOR_ID, IP);

        assertEquals("参考答案", result.getReferenceAnswer());
        assertEquals("评分要点", result.getScoringPoints());
        assertTrue(result.getCorrectOptionKeys().isEmpty());
        assertTrue(result.getOptions().isEmpty());
    }

    @Test
    void delete_referencedByAnswers_throwsInUse() {
        Question question = new Question();
        question.setId(5L);
        question.setStageId(STAGE_ID);
        question.setStem("题干");
        when(questionMapper.selectById(5L)).thenReturn(question);
        com.yunshu.zhixue.modules.questionbank.vo.QuestionRefCheckVO refCheck =
                new com.yunshu.zhixue.modules.questionbank.vo.QuestionRefCheckVO();
        refCheck.setAnswerCount(1L);
        refCheck.setWrongQuestionCount(0L);
        when(questionMapper.selectRefCheck(5L)).thenReturn(refCheck);

        BizException ex = assertThrows(BizException.class, () -> service.delete(5L, OPERATOR_ID, IP));
        assertEquals(ErrorCode.QUESTION_IN_USE, ex.getErrorCode());
    }
}
