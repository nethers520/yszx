package com.yunshu.zhixue.support.audit;

import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.enums.OperationResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * S4 操作日志统一记录组件：后台登录与全部写操作统一经本组件写入 operation_logs，
 * 业务模块只提供模块 / 动作 / 操作对象等语义参数。
 */
@Component
@RequiredArgsConstructor
public class OperationLogRecorder {

    private final OperationLogMapper operationLogMapper;

    /**
     * 记录一条操作日志。
     */
    public void record(Command command) {
        OperationLog log = new OperationLog();
        log.setOperatorAdminId(command.operatorAdminId());
        log.setOperatorAccount(truncate(defaultString(command.operatorAccount()), 50));
        log.setOperatorName(truncate(defaultString(command.operatorName()), 50));
        log.setModule(command.module().getCode());
        log.setAction(command.action().getCode());
        log.setTarget(truncate(command.target(), 255));
        log.setResult(command.result().getCode());
        log.setIp(truncate(command.ip(), 45));
        operationLogMapper.insert(log);
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    /**
     * 操作日志写入参数。
     *
     * @param operatorAdminId 操作人系统用户 ID（登录失败且账号不存在时为 null）
     * @param operatorAccount 操作人账号快照
     * @param operatorName    操作人姓名快照（未知时为空字符串）
     * @param module          模块编码
     * @param action          动作编码
     * @param target          操作对象描述
     * @param result          操作结果
     * @param ip              来源 IP
     */
    public record Command(
            Long operatorAdminId,
            String operatorAccount,
            String operatorName,
            OperationModule module,
            OperationAction action,
            String target,
            OperationResult result,
            String ip) {
    }
}
