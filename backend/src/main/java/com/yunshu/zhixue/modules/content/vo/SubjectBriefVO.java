package com.yunshu.zhixue.modules.content.vo;

/**
 * 学科简要信息（供题库等依赖模块通过 Service 获取存在性与名称）。
 */
public record SubjectBriefVO(Long id, String name) {
}
