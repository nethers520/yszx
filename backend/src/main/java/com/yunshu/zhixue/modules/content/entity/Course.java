package com.yunshu.zhixue.modules.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * B 站课程（courses 表，1 条课程 = 1 个 B 站视频）。
 */
@Data
@TableName("courses")
public class Course {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 课程名称 */
    private String name;

    /** B 站视频 BV 号（12 位，服务端解析规范化后存储） */
    private String bvId;

    /** 封面图地址（选填） */
    private String coverImageUrl;

    /** UP 主（选填） */
    private String upName;

    /** 时长展示文本（选填，如 32:15） */
    private String duration;

    /** 简介（选填） */
    private String description;

    /** 全局排序号（升序） */
    private Integer sortOrder;

    /** 状态：on=上架，off=下架 */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
