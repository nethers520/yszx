package com.yunshu.zhixue.modules.system.vo;

/**
 * 删除操作响应：{ deleted: true }（A54 删除系统用户、A59 删除角色）。
 */
public record DeletedVO(boolean deleted) {
}
