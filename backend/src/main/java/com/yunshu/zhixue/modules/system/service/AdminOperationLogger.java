package com.yunshu.zhixue.modules.system.service;

import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.enums.OperationResult;
import com.yunshu.zhixue.modules.system.entity.AdminUser;
import com.yunshu.zhixue.modules.system.mapper.AdminUserMapper;
import com.yunshu.zhixue.support.audit.OperationLogRecorder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 后台写操作日志记录辅助：根据当前操作人 ID 获取账号 / 姓名快照，再交由 S4 组件写入 operation_logs。
 */
@Component
@RequiredArgsConstructor
public class AdminOperationLogger {

    private final AdminUserMapper adminUserMapper;
    private final OperationLogRecorder operationLogRecorder;

    /**
     * 记录一次成功的后台写操作。
     *
     * @param operatorId 当前操作人系统用户 ID
     * @param module     模块编码
     * @param action     动作编码
     * @param target     操作对象描述
     * @param clientIp   来源 IP
     */
    public void record(Long operatorId, OperationModule module, OperationAction action, String target, String clientIp) {
        AdminUser operator = operatorId == null ? null : adminUserMapper.selectById(operatorId);
        operationLogRecorder.record(new OperationLogRecorder.Command(
                operatorId,
                operator == null ? "" : operator.getAccount(),
                operator == null ? "" : operator.getName(),
                module,
                action,
                target,
                OperationResult.SUCCESS,
                clientIp));
    }
}
