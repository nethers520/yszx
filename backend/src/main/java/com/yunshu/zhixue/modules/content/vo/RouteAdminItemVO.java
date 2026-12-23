package com.yunshu.zhixue.modules.content.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习路线列表项（A18 响应对象 RouteAdminItem）。
 */
@Data
public class RouteAdminItemVO {

    private Long id;

    private String name;

    /** 图标（Emoji，选填，未填为 null） */
    private String icon;

    private Long subjectId;

    private String subjectName;

    private String coverImageUrl;

    private Integer sortOrder;

    /** 状态：on=上架，off=下架 */
    private String status;

    /** 路线内课程数（不区分状态） */
    private Integer courseCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
