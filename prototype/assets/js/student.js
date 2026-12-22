/* ==========================================================
   云枢智学 · 学员端（C 端）页面与交互
   ========================================================== */
(function () {
  const U = window.U, esc = U.esc, icon = U.icon, Store = window.Store;
  const $ = U.$, $$ = U.$$, toast = U.toast, route = window.route;

  const TYPE_LABEL = { judge: '判断题', single: '单选题', multi: '多选题', short: '简答题' };
  const TYPE_CLASS = { judge: 'blue', single: 'green', multi: 'purple', short: 'amber' };
  const GRADE_CLASS = { '优秀': 'green', '良好': 'blue', '合格': 'amber', '待提升': 'red' };
  const PW_RE = /^(?=.*[A-Za-z])(?=.*\d).{6,20}$/;
  const PHONE_RE = /^1[3-9]\d{9}$/;

  function refresh() { if (window.App) window.App.render(); }
  function st() { return Store.getStudent(); }
  function subjectById(id) { return DB.subjects.find(function (x) { return x.id === id; }); }
  function stageById(id) { return DB.stages.find(function (x) { return x.id === id; }); }
  function routeById(id) { return DB.routes.find(function (x) { return x.id === id; }); }
  function courseById(id) { return DB.courses.find(function (x) { return x.id === id; }); }
  function questionById(id) { return DB.questions.find(function (x) { return x.id === id; }); }

  function onSubjects() { return DB.subjects.filter(function (s) { return s.status === 'on'; }).sort(function (a, b) { return a.sort - b.sort; }); }
  function onRoutes() {
    return DB.routes.filter(function (r) { const sub = subjectById(r.subjectId); return r.status === 'on' && sub && sub.status === 'on'; })
      .sort(function (a, b) { return a.sort - b.sort; });
  }
  function onStagesOfSubject(subjectId) {
    return DB.stages.filter(function (x) { return x.subjectId === subjectId && x.status === 'on'; }).sort(function (a, b) { return a.sort - b.sort; });
  }
  function onCoursesOfStage(stageId) {
    return DB.courses.filter(function (c) { return c.stageId === stageId && c.status === 'on'; }).sort(function (a, b) { return a.sort - b.sort; });
  }
  function onQuestionsOfStage(stageId) {
    return DB.questions.filter(function (q) { return q.stageId === stageId && q.status === 'on'; }).sort(function (a, b) { return a.sort - b.sort; });
  }
  function routeVisibleStages(rt) {
    return rt.stageIds.map(stageById).filter(function (s) { return s && s.status === 'on' && s.subjectId === rt.subjectId; });
  }
  function routeVisibleCourses(rt) {
    const ids = [];
    routeVisibleStages(rt).forEach(function (s) {
      onCoursesOfStage(s.id).forEach(function (c) { if (ids.indexOf(c.id) < 0) ids.push(c.id); });
    });
    return ids.map(courseById);
  }
  function isDone(studentId, courseId) {
    return DB.completions.some(function (c) { return c.studentId === studentId && c.courseId === courseId; });
  }
  function routeProgress(studentId, rt) {
    const cs = routeVisibleCourses(rt);
    const done = cs.filter(function (c) { return isDone(studentId, c.id); }).length;
    return { done: done, total: cs.length, pct: cs.length ? Math.round(done * 100 / cs.length) : 0 };
  }
  function stageProgress(studentId, stage) {
    const cs = onCoursesOfStage(stage.id);
    const done = cs.filter(function (c) { return isDone(studentId, c.id); }).length;
    return { done: done, total: cs.length, pct: cs.length ? Math.round(done * 100 / cs.length) : 0 };
  }
  function myStats(studentId) {
    const comps = DB.completions.filter(function (c) { return c.studentId === studentId; });
    const ans = DB.answers.filter(function (a) { return a.studentId === studentId; });
    const correct = ans.filter(function (a) { return a.result === 'correct'; }).length;
    const ivDone = DB.interviews.filter(function (i) { return i.studentId === studentId && i.status === 'done'; });
    const wrong = DB.wrongItems.filter(function (w) { return w.studentId === studentId && w.status === 'active'; }).length;
    return { doneCourses: comps.length, answers: ans.length, correct: correct, rate: ans.length ? Math.round(correct * 100 / ans.length) : 0, interviewDone: ivDone.length, wrong: wrong };
  }
  function touchRecent(studentId, courseId) {
    const ex = DB.recentLearn.find(function (r) { return r.studentId === studentId && r.courseId === courseId; });
    if (ex) ex.at = U.now();
    else DB.recentLearn.push({ studentId: studentId, courseId: courseId, at: U.now() });
    Store.save();
  }

  /* ---------- 刷题统计辅助（题型构成 / 学科总览 / 阶段练习状态） ---------- */
  const TYPE_ORDER = ['judge', 'single', 'multi', 'short'];
  const LV_LABEL = { basic: '基础', advanced: '进阶' };
  function levelTagHtml(level) {
    return '<span class="lv ' + (level === 'advanced' ? 'advanced' : 'basic') + '">' + (level === 'advanced' ? '进阶' : '基础') + '</span>';
  }
  function typeChipsHtml(counts) {
    return '<div class="type-chips">' + TYPE_ORDER.map(function (t) {
      if (!counts[t]) return '';
      return '<span class="tchip t-' + t + '"><i></i>' + TYPE_LABEL[t] + ' ' + counts[t] + '</span>';
    }).join('') + '</div>';
  }
  function rateColor(rate) { return rate >= 80 ? 'green' : (rate >= 60 ? 'amber' : 'red'); }
  function stagePracticeStats(s, sg) {
    const qs = onQuestionsOfStage(sg.id);
    const counts = { judge: 0, single: 0, multi: 0, short: 0 };
    qs.forEach(function (q) { if (counts[q.type] !== undefined) counts[q.type] += 1; });
    const prs = DB.practices.filter(function (p) { return p.studentId === s.id && p.stageId === sg.id && p.finishedAt && p.mode === 'normal'; });
    const last = prs.slice().sort(function (a, b) { return new Date(b.finishedAt) - new Date(a.finishedAt); })[0] || null;
    const lastRate = last && last.total ? Math.round(last.correct * 100 / last.total) : null;
    const ans = DB.answers.filter(function (a) { if (a.studentId !== s.id) return false; const q = questionById(a.questionId); return q && q.stageId === sg.id; });
    const ok = ans.filter(function (a) { return a.result === 'correct'; }).length;
    const wrong = DB.wrongItems.filter(function (w) { if (w.studentId !== s.id || w.status !== 'active') return false; const q = questionById(w.questionId); return q && q.stageId === sg.id; }).length;
    return { total: qs.length, counts: counts, times: prs.length, last: last, lastRate: lastRate, answers: ans.length, rate: ans.length ? Math.round(ok * 100 / ans.length) : null, wrong: wrong };
  }
  function subjectPracticeStats(s, sub) {
    const stgs = onStagesOfSubject(sub.id).filter(function (sg) { return onQuestionsOfStage(sg.id).length > 0; });
    const counts = { judge: 0, single: 0, multi: 0, short: 0 };
    let totalQ = 0;
    stgs.forEach(function (sg) {
      onQuestionsOfStage(sg.id).forEach(function (q) { totalQ += 1; if (counts[q.type] !== undefined) counts[q.type] += 1; });
    });
    const stageSet = stgs.map(function (sg) { return sg.id; });
    const ans = DB.answers.filter(function (a) { if (a.studentId !== s.id) return false; const q = questionById(a.questionId); return q && stageSet.indexOf(q.stageId) >= 0; });
    const ok = ans.filter(function (a) { return a.result === 'correct'; }).length;
    const wrong = DB.wrongItems.filter(function (w) { if (w.studentId !== s.id || w.status !== 'active') return false; const q = questionById(w.questionId); return q && stageSet.indexOf(q.stageId) >= 0; }).length;
    return { stages: stgs, counts: counts, totalQ: totalQ, answers: ans.length, rate: ans.length ? Math.round(ok * 100 / ans.length) : null, wrong: wrong };
  }
  function rateBadgeHtml(rate) {
    if (rate == null) return '<span class="badge gray">未练过</span>';
    return '<span class="badge ' + rateColor(rate) + '">上次正确率 ' + rate + '%</span>';
  }
  function emptyBox(text, actions) {
    return '<div class="empty-box"><span class="big">📭</span><div>' + text + '</div>' + (actions ? '<div class="actions">' + actions + '</div>' : '') + '</div>';
  }
  function avatarHtml(s, size) {
    if (s.avatarImg) return '<span class="avatar avatar-' + size + '"><img src="' + esc(s.avatarImg) + '" alt="头像"></span>';
    return '<span class="avatar avatar-' + size + ' tone-' + (s.avatarTone || 1) + '">' + esc(s.avatarEmoji || '🙂') + '</span>';
  }
  function gradeClass(grade) { return GRADE_CLASS[grade] || 'blue'; }

  /* ========================================================
     学员端布局
     ======================================================== */
  function renderShell(content, active) {
    const s = st();
    const nav = [
      ['home', '首页', '#/student/home'],
      ['routes', '学习路线', '#/student/routes'],
      ['practice', '刷题', '#/student/practice'],
      ['interview', 'AI 面试', '#/student/interview'],
      ['wrong', '错题本', '#/student/wrong'],
      ['records', '学习记录', '#/student/records'],
      ['interviews', '面试记录', '#/student/interviews']
    ];
    document.getElementById('app').innerHTML =
      '<div class="s-page">' +
      '<header class="s-topbar"><div class="s-topbar-in">' +
      '<a class="brand" href="#/student/home"><span class="brand-logo">云</span><span class="brand-name">云枢智学</span></a>' +
      '<nav class="s-nav">' + nav.map(function (n) { return '<a href="' + n[2] + '" class="' + (n[0] === active ? 'active' : '') + '">' + n[1] + '</a>'; }).join('') + '</nav>' +
      '<div class="s-user"><a class="s-user-link" href="#/student/profile" title="个人信息">' + avatarHtml(s, 'sm') + '<span class="s-user-name">' + esc(s.nickname) + '</span></a>' +
      '<button class="icon-btn" id="stu-logout" type="button" title="退出登录">' + icon('logout') + '</button></div>' +
      '</div></header>' +
      '<main class="s-main">' + content + '</main>' +
      '<footer class="s-footer">云枢智学 · 学员端交互原型 · 演示数据仅保存在本机浏览器</footer>' +
      '</div>';
    const lo = document.getElementById('stu-logout');
    if (lo) lo.onclick = function () { Store.logoutStudent(); location.hash = '#/student/login'; };
  }

  /* ========================================================
     登录 / 注册
     ======================================================== */
  route(/^\/student\/login$/, function () {
    if (st()) { location.hash = '#/student/home'; return; }
    document.getElementById('app').innerHTML =
      '<div class="auth-page"><div class="auth-wrap">' +
      '<div class="auth-side">' +
      '<div class="brand" style="color:#fff"><span class="brand-logo" style="background:rgba(255,255,255,.22)">云</span><span class="brand-name">云枢智学</span></div>' +
      '<div><h1>学得清楚，练得扎实</h1><p>沿学习路线看 B 站课程，按阶段刷题巩固，再用 AI 面试检验掌握情况，拿到属于你的面试报告。</p></div>' +
      '<div class="auth-points"><div>' + icon('flag', 16) + ' 多方向学习路线，阶段清晰</div><div>' + icon('target', 16) + ' 四种题型即时判定，自动收录错题</div><div>' + icon('sparkles', 16) + ' AI 面试官陪你模拟面试并出具报告</div></div>' +
      '</div>' +
      '<div class="auth-form">' +
      '<h2>学员登录</h2><p class="auth-sub">欢迎回来，继续你的学习之旅</p>' +
      '<form id="login-form" autocomplete="off">' +
      '<div class="field"><label>手机号</label><input class="input" id="lg-phone" maxlength="11" placeholder="请输入 11 位手机号"></div>' +
      '<div class="field"><label>密码</label><input class="input" id="lg-pwd" type="password" placeholder="请输入密码"></div>' +
      '<div class="form-err" id="lg-err"></div>' +
      '<button class="btn primary block lg" type="submit">登 录</button>' +
      '</form>' +
      '<div class="auth-links"><span>还没有账号？<a href="#/student/register" class="link">立即注册</a></span><a href="#/" class="link muted">返回原型首页</a></div>' +
      '<div class="demo-box"><b>演示账号</b><span>13800138000 / 123456</span><button type="button" class="btn sm outline" id="fill-demo">一键填入</button></div>' +
      '</div></div></div>';
    document.getElementById('fill-demo').onclick = function () {
      document.getElementById('lg-phone').value = '13800138000';
      document.getElementById('lg-pwd').value = '123456';
    };
    document.getElementById('login-form').onsubmit = function (e) {
      e.preventDefault();
      const phone = document.getElementById('lg-phone').value.trim();
      const pwd = document.getElementById('lg-pwd').value;
      if (!PHONE_RE.test(phone)) { document.getElementById('lg-err').textContent = '请输入正确的 11 位手机号'; return; }
      if (!pwd) { document.getElementById('lg-err').textContent = '请输入密码'; return; }
      const r = Store.loginStudent(phone, pwd);
      if (!r.ok) { document.getElementById('lg-err').textContent = r.msg; return; }
      toast('登录成功，欢迎回来', 'ok');
      location.hash = '#/student/home';
    };
  }, { title: '学员登录' });

  route(/^\/student\/register$/, function () {
    if (st()) { location.hash = '#/student/home'; return; }
    document.getElementById('app').innerHTML =
      '<div class="auth-page"><div class="auth-wrap">' +
      '<div class="auth-side">' +
      '<div class="brand" style="color:#fff"><span class="brand-logo" style="background:rgba(255,255,255,.22)">云</span><span class="brand-name">云枢智学</span></div>' +
      '<div><h1>加入云枢智学</h1><p>注册只需手机号和密码，无需短信验证码，注册成功后将自动登录。</p></div>' +
      '<div class="auth-points"><div>' + icon('check', 16) + ' 完全免费，所有学习内容对注册学员开放</div><div>' + icon('check', 16) + ' 自由学习任意学习路线与阶段</div><div>' + icon('check', 16) + ' 学习记录、错题本、面试报告永久保存</div></div>' +
      '</div>' +
      '<div class="auth-form">' +
      '<h2>注册学员账号</h2><p class="auth-sub">填写以下信息即可开始学习</p>' +
      '<form id="reg-form" autocomplete="off">' +
      '<div class="field"><label>手机号 <span class="req">*</span></label><input class="input" id="rg-phone" maxlength="11" placeholder="请输入 11 位手机号"></div>' +
      '<div class="field"><label>密码 <span class="req">*</span></label><input class="input" id="rg-pwd" type="password" placeholder="6～20 位，至少包含字母和数字"></div>' +
      '<div class="field"><label>确认密码 <span class="req">*</span></label><input class="input" id="rg-pwd2" type="password" placeholder="请再次输入密码"></div>' +
      '<div class="field"><label>昵称（选填）</label><input class="input" id="rg-nick" maxlength="20" placeholder="不填则默认「学员 + 随机数字」"></div>' +
      '<div class="form-err" id="rg-err"></div>' +
      '<button class="btn primary block lg" type="submit">注册并登录</button>' +
      '</form>' +
      '<div class="auth-links"><span>已有账号？<a href="#/student/login" class="link">直接登录</a></span><a href="#/" class="link muted">返回原型首页</a></div>' +
      '</div></div></div>';
    document.getElementById('reg-form').onsubmit = function (e) {
      e.preventDefault();
      const phone = document.getElementById('rg-phone').value.trim();
      const pwd = document.getElementById('rg-pwd').value;
      const pwd2 = document.getElementById('rg-pwd2').value;
      const nick = document.getElementById('rg-nick').value.trim();
      const err = document.getElementById('rg-err');
      if (!PHONE_RE.test(phone)) { err.textContent = '请输入正确的 11 位手机号'; return; }
      if (DB.students.some(function (s) { return s.phone === phone; })) { err.textContent = '该手机号已注册，请直接登录'; return; }
      if (!PW_RE.test(pwd)) { err.textContent = '密码需为 6～20 位，且至少包含字母和数字'; return; }
      if (pwd !== pwd2) { err.textContent = '两次输入的密码不一致'; return; }
      const tones = [1, 2, 3, 4, 5, 6];
      const student = {
        id: U.uid('st'), phone: phone, password: pwd,
        nickname: nick || ('学员' + Math.floor(1000 + Math.random() * 9000)),
        avatarEmoji: Store.AVATARS[Math.floor(Math.random() * Store.AVATARS.length)],
        avatarTone: tones[Math.floor(Math.random() * tones.length)], avatarImg: null,
        status: 'on', createdAt: U.now(), lastLoginAt: U.now()
      };
      DB.students.push(student);
      Store.save();
      const r = Store.loginStudent(phone, pwd);
      if (r.ok) { toast('注册成功，已自动登录 🎉', 'ok'); location.hash = '#/student/home'; }
      else { err.textContent = r.msg; }
    };
  }, { title: '注册学员账号' });

  /* ========================================================
     首页
     ======================================================== */
  function getContinue(studentId) {
    const list = DB.recentLearn.filter(function (r) { return r.studentId === studentId; }).sort(function (a, b) { return new Date(b.at) - new Date(a.at); });
    for (let i = 0; i < list.length; i++) {
      const c = courseById(list[i].courseId);
      if (!c || c.status !== 'on') continue;
      const sg = stageById(c.stageId);
      if (!sg || sg.status !== 'on') continue;
      const sub = subjectById(sg.subjectId);
      if (!sub || sub.status !== 'on') continue;
      return { c: c, sg: sg, sub: sub, at: list[i].at };
    }
    return null;
  }

  /* ---------- 路线封面：用「图标 + 去掉泛化后缀的短名称」代替生硬截取前两个字 ---------- */
  const ROUTE_ICON_RULES = [
    [/agent|智能体/i, '🤖'],
    [/大模型|llm|rag|prompt|提示词/i, '🧠'],
    [/java|spring|后端|mysql|数据库/i, '☕'],
    [/前端|web|vue|react|html|css|javascript/i, '🎨'],
    [/数据|分析|python|pandas/i, '📊'],
    [/ai|人工智能|机器学习|全栈/i, '✨']
  ];
  function routeShortName(rt) {
    let n = String(rt.name || '').replace(/\s+/g, ' ').trim();
    n = n.replace(/(学习)?路线$/, '').trim();
    let prev;
    do {
      prev = n;
      n = n.replace(/(开发|速成|入门|进阶|实战|学习)$/, '').trim();
    } while (n && n !== prev);
    return n || String(rt.name || '路线').trim();
  }
  function routeIcon(rt) {
    const sub = subjectById(rt.subjectId) || {};
    const text = (rt.name || '') + ' ' + (sub.name || '');
    for (let i = 0; i < ROUTE_ICON_RULES.length; i++) {
      if (ROUTE_ICON_RULES[i][0].test(text)) return ROUTE_ICON_RULES[i][1];
    }
    return '📚';
  }
  function routeCoverHtml(rt, extraClass) {
    return '<div class="route-cover ' + (extraClass || '') + ' tone-' + (rt.tone || 1) + '" title="' + esc(rt.name) + '">' +
      '<span class="route-cover-ico">' + routeIcon(rt) + '</span>' +
      '<span class="route-cover-name">' + esc(routeShortName(rt)) + '</span></div>';
  }

  function routeCardHtml(studentId, rt) {
    const sub = subjectById(rt.subjectId);
    const pr = routeProgress(studentId, rt);
    const stages = routeVisibleStages(rt);
    return '<a class="route-card" href="#/student/route/' + rt.id + '">' +
      routeCoverHtml(rt) +
      '<div class="route-body">' +
      '<div class="route-name">' + esc(rt.name) + '</div>' +
      '<div class="route-desc">' + esc(rt.desc || '') + '</div>' +
      '<div class="route-meta"><span>' + icon('layers', 13) + ' ' + stages.length + ' 个阶段</span><span>' + icon('video', 13) + ' ' + pr.total + ' 门课程</span>' + (sub ? '<span class="badge blue">' + esc(sub.name) + '</span>' : '') + '</div>' +
      '<div class="route-prog"><div class="progress"><i style="width:' + pr.pct + '%"></i></div><span>' + pr.done + '/' + pr.total + ' · ' + pr.pct + '%</span></div>' +
      '</div></a>';
  }

  /* ---------- 首页扩展：刷题练习版块 / AI 面试版块 ---------- */
  function homeStageCardHtml(s, sg) {
    const st = stagePracticeStats(s, sg);
    return '<div class="home-stage-card">' +
      '<div class="hsc-top"><b>' + esc(sg.name) + '</b>' + rateBadgeHtml(st.lastRate) + '</div>' +
      '<div class="hsc-desc">' + esc(sg.desc || '') + '</div>' +
      typeChipsHtml(st.counts) +
      '<div class="hsc-meta"><span>' + icon('clipboard', 13) + ' 共 ' + st.total + ' 题</span>' +
      '<span>' + icon('check', 13) + ' ' + (st.times ? '已练 ' + st.times + ' 次' : '尚未练习') + '</span>' +
      (st.wrong ? '<span class="badge amber">错题 ' + st.wrong + '</span>' : '') + '</div>' +
      '<div class="hsc-foot"><span class="sm muted">' + (st.last ? '上次练习 ' + U.fmtMD(st.last.finishedAt) : '学完课程来刷题巩固') + '</span>' +
      '<button class="btn sm primary" type="button" data-home-practice="' + sg.id + '">' + (st.times ? '再练一次' : '开始练习') + '</button></div>' +
      '</div>';
  }

  function homePracticeHtml(s) {
    let groups = '';
    onSubjects().forEach(function (sub) {
      const ss = subjectPracticeStats(s, sub);
      if (!ss.stages.length) return;
      const shown = ss.stages.slice(0, 3);
      groups += '<div class="home-group"><div class="home-group-head"><b>' + esc(sub.name) + '</b>' +
        '<span class="muted sm">可练 ' + ss.stages.length + ' 个阶段 · ' + ss.totalQ + ' 道题</span>' +
        (ss.rate == null ? '<span class="badge gray">暂无练习记录</span>' : '<span class="badge ' + rateColor(ss.rate) + '">我的正确率 ' + ss.rate + '%</span>') +
        (ss.wrong ? '<span class="badge amber">错题 ' + ss.wrong + '</span>' : '') +
        (ss.stages.length > shown.length ? '<a class="link sm" href="#/student/practice">还有 ' + (ss.stages.length - shown.length) + ' 个阶段，去刷题页查看 →</a>' : '') +
        '</div><div class="home-stage-grid">' + shown.map(function (sg) { return homeStageCardHtml(s, sg); }).join('') + '</div></div>';
    });
    if (!groups) return '';
    return '<div class="sec-head"><h2>刷题练习</h2><a class="link sm" href="#/student/practice">查看全部 →</a></div>' + groups;
  }

  function homeInterviewHtml(s) {
    const subs = onSubjects();
    if (!subs.length) return '';
    const submitted = DB.interviews.filter(function (iv) {
      return iv.studentId === s.id && ['scoring', 'done', 'failed'].indexOf(iv.status) >= 0;
    }).sort(function (a, b) { return new Date(b.submittedAt || b.startedAt) - new Date(a.submittedAt || a.startedAt); });
    const latest = submitted[0] || null;
    let latestHtml = '';
    if (latest) {
      const lsub = subjectById(latest.subjectId);
      let mid = '';
      if (latest.status === 'done') {
        mid = '<b class="hiv-l-score">' + latest.score + '<small>分</small></b><span class="grade-badge grade-' + gradeClass(latest.grade) + '">' + esc(latest.grade) + '</span>' +
          '<a class="btn sm primary" href="#/student/interview/report/' + latest.id + '">查看报告</a>';
      } else if (latest.status === 'failed') {
        mid = '<span class="badge red">' + icon('x', 13) + ' 评分失败</span>' +
          '<button class="btn sm primary" type="button" id="home-regrade" data-iv="' + latest.id + '">' + icon('refresh', 14) + ' 重新评分</button>';
      } else {
        mid = '<span class="badge blue">评分中</span><a class="btn sm outline" href="#/student/interview/report/' + latest.id + '">查看进度</a>';
      }
      latestHtml = '<div class="home-iv-latest">' +
        '<span class="iv-ico tone-' + ((lsub ? (lsub.sort % 6) : 1) || 1) + '">' + icon('sparkles', 22) + '</span>' +
        '<div class="hiv-l-info"><span class="muted sm">最近一次面试' + (latest.submittedAt ? ' · 提交于 ' + U.fmtDT(latest.submittedAt) : '') + '</span><b>' + esc(lsub ? lsub.name : '未知学科') + ' · 模拟面试</b></div>' +
        '<div class="hiv-l-right">' + mid + '</div></div>';
    }
    const cards = subs.map(function (sub) {
      const pool = DB.interviewQuestions.filter(function (q) { return q.subjectId === sub.id && q.status === 'on'; });
      const ongoing = DB.interviews.find(function (iv) { return iv.studentId === s.id && iv.subjectId === sub.id && iv.status === 'ongoing'; });
      let doneCnt = 0;
      if (ongoing) {
        doneCnt = ongoing.questionIds.filter(function (id) { return String(ongoing.answers[id] || '').trim().length > 0; }).length;
      }
      return '<div class="home-iv-card">' +
        '<div class="hiv-top"><span class="iv-ico tone-' + ((sub.sort % 6) || 1) + '">' + icon('sparkles', 22) + '</span><div style="min-width:0"><b>' + esc(sub.name) + '</b><div class="hsc-desc">' + esc(sub.desc || '') + '</div></div></div>' +
        '<div class="hiv-meta"><span class="badge indigo">抽取 ' + sub.n + ' 题</span><span class="badge ' + (pool.length ? 'green' : 'gray') + '">可抽 ' + pool.length + ' 题</span>' + (ongoing ? '<span class="badge amber">面试进行中</span>' : '') + '</div>' +
        '<div class="hiv-actions">' +
        (ongoing
          ? '<a class="btn sm primary" href="#/student/interview/session/' + ongoing.id + '">' + icon('play', 13) + ' 继续上次面试</a><span class="sm muted">已答 ' + doneCnt + '/' + ongoing.questionIds.length + ' 题</span>'
          : '<button class="btn sm primary" type="button" data-home-iv="' + sub.id + '" ' + (pool.length ? '' : 'disabled') + '>' + icon('sparkles', 14) + ' 开始面试</button>' + (pool.length ? '' : '<span class="sm muted">暂无可面试题目</span>')) +
        '</div></div>';
    }).join('');
    return '<div class="sec-head"><h2>AI 面试</h2><a class="link sm" href="#/student/interviews">面试记录 →</a></div>' + latestHtml + '<div class="home-iv-grid">' + cards + '</div>';
  }

  route(/^\/student\/home$/, function () {
    expireOngoing();
    const s = st();
    const stats = myStats(s.id);
    const cont = getContinue(s.id);
    let routesHtml = '';
    onSubjects().forEach(function (sub) {
      const rts = onRoutes().filter(function (r) { return r.subjectId === sub.id; });
      if (!rts.length) return;
      routesHtml += '<div class="subject-block"><div class="subject-head"><h3>' + esc(sub.name) + '</h3><span>' + esc(sub.desc || '') + '</span></div>' +
        '<div class="route-grid">' + rts.map(function (rt) { return routeCardHtml(s.id, rt); }).join('') + '</div></div>';
    });
    const content =
      '<section class="promo-banner">' +
      '<span class="promo-deco-dots"></span><span class="promo-deco-ring"></span><span class="promo-deco-ring2"></span>' +
      '<div class="promo-content">' +
      '<span class="promo-eyebrow">✨ 学 · 练 · 测 一站式 AI 学习平台</span>' +
      '<div class="promo-greet">你好，' + esc(s.nickname) + ' 👋 今天也要继续加油！</div>' +
      '<h1 class="promo-title">沿着<em>路线</em>学 · 带着<em>目标</em>练 · 像<em>面试</em>一样检验</h1>' +
      '<p class="promo-sub">B 站课程按阶段编排，四种题型即时判定与解析，错题自动归集巩固，AI 面试官统一评分并生成面试报告。</p>' +
      '<div class="promo-tags">' +
      '<span class="promo-tag">🚩 多方向学习路线</span>' +
      '<span class="promo-tag">🎯 四题型即时判定</span>' +
      '<span class="promo-tag">📌 错题自动归集</span>' +
      '<span class="promo-tag">🤖 AI 面试报告</span>' +
      '</div>' +
      '<div class="promo-actions">' +
      '<a class="btn promo-main" href="#/student/routes">开始学习 ' + icon('arrowRight', 16) + '</a>' +
      '<a class="btn promo-ghost" href="#/student/interview">' + icon('sparkles', 16) + ' 来一场 AI 面试</a>' +
      '</div>' +
      '<div class="promo-stats">' +
      '<div class="promo-stat"><b>' + stats.doneCourses + '</b><span>已学完课程</span></div>' +
      '<div class="promo-stat"><b>' + stats.rate + '%</b><span>刷题正确率</span></div>' +
      '<div class="promo-stat"><b>' + stats.interviewDone + '</b><span>AI 面试完成</span></div>' +
      '</div>' +
      '</div>' +
      '<div class="promo-collage" aria-hidden="true">' +
      '<div class="pc-card pc-report">' +
      '<div class="pc-report-top"><span class="pc-tag purple">' + icon('sparkles', 11) + ' AI 面试报告</span><span class="pc-report-sub">Agent 开发</span></div>' +
      '<div class="pc-report-main"><span class="pc-score">86<small>分</small></span><div><span class="pc-grade">良好</span><div class="pc-note">逐题点评 · 学习建议已生成</div></div></div>' +
      '</div>' +
      '<div class="pc-card pc-course">' +
      '<div class="pc-course-cover">' + icon('play', 18) + '</div>' +
      '<div class="pc-course-info"><b>RAG 入门：让大模型读懂你的文档</b><span>AI 全栈开发 · 大模型应用入门</span><span class="pc-chip ok">' + icon('check', 11) + ' 已学完</span></div>' +
      '</div>' +
      '<div class="pc-card pc-quiz">' +
      '<div class="pc-quiz-top"><span class="pc-tag">单选题</span><span class="pc-prog">第 1 / 5 题</span></div>' +
      '<div class="pc-quiz-stem">调用大模型 API 时，控制输出随机性 / 多样性的参数是？</div>' +
      '<div class="pc-opt ok"><span>A. temperature</span><span>✓</span></div>' +
      '<div class="pc-opt"><span>B. timeout</span></div>' +
      '<div class="pc-quiz-fb">' + icon('check', 12) + ' 回答正确 · 解析已展示</div>' +
      '</div>' +
      '</div>' +
      '</section>' +
      '<div class="quick-grid">' +
      '<a class="quick-card" href="#/student/practice"><span class="quick-ico tone-2">' + icon('target', 24) + '</span><div><b>刷题练习</b><span>按阶段刷题 · 即时判定与解析</span></div></a>' +
      '<a class="quick-card" href="#/student/interview"><span class="quick-ico tone-5">' + icon('sparkles', 24) + '</span><div><b>AI 面试</b><span>模拟面试 · 智能评分报告</span></div></a>' +
      '<a class="quick-card" href="#/student/wrong"><span class="quick-ico tone-3">' + icon('book', 24) + '</span><div><b>错题本</b><span>' + (stats.wrong ? '当前有 ' + stats.wrong + ' 道错题待巩固' : '暂无错题，继续保持') + '</span></div></a>' +
      '</div>' +
      (cont
        ? '<div class="sec-head"><h2>继续学习</h2></div>' +
          '<div class="cont-card">' + courseCoverHtml(cont.c) +
          '<div class="cont-info"><b>' + esc(cont.c.name) + '</b><span>' + esc(cont.sub.name) + ' · ' + esc(cont.sg.name) + ' · 最近学习 ' + U.fmtDT(cont.at) + '</span></div>' +
          (isDone(s.id, cont.c.id) ? '<span class="badge green">已学完</span>' : '<span class="badge amber">学习中</span>') +
          '<a class="btn primary" href="' + esc(cont.c.link) + '" target="_blank" rel="noopener" data-watch="' + cont.c.id + '">' + icon('video', 15) + ' 继续观看</a>' +
          '<a class="btn outline" href="#/student/route/' + findRouteOfStage(cont.sg) + '">查看所在路线</a></div>'
        : '') +
      '<div class="sec-head"><h2>学习路线</h2><a class="link sm" href="#/student/routes">查看全部路线 →</a></div>' +
      (routesHtml || emptyBox('暂无上架的学习路线')) +
      homePracticeHtml(s) +
      homeInterviewHtml(s);
    renderShell(content, 'home');
    const root = document.getElementById('app');
    bindCourseActions(root);
    $$('[data-home-practice]', root).forEach(function (btn) {
      btn.onclick = function () {
        const sid = btn.dataset.homePractice;
        if (startPractice(sid, 'normal')) location.hash = '#/student/practice/' + sid;
      };
    });
    $$('[data-home-iv]', root).forEach(function (btn) {
      btn.onclick = function () {
        const sub = subjectById(btn.dataset.homeIv);
        const iv = startInterview(sub);
        if (iv) location.hash = '#/student/interview/session/' + iv.id;
      };
    });
    const rg = document.getElementById('home-regrade');
    if (rg) rg.onclick = function () {
      const cur = DB.interviews.find(function (x) { return x.id === rg.dataset.iv; });
      if (!cur) return;
      cur.status = 'scoring';
      cur.submittedAt = U.now();
      cur.failReason = null;
      Store.save();
      location.hash = '#/student/interview/report/' + cur.id;
    };
  }, { auth: 'student', title: '首页' });

  function findRouteOfStage(stage) {
    const rt = onRoutes().find(function (r) { return r.subjectId === stage.subjectId && r.stageIds.indexOf(stage.id) >= 0; });
    if (rt) return rt.id;
    const any = DB.routes.find(function (r) { return r.subjectId === stage.subjectId; });
    return any ? any.id : '';
  }

  /* ========================================================
     学习路线
     ======================================================== */
  route(/^\/student\/routes$/, function () {
    const s = st();
    let html = '<div class="page-hd"><div><h1>学习路线</h1><div class="sub">选择一个方向，按阶段循序渐进地学习</div></div></div>';
    let any = false;
    onSubjects().forEach(function (sub) {
      const rts = onRoutes().filter(function (r) { return r.subjectId === sub.id; });
      if (!rts.length) return;
      any = true;
      html += '<div class="subject-block"><div class="subject-head"><h3>' + esc(sub.name) + '</h3><span>' + esc(sub.desc || '') + '</span></div>' +
        '<div class="route-grid">' + rts.map(function (rt) { return routeCardHtml(s.id, rt); }).join('') + '</div></div>';
    });
    if (!any) html += emptyBox('暂无上架的学习路线');
    renderShell(html, 'routes');
  }, { auth: 'student', title: '学习路线' });

  /* 课程封面：优先展示具体封面图（assets/covers/*.png），未配置时回退为渐变色 + 播放图标 */
  function courseCoverHtml(c, extraClass) {
    const tone = c.tone || 1;
    if (c.cover) {
      return '<div class="cover cover-has-img ' + (extraClass || '') + '"><img src="' + esc(c.cover) + '" alt="课程封面" loading="lazy" ' +
        'onerror="this.onerror=null;this.parentNode.classList.remove(\'cover-has-img\');this.parentNode.classList.add(\'tone-' + tone + '\');this.remove();"></div>';
    }
    return '<div class="cover ' + (extraClass || '') + ' tone-' + tone + '">' + icon('play', 22) + '</div>';
  }

  function courseRowHtml(s, c) {
    const done = isDone(s.id, c.id);
    return '<div class="course-row">' +
      courseCoverHtml(c) +
      '<div class="course-info"><div class="course-name">' + esc(c.name) + '</div>' +
      '<div class="course-meta">' + (c.up ? '<span>UP 主：' + esc(c.up) + '</span>' : '') + (c.duration ? '<span>时长 ' + esc(c.duration) + '</span>' : '') + (c.desc ? '<span class="course-desc">' + esc(c.desc) + '</span>' : '') + '</div></div>' +
      '<div class="course-actions">' +
      '<a class="btn sm primary" href="' + esc(c.link) + '" target="_blank" rel="noopener" data-watch="' + c.id + '">' + icon('video', 15) + ' 去 B 站观看</a>' +
      '<button class="btn sm ' + (done ? 'done-btn' : 'outline') + '" data-toggle-done="' + c.id + '" type="button">' + (done ? icon('check', 15) + ' 已学完（点击取消）' : '标记已学完') + '</button>' +
      '</div></div>';
  }

  function stageCardHtml(s, sg, idx) {
    const cs = onCoursesOfStage(sg.id);
    const pr = stageProgress(s.id, sg);
    const qn = onQuestionsOfStage(sg.id).length;
    return '<section class="stage-card">' +
      '<div class="stage-hd">' +
      '<div class="stage-title"><span class="stage-idx">' + String(idx + 1).padStart(2, '0') + '</span><div><b>' + esc(sg.name) + '</b><div class="stage-desc">' + esc(sg.desc || '') + '</div></div></div>' +
      '<div class="stage-side"><span class="muted">已学完 ' + pr.done + '/' + pr.total + '</span><div class="progress" style="width:110px"><i style="width:' + pr.pct + '%"></i></div>' +
      (qn ? '<a class="btn sm outline" href="#/student/practice/' + sg.id + '">' + icon('target', 15) + ' 去刷题（' + qn + ' 题）</a>' : '<span class="badge gray">暂无题目</span>') +
      '</div></div>' +
      '<div class="stage-body">' + (cs.length ? cs.map(function (c) { return courseRowHtml(s, c); }).join('') : '<div class="empty">该阶段暂无上架课程</div>') + '</div>' +
      '</section>';
  }

  function bindCourseActions(root) {
    const s = st();
    if (!s) return;
    $$('[data-watch]', root).forEach(function (a) {
      a.addEventListener('click', function () {
        touchRecent(s.id, a.dataset.watch);
        toast('已在新窗口打开 B 站视频，观看完记得回来标记「已学完」哦', 'info');
      });
    });
    $$('[data-toggle-done]', root).forEach(function (b) {
      b.addEventListener('click', function () {
        const cid = b.dataset.toggleDone;
        if (isDone(s.id, cid)) {
          DB.completions = DB.completions.filter(function (x) { return !(x.studentId === s.id && x.courseId === cid); });
          toast('已取消学完标记');
        } else {
          DB.completions.push({ id: U.uid('cmp'), studentId: s.id, courseId: cid, completedAt: U.now() });
          toast('已标记为学完，进度已更新 🎉', 'ok');
        }
        Store.save();
        refresh();
      });
    });
  }

  route(/^\/student\/route\/([^\/]+)$/, function (ctx) {
    const s = st();
    const rt = routeById(decodeURIComponent(ctx.params[0]));
    const sub = rt ? subjectById(rt.subjectId) : null;
    if (!rt || rt.status !== 'on' || !sub || sub.status !== 'on') {
      renderShell(emptyBox('学习路线不存在或已下架', '<a class="btn primary" href="#/student/routes">返回学习路线</a>'), 'routes');
      return;
    }
    const stages = routeVisibleStages(rt);
    const pr = routeProgress(s.id, rt);
    const content =
      '<div class="rd-head">' +
      '<a class="link muted" href="#/student/routes">← 全部学习路线</a>' +
      '<div class="rd-head-main">' + routeCoverHtml(rt, 'route-cover-lg') +
      '<div style="flex:1;min-width:220px">' +
      '<h1>' + esc(rt.name) + ' <span class="badge indigo" style="vertical-align:middle">' + esc(sub.name) + '</span></h1>' +
      '<p>' + esc(rt.desc || '') + '</p>' +
      '<div class="rd-prog"><span>学习进度</span><div class="progress"><i style="width:' + pr.pct + '%"></i></div><b>' + pr.done + ' / ' + pr.total + ' 门已学完（' + pr.pct + '%）</b></div>' +
      '</div></div></div>' +
      (stages.length ? stages.map(function (sg, i) { return stageCardHtml(s, sg, i); }).join('') : emptyBox('该路线暂无上架阶段'));
    renderShell(content, 'routes');
    bindCourseActions(document.getElementById('app'));
  }, { auth: 'student', title: '学习路线详情' });

  /* ========================================================
     刷题
     ======================================================== */
  function practiceStageCardHtml(s, sg) {
    const st = stagePracticeStats(s, sg);
    return '<div class="pstage-card">' +
      '<div class="pstage-top"><b>' + esc(sg.name) + '</b>' + rateBadgeHtml(st.lastRate) + '</div>' +
      '<div class="pstage-desc">' + esc(sg.desc || '') + '</div>' +
      typeChipsHtml(st.counts) +
      '<div class="pstage-meta">' +
      '<span>' + icon('clipboard', 13) + ' 共 ' + st.total + ' 题</span>' +
      '<span>' + icon('check', 13) + ' ' + (st.times ? '已练 ' + st.times + ' 次' : '尚未练习') + '</span>' +
      (st.last ? '<span>上次 ' + U.fmtMD(st.last.finishedAt) + '</span>' : '') +
      (st.wrong ? '<span class="badge amber">错题 ' + st.wrong + '</span>' : '') +
      '</div>' +
      '<div class="pstage-foot">' +
      '<span class="sm muted">' + (st.rate == null ? '逐题即时判定 · 答错自动收录错题本' : '累计正确率 ' + st.rate + '%（' + st.answers + ' 次作答）') + '</span>' +
      '<button class="btn sm primary" data-start-stage="' + sg.id + '" type="button">' + (st.times ? '再练一次' : '开始练习') + '</button>' +
      '</div>' +
      '</div>';
  }

  route(/^\/student\/practice$/, function () {
    const s = st();
    const stats = myStats(s.id);
    let html = '<div class="page-hd"><div><h1>刷题练习</h1><div class="sub">选择学科与阶段开始练习 · 四类题型逐题即时判定，简答题由 AI 批改，答错自动收录到错题本</div></div>' +
      '<a class="btn outline" href="#/student/wrong">' + icon('book', 16) + ' 我的错题本（' + stats.wrong + '）</a></div>';
    html += '<div class="rec-stats">' +
      '<div class="stat-mini"><div class="label">累计作答</div><div class="value">' + stats.answers + '<small> 次</small></div></div>' +
      '<div class="stat-mini"><div class="label">答对次数</div><div class="value">' + stats.correct + '<small> 次</small></div></div>' +
      '<div class="stat-mini"><div class="label">整体正确率</div><div class="value">' + stats.rate + '<small> %</small></div></div>' +
      '<div class="stat-mini"><div class="label">当前错题</div><div class="value">' + stats.wrong + '<small> 道</small></div></div>' +
      '</div>';
    let any = false;
    onSubjects().forEach(function (sub) {
      const ss = subjectPracticeStats(s, sub);
      if (!ss.stages.length) return;
      any = true;
      html += '<section class="subj-panel">' +
        '<div class="subj-head">' +
        '<span class="subj-ico tone-' + ((sub.sort % 6) || 1) + '">' + icon('target', 22) + '</span>' +
        '<div class="subj-info"><b>' + esc(sub.name) + '</b><span>' + esc(sub.desc || '') + '</span></div>' +
        '<div class="subj-stats">' +
        '<div class="ss-item"><b>' + ss.stages.length + '</b><span>可练阶段</span></div>' +
        '<div class="ss-item"><b>' + ss.totalQ + '</b><span>题目总数</span></div>' +
        '<div class="ss-item"><b>' + (ss.rate == null ? '—' : ss.rate + '%') + '</b><span>我的正确率</span></div>' +
        '<div class="ss-item"><b class="' + (ss.wrong ? 'amber' : '') + '">' + ss.wrong + '</b><span>当前错题</span></div>' +
        '</div></div>' +
        '<div class="subj-types"><span class="muted sm">题型构成</span>' + typeChipsHtml(ss.counts) + '</div>' +
        '<div class="stage-grid">' + ss.stages.map(function (sg) { return practiceStageCardHtml(s, sg); }).join('') + '</div>' +
        '</section>';
    });
    if (!any) html += emptyBox('暂无可练习的内容');
    renderShell(html, 'practice');
    $$('[data-start-stage]').forEach(function (btn) {
      btn.onclick = function () {
        const sid = btn.dataset.startStage;
        if (startPractice(sid, 'normal')) location.hash = '#/student/practice/' + sid;
      };
    });
  }, { auth: 'student', title: '刷题练习' });

  /* ---------- 练习引擎 ---------- */
  let PS = null;          // 当前练习状态
  let wrongPending = null; // 错题重练待练题目 id 列表

  function startPractice(stageId, mode, ids) {
    const s = st();
    let qs;
    if (mode === 'wrong') {
      qs = (ids || wrongPending || []).map(questionById).filter(Boolean);
      if (!qs.length) { toast('没有可重练的错题', 'warn'); return false; }
    } else {
      qs = onQuestionsOfStage(stageId);
      if (!qs.length) { toast('该阶段暂无上架题目', 'warn'); return false; }
    }
    const pr = { id: U.uid('pr'), studentId: s.id, stageId: mode === 'wrong' ? null : stageId, mode: mode, startedAt: U.now(), finishedAt: null, total: qs.length, correct: 0 };
    DB.practices.push(pr);
    Store.save();
    PS = { mode: mode, stageId: mode === 'wrong' ? null : stageId, questions: qs.map(function (q) { return q.id; }), index: 0, results: {}, practiceId: pr.id, finished: false };
    return true;
  }

  function arraysEqual(a, b) {
    if (a.length !== b.length) return false;
    for (let i = 0; i < a.length; i++) if (a[i] !== b[i]) return false;
    return true;
  }

  function applyWrong(studentId, questionId, correct) {
    let w = DB.wrongItems.find(function (x) { return x.studentId === studentId && x.questionId === questionId; });
    if (!correct) {
      if (w) {
        if (w.status !== 'active') { w.status = 'active'; w.removedBy = null; w.removedAt = null; }
        w.wrongCount += 1;
        w.lastWrongAt = U.now();
      } else {
        DB.wrongItems.push({ id: U.uid('w'), studentId: studentId, questionId: questionId, wrongCount: 1, lastWrongAt: U.now(), status: 'active', removedBy: null, removedAt: null });
      }
    } else if (w && w.status === 'active') {
      w.status = 'removed';
      w.removedBy = 'auto';
      w.removedAt = U.now();
    }
  }

  function correctAnswerText(q) {
    if (q.type === 'judge') return q.answer === 'T' ? '正确' : '错误';
    if (q.type === 'single') {
      const o = (q.options || []).find(function (x) { return x.k === q.answer; });
      return q.answer + (o ? '. ' + o.text : '');
    }
    if (q.type === 'multi') {
      return (q.answer || []).map(function (k) {
        const o = (q.options || []).find(function (x) { return x.k === k; });
        return k + (o ? '. ' + o.text : '');
      }).join('；');
    }
    return q.reference || '';
  }

  function optHtml(k, text, q, userAns, fb) {
    const selected = fb ? (Array.isArray(userAns) ? userAns.indexOf(k) >= 0 : userAns === k) : false;
    const isCorrectKey = q.type === 'judge' ? q.answer === k : (Array.isArray(q.answer) ? q.answer.indexOf(k) >= 0 : q.answer === k);
    let cls = '';
    if (fb) { if (isCorrectKey) cls = 'correct'; else if (selected) cls = 'wrong'; else cls = 'dim'; }
    const keyChar = q.type === 'judge' ? (k === 'T' ? '✓' : '✗') : k;
    return '<button type="button" class="opt ' + cls + '" data-opt="' + k + '" ' + (fb ? 'disabled' : '') + '><span class="k">' + keyChar + '</span><span>' + esc(text) + '</span></button>';
  }

  function answerAreaHtml(q, fb) {
    const userAns = fb ? fb.answer : null;
    if (q.type === 'judge') {
      return '<div class="opts">' + optHtml('T', '正确', q, userAns, fb) + optHtml('F', '错误', q, userAns, fb) + '</div>';
    }
    if (q.type === 'single' || q.type === 'multi') {
      return '<div class="opts">' + (q.options || []).map(function (o) { return optHtml(o.k, o.text, q, userAns, fb); }).join('') + '</div>';
    }
    return '<textarea class="textarea" id="short-input" rows="6" placeholder="请输入你的回答…" ' + (fb ? 'disabled' : '') + '>' + (fb ? esc(fb.answer) : '') + '</textarea>';
  }

  function feedbackHtml(q, fb) {
    const ok = fb.correct;
    const title = q.type === 'short' ? ('AI 判定：' + fb.aiJudge) : (ok ? '回答正确' : '回答错误');
    const rows = [];
    if (q.type === 'short') {
      if (fb.aiComment) rows.push('<div class="fb-row"><span class="fb-k">AI 点评</span><div>' + esc(fb.aiComment) + '</div></div>');
      rows.push('<div class="fb-row"><span class="fb-k">参考答案</span><div class="pre">' + esc(q.reference || '') + '</div></div>');
    } else {
      rows.push('<div class="fb-row"><span class="fb-k">正确答案</span><div>' + esc(correctAnswerText(q)) + '</div></div>');
    }
    rows.push('<div class="fb-row"><span class="fb-k">解析</span><div class="pre">' + esc(q.analysis || '') + '</div></div>');
    return '<div class="fb ' + (ok ? 'ok' : 'bad') + '"><div class="fb-title">' + icon(ok ? 'check' : 'x', 16) + ' ' + esc(title) + '</div>' + rows.join('') + '</div>';
  }

  function practiceTitle() {
    if (PS.mode === 'wrong') return '错题重练';
    const sg = stageById(PS.stageId);
    return sg ? sg.name : '练习';
  }

  function finishAnswer(q, answer, correct, extra) {
    const s = st();
    const fb = Object.assign({ answer: answer, correct: correct }, extra || {});
    PS.results[q.id] = fb;
    DB.answers.push({
      id: U.uid('ans'), studentId: s.id, questionId: q.id, practiceId: PS.practiceId, mode: PS.mode,
      answer: answer, result: correct ? 'correct' : 'wrong', aiJudge: extra && extra.aiJudge ? extra.aiJudge : null, aiComment: extra && extra.aiComment ? extra.aiComment : null, at: U.now()
    });
    const pr = DB.practices.find(function (p) { return p.id === PS.practiceId; });
    if (pr && correct) pr.correct += 1;
    applyWrong(s.id, q.id, correct);
    Store.save();
    if ((location.hash || '').indexOf('#/student/practice/') === 0) renderPractice();
  }

  function practiceSummaryHtml() {
    const total = PS.questions.length;
    const results = PS.questions.map(function (id) { return PS.results[id] || { correct: false }; });
    const correct = results.filter(function (r) { return r.correct; }).length;
    const rate = total ? Math.round(correct * 100 / total) : 0;
    const breakdown = ['judge', 'single', 'multi', 'short'].map(function (t) {
      const qs = PS.questions.map(questionById).filter(function (q) { return q && q.type === t; });
      if (!qs.length) return '';
      const c = qs.filter(function (q) { return (PS.results[q.id] || {}).correct; }).length;
      return '<span class="bd-chip"><span class="badge ' + TYPE_CLASS[t] + '">' + TYPE_LABEL[t] + '</span> ' + c + '/' + qs.length + ' 答对</span>';
    }).join('');
    return '<div class="summary-card">' +
      '<div class="summary-emoji">🎉</div>' +
      '<h1>练习完成！</h1>' +
      '<p class="muted">' + esc(practiceTitle()) + ' · 全部题目已作答</p>' +
      '<div class="summary-stats"><div><b>' + total + '</b><span>总题数</span></div><div><b>' + correct + '</b><span>答对</span></div><div><b>' + rate + '%</b><span>正确率</span></div></div>' +
      '<div class="summary-bd">' + breakdown + '</div>' +
      '<div class="summary-actions">' +
      '<button class="btn outline" id="btn-again" type="button">' + icon('refresh', 15) + ' 再练一次</button>' +
      (PS.mode === 'wrong'
        ? '<a class="btn primary" href="#/student/wrong">返回错题本</a>'
        : '<a class="btn primary" href="#/student/wrong">回顾错题本</a><a class="btn ghost" href="#/student/practice">返回刷题</a>') +
      '</div></div>';
  }

  function renderPractice() {
    const q = questionById(PS.questions[PS.index]);
    if (!q) { location.hash = '#/student/practice'; return; }
    if (PS.finished) {
      renderShell(practiceSummaryHtml(), 'practice');
      const again = document.getElementById('btn-again');
      if (again) again.onclick = function () {
        if (PS.mode === 'wrong') {
          const s = st();
          const ids = PS.questions.filter(function (qid) { return DB.wrongItems.some(function (w) { return w.studentId === s.id && w.questionId === qid && w.status === 'active'; }); });
          if (!ids.length) { toast('错题已全部掌握，没有可重练的题目啦 🎉', 'ok'); location.hash = '#/student/wrong'; return; }
          if (startPractice(null, 'wrong', ids)) renderPractice();
        } else {
          if (startPractice(PS.stageId, 'normal')) renderPractice();
        }
      };
      return;
    }
    const fb = PS.results[q.id];
    const total = PS.questions.length, idx = PS.index;
    const content =
      '<div class="pr-head">' +
      '<div><a class="link muted" href="#/student/practice">← 返回刷题</a><h1 class="pr-title">' + esc(practiceTitle()) + (PS.mode === 'wrong' ? ' <span class="badge amber" style="vertical-align:middle">错题重练</span>' : '') + '</h1></div>' +
      '<div class="pr-progress"><span>第 <b>' + (idx + 1) + '</b> / ' + total + ' 题</span><div class="progress" style="width:180px"><i style="width:' + Math.round((idx + (fb ? 1 : 0)) * 100 / total) + '%"></i></div></div>' +
      '</div>' +
      '<div class="q-card">' +
      '<div class="q-top"><span class="badge ' + TYPE_CLASS[q.type] + '">' + TYPE_LABEL[q.type] + '</span>' + levelTagHtml(q.level) +
      (q.type === 'multi' ? '<span class="muted q-tip">多选题：全对才得分，少选 / 错选均不得分</span>' : '') +
      (q.type === 'short' ? '<span class="muted q-tip">简答题：提交后由 AI 对照参考答案与评分要点批改</span>' : '') +
      '</div>' +
      '<div class="q-stem">' + esc(q.stem).replace(/\n/g, '<br>') + '</div>' +
      '<div id="q-answer-area">' + answerAreaHtml(q, fb) + '</div>' +
      (fb
        ? feedbackHtml(q, fb) + '<div class="q-actions"><button class="btn primary lg" id="btn-next-q" type="button">' + (idx === total - 1 ? '查看练习小结' : '下一题 ') + icon('arrowRight', 16) + '</button></div>'
        : '<div class="q-actions"><button class="btn primary lg" id="btn-submit-q" type="button">' + (q.type === 'short' ? '提交并交由 AI 批改' : '提 交') + '</button></div>') +
      '</div>' +
      '<div class="practice-dots">' + PS.questions.map(function (qid, i) {
        return '<span class="dot ' + (i === idx ? 'cur ' : '') + (PS.results[qid] ? 'done' : '') + '">' + (i + 1) + '</span>';
      }).join('') + '</div>';
    renderShell(content, 'practice');
    const root = document.getElementById('app');
    if (!fb) {
      if (q.type === 'short') {
        const btn = $('#btn-submit-q', root);
        btn.onclick = function () {
          const text = (($('#short-input') || {}).value || '').trim();
          if (text.length < 5) { toast('请先输入你的回答（至少 5 个字）', 'warn'); return; }
          btn.disabled = true;
          btn.textContent = 'AI 批改中…';
          setTimeout(function () {
            const g = Store.mockGradeShort(q, text);
            finishAnswer(q, text, g.judge === '正确', { aiJudge: g.judge, aiComment: g.comment });
          }, 750);
        };
      } else {
        $$('.opt', root).forEach(function (btn) {
          btn.onclick = function () {
            if (q.type === 'multi') btn.classList.toggle('sel');
            else { $$('.opt', root).forEach(function (b) { b.classList.remove('sel'); }); btn.classList.add('sel'); }
          };
        });
        $('#btn-submit-q', root).onclick = function () {
          const sel = $$('.opt.sel', root).map(function (b) { return b.dataset.opt; });
          if (!sel.length) { toast('请先选择答案', 'warn'); return; }
          let correct;
          let ans;
          if (q.type === 'multi') {
            ans = sel.slice().sort();
            correct = arraysEqual(ans, q.answer.slice().sort());
          } else {
            ans = sel[0];
            correct = ans === q.answer;
          }
          finishAnswer(q, ans, correct, {});
        };
      }
    } else {
      $('#btn-next-q', root).onclick = function () {
        if (PS.index === PS.questions.length - 1) {
          PS.finished = true;
          const pr = DB.practices.find(function (p) { return p.id === PS.practiceId; });
          if (pr) pr.finishedAt = U.now();
          Store.save();
        } else {
          PS.index += 1;
        }
        renderPractice();
      };
    }
  }

  route(/^\/student\/practice\/([^\/]+)$/, function (ctx) {
    const sid = decodeURIComponent(ctx.params[0]);
    if (sid === '__wrong__') {
      if (!PS || PS.mode !== 'wrong') { toast('请从错题本发起错题重练', 'warn'); location.hash = '#/student/wrong'; return; }
    } else {
      const sg = stageById(sid);
      const sub = sg ? subjectById(sg.subjectId) : null;
      if (!sg || sg.status !== 'on' || !sub || sub.status !== 'on') {
        renderShell(emptyBox('阶段不存在或已下架', '<a class="btn primary" href="#/student/practice">返回刷题</a>'), 'practice');
        return;
      }
      if (!PS || PS.mode !== 'normal' || PS.stageId !== sid || PS.finished) {
        if (!startPractice(sid, 'normal')) { location.hash = '#/student/practice'; return; }
      }
    }
    renderPractice();
  }, { auth: 'student', title: '刷题练习' });

  /* ========================================================
     错题本
     ======================================================== */
  let wrongFilter = { subjectId: '', stageId: '' };

  route(/^\/student\/wrong$/, function () {
    const s = st();
    const all = DB.wrongItems.filter(function (w) { return w.studentId === s.id && w.status === 'active'; })
      .map(function (w) { return { w: w, q: questionById(w.questionId) }; })
      .filter(function (x) { return x.q; });
    const subIds = [];
    all.forEach(function (x) {
      const sg = stageById(x.q.stageId);
      if (sg && subIds.indexOf(sg.subjectId) < 0) subIds.push(sg.subjectId);
    });
    if (wrongFilter.subjectId && subIds.indexOf(wrongFilter.subjectId) < 0) { wrongFilter.subjectId = ''; wrongFilter.stageId = ''; }
    const stageOpts = wrongFilter.subjectId
      ? DB.stages.filter(function (sg) { return sg.subjectId === wrongFilter.subjectId && all.some(function (x) { return x.q.stageId === sg.id; }); }).sort(function (a, b) { return a.sort - b.sort; })
      : [];
    if (wrongFilter.stageId && !stageOpts.some(function (sg) { return sg.id === wrongFilter.stageId; })) wrongFilter.stageId = '';
    const list = all.filter(function (x) {
      if (wrongFilter.subjectId) {
        const sg = stageById(x.q.stageId);
        if (!sg || sg.subjectId !== wrongFilter.subjectId) return false;
      }
      if (wrongFilter.stageId && x.q.stageId !== wrongFilter.stageId) return false;
      return true;
    }).sort(function (a, b) { return new Date(b.w.lastWrongAt) - new Date(a.w.lastWrongAt); });

    const repracticable = list.filter(function (x) {
      const sg = stageById(x.q.stageId);
      return x.q.status === 'on' && sg && sg.status === 'on' && (subjectById(sg.subjectId) || {}).status === 'on';
    });

    const itemsHtml = list.map(function (x) {
      const sg = stageById(x.q.stageId);
      const sub = sg ? subjectById(sg.subjectId) : null;
      const off = x.q.status !== 'on';
      return '<div class="wrong-item">' +
        '<div class="wrong-main">' +
        '<div style="display:flex;gap:6px;flex-wrap:wrap"><span class="badge ' + TYPE_CLASS[x.q.type] + '">' + TYPE_LABEL[x.q.type] + '</span>' + levelTagHtml(x.q.level) + (off ? '<span class="badge gray">题目已下架</span>' : '') + '</div>' +
        '<div class="wrong-stem">' + esc(U.truncate(x.q.stem, 96)) + '</div>' +
        '<div class="wrong-meta"><span>' + esc(sub ? sub.name : '') + ' · ' + esc(sg ? sg.name : '') + '</span><span>错误次数：<b>' + x.w.wrongCount + '</b> 次</span><span>最近答错：' + U.fmtDT(x.w.lastWrongAt) + '</span></div>' +
        '</div>' +
        '<div class="wrong-side"><button class="btn sm ghost danger-text" data-remove-wrong="' + x.w.id + '" type="button">' + icon('trash', 14) + ' 移除</button></div>' +
        '</div>';
    }).join('');

    const content =
      '<div class="page-hd"><div><h1>错题本</h1><div class="sub">答错自动收录，重做答对后自动移出，也可以手动移除</div></div>' +
      '<button class="btn primary" id="btn-wrong-practice" type="button" ' + (repracticable.length ? '' : 'disabled') + '>' + icon('target', 16) + ' 开始错题重练（' + repracticable.length + ' 题）</button></div>' +
      '<div class="toolbar">' +
      '<select class="select" id="wf-subject"><option value="">全部学科</option>' + subIds.map(function (id) { const sub = subjectById(id); return sub ? '<option value="' + id + '" ' + (wrongFilter.subjectId === id ? 'selected' : '') + '>' + esc(sub.name) + '</option>' : ''; }).join('') + '</select>' +
      '<select class="select" id="wf-stage" ' + (wrongFilter.subjectId ? '' : 'disabled') + '><option value="">' + (wrongFilter.subjectId ? '全部阶段' : '先选择学科') + '</option>' + stageOpts.map(function (sg) { return '<option value="' + sg.id + '" ' + (wrongFilter.stageId === sg.id ? 'selected' : '') + '>' + esc(sg.name) + '</option>'; }).join('') + '</select>' +
      '<span class="muted sm">当前筛选下共 ' + list.length + ' 道错题（可重练 ' + repracticable.length + ' 题）</span>' +
      '</div>' +
      (itemsHtml || '<div class="empty-box"><span class="big">🎉</span><div>' + (all.length ? '当前筛选条件下没有错题' : '太棒了，当前没有错题，继续保持！') + '</div><div class="actions"><a class="btn primary" href="#/student/practice">去刷题</a></div></div>');
    renderShell(content, 'wrong');

    document.getElementById('wf-subject').onchange = function () {
      wrongFilter.subjectId = this.value; wrongFilter.stageId = ''; refresh();
    };
    const wfStage = document.getElementById('wf-stage');
    if (wfStage) wfStage.onchange = function () { wrongFilter.stageId = this.value; refresh(); };
    $$('[data-remove-wrong]').forEach(function (b) {
      b.onclick = function () {
        U.confirm('确定将这道题移出错题本吗？之后再次答错会重新收录。', {
          okText: '移出', danger: true,
          onOk: function () {
            const w = DB.wrongItems.find(function (x) { return x.id === b.dataset.removeWrong; });
            if (w) { w.status = 'removed'; w.removedBy = 'manual'; w.removedAt = U.now(); Store.save(); toast('已移出错题本'); refresh(); }
          }
        });
      };
    });
    const wp = document.getElementById('btn-wrong-practice');
    wp.onclick = function () {
      const stageOrder = {};
      DB.stages.forEach(function (sg, i) { stageOrder[sg.id] = sg.sort || i; });
      const ids = repracticable.slice().sort(function (a, b) {
        const sa = stageOrder[a.q.stageId] || 0, sb = stageOrder[b.q.stageId] || 0;
        return sa !== sb ? sa - sb : a.q.sort - b.q.sort;
      }).map(function (x) { return x.q.id; });
      if (!ids.length) { toast('当前没有可重练的错题', 'warn'); return; }
      wrongPending = ids;
      if (startPractice(null, 'wrong', ids)) location.hash = '#/student/practice/__wrong__';
    };
  }, { auth: 'student', title: '错题本' });

  /* ========================================================
     AI 面试
     ======================================================== */
  function expireOngoing() {
    let changed = false;
    const now = Date.now();
    DB.interviews.forEach(function (iv) {
      if (iv.status === 'ongoing' && new Date(iv.expireAt).getTime() < now) { iv.status = 'expired'; changed = true; }
    });
    if (changed) Store.save();
  }

  function startInterview(sub) {
    const s = st();
    const pool = DB.interviewQuestions.filter(function (q) { return q.subjectId === sub.id && q.status === 'on'; });
    if (!pool.length) { toast('该学科暂无可面试题目', 'warn'); return null; }
    const n = Math.max(1, Math.min(sub.n || 5, pool.length));
    const picked = pool.slice().sort(function () { return Math.random() - 0.5; }).slice(0, n);
    const iv = {
      id: U.uid('iv'), studentId: s.id, subjectId: sub.id, status: 'ongoing',
      questionIds: picked.map(function (q) { return q.id; }), answers: {}, currentIndex: 0,
      startedAt: U.now(), expireAt: new Date(Date.now() + 24 * 3600 * 1000).toISOString(),
      submittedAt: null, finishedAt: null, score: null, grade: null, summary: null, details: [], failReason: null
    };
    DB.interviews.push(iv);
    Store.save();
    return iv;
  }

  route(/^\/student\/interview$/, function () {
    expireOngoing();
    const s = st();
    const cards = onSubjects().map(function (sub) {
      const pool = DB.interviewQuestions.filter(function (q) { return q.subjectId === sub.id && q.status === 'on'; });
      const ongoing = DB.interviews.find(function (iv) { return iv.studentId === s.id && iv.subjectId === sub.id && iv.status === 'ongoing'; });
      return '<div class="iv-card">' +
        '<div class="iv-ico tone-' + ((sub.sort % 6) || 1) + '">' + icon('sparkles', 26) + '</div>' +
        '<div class="iv-body"><h3>' + esc(sub.name) + '</h3><p>' + esc(sub.desc || '') + '</p>' +
        '<div class="iv-meta"><span class="badge indigo">抽取 ' + sub.n + ' 题（不足按实际题量）</span><span class="badge ' + (pool.length ? 'green' : 'gray') + '">当前可抽 ' + pool.length + ' 题</span><span class="badge gray">' + icon('clock', 13) + ' 24 小时内可续答</span></div>' +
        '<div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center">' +
        (ongoing
          ? '<a class="btn primary" href="#/student/interview/session/' + ongoing.id + '">继续上次面试</a><button class="btn outline" data-restart="' + sub.id + '" type="button">放弃并重新开始</button><span class="muted sm">进行中：' + ongoing.questionIds.length + ' 题 · 开始于 ' + U.fmtDT(ongoing.startedAt) + '</span>'
          : '<button class="btn primary" data-start-iv="' + sub.id + '" type="button" ' + (pool.length ? '' : 'disabled') + '>开始面试</button>' + (pool.length ? '' : '<span class="muted sm">该学科暂无可面试题目</span>')) +
        '</div></div></div>';
    }).join('');
    const content =
      '<div class="page-hd"><div><h1>AI 面试</h1><div class="sub">选择学科开始一场文字模拟面试，结束后 AI 统一评分并生成面试报告</div></div>' +
      '<a class="btn outline" href="#/student/interviews">' + icon('message', 16) + ' 面试记录</a></div>' +
      (cards ? '<div class="grid grid-2" style="gap:16px">' + cards + '</div>' : emptyBox('暂无上架学科')) +
      '<div class="tips-card"><h4>面试须知</h4><ul>' +
      '<li>按所选学科从面试题库中随机抽题，逐题文字作答，不设每题倒计时；</li>' +
      '<li>答案自动保存，中途退出后 24 小时内可继续作答，超时未提交将记为「已过期未完成」且不生成报告；</li>' +
      '<li>提交后由 AI 统一评分并生成报告：总分与等级、逐题得分与点评、参考答案要点、综合评语与学习建议；</li>' +
      '<li>不限面试次数，可反复练习；AI 评分失败时可点击「重新评分」，无需重新作答。</li>' +
      '</ul></div>';
    renderShell(content, 'interview');
    $$('[data-start-iv]').forEach(function (b) {
      b.onclick = function () {
        const sub = subjectById(b.dataset.startIv);
        const iv = startInterview(sub);
        if (iv) location.hash = '#/student/interview/session/' + iv.id;
      };
    });
    $$('[data-restart]').forEach(function (b) {
      b.onclick = function () {
        const sub = subjectById(b.dataset.restart);
        U.confirm('放弃当前进行中的面试（将标记为「已过期未完成」），并重新开始一场新的面试？', {
          okText: '重新开始',
          onOk: function () {
            const cur = DB.interviews.find(function (iv) { return iv.studentId === s.id && iv.subjectId === sub.id && iv.status === 'ongoing'; });
            if (cur) cur.status = 'expired';
            Store.save();
            const iv = startInterview(sub);
            if (iv) location.hash = '#/student/interview/session/' + iv.id; else refresh();
          }
        });
      };
    });
  }, { auth: 'student', title: 'AI 面试' });

  function renderSession(iv) {
    const q = DB.interviewQuestions.find(function (x) { return x.id === iv.questionIds[iv.currentIndex]; });
    if (!q) { location.hash = '#/student/interviews'; return; }
    const sub = subjectById(iv.subjectId);
    const total = iv.questionIds.length, idx = iv.currentIndex;
    const cur = iv.answers[q.id] || '';
    const answered = iv.questionIds.filter(function (id) { return String(iv.answers[id] || '').trim().length > 0; }).length;
    const remain = total - answered;
    const content =
      '<div class="iv-head">' +
      '<div><a class="link muted" href="#/student/interview">← 返回 AI 面试</a><h1 class="pr-title">' + esc(sub ? sub.name : '') + ' · 模拟面试</h1>' +
      '<div class="muted sm">开始于 ' + U.fmtDT(iv.startedAt) + ' · 请在 ' + U.fmtDT(iv.expireAt) + ' 前完成提交</div></div>' +
      '<div class="iv-head-right"><span>第 <b>' + (idx + 1) + '</b> / ' + total + ' 题</span><div class="progress" style="width:160px"><i style="width:' + Math.round(answered * 100 / total) + '%"></i></div></div>' +
      '</div>' +
      '<div class="dots-row">' + iv.questionIds.map(function (qid, i) {
        const done = String(iv.answers[qid] || '').trim().length > 0;
        return '<button type="button" class="dot ' + (i === idx ? 'cur ' : '') + (done ? 'done' : '') + '" data-jump="' + i + '" title="第 ' + (i + 1) + ' 题">' + (i + 1) + '</button>';
      }).join('') + '</div>' +
      '<div class="q-card">' +
      '<div class="q-top"><span class="badge indigo">第 ' + (idx + 1) + ' 题</span><span class="muted q-tip">文字作答 · 无倒计时 · 答案自动保存</span></div>' +
      '<div class="q-stem">' + esc(q.content || '').replace(/\n/g, '<br>') + '</div>' +
      '<textarea class="textarea" id="iv-answer" rows="8" placeholder="请在这里输入你的回答…">' + esc(cur) + '</textarea>' +
      '<div class="iv-save muted" id="iv-save">答案已自动保存</div>' +
      '<div class="iv-actions">' +
      '<div><button class="btn outline" id="iv-prev" type="button" ' + (idx === 0 ? 'disabled' : '') + '>' + icon('chevronLeft', 16) + ' 上一题</button> ' +
      '<button class="btn outline" id="iv-next" type="button" ' + (idx === total - 1 ? 'disabled' : '') + '>下一题 ' + icon('chevronRight', 16) + '</button></div>' +
      '<button class="btn primary" id="iv-submit" type="button" ' + (remain > 0 ? 'disabled' : '') + '>' + icon('sparkles', 16) + ' 提交面试并生成报告</button>' +
      '</div>' +
      '<div class="iv-remain muted" id="iv-remain">' + (remain > 0 ? ('还有 ' + remain + ' 道题未作答，全部作答后才能提交面试') : '全部题目已作答，可以提交面试啦') + '</div>' +
      '</div>' +
      '<div class="iv-foot"><button class="btn link danger-text" id="iv-abandon" type="button">放弃本次面试</button></div>';
    renderShell(content, 'interview');

    const ta = document.getElementById('iv-answer');
    const saveTip = document.getElementById('iv-save');
    function findIv() { return DB.interviews.find(function (x) { return x.id === iv.id; }); }
    function updateSubmitState() {
      const c = findIv();
      if (!c) return;
      const answeredIds = c.questionIds.filter(function (id) {
        const v = (id === q.id) ? ta.value : (c.answers[id] || '');
        return String(v).trim().length > 0;
      });
      const remainNow = c.questionIds.length - answeredIds.length;
      const btn = document.getElementById('iv-submit');
      if (btn) btn.disabled = remainNow > 0;
      const rem = document.getElementById('iv-remain');
      if (rem) rem.textContent = remainNow > 0 ? ('还有 ' + remainNow + ' 道题未作答，全部作答后才能提交面试') : '全部题目已作答，可以提交面试啦';
      const dot = document.querySelector('.dots-row .dot[data-jump="' + idx + '"]');
      if (dot) dot.classList.toggle('done', String(ta.value).trim().length > 0);
    }
    const debouncedSave = U.debounce(function () {
      const c = findIv();
      if (!c || c.status !== 'ongoing') return;
      c.answers[q.id] = ta.value;
      Store.save();
      saveTip.textContent = '已自动保存 ' + U.fmtT(U.now());
      updateSubmitState();
    }, 400);
    function flush() {
      const c = findIv();
      if (c && c.status === 'ongoing') { c.answers[q.id] = ta.value; Store.save(); }
    }
    ta.addEventListener('input', function () { saveTip.textContent = '正在保存…'; debouncedSave(); });

    function jumpTo(i) {
      flush();
      const c = findIv();
      if (!c) return;
      c.currentIndex = Math.max(0, Math.min(c.questionIds.length - 1, i));
      Store.save();
      renderSession(c);
    }
    document.getElementById('iv-prev').onclick = function () { jumpTo(idx - 1); };
    document.getElementById('iv-next').onclick = function () { jumpTo(idx + 1); };
    $$('.dots-row .dot').forEach(function (d) {
      d.onclick = function () { jumpTo(Number(d.dataset.jump)); };
    });
    document.getElementById('iv-submit').onclick = function () {
      flush();
      const c = findIv();
      if (!c) return;
      const remainNow = c.questionIds.filter(function (id) { return String(c.answers[id] || '').trim().length === 0; }).length;
      if (remainNow > 0) { toast('还有 ' + remainNow + ' 道题未作答', 'warn'); return; }
      U.confirm('提交后将不能修改答案，AI 将统一评分并生成面试报告。确定提交吗？', {
        okText: '提交面试',
        onOk: function () {
          const c2 = findIv();
          if (!c2 || c2.status !== 'ongoing') return;
          c2.status = 'scoring';
          c2.submittedAt = U.now();
          Store.save();
          location.hash = '#/student/interview/report/' + c2.id;
        }
      });
    };
    document.getElementById('iv-abandon').onclick = function () {
      U.confirm('确定放弃本次面试吗？本次记录将标记为「已过期未完成」，不会生成报告。', {
        okText: '放弃面试', danger: true,
        onOk: function () {
          const c = findIv();
          if (c && c.status === 'ongoing') { c.status = 'expired'; Store.save(); }
          location.hash = '#/student/interview';
        }
      });
    };
  }

  route(/^\/student\/interview\/session\/([^\/]+)$/, function (ctx) {
    expireOngoing();
    const s = st();
    const iv = DB.interviews.find(function (x) { return x.id === decodeURIComponent(ctx.params[0]); });
    if (!iv || iv.studentId !== s.id) {
      renderShell(emptyBox('面试记录不存在', '<a class="btn primary" href="#/student/interview">返回 AI 面试</a>'), 'interview');
      return;
    }
    if (iv.status === 'expired') {
      renderShell(emptyBox('该场面试已超过 24 小时未提交，已标记为「已过期未完成」，不生成报告。', '<a class="btn primary" href="#/student/interview">重新发起面试</a><a class="btn outline" href="#/student/interviews">查看面试记录</a>'), 'interview');
      return;
    }
    if (iv.status !== 'ongoing') { location.hash = '#/student/interview/report/' + iv.id; return; }
    renderSession(iv);
  }, { auth: 'student', title: 'AI 面试作答' });

  function finalizeScoring(ivId) {
    const iv = DB.interviews.find(function (x) { return x.id === ivId; });
    if (!iv || iv.status !== 'scoring') return;
    const elapsed = Date.now() - new Date(iv.submittedAt || iv.startedAt).getTime();
    const wait = Math.max(200, 1900 - elapsed);
    setTimeout(function () {
      const cur = DB.interviews.find(function (x) { return x.id === ivId; });
      if (!cur || cur.status !== 'scoring') return;
      const sub = subjectById(cur.subjectId);
      const res = Store.scoreInterview(cur, DB.interviewQuestions, sub ? sub.name : '');
      Object.assign(cur, res);
      Store.save();
      const h = location.hash || '';
      if (h.indexOf('/student/interview/report/' + ivId) >= 0 || h.indexOf('/student/interviews') >= 0 || h.indexOf('/admin/students/') >= 0 || h.indexOf('/student/home') >= 0) {
        refresh();
      }
    }, wait);
  }

  function reportDetailHtml(iv) {
    return '<h3 class="sec-title" style="margin-top:4px">逐题明细（' + (iv.details || []).length + ' 题）</h3>' +
      (iv.details || []).map(function (d, i) {
        const q = DB.interviewQuestions.find(function (x) { return x.id === d.qid; }) || {};
        return '<div class="card d-item">' +
          '<div class="d-head"><div class="d-q"><span class="badge indigo">第 ' + (i + 1) + ' 题</span><span>' + esc(q.content || '（题目已删除）') + '</span></div>' +
          '<div class="d-score">' + d.score + '<small>分</small></div></div>' +
          '<div class="d-row"><span class="fb-k">我的回答</span><div class="pre muted-box">' + esc(d.answer || '（未作答）') + '</div></div>' +
          '<div class="d-row"><span class="fb-k">AI 点评</span><div>' + esc(d.comment || '') + '</div></div>' +
          '<div class="d-row"><span class="fb-k">参考答案要点</span><div class="pre">' + esc(d.reference || q.reference || '') + '</div></div>' +
          '</div>';
      }).join('');
  }

  function renderReport(iv) {
    const sub = subjectById(iv.subjectId);
    const head = '<div class="report-head"><div><a class="link muted" href="#/student/interviews">← 面试记录</a>' +
      '<h1 class="pr-title">' + esc(sub ? sub.name : '') + ' · 面试报告</h1>' +
      '<div class="muted sm">开始 ' + U.fmtDT(iv.startedAt) + (iv.submittedAt ? ' · 提交 ' + U.fmtDT(iv.submittedAt) : '') + ' · 共 ' + iv.questionIds.length + ' 题</div></div>' +
      '<div class="report-actions"><a class="btn outline" href="#/student/interview">' + icon('refresh', 15) + ' 再来一次</a></div></div>';

    if (iv.status === 'scoring') {
      renderShell(head + '<div class="scoring-card"><span class="spin"></span><h2>AI 面试官正在认真批改你的回答…</h2><p>提交时间 ' + U.fmtDT(iv.submittedAt) + '，请稍候，报告生成后会自动展示。</p><p class="muted sm">（原型演示：约 2 秒后自动生成报告）</p></div>', 'interviews');
      finalizeScoring(iv.id);
      return;
    }
    if (iv.status === 'failed') {
      renderShell(head + '<div class="scoring-card"><div style="font-size:42px">⚠️</div><h2>评分失败</h2><p>失败原因：' + esc(iv.failReason || 'AI 服务暂时不可用') + '</p><p>你的作答已经完整保存，无需重新作答，点击下方按钮对已保存的答案重新评分即可。</p>' +
        '<div style="margin-top:18px;display:flex;justify-content:center;gap:10px;flex-wrap:wrap"><button class="btn primary lg" id="btn-regrade" type="button">' + icon('refresh', 16) + ' 重新评分</button><a class="btn outline lg" href="#/student/interviews">返回面试记录</a></div></div>', 'interviews');
      document.getElementById('btn-regrade').onclick = function () {
        const cur = DB.interviews.find(function (x) { return x.id === iv.id; });
        if (!cur) return;
        cur.status = 'scoring';
        cur.submittedAt = U.now();
        cur.failReason = null;
        Store.save();
        renderReport(cur);
      };
      return;
    }
    if (iv.status !== 'done') {
      renderShell(emptyBox('该面试记录暂无报告', '<a class="btn primary" href="#/student/interviews">返回面试记录</a>'), 'interviews');
      return;
    }
    const content = head +
      '<div class="report-top">' +
      '<div class="score-box"><div class="score-circle" style="--p:' + iv.score + '"><div class="score-num">' + iv.score + '</div><div class="score-lbl">总分</div></div>' +
      '<span class="grade-badge grade-' + gradeClass(iv.grade) + '">' + esc(iv.grade) + '</span></div>' +
      '<div class="card card-pad report-summary"><h3>' + icon('sparkles', 18) + ' 综合评语与学习建议</h3><p>' + esc(iv.summary || '') + '</p>' +
      '<div class="muted" style="font-size:12.5px">评级标准：优秀 ≥85 · 良好 70～84 · 合格 60～69 · 待提升 &lt;60 ｜ 总分 = 各题得分平均值（四舍五入）</div></div>' +
      '</div>' +
      reportDetailHtml(iv);
    renderShell(content, 'interviews');
  }

  route(/^\/student\/interview\/report\/([^\/]+)$/, function (ctx) {
    expireOngoing();
    const s = st();
    const iv = DB.interviews.find(function (x) { return x.id === decodeURIComponent(ctx.params[0]); });
    if (!iv || iv.studentId !== s.id) {
      renderShell(emptyBox('面试记录不存在', '<a class="btn primary" href="#/student/interviews">返回面试记录</a>'), 'interviews');
      return;
    }
    if (iv.status === 'ongoing') { location.hash = '#/student/interview/session/' + iv.id; return; }
    renderReport(iv);
  }, { auth: 'student', title: '面试报告' });

  route(/^\/student\/interviews$/, function () {
    expireOngoing();
    const s = st();
    const list = DB.interviews.filter(function (iv) { return iv.studentId === s.id; }).sort(function (a, b) { return new Date(b.startedAt) - new Date(a.startedAt); });
    const STATUS = { ongoing: ['进行中', 'amber'], scoring: ['评分中', 'blue'], done: ['已完成', 'green'], failed: ['评分失败', 'red'], expired: ['已过期未完成', 'gray'] };
    const rows = list.map(function (iv) {
      const sub = subjectById(iv.subjectId);
      const sm = STATUS[iv.status] || ['未知', 'gray'];
      let actions = '';
      if (iv.status === 'ongoing') actions = '<a class="btn sm primary" href="#/student/interview/session/' + iv.id + '">继续作答</a>';
      else if (iv.status === 'done') actions = '<a class="btn sm primary" href="#/student/interview/report/' + iv.id + '">查看报告</a>';
      else if (iv.status === 'failed') actions = '<a class="btn sm outline" href="#/student/interview/report/' + iv.id + '">查看详情 / 重新评分</a>';
      else if (iv.status === 'scoring') actions = '<a class="btn sm outline" href="#/student/interview/report/' + iv.id + '">查看进度</a>';
      else actions = '<a class="btn sm ghost" href="#/student/interview">重新面试</a>';
      return '<div class="rec-row">' +
        '<div class="iv-ico tone-' + ((sub ? (sub.sort % 6) : 1) || 1) + '" style="width:44px;height:44px;border-radius:12px">' + icon('sparkles', 22) + '</div>' +
        '<div class="rec-main"><b>' + esc(sub ? sub.name : '未知学科') + ' · 模拟面试</b><span>开始 ' + U.fmtDT(iv.startedAt) + (iv.submittedAt ? ' · 提交 ' + U.fmtDT(iv.submittedAt) : '') + ' · 共 ' + iv.questionIds.length + ' 题</span></div>' +
        '<div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap">' +
        '<span class="badge ' + sm[1] + '">' + sm[0] + '</span>' +
        (iv.status === 'done' ? '<b style="font-size:20px;color:var(--primary-600)">' + iv.score + '<small class="muted" style="font-size:12px;font-weight:500"> 分</small></b><span class="grade-badge grade-' + gradeClass(iv.grade) + '">' + esc(iv.grade) + '</span>' : '') +
        actions + '</div></div>';
    }).join('');
    const content = '<div class="page-hd"><div><h1>面试记录</h1><div class="sub">全部面试记录永久保存，可随时查看报告或重新发起面试</div></div>' +
      '<a class="btn primary" href="#/student/interview">' + icon('sparkles', 16) + ' 发起新面试</a></div>' +
      (rows || emptyBox('还没有面试记录', '<a class="btn primary" href="#/student/interview">去发起第一场 AI 面试</a>'));
    renderShell(content, 'interviews');
  }, { auth: 'student', title: '面试记录' });

  /* ========================================================
     学习记录
     ======================================================== */
  let recFilter = '';
  route(/^\/student\/records$/, function () {
    const s = st();
    const stats = myStats(s.id);
    const comps = DB.completions.filter(function (c) { return c.studentId === s.id; }).map(function (c) {
      const course = courseById(c.courseId);
      const sg = course ? stageById(course.stageId) : null;
      const sub = sg ? subjectById(sg.subjectId) : null;
      return { c: c, course: course, sg: sg, sub: sub };
    }).filter(function (x) { return x.course; });
    const subIds = [];
    comps.forEach(function (x) { if (x.sub && subIds.indexOf(x.sub.id) < 0) subIds.push(x.sub.id); });
    if (recFilter && subIds.indexOf(recFilter) < 0) recFilter = '';
    const shown = comps.filter(function (x) { return !recFilter || (x.sub && x.sub.id === recFilter); }).sort(function (a, b) { return new Date(b.c.completedAt) - new Date(a.c.completedAt); });

    const recRows = shown.map(function (x) {
      return '<tr><td><b>' + esc(x.course.name) + '</b>' + (x.course.status !== 'on' ? ' <span class="badge gray">已下架</span>' : '') + '</td>' +
        '<td>' + esc(x.sub ? x.sub.name : '—') + ' / ' + esc(x.sg ? x.sg.name : '—') + '</td>' +
        '<td>' + U.fmtDT(x.c.completedAt) + '</td>' +
        '<td class="ops"><button class="btn sm ghost" data-cancel-done="' + x.course.id + '" type="button">取消已学完</button></td></tr>';
    }).join('');

    const prs = DB.practices.filter(function (p) { return p.studentId === s.id && p.finishedAt; }).sort(function (a, b) { return new Date(b.finishedAt) - new Date(a.finishedAt); });
    const prRows = prs.map(function (p) {
      const sg = p.stageId ? stageById(p.stageId) : null;
      const rate = p.total ? Math.round(p.correct * 100 / p.total) : 0;
      return '<tr><td>' + (p.mode === 'wrong' ? '<span class="badge amber">错题重练</span>' : esc(sg ? sg.name : '练习')) + '</td>' +
        '<td>' + U.fmtDT(p.finishedAt) + '</td><td>' + p.total + '</td><td>' + p.correct + '</td><td><b>' + rate + '%</b></td></tr>';
    }).join('');

    const content =
      '<div class="page-hd"><div><h1>学习记录</h1><div class="sub">记录你的每一次课程学习与刷题练习</div></div></div>' +
      '<div class="rec-stats">' +
      '<div class="stat-mini"><div class="label">已学完课程</div><div class="value">' + stats.doneCourses + '<small> 门</small></div></div>' +
      '<div class="stat-mini"><div class="label">刷题累计作答</div><div class="value">' + stats.answers + '<small> 次</small></div></div>' +
      '<div class="stat-mini"><div class="label">答对次数</div><div class="value">' + stats.correct + '<small> 次</small></div></div>' +
      '<div class="stat-mini"><div class="label">刷题正确率</div><div class="value">' + stats.rate + '<small> %</small></div></div>' +
      '</div>' +
      '<div class="card" style="margin-bottom:18px"><div class="toolbar pad"><b style="font-size:15px">课程学习完成记录</b>' +
      '<select class="select" id="rec-filter" style="margin-left:auto"><option value="">全部学科</option>' + subIds.map(function (id) { const sub = subjectById(id); return sub ? '<option value="' + id + '" ' + (recFilter === id ? 'selected' : '') + '>' + esc(sub.name) + '</option>' : ''; }).join('') + '</select></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>课程</th><th>所属学科 / 阶段</th><th>完成时间</th><th style="width:120px">操作</th></tr></thead>' +
      '<tbody>' + (recRows || '<tr><td colspan="4"><div class="empty">还没有学完的课程，去学习路线开始学习吧 <a class="link" href="#/student/routes">去学习路线 →</a></div></td></tr>') + '</tbody></table></div></div>' +
      '<div class="card"><div class="toolbar pad"><b style="font-size:15px">最近练习记录</b></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>练习</th><th>完成时间</th><th>题数</th><th>答对</th><th>正确率</th></tr></thead>' +
      '<tbody>' + (prRows || '<tr><td colspan="5"><div class="empty">还没有完成过刷题练习 <a class="link" href="#/student/practice">去刷题 →</a></div></td></tr>') + '</tbody></table></div></div>';
    renderShell(content, 'records');
    const rf = document.getElementById('rec-filter');
    rf.onchange = function () { recFilter = this.value; refresh(); };
    $$('[data-cancel-done]').forEach(function (b) {
      b.onclick = function () {
        U.confirm('确定取消这门课程的「已学完」标记吗？', {
          okText: '取消标记', danger: true,
          onOk: function () {
            const cid = b.dataset.cancelDone;
            DB.completions = DB.completions.filter(function (x) { return !(x.studentId === s.id && x.courseId === cid); });
            Store.save();
            toast('已取消学完标记');
            refresh();
          }
        });
      };
    });
  }, { auth: 'student', title: '学习记录' });

  /* ========================================================
     个人信息
     ======================================================== */
  route(/^\/student\/profile$/, function () {
    const s = st();
    const avatars = Store.AVATARS;
    const content =
      '<div class="page-hd"><div><h1>个人信息</h1><div class="sub">管理你的昵称、头像与登录密码</div></div></div>' +
      '<div class="profile-grid">' +
      '<div class="profile-card">' + avatarHtml(s, 'xl') +
      '<div class="name">' + esc(s.nickname) + '</div>' +
      '<div class="phone">' + esc(U.maskPhone(s.phone)) + ' · 注册于 ' + U.fmtD(s.createdAt) + '</div>' +
      '<div style="margin-top:18px;text-align:left"><div class="sm muted" style="margin-bottom:6px">更换头像（点击预设头像，或上传本地图片）</div>' +
      '<div class="avatar-picker">' + avatars.map(function (e, i) {
        return '<span class="avatar-opt tone-' + ((i % 6) + 1) + ' ' + (!s.avatarImg && s.avatarEmoji === e ? 'cur' : '') + '" data-emoji="' + e + '" data-tone="' + ((i % 6) + 1) + '">' + e + '</span>';
      }).join('') + '</div>' +
      '<div style="margin-top:12px;display:flex;gap:8px;flex-wrap:wrap;align-items:center">' +
      '<label class="btn sm outline" style="cursor:pointer">' + icon('upload', 14) + ' 上传本地图片<input type="file" id="avatar-file" accept="image/png,image/jpeg,image/webp" style="display:none"></label>' +
      (s.avatarImg ? '<button class="btn sm ghost" id="avatar-clear" type="button">恢复预设头像</button>' : '') +
      '</div><div class="hint">支持 jpg / jpeg / png / webp，单张不超过 2MB</div></div></div>' +
      '<div>' +
      '<div class="card card-pad" style="margin-bottom:16px"><h3 class="sec-title" style="margin:0 0 14px">基本资料</h3>' +
      '<div class="form-grid"><div class="field"><label>昵称</label><input class="input" id="pf-nick" maxlength="20" value="' + esc(s.nickname) + '"></div>' +
      '<div class="field"><label>手机号（登录账号，不可修改）</label><input class="input" value="' + esc(U.maskPhone(s.phone)) + '" readonly></div></div>' +
      '<div class="hint" style="margin-bottom:12px">手机号作为登录账号暂不支持自行修改；忘记密码请联系运营人员在后台重置。</div>' +
      '<button class="btn primary" id="pf-save-nick" type="button">保存昵称</button></div>' +
      '<div class="card card-pad"><h3 class="sec-title" style="margin:0 0 14px">修改登录密码</h3>' +
      '<div class="form-grid"><div class="field full"><label>原密码</label><input class="input" type="password" id="pw-old" placeholder="请输入当前密码" autocomplete="off"></div>' +
      '<div class="field"><label>新密码</label><input class="input" type="password" id="pw-new" placeholder="6～20 位，至少包含字母和数字" autocomplete="off"></div>' +
      '<div class="field"><label>确认新密码</label><input class="input" type="password" id="pw-new2" placeholder="请再次输入新密码" autocomplete="off"></div></div>' +
      '<div class="form-err" id="pw-err"></div>' +
      '<button class="btn primary" id="pf-save-pw" type="button">修改密码</button></div>' +
      '</div></div>';
    renderShell(content, 'profile');

    $$('.avatar-opt').forEach(function (el) {
      el.onclick = function () {
        const cur = st();
        cur.avatarEmoji = el.dataset.emoji;
        cur.avatarTone = Number(el.dataset.tone);
        cur.avatarImg = null;
        Store.save();
        toast('头像已更换', 'ok');
        refresh();
      };
    });
    const file = document.getElementById('avatar-file');
    file.onchange = function () {
      const f = file.files && file.files[0];
      if (!f) return;
      const allowed = ['image/jpeg', 'image/png', 'image/webp'];
      if (allowed.indexOf(f.type) < 0) { toast('仅支持 jpg / jpeg / png / webp 格式的图片', 'warn'); file.value = ''; return; }
      if (f.size > 2 * 1024 * 1024) { toast('图片大小不能超过 2MB', 'warn'); file.value = ''; return; }
      const reader = new FileReader();
      reader.onload = function () {
        const cur = st();
        cur.avatarImg = reader.result;
        Store.save();
        toast('头像已更新', 'ok');
        refresh();
      };
      reader.readAsDataURL(f);
    };
    const clearBtn = document.getElementById('avatar-clear');
    if (clearBtn) clearBtn.onclick = function () { const cur = st(); cur.avatarImg = null; Store.save(); toast('已恢复预设头像'); refresh(); };

    document.getElementById('pf-save-nick').onclick = function () {
      const v = document.getElementById('pf-nick').value.trim();
      if (!v) { toast('昵称不能为空', 'warn'); return; }
      if (v.length > 20) { toast('昵称不能超过 20 个字符', 'warn'); return; }
      const cur = st(); cur.nickname = v; Store.save(); toast('昵称已更新', 'ok'); refresh();
    };
    document.getElementById('pf-save-pw').onclick = function () {
      const cur = st();
      const oldPw = document.getElementById('pw-old').value;
      const n1 = document.getElementById('pw-new').value;
      const n2 = document.getElementById('pw-new2').value;
      const err = document.getElementById('pw-err');
      err.textContent = '';
      if (oldPw !== cur.password) { err.textContent = '原密码不正确'; return; }
      if (!PW_RE.test(n1)) { err.textContent = '新密码需为 6～20 位，且至少包含字母和数字'; return; }
      if (n1 !== n2) { err.textContent = '两次输入的新密码不一致'; return; }
      cur.password = n1;
      Store.save();
      toast('密码修改成功，请牢记新密码', 'ok');
      refresh();
    };
  }, { auth: 'student', title: '个人信息' });

})();
