package com.yunshu.zhixue.common.exception;

import lombok.Getter;

import java.util.List;

/**
 * 业务异常：由业务层抛出，由全局异常处理器转换为统一失败响应。
 */
@Getter
public class BizException extends RuntimeException {

    private final ErrorCode errorCode;
    private final List<FieldErrorItem> errors;

    public BizException(ErrorCode errorCode) {
        this(errorCode, errorCode.getDefaultMessage(), null);
    }

    public BizException(ErrorCode errorCode, String message) {
        this(errorCode, message, null);
    }

    public BizException(ErrorCode errorCode, String message, List<FieldErrorItem> errors) {
        super(message);
        this.errorCode = errorCode;
        this.errors = errors;
    }

    public static BizException of(ErrorCode errorCode, String message) {
        return new BizException(errorCode, message);
    }

    public static BizException validation(List<FieldErrorItem> errors) {
        return new BizException(ErrorCode.VALIDATION_ERROR, ErrorCode.VALIDATION_ERROR.getDefaultMessage(), errors);
    }

    public static BizException validation(String field, String reason) {
        return validation(List.of(new FieldErrorItem(field, reason)));
    }
}
