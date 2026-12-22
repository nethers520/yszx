package com.yunshu.zhixue.support.audit;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * S4 操作日志实体（对应 operation_logs 表，只读，永久保留）。
 */
@Data
@TableName("operation_logs")
public class OperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 操作人系统用户 ID（登录失败且账号不存在时为 NULL） */
    private Long operatorAdminId;

    /** 操作人账号快照（登录失败时为提交的账号） */
    private String operatorAccount;

    /** 操作人姓名快照（未知时为空字符串） */
    private String operatorName;

    /** 模块编码：auth/subject/stage/route/course/question/interview_q/student/user/role */
    private String module;

    /** 动作编码：login/create/update/delete/online/offline/enable/disable/reset_password/export/arrange/grant_permission */
    private String action;

    /** 操作对象描述 */
    private String target;

    /** 结果：success / failure */
    private String result;

    /** 来源 IP（IPv4 / IPv6） */
    private String ip;

    /** 操作时间（UTC，由数据库默认值写入） */
    private LocalDateTime createdAt;
}
