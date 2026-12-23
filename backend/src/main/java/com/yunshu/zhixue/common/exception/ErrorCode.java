package com.yunshu.zhixue.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 统一业务错误码（与 docs/design/04.API接口设计.md 第 9 章一致）。
 *
 * <p>约定：枚举名即响应体中的 {@code code}；{@code httpStatus} 为对应的 HTTP 状态码；
 * {@code defaultMessage} 为可直接展示给用户的中文提示。</p>
 */
@Getter
public enum ErrorCode {

    OK(HttpStatus.OK, "操作成功"),

    // ---------- 400 ----------
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "参数校验失败"),
    OLD_PASSWORD_INCORRECT(HttpStatus.BAD_REQUEST, "原密码不正确"),
    INVALID_BILIBILI_LINK(HttpStatus.BAD_REQUEST, "无法识别 B 站视频链接或 BV 号"),
    FILE_TYPE_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "仅支持 jpg / jpeg / png / webp 格式的图片"),
    FILE_TOO_LARGE(HttpStatus.BAD_REQUEST, "图片大小不能超过 2MB"),
    QUESTION_NOT_IN_PRACTICE(HttpStatus.BAD_REQUEST, "题目不属于本次练习"),
    INTERVIEW_NOT_COMPLETED(HttpStatus.BAD_REQUEST, "还有未作答题目，全部作答后才能提交"),

    // ---------- 401 ----------
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "登录已失效，请重新登录"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "账号或密码错误"),

    // ---------- 403 ----------
    FORBIDDEN(HttpStatus.FORBIDDEN, "没有访问该功能的权限"),
    ACCOUNT_DISABLED(HttpStatus.FORBIDDEN, "账号已被禁用"),

    // ---------- 404 ----------
    STUDENT_NOT_FOUND(HttpStatus.NOT_FOUND, "学员不存在"),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "系统用户不存在"),
    ROLE_NOT_FOUND(HttpStatus.NOT_FOUND, "角色不存在"),
    SUBJECT_NOT_FOUND(HttpStatus.NOT_FOUND, "学科不存在或已下架"),
    STAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "阶段不存在或已下架"),
    ROUTE_NOT_FOUND(HttpStatus.NOT_FOUND, "学习路线不存在或已下架"),
    COURSE_NOT_FOUND(HttpStatus.NOT_FOUND, "课程不存在或已下架"),
    QUESTION_NOT_FOUND(HttpStatus.NOT_FOUND, "题目不存在"),
    INTERVIEW_QUESTION_NOT_FOUND(HttpStatus.NOT_FOUND, "面试题不存在"),
    PRACTICE_NOT_FOUND(HttpStatus.NOT_FOUND, "练习记录不存在"),
    WRONG_QUESTION_NOT_FOUND(HttpStatus.NOT_FOUND, "错题记录不存在"),
    INTERVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, "面试记录不存在"),
    INTERVIEW_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "面试题目不存在"),

    // ---------- 409 ----------
    STUDENT_PHONE_EXISTS(HttpStatus.CONFLICT, "该手机号已注册，请直接登录"),
    ACCOUNT_EXISTS(HttpStatus.CONFLICT, "账号已存在"),
    SUBJECT_NAME_EXISTS(HttpStatus.CONFLICT, "学科名称已存在"),
    STAGE_NAME_EXISTS(HttpStatus.CONFLICT, "同一学科下已存在同名阶段"),
    ROLE_NAME_EXISTS(HttpStatus.CONFLICT, "角色名称已存在"),
    SUBJECT_IN_USE(HttpStatus.CONFLICT, "该学科下存在内容或学员记录，不能删除，请改为下架"),
    STAGE_IN_USE(HttpStatus.CONFLICT, "该阶段下存在内容或学习记录，不能删除，请改为下架"),
    COURSE_IN_USE(HttpStatus.CONFLICT, "该课程已被学员学习或被学习路线引用，不能删除，请改为下架"),
    QUESTION_IN_USE(HttpStatus.CONFLICT, "该题目已有学员作答或错题记录，不能删除，请改为下架"),
    INTERVIEW_QUESTION_IN_USE(HttpStatus.CONFLICT, "该面试题已被面试记录引用，不能删除，请改为下架"),
    ROLE_IN_USE(HttpStatus.CONFLICT, "仍有系统用户绑定该角色，请先解除绑定后再删除"),
    BUILTIN_ROLE_PROTECTED(HttpStatus.CONFLICT, "内置超级管理员角色不可修改或删除"),
    BUILTIN_USER_PROTECTED(HttpStatus.CONFLICT, "内置超级管理员账号受保护，不可修改或删除"),
    CANNOT_OPERATE_SELF(HttpStatus.CONFLICT, "不能对当前登录账号执行该操作"),
    NO_PRACTICE_QUESTIONS(HttpStatus.CONFLICT, "该阶段暂无上架题目，暂不能开始练习"),
    NO_WRONG_QUESTIONS(HttpStatus.CONFLICT, "当前没有可重练的错题"),
    QUESTION_ALREADY_ANSWERED(HttpStatus.CONFLICT, "该题已提交，不能重复作答"),
    INVALID_PRACTICE_STATE(HttpStatus.CONFLICT, "本次练习已结束"),
    PRACTICE_NOT_FINISHED(HttpStatus.CONFLICT, "练习尚未完成"),
    NO_AVAILABLE_INTERVIEW_QUESTIONS(HttpStatus.CONFLICT, "该学科暂无可面试题目"),
    INTERVIEW_ONGOING_EXISTS(HttpStatus.CONFLICT, "该学科存在进行中的面试，请选择继续作答或放弃并重新开始"),
    INVALID_INTERVIEW_STATE(HttpStatus.CONFLICT, "当前面试状态不支持该操作"),
    INTERVIEW_EXPIRED(HttpStatus.CONFLICT, "该场面试已超过 24 小时未提交，已标记为已过期未完成"),

    // ---------- 5xx ----------
    AI_SERVICE_ERROR(HttpStatus.BAD_GATEWAY, "批改失败，请重试"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "系统繁忙，请稍后重试"),

    // ---------- 框架级通用错误（非业务错误码，用于未匹配路由 / 方法 / 媒体类型等） ----------
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁，请稍后重试"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "请求方法不支持"),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "不支持的请求内容类型"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "请求的资源不存在");

    private final HttpStatus httpStatus;
    private final String defaultMessage;

    ErrorCode(HttpStatus httpStatus, String defaultMessage) {
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }
}
