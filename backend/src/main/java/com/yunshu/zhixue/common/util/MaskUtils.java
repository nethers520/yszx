package com.yunshu.zhixue.common.util;

/**
 * 敏感信息脱敏工具。
 */
public final class MaskUtils {

    private MaskUtils() {
    }

    /** 手机号脱敏：13800138000 -> 138****8000；长度不足时全部掩码。 */
    public static String maskPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        if (phone.length() < 7) {
            return "*".repeat(phone.length());
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
