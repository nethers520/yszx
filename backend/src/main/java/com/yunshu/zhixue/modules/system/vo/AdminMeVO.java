package com.yunshu.zhixue.modules.system.vo;

import java.util.List;

/**
 * A03 当前登录用户与权限响应：{ user, permissions }。
 */
public record AdminMeVO(AdminUserVO user, List<String> permissions) {
}
