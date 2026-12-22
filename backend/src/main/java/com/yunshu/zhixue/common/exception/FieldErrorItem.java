package com.yunshu.zhixue.common.exception;

/**
 * 参数校验错误明细：{@code { "field": "name", "reason": "不能为空" }}。
 */
public record FieldErrorItem(String field, String reason) {
}
