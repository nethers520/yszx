package com.yunshu.zhixue.modules.content.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程列表项 / 详情（A25～A28 响应对象 CourseAdminItem）。
 */
@Data
public class CourseAdminItemVO {

    private Long id;

    private String name;

    /** 所属学科（可多个） */
    private List<SubjectBriefVO> subjects;

    private String bvId;

    /** 由 bvId 按 https://www.bilibili.com/video/{bv_id} 派生 */
    private String videoUrl;

    private String coverImageUrl;

    private String upName;

    private String duration;

    private String description;

    private Integer sortOrder;

    /** 状态：on=上架，off=下架 */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
