package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * A44 学员详情 · 基本信息。
 */
@Data
public class StudentBasicVO {

    private Long id;

    private String phone;

    private String nickname;

    private String avatarUrl;

    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime lastLoginAt;
}
