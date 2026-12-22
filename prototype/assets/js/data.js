/* ==========================================================
   云枢智学 · 演示数据 + 本地存储 Store + 模拟 AI 评分
   （纯前端原型：数据保存在浏览器 localStorage，无服务端逻辑）
   ========================================================== */
(function () {
  const U = window.U;
  const KEY = 'ysxx_proto_db_v4';
  const SKEY_STU = 'ysxx_proto_stu_session';
  const SKEY_ADM = 'ysxx_proto_adm_session';

  const AVATARS = ['🦊', '🐼', '🐯', '🐨', '🦉', '🐳', '🐙', '🦄', '🐸', '🐹', '🐰', '🐻'];

  /* ========================================================
     模拟 AI：简答题批改 / 面试统一评分
     ======================================================== */
  function tokenize(points) {
    return String(points || '').split(/[、，,；;。.\s\/]+/).map(function (s) { return s.trim(); }).filter(function (s) { return s.length >= 2; });
  }

  function mockGradeShort(q, text) {
    const kws = tokenize(q.points);
    const ans = String(text || '').trim();
    const hits = kws.filter(function (k) { return ans.indexOf(k) >= 0; });
    const miss = kws.filter(function (k) { return hits.indexOf(k) < 0; });
    const ratio = kws.length ? hits.length / kws.length : (ans.length >= 40 ? 0.8 : 0.3);
    let judge, comment;
    if (ratio >= 0.6 || (hits.length >= 2 && ans.length >= 80 && ratio >= 0.4)) {
      judge = '正确';
      comment = '回答覆盖了主要评分要点' + (hits.length ? '（' + hits.join('、') + '）' : '') + '，表述清晰。' +
        (miss.length ? '还可补充：' + miss.join('、') + '。' : '');
    } else if (ratio >= 0.25 || ans.length >= 30 || hits.length >= 1) {
      judge = '部分正确';
      comment = hits.length
        ? '回答提到了「' + hits.join('、') + '」等要点，但还不够全面，建议补充：' + (miss.join('、') || '对要点的完整表述') + '。'
        : '回答方向基本正确，但未命中关键要点，建议对照参考答案完善：' + (miss.join('、') || '参考答案') + '。';
    } else {
      judge = '错误';
      comment = '回答未覆盖评分要点，建议重点复习：' + (miss.join('、') || '参考答案') + '。';
    }
    return { judge: judge, comment: comment };
  }

  function scoreInterview(iv, iqs, subjectName) {
    const qs = iv.questionIds.map(function (id) { return iqs.find(function (q) { return q.id === id; }); }).filter(Boolean);
    const details = qs.map(function (q) {
      const ans = String(iv.answers[q.id] || '').trim();
      const kws = tokenize(q.points);
      const hits = kws.filter(function (k) { return ans.indexOf(k) >= 0; });
      const miss = kws.filter(function (k) { return hits.indexOf(k) < 0; });
      const ratio = kws.length ? hits.length / kws.length : 0;
      const lenScore = Math.min(ans.length, 150) / 150;
      let score = Math.round(ratio * 70 + lenScore * 30);
      score = Math.max(8, Math.min(98, score));
      let comment;
      if (score >= 80) {
        comment = '回答要点完整、条理清晰，' + (miss.length ? '可进一步补充：' + miss.join('、') + '。' : '覆盖了全部核心要点，表现出色。');
      } else if (score >= 60) {
        comment = '回答覆盖了「' + (hits.join('、') || '部分思路') + '」，但还不够全面' + (miss.length ? '，建议补充：' + miss.join('、') + '。' : '。');
      } else if (score >= 35) {
        comment = '回答方向基本正确，但关键要点缺失较多，建议重点复习：' + (miss.join('、') || q.points) + '。';
      } else {
        comment = '回答内容较少，未能覆盖评分要点。建议结合参考答案重新梳理：' + (miss.join('、') || q.points) + '。';
      }
      return { qid: q.id, answer: ans, score: score, comment: comment, reference: q.reference, points: q.points };
    });
    const total = details.length ? Math.round(details.reduce(function (a, d) { return a + d.score; }, 0) / details.length) : 0;
    const grade = total >= 85 ? '优秀' : total >= 70 ? '良好' : total >= 60 ? '合格' : '待提升';
    let summary = '本次「' + subjectName + '」模拟面试共 ' + details.length + ' 道题，总分 ' + total + ' 分，评级「' + grade + '」。';
    if (details.length) {
      const sorted = details.slice().sort(function (a, b) { return a.score - b.score; });
      const weak = sorted[0], best = sorted[sorted.length - 1];
      summary += '第 ' + (details.indexOf(best) + 1) + ' 题表现最好（' + best.score + ' 分）；第 ' + (details.indexOf(weak) + 1) + ' 题相对薄弱（' + weak.score + ' 分）';
      const wk = tokenize(weak.points).slice(0, 4);
      if (wk.length) summary += '，建议重点复习与「' + wk.join('、') + '」相关的知识点';
      summary += '。';
    }
    summary += total >= 70 ? '整体掌握情况良好，可继续通过课程与项目实战巩固提升。' : '建议先回顾该学科的相关课程，再重新发起一次面试检验效果。';
    return { status: 'done', score: total, grade: grade, summary: summary, details: details, finishedAt: U.now(), failReason: null };
  }

  /* ========================================================
     权限点定义（RBAC）
     ======================================================== */
  const PERM_DEFS = [
    { key: 'dashboard', name: '数据看板', actions: ['view'] },
    { key: 'subject', name: '学科管理', actions: ['view', 'add', 'edit', 'delete', 'toggle'] },
    { key: 'stage', name: '阶段管理（学科内）', actions: ['view', 'add', 'edit', 'delete', 'toggle'] },
    { key: 'route', name: '学习路线管理', actions: ['view', 'add', 'edit', 'delete', 'toggle', 'arrange'] },
    { key: 'course', name: 'B 站课程库', actions: ['view', 'add', 'edit', 'delete', 'toggle'] },
    { key: 'question', name: '刷题题库', actions: ['view', 'add', 'edit', 'delete', 'toggle'] },
    { key: 'interviewQ', name: '面试题库', actions: ['view', 'add', 'edit', 'delete', 'toggle'] },
    { key: 'student', name: '学员管理', actions: ['view', 'detail', 'toggle', 'reset', 'export'] },
    { key: 'user', name: '系统用户管理', actions: ['view', 'add', 'edit', 'delete', 'toggle', 'reset'] },
    { key: 'role', name: '角色管理', actions: ['view', 'add', 'edit', 'delete', 'perm'] },
    { key: 'log', name: '操作日志', actions: ['view'] }
  ];
  const ACTION_LABELS = { view: '查看', add: '新增', edit: '编辑', delete: '删除', toggle: '上架/下架', arrange: '阶段编排', detail: '查看详情', reset: '重置密码', export: '导出', perm: '配置权限' };
  function actionLabel(mod, act) {
    if (act === 'toggle') return (mod === 'student' || mod === 'user') ? '启用/禁用' : '上架/下架';
    return ACTION_LABELS[act] || act;
  }

  /* ========================================================
     种子数据构建
     ======================================================== */
  function rng(seed) {
    let s = seed >>> 0;
    return function () { s = (s * 1664525 + 1013904223) >>> 0; return s / 4294967296; };
  }

  function buildSeed() {
    const daysAgo = U.daysAgo, hoursAgo = U.hoursAgo;

    /* ---------- 学科 ---------- */
    const subjects = [
      { id: 'sub_ai', name: 'AI 全栈开发', desc: '从 Python 基础到大模型应用与全栈项目实战，系统掌握 AI 应用开发能力。', n: 3, sort: 1, status: 'on', createdAt: daysAgo(45, 10) },
      { id: 'sub_agent', name: 'Agent 开发', desc: '聚焦 Prompt 工程、智能体框架与项目部署，打造可落地的 AI Agent。', n: 3, sort: 2, status: 'on', createdAt: daysAgo(42, 10) },
      { id: 'sub_java', name: 'Java 开发', desc: '从 Java 基础到 Spring Boot 与 MySQL 持久层，打好后端开发基本功。', n: 5, sort: 3, status: 'on', createdAt: daysAgo(40, 10) },
      { id: 'sub_data', name: '数据分析（筹建中）', desc: '课程内容筹备中，敬请期待。', n: 3, sort: 4, status: 'off', createdAt: daysAgo(20, 10) }
    ];

    /* ---------- 阶段 ---------- */
    const stages = [
      { id: 'p_py', subjectId: 'sub_ai', name: 'Python 与数据处理基础', desc: '掌握 Python 语法、数据结构与常用数据处理库', sort: 1, status: 'on' },
      { id: 'p_llm', subjectId: 'sub_ai', name: '大模型应用入门', desc: '理解大模型调用、提示词设计与 RAG 基础', sort: 2, status: 'on' },
      { id: 'p_aifull', subjectId: 'sub_ai', name: 'AI 全栈项目实战', desc: '前后端结合大模型能力完成一个完整项目', sort: 3, status: 'on' },
      { id: 'p_prompt', subjectId: 'sub_agent', name: 'Prompt 工程', desc: '结构化提示词、少样本与思维链技巧', sort: 1, status: 'on' },
      { id: 'p_agentfw', subjectId: 'sub_agent', name: '智能体开发框架', desc: '工具调用、记忆与多智能体协作', sort: 2, status: 'on' },
      { id: 'p_agentdeploy', subjectId: 'sub_agent', name: 'Agent 项目部署', desc: '智能体应用的评测、部署与运营监控', sort: 3, status: 'on' },
      { id: 'p_j1', subjectId: 'sub_java', name: 'Java 基础', desc: '变量、流程控制、数组与方法', sort: 1, status: 'on' },
      { id: 'p_j2', subjectId: 'sub_java', name: '面向对象与集合', desc: '类与对象、继承多态、常用集合框架', sort: 2, status: 'on' },
      { id: 'p_j3', subjectId: 'sub_java', name: 'Spring Boot 入门', desc: '快速搭建 RESTful 服务与常用注解', sort: 3, status: 'on' },
      { id: 'p_j4', subjectId: 'sub_java', name: 'MySQL 与持久层', desc: 'SQL 基础、表设计与 MyBatis 持久层', sort: 4, status: 'on' }
    ];

    /* ---------- 学习路线 ---------- */
    const routes = [
      { id: 'r_ai_full', name: 'AI 全栈开发路线', subjectId: 'sub_ai', desc: '零基础入门 AI 应用开发：Python 基础 → 大模型应用 → 全栈项目实战。', tone: 1, sort: 1, status: 'on', stageIds: ['p_py', 'p_llm', 'p_aifull'] },
      { id: 'r_ai_fast', name: '大模型应用速成路线', subjectId: 'sub_ai', desc: '面向有编程基础的同学，复用「大模型应用入门」「AI 全栈项目实战」两个阶段，快速上手。', tone: 5, sort: 2, status: 'on', stageIds: ['p_llm', 'p_aifull'] },
      { id: 'r_agent', name: 'Agent 开发路线', subjectId: 'sub_agent', desc: '从 Prompt 工程到智能体框架，再到评测部署，完整走通 Agent 开发链路。', tone: 2, sort: 3, status: 'on', stageIds: ['p_prompt', 'p_agentfw', 'p_agentdeploy'] },
      { id: 'r_java', name: 'Java 后端开发路线', subjectId: 'sub_java', desc: 'Java 基础 → 面向对象与集合 → Spring Boot → MySQL 与持久层，后端基本功一步到位。', tone: 3, sort: 4, status: 'on', stageIds: ['p_j1', 'p_j2', 'p_j3', 'p_j4'] }
    ];

    /* ---------- B 站课程（1 条课程 = 1 个视频） ---------- */
    function mkCourse(id, stageId, sort, name, up, duration, desc, bv, tone) {
      return { id: id, stageId: stageId, name: name, up: up, duration: duration, desc: desc, link: 'https://www.bilibili.com/video/' + bv, sort: sort, status: 'on', tone: tone, cover: 'assets/covers/' + id + '.png' };
    }
    const courses = [
      mkCourse('c_py1', 'p_py', 1, 'Python 零基础入门：环境搭建与第一个程序', '云枢课堂', '32:15', '安装 Python 与 VS Code，写出第一个程序', 'BV1GJ411x7h7', 1),
      mkCourse('c_py2', 'p_py', 2, 'Python 列表、字典与集合详解', '码农老张', '45:08', '常用数据结构的增删改查与使用场景', 'BV1xx411c7mD', 2),
      mkCourse('c_py3', 'p_py', 3, '用 Pandas 做一次数据清洗实战', '数据小站', '58:20', '缺失值处理、去重与类型转换', 'BV1Jt411M74M', 4),
      mkCourse('c_llm1', 'p_llm', 1, '大模型 API 调用入门：从 Prompt 到响应', 'AI 实验室', '41:02', '认识 messages、参数与响应结构', 'BV1et411b73Z', 5),
      mkCourse('c_llm2', 'p_llm', 2, '提示词设计四要素：角色、任务、约束、示例', 'AI 实验室', '36:45', '写出稳定可控的提示词', 'BV1Ks4y1q7bA', 1),
      mkCourse('c_llm3', 'p_llm', 3, 'RAG 入门：让大模型读懂你的文档', '云枢课堂', '52:30', '文档切分、向量检索与上下文拼接', 'BV1wL411E7hU', 6),
      mkCourse('c_af1', 'p_aifull', 1, 'AI 全栈项目实战（上）：需求拆解与后端接口', '云枢课堂', '62:18', '项目拆解、接口设计与服务端封装', 'BV1b4411W7eU', 2),
      mkCourse('c_af2', 'p_aifull', 2, 'AI 全栈项目实战（下）：前端联调与部署上线', '云枢课堂', '56:40', '页面联调、流式输出与部署', 'BV1vK4y1C7jD', 3),
      mkCourse('c_pr1', 'p_prompt', 1, '结构化提示词：让模型稳定输出', 'Prompt 研习社', '28:10', '用结构与约束控制输出格式', 'BV1Xy4y1t7yQ', 4),
      mkCourse('c_pr2', 'p_prompt', 2, '少样本与思维链：复杂任务的提示技巧', 'Prompt 研习社', '39:25', 'Few-shot 与分步推理实战', 'BV1hK4y1d7Wz', 5),
      mkCourse('c_afw1', 'p_agentfw', 1, '智能体框架入门：工具调用与函数编排', 'Agent 工坊', '47:12', '从零实现一个会调用工具的智能体', 'BV1GJ411x7h7', 1),
      mkCourse('c_afw2', 'p_agentfw', 2, '记忆与多智能体协作实战', 'Agent 工坊', '51:36', '短期/长期记忆与多智能体分工', 'BV1xx411c7mD', 6),
      mkCourse('c_ad1', 'p_agentdeploy', 1, 'Agent 评测：如何衡量智能体的效果', 'Agent 工坊', '33:48', '任务集、完成率与人工抽检', 'BV1Jt411M74M', 2),
      mkCourse('c_ad2', 'p_agentdeploy', 2, 'Agent 应用部署与监控', '云枢课堂', '42:05', '上线部署、日志与异常追踪', 'BV1et411b73Z', 3),
      mkCourse('c_j1_1', 'p_j1', 1, 'Java 入门：JDK 安装与第一个 Hello World', 'Java 自习室', '24:30', '环境配置与程序结构', 'BV1Ks4y1q7bA', 3),
      mkCourse('c_j1_2', 'p_j1', 2, 'Java 变量、运算符与流程控制', 'Java 自习室', '46:12', 'if/switch/for/while 全掌握', 'BV1wL411E7hU', 6),
      mkCourse('c_j1_3', 'p_j1', 3, 'Java 数组与方法详解', 'Java 自习室', '38:54', '一维数组、方法定义与重载', 'BV1b4411W7eU', 1),
      mkCourse('c_j2_1', 'p_j2', 1, '面向对象：类、对象与封装', 'Java 自习室', '44:20', '类与对象、构造方法、封装', 'BV1vK4y1C7jD', 5),
      mkCourse('c_j2_2', 'p_j2', 2, '继承、多态与接口', 'Java 自习室', '49:10', '继承体系、重写与接口设计', 'BV1Xy4y1t7yQ', 2),
      mkCourse('c_j2_3', 'p_j2', 3, 'ArrayList 与 HashMap 原理入门', '码农老张', '55:00', '底层结构与常见用法', 'BV1hK4y1d7Wz', 4),
      mkCourse('c_j3_1', 'p_j3', 1, 'Spring Boot 快速上手：创建第一个项目', '后端进阶营', '35:40', '项目骨架、配置文件与启动', 'BV1GJ411x7h7', 6),
      mkCourse('c_j3_2', 'p_j3', 2, 'RESTful 接口开发与常用注解', '后端进阶营', '48:22', '@RestController 与请求映射', 'BV1xx411c7mD', 3),
      mkCourse('c_j4_1', 'p_j4', 1, 'MySQL 基础：建表、索引与常用查询', '数据小站', '50:15', '表设计、索引与 SQL 语句', 'BV1Jt411M74M', 1),
      mkCourse('c_j4_2', 'p_j4', 2, 'MyBatis 持久层实战', '后端进阶营', '43:37', 'Mapper 映射与参数化查询', 'BV1et411b73Z', 4)
    ];

    /* ---------- 刷题题目（150 题：10 个阶段 × 15 题，题库定义见 assets/js/question-bank.js） ---------- */
    const questions = window.QUESTION_BANK;

    /* ---------- AI 面试题（按学科组织） ---------- */
    function iq(id, subjectId, content, reference, points) {
      return { id: id, subjectId: subjectId, content: content, reference: reference, points: points, status: 'on' };
    }
    const interviewQuestions = [
      iq('iq_ai_1', 'sub_ai', '请介绍一次你调用大模型 API 的完整过程，以及你会如何处理接口超时和失败重试。',
        '获取 API Key 并保存在服务端 → 构造请求（模型、messages、temperature 等参数）→ 发送请求 → 解析响应 → 异常处理（设置超时时间、失败重试次数与退避策略、降级兜底、记录日志）。',
        'API Key、服务端、参数、messages、超时、重试、日志'),
      iq('iq_ai_2', 'sub_ai', '什么是 RAG？在实际项目中如何搭建一个简单的 RAG 流程？',
        '先对文档切分并向量化入库；用户提问后同样向量化，做相似度检索取 Top-K 片段；把片段拼接为上下文与问题一起交给大模型生成回答；最后对召回效果与回答质量做评估。',
        '文档切分、向量化、检索、上下文、生成、评估'),
      iq('iq_ai_3', 'sub_ai', '如何设计一个对前端友好的大模型流式输出接口，提升用户体验？',
        '服务端以流式方式转发模型增量输出（如 SSE 或流式 HTTP 响应），前端逐字渲染并处理中断、重连与错误提示；同时限制并发与单次最大输出长度，必要时提供停止生成能力。',
        '流式、SSE、增量、逐字渲染、中断、错误处理'),
      iq('iq_ai_4', 'sub_ai', '在一个 AI 全栈项目中，如何避免把大模型 API Key 泄露给前端？',
        '密钥只保存在服务端配置或密钥管理服务中，前端只能调用自家的业务接口；接口层做鉴权与限流；日志中做脱敏处理；代码仓库不提交含密钥的配置文件。',
        '服务端、鉴权、限流、脱敏、不提交'),
      iq('iq_ai_5', 'sub_ai', '请谈谈大模型应用上线前需要做哪些测试与评估。',
        '功能测试覆盖正常、异常与边界提问；效果评估关注准确率、幻觉率并配合人工抽检；性能与稳定性测试关注时延、并发、超时重试；安全方面关注提示词注入与敏感内容；同时评估调用成本。',
        '功能测试、准确率、幻觉、稳定性、安全、成本'),

      iq('iq_agent_1', 'sub_agent', '请说明智能体的核心组成部分，以及一个 Agent 处理用户请求的典型流程。',
        '组成：大模型（负责理解与决策）、规划、工具、记忆。流程：理解目标 → 规划步骤 → 选择并调用工具 → 观察结果 → 继续推理或给出最终答案。',
        '大模型、规划、工具、记忆、推理、观察'),
      iq('iq_agent_2', 'sub_agent', '什么是工具调用（Function Calling）？设计工具定义时需要注意什么？',
        '模型输出结构化的工具调用请求，由系统执行并把结果回传给模型。设计时要注意：工具描述清晰、参数 schema 明确、对参数做校验、控制权限并做好失败兜底。',
        '结构化、函数、参数、schema、校验、权限、兜底'),
      iq('iq_agent_3', 'sub_agent', '如何为智能体设计短期记忆和长期记忆？',
        '短期记忆保存当前会话上下文（对话历史与中间结果），受上下文窗口限制，过长时需要摘要压缩；长期记忆持久化用户偏好与关键事实，需要设计检索与更新机制。',
        '会话上下文、摘要、持久化、检索、用户偏好'),
      iq('iq_agent_4', 'sub_agent', '多智能体协作有哪些常见模式？各有什么优缺点？',
        '常见模式：主从（管理者-执行者）模式、流水线模式、辩论/评审模式。优点是可以分工协作处理复杂任务；缺点是协调开销大、调用成本高、调试与排障更困难。',
        '主从、流水线、分工、协调开销、成本、调试'),
      iq('iq_agent_5', 'sub_agent', '你会如何评估一个 Agent 的效果？',
        '构建覆盖典型场景的任务集，统计任务完成率、工具调用正确率、步骤效率、响应时延与调用成本，并结合人工抽检分析失败案例，持续迭代。',
        '任务集、完成率、工具调用、时延、成本、人工抽检'),

      iq('iq_java_1', 'sub_java', '请说明 Java 中 == 和 equals() 的区别。',
        '== 比较基本类型的值，或比较引用类型的内存地址；equals() 默认比较地址，String、Integer 等类重写了 equals 用于比较内容；自定义类重写 equals 时应同时重写 hashCode。',
        '地址、值、内容、重写、hashCode'),
      iq('iq_java_2', 'sub_java', '介绍一下 HashMap 的底层原理，以及它为什么线程不安全。',
        'JDK 1.8 中基于数组 + 链表 + 红黑树：通过 hash 计算下标，冲突时挂到链表上，链表长度超过阈值转为红黑树；并发 put 可能导致数据覆盖、扩容混乱等问题，多线程场景可使用 ConcurrentHashMap。',
        '数组、链表、红黑树、哈希冲突、扩容、ConcurrentHashMap'),
      iq('iq_java_3', 'sub_java', '什么是 Java 的异常体系？受检异常和非受检异常有什么区别？',
        'Throwable 分为 Error 和 Exception；Exception 又分为受检异常（编译期强制要求处理，如 IOException）与非受检异常（RuntimeException 及其子类，如 NullPointerException、IndexOutOfBoundsException）。',
        'Throwable、Error、受检异常、RuntimeException、编译期'),
      iq('iq_java_4', 'sub_java', '请介绍 Spring Boot 中常用的 Bean 注入方式及其优缺点。',
        '构造器注入（推荐：依赖不可变、便于单元测试）、Setter 注入（适合可选依赖）、字段注入（写法简单，但隐藏依赖、不利于测试）。',
        '构造器注入、Setter、字段注入、@Autowired、测试'),
      iq('iq_java_5', 'sub_java', '在 MySQL 中，什么时候需要建索引？索引越多越好吗？',
        '经常出现在 WHERE、JOIN、ORDER BY 中的列适合建索引，区分度高的列效果更好；索引会占用额外存储并降低写入性能，需要权衡，避免在低区分度列上建过多索引。',
        'WHERE、JOIN、区分度、写入性能、存储、权衡'),
      iq('iq_java_6', 'sub_java', '请讲一讲你对 RESTful API 设计的理解。',
        '以资源为中心，用 URI 表示资源；用 HTTP 方法表示操作（GET 查询、POST 新增、PUT 更新、DELETE 删除）；用状态码表达结果；接口尽量无状态，返回结构统一。',
        '资源、URI、HTTP 方法、状态码、无状态、统一')
    ];

    /* ---------- 学员 ---------- */
    const students = [
      { id: 'st_demo', phone: '13800138000', password: '123456', nickname: '云小枢', avatarEmoji: '🦊', avatarTone: 1, avatarImg: null, status: 'on', createdAt: daysAgo(12, 9, 20), lastLoginAt: hoursAgo(2) },
      { id: 'st_02', phone: '13912345678', password: '123456', nickname: '代码小王子', avatarEmoji: '🐼', avatarTone: 2, avatarImg: null, status: 'on', createdAt: daysAgo(28, 14, 10), lastLoginAt: hoursAgo(5) },
      { id: 'st_03', phone: '13700001111', password: '123456', nickname: '前端小白', avatarEmoji: '🐨', avatarTone: 3, avatarImg: null, status: 'on', createdAt: daysAgo(21, 11, 30), lastLoginAt: daysAgo(1, 20, 10) },
      { id: 'st_04', phone: '13655556666', password: '123456', nickname: '每天进步一点点', avatarEmoji: '🐯', avatarTone: 4, avatarImg: null, status: 'on', createdAt: daysAgo(15, 16, 40), lastLoginAt: daysAgo(0, 8, 50) },
      { id: 'st_05', phone: '13544448888', password: '123456', nickname: '摸鱼达人', avatarEmoji: '🐳', avatarTone: 5, avatarImg: null, status: 'off', createdAt: daysAgo(10, 13, 15), lastLoginAt: daysAgo(6, 19, 0) },
      { id: 'st_06', phone: '13433332222', password: '123456', nickname: 'NightCoder', avatarEmoji: '🦉', avatarTone: 6, avatarImg: null, status: 'on', createdAt: daysAgo(8, 22, 5), lastLoginAt: daysAgo(0, 22, 30) },
      { id: 'st_07', phone: '13322221111', password: '123456', nickname: '阿泽', avatarEmoji: '🐙', avatarTone: 1, avatarImg: null, status: 'on', createdAt: daysAgo(6, 10, 20), lastLoginAt: daysAgo(2, 12, 0) },
      { id: 'st_08', phone: '13211110000', password: '123456', nickname: 'Lemon', avatarEmoji: '🦄', avatarTone: 5, avatarImg: null, status: 'on', createdAt: daysAgo(4, 9, 45), lastLoginAt: daysAgo(1, 9, 10) },
      { id: 'st_09', phone: '13100009999', password: '123456', nickname: '晚风', avatarEmoji: '🐸', avatarTone: 4, avatarImg: null, status: 'on', createdAt: daysAgo(3, 15, 30), lastLoginAt: daysAgo(1, 21, 15) },
      { id: 'st_10', phone: '13000008888', password: '123456', nickname: '小满', avatarEmoji: '🐹', avatarTone: 3, avatarImg: null, status: 'on', createdAt: daysAgo(2, 12, 10), lastLoginAt: daysAgo(0, 10, 5) },
      { id: 'st_11', phone: '18900007777', password: '123456', nickname: '向阳而生', avatarEmoji: '🐰', avatarTone: 2, avatarImg: null, status: 'on', createdAt: daysAgo(1, 17, 25), lastLoginAt: hoursAgo(8) },
      { id: 'st_12', phone: '18800006666', password: '123456', nickname: 'Tina', avatarEmoji: '🐻', avatarTone: 6, avatarImg: null, status: 'on', createdAt: daysAgo(0, 8, 30), lastLoginAt: hoursAgo(1) }
    ];

    /* ---------- 演示学员 st_demo 的学习 / 刷题 / 错题 / 面试记录 ---------- */
    const completions = [
      { id: 'cmp_demo_1', studentId: 'st_demo', courseId: 'c_py1', completedAt: daysAgo(9, 21, 0) },
      { id: 'cmp_demo_2', studentId: 'st_demo', courseId: 'c_py2', completedAt: daysAgo(8, 21, 30) },
      { id: 'cmp_demo_3', studentId: 'st_demo', courseId: 'c_py3', completedAt: daysAgo(7, 22, 10) },
      { id: 'cmp_demo_4', studentId: 'st_demo', courseId: 'c_llm1', completedAt: daysAgo(5, 20, 45) },
      { id: 'cmp_demo_5', studentId: 'st_demo', courseId: 'c_llm2', completedAt: daysAgo(3, 21, 20) }
    ];
    const recentLearn = [
      { studentId: 'st_demo', courseId: 'c_llm3', at: hoursAgo(3) }
    ];

    const shortText5 = 'RAG 就是先检索知识库，把相关内容放到上下文里再让大模型回答，可以减少幻觉。';
    const practices = [
      { id: 'pr_demo_1', studentId: 'st_demo', stageId: 'p_llm', mode: 'normal', startedAt: daysAgo(1, 20, 15), finishedAt: daysAgo(1, 20, 29), total: 5, correct: 3 }
    ];
    const answers = [
      { id: 'ans_demo_1', studentId: 'st_demo', questionId: 'q_llm1', practiceId: 'pr_demo_1', mode: 'normal', answer: 'A', result: 'correct', aiJudge: null, aiComment: null, at: daysAgo(1, 20, 17) },
      { id: 'ans_demo_2', studentId: 'st_demo', questionId: 'q_llm2', practiceId: 'pr_demo_1', mode: 'normal', answer: ['A', 'B', 'C', 'D'], result: 'correct', aiJudge: null, aiComment: null, at: daysAgo(1, 20, 19) },
      { id: 'ans_demo_3', studentId: 'st_demo', questionId: 'q_llm3', practiceId: 'pr_demo_1', mode: 'normal', answer: 'T', result: 'correct', aiJudge: null, aiComment: null, at: daysAgo(1, 20, 21) },
      { id: 'ans_demo_4', studentId: 'st_demo', questionId: 'q_llm4', practiceId: 'pr_demo_1', mode: 'normal', answer: 'A', result: 'wrong', aiJudge: null, aiComment: null, at: daysAgo(1, 20, 23) },
      { id: 'ans_demo_5', studentId: 'st_demo', questionId: 'q_llm5', practiceId: 'pr_demo_1', mode: 'normal', answer: shortText5, result: 'wrong', aiJudge: '部分正确', aiComment: '回答提到了「检索、上下文、幻觉」等要点，但还不够全面，建议补充：知识库、私有知识。', at: daysAgo(1, 20, 25) }
    ];
    const wrongItems = [
      { id: 'w_demo_1', studentId: 'st_demo', questionId: 'q_llm4', wrongCount: 1, lastWrongAt: daysAgo(1, 20, 23), status: 'active', removedBy: null, removedAt: null },
      { id: 'w_demo_2', studentId: 'st_demo', questionId: 'q_llm5', wrongCount: 1, lastWrongAt: daysAgo(1, 20, 25), status: 'active', removedBy: null, removedAt: null }
    ];

    /* 演示学员的面试记录 */
    const interviews = [];
    // 1) 已完成（Agent 开发）
    const ivDone = {
      id: 'iv_demo_done', studentId: 'st_demo', subjectId: 'sub_agent', status: 'done',
      questionIds: ['iq_agent_1', 'iq_agent_2', 'iq_agent_3'],
      answers: {
        iq_agent_1: '智能体主要由大模型、规划、工具和记忆组成。处理请求时先理解目标，再规划步骤，然后调用工具，观察结果后继续推理，最后给出答案。',
        iq_agent_2: '工具调用是让模型输出结构化的调用请求，系统执行后再把结果返回给模型。设计时要写清楚工具描述、参数 schema，并做参数校验和失败兜底。',
        iq_agent_3: '短期记忆保存当前对话上下文，太长的时候可以做摘要压缩；长期记忆保存用户偏好等关键信息，用到的时候再检索出来。'
      },
      currentIndex: 2, startedAt: daysAgo(2, 15, 0), expireAt: daysAgo(1, 15, 0), submittedAt: daysAgo(2, 15, 25), finishedAt: null,
      score: null, grade: null, summary: null, details: [], failReason: null
    };
    Object.assign(ivDone, scoreInterview(ivDone, interviewQuestions, 'Agent 开发'));
    ivDone.finishedAt = daysAgo(2, 15, 26);
    interviews.push(ivDone);

    // 2) 评分失败（Java 开发）—— 可在面试记录中体验「重新评分」
    const ivFailedTexts = [
      '== 比较的是引用地址，equals 比较的是内容，String 重写了 equals 方法。',
      'HashMap 底层是数组加链表，1.8 之后加入了红黑树，通过 hash 计算下标，冲突时挂链表。',
      'Throwable 分为 Error 和 Exception，Exception 又分受检异常和非受检异常。',
      '常用注入方式有构造器注入、Setter 注入和字段注入，一般推荐构造器注入。',
      '索引可以在经常查询的列上建立，但不是越多越好，因为会影响写入性能。'
    ];
    const ivFailed = {
      id: 'iv_demo_failed', studentId: 'st_demo', subjectId: 'sub_java', status: 'failed',
      questionIds: ['iq_java_1', 'iq_java_2', 'iq_java_3', 'iq_java_4', 'iq_java_5'],
      answers: { iq_java_1: ivFailedTexts[0], iq_java_2: ivFailedTexts[1], iq_java_3: ivFailedTexts[2], iq_java_4: ivFailedTexts[3], iq_java_5: ivFailedTexts[4] },
      currentIndex: 4, startedAt: daysAgo(0, 9, 30), expireAt: daysAgo(-1, 9, 30), submittedAt: daysAgo(0, 9, 55), finishedAt: null,
      score: null, grade: null, summary: null, details: [], failReason: 'AI 服务响应超时（原型模拟）'
    };
    interviews.push(ivFailed);

    // 3) 进行中（AI 全栈开发）—— 可继续作答
    const ivOngoing = {
      id: 'iv_demo_ongoing', studentId: 'st_demo', subjectId: 'sub_ai', status: 'ongoing',
      questionIds: ['iq_ai_2', 'iq_ai_1', 'iq_ai_3'],
      answers: { iq_ai_2: '先从知识库检索相关文档，把检索到的内容作为上下文和问题一起交给大模型生成回答。流程包括文档切分、向量化、检索和生成。' },
      currentIndex: 1, startedAt: hoursAgo(1), expireAt: new Date(Date.now() + 23 * 3600 * 1000).toISOString(), submittedAt: null, finishedAt: null,
      score: null, grade: null, summary: null, details: [], failReason: null
    };
    interviews.push(ivOngoing);

    // 4) 已过期未完成
    interviews.push({
      id: 'iv_demo_expired', studentId: 'st_demo', subjectId: 'sub_ai', status: 'expired',
      questionIds: ['iq_ai_1', 'iq_ai_4', 'iq_ai_5'],
      answers: {},
      currentIndex: 0, startedAt: daysAgo(4, 10, 0), expireAt: daysAgo(3, 10, 0), submittedAt: null, finishedAt: null,
      score: null, grade: null, summary: null, details: [], failReason: null
    });

    /* ---------- 其他学员的随机演示数据（用于数据看板趋势） ---------- */
    const others = students.filter(function (s) { return s.id !== 'st_demo'; });
    const onCourses = courses.filter(function (c) { return c.status === 'on'; });
    const objQuestions = questions.filter(function (q) { return q.type !== 'short'; });
    const stagePool = stages.filter(function (s) { return ['p_llm', 'p_j1', 'p_j2', 'p_py', 'p_prompt'].indexOf(s.id) >= 0; });

    function wrongAnswerOf(q, r) {
      if (q.type === 'judge') return q.answer === 'T' ? 'F' : 'T';
      if (q.type === 'single') {
        const keys = q.options.map(function (o) { return o.k; });
        const wrongKeys = keys.filter(function (k) { return k !== q.answer; });
        return wrongKeys[Math.floor(r() * wrongKeys.length)];
      }
      // multi：少选一项
      return q.answer.slice(0, Math.max(1, q.answer.length - 1));
    }

    others.forEach(function (s, si) {
      const r = rng(97 + si * 131);
      // 学习完成记录
      const cCount = si === 4 ? 0 : Math.floor(r() * 4) + (si % 3 === 0 ? 1 : 0);
      const shuffled = onCourses.slice().sort(function () { return r() - 0.5; });
      for (let ci = 0; ci < cCount && ci < shuffled.length; ci++) {
        completions.push({ id: 'cmp_' + s.id + '_' + ci, studentId: s.id, courseId: shuffled[ci].id, completedAt: daysAgo(Math.floor(r() * 13), 9 + Math.floor(r() * 11), Math.floor(r() * 50)) });
      }
      if (s.status !== 'off') {
        recentLearn.push({ studentId: s.id, courseId: shuffled[0].id, at: daysAgo(Math.floor(r() * 3), 12 + Math.floor(r() * 8), Math.floor(r() * 50)) });
      }
      // 练习 + 作答
      const pCount = 1 + Math.floor(r() * 2);
      for (let pi = 0; pi < pCount; pi++) {
        const stg = stagePool[Math.floor(r() * stagePool.length)];
        const qs = objQuestions.filter(function (q) { return q.stageId === stg.id; });
        if (!qs.length) continue;
        const day = pi === 0 ? Math.floor(r() * 7) : Math.floor(r() * 13);
        const hour = 9 + Math.floor(r() * 12);
        const prId = 'pr_' + s.id + '_' + pi;
        const start = daysAgo(day, hour, Math.floor(r() * 40));
        let correct = 0;
        qs.forEach(function (q, qi) {
          const ok = r() < 0.72;
          const ansVal = ok ? q.answer : wrongAnswerOf(q, r);
          if (ok) correct++;
          answers.push({
            id: 'ans_' + s.id + '_' + pi + '_' + qi, studentId: s.id, questionId: q.id, practiceId: prId, mode: 'normal',
            answer: ansVal, result: ok ? 'correct' : 'wrong', aiJudge: null, aiComment: null,
            at: daysAgo(day, hour, Math.min(59, Math.floor(r() * 40) + qi * 2))
          });
        });
        practices.push({ id: prId, studentId: s.id, stageId: stg.id, mode: 'normal', startedAt: start, finishedAt: start, total: qs.length, correct: correct });
      }
      // 面试记录（部分学员有已完成面试）
      if (si % 2 === 0 && s.status !== 'off') {
        const subPick = [subjects[0], subjects[1], subjects[2]][Math.floor(r() * 3)];
        const pool = interviewQuestions.filter(function (q) { return q.subjectId === subPick.id && q.status === 'on'; });
        const n = Math.min(subPick.n, pool.length);
        const picked = pool.slice().sort(function () { return r() - 0.5; }).slice(0, n);
        const ivAns = {};
        picked.forEach(function (q) {
          const kws = tokenize(q.points);
          const take = Math.min(kws.length, Math.floor(r() * kws.length) + 1);
          ivAns[q.id] = '我的理解是：' + kws.slice(0, take).join('、') + '。' + (r() > 0.5 ? '在实际项目中需要结合具体场景灵活运用。' : '');
        });
        const d = Math.floor(r() * 12);
        const h = 10 + Math.floor(r() * 9);
        const iv = {
          id: 'iv_' + s.id, studentId: s.id, subjectId: subPick.id, status: 'done',
          questionIds: picked.map(function (q) { return q.id; }), answers: ivAns, currentIndex: n - 1,
          startedAt: daysAgo(d, h, 0), expireAt: daysAgo(d - 1, h, 0), submittedAt: daysAgo(d, h, 25), finishedAt: null,
          score: null, grade: null, summary: null, details: [], failReason: null
        };
        Object.assign(iv, scoreInterview(iv, interviewQuestions, subPick.name));
        iv.finishedAt = iv.submittedAt;
        interviews.push(iv);
      }
    });

    /* ---------- 角色 / 系统用户 ---------- */
    const roleOpsPerms = [];
    ['subject', 'stage', 'route', 'course', 'question', 'interviewQ'].forEach(function (mod) {
      ['view', 'add', 'edit', 'delete', 'toggle'].forEach(function (a) { roleOpsPerms.push(mod + ':' + a); });
    });
    roleOpsPerms.push('route:arrange');
    ['view', 'detail', 'toggle', 'reset', 'export'].forEach(function (a) { roleOpsPerms.push('student:' + a); });
    roleOpsPerms.push('dashboard:view');

    const roles = [
      { id: 'role_super', name: '超级管理员', desc: '内置角色，拥有全部后台权限，不可修改或删除', builtin: true, perms: ['*'] },
      { id: 'role_ops', name: '运营人员', desc: '负责内容维护、学员管理与数据查看', builtin: false, perms: roleOpsPerms }
    ];
    const adminUsers = [
      { id: 'u_admin', account: 'admin', password: 'admin123', name: '系统管理员', roleIds: ['role_super'], status: 'on', builtin: true, createdAt: daysAgo(60, 9, 0), lastLoginAt: hoursAgo(3) },
      { id: 'u_ops', account: 'yunying', password: 'yunying123', name: '运营小云', roleIds: ['role_ops'], status: 'on', builtin: false, createdAt: daysAgo(30, 10, 0), lastLoginAt: daysAgo(1, 18, 30) }
    ];

    /* ---------- 操作日志 ---------- */
    const logs = [
      { id: 'log_s1', at: daysAgo(6, 10, 12), operatorAccount: 'admin', operatorName: '系统管理员', module: '角色管理', action: '新增', target: '角色「运营人员」', result: '成功', ip: '10.0.0.8' },
      { id: 'log_s2', at: daysAgo(6, 10, 15), operatorAccount: 'admin', operatorName: '系统管理员', module: '角色管理', action: '配置权限', target: '角色「运营人员」', result: '成功', ip: '10.0.0.8' },
      { id: 'log_s3', at: daysAgo(6, 10, 20), operatorAccount: 'admin', operatorName: '系统管理员', module: '系统用户管理', action: '新增', target: '系统用户 yunying', result: '成功', ip: '10.0.0.8' },
      { id: 'log_s4', at: daysAgo(5, 9, 30), operatorAccount: 'yunying', operatorName: '运营小云', module: '登录认证', action: '登录', target: '账号 yunying', result: '成功', ip: '10.0.0.21' },
      { id: 'log_s5', at: daysAgo(5, 9, 42), operatorAccount: 'yunying', operatorName: '运营小云', module: 'B站课程库', action: '上架', target: '课程「RAG 入门：让大模型读懂你的文档」', result: '成功', ip: '10.0.0.21' },
      { id: 'log_s6', at: daysAgo(4, 14, 5), operatorAccount: 'yunying', operatorName: '运营小云', module: '刷题题库', action: '新增', target: '题目「表达式 7 / 2 在 Java 中的结果是？」', result: '成功', ip: '10.0.0.21' },
      { id: 'log_s7', at: daysAgo(3, 16, 18), operatorAccount: 'yunying', operatorName: '运营小云', module: '学员管理', action: '禁用', target: '学员 13544448888 摸鱼达人', result: '成功', ip: '10.0.0.21' },
      { id: 'log_s8', at: daysAgo(2, 11, 2), operatorAccount: 'admin', operatorName: '系统管理员', module: '登录认证', action: '登录', target: '账号 admin', result: '失败', ip: '10.0.0.8' },
      { id: 'log_s9', at: daysAgo(2, 11, 3), operatorAccount: 'admin', operatorName: '系统管理员', module: '登录认证', action: '登录', target: '账号 admin', result: '成功', ip: '10.0.0.8' },
      { id: 'log_s10', at: daysAgo(1, 10, 40), operatorAccount: 'yunying', operatorName: '运营小云', module: '学习路线管理', action: '编辑', target: '路线「大模型应用速成路线」', result: '成功', ip: '10.0.0.21' }
    ];

    return {
      subjects: subjects, stages: stages, routes: routes, courses: courses,
      questions: questions, interviewQuestions: interviewQuestions,
      students: students, roles: roles, adminUsers: adminUsers,
      completions: completions, recentLearn: recentLearn,
      practices: practices, answers: answers, wrongItems: wrongItems,
      interviews: interviews, logs: logs
    };
  }

  /* ========================================================
     Store
     ======================================================== */
  const Store = { db: null };

  Store.load = function () {
    let data = null;
    try {
      const raw = localStorage.getItem(KEY);
      if (raw) data = JSON.parse(raw);
    } catch (e) { data = null; }
    if (!data || !data.subjects) {
      data = buildSeed();
      try { localStorage.setItem(KEY, JSON.stringify(data)); localStorage.removeItem('ysxx_proto_db_v3'); } catch (e) { /* ignore */ }
    }
    Store.db = data;
    window.DB = data;
  };
  Store.save = function () {
    try { localStorage.setItem(KEY, JSON.stringify(Store.db)); } catch (e) { /* ignore quota */ }
  };
  Store.reset = function () {
    Store.db = buildSeed();
    Store.save();
    window.DB = Store.db;
    try { localStorage.removeItem(SKEY_STU); localStorage.removeItem(SKEY_ADM); } catch (e) { /* ignore */ }
  };

  /* ---------- 学员登录态 ---------- */
  Store.getStudent = function () {
    let id = null;
    try { id = localStorage.getItem(SKEY_STU); } catch (e) { id = null; }
    if (!id) return null;
    const s = DB.students.find(function (x) { return x.id === id; });
    return (s && s.status === 'on') ? s : null;
  };
  Store.loginStudent = function (phone, pwd) {
    const s = DB.students.find(function (x) { return x.phone === phone; });
    if (!s || s.password !== pwd) return { ok: false, msg: '手机号或密码错误' };
    if (s.status !== 'on') return { ok: false, msg: '账号已被禁用，请联系运营人员' };
    s.lastLoginAt = U.now();
    try { localStorage.setItem(SKEY_STU, s.id); } catch (e) { /* ignore */ }
    Store.save();
    return { ok: true };
  };
  Store.logoutStudent = function () {
    try { localStorage.removeItem(SKEY_STU); } catch (e) { /* ignore */ }
  };

  /* ---------- 后台登录态与权限 ---------- */
  Store.getAdmin = function () {
    let id = null;
    try { id = localStorage.getItem(SKEY_ADM); } catch (e) { id = null; }
    if (!id) return null;
    const u = DB.adminUsers.find(function (x) { return x.id === id; });
    return (u && u.status === 'on') ? u : null;
  };
  Store.pushLog = function (operatorAccount, operatorName, module, action, target, result) {
    DB.logs.push({
      id: U.uid('log'), at: U.now(), operatorAccount: operatorAccount || '—', operatorName: operatorName || '—',
      module: module, action: action, target: target, result: result || '成功', ip: '127.0.0.1'
    });
    Store.save();
  };
  Store.loginAdmin = function (account, pwd) {
    const u = DB.adminUsers.find(function (x) { return x.account === account; });
    if (!u || u.password !== pwd) {
      Store.pushLog(account || '—', '—', '登录认证', '登录', '账号 ' + (account || '—'), '失败');
      return { ok: false, msg: '账号或密码错误' };
    }
    if (u.status !== 'on') {
      Store.pushLog(u.account, u.name, '登录认证', '登录', '账号 ' + u.account, '失败');
      return { ok: false, msg: '账号已被禁用，请联系管理员' };
    }
    u.lastLoginAt = U.now();
    try { localStorage.setItem(SKEY_ADM, u.id); } catch (e) { /* ignore */ }
    Store.pushLog(u.account, u.name, '登录认证', '登录', '账号 ' + u.account, '成功');
    return { ok: true };
  };
  Store.logoutAdmin = function () {
    try { localStorage.removeItem(SKEY_ADM); } catch (e) { /* ignore */ }
  };
  Store.adminPerms = function () {
    const adm = Store.getAdmin();
    const set = new Set();
    if (!adm) return set;
    adm.roleIds.forEach(function (rid) {
      const r = DB.roles.find(function (x) { return x.id === rid; });
      if (r && r.perms) r.perms.forEach(function (p) { set.add(p); });
    });
    return set;
  };
  Store.can = function (mod, act) {
    const set = Store.adminPerms();
    return set.has('*') || set.has(mod + ':' + act);
  };

  /* ---------- 导出给业务脚本使用的常量与模拟 AI ---------- */
  Store.AVATARS = AVATARS;
  Store.PERM_DEFS = PERM_DEFS;
  Store.actionLabel = actionLabel;
  Store.tokenize = tokenize;
  Store.mockGradeShort = mockGradeShort;
  Store.scoreInterview = scoreInterview;

  window.Store = Store;
  Store.load();
})();
