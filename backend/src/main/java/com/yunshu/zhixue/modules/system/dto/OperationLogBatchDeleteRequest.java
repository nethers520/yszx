package com.yunshu.zhixue.modules.system.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * A65 批量删除操作日志请求体（仅内置超级管理员可调用）。
 */
@Data
public class OperationLogBatchDeleteRequest {

    @NotEmpty(message = "请选择要删除的操作日志")
    private List<Long> ids;
}
