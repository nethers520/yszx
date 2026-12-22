package com.yunshu.zhixue.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 初始超级管理员账号配置（app.init-admin.*）。
 *
 * <p>仅在 admin_users 表为空时由启动初始化流程创建（密码经 BCrypt 加密写入），
 * 账号与密码通过环境变量 INIT_ADMIN_ACCOUNT / INIT_ADMIN_PASSWORD 注入，不写入代码仓库；
 * 未配置时跳过创建并记录告警。</p>
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.init-admin")
public class InitAdminProperties {

    /** 初始超级管理员登录账号 */
    private String account = "";

    /** 初始超级管理员登录密码（明文仅用于启动时加密写入数据库，不落日志） */
    private String password = "";

    /** 初始超级管理员姓名 */
    private String name = "系统管理员";
}
