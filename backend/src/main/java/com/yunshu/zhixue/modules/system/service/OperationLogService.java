package com.yunshu.zhixue.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.PageUtils;
import com.yunshu.zhixue.modules.system.dto.OperationLogQuery;
import com.yunshu.zhixue.modules.system.entity.AdminUser;
import com.yunshu.zhixue.modules.system.mapper.AdminUserMapper;
import com.yunshu.zhixue.modules.system.vo.DeletedCountVO;
import com.yunshu.zhixue.modules.system.vo.OperationLogVO;
import com.yunshu.zhixue.support.audit.OperationLog;
import com.yunshu.zhixue.support.audit.OperationLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * B11 操作日志（A61 查询；A64 导出 / A65 批量删除 / A66 一键删除，后三者仅内置超级管理员可用）。
 */
@Service
@RequiredArgsConstructor
public class OperationLogService {

    /** 自然日筛选的业务时区（Asia/Shanghai），数据库存储为 UTC */
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private final OperationLogMapper operationLogMapper;
    private final AdminUserMapper adminUserMapper;
    private final AdminOperationLogger adminOperationLogger;

    /** A61 操作日志列表（分页，按时间倒序） */
    public PageResult<OperationLogVO> list(OperationLogQuery query) {
        QueryWrapper<OperationLog> wrapper = buildQueryWrapper(query);
        wrapper.orderByDesc("created_at").orderByDesc("id");

        Page<OperationLog> page = operationLogMapper.selectPage(PageUtils.toPage(query), wrapper);
        List<OperationLogVO> list = page.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(list, (int) page.getCurrent(), (int) page.getSize(), page.getTotal());
    }

    /** A64 导出操作日志（仅内置超级管理员）：按筛选条件返回全部匹配记录（不分页），并记录导出日志 */
    public List<OperationLogVO> export(OperationLogQuery query, Long operatorId, String clientIp) {
        requireBuiltinAdmin(operatorId);
        QueryWrapper<OperationLog> wrapper = buildQueryWrapper(query);
        wrapper.orderByDesc("created_at").orderByDesc("id");
        List<OperationLogVO> logs = operationLogMapper.selectList(wrapper).stream().map(this::toVO).toList();

        adminOperationLogger.record(operatorId, OperationModule.LOG, OperationAction.EXPORT,
                target(logs.size()), clientIp);
        return logs;
    }

    /** A65 批量删除操作日志（仅内置超级管理员），同事务写入删除日志 */
    @Transactional
    public DeletedCountVO deleteBatch(List<Long> ids, Long operatorId, String clientIp) {
        requireBuiltinAdmin(operatorId);
        if (ids == null || ids.isEmpty()) {
            throw BizException.validation("ids", "请选择要删除的操作日志");
        }
        LinkedHashSet<Long> distinctIds = new LinkedHashSet<>();
        for (Long id : ids) {
            if (id == null) {
                throw BizException.validation("ids", "日志 ID 不能为空");
            }
            distinctIds.add(id);
        }
        int deleted = operationLogMapper.deleteByIds(new ArrayList<>(distinctIds));
        if (deleted > 0) {
            adminOperationLogger.record(operatorId, OperationModule.LOG, OperationAction.DELETE,
                    target(deleted), clientIp);
        }
        return new DeletedCountVO(deleted);
    }

    /** A66 一键删除：清空全部操作日志（仅内置超级管理员），同事务写入一条清空记录 */
    @Transactional
    public DeletedCountVO deleteAll(Long operatorId, String clientIp) {
        requireBuiltinAdmin(operatorId);
        int deleted = operationLogMapper.delete(Wrappers.<OperationLog>query());
        adminOperationLogger.record(operatorId, OperationModule.LOG, OperationAction.CLEAR,
                "操作日志（全部 " + deleted + " 条）", clientIp);
        return new DeletedCountVO(deleted);
    }

    // ---------------- 私有辅助 ----------------

    /** 校验当前操作人为内置超级管理员（不新增权限点，无法分配给其他角色） */
    private void requireBuiltinAdmin(Long adminUserId) {
        AdminUser user = adminUserId == null ? null : adminUserMapper.selectById(adminUserId);
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (user.getIsBuiltin() == null || user.getIsBuiltin() != 1) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    /**
     * 构建筛选条件：操作人（账号 / 姓名模糊）、模块、操作类型、自然日范围（Asia/Shanghai，含边界）。
     */
    private QueryWrapper<OperationLog> buildQueryWrapper(OperationLogQuery query) {
        LocalDate from = query.getFrom();
        LocalDate to = query.getTo();
        if (from != null && to != null && from.isAfter(to)) {
            throw BizException.validation("from", "开始日期不能晚于结束日期");
        }

        QueryWrapper<OperationLog> wrapper = Wrappers.query();
        if (StringUtils.hasText(query.getOperator())) {
            String keyword = query.getOperator().trim();
            wrapper.and(w -> w.like("operator_account", keyword).or().like("operator_name", keyword));
        }
        if (StringUtils.hasText(query.getModule())) {
            String module = query.getModule().trim();
            if (OperationModule.fromCode(module) == null) {
                throw BizException.validation("module", "模块编码不合法");
            }
            wrapper.eq("module", module);
        }
        if (StringUtils.hasText(query.getAction())) {
            String action = query.getAction().trim();
            if (OperationAction.fromCode(action) == null) {
                throw BizException.validation("action", "操作编码不合法");
            }
            wrapper.eq("action", action);
        }
        // 自然日 [from, to]（Asia/Shanghai，含边界）换算为 UTC 半开区间 [fromUtc, toUtcExclusive)
        if (from != null) {
            wrapper.ge("created_at", startOfDayUtc(from));
        }
        if (to != null) {
            wrapper.lt("created_at", startOfDayUtc(to.plusDays(1)));
        }
        return wrapper;
    }

    /** 指定自然日的 00:00（Asia/Shanghai）对应的 UTC 时间 */
    private LocalDateTime startOfDayUtc(LocalDate date) {
        return date.atStartOfDay(BUSINESS_ZONE)
                .withZoneSameInstant(ZoneOffset.UTC)
                .toLocalDateTime();
    }

    private String target(int count) {
        return "操作日志（" + count + " 条）";
    }

    private OperationLogVO toVO(OperationLog log) {
        return new OperationLogVO(
                log.getId(),
                log.getOperatorAccount(),
                log.getOperatorName(),
                log.getModule(),
                log.getAction(),
                log.getTarget(),
                log.getResult(),
                log.getIp(),
                log.getCreatedAt());
    }
}
