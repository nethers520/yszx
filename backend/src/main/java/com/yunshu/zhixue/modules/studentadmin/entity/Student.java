package com.yunshu.zhixue.modules.studentadmin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学员（students 表，学员端独立账号体系）。
 */
@Data
@TableName("students")
public class Student {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 手机号（登录账号，全局唯一，不可自行修改） */
    private String phone;

    /** 密码哈希（BCrypt） */
    private String passwordHash;

    /** 昵称 */
    private String nickname;

    /** 头像地址（NULL 表示系统默认头像） */
    private String avatarUrl;

    /** 账号状态：enabled / disabled */
    private String status;

    /** 最近登录时间（UTC） */
    private LocalDateTime lastLoginAt;

    /** 注册时间（UTC） */
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
