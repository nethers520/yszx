package com.yunshu.zhixue.modules.content.vo;

/**
 * 阶段简要信息（含所属学科，供题库等依赖模块通过 Service 获取存在性与名称）。
 */
public record StageBriefVO(Long id, Long subjectId, String name, String subjectName) {
}
