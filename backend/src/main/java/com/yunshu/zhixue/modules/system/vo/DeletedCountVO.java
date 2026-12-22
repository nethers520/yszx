package com.yunshu.zhixue.modules.system.vo;

/**
 * 删除类操作响应：{ deleted: N }（deleted 使用基本类型 long，JSON 保持数字）。
 */
public record DeletedCountVO(long deleted) {
}
