package com.yunshu.zhixue.modules.questionbank.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yunshu.zhixue.common.enums.ContentStatus;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.response.DeletedVO;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.vo.ContentStatusVO;
import com.yunshu.zhixue.modules.content.service.SubjectService;
import com.yunshu.zhixue.modules.content.vo.SubjectBriefVO;
import com.yunshu.zhixue.modules.questionbank.dto.InterviewQuestionQuery;
import com.yunshu.zhixue.modules.questionbank.dto.InterviewQuestionSaveRequest;
import com.yunshu.zhixue.modules.questionbank.entity.InterviewQuestion;
import com.yunshu.zhixue.modules.questionbank.entity.InterviewQuestionAsset;
import com.yunshu.zhixue.modules.questionbank.mapper.InterviewQuestionAssetMapper;
import com.yunshu.zhixue.modules.questionbank.mapper.InterviewQuestionMapper;
import com.yunshu.zhixue.modules.questionbank.vo.InterviewQuestionAdminDetailVO;
import com.yunshu.zhixue.modules.questionbank.vo.InterviewQuestionAdminListItemVO;
import com.yunshu.zhixue.modules.questionbank.vo.InterviewQuestionRefCheckVO;
import com.yunshu.zhixue.modules.system.service.AdminOperationLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * B7 面试题库管理（A37～A42）。
 */
@Service
@RequiredArgsConstructor
public class InterviewQuestionService {

    private final InterviewQuestionMapper interviewQuestionMapper;
    private final InterviewQuestionAssetMapper interviewQuestionAssetMapper;
    private final SubjectService subjectService;
    private final AdminOperationLogger adminOperationLogger;

    /** A37 面试题列表（按学科排序号升序，其次 id 升序） */
    public PageResult<InterviewQuestionAdminListItemVO> list(InterviewQuestionQuery query) {
        if (query.getKeyword() != null) {
            String trimmed = query.getKeyword().trim();
            query.setKeyword(trimmed.isEmpty() ? null : trimmed);
        }
        Page<InterviewQuestionAdminListItemVO> page = new Page<>(query.getPage(), query.getSize());
        IPage<InterviewQuestionAdminListItemVO> result = interviewQuestionMapper.selectAdminPage(page, query);
        return PageResult.of(result.getRecords(), (int) result.getCurrent(), (int) result.getSize(), result.getTotal());
    }

    /** A39 面试题详情 */
    public InterviewQuestionAdminDetailVO detail(Long questionId) {
        return loadDetail(requireQuestion(questionId));
    }

    /** A38 新增面试题（状态默认 off，配图按提交顺序写入） */
    @Transactional
    public InterviewQuestionAdminDetailVO create(InterviewQuestionSaveRequest request, Long operatorId, String clientIp) {
        subjectService.requireSubjectBrief(request.getSubjectId());
        List<String> images = normalizeImages(request.getImages());
        ensureNotDuplicate(request.getSubjectId(), request.getContent().trim(),
                request.getReferencePoints().trim(), request.getScoringPoints().trim(), null);

        InterviewQuestion question = new InterviewQuestion();
        question.setSubjectId(request.getSubjectId());
        question.setContent(request.getContent().trim());
        question.setReferencePoints(request.getReferencePoints().trim());
        question.setScoringPoints(request.getScoringPoints().trim());
        question.setStatus(ContentStatus.ON.getCode());
        interviewQuestionMapper.insert(question);
        insertAssets(question.getId(), images);

        adminOperationLogger.record(operatorId, OperationModule.INTERVIEW_Q, OperationAction.CREATE,
                target(question.getContent()), clientIp);
        return loadDetail(requireQuestion(question.getId()));
    }

    /** A40 编辑面试题（全量提交：status 必填；同步替换配图） */
    @Transactional
    public InterviewQuestionAdminDetailVO update(Long questionId, InterviewQuestionSaveRequest request,
                                                 Long operatorId, String clientIp) {
        InterviewQuestion question = requireQuestion(questionId);
        subjectService.requireSubjectBrief(request.getSubjectId());
        List<String> images = normalizeImages(request.getImages());
        String content = request.getContent().trim();
        String referencePoints = request.getReferencePoints().trim();
        String scoringPoints = request.getScoringPoints().trim();
        ensureNotDuplicate(request.getSubjectId(), content, referencePoints, scoringPoints, questionId);

        interviewQuestionMapper.update(null, Wrappers.<InterviewQuestion>update()
                .eq("id", questionId)
                .set("subject_id", request.getSubjectId())
                .set("content", content)
                .set("reference_points", referencePoints)
                .set("scoring_points", scoringPoints));
        interviewQuestionAssetMapper.delete(
                Wrappers.<InterviewQuestionAsset>query().eq("interview_question_id", questionId));
        insertAssets(questionId, images);

        adminOperationLogger.record(operatorId, OperationModule.INTERVIEW_Q, OperationAction.UPDATE,
                target(content), clientIp);
        return loadDetail(requireQuestion(questionId));
    }

    /** A42 删除面试题（被面试记录引用时拒绝；否则同事务删除面试题及其配图） */
    @Transactional
    public DeletedVO delete(Long questionId, Long operatorId, String clientIp) {
        InterviewQuestion question = requireQuestion(questionId);
        InterviewQuestionRefCheckVO refCheck = interviewQuestionMapper.selectRefCheck(questionId);
        if (refCheck.hasAnyReference()) {
            throw new BizException(ErrorCode.INTERVIEW_QUESTION_IN_USE);
        }
        interviewQuestionAssetMapper.delete(
                Wrappers.<InterviewQuestionAsset>query().eq("interview_question_id", questionId));
        interviewQuestionMapper.deleteById(questionId);
        adminOperationLogger.record(operatorId, OperationModule.INTERVIEW_Q, OperationAction.DELETE,
                target(question.getContent()), clientIp);
        return new DeletedVO(true);
    }

    /** A73 批量删除面试题：可删除的直接删除，被面试记录引用的跳过并返回原因 */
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
            InterviewQuestion question = interviewQuestionMapper.selectById(questionId);
            if (question == null) {
                skipped.add(new com.yunshu.zhixue.common.vo.BatchDeleteSkippedVO(questionId, null, "面试题不存在"));
                continue;
            }
            InterviewQuestionRefCheckVO refCheck = interviewQuestionMapper.selectRefCheck(questionId);
            if (refCheck.hasAnyReference()) {
                skipped.add(new com.yunshu.zhixue.common.vo.BatchDeleteSkippedVO(questionId, question.getContent(),
                        "已被面试记录引用，不能删除"));
                continue;
            }
            interviewQuestionAssetMapper.delete(
                    Wrappers.<InterviewQuestionAsset>query().eq("interview_question_id", questionId));
            interviewQuestionMapper.deleteById(questionId);
            deletedCount++;
        }
        if (deletedCount > 0) {
            adminOperationLogger.record(operatorId, OperationModule.INTERVIEW_Q, OperationAction.DELETE,
                    "面试题（批量删除：成功 " + deletedCount + " 条，跳过 " + skipped.size() + " 条）", clientIp);
        }
        return new com.yunshu.zhixue.common.vo.BatchDeleteResultVO(deletedCount, skipped);
    }

    // ---------------- 私有辅助 ----------------

    /** 同属学科下存在完整内容完全相同的面试题时拒绝保存（编辑时排除自身） */
    private void ensureNotDuplicate(Long subjectId, String content, String referencePoints,
                                    String scoringPoints, Long excludeQuestionId) {
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<InterviewQuestion> wrapper =
                Wrappers.<InterviewQuestion>query()
                        .eq("subject_id", subjectId)
                        .eq("content", content);
        if (excludeQuestionId != null) {
            wrapper.ne("id", excludeQuestionId);
        }
        String signature = InterviewQuestionSignatures.of(subjectId, content, referencePoints, scoringPoints);
        for (InterviewQuestion candidate : interviewQuestionMapper.selectList(wrapper)) {
            if (signature.equals(InterviewQuestionSignatures.fromEntity(candidate))) {
                throw BizException.validation("content", "已存在完全相同的面试题");
            }
        }
    }

    private InterviewQuestion requireQuestion(Long questionId) {
        InterviewQuestion question = interviewQuestionMapper.selectById(questionId);
        if (question == null) {
            throw new BizException(ErrorCode.INTERVIEW_QUESTION_NOT_FOUND);
        }
        return question;
    }

    /** 配图地址去空白并保持顺序（Bean Validation 已校验非空与长度） */
    private List<String> normalizeImages(List<String> images) {
        if (images == null) {
            return List.of();
        }
        return images.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .toList();
    }

    private void insertAssets(Long questionId, List<String> images) {
        int sortOrder = 1;
        for (String imageUrl : images) {
            InterviewQuestionAsset asset = new InterviewQuestionAsset();
            asset.setInterviewQuestionId(questionId);
            asset.setImageUrl(imageUrl);
            asset.setSortOrder(sortOrder);
            interviewQuestionAssetMapper.insert(asset);
            sortOrder++;
        }
    }

    private InterviewQuestionAdminDetailVO loadDetail(InterviewQuestion question) {
        Long questionId = question.getId();
        SubjectBriefVO subject = subjectService.requireSubjectBrief(question.getSubjectId());
        List<String> images = interviewQuestionAssetMapper.selectList(Wrappers.<InterviewQuestionAsset>query()
                        .eq("interview_question_id", questionId)
                        .orderByAsc("sort_order")
                        .orderByAsc("id"))
                .stream()
                .map(InterviewQuestionAsset::getImageUrl)
                .toList();

        InterviewQuestionAdminDetailVO vo = new InterviewQuestionAdminDetailVO();
        vo.setId(questionId);
        vo.setSubjectId(question.getSubjectId());
        vo.setSubjectName(subject.name());
        vo.setContent(question.getContent());
        vo.setImages(images);
        vo.setReferencePoints(question.getReferencePoints());
        vo.setScoringPoints(question.getScoringPoints());
        vo.setCreatedAt(question.getCreatedAt());
        vo.setUpdatedAt(question.getUpdatedAt());
        return vo;
    }

    private String target(String content) {
        return "面试题「" + content + "」";
    }
}
