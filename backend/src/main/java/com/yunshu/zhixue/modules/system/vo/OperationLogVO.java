package com.yunshu.zhixue.modules.system.vo;

import java.time.LocalDateTime;

/**
 * A61 操作日志列表项。
 */
public record OperationLogVO(
        Long id,
        String operatorAccount,
        String operatorName,
        String module,
        String action,
        String target,
        String result,
        String ip,
        LocalDateTime createdAt) {
}
