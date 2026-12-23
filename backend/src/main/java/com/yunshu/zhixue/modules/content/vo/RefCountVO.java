package com.yunshu.zhixue.modules.content.vo;

import lombok.Data;

/**
 * 按关联 ID 分组的计数查询结果（批量统计用，避免 N+1）。
 */
@Data
public class RefCountVO {

    /** 关联主体 ID（学科 / 阶段 / 路线 / 课程等） */
    private Long refId;

    /** 数量（Integer，JSON 保持数字） */
    private Integer count;
}
