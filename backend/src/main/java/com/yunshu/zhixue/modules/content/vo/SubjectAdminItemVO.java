package com.yunshu.zhixue.modules.content.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学科列表项 / 详情（A07～A10 响应对象 SubjectAdminItem）。
 */
@Data
public class SubjectAdminItemVO {

    private Long id;

    private String name;

    /** 图标（Emoji，选填，未填为 null） */
    private String icon;

    private Integer interviewDrawCount;

    private Integer sortOrder;

    /** 状态：on=上架，off=下架 */
    private String status;

    /** 学科下阶段数 */
    private Integer stageCount;

    /** 学科下学习路线数 */
    private Integer routeCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
