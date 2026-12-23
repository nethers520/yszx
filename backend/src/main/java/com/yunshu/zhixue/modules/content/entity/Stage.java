package com.yunshu.zhixue.modules.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 阶段（stages 表，归属学科，可被多条学习路线复用）。
 */
@Data
@TableName("stages")
public class Stage {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属学科 ID */
    private Long subjectId;

    /** 阶段名称（同一学科内唯一） */
    private String name;

    /** 学科内排序号（升序） */
    private Integer sortOrder;

    /** 状态：on=上架，off=下架 */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
