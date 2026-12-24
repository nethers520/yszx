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
import com.yunshu.zhixue.modules.content.dto.SubjectQuery;
import com.yunshu.zhixue.modules.content.dto.SubjectSaveRequest;
import com.yunshu.zhixue.modules.content.entity.Subject;
import com.yunshu.zhixue.modules.content.mapper.SubjectMapper;
import com.yunshu.zhixue.modules.content.vo.RefCountVO;
import com.yunshu.zhixue.modules.content.vo.SubjectAdminItemVO;
import com.yunshu.zhixue.modules.content.vo.SubjectBriefVO;
import com.yunshu.zhixue.modules.content.vo.SubjectRefCheckVO;
import com.yunshu.zhixue.modules.content.vo.SubjectStatsVO;
import com.yunshu.zhixue.modules.system.service.AdminOperationLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * B3 学科管理（A07～A12）。
 */
@Service
@RequiredArgsConstructor
public class SubjectService {

    private static final int DEFAULT_INTERVIEW_DRAW_COUNT = 5;

    private final SubjectMapper subjectMapper;
    private final AdminOperationLogger adminOperationLogger;

    /** A07 学科列表（keyword 按名称模糊，status 筛选，按 sortOrder 升序） */
    public PageResult<SubjectAdminItemVO> list(SubjectQuery query) {
        QueryWrapper<Subject> wrapper = Wrappers.query();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like("name", query.getKeyword().trim());
        }
        if (StringUtils.hasText(query.getStatus())) {
            wrapper.eq("status", query.getStatus());
        }
        wrapper.orderByAsc("sort_order").orderByAsc("id");
        Page<Subject> page = subjectMapper.selectPage(PageUtils.toPage(query), wrapper);

        List<Subject> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(List.of(), (int) page.getCurrent(), (int) page.getSize(), page.getTotal());
        }
        List<Long> subjectIds = records.stream().map(Subject::getId).toList();
        Map<Long, Integer> stageCounts = toCountMap(subjectMapper.selectStageCounts(subjectIds));
        Map<Long, Integer> routeCounts = toCountMap(subjectMapper.selectRouteCounts(subjectIds));
        List<SubjectAdminItemVO> list = records.stream()
                .map(subject -> toItemVO(subject,
                        stageCounts.getOrDefault(subject.getId(), 0),
                        routeCounts.getOrDefault(subject.getId(), 0)))
                .toList();
        return PageResult.of(list, (int) page.getCurrent(), (int) page.getSize(), page.getTotal());
    }

    /** A67 学科管理全局统计（不区分上下架，不受筛选条件影响；只读，不写操作日志） */
    public SubjectStatsVO stats() {
        return subjectMapper.selectStats();
    }

    /** A09 学科详情 */
    public SubjectAdminItemVO detail(Long subjectId) {
        Subject subject = requireSubject(subjectId);
        Map<Long, Integer> stageCounts = toCountMap(subjectMapper.selectStageCounts(List.of(subjectId)));
        Map<Long, Integer> routeCounts = toCountMap(subjectMapper.selectRouteCounts(List.of(subjectId)));
        return toItemVO(subject,
                stageCounts.getOrDefault(subjectId, 0),
                routeCounts.getOrDefault(subjectId, 0));
    }

    /** A08 新增学科（名称全局唯一，状态默认 off，抽题数默认 5） */
    public SubjectAdminItemVO create(SubjectSaveRequest request, Long operatorId, String clientIp) {
        String name = request.getName().trim();
        if (subjectMapper.selectCount(Wrappers.<Subject>query().eq("name", name)) > 0) {
            throw new BizException(ErrorCode.SUBJECT_NAME_EXISTS);
        }
        Subject subject = new Subject();
        subject.setName(name);
        subject.setIcon(trimToNull(request.getIcon()));
        subject.setInterviewDrawCount(request.getInterviewDrawCount() == null
                ? DEFAULT_INTERVIEW_DRAW_COUNT : request.getInterviewDrawCount());
        subject.setSortOrder(request.getSortOrder());
        subject.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : ContentStatus.OFF.getCode());
        try {
            subjectMapper.insert(subject);
        } catch (DuplicateKeyException ex) {
            // 并发下由唯一约束 uk_subjects_name 兜底
            throw new BizException(ErrorCode.SUBJECT_NAME_EXISTS);
        }
        adminOperationLogger.record(operatorId, OperationModule.SUBJECT, OperationAction.CREATE,
                target(name), clientIp);
        return detail(subject.getId());
    }

    /** A10 编辑学科（全量提交：interviewDrawCount 与 status 必填） */
    public SubjectAdminItemVO update(Long subjectId, SubjectSaveRequest request, Long operatorId, String clientIp) {
        Subject subject = requireSubject(subjectId);
        if (request.getInterviewDrawCount() == null) {
            throw BizException.validation("interviewDrawCount", "请输入面试抽题数");
        }
        if (!StringUtils.hasText(request.getStatus())) {
            throw BizException.validation("status", "请选择状态");
        }
        String name = request.getName().trim();
        if (subjectMapper.selectCount(Wrappers.<Subject>query().eq("name", name).ne("id", subjectId)) > 0) {
            throw new BizException(ErrorCode.SUBJECT_NAME_EXISTS);
        }
        try {
            subjectMapper.update(null, Wrappers.<Subject>update()
                    .eq("id", subjectId)
                    .set("name", name)
                    .set("icon", trimToNull(request.getIcon()))
                    .set("interview_draw_count", request.getInterviewDrawCount())
                    .set("sort_order", request.getSortOrder())
                    .set("status", request.getStatus()));
        } catch (DuplicateKeyException ex) {
            throw new BizException(ErrorCode.SUBJECT_NAME_EXISTS);
        }
        adminOperationLogger.record(operatorId, OperationModule.SUBJECT, OperationAction.UPDATE,
                target(name), clientIp);
        return detail(subjectId);
    }

    /** A11 学科上架 / 下架（置为相同状态视为幂等成功，不重复记日志） */
    public ContentStatusVO updateStatus(Long subjectId, String status, Long operatorId, String clientIp) {
        Subject subject = requireSubject(subjectId);
        if (!status.equals(subject.getStatus())) {
            subjectMapper.update(null, Wrappers.<Subject>update().eq("id", subjectId).set("status", status));
            OperationAction action = ContentStatus.ON.getCode().equals(status)
                    ? OperationAction.ONLINE : OperationAction.OFFLINE;
            adminOperationLogger.record(operatorId, OperationModule.SUBJECT, action, target(subject.getName()), clientIp);
        }
        return new ContentStatusVO(subjectId, status);
    }

    /** A12 删除学科（存在阶段 / 路线 / 面试题 / 面试记录引用时拒绝） */
    public DeletedVO delete(Long subjectId, Long operatorId, String clientIp) {
        Subject subject = requireSubject(subjectId);
        SubjectRefCheckVO refCheck = subjectMapper.selectRefCheck(subjectId);
        if (refCheck.hasAnyReference()) {
            throw new BizException(ErrorCode.SUBJECT_IN_USE);
        }
        subjectMapper.deleteById(subjectId);
        adminOperationLogger.record(operatorId, OperationModule.SUBJECT, OperationAction.DELETE,
                target(subject.getName()), clientIp);
        return new DeletedVO(true);
    }

    // ---------------- 跨模块 Service 接口 ----------------

    /** 校验学科存在并返回简要信息（阶段 / 路线 / 面试题等归属模块使用），不存在抛 SUBJECT_NOT_FOUND */
    public SubjectBriefVO requireSubjectBrief(Long subjectId) {
        Subject subject = requireSubject(subjectId);
        return new SubjectBriefVO(subject.getId(), subject.getName());
    }

    /** 获取全部学科简要信息（题库批量导入等按名称匹配场景使用） */
    public List<SubjectBriefVO> listAllBriefs() {
        return subjectMapper.selectList(Wrappers.<Subject>query().orderByAsc("sort_order").orderByAsc("id"))
                .stream()
                .map(subject -> new SubjectBriefVO(subject.getId(), subject.getName()))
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

    private Map<Long, Integer> toCountMap(List<RefCountVO> counts) {
        Map<Long, Integer> map = new HashMap<>();
        for (RefCountVO count : counts) {
            map.put(count.getRefId(), count.getCount() == null ? 0 : count.getCount());
        }
        return map;
    }

    private SubjectAdminItemVO toItemVO(Subject subject, int stageCount, int routeCount) {
        SubjectAdminItemVO vo = new SubjectAdminItemVO();
        vo.setId(subject.getId());
        vo.setName(subject.getName());
        vo.setIcon(subject.getIcon());
        vo.setInterviewDrawCount(subject.getInterviewDrawCount());
        vo.setSortOrder(subject.getSortOrder());
        vo.setStatus(subject.getStatus());
        vo.setStageCount(stageCount);
        vo.setRouteCount(routeCount);
        vo.setCreatedAt(subject.getCreatedAt());
        vo.setUpdatedAt(subject.getUpdatedAt());
        return vo;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String target(String subjectName) {
        return "学科「" + subjectName + "」";
    }
}
