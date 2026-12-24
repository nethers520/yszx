package com.yunshu.zhixue.common.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 通用批量删除请求体：待删除 ID 列表（不允许重复值参与业务，由服务层去重并保持顺序）。
 */
@Data
public class BatchDeleteRequest {

    @NotEmpty(message = "请选择要删除的记录")
    private List<@NotNull(message = "ID 不能为空") Long> ids;
}
