package com.yunshu.zhixue.modules.content.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 阶段列表项 / 详情（A13～A15 响应对象 StageAdminItem）。
 */
@Data
public class StageAdminItemVO {

    private Long id;

    private Long subjectId;

    private String name;

    private Integer sortOrder;

    /** 状态：on=上架，off=下架 */
    private String status;

    /** 阶段下刷题题目数（不区分状态） */
    private Integer questionCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
