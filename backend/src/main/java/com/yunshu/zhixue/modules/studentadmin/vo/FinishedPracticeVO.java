package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * A44 学员详情 · 已完成的练习记录项。
 */
@Data
public class FinishedPracticeVO {

    private Long practiceId;

    /** 练习模式：normal / wrong */
    private String mode;

    private Long stageId;

    private String stageName;

    private LocalDateTime finishedAt;

    private Integer totalCount;

    private Integer correctCount;

    private Integer correctRate;
}
