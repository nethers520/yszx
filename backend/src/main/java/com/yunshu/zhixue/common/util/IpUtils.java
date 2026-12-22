package com.yunshu.zhixue.common.util;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 客户端 IP 解析（用于操作日志记录）。
 */
public final class IpUtils {

    private static final String[] PROXY_HEADERS = {
            "X-Forwarded-For", "X-Real-IP", "Proxy-Client-IP", "WL-Proxy-Client-IP"
    };

    private IpUtils() {
    }

    public static String getClientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        for (String header : PROXY_HEADERS) {
            String value = request.getHeader(header);
            if (value != null && !value.isBlank() && !"unknown".equalsIgnoreCase(value)) {
                int comma = value.indexOf(',');
                String ip = comma >= 0 ? value.substring(0, comma) : value;
                return trimToLength(ip.trim(), 45);
            }
        }
        return trimToLength(request.getRemoteAddr(), 45);
    }

    private static String trimToLength(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
