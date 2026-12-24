package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * A43 学员列表项（StudentAdminItem）。
 */
@Data
public class StudentAdminItemVO {

    private Long id;

    private String phone;

    private String nickname;

    private String avatarUrl;

    /** 账号状态：enabled / disabled */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime lastLoginAt;
}
