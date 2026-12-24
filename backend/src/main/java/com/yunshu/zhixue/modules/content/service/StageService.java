package com.yunshu.zhixue.modules.content.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yunshu.zhixue.common.enums.ContentStatus;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.response.DeletedVO;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.PageUtils;
import com.yunshu.zhixue.common.vo.ContentStatusVO;
import com.yunshu.zhixue.modules.content.dto.StageQuery;
import com.yunshu.zhixue.modules.content.dto.StageSaveRequest;
import com.yunshu.zhixue.modules.content.entity.Stage;
import com.yunshu.zhixue.modules.content.entity.Subject;
import com.yunshu.zhixue.modules.content.mapper.StageMapper;
import com.yunshu.zhixue.modules.content.mapper.SubjectMapper;
import com.yunshu.zhixue.modules.content.vo.RefCountVO;
import com.yunshu.zhixue.modules.content.vo.StageAdminItemVO;
import com.yunshu.zhixue.modules.content.vo.StageBriefVO;
import com.yunshu.zhixue.modules.content.vo.StageRefCheckVO;
import com.yunshu.zhixue.modules.system.service.AdminOperationLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * B3 阶段管理（A13～A17，阶段归属于学科，作为刷题题目的挂载点）。
 */
@Service
@RequiredArgsConstructor
public class StageService {

    private final StageMapper stageMapper;
    private final SubjectMapper subjectMapper;
    private final AdminOperationLogger adminOperationLogger;

    /** A13 阶段列表（按学科内 sortOrder 升序，含题目数） */
    public PageResult<StageAdminItemVO> list(Long subjectId, StageQuery query) {
        requireSubject(subjectId);
        QueryWrapper<Stage> wrapper = Wrappers.<Stage>query().eq("subject_id", subjectId);
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like("name", query.getKeyword().trim());
        }
        if (StringUtils.hasText(query.getStatus())) {
            wrapper.eq("status", query.getStatus());
        }
        wrapper.orderByAsc("sort_order").orderByAsc("id");
        Page<Stage> page = PageUtils.toPage(query);
        page = stageMapper.selectPage(page, wrapper);

        List<Stage> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(List.of(), (int) page.getCurrent(), (int) page.getSize(), page.getTotal());
        }
        List<Long> stageIds = records.stream().map(Stage::getId).toList();
        Map<Long, Integer> questionCounts = toCountMap(stageMapper.selectQuestionCounts(stageIds));

        List<StageAdminItemVO> list = records.stream()
                .map(stage -> toItemVO(stage, questionCounts.getOrDefault(stage.getId(), 0)))
                .toList();
        return PageResult.of(list, (int) page.getCurrent(), (int) page.getSize(), page.getTotal());
    }

    /** A14 新增阶段（同一学科内名称唯一，状态默认 off） */
    public StageAdminItemVO create(Long subjectId, StageSaveRequest request, Long operatorId, String clientIp) {
        requireSubject(subjectId);
        String name = request.getName().trim();
        if (stageMapper.selectCount(Wrappers.<Stage>query()
                .eq("subject_id", subjectId).eq("name", name)) > 0) {
            throw new BizException(ErrorCode.STAGE_NAME_EXISTS);
        }
        Stage stage = new Stage();
        stage.setSubjectId(subjectId);
        stage.setName(name);
        stage.setSortOrder(request.getSortOrder());
        stage.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : ContentStatus.OFF.getCode());
        try {
            stageMapper.insert(stage);
        } catch (DuplicateKeyException ex) {
            // 并发下由唯一约束 uk_stages_subject_name 兜底
            throw new BizException(ErrorCode.STAGE_NAME_EXISTS);
        }
        adminOperationLogger.record(operatorId, OperationModule.STAGE, OperationAction.CREATE,
                target(name), clientIp);
        return loadStageItem(stage.getId());
    }

    /** A15 编辑阶段（全量提交：status 必填；所属学科不可修改） */
    public StageAdminItemVO update(Long stageId, StageSaveRequest request, Long operatorId, String clientIp) {
        Stage stage = requireStage(stageId);
        if (!StringUtils.hasText(request.getStatus())) {
            throw BizException.validation("status", "请选择状态");
        }
        String name = request.getName().trim();
        if (stageMapper.selectCount(Wrappers.<Stage>query()
                .eq("subject_id", stage.getSubjectId())
                .eq("name", name)
                .ne("id", stageId)) > 0) {
            throw new BizException(ErrorCode.STAGE_NAME_EXISTS);
        }
        try {
            stageMapper.update(null, Wrappers.<Stage>update()
                    .eq("id", stageId)
                    .set("name", name)
                    .set("sort_order", request.getSortOrder())
                    .set("status", request.getStatus()));
        } catch (DuplicateKeyException ex) {
            throw new BizException(ErrorCode.STAGE_NAME_EXISTS);
        }
        adminOperationLogger.record(operatorId, OperationModule.STAGE, OperationAction.UPDATE,
                target(name), clientIp);
        return loadStageItem(stageId);
    }

    /** A16 阶段上架 / 下架（置为相同状态视为幂等成功，不重复记日志） */
    public ContentStatusVO updateStatus(Long stageId, String status, Long operatorId, String clientIp) {
        Stage stage = requireStage(stageId);
        if (!status.equals(stage.getStatus())) {
            stageMapper.update(null, Wrappers.<Stage>update().eq("id", stageId).set("status", status));
            OperationAction action = ContentStatus.ON.getCode().equals(status)
                    ? OperationAction.ONLINE : OperationAction.OFFLINE;
            adminOperationLogger.record(operatorId, OperationModule.STAGE, action, target(stage.getName()), clientIp);
        }
        return new ContentStatusVO(stageId, status);
    }

    /** A17 删除阶段（存在刷题题目或练习记录时拒绝） */
    public DeletedVO delete(Long stageId, Long operatorId, String clientIp) {
        Stage stage = requireStage(stageId);
        StageRefCheckVO refCheck = stageMapper.selectRefCheck(stageId);
        if (refCheck.hasAnyReference()) {
            throw new BizException(ErrorCode.STAGE_IN_USE);
        }
        stageMapper.deleteById(stageId);
        adminOperationLogger.record(operatorId, OperationModule.STAGE, OperationAction.DELETE,
                target(stage.getName()), clientIp);
        return new DeletedVO(true);
    }

    // ---------------- 跨模块 Service 接口 ----------------

    /** 校验阶段存在并返回简要信息（含所属学科），刷题题目等归属模块使用；不存在抛 STAGE_NOT_FOUND */
    public StageBriefVO requireStageBrief(Long stageId) {
        Stage stage = requireStage(stageId);
        Subject subject = subjectMapper.selectById(stage.getSubjectId());
        return new StageBriefVO(stage.getId(), stage.getSubjectId(), stage.getName(),
                subject == null ? null : subject.getName());
    }

    /** 获取全部阶段简要信息（含所属学科名称，题库批量导入等按名称匹配场景使用） */
    public List<StageBriefVO> listAllBriefs() {
        List<Stage> stages = stageMapper.selectList(Wrappers.<Stage>query()
                .orderByAsc("subject_id").orderByAsc("sort_order").orderByAsc("id"));
        if (stages.isEmpty()) {
            return List.of();
        }
        List<Long> subjectIds = stages.stream().map(Stage::getSubjectId).filter(id -> id != null)
                .distinct().toList();
        Map<Long, String> subjectNames = new HashMap<>();
        if (!subjectIds.isEmpty()) {
            for (Subject subject : subjectMapper.selectBatchIds(subjectIds)) {
                subjectNames.put(subject.getId(), subject.getName());
            }
        }
        return stages.stream()
                .map(stage -> new StageBriefVO(stage.getId(), stage.getSubjectId(), stage.getName(),
                        subjectNames.get(stage.getSubjectId())))
                .toList();
    }

    // ---------------- 私有辅助 ----------------

    private Subject requireSubject(Long subjectId) {
        Subject subject = subjectMapper.selectById(subjectId);
        if (subject == null) {
            throw new BizException(ErrorCode.SUBJECT_NOT_FOUND);
        }
        return subject;
    }

    private Stage requireStage(Long stageId) {
        Stage stage = stageMapper.selectById(stageId);
        if (stage == null) {
            throw new BizException(ErrorCode.STAGE_NOT_FOUND);
        }
        return stage;
    }

    private StageAdminItemVO loadStageItem(Long stageId) {
        Stage stage = requireStage(stageId);
        Map<Long, Integer> questionCounts = toCountMap(stageMapper.selectQuestionCounts(List.of(stageId)));
        return toItemVO(stage, questionCounts.getOrDefault(stageId, 0));
    }

    private Map<Long, Integer> toCountMap(List<RefCountVO> counts) {
        Map<Long, Integer> map = new HashMap<>();
        for (RefCountVO count : counts) {
            map.put(count.getRefId(), count.getCount() == null ? 0 : count.getCount());
        }
        return map;
    }

    private StageAdminItemVO toItemVO(Stage stage, int questionCount) {
        StageAdminItemVO vo = new StageAdminItemVO();
        vo.setId(stage.getId());
        vo.setSubjectId(stage.getSubjectId());
        vo.setName(stage.getName());
        vo.setSortOrder(stage.getSortOrder());
        vo.setStatus(stage.getStatus());
        vo.setQuestionCount(questionCount);
        vo.setCreatedAt(stage.getCreatedAt());
        vo.setUpdatedAt(stage.getUpdatedAt());
        return vo;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String target(String stageName) {
        return "阶段「" + stageName + "」";
    }
}
