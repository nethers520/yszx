package com.yunshu.zhixue.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.modules.system.dto.OperationLogQuery;
import com.yunshu.zhixue.modules.system.entity.AdminUser;
import com.yunshu.zhixue.modules.system.mapper.AdminUserMapper;
import com.yunshu.zhixue.modules.system.vo.DeletedCountVO;
import com.yunshu.zhixue.modules.system.vo.OperationLogVO;
import com.yunshu.zhixue.support.audit.OperationLog;
import com.yunshu.zhixue.support.audit.OperationLogMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OperationLogServiceTest {

    private static final Long ADMIN_ID = 1L;
    private static final String IP = "127.0.0.1";

    @Mock
    private OperationLogMapper operationLogMapper;
    @Mock
    private AdminUserMapper adminUserMapper;
    @Mock
    private AdminOperationLogger adminOperationLogger;

    private OperationLogService service;

    @BeforeEach
    void setUp() {
        service = new OperationLogService(operationLogMapper, adminUserMapper, adminOperationLogger);
    }

    private AdminUser user(int builtin) {
        AdminUser user = new AdminUser();
        user.setId(builtin == 1 ? 1L : 2L);
        user.setAccount(builtin == 1 ? "admin" : "yunying");
        user.setIsBuiltin(builtin);
        return user;
    }

    private OperationLog sampleLog() {
        OperationLog log = new OperationLog();
        log.setId(9L);
        log.setOperatorAccount("admin");
        log.setOperatorName("系统管理员");
        log.setModule("auth");
        log.setAction("login");
        log.setTarget("账号 admin");
        log.setResult("success");
        log.setIp("127.0.0.1");
        log.setCreatedAt(LocalDateTime.of(2026, 12, 21, 5, 30, 0));
        return log;
    }

    @Test
    void list_mapsEntityToVoAndKeepsPagination() {
        Page<OperationLog> page = Page.of(1, 10);
        page.setRecords(List.of(sampleLog()));
        page.setTotal(1);
        when(operationLogMapper.selectPage(any(), any())).thenReturn(page);

        PageResult<OperationLogVO> result = service.list(new OperationLogQuery());

        assertEquals(1, result.getList().size());
        OperationLogVO vo = result.getList().get(0);
        assertEquals(9L, vo.id());
        assertEquals("admin", vo.operatorAccount());
        assertEquals("系统管理员", vo.operatorName());
        assertEquals("auth", vo.module());
        assertEquals("login", vo.action());
        assertEquals("success", vo.result());
        assertEquals(1L, result.getTotal());
        assertEquals(1L, result.getTotalPages());
    }

    @Test
    @SuppressWarnings("unchecked")
    void list_dateRangeIsConvertedFromShanghaiNaturalDaysToUtc() {
        Page<OperationLog> page = Page.of(1, 10);
        page.setRecords(List.of());
        page.setTotal(0);
        when(operationLogMapper.selectPage(any(), any())).thenReturn(page);

        OperationLogQuery query = new OperationLogQuery();
        query.setFrom(LocalDate.of(2026, 12, 21));
        query.setTo(LocalDate.of(2026, 12, 21));
        service.list(query);

        ArgumentCaptor<QueryWrapper<OperationLog>> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(operationLogMapper).selectPage(any(), captor.capture());
        // 触发条件 SQL 片段生成后才填充参数值
        captor.getValue().getSqlSegment();
        List<Object> params = List.copyOf(captor.getValue().getParamNameValuePairs().values());
        // 2026-12-21 00:00 Asia/Shanghai = 2026-12-20 16:00 UTC；次日 00:00 = 2026-12-21 16:00 UTC
        assertTrue(params.contains(LocalDateTime.of(2026, 12, 20, 16, 0)));
        assertTrue(params.contains(LocalDateTime.of(2026, 12, 21, 16, 0)));
    }

    @Test
    void list_invalidDateRange_throwsValidationError() {
        OperationLogQuery query = new OperationLogQuery();
        query.setFrom(LocalDate.of(2026, 12, 22));
        query.setTo(LocalDate.of(2026, 12, 21));
        BizException ex = assertThrows(BizException.class, () -> service.list(query));
        assertEquals(ErrorCode.VALIDATION_ERROR, ex.getErrorCode());
    }

    @Test
    void list_invalidModuleOrAction_throwsValidationError() {
        OperationLogQuery badModule = new OperationLogQuery();
        badModule.setModule("not_a_module");
        assertEquals(ErrorCode.VALIDATION_ERROR,
                assertThrows(BizException.class, () -> service.list(badModule)).getErrorCode());

        OperationLogQuery badAction = new OperationLogQuery();
        badAction.setAction("not_an_action");
        assertEquals(ErrorCode.VALIDATION_ERROR,
                assertThrows(BizException.class, () -> service.list(badAction)).getErrorCode());
    }

    // ---------------- 导出 / 删除（仅内置超管） ----------------

    @Test
    void export_builtinAdmin_returnsLogsAndRecordsExportLog() {
        when(adminUserMapper.selectById(ADMIN_ID)).thenReturn(user(1));
        when(operationLogMapper.selectList(any())).thenReturn(List.of(sampleLog()));

        List<OperationLogVO> logs = service.export(new OperationLogQuery(), ADMIN_ID, IP);

        assertEquals(1, logs.size());
        verify(adminOperationLogger).record(ADMIN_ID, OperationModule.LOG, OperationAction.EXPORT, "操作日志（1 条）", IP);
    }

    @Test
    void export_nonBuiltinAdmin_forbidden() {
        when(adminUserMapper.selectById(2L)).thenReturn(user(0));
        BizException ex = assertThrows(BizException.class,
                () -> service.export(new OperationLogQuery(), 2L, IP));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
        verify(operationLogMapper, never()).selectList(any());
    }

    @Test
    void deleteBatch_builtinAdmin_deletesDistinctIdsAndRecordsLog() {
        when(adminUserMapper.selectById(ADMIN_ID)).thenReturn(user(1));
        when(operationLogMapper.deleteByIds(any())).thenReturn(2);

        DeletedCountVO result = service.deleteBatch(Arrays.asList(5L, 6L, 5L), ADMIN_ID, IP);

        assertEquals(2L, result.deleted());
        verify(operationLogMapper).deleteByIds(List.of(5L, 6L));
        verify(adminOperationLogger).record(ADMIN_ID, OperationModule.LOG, OperationAction.DELETE, "操作日志（2 条）", IP);
    }

    @Test
    void deleteBatch_nonBuiltinAdmin_forbidden() {
        when(adminUserMapper.selectById(2L)).thenReturn(user(0));
        BizException ex = assertThrows(BizException.class,
                () -> service.deleteBatch(List.of(5L), 2L, IP));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
        verify(operationLogMapper, never()).deleteByIds(any());
    }

    @Test
    void deleteBatch_emptyIds_throwsValidationError() {
        when(adminUserMapper.selectById(ADMIN_ID)).thenReturn(user(1));
        BizException ex = assertThrows(BizException.class,
                () -> service.deleteBatch(List.of(), ADMIN_ID, IP));
        assertEquals(ErrorCode.VALIDATION_ERROR, ex.getErrorCode());
        assertEquals("ids", ex.getErrors().get(0).field());
    }

    @Test
    void deleteAll_builtinAdmin_deletesAllAndRecordsClearLog() {
        when(adminUserMapper.selectById(ADMIN_ID)).thenReturn(user(1));
        when(operationLogMapper.delete(any(Wrapper.class))).thenReturn(3);

        DeletedCountVO result = service.deleteAll(ADMIN_ID, IP);

        assertEquals(3L, result.deleted());
        verify(adminOperationLogger).record(ADMIN_ID, OperationModule.LOG, OperationAction.CLEAR, "操作日志（全部 3 条）", IP);
    }

    @Test
    void deleteAll_nonBuiltinAdmin_forbidden() {
        when(adminUserMapper.selectById(2L)).thenReturn(user(0));
        BizException ex = assertThrows(BizException.class, () -> service.deleteAll(2L, IP));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
        verify(operationLogMapper, never()).delete(any(Wrapper.class));
    }
}
