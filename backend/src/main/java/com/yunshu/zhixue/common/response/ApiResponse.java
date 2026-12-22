package com.yunshu.zhixue.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.exception.FieldErrorItem;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

/**
 * 统一响应结构（docs/design/04.API接口设计.md 2.3 节）。
 *
 * <pre>
 * 成功：{ "code": "OK", "message": "操作成功", "data": {...}, "timestamp": "..." }
 * 失败：{ "code": "VALIDATION_ERROR", "message": "参数校验失败", "data": null,
 *         "errors": [{ "field": "phone", "reason": "手机号格式不正确" }], "timestamp": "..." }
 * </pre>
 */
@Getter
public class ApiResponse<T> {

    private final String code;
    private final String message;
    private final T data;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private final List<FieldErrorItem> errors;
    private final Instant timestamp;

    private ApiResponse(String code, String message, T data, List<FieldErrorItem> errors) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.errors = errors;
        this.timestamp = Instant.now();
    }

    public static <T> ApiResponse<T> ok() {
        return ok(null);
    }

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(ErrorCode.OK.name(), ErrorCode.OK.getDefaultMessage(), data, null);
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(ErrorCode.OK.name(), message, data, null);
    }

    /** 用于 POST 创建资源成功的 201 响应（业务标记仍为 OK）。 */
    public static <T> ApiResponse<T> created(T data) {
        return new ApiResponse<>(ErrorCode.OK.name(), "创建成功", data, null);
    }

    public static <T> ApiResponse<T> error(ErrorCode errorCode) {
        return error(errorCode, errorCode.getDefaultMessage(), null);
    }

    public static <T> ApiResponse<T> error(ErrorCode errorCode, String message) {
        return error(errorCode, message, null);
    }

    public static <T> ApiResponse<T> error(ErrorCode errorCode, String message, List<FieldErrorItem> errors) {
        return new ApiResponse<>(errorCode.name(), message, null, errors);
    }
}
