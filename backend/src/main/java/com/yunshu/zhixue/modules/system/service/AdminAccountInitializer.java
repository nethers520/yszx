package com.yunshu.zhixue.modules.system.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yunshu.zhixue.common.enums.AccountStatus;
import com.yunshu.zhixue.config.properties.InitAdminProperties;
import com.yunshu.zhixue.modules.system.entity.AdminUser;
import com.yunshu.zhixue.modules.system.entity.AdminUserRole;
import com.yunshu.zhixue.modules.system.entity.Role;
import com.yunshu.zhixue.modules.system.mapper.AdminUserMapper;
import com.yunshu.zhixue.modules.system.mapper.AdminUserRoleMapper;
import com.yunshu.zhixue.modules.system.mapper.RoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 初始超级管理员账号初始化：admin_users 表为空时，按配置（环境变量 INIT_ADMIN_ACCOUNT / INIT_ADMIN_PASSWORD）
 * 创建内置超级管理员账号（is_builtin=1）并绑定内置超级管理员角色。
 *
 * <p>账号已存在时不重复创建；未配置账号或密码时跳过并记录告警；密码经 BCrypt 加密后写入，不输出明文日志。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminAccountInitializer implements ApplicationRunner {

    private static final int MAX_ACCOUNT_LENGTH = 20;
    private static final int MAX_NAME_LENGTH = 30;

    private final AdminUserMapper adminUserMapper;
    private final AdminUserRoleMapper adminUserRoleMapper;
    private final RoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;
    private final InitAdminProperties initAdminProperties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminUserMapper.selectCount(null) > 0) {
            return;
        }
        String account = trimToNull(initAdminProperties.getAccount());
        String password = initAdminProperties.getPassword();
        if (account == null || password == null || password.isBlank()) {
            log.warn("admin_users 表为空且未配置初始管理员（INIT_ADMIN_ACCOUNT / INIT_ADMIN_PASSWORD），后台暂无可登录账号");
            return;
        }
        if (account.length() > MAX_ACCOUNT_LENGTH) {
            log.error("初始管理员账号长度不能超过 {} 个字符，跳过创建", MAX_ACCOUNT_LENGTH);
            return;
        }
        Role builtinRole = roleMapper.selectOne(Wrappers.<Role>query()
                .eq("is_builtin", 1)
                .orderByAsc("id")
                .last("LIMIT 1"));
        if (builtinRole == null) {
            log.error("未找到内置超级管理员角色（roles.is_builtin=1），跳过初始管理员创建");
            return;
        }

        AdminUser admin = new AdminUser();
        admin.setAccount(account);
        admin.setPasswordHash(passwordEncoder.encode(password));
        String name = trimToNull(initAdminProperties.getName());
        admin.setName(name == null ? "系统管理员" : truncate(name, MAX_NAME_LENGTH));
        admin.setIsBuiltin(1);
        admin.setStatus(AccountStatus.ENABLED.getCode());
        adminUserMapper.insert(admin);

        AdminUserRole relation = new AdminUserRole();
        relation.setAdminUserId(admin.getId());
        relation.setRoleId(builtinRole.getId());
        adminUserRoleMapper.insert(relation);

        log.info("已创建初始超级管理员账号: {}（角色：{}）", account, builtinRole.getName());
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String truncate(String value, int maxLength) {
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
