-- ============================================================================
-- 云枢智学 · 数据库建表脚本（MySQL 8.0）
-- ----------------------------------------------------------------------------
-- 设计文档：docs/design/03.数据库设计.md
-- 遵循规范：docs/rules/database-rules.md
--   1) 表名、字段名统一小写 snake_case；表名统一使用复数形式；
--   2) 主键统一命名为 id，BIGINT UNSIGNED AUTO_INCREMENT；
--   3) 禁止物理外键（不创建任何外键约束）：关联字段以 xxx_id 命名，
--      由应用层负责关联校验与业务完整性维护；
--   4) 业务唯一值使用唯一约束（UNIQUE KEY）兜底；
--   5) 时间字段统一 DATETIME(3)，以 UTC 存储，展示层转换；
--   6) 字符集 utf8mb4 / utf8mb4_0900_ai_ci，存储引擎 InnoDB；
--   7) 状态字段取值有限，含义见字段注释与设计文档第 5 章。
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `yszx`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE `yszx`;

SET NAMES utf8mb4;
SET time_zone = '+00:00';

-- ============================================================================
-- 一、内容体系（学科 / 阶段 / 学习路线 / 课程 / 刷题题目 / 面试题）
-- ============================================================================

-- T01 学科
CREATE TABLE `subjects` (
  `id`                    BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`                  VARCHAR(50)      NOT NULL COMMENT '学科名称（全局唯一）',
  `icon`                  VARCHAR(32)      NULL     DEFAULT NULL COMMENT '图标（Emoji，选填）',
  `interview_draw_count`  TINYINT UNSIGNED NOT NULL DEFAULT 5 COMMENT 'AI 面试抽题数 N（应用层校验 1~20，默认 5）',
  `sort_order`            INT              NOT NULL DEFAULT 1 COMMENT '排序号（升序）',
  `status`                VARCHAR(8)       NOT NULL DEFAULT 'off' COMMENT '状态：on=上架，off=下架（新建默认下架）',
  `created_at`            DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`            DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_subjects_name` (`name`),
  KEY `idx_subjects_status_sort` (`status`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学科';

-- T02 阶段（归属于学科，可被多条学习路线复用）
CREATE TABLE `stages` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `subject_id`   BIGINT UNSIGNED NOT NULL COMMENT '所属学科 ID（逻辑关联 subjects.id）',
  `name`         VARCHAR(50)     NOT NULL COMMENT '阶段名称（同一学科内唯一）',
  `sort_order`   INT             NOT NULL DEFAULT 1 COMMENT '学科内排序号（升序）',
  `status`       VARCHAR(8)      NOT NULL DEFAULT 'off' COMMENT '状态：on=上架，off=下架（新建默认下架）',
  `created_at`   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stages_subject_name` (`subject_id`, `name`),
  KEY `idx_stages_subject_sort` (`subject_id`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='阶段（学科下的学习单元）';

-- T03 学习路线
CREATE TABLE `learning_routes` (
  `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `subject_id`       BIGINT UNSIGNED NOT NULL COMMENT '所属学科 ID（逻辑关联 subjects.id）',
  `name`             VARCHAR(50)     NOT NULL COMMENT '路线名称',
  `icon`             VARCHAR(32)     NULL     DEFAULT NULL COMMENT '图标（Emoji，选填）',
  `cover_image_url`  VARCHAR(500)    NULL     DEFAULT NULL COMMENT '封面图地址（选填）',
  `sort_order`       INT             NOT NULL DEFAULT 1 COMMENT '排序号（升序）',
  `status`           VARCHAR(8)      NOT NULL DEFAULT 'off' COMMENT '状态：on=上架，off=下架（新建默认下架）',
  `created_at`       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  KEY `idx_routes_subject_sort` (`subject_id`, `sort_order`),
  KEY `idx_routes_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学习路线';

-- T04 学习路线-课程关联（路线内课程有序引用，同一课程可被多条路线复用）
CREATE TABLE `learning_route_courses` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `route_id`    BIGINT UNSIGNED NOT NULL COMMENT '学习路线 ID（逻辑关联 learning_routes.id）',
  `course_id`   BIGINT UNSIGNED NOT NULL COMMENT '课程 ID（逻辑关联 courses.id）',
  `sort_order`  INT             NOT NULL DEFAULT 1 COMMENT '课程在路线内的顺序号（升序）',
  `created_at`  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lrc_route_course` (`route_id`, `course_id`),
  KEY `idx_lrc_route_sort` (`route_id`, `sort_order`),
  KEY `idx_lrc_course` (`course_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学习路线-课程关联（有序引用）';

-- T05 B 站课程（1 条课程 = 1 个 B 站视频；可归属多个学科，见 T28）
CREATE TABLE `courses` (
  `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`             VARCHAR(100)    NOT NULL COMMENT '课程名称',
  `bv_id`            VARCHAR(20)     NOT NULL COMMENT 'B 站视频 BV 号（规范播放地址由服务端按 https://www.bilibili.com/video/{bv_id} 拼接）',
  `cover_image_url`  VARCHAR(500)    NULL     DEFAULT NULL COMMENT '封面图地址（选填）',
  `up_name`          VARCHAR(50)     NULL     DEFAULT NULL COMMENT 'UP 主（选填）',
  `duration`         VARCHAR(16)     NULL     DEFAULT NULL COMMENT '时长展示文本（选填，如 32:15）',
  `description`      VARCHAR(500)    NULL     DEFAULT NULL COMMENT '简介（选填）',
  `sort_order`       INT             NOT NULL DEFAULT 1 COMMENT '全局排序号（升序）',
  `status`           VARCHAR(8)      NOT NULL DEFAULT 'on' COMMENT '状态：内部保留并统一固定为 on（不再提供上下架）',
  `created_at`       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  KEY `idx_courses_sort` (`sort_order`),
  KEY `idx_courses_bv` (`bv_id`),
  KEY `idx_courses_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='B 站课程';

-- T06 刷题题目（挂在阶段下）
CREATE TABLE `questions` (
  `id`                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stage_id`          BIGINT UNSIGNED NOT NULL COMMENT '所属阶段 ID（逻辑关联 stages.id）',
  `type`              VARCHAR(8)      NOT NULL COMMENT '题型：judge=判断题，single=单选题，multi=多选题，short=简答题',
  `level`             VARCHAR(8)      NOT NULL DEFAULT 'basic' COMMENT '难度：basic=基础，advanced=进阶（新建默认 basic）',
  `stem`              TEXT            NOT NULL COMMENT '题干文本',
  `analysis`          TEXT            NOT NULL COMMENT '解析文本',
  `reference_answer`  TEXT            NULL     DEFAULT NULL COMMENT '参考答案文本（仅简答题填写；type=short 时必填）',
  `scoring_points`    TEXT            NULL     DEFAULT NULL COMMENT '评分要点文本（仅简答题填写；type=short 时必填，供 AI 批改使用）',
  `sort_order`        INT             NOT NULL DEFAULT 1 COMMENT '阶段内排序号（升序，练习取题顺序）',
  `status`           VARCHAR(8)      NOT NULL DEFAULT 'on' COMMENT '状态：内部保留并统一固定为 on（不再提供上下架）',
  `created_at`        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  KEY `idx_questions_stage_status_sort` (`stage_id`, `status`, `sort_order`),
  KEY `idx_questions_stage_type` (`stage_id`, `type`),
  KEY `idx_questions_level` (`level`),
  KEY `idx_questions_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='刷题题目';

-- T07 刷题题目选项（仅单选题、多选题有选项记录，2~6 个；判断题无选项记录）
CREATE TABLE `question_options` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `question_id`  BIGINT UNSIGNED NOT NULL COMMENT '题目 ID（逻辑关联 questions.id）',
  `option_key`   CHAR(1)         NOT NULL COMMENT '选项标识：A~F',
  `content`      VARCHAR(500)    NOT NULL COMMENT '选项文本',
  `sort_order`   INT             NOT NULL DEFAULT 1 COMMENT '展示顺序（A=1、B=2……）',
  `created_at`   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_qo_question_key` (`question_id`, `option_key`),
  KEY `idx_qo_question_sort` (`question_id`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='刷题题目选项';

-- T08 刷题题目正确答案项（判断题 1 条，option_key 取 T/F；单选题 1 条；多选题 >=2 条）
CREATE TABLE `question_answer_options` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `question_id`  BIGINT UNSIGNED NOT NULL COMMENT '题目 ID（逻辑关联 questions.id）',
  `option_key`   CHAR(1)         NOT NULL COMMENT '正确选项标识：判断题 T=正确 / F=错误；单选、多选为 A~F',
  `created_at`   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_qao_question_key` (`question_id`, `option_key`),
  KEY `idx_qao_question` (`question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='刷题题目正确答案项';

-- T09 刷题题目配图（题干、选项、解析、参考答案、评分要点均可配图，同一字段多图按顺序展示）
CREATE TABLE `question_assets` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `question_id`  BIGINT UNSIGNED NOT NULL COMMENT '题目 ID（逻辑关联 questions.id）',
  `field_type`   VARCHAR(16)     NOT NULL COMMENT '所属字段：stem=题干，option=选项，analysis=解析，reference=简答参考答案，points=简答评分要点',
  `option_key`   CHAR(1)         NULL     DEFAULT NULL COMMENT '所属选项标识（仅 field_type=option 时填写，对应 question_options.option_key）',
  `image_url`    VARCHAR(500)    NOT NULL COMMENT '图片地址（相对路径或 URL，jpg/jpeg/png/webp，<=2MB）',
  `sort_order`   INT             NOT NULL DEFAULT 1 COMMENT '同一字段内图片展示顺序（升序）',
  `created_at`   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (`id`),
  KEY `idx_qa_question_field` (`question_id`, `field_type`, `option_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='刷题题目配图';

-- T10 面试题（挂在学科下）
CREATE TABLE `interview_questions` (
  `id`                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `subject_id`        BIGINT UNSIGNED NOT NULL COMMENT '所属学科 ID（逻辑关联 subjects.id）',
  `content`           TEXT            NOT NULL COMMENT '题目内容文本',
  `reference_points`  TEXT            NOT NULL COMMENT '参考答案要点（评分完成后展示于面试报告）',
  `scoring_points`    TEXT            NOT NULL COMMENT '评分要点（供 AI 评分使用）',
  `status`           VARCHAR(8)      NOT NULL DEFAULT 'on' COMMENT '状态：内部保留并统一固定为 on（不再提供上下架）',
  `created_at`        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  KEY `idx_iq_subject_status` (`subject_id`, `status`),
  KEY `idx_iq_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='面试题';

-- T11 面试题配图（题目内容配图）
CREATE TABLE `interview_question_assets` (
  `id`                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `interview_question_id` BIGINT UNSIGNED NOT NULL COMMENT '面试题 ID（逻辑关联 interview_questions.id）',
  `image_url`             VARCHAR(500)    NOT NULL COMMENT '图片地址（jpg/jpeg/png/webp，<=2MB）',
  `sort_order`            INT             NOT NULL DEFAULT 1 COMMENT '图片展示顺序（升序）',
  `created_at`            DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (`id`),
  KEY `idx_iqa_question` (`interview_question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='面试题配图';

-- ============================================================================
-- 二、账号、后台用户与权限（RBAC）
-- ============================================================================

-- T12 学员（独立账号体系，与后台系统用户隔离）
CREATE TABLE `students` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `phone`          VARCHAR(20)     NOT NULL COMMENT '手机号（登录账号，全局唯一，不可自行修改）',
  `password_hash`  VARCHAR(100)    NOT NULL COMMENT '密码哈希（BCrypt，禁止明文存储）',
  `nickname`       VARCHAR(30)     NOT NULL COMMENT '昵称',
  `avatar_url`     VARCHAR(500)    NULL     DEFAULT NULL COMMENT '头像地址（NULL 表示使用系统默认头像）',
  `status`         VARCHAR(16)     NOT NULL DEFAULT 'enabled' COMMENT '账号状态：enabled=启用，disabled=禁用（禁用后不可登录且会话失效）',
  `last_login_at`  DATETIME(3)     NULL     DEFAULT NULL COMMENT '最近登录时间（UTC）',
  `created_at`     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '注册时间（UTC）',
  `updated_at`     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_students_phone` (`phone`),
  KEY `idx_students_status_created` (`status`, `created_at`),
  KEY `idx_students_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员';

-- T13 系统用户（后台人员，独立账号体系）
CREATE TABLE `admin_users` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `account`        VARCHAR(20)     NOT NULL COMMENT '登录账号（全局唯一，创建后不可修改）',
  `password_hash`  VARCHAR(100)    NOT NULL COMMENT '密码哈希（BCrypt，禁止明文存储）',
  `name`           VARCHAR(30)     NOT NULL COMMENT '姓名',
  `is_builtin`     TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否内置超级管理员账号：1=是（不可删除、不可禁用），0=否',
  `status`         VARCHAR(16)     NOT NULL DEFAULT 'enabled' COMMENT '账号状态：enabled=启用，disabled=禁用',
  `last_login_at`  DATETIME(3)     NULL     DEFAULT NULL COMMENT '最近登录时间（UTC）',
  `created_at`     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_admin_users_account` (`account`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统用户（后台人员）';

-- T14 角色
CREATE TABLE `roles` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`         VARCHAR(30)     NOT NULL COMMENT '角色名称（全局唯一）',
  `description`  VARCHAR(200)    NULL     DEFAULT NULL COMMENT '描述',
  `is_builtin`   TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否内置：1=超级管理员（不可删除、不可修改权限），0=自定义角色',
  `created_at`   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_roles_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色';

-- T15 权限点（后台菜单 + 操作功能点，初始化预置，不提供增删）
CREATE TABLE `permissions` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `code`         VARCHAR(40)     NOT NULL COMMENT '权限点编码：{module_key}:{action_key}，如 subject:add',
  `module_key`   VARCHAR(20)     NOT NULL COMMENT '模块编码',
  `module_name`  VARCHAR(30)     NOT NULL COMMENT '模块名称（展示用）',
  `action_key`   VARCHAR(20)     NOT NULL COMMENT '操作编码',
  `action_name`  VARCHAR(20)     NOT NULL COMMENT '操作名称（展示用）',
  `sort_order`   INT             NOT NULL DEFAULT 1 COMMENT '展示顺序（升序）',
  `created_at`   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_permissions_code` (`code`),
  KEY `idx_permissions_module` (`module_key`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='权限点';

-- T16 系统用户-角色关联（支持多角色，最终权限为并集）
CREATE TABLE `admin_user_roles` (
  `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `admin_user_id`   BIGINT UNSIGNED NOT NULL COMMENT '系统用户 ID（逻辑关联 admin_users.id）',
  `role_id`         BIGINT UNSIGNED NOT NULL COMMENT '角色 ID（逻辑关联 roles.id）',
  `created_at`      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_aur_user_role` (`admin_user_id`, `role_id`),
  KEY `idx_aur_role` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统用户-角色关联';

-- T17 角色-权限关联
CREATE TABLE `role_permissions` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_id`        BIGINT UNSIGNED NOT NULL COMMENT '角色 ID（逻辑关联 roles.id）',
  `permission_id`  BIGINT UNSIGNED NOT NULL COMMENT '权限点 ID（逻辑关联 permissions.id）',
  `created_at`     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rp_role_permission` (`role_id`, `permission_id`),
  KEY `idx_rp_permission` (`permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色-权限关联';

-- ============================================================================
-- 三、学习记录、刷题练习与错题本
-- ============================================================================

-- T18 课程完成记录（学员 + 课程唯一；取消已学完即删除记录）
CREATE TABLE `course_completions` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `student_id`    BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（逻辑关联 students.id）',
  `course_id`     BIGINT UNSIGNED NOT NULL COMMENT '课程 ID（逻辑关联 courses.id）',
  `completed_at`  DATETIME(3)     NOT NULL COMMENT '标记已学完时间（UTC）',
  `created_at`    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cc_student_course` (`student_id`, `course_id`),
  KEY `idx_cc_course` (`course_id`),
  KEY `idx_cc_student_completed` (`student_id`, `completed_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程完成记录';

-- T19 最近学习记录（学员 + 课程唯一，记录最近一次点击跳转或标记完成的时间）
CREATE TABLE `recent_learnings` (
  `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `student_id`       BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（逻辑关联 students.id）',
  `course_id`        BIGINT UNSIGNED NOT NULL COMMENT '课程 ID（逻辑关联 courses.id）',
  `last_learned_at`  DATETIME(3)     NOT NULL COMMENT '最近学习时间（UTC）',
  `created_at`       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rl_student_course` (`student_id`, `course_id`),
  KEY `idx_rl_course` (`course_id`),
  KEY `idx_rl_student_time` (`student_id`, `last_learned_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='最近学习记录';

-- T20 练习记录（普通练习与错题重练的会话；finished_at 为空表示未完成，不计入已完成练习展示）
CREATE TABLE `practices` (
  `id`             BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
  `student_id`     BIGINT UNSIGNED  NOT NULL COMMENT '学员 ID（逻辑关联 students.id）',
  `stage_id`       BIGINT UNSIGNED  NULL     DEFAULT NULL COMMENT '练习阶段 ID（逻辑关联 stages.id；普通练习必填，错题重练为 NULL）',
  `mode`           VARCHAR(8)       NOT NULL DEFAULT 'normal' COMMENT '练习模式：normal=普通阶段练习，wrong=错题重练',
  `total_count`    SMALLINT UNSIGNED NOT NULL COMMENT '本次练习题目总数（发起练习时快照阶段上架题目数）',
  `correct_count`  SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '本次练习答对题数',
  `started_at`     DATETIME(3)      NOT NULL COMMENT '开始时间（UTC）',
  `finished_at`    DATETIME(3)      NULL     DEFAULT NULL COMMENT '完成时间（UTC；NULL 表示中途退出未完成）',
  `created_at`     DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`     DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  KEY `idx_practices_student_stage_finished` (`student_id`, `stage_id`, `finished_at`),
  KEY `idx_practices_student_finished` (`student_id`, `finished_at`),
  KEY `idx_practices_stage` (`stage_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='练习记录';

-- T21 作答记录（每提交一道题产生一条记录，永久保留）
CREATE TABLE `answers` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `student_id`   BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（逻辑关联 students.id）',
  `practice_id`  BIGINT UNSIGNED NOT NULL COMMENT '所属练习 ID（逻辑关联 practices.id）',
  `question_id`  BIGINT UNSIGNED NOT NULL COMMENT '题目 ID（逻辑关联 questions.id）',
  `result`       VARCHAR(8)      NOT NULL COMMENT '判定结果：correct=答对，wrong=答错（简答题仅 AI 判定「正确」为 correct）',
  `ai_judge`     VARCHAR(8)      NULL     DEFAULT NULL COMMENT '简答题 AI 三档判定：correct=正确，partial=部分正确，wrong=错误；客观题为 NULL',
  `ai_comment`   TEXT            NULL     DEFAULT NULL COMMENT '简答题 AI 点评；客观题为 NULL',
  `answer_text`  TEXT            NULL     DEFAULT NULL COMMENT '学员作答文本（仅简答题填写；客观题作答选项见 answer_selected_options）',
  `answered_at`  DATETIME(3)     NOT NULL COMMENT '作答提交时间（UTC）',
  `created_at`   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (`id`),
  KEY `idx_answers_student_time` (`student_id`, `answered_at`),
  KEY `idx_answers_question` (`question_id`),
  KEY `idx_answers_practice` (`practice_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='作答记录';

-- T22 作答所选选项（仅客观题：判断/单选 1 条，多选 >=1 条）
CREATE TABLE `answer_selected_options` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `answer_id`   BIGINT UNSIGNED NOT NULL COMMENT '作答记录 ID（逻辑关联 answers.id）',
  `option_key`  CHAR(1)         NOT NULL COMMENT '学员所选项标识：判断题 T/F；单选、多选为 A~F',
  `created_at`  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_aso_answer_key` (`answer_id`, `option_key`),
  KEY `idx_aso_answer` (`answer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='作答所选选项';

-- T23 错题记录（学员 + 题目唯一；移出为状态变更，不删除记录）
CREATE TABLE `wrong_questions` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `student_id`     BIGINT UNSIGNED NOT NULL COMMENT '学员 ID（逻辑关联 students.id）',
  `question_id`    BIGINT UNSIGNED NOT NULL COMMENT '题目 ID（逻辑关联 questions.id）',
  `wrong_count`    INT UNSIGNED    NOT NULL DEFAULT 1 COMMENT '累计答错次数（每次答错 +1）',
  `last_wrong_at`  DATETIME(3)     NOT NULL COMMENT '最近答错时间（UTC）',
  `status`         VARCHAR(8)      NOT NULL DEFAULT 'active' COMMENT '状态：active=在错题本，removed=已移出',
  `removed_by`     VARCHAR(8)      NULL     DEFAULT NULL COMMENT '移出方式：auto=答对自动移出，manual=手动移除；status=active 时为 NULL',
  `removed_at`     DATETIME(3)     NULL     DEFAULT NULL COMMENT '移出时间（UTC）；status=active 时为 NULL',
  `created_at`     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '首次收录时间（UTC）',
  `updated_at`     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_wq_student_question` (`student_id`, `question_id`),
  KEY `idx_wq_student_status` (`student_id`, `status`),
  KEY `idx_wq_question` (`question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='错题记录';

-- ============================================================================
-- 四、AI 面试
-- ============================================================================

-- T24 面试记录（状态机：ongoing -> scoring -> done / failed；ongoing 超时或放弃 -> expired）
CREATE TABLE `interviews` (
  `id`            BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
  `student_id`    BIGINT UNSIGNED  NOT NULL COMMENT '学员 ID（逻辑关联 students.id）',
  `subject_id`    BIGINT UNSIGNED  NOT NULL COMMENT '面试学科 ID（逻辑关联 subjects.id）',
  `status`        VARCHAR(10)      NOT NULL DEFAULT 'ongoing' COMMENT '状态：ongoing=进行中，scoring=评分中，done=已完成，failed=评分失败，expired=已过期未完成',
  `started_at`    DATETIME(3)      NOT NULL COMMENT '开始时间（UTC）',
  `expire_at`     DATETIME(3)      NOT NULL COMMENT '过期时间（UTC；开始时间 + 24 小时；超过后进行中记录自动标记 expired）',
  `submitted_at`  DATETIME(3)      NULL     DEFAULT NULL COMMENT '提交时间（UTC；尚未提交为 NULL）',
  `finished_at`   DATETIME(3)      NULL     DEFAULT NULL COMMENT '评分结束时间（UTC；done/failed 时填写）',
  `total_score`   TINYINT UNSIGNED NULL     DEFAULT NULL COMMENT '总分（0~100，各题得分平均值四舍五入；done 时填写）',
  `grade`         VARCHAR(12)      NULL     DEFAULT NULL COMMENT '等级：excellent=优秀（>=85），good=良好（70~84），pass=合格（60~69），weak=待提升（<60）',
  `summary`       TEXT             NULL     DEFAULT NULL COMMENT '综合评语与学习建议（done 时填写）',
  `fail_reason`   VARCHAR(500)     NULL     DEFAULT NULL COMMENT '评分失败原因（failed 时填写）',
  `created_at`    DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`    DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  KEY `idx_iv_student_started` (`student_id`, `started_at`),
  KEY `idx_iv_student_subject_status` (`student_id`, `subject_id`, `status`),
  KEY `idx_iv_status_expire` (`status`, `expire_at`),
  KEY `idx_iv_status` (`status`),
  KEY `idx_iv_submitted_at` (`submitted_at`),
  KEY `idx_iv_subject` (`subject_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 面试记录';

-- T25 面试题目明细（一场面试抽中的题目、顺序、草稿答案、单题得分与点评）
CREATE TABLE `interview_question_items` (
  `id`                    BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
  `interview_id`          BIGINT UNSIGNED  NOT NULL COMMENT '面试记录 ID（逻辑关联 interviews.id）',
  `interview_question_id` BIGINT UNSIGNED  NOT NULL COMMENT '面试题 ID（逻辑关联 interview_questions.id）',
  `seq`                   TINYINT UNSIGNED NOT NULL COMMENT '题目在本场面试中的顺序号（从 1 开始）',
  `answer_text`           TEXT             NULL     DEFAULT NULL COMMENT '学员作答文本（草稿随作答自动保存；提交后锁定）',
  `score`                 TINYINT UNSIGNED NULL     DEFAULT NULL COMMENT '单题得分（0~100；评分成功后填写）',
  `comment`               TEXT             NULL     DEFAULT NULL COMMENT '单题点评（评分成功后填写）',
  `created_at`            DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`            DATETIME(3)      NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_iqi_interview_seq` (`interview_id`, `seq`),
  UNIQUE KEY `uk_iqi_interview_question` (`interview_id`, `interview_question_id`),
  KEY `idx_iqi_question` (`interview_question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='面试题目明细';

-- ============================================================================
-- 五、审计日志
-- ============================================================================

-- T26 操作日志（记录后台登录成功/失败及全部写操作；导出 / 批量删除 / 一键删除仅内置超级管理员可操作）
CREATE TABLE `operation_logs` (
  `id`                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `operator_admin_id`  BIGINT UNSIGNED NULL     DEFAULT NULL COMMENT '操作人系统用户 ID（逻辑关联 admin_users.id；登录失败且账号不存在时为 NULL）',
  `operator_account`   VARCHAR(50)     NOT NULL COMMENT '操作人账号快照（登录失败时为提交的账号）',
  `operator_name`      VARCHAR(50)     NOT NULL DEFAULT '' COMMENT '操作人姓名快照（未知时为空字符串）',
  `module`             VARCHAR(20)     NOT NULL COMMENT '所属模块编码：auth/subject/stage/route/course/question/interview_q/student/user/role/setting/log',
  `action`             VARCHAR(20)     NOT NULL COMMENT '操作类型编码：login/create/update/delete/online/offline/enable/disable/reset_password/export/import/arrange/grant_permission/clear',
  `target`             VARCHAR(255)    NULL     DEFAULT NULL COMMENT '操作对象描述（如：学科「Java 开发」）',
  `result`             VARCHAR(8)      NOT NULL COMMENT '操作结果：success=成功，failure=失败',
  `ip`                 VARCHAR(45)     NULL     DEFAULT NULL COMMENT '来源 IP（IPv4 / IPv6）',
  `created_at`         DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '操作时间（UTC）',
  PRIMARY KEY (`id`),
  KEY `idx_logs_created` (`created_at`),
  KEY `idx_logs_account` (`operator_account`, `created_at`),
  KEY `idx_logs_module_action` (`module`, `action`),
  KEY `idx_logs_result` (`result`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作日志（导出/删除仅内置超级管理员可操作）';

-- ============================================================================
-- 六、系统设置
-- ============================================================================

-- T27 系统设置（单行配置，固定 id=1；平台名称、平台描述、Logo、默认头像）
CREATE TABLE `system_settings` (
  `id`                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键（单行配置固定为 1）',
  `platform_name`         VARCHAR(50)     NOT NULL DEFAULT '云枢智学' COMMENT '平台名称（显示在浏览器标题和页面 Logo 旁）',
  `platform_description`  VARCHAR(255)    NULL     DEFAULT NULL COMMENT '平台描述',
  `logo_url`              VARCHAR(500)    NULL     DEFAULT NULL COMMENT '平台 Logo 图片地址（NULL 表示使用默认渐变图标）',
  `default_avatar_url`    VARCHAR(500)    NULL     DEFAULT NULL COMMENT '默认头像图片地址（用户未设置头像时显示）',
  `created_at`            DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  `updated_at`            DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC）',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统设置（单行配置，id 固定为 1）';

-- T28 课程-学科关联（一门课程可归属多个学科，至少归属一个）
CREATE TABLE `course_subjects` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `course_id`   BIGINT UNSIGNED NOT NULL COMMENT '课程 ID（逻辑关联 courses.id）',
  `subject_id`  BIGINT UNSIGNED NOT NULL COMMENT '学科 ID（逻辑关联 subjects.id）',
  `created_at`  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cs_course_subject` (`course_id`, `subject_id`),
  KEY `idx_cs_subject` (`subject_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程-学科关联（多对多）';

-- ============================================================================
-- 七、初始化基础数据
--   1) 权限点：PRD 附录 A 的 11 个模块、49 个权限点（与第一阶段模块一一对应）；
--   2) 内置角色「超级管理员」（id=1，is_builtin=1），初始关联全部权限点；
--   3) 初始超级管理员账号由部署初始化流程创建（密码经 BCrypt 加密后写入，
--      通过环境变量 / 初始化配置注入），本脚本不写入任何明文或默认密码；
--   4) 系统设置默认配置行（id=1，平台名称默认「云枢智学」）。
-- ============================================================================

INSERT INTO `roles` (`id`, `name`, `description`, `is_builtin`, `created_at`, `updated_at`) VALUES
(1, '超级管理员', '内置角色，拥有全部后台权限，不可修改或删除', 1, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3));

INSERT INTO `permissions` (`id`, `code`, `module_key`, `module_name`, `action_key`, `action_name`, `sort_order`, `created_at`) VALUES
(1,  'dashboard:view',    'dashboard',   '数据看板',     'view',           '查看',       1,  UTC_TIMESTAMP(3)),
(2,  'subject:view',      'subject',     '学科管理',     'view',           '查看',       2,  UTC_TIMESTAMP(3)),
(3,  'subject:add',       'subject',     '学科管理',     'add',            '新增',       3,  UTC_TIMESTAMP(3)),
(4,  'subject:edit',      'subject',     '学科管理',     'edit',           '编辑',       4,  UTC_TIMESTAMP(3)),
(5,  'subject:delete',    'subject',     '学科管理',     'delete',         '删除',       5,  UTC_TIMESTAMP(3)),
(6,  'subject:toggle',    'subject',     '学科管理',     'toggle',         '上架/下架',  6,  UTC_TIMESTAMP(3)),
(7,  'stage:view',        'stage',       '阶段管理',     'view',           '查看',       7,  UTC_TIMESTAMP(3)),
(8,  'stage:add',         'stage',       '阶段管理',     'add',            '新增',       8,  UTC_TIMESTAMP(3)),
(9,  'stage:edit',        'stage',       '阶段管理',     'edit',           '编辑',       9,  UTC_TIMESTAMP(3)),
(10, 'stage:delete',      'stage',       '阶段管理',     'delete',         '删除',       10, UTC_TIMESTAMP(3)),
(11, 'stage:toggle',      'stage',       '阶段管理',     'toggle',         '上架/下架',  11, UTC_TIMESTAMP(3)),
(12, 'route:view',        'route',       '学习路线管理', 'view',           '查看',       12, UTC_TIMESTAMP(3)),
(13, 'route:add',         'route',       '学习路线管理', 'add',            '新增',       13, UTC_TIMESTAMP(3)),
(14, 'route:edit',        'route',       '学习路线管理', 'edit',           '编辑',       14, UTC_TIMESTAMP(3)),
(15, 'route:delete',      'route',       '学习路线管理', 'delete',         '删除',       15, UTC_TIMESTAMP(3)),
(16, 'route:toggle',      'route',       '学习路线管理', 'toggle',         '上架/下架',  16, UTC_TIMESTAMP(3)),
(17, 'route:arrange',     'route',       '学习路线管理', 'arrange',        '阶段编排',   17, UTC_TIMESTAMP(3)),
(18, 'course:view',       'course',      'B 站课程库',   'view',           '查看',       18, UTC_TIMESTAMP(3)),
(19, 'course:add',        'course',      'B 站课程库',   'add',            '新增',       19, UTC_TIMESTAMP(3)),
(20, 'course:edit',       'course',      'B 站课程库',   'edit',           '编辑',       20, UTC_TIMESTAMP(3)),
(21, 'course:delete',     'course',      'B 站课程库',   'delete',         '删除',       21, UTC_TIMESTAMP(3)),
(22, 'course:toggle',     'course',      'B 站课程库',   'toggle',         '上架/下架',  22, UTC_TIMESTAMP(3)),
(23, 'question:view',     'question',    '刷题题库',     'view',           '查看',       23, UTC_TIMESTAMP(3)),
(24, 'question:add',      'question',    '刷题题库',     'add',            '新增',       24, UTC_TIMESTAMP(3)),
(25, 'question:edit',     'question',    '刷题题库',     'edit',           '编辑',       25, UTC_TIMESTAMP(3)),
(26, 'question:delete',   'question',    '刷题题库',     'delete',         '删除',       26, UTC_TIMESTAMP(3)),
(27, 'question:toggle',   'question',    '刷题题库',     'toggle',         '上架/下架',  27, UTC_TIMESTAMP(3)),
(28, 'interview_q:view',  'interview_q', '面试题库',     'view',           '查看',       28, UTC_TIMESTAMP(3)),
(29, 'interview_q:add',   'interview_q', '面试题库',     'add',            '新增',       29, UTC_TIMESTAMP(3)),
(30, 'interview_q:edit',  'interview_q', '面试题库',     'edit',           '编辑',       30, UTC_TIMESTAMP(3)),
(31, 'interview_q:delete','interview_q', '面试题库',     'delete',         '删除',       31, UTC_TIMESTAMP(3)),
(32, 'interview_q:toggle','interview_q', '面试题库',     'toggle',         '上架/下架',  32, UTC_TIMESTAMP(3)),
(33, 'student:view',      'student',     '学员管理',     'view',           '查看',       33, UTC_TIMESTAMP(3)),
(34, 'student:detail',    'student',     '学员管理',     'detail',         '查看详情',   34, UTC_TIMESTAMP(3)),
(35, 'student:toggle',    'student',     '学员管理',     'toggle',         '启用/禁用',  35, UTC_TIMESTAMP(3)),
(36, 'student:reset',     'student',     '学员管理',     'reset',          '重置密码',   36, UTC_TIMESTAMP(3)),
(37, 'student:export',    'student',     '学员管理',     'export',         '导出',       37, UTC_TIMESTAMP(3)),
(38, 'user:view',         'user',        '系统用户管理', 'view',           '查看',       38, UTC_TIMESTAMP(3)),
(39, 'user:add',          'user',        '系统用户管理', 'add',            '新增',       39, UTC_TIMESTAMP(3)),
(40, 'user:edit',         'user',        '系统用户管理', 'edit',           '编辑',       40, UTC_TIMESTAMP(3)),
(41, 'user:delete',       'user',        '系统用户管理', 'delete',         '删除',       41, UTC_TIMESTAMP(3)),
(42, 'user:toggle',       'user',        '系统用户管理', 'toggle',         '启用/禁用',  42, UTC_TIMESTAMP(3)),
(43, 'user:reset',        'user',        '系统用户管理', 'reset',          '重置密码',   43, UTC_TIMESTAMP(3)),
(44, 'role:view',         'role',        '角色管理',     'view',           '查看',       44, UTC_TIMESTAMP(3)),
(45, 'role:add',          'role',        '角色管理',     'add',            '新增',       45, UTC_TIMESTAMP(3)),
(46, 'role:edit',         'role',        '角色管理',     'edit',           '编辑',       46, UTC_TIMESTAMP(3)),
(47, 'role:delete',       'role',        '角色管理',     'delete',         '删除',       47, UTC_TIMESTAMP(3)),
(48, 'role:perm',         'role',        '角色管理',     'perm',           '配置权限',   48, UTC_TIMESTAMP(3)),
(49, 'log:view',          'log',         '操作日志',     'view',           '查看',       49, UTC_TIMESTAMP(3));

-- 内置超级管理员角色初始关联全部权限点
INSERT INTO `role_permissions` (`role_id`, `permission_id`, `created_at`)
SELECT 1, `id`, UTC_TIMESTAMP(3) FROM `permissions`;

-- 系统设置默认配置（单行，id 固定为 1）
INSERT INTO `system_settings` (`id`, `platform_name`, `platform_description`, `logo_url`, `default_avatar_url`, `created_at`, `updated_at`) VALUES
(1, '云枢智学', NULL, NULL, NULL, UTC_TIMESTAMP(3), UTC_TIMESTAMP(3));
