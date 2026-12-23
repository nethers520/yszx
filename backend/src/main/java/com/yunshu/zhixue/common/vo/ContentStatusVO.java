package com.yunshu.zhixue.common.vo;

/**
 * 内容上架 / 下架响应：{ id, status }（A11 / A16 / A22 / A29 / A35 / A41 通用）。
 */
public record ContentStatusVO(Long id, String status) {
}
