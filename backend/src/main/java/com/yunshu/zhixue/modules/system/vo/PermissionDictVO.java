package com.yunshu.zhixue.modules.system.vo;

import java.util.List;

/**
 * A60 权限点字典响应：{ modules: [...] }。
 */
public record PermissionDictVO(List<PermissionModuleVO> modules) {
}
