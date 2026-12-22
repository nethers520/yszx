/* ==========================================================
   云枢智学 · 管理后台（B 端）页面与交互
   ========================================================== */
(function () {
  const U = window.U, esc = U.esc, icon = U.icon, Store = window.Store;
  const $ = U.$, $$ = U.$$, toast = U.toast, route = window.route;
  const can = function (mod, act) { return Store.can(mod, act); };
  const PW_RE = /^(?=.*[A-Za-z])(?=.*\d).{6,20}$/;
  const GRADE_CLASS = { '优秀': 'green', '良好': 'blue', '合格': 'amber', '待提升': 'red' };
  const LOG_MODULES = ['登录认证', '学科管理', '阶段管理', '学习路线管理', 'B站课程库', '刷题题库', '面试题库', '学员管理', '系统用户管理', '角色管理'];
  const LOG_ACTIONS = ['登录', '新增', '编辑', '删除', '上架', '下架', '启用', '禁用', '重置密码', '导出', '阶段编排', '配置权限'];

  function refresh() { if (window.App) window.App.render(); }
  function logAct(module, action, target, result) {
    const adm = Store.getAdmin();
    Store.pushLog(adm ? adm.account : '—', adm ? adm.name : '—', module, action, target, result || '成功');
  }
  function subjectById(id) { return DB.subjects.find(function (x) { return x.id === id; }); }
  function stageById(id) { return DB.stages.find(function (x) { return x.id === id; }); }
  function roleNames(adm) {
    return adm.roleIds.map(function (rid) { const r = DB.roles.find(function (x) { return x.id === rid; }); return r ? r.name : ''; }).filter(Boolean);
  }
  function statusBadge(st) { return st === 'on' ? '<span class="badge green">上架</span>' : '<span class="badge gray">下架</span>'; }
  function enableBadge(st) { return st === 'on' ? '<span class="badge green">启用</span>' : '<span class="badge red">禁用</span>'; }
  function gradeClass(g) { return GRADE_CLASS[g] || 'blue'; }
  function courseThumb(c) {
    if (c.cover) return '<img class="adm-thumb" src="' + esc(c.cover) + '" alt="">';
    return '<span class="adm-thumb adm-thumb-ph tone-' + (c.tone || 1) + '">' + icon('play', 14) + '</span>';
  }
  function noPerm() { return '<div class="no-perm"><div class="empty"><span class="big">🔒</span>当前账号没有访问该模块的权限，请联系管理员在「角色管理」中授权。</div></div>'; }
  function pageHd(title, sub, actions) {
    return '<div class="page-hd"><div><h1>' + esc(title) + '</h1>' + (sub ? '<div class="sub">' + esc(sub) + '</div>' : '') + '</div>' +
      (actions ? '<div style="display:flex;gap:8px;flex-wrap:wrap">' + actions + '</div>' : '') + '</div>';
  }
  function pageSlice(list, page, size) {
    const totalPages = Math.max(1, Math.ceil(list.length / size));
    const p = Math.min(Math.max(1, page), totalPages);
    return { items: list.slice((p - 1) * size, p * size), page: p, totalPages: totalPages, total: list.length };
  }
  function pagerHtml(res) {
    return '<div class="pager"><span class="muted">共 ' + res.total + ' 条</span>' +
      '<button class="btn sm ghost" data-page="' + (res.page - 1) + '" type="button" ' + (res.page <= 1 ? 'disabled' : '') + '>上一页</button>' +
      '<span class="pager-num">' + res.page + ' / ' + res.totalPages + '</span>' +
      '<button class="btn sm ghost" data-page="' + (res.page + 1) + '" type="button" ' + (res.page >= res.totalPages ? 'disabled' : '') + '>下一页</button></div>';
  }
  function bindPager(root, state) {
    $$('[data-page]', root).forEach(function (b) {
      b.onclick = function () { state.page = Number(b.dataset.page); refresh(); };
    });
  }

  /* ========================================================
     后台布局
     ======================================================== */
  function adminShell(active, title, content) {
    const adm = Store.getAdmin();
    const menus = [
      ['dashboard', '数据看板', '#/admin/dashboard', 'chart'],
      ['subject', '学科管理', '#/admin/subjects', 'layers'],
      ['route', '学习路线', '#/admin/routes', 'flag'],
      ['course', 'B 站课程库', '#/admin/courses', 'video'],
      ['question', '刷题题库', '#/admin/questions', 'clipboard'],
      ['interviewQ', '面试题库', '#/admin/interview-questions', 'message'],
      ['student', '学员管理', '#/admin/students', 'users'],
      ['user', '系统用户', '#/admin/users', 'user'],
      ['role', '角色管理', '#/admin/roles', 'shield'],
      ['log', '操作日志', '#/admin/logs', 'fileText']
    ];
    const items = menus.filter(function (m) { return can(m[0], 'view'); });
    document.getElementById('app').innerHTML =
      '<div class="a-layout">' +
      '<aside class="a-side">' +
      '<a class="brand" href="#/admin/dashboard"><span class="brand-logo">云</span><span class="brand-name">云枢智学<small>管理后台</small></span></a>' +
      '<nav class="a-menu">' + items.map(function (m) { return '<a href="' + m[2] + '" class="' + (m[0] === active ? 'active' : '') + '">' + icon(m[3], 17) + '<span>' + m[1] + '</span></a>'; }).join('') + '</nav>' +
      '<div class="a-side-ft">' +
      '<a class="side-link" href="#/student/home" target="_blank">' + icon('home', 14) + ' 打开学员端</a>' +
      '<button class="side-link" id="btn-reset-demo" type="button">' + icon('refresh', 14) + ' 重置演示数据</button>' +
      '</div></aside>' +
      '<div class="a-main">' +
      '<header class="a-topbar"><div class="a-topbar-title">' + esc(title || '') + '</div>' +
      '<div class="a-user"><span class="muted">' + esc(adm.name) + '（' + esc(roleNames(adm).join(' / ') || '未分配角色') + '）</span>' +
      '<button class="btn sm ghost" id="adm-logout" type="button">' + icon('logout', 15) + ' 退出</button></div></header>' +
      '<main class="a-content">' + content + '</main></div></div>';
    document.getElementById('adm-logout').onclick = function () { Store.logoutAdmin(); location.hash = '#/admin/login'; };
    document.getElementById('btn-reset-demo').onclick = function () {
      U.confirm('将清空当前浏览器中的全部演示数据并恢复为初始状态（包括登录状态），确定继续吗？', {
        okText: '重置', danger: true,
        onOk: function () { Store.reset(); location.hash = '#/'; location.reload(); }
      });
    };
  }

  /* ========================================================
     通用表单弹窗
     ======================================================== */
  function formModal(opts) {
    const values = opts.values || {};
    function fieldHtml(f) {
      const v = values[f.name] !== undefined ? values[f.name] : (f.default !== undefined ? f.default : '');
      const req = f.required ? ' <span class="req">*</span>' : '';
      let ctrl = '';
      if (f.type === 'textarea') ctrl = '<textarea class="textarea" data-f="' + f.name + '" rows="' + (f.rows || 3) + '" placeholder="' + esc(f.placeholder || '') + '">' + esc(v) + '</textarea>';
      else if (f.type === 'select') ctrl = '<select class="select" data-f="' + f.name + '">' + (f.options || []).map(function (o) { return '<option value="' + esc(o.value) + '" ' + (String(o.value) === String(v) ? 'selected' : '') + '>' + esc(o.label) + '</option>'; }).join('') + '</select>';
      else if (f.type === 'checks') {
        const arr = Array.isArray(v) ? v : [];
        ctrl = '<div class="checks">' + (f.options || []).map(function (o) { return '<label class="chk"><input type="checkbox" data-f="' + f.name + '" value="' + esc(o.value) + '" ' + (arr.indexOf(o.value) >= 0 ? 'checked' : '') + '><span>' + esc(o.label) + '</span></label>'; }).join('') + '</div>';
      } else if (f.type === 'number') ctrl = '<input class="input" type="number" data-f="' + f.name + '" value="' + esc(v) + '" ' + (f.min !== undefined ? 'min="' + f.min + '"' : '') + ' ' + (f.max !== undefined ? 'max="' + f.max + '"' : '') + ' placeholder="' + esc(f.placeholder || '') + '">';
      else ctrl = '<input class="input" type="' + (f.type || 'text') + '" data-f="' + f.name + '" value="' + esc(v) + '" placeholder="' + esc(f.placeholder || '') + '" ' + (f.maxlength ? 'maxlength="' + f.maxlength + '"' : '') + ' ' + (f.readonly ? 'readonly' : '') + ' autocomplete="off">';
      return '<div class="field ' + (f.full ? 'full' : '') + '"><label>' + esc(f.label) + req + '</label>' + ctrl + (f.hint ? '<div class="hint">' + esc(f.hint) + '</div>' : '') + '</div>';
    }
    const body = '<form id="fm" class="form-grid" autocomplete="off">' + opts.fields.map(fieldHtml).join('') + '</form><div class="form-err" id="fm-err"></div>';
    U.openModal({
      title: opts.title, width: opts.width || 600, body: body,
      footer: '<button class="btn ghost js-cancel" type="button">取消</button><button class="btn primary js-save" type="button">' + esc(opts.submitText || '保存') + '</button>',
      onMount: function (el, close) {
        el.querySelector('.js-cancel').onclick = close;
        function submit() {
          const data = {};
          const errEl = el.querySelector('#fm-err');
          for (let i = 0; i < opts.fields.length; i++) {
            const f = opts.fields[i];
            if (f.type === 'checks') {
              data[f.name] = $$('[data-f="' + f.name + '"]:checked', el).map(function (x) { return x.value; });
            } else {
              const inp = el.querySelector('[data-f="' + f.name + '"]');
              let val = inp ? inp.value : '';
              if (f.type !== 'textarea' && typeof val === 'string') val = val.trim();
              if (f.type === 'number') val = val === '' ? '' : Number(val);
              data[f.name] = val;
            }
            const fv = data[f.name];
            if (f.required) {
              const empty = f.type === 'checks' ? fv.length === 0 : (fv === '' || fv === undefined || fv === null);
              if (empty) { errEl.textContent = '请填写「' + f.label + '」'; return; }
            }
            if (f.type === 'number' && fv !== '' && ((f.min !== undefined && fv < f.min) || (f.max !== undefined && fv > f.max))) {
              errEl.textContent = '「' + f.label + '」需在 ' + f.min + ' ~ ' + f.max + ' 之间'; return;
            }
          }
          errEl.textContent = '';
          const ret = opts.onSubmit(data);
          if (ret === false) return;
          if (typeof ret === 'string') { errEl.textContent = ret; return; }
          close();
        }
        el.querySelector('.js-save').onclick = submit;
        el.querySelector('#fm').onsubmit = function (e) { e.preventDefault(); submit(); };
        if (opts.onMount) opts.onMount(el, close);
      }
    });
  }

  /* ========================================================
     后台登录
     ======================================================== */
  route(/^\/admin\/login$/, function () {
    if (Store.getAdmin()) { location.hash = '#/admin/dashboard'; return; }
    document.getElementById('app').innerHTML =
      '<div class="auth-page"><div class="auth-wrap">' +
      '<div class="auth-side dark">' +
      '<div class="brand" style="color:#fff"><span class="brand-logo">云</span><span class="brand-name">云枢智学</span></div>' +
      '<div><h1>管理后台</h1><p>维护学科、学习路线、B 站课程与题库内容，管理学员账号，查看平台运营数据。</p></div>' +
      '<div class="auth-points"><div>' + icon('layers', 16) + ' 内容体系：学科 → 学习路线 → 阶段 → 课程 / 题目</div><div>' + icon('users', 16) + ' 学员管理与学习、面试数据查看</div><div>' + icon('shield', 16) + ' RBAC 角色权限 + 全程操作日志</div></div>' +
      '</div>' +
      '<div class="auth-form">' +
      '<h2>后台登录</h2><p class="auth-sub">请使用系统用户账号登录（与学员账号相互独立）</p>' +
      '<form id="admin-login-form" autocomplete="off">' +
      '<div class="field"><label>账号</label><input class="input" id="al-account" placeholder="请输入账号"></div>' +
      '<div class="field"><label>密码</label><input class="input" id="al-pwd" type="password" placeholder="请输入密码"></div>' +
      '<div class="form-err" id="al-err"></div>' +
      '<button class="btn primary block lg" type="submit">登 录</button>' +
      '</form>' +
      '<div class="auth-links"><a href="#/" class="link muted">返回原型首页</a><a href="#/student/login" class="link muted">前往学员端登录</a></div>' +
      '<div class="demo-box" style="flex-direction:column;align-items:stretch;gap:8px"><div style="display:flex;align-items:center;gap:8px"><b>演示账号</b><button type="button" class="btn sm outline" id="fill-admin">超管一键填入</button><button type="button" class="btn sm outline" id="fill-ops">运营一键填入</button></div>' +
      '<span>admin / admin123（超级管理员 · 拥有全部权限）</span><span>yunying / yunying123（运营人员 · 无系统用户 / 角色 / 日志权限）</span></div>' +
      '</div></div></div>';
    document.getElementById('fill-admin').onclick = function () { document.getElementById('al-account').value = 'admin'; document.getElementById('al-pwd').value = 'admin123'; };
    document.getElementById('fill-ops').onclick = function () { document.getElementById('al-account').value = 'yunying'; document.getElementById('al-pwd').value = 'yunying123'; };
    document.getElementById('admin-login-form').onsubmit = function (e) {
      e.preventDefault();
      const account = document.getElementById('al-account').value.trim();
      const pwd = document.getElementById('al-pwd').value;
      if (!account || !pwd) { document.getElementById('al-err').textContent = '请输入账号和密码'; return; }
      const r = Store.loginAdmin(account, pwd);
      if (!r.ok) { document.getElementById('al-err').textContent = r.msg; return; }
      toast('登录成功', 'ok');
      location.hash = '#/admin/dashboard';
    };
  }, { title: '后台登录' });

  /* ========================================================
     数据看板
     ======================================================== */
  let dashRange = 7;
  route(/^\/admin\/dashboard$/, function () {
    if (!can('dashboard', 'view')) { adminShell('dashboard', '数据看板', noPerm()); return; }
    const today = U.dayKey(U.now());
    const totalStudents = DB.students.length;
    const todayNew = DB.students.filter(function (s) { return U.dayKey(s.createdAt) === today; }).length;
    const onCourses = DB.courses.filter(function (c) { return c.status === 'on'; }).length;
    const onQuestions = DB.questions.filter(function (q) { return q.status === 'on'; }).length;
    const submitted = DB.interviews.filter(function (iv) { return ['scoring', 'done', 'failed'].indexOf(iv.status) >= 0; });
    const doneIvs = DB.interviews.filter(function (iv) { return iv.status === 'done'; });
    const learnTimes = DB.completions.length;
    const answerCnt = DB.answers.length;
    const correctCnt = DB.answers.filter(function (a) { return a.result === 'correct'; }).length;
    const rate = answerCnt ? Math.round(correctCnt * 100 / answerCnt) : 0;
    const avgScore = doneIvs.length ? (doneIvs.reduce(function (a, iv) { return a + (iv.score || 0); }, 0) / doneIvs.length).toFixed(1) : '—';

    const keys = [], labels = [];
    for (let i = dashRange - 1; i >= 0; i--) {
      const d = new Date();
      d.setHours(0, 0, 0, 0);
      d.setDate(d.getDate() - i);
      keys.push(U.dayKey(d.toISOString()));
      labels.push((d.getMonth() + 1) + '/' + d.getDate());
    }
    const stuSeries = keys.map(function (k) { return DB.students.filter(function (s) { return U.dayKey(s.createdAt) === k; }).length; });
    const ansSeries = keys.map(function (k) { return DB.answers.filter(function (a) { return U.dayKey(a.at) === k; }).length; });
    const ivSeries = keys.map(function (k) { return DB.interviews.filter(function (iv) { return iv.submittedAt && U.dayKey(iv.submittedAt) === k; }).length; });

    const content =
      pageHd('数据看板', '平台整体运营概览（基于演示数据实时统计）') +
      '<div class="grid grid-5">' +
      '<div class="stat-card"><div class="label">学员总数</div><div class="value">' + totalStudents + '<small> 人</small></div></div>' +
      '<div class="stat-card"><div class="label">今日新增学员</div><div class="value">' + todayNew + '<small> 人</small></div></div>' +
      '<div class="stat-card"><div class="label">上架课程数</div><div class="value">' + onCourses + '<small> 门</small></div></div>' +
      '<div class="stat-card"><div class="label">题目总数（上架）</div><div class="value">' + onQuestions + '<small> 题</small></div></div>' +
      '<div class="stat-card"><div class="label">面试总次数（已提交）</div><div class="value">' + submitted.length + '<small> 次</small></div><div class="sub">不含进行中与已过期未完成</div></div>' +
      '</div>' +
      '<h3 class="sec-title">业务指标</h3>' +
      '<div class="grid grid-5">' +
      '<div class="stat-card"><div class="label">课程学习完成次数</div><div class="value">' + learnTimes + '<small> 次</small></div><div class="sub">有效完成记录（取消标记不计）</div></div>' +
      '<div class="stat-card"><div class="label">刷题总作答次数</div><div class="value">' + answerCnt + '<small> 次</small></div><div class="sub">含错题重练作答</div></div>' +
      '<div class="stat-card"><div class="label">整体正确率</div><div class="value">' + rate + '<small> %</small></div><div class="sub">答对 ' + correctCnt + ' / 作答 ' + answerCnt + '</div></div>' +
      '<div class="stat-card"><div class="label">AI 面试完成数</div><div class="value">' + doneIvs.length + '<small> 次</small></div><div class="sub">状态为「已完成」的面试</div></div>' +
      '<div class="stat-card"><div class="label">面试平均分</div><div class="value">' + avgScore + (doneIvs.length ? '<small> 分</small>' : '') + '</div><div class="sub">已完成面试报告总分平均</div></div>' +
      '</div>' +
      '<div class="card card-pad" style="margin-top:18px"><div class="card-hd"><h3>趋势</h3>' +
      '<div class="seg"><button type="button" data-range="7" class="' + (dashRange === 7 ? 'active' : '') + '">近 7 天</button><button type="button" data-range="30" class="' + (dashRange === 30 ? 'active' : '') + '">近 30 天</button></div></div>' +
      '<div class="grid grid-3">' +
      '<div class="chart-box"><div class="chart-title">每日新增学员（人）</div><div id="ch-stu"></div></div>' +
      '<div class="chart-box"><div class="chart-title">每日刷题作答量（次）</div><div id="ch-ans"></div></div>' +
      '<div class="chart-box"><div class="chart-title">每日 AI 面试提交次数（次）</div><div id="ch-iv"></div></div>' +
      '</div></div>';
    adminShell('dashboard', '数据看板', content);
    Charts.line('#ch-stu', labels, stuSeries, '#4f46e5');
    Charts.line('#ch-ans', labels, ansSeries, '#0ea5e9');
    Charts.line('#ch-iv', labels, ivSeries, '#8b5cf6');
    $$('[data-range]').forEach(function (b) {
      b.onclick = function () { dashRange = Number(b.dataset.range); refresh(); };
    });
  }, { auth: 'admin', title: '数据看板' });

  /* ========================================================
     学科管理
     ======================================================== */
  const S = {
    subject: { q: '', status: '', page: 1 },
    stage: { q: '' },
    route: { q: '', subjectId: '', status: '' },
    course: { q: '', subjectId: '', stageId: '', status: '', page: 1 },
    question: { q: '', subjectId: '', stageId: '', type: '', level: '', status: '', page: 1 },
    iq: { q: '', subjectId: '', status: '', page: 1 },
    student: { q: '', status: '', from: '', to: '', page: 1 },
    user: { q: '' },
    log: { q: '', module: '', action: '', from: '', to: '', page: 1 }
  };

  function openSubjectModal(id) {
    const cur = id ? subjectById(id) : null;
    formModal({
      title: cur ? '编辑学科' : '新增学科',
      fields: [
        { name: 'name', label: '学科名称', required: true, maxlength: 30, placeholder: '如：Java 开发' },
        { name: 'n', label: '面试抽题数 N', type: 'number', required: true, min: 1, max: 20, hint: '学员发起该学科 AI 面试时随机抽取的题目数量（1～20）' },
        { name: 'desc', label: '简介', type: 'textarea', rows: 3, full: true, placeholder: '展示在学员端学科下的说明文字（选填）' },
        { name: 'sort', label: '排序号', type: 'number', required: true, min: 1, max: 999 },
        { name: 'status', label: '状态', type: 'select', options: [{ value: 'off', label: '下架' }, { value: 'on', label: '上架' }], required: true }
      ],
      values: cur ? cur : { name: '', n: 5, desc: '', sort: (DB.subjects.length + 1), status: 'off' },
      onSubmit: function (v) {
        if (DB.subjects.some(function (x) { return x.name === v.name && (!cur || x.id !== cur.id); })) return '学科名称已存在';
        if (cur) {
          Object.assign(cur, { name: v.name, n: v.n, desc: v.desc, sort: v.sort, status: v.status });
          logAct('学科管理', '编辑', '学科「' + cur.name + '」');
        } else {
          DB.subjects.push({ id: U.uid('sub'), name: v.name, n: v.n, desc: v.desc, sort: v.sort, status: v.status, createdAt: U.now() });
          logAct('学科管理', '新增', '学科「' + v.name + '」');
        }
        Store.save();
        toast('学科已保存', 'ok');
        refresh();
      }
    });
  }

  route(/^\/admin\/subjects$/, function () {
    if (!can('subject', 'view')) { adminShell('subject', '学科管理', noPerm()); return; }
    const state = S.subject;
    let list = DB.subjects.slice().sort(function (a, b) { return (a.sort || 0) - (b.sort || 0); });
    if (state.q) list = list.filter(function (x) { return x.name.indexOf(state.q) >= 0; });
    if (state.status) list = list.filter(function (x) { return x.status === state.status; });
    const rows = list.map(function (sub) {
      const stageCnt = DB.stages.filter(function (x) { return x.subjectId === sub.id; }).length;
      const routeCnt = DB.routes.filter(function (x) { return x.subjectId === sub.id; }).length;
      return '<tr><td><b>' + esc(sub.name) + '</b><div class="muted sm">' + esc(sub.desc || '') + '</div></td>' +
        '<td>' + stageCnt + '</td><td>' + routeCnt + '</td><td><b>' + sub.n + '</b></td><td>' + sub.sort + '</td><td>' + statusBadge(sub.status) + '</td>' +
        '<td class="ops">' +
        (can('stage', 'view') ? '<a class="btn sm ghost" href="#/admin/subjects/' + sub.id + '/stages">阶段管理</a>' : '') +
        (can('subject', 'edit') ? '<button class="btn sm ghost" data-edit="' + sub.id + '" type="button">编辑</button>' : '') +
        (can('subject', 'toggle') ? '<button class="btn sm ghost" data-toggle="' + sub.id + '" type="button">' + (sub.status === 'on' ? '下架' : '上架') + '</button>' : '') +
        (can('subject', 'delete') ? '<button class="btn sm ghost danger-text" data-del="' + sub.id + '" type="button">删除</button>' : '') +
        '</td></tr>';
    }).join('');
    const content =
      pageHd('学科管理', '维护学习方向（学科）与 AI 面试抽题数；阶段在学科内管理，学习路线从学科阶段中编排', can('subject', 'add') ? '<button class="btn primary" id="btn-add" type="button">' + icon('plus', 16) + ' 新增学科</button>' : '') +
      '<div class="card"><div class="toolbar pad">' +
      '<input class="input" id="f-q" placeholder="搜索学科名称" value="' + esc(state.q) + '" style="width:220px">' +
      '<select class="select" id="f-status"><option value="">全部状态</option><option value="on" ' + (state.status === 'on' ? 'selected' : '') + '>上架</option><option value="off" ' + (state.status === 'off' ? 'selected' : '') + '>下架</option></select>' +
      '<button class="btn" id="f-go" type="button">' + icon('search', 15) + ' 查询</button></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>学科</th><th>阶段数</th><th>路线数</th><th>面试抽题数 N</th><th>排序</th><th>状态</th><th style="width:300px">操作</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="7"><div class="empty">暂无数据</div></td></tr>') + '</tbody></table></div></div>';
    adminShell('subject', '学科管理', content);
    const doSearch = function () { state.q = document.getElementById('f-q').value.trim(); state.status = document.getElementById('f-status').value; state.page = 1; refresh(); };
    document.getElementById('f-go').onclick = doSearch;
    document.getElementById('f-q').onkeydown = function (e) { if (e.key === 'Enter') doSearch(); };
    document.getElementById('f-status').onchange = doSearch;
    const addBtn = document.getElementById('btn-add');
    if (addBtn) addBtn.onclick = function () { openSubjectModal(null); };
    $$('[data-edit]').forEach(function (b) { b.onclick = function () { openSubjectModal(b.dataset.edit); }; });
    $$('[data-toggle]').forEach(function (b) {
      b.onclick = function () {
        const sub = subjectById(b.dataset.toggle);
        if (!sub) return;
        sub.status = sub.status === 'on' ? 'off' : 'on';
        logAct('学科管理', sub.status === 'on' ? '上架' : '下架', '学科「' + sub.name + '」');
        Store.save();
        toast('已' + (sub.status === 'on' ? '上架' : '下架'), 'ok');
        refresh();
      };
    });
    $$('[data-del]').forEach(function (b) {
      b.onclick = function () {
        const sub = subjectById(b.dataset.del);
        if (!sub) return;
        if (DB.stages.some(function (x) { return x.subjectId === sub.id; })) { toast('该学科下存在阶段，不能删除，请先移除阶段或改为下架', 'warn'); return; }
        if (DB.routes.some(function (x) { return x.subjectId === sub.id; })) { toast('该学科下存在学习路线，不能删除，请先移除路线或改为下架', 'warn'); return; }
        if (DB.interviewQuestions.some(function (x) { return x.subjectId === sub.id; })) { toast('该学科下存在面试题，不能删除，请先移除题目或改为下架', 'warn'); return; }
        if (DB.interviews.some(function (x) { return x.subjectId === sub.id; })) { toast('已有学员在该学科下发起过面试，不能删除，只能下架', 'warn'); return; }
        U.confirm('确定删除学科「' + esc(sub.name) + '」吗？删除后不可恢复。', {
          okText: '删除', danger: true,
          onOk: function () { DB.subjects = DB.subjects.filter(function (x) { return x.id !== sub.id; }); logAct('学科管理', '删除', '学科「' + sub.name + '」'); Store.save(); toast('已删除', 'ok'); refresh(); }
        });
      };
    });
  }, { auth: 'admin', title: '学科管理' });

  /* ========================================================
     阶段管理（学科内）
     ======================================================== */
  function openStageModal(subjectId, id) {
    const cur = id ? stageById(id) : null;
    formModal({
      title: cur ? '编辑阶段' : '新增阶段',
      fields: [
        { name: 'name', label: '阶段名称', required: true, maxlength: 30, placeholder: '如：Java 基础' },
        { name: 'sort', label: '排序号（学科内）', type: 'number', required: true, min: 1, max: 999 },
        { name: 'desc', label: '简介', type: 'textarea', rows: 3, full: true },
        { name: 'status', label: '状态', type: 'select', options: [{ value: 'off', label: '下架' }, { value: 'on', label: '上架' }], required: true }
      ],
      values: cur ? cur : { name: '', sort: (DB.stages.filter(function (x) { return x.subjectId === subjectId; }).length + 1), desc: '', status: 'off' },
      onSubmit: function (v) {
        if (DB.stages.some(function (x) { return x.subjectId === subjectId && x.name === v.name && (!cur || x.id !== cur.id); })) return '同一学科下已存在同名阶段';
        if (cur) {
          Object.assign(cur, { name: v.name, sort: v.sort, desc: v.desc, status: v.status });
          logAct('阶段管理', '编辑', '阶段「' + cur.name + '」');
        } else {
          DB.stages.push({ id: U.uid('p'), subjectId: subjectId, name: v.name, desc: v.desc, sort: v.sort, status: v.status });
          logAct('阶段管理', '新增', '阶段「' + v.name + '」');
        }
        Store.save();
        toast('阶段已保存', 'ok');
        refresh();
      }
    });
  }

  route(/^\/admin\/subjects\/([^\/]+)\/stages$/, function (ctx) {
    const sub = subjectById(decodeURIComponent(ctx.params[0]));
    if (!can('stage', 'view')) { adminShell('subject', '阶段管理', noPerm()); return; }
    if (!sub) { adminShell('subject', '阶段管理', pageHd('阶段管理', '') + '<div class="card">' + '<div class="empty">学科不存在</div></div>'); return; }
    let list = DB.stages.filter(function (x) { return x.subjectId === sub.id; }).sort(function (a, b) { return a.sort - b.sort; });
    if (S.stage.q) list = list.filter(function (x) { return x.name.indexOf(S.stage.q) >= 0; });
    const rows = list.map(function (sg) {
      const cCnt = DB.courses.filter(function (c) { return c.stageId === sg.id; }).length;
      const qCnt = DB.questions.filter(function (q) { return q.stageId === sg.id; }).length;
      const routeNames = DB.routes.filter(function (r) { return r.stageIds.indexOf(sg.id) >= 0; }).map(function (r) { return r.name; });
      return '<tr><td><b>' + esc(sg.name) + '</b><div class="muted sm">' + esc(sg.desc || '') + '</div>' +
        (routeNames.length ? '<div class="sm" style="margin-top:4px">' + routeNames.map(function (n) { return '<span class="badge indigo">' + esc(n) + '</span>'; }).join(' ') + '</div>' : '') + '</td>' +
        '<td>' + cCnt + '</td><td>' + qCnt + '</td><td>' + sg.sort + '</td><td>' + statusBadge(sg.status) + '</td>' +
        '<td class="ops">' +
        (can('stage', 'edit') ? '<button class="btn sm ghost" data-edit="' + sg.id + '" type="button">编辑</button>' : '') +
        (can('stage', 'toggle') ? '<button class="btn sm ghost" data-toggle="' + sg.id + '" type="button">' + (sg.status === 'on' ? '下架' : '上架') + '</button>' : '') +
        (can('stage', 'delete') ? '<button class="btn sm ghost danger-text" data-del="' + sg.id + '" type="button">删除</button>' : '') +
        '</td></tr>';
    }).join('');
    const content =
      '<div class="page-hd"><div><a class="link muted" href="#/admin/subjects">← 学科管理</a><h1 style="margin-top:4px">阶段管理 · ' + esc(sub.name) + '</h1>' +
      '<div class="sub">阶段归属于学科，可被同学科下的多条学习路线复用；课程与刷题题目挂在阶段上</div></div>' +
      (can('stage', 'add') ? '<button class="btn primary" id="btn-add-stage" type="button">' + icon('plus', 16) + ' 新增阶段</button>' : '') + '</div>' +
      '<div class="card"><div class="toolbar pad"><input class="input" id="st-q" placeholder="搜索阶段名称" value="' + esc(S.stage.q) + '" style="width:220px"><button class="btn" id="st-go" type="button">' + icon('search', 15) + ' 查询</button></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>阶段</th><th>课程数</th><th>题目数</th><th>排序</th><th>状态</th><th style="width:220px">操作</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="6"><div class="empty">暂无阶段</div></td></tr>') + '</tbody></table></div></div>';
    adminShell('subject', '阶段管理 · ' + sub.name, content);
    const doSearch = function () { S.stage.q = document.getElementById('st-q').value.trim(); refresh(); };
    document.getElementById('st-go').onclick = doSearch;
    document.getElementById('st-q').onkeydown = function (e) { if (e.key === 'Enter') doSearch(); };
    const addBtn = document.getElementById('btn-add-stage');
    if (addBtn) addBtn.onclick = function () { openStageModal(sub.id, null); };
    $$('[data-edit]').forEach(function (b) { b.onclick = function () { openStageModal(sub.id, b.dataset.edit); }; });
    $$('[data-toggle]').forEach(function (b) {
      b.onclick = function () {
        const sg = stageById(b.dataset.toggle);
        if (!sg) return;
        sg.status = sg.status === 'on' ? 'off' : 'on';
        logAct('阶段管理', sg.status === 'on' ? '上架' : '下架', '阶段「' + sg.name + '」');
        Store.save();
        toast('已' + (sg.status === 'on' ? '上架' : '下架'), 'ok');
        refresh();
      };
    });
    $$('[data-del]').forEach(function (b) {
      b.onclick = function () {
        const sg = stageById(b.dataset.del);
        if (!sg) return;
        if (DB.courses.some(function (c) { return c.stageId === sg.id; })) { toast('该阶段下存在课程，不能删除，请先移除课程或改为下架', 'warn'); return; }
        if (DB.questions.some(function (q) { return q.stageId === sg.id; })) { toast('该阶段下存在刷题题目，不能删除，请先移除题目或改为下架', 'warn'); return; }
        if (DB.routes.some(function (r) { return r.stageIds.indexOf(sg.id) >= 0; })) { toast('该阶段已被学习路线引用，不能删除，请先在学习路线中移除该阶段', 'warn'); return; }
        U.confirm('确定删除阶段「' + esc(sg.name) + '」吗？', {
          okText: '删除', danger: true,
          onOk: function () { DB.stages = DB.stages.filter(function (x) { return x.id !== sg.id; }); logAct('阶段管理', '删除', '阶段「' + sg.name + '」'); Store.save(); toast('已删除', 'ok'); refresh(); }
        });
      };
    });
  }, { auth: 'admin', title: '阶段管理' });

  /* ========================================================
     学习路线管理
     ======================================================== */
  function openRouteModal(id) {
    const cur = id ? DB.routes.find(function (r) { return r.id === id; }) : null;
    const subOptions = DB.subjects.slice().sort(function (a, b) { return a.sort - b.sort; }).map(function (s) { return { value: s.id, label: s.name + (s.status === 'off' ? '（下架）' : '') }; });
    formModal({
      title: cur ? '编辑学习路线' : '新增学习路线',
      width: 640,
      fields: [
        { name: 'name', label: '路线名称', required: true, maxlength: 30, placeholder: '如：Java 后端开发路线' },
        { name: 'subjectId', label: '所属学科', type: 'select', required: true, options: subOptions, hint: '更换所属学科会清空已编排的阶段' },
        { name: 'desc', label: '简介', type: 'textarea', rows: 3, full: true },
        { name: 'sort', label: '排序号', type: 'number', required: true, min: 1, max: 999 },
        { name: 'status', label: '状态', type: 'select', options: [{ value: 'off', label: '下架' }, { value: 'on', label: '上架' }], required: true }
      ],
      values: cur ? cur : { name: '', subjectId: (subOptions[0] || {}).value, desc: '', sort: (DB.routes.length + 1), status: 'off' },
      onSubmit: function (v) {
        if (cur) {
          const changed = cur.subjectId !== v.subjectId;
          Object.assign(cur, { name: v.name, subjectId: v.subjectId, desc: v.desc, sort: v.sort, status: v.status });
          if (changed) cur.stageIds = [];
          logAct('学习路线管理', '编辑', '路线「' + cur.name + '」');
        } else {
          DB.routes.push({ id: U.uid('r'), name: v.name, subjectId: v.subjectId, desc: v.desc, tone: (DB.routes.length % 6) + 1, sort: v.sort, status: v.status, stageIds: [] });
          logAct('学习路线管理', '新增', '路线「' + v.name + '」');
        }
        Store.save();
        toast('学习路线已保存' + (!cur ? '，请继续为其编排阶段' : ''), 'ok');
        refresh();
      }
    });
  }

  function openArrangeModal(rtId) {
    const rt = DB.routes.find(function (r) { return r.id === rtId; });
    if (!rt) return;
    const sub = subjectById(rt.subjectId);
    let sel = rt.stageIds.filter(function (id) { const sg = stageById(id); return sg && sg.subjectId === rt.subjectId; });
    const all = DB.stages.filter(function (sg) { return sg.subjectId === rt.subjectId; }).sort(function (a, b) { return a.sort - b.sort; });
    if (!all.length) { toast('该学科下还没有阶段，请先到「学科管理 → 阶段管理」中新增阶段', 'warn'); return; }
    const body = '<p class="hint" style="margin-top:0">从「' + esc(sub ? sub.name : '') + '」的阶段中挑选并编排路线顺序（同一阶段可被多条路线复用）。</p>' +
      '<div class="arrange"><div class="arrange-col"><h4>已选阶段（按路线顺序）</h4><div id="ar-sel"></div></div>' +
      '<div class="arrange-col"><h4>可选阶段</h4><div id="ar-avail"></div></div></div>' +
      '<div class="hint">下架状态的阶段仍可编排，但前台不会展示。</div>';
    U.openModal({
      title: '阶段编排 · ' + rt.name, width: 760, body: body,
      footer: '<button class="btn ghost js-cancel" type="button">取消</button><button class="btn primary js-save" type="button">保存编排</button>',
      onMount: function (el, close) {
        function draw() {
          const selEl = el.querySelector('#ar-sel');
          const availEl = el.querySelector('#ar-avail');
          selEl.innerHTML = sel.length ? sel.map(function (id, i) {
            const sg = stageById(id);
            if (!sg) return '';
            return '<div class="ar-item"><span class="ar-name"><span class="badge indigo">' + (i + 1) + '</span>' + esc(sg.name) + (sg.status === 'off' ? '<span class="badge gray">下架</span>' : '') + '</span>' +
              '<span class="ar-btns"><button type="button" data-up="' + i + '" ' + (i === 0 ? 'disabled' : '') + ' title="上移">↑</button>' +
              '<button type="button" data-down="' + i + '" ' + (i === sel.length - 1 ? 'disabled' : '') + ' title="下移">↓</button>' +
              '<button type="button" data-remove="' + i + '" title="移除">✕</button></span></div>';
          }).join('') : '<div class="empty" style="padding:16px 8px">还没有选择阶段</div>';
          const avail = all.filter(function (sg) { return sel.indexOf(sg.id) < 0; });
          availEl.innerHTML = avail.length ? avail.map(function (sg) {
            return '<div class="ar-item"><span class="ar-name">' + esc(sg.name) + (sg.status === 'off' ? '<span class="badge gray">下架</span>' : '') + '</span>' +
              '<span class="ar-btns"><button type="button" data-add="' + sg.id + '" style="width:auto;padding:0 9px;font-size:12px">＋ 加入</button></span></div>';
          }).join('') : '<div class="empty" style="padding:16px 8px">该学科的阶段已全部加入</div>';
          $$('[data-up]', el).forEach(function (b) { b.onclick = function () { const i = Number(b.dataset.up); const t = sel[i - 1]; sel[i - 1] = sel[i]; sel[i] = t; draw(); }; });
          $$('[data-down]', el).forEach(function (b) { b.onclick = function () { const i = Number(b.dataset.down); const t = sel[i + 1]; sel[i + 1] = sel[i]; sel[i] = t; draw(); }; });
          $$('[data-remove]', el).forEach(function (b) { b.onclick = function () { sel.splice(Number(b.dataset.remove), 1); draw(); }; });
          $$('[data-add]', el).forEach(function (b) { b.onclick = function () { sel.push(b.dataset.add); draw(); }; });
        }
        draw();
        el.querySelector('.js-cancel').onclick = close;
        el.querySelector('.js-save').onclick = function () {
          const r2 = DB.routes.find(function (r) { return r.id === rt.id; });
          if (!r2) return;
          r2.stageIds = sel.slice();
          logAct('学习路线管理', '阶段编排', '路线「' + r2.name + '」（' + sel.length + ' 个阶段）');
          Store.save();
          toast('阶段编排已保存', 'ok');
          close();
          refresh();
        };
      }
    });
  }

  route(/^\/admin\/routes$/, function () {
    if (!can('route', 'view')) { adminShell('route', '学习路线管理', noPerm()); return; }
    const state = S.route;
    let list = DB.routes.slice().sort(function (a, b) { return (a.sort || 0) - (b.sort || 0); });
    if (state.q) list = list.filter(function (x) { return x.name.indexOf(state.q) >= 0; });
    if (state.subjectId) list = list.filter(function (x) { return x.subjectId === state.subjectId; });
    if (state.status) list = list.filter(function (x) { return x.status === state.status; });
    const rows = list.map(function (rt) {
      const sub = subjectById(rt.subjectId);
      const courseCnt = DB.courses.filter(function (c) { return rt.stageIds.indexOf(c.stageId) >= 0; }).length;
      const emptyStages = rt.stageIds.length === 0 ? ' <span class="badge amber">未编排阶段</span>' : '';
      return '<tr><td><b>' + esc(rt.name) + '</b>' + emptyStages + '<div class="muted sm">' + esc(rt.desc || '') + '</div></td>' +
        '<td>' + esc(sub ? sub.name : '—') + '</td><td>' + rt.stageIds.length + '</td><td>' + courseCnt + '</td><td>' + rt.sort + '</td><td>' + statusBadge(rt.status) + '</td>' +
        '<td class="ops">' +
        (can('route', 'arrange') ? '<button class="btn sm ghost" data-arrange="' + rt.id + '" type="button">阶段编排</button>' : '') +
        (can('route', 'edit') ? '<button class="btn sm ghost" data-edit="' + rt.id + '" type="button">编辑</button>' : '') +
        (can('route', 'toggle') ? '<button class="btn sm ghost" data-toggle="' + rt.id + '" type="button">' + (rt.status === 'on' ? '下架' : '上架') + '</button>' : '') +
        (can('route', 'delete') ? '<button class="btn sm ghost danger-text" data-del="' + rt.id + '" type="button">删除</button>' : '') +
        '</td></tr>';
    }).join('');
    const content =
      pageHd('学习路线管理', '学习路线由同学科下的若干阶段按顺序组成，阶段可被多条路线复用', can('route', 'add') ? '<button class="btn primary" id="btn-add-route" type="button">' + icon('plus', 16) + ' 新增学习路线</button>' : '') +
      '<div class="card"><div class="toolbar pad">' +
      '<input class="input" id="f-q" placeholder="搜索路线名称" value="' + esc(state.q) + '" style="width:200px">' +
      '<select class="select" id="f-sub"><option value="">全部学科</option>' + DB.subjects.slice().sort(function (a, b) { return a.sort - b.sort; }).map(function (s) { return '<option value="' + s.id + '" ' + (state.subjectId === s.id ? 'selected' : '') + '>' + esc(s.name) + '</option>'; }).join('') + '</select>' +
      '<select class="select" id="f-status"><option value="">全部状态</option><option value="on" ' + (state.status === 'on' ? 'selected' : '') + '>上架</option><option value="off" ' + (state.status === 'off' ? 'selected' : '') + '>下架</option></select>' +
      '<button class="btn" id="f-go" type="button">' + icon('search', 15) + ' 查询</button></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>路线名称</th><th>所属学科</th><th>阶段数</th><th>课程数</th><th>排序</th><th>状态</th><th style="width:290px">操作</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="7"><div class="empty">暂无数据</div></td></tr>') + '</tbody></table></div></div>';
    adminShell('route', '学习路线管理', content);
    const doSearch = function () {
      state.q = document.getElementById('f-q').value.trim();
      state.subjectId = document.getElementById('f-sub').value;
      state.status = document.getElementById('f-status').value;
      refresh();
    };
    document.getElementById('f-go').onclick = doSearch;
    document.getElementById('f-q').onkeydown = function (e) { if (e.key === 'Enter') doSearch(); };
    document.getElementById('f-sub').onchange = doSearch;
    document.getElementById('f-status').onchange = doSearch;
    const addBtn = document.getElementById('btn-add-route');
    if (addBtn) addBtn.onclick = function () { openRouteModal(null); };
    $$('[data-arrange]').forEach(function (b) { b.onclick = function () { openArrangeModal(b.dataset.arrange); }; });
    $$('[data-edit]').forEach(function (b) { b.onclick = function () { openRouteModal(b.dataset.edit); }; });
    $$('[data-toggle]').forEach(function (b) {
      b.onclick = function () {
        const rt = DB.routes.find(function (r) { return r.id === b.dataset.toggle; });
        if (!rt) return;
        rt.status = rt.status === 'on' ? 'off' : 'on';
        logAct('学习路线管理', rt.status === 'on' ? '上架' : '下架', '路线「' + rt.name + '」');
        Store.save();
        toast('已' + (rt.status === 'on' ? '上架' : '下架'), 'ok');
        refresh();
      };
    });
    $$('[data-del]').forEach(function (b) {
      b.onclick = function () {
        const rt = DB.routes.find(function (r) { return r.id === b.dataset.del; });
        if (!rt) return;
        U.confirm('确定删除学习路线「' + esc(rt.name) + '」吗？阶段、课程与题目不受影响（它们挂在阶段上）。', {
          okText: '删除', danger: true,
          onOk: function () { DB.routes = DB.routes.filter(function (r) { return r.id !== rt.id; }); logAct('学习路线管理', '删除', '路线「' + rt.name + '」'); Store.save(); toast('已删除', 'ok'); refresh(); }
        });
      };
    });
  }, { auth: 'admin', title: '学习路线管理' });

  /* ========================================================
     B 站课程库
     ======================================================== */
  function stageSelectOptionsHtml(selectedId) {
    return DB.subjects.slice().sort(function (a, b) { return a.sort - b.sort; }).map(function (sub) {
      const stgs = DB.stages.filter(function (sg) { return sg.subjectId === sub.id; }).sort(function (a, b) { return a.sort - b.sort; });
      if (!stgs.length) return '';
      return '<optgroup label="' + esc(sub.name) + '">' + stgs.map(function (sg) {
        return '<option value="' + sg.id + '" ' + (selectedId === sg.id ? 'selected' : '') + '>' + esc(sg.name) + (sg.status === 'off' ? '（下架）' : '') + '</option>';
      }).join('') + '</optgroup>';
    }).join('');
  }

  function openCourseModal(id) {
    const cur = id ? DB.courses.find(function (c) { return c.id === id; }) : null;
    formModal({
      title: cur ? '编辑课程' : '新增课程',
      width: 640,
      fields: [
        { name: 'stageId', label: '所属阶段', type: 'select', required: true, options: [{ value: '', label: '请选择阶段' }].concat([]), hint: '' },
        { name: 'name', label: '课程名称', required: true, maxlength: 60, placeholder: '一条课程对应一个 B 站视频' },
        { name: 'link', label: 'B 站视频链接 / BV 号', required: true, full: true, placeholder: '粘贴 B 站视频链接，或直接填写 BV 号，如 BV1xx411c7mD' },
        { name: 'cover', label: '封面图（选填）', full: true, placeholder: 'assets/covers/c_py1.png 或图片链接；留空使用默认封面', hint: '展示在学员端课程卡片与学习路线页；留空时使用默认封面 assets/covers/default.png' },
        { name: 'up', label: 'UP 主（选填）', maxlength: 30 },
        { name: 'duration', label: '时长（选填）', maxlength: 12, placeholder: '如 32:15' },
        { name: 'desc', label: '简介（选填）', type: 'textarea', rows: 2, full: true },
        { name: 'sort', label: '排序号（阶段内）', type: 'number', required: true, min: 1, max: 999 },
        { name: 'status', label: '状态', type: 'select', options: [{ value: 'off', label: '下架' }, { value: 'on', label: '上架' }], required: true }
      ],
      values: cur ? { stageId: cur.stageId, name: cur.name, link: cur.link, cover: cur.cover || '', up: cur.up || '', duration: cur.duration || '', desc: cur.desc || '', sort: cur.sort, status: cur.status }
        : { stageId: S.course.stageId || '', name: '', link: '', cover: '', up: '', duration: '', desc: '', sort: 1, status: 'off' },
      onMount: function (el) {
        const sel = el.querySelector('[data-f="stageId"]');
        sel.innerHTML = '<option value="">请选择阶段</option>' + stageSelectOptionsHtml(cur ? cur.stageId : (S.course.stageId || ''));
      },
      onSubmit: function (v) {
        if (!v.stageId) return '请选择所属阶段';
        const m = String(v.link).match(/BV[0-9A-Za-z]{10}/);
        if (!m) return '无法识别 B 站视频链接或 BV 号（示例：https://www.bilibili.com/video/BV1xx411c7mD 或 BV1xx411c7mD）';
        const link = 'https://www.bilibili.com/video/' + m[0];
        const cover = v.cover || 'assets/covers/default.png';
        if (cur) {
          Object.assign(cur, { stageId: v.stageId, name: v.name, link: link, cover: cover, up: v.up, duration: v.duration, desc: v.desc, sort: v.sort, status: v.status });
          logAct('B站课程库', '编辑', '课程「' + cur.name + '」');
        } else {
          DB.courses.push({ id: U.uid('c'), stageId: v.stageId, name: v.name, link: link, cover: cover, up: v.up, duration: v.duration, desc: v.desc, sort: v.sort, status: v.status, tone: (DB.courses.length % 6) + 1 });
          logAct('B站课程库', '新增', '课程「' + v.name + '」');
        }
        Store.save();
        toast('课程已保存', 'ok');
        refresh();
      }
    });
  }

  route(/^\/admin\/courses$/, function () {
    if (!can('course', 'view')) { adminShell('course', 'B 站课程库', noPerm()); return; }
    const state = S.course;
    const subjectOptions = DB.subjects.slice().sort(function (a, b) { return a.sort - b.sort; });
    if (state.subjectId && !subjectById(state.subjectId)) { state.subjectId = ''; state.stageId = ''; }
    const stageOptions = state.subjectId ? DB.stages.filter(function (sg) { return sg.subjectId === state.subjectId; }).sort(function (a, b) { return a.sort - b.sort; }) : [];
    if (state.stageId && !stageOptions.some(function (sg) { return sg.id === state.stageId; })) state.stageId = '';
    let list = DB.courses.slice();
    if (state.q) list = list.filter(function (c) { return c.name.indexOf(state.q) >= 0; });
    if (state.subjectId) list = list.filter(function (c) { const sg = stageById(c.stageId); return sg && sg.subjectId === state.subjectId; });
    if (state.stageId) list = list.filter(function (c) { return c.stageId === state.stageId; });
    if (state.status) list = list.filter(function (c) { return c.status === state.status; });
    const subOrder = {}; subjectOptions.forEach(function (s, i) { subOrder[s.id] = i; });
    list.sort(function (a, b) {
      const sa = stageById(a.stageId), sb = stageById(b.stageId);
      const oa = sa ? (subOrder[sa.subjectId] * 10000 + sa.sort * 100 + a.sort) : 0;
      const ob = sb ? (subOrder[sb.subjectId] * 10000 + sb.sort * 100 + b.sort) : 0;
      return oa - ob;
    });
    const res = pageSlice(list, state.page, 8);
    const rows = res.items.map(function (c) {
      const sg = stageById(c.stageId); const sub = sg ? subjectById(sg.subjectId) : null;
      return '<tr><td><div style="display:flex;gap:10px;align-items:flex-start">' + courseThumb(c) +
        '<div style="min-width:0"><b>' + esc(c.name) + '</b>' + (c.desc ? '<div class="muted sm">' + esc(c.desc) + '</div>' : '') + '<div class="muted sm">' + esc(U.truncate(c.link, 54)) + '</div></div></div></td>' +
        '<td>' + esc(sub ? sub.name : '—') + '<div class="muted sm">' + esc(sg ? sg.name : '（阶段已删除）') + '</div></td>' +
        '<td>' + esc(c.up || '—') + '</td><td>' + esc(c.duration || '—') + '</td><td>' + c.sort + '</td><td>' + statusBadge(c.status) + '</td>' +
        '<td class="ops">' +
        (can('course', 'edit') ? '<button class="btn sm ghost" data-edit="' + c.id + '" type="button">编辑</button>' : '') +
        (can('course', 'toggle') ? '<button class="btn sm ghost" data-toggle="' + c.id + '" type="button">' + (c.status === 'on' ? '下架' : '上架') + '</button>' : '') +
        (can('course', 'delete') ? '<button class="btn sm ghost danger-text" data-del="' + c.id + '" type="button">删除</button>' : '') +
        '</td></tr>';
    }).join('');
    const content =
      pageHd('B 站课程库', '一条课程 = 一个 B 站视频；下架后前台不可见，已有学习记录不受影响', can('course', 'add') ? '<button class="btn primary" id="btn-add-course" type="button">' + icon('plus', 16) + ' 新增课程</button>' : '') +
      '<div class="card"><div class="toolbar pad">' +
      '<input class="input" id="f-q" placeholder="搜索课程名称" value="' + esc(state.q) + '" style="width:200px">' +
      '<select class="select" id="f-sub"><option value="">全部学科</option>' + subjectOptions.map(function (s) { return '<option value="' + s.id + '" ' + (state.subjectId === s.id ? 'selected' : '') + '>' + esc(s.name) + '</option>'; }).join('') + '</select>' +
      '<select class="select" id="f-stage" ' + (state.subjectId ? '' : 'disabled') + '><option value="">' + (state.subjectId ? '全部阶段' : '先选择学科') + '</option>' + stageOptions.map(function (sg) { return '<option value="' + sg.id + '" ' + (state.stageId === sg.id ? 'selected' : '') + '>' + esc(sg.name) + '</option>'; }).join('') + '</select>' +
      '<select class="select" id="f-status"><option value="">全部状态</option><option value="on" ' + (state.status === 'on' ? 'selected' : '') + '>上架</option><option value="off" ' + (state.status === 'off' ? 'selected' : '') + '>下架</option></select>' +
      '<button class="btn" id="f-go" type="button">' + icon('search', 15) + ' 查询</button></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>课程</th><th>学科 / 阶段</th><th>UP 主</th><th>时长</th><th>排序</th><th>状态</th><th style="width:220px">操作</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="7"><div class="empty">暂无数据</div></td></tr>') + '</tbody></table></div>' + pagerHtml(res) + '</div>';
    adminShell('course', 'B 站课程库', content);
    const doSearch = function () {
      state.q = document.getElementById('f-q').value.trim();
      state.subjectId = document.getElementById('f-sub').value;
      state.stageId = document.getElementById('f-stage').value;
      state.status = document.getElementById('f-status').value;
      state.page = 1;
      refresh();
    };
    document.getElementById('f-go').onclick = doSearch;
    document.getElementById('f-q').onkeydown = function (e) { if (e.key === 'Enter') doSearch(); };
    document.getElementById('f-sub').onchange = function () { state.subjectId = this.value; state.stageId = ''; state.q = document.getElementById('f-q').value.trim(); state.status = document.getElementById('f-status').value; state.page = 1; refresh(); };
    document.getElementById('f-stage').onchange = doSearch;
    document.getElementById('f-status').onchange = doSearch;
    bindPager(document.getElementById('app'), state);
    const addBtn = document.getElementById('btn-add-course');
    if (addBtn) addBtn.onclick = function () { openCourseModal(null); };
    $$('[data-edit]').forEach(function (b) { b.onclick = function () { openCourseModal(b.dataset.edit); }; });
    $$('[data-toggle]').forEach(function (b) {
      b.onclick = function () {
        const c = DB.courses.find(function (x) { return x.id === b.dataset.toggle; });
        if (!c) return;
        c.status = c.status === 'on' ? 'off' : 'on';
        logAct('B站课程库', c.status === 'on' ? '上架' : '下架', '课程「' + c.name + '」');
        Store.save();
        toast('已' + (c.status === 'on' ? '上架' : '下架'), 'ok');
        refresh();
      };
    });
    $$('[data-del]').forEach(function (b) {
      b.onclick = function () {
        const c = DB.courses.find(function (x) { return x.id === b.dataset.del; });
        if (!c) return;
        if (DB.completions.some(function (x) { return x.courseId === c.id; })) { toast('已有学员完成过该课程，不能删除，请改为下架', 'warn'); return; }
        if (DB.recentLearn.some(function (x) { return x.courseId === c.id; })) { toast('已有学员学习过该课程，不能删除，请改为下架', 'warn'); return; }
        U.confirm('确定删除课程「' + esc(c.name) + '」吗？', {
          okText: '删除', danger: true,
          onOk: function () { DB.courses = DB.courses.filter(function (x) { return x.id !== c.id; }); logAct('B站课程库', '删除', '课程「' + c.name + '」'); Store.save(); toast('已删除', 'ok'); refresh(); }
        });
      };
    });
  }, { auth: 'admin', title: 'B 站课程库' });

  /* ========================================================
     刷题题库
     ======================================================== */
  const QTYPE_LABEL = { judge: '判断题', single: '单选题', multi: '多选题', short: '简答题' };
  const QTYPE_CLASS = { judge: 'blue', single: 'green', multi: 'purple', short: 'amber' };

  function openQuestionModal(qid) {
    const editing = qid ? DB.questions.find(function (q) { return q.id === qid; }) : null;
    const qm = {
      id: editing ? editing.id : null,
      stageId: editing ? editing.stageId : (S.question.stageId || ''),
      type: editing ? editing.type : 'single',
      options: editing && editing.options ? editing.options.map(function (o) { return { k: o.k, text: o.text }; }) : [{ k: 'A', text: '' }, { k: 'B', text: '' }, { k: 'C', text: '' }, { k: 'D', text: '' }],
      answer: editing && editing.answer !== undefined ? JSON.parse(JSON.stringify(editing.answer)) : '',
      stem: editing ? editing.stem : '',
      reference: editing ? (editing.reference || '') : '',
      points: editing ? (editing.points || '') : '',
      analysis: editing ? (editing.analysis || '') : '',
      level: editing ? (editing.level || 'basic') : 'basic',
      sort: editing ? editing.sort : 1,
      status: editing ? editing.status : 'off'
    };
    function rekey() { qm.options.forEach(function (o, i) { o.k = 'ABCDEF'[i]; }); }

    const body =
      '<div class="form-grid">' +
      '<div class="field"><label>所属阶段 <span class="req">*</span></label><select class="select" id="qm-stage"><option value="">请选择阶段</option>' + stageSelectOptionsHtml(qm.stageId) + '</select></div>' +
      '<div class="field"><label>题型 <span class="req">*</span></label><select class="select" id="qm-type"><option value="judge">判断题</option><option value="single">单选题</option><option value="multi">多选题</option><option value="short">简答题</option></select></div>' +
      '<div class="field full"><label>题干 <span class="req">*</span></label><textarea class="textarea" id="qm-stem" rows="3" placeholder="请输入题干（纯文本，支持换行）">' + esc(qm.stem) + '</textarea></div>' +
      '</div>' +
      '<div id="qm-dyn"></div>' +
      '<div class="form-grid cols3">' +
      '<div class="field full"><label>解析 <span class="req">*</span></label><textarea class="textarea" id="qm-analysis" rows="2" placeholder="判定后向学员展示的解析">' + esc(qm.analysis) + '</textarea></div>' +
      '<div class="field"><label>难度</label><select class="select" id="qm-level"><option value="basic">基础</option><option value="advanced">进阶</option></select></div>' +
      '<div class="field"><label>排序号（阶段内）</label><input class="input" type="number" id="qm-sort" min="1" max="999" value="' + qm.sort + '"></div>' +
      '<div class="field"><label>状态</label><select class="select" id="qm-status"><option value="off">下架</option><option value="on">上架</option></select></div>' +
      '</div>' +
      '<div class="form-err" id="qm-err"></div>';

    U.openModal({
      title: editing ? '编辑题目' : '新增题目', width: 720, body: body,
      footer: '<button class="btn ghost js-cancel" type="button">取消</button><button class="btn primary js-save" type="button">保存题目</button>',
      onMount: function (el, close) {
        el.querySelector('#qm-type').value = qm.type;
        el.querySelector('#qm-status').value = qm.status;
        el.querySelector('#qm-level').value = qm.level;

        function renderDyn() {
          const dyn = el.querySelector('#qm-dyn');
          const t = qm.type;
          if (t === 'short') {
            dyn.innerHTML = '<div class="form-grid">' +
              '<div class="field full"><label>参考答案 <span class="req">*</span></label><textarea class="textarea" id="qm-ref" rows="3" placeholder="简答题的参考答案">' + esc(qm.reference) + '</textarea></div>' +
              '<div class="field full"><label>评分要点 <span class="req">*</span></label><textarea class="textarea" id="qm-points" rows="2" placeholder="用于 AI 批改，建议用顿号 / 逗号分隔关键词，如：可变、不可变、方括号">' + esc(qm.points) + '</textarea>' +
              '<div class="hint">原型中模拟 AI 批改：按顿号、逗号等分隔的关键词命中情况给出「正确 / 部分正确 / 错误」三档判定与点评。</div></div></div>';
            el.querySelector('#qm-ref').oninput = function () { qm.reference = this.value; };
            el.querySelector('#qm-points').oninput = function () { qm.points = this.value; };
            return;
          }
          if (t === 'judge') {
            dyn.innerHTML = '<div class="field"><label>正确答案 <span class="req">*</span></label><div class="checks">' +
              '<label class="chk"><input type="radio" name="qm-ans" value="T" ' + (qm.answer === 'T' ? 'checked' : '') + '><span>正确</span></label>' +
              '<label class="chk"><input type="radio" name="qm-ans" value="F" ' + (qm.answer === 'F' ? 'checked' : '') + '><span>错误</span></label></div></div>';
            $$('input[name="qm-ans"]', dyn).forEach(function (r) { r.onchange = function () { qm.answer = this.value; }; });
            return;
          }
          const isMulti = t === 'multi';
          const ansKeys = isMulti ? (Array.isArray(qm.answer) ? qm.answer : []) : [qm.answer || ''];
          let html = '<div class="field"><label>选项（2～6 个） <span class="req">*</span></label><div id="qm-opts">';
          qm.options.forEach(function (o, i) {
            html += '<div class="q-opt-row"><span class="k">' + o.k + '</span><input class="input" data-opt-idx="' + i + '" value="' + esc(o.text) + '" placeholder="选项 ' + o.k + ' 内容" maxlength="200">' +
              '<button type="button" class="icon-btn danger-text" data-opt-del="' + i + '" title="删除选项" ' + (qm.options.length <= 2 ? 'disabled' : '') + '>' + icon('trash', 15) + '</button></div>';
          });
          html += '</div>' + (qm.options.length < 6 ? '<button type="button" class="btn sm outline" id="qm-add-opt">' + icon('plus', 14) + ' 添加选项</button>' : '') + '</div>';
          html += '<div class="field"><label>正确答案 <span class="req">*</span>' + (isMulti ? '<span class="muted sm">（至少选择 2 项；多选全对才得分）</span>' : '') + '</label><div class="checks">';
          qm.options.forEach(function (o) {
            html += '<label class="chk"><input type="' + (isMulti ? 'checkbox' : 'radio') + '" name="qm-ans" value="' + o.k + '" ' + (ansKeys.indexOf(o.k) >= 0 ? 'checked' : '') + '><span>' + o.k + '</span></label>';
          });
          html += '</div></div>';
          dyn.innerHTML = html;
          $$('input[data-opt-idx]', dyn).forEach(function (inp) { inp.oninput = function () { qm.options[Number(this.dataset.optIdx)].text = this.value; }; });
          $$('[data-opt-del]', dyn).forEach(function (btn) {
            btn.onclick = function () {
              const delIdx = Number(this.dataset.optDel);
              const ansIdx = qm.options.map(function (o, i) { return i; }).filter(function (i) {
                return isMulti ? (Array.isArray(qm.answer) ? qm.answer : []).indexOf(qm.options[i].k) >= 0 : qm.answer === qm.options[i].k;
              });
              qm.options.splice(delIdx, 1);
              const mapped = ansIdx.filter(function (i) { return i !== delIdx; }).map(function (i) { return i > delIdx ? i - 1 : i; });
              rekey();
              qm.answer = isMulti ? mapped.map(function (i) { return qm.options[i].k; }) : (mapped.length ? qm.options[mapped[0]].k : '');
              renderDyn();
            };
          });
          const addBtn = el.querySelector('#qm-add-opt');
          if (addBtn) addBtn.onclick = function () { qm.options.push({ k: 'ABCDEF'[qm.options.length], text: '' }); renderDyn(); };
          $$('input[name="qm-ans"]', dyn).forEach(function (r) {
            r.onchange = function () {
              if (isMulti) qm.answer = $$('input[name="qm-ans"]:checked', dyn).map(function (x) { return x.value; });
              else qm.answer = this.value;
            };
          });
        }

        el.querySelector('#qm-type').onchange = function () {
          qm.type = this.value;
          if (qm.type === 'judge' || qm.type === 'single') qm.answer = '';
          else if (qm.type === 'multi') qm.answer = [];
          else qm.answer = '';
          renderDyn();
        };
        renderDyn();

        el.querySelector('.js-cancel').onclick = close;
        el.querySelector('.js-save').onclick = function () {
          const errEl = el.querySelector('#qm-err');
          qm.stageId = el.querySelector('#qm-stage').value;
          qm.type = el.querySelector('#qm-type').value;
          qm.stem = el.querySelector('#qm-stem').value.trim();
          qm.analysis = el.querySelector('#qm-analysis').value.trim();
          qm.sort = Number(el.querySelector('#qm-sort').value) || 1;
          qm.status = el.querySelector('#qm-status').value;
          qm.level = el.querySelector('#qm-level').value || 'basic';
          $$('input[data-opt-idx]', el).forEach(function (inp) { qm.options[Number(inp.dataset.optIdx)].text = inp.value; });
          if (!qm.stageId) { errEl.textContent = '请选择所属阶段'; return; }
          if (!qm.stem) { errEl.textContent = '请填写题干'; return; }
          if (!qm.analysis) { errEl.textContent = '请填写解析'; return; }
          if (qm.type === 'single' || qm.type === 'multi') {
            if (qm.options.length < 2) { errEl.textContent = '至少需要 2 个选项'; return; }
            if (qm.options.some(function (o) { return !String(o.text).trim(); })) { errEl.textContent = '请填写全部选项内容'; return; }
            if (qm.type === 'single' && !qm.answer) { errEl.textContent = '请选择正确答案'; return; }
            if (qm.type === 'multi' && (!Array.isArray(qm.answer) || qm.answer.length < 2)) { errEl.textContent = '多选题的正确答案至少选择 2 项'; return; }
          }
          if (qm.type === 'judge' && !qm.answer) { errEl.textContent = '请选择正确答案'; return; }
          if (qm.type === 'short') {
            qm.reference = el.querySelector('#qm-ref').value.trim();
            qm.points = el.querySelector('#qm-points').value.trim();
            if (!qm.reference) { errEl.textContent = '请填写参考答案'; return; }
            if (!qm.points) { errEl.textContent = '请填写评分要点'; return; }
          }
          const rec = { id: qm.id || U.uid('q'), stageId: qm.stageId, type: qm.type, level: qm.level, stem: qm.stem, analysis: qm.analysis, sort: qm.sort, status: qm.status };
          if (qm.type === 'judge') rec.answer = qm.answer;
          else if (qm.type === 'single') { rec.options = qm.options.map(function (o) { return { k: o.k, text: String(o.text).trim() }; }); rec.answer = qm.answer; }
          else if (qm.type === 'multi') { rec.options = qm.options.map(function (o) { return { k: o.k, text: String(o.text).trim() }; }); rec.answer = qm.answer.slice().sort(); }
          else { rec.reference = qm.reference; rec.points = qm.points; }
          if (qm.id) {
            const idx = DB.questions.findIndex(function (q) { return q.id === qm.id; });
            if (idx >= 0) DB.questions[idx] = rec;
            logAct('刷题题库', '编辑', '题目「' + U.truncate(qm.stem, 16) + '」');
          } else {
            DB.questions.push(rec);
            logAct('刷题题库', '新增', '题目「' + U.truncate(qm.stem, 16) + '」');
          }
          Store.save();
          toast('题目已保存', 'ok');
          close();
          refresh();
        };
      }
    });
  }

  route(/^\/admin\/questions$/, function () {
    if (!can('question', 'view')) { adminShell('question', '刷题题库', noPerm()); return; }
    const state = S.question;
    const subjectOptions = DB.subjects.slice().sort(function (a, b) { return a.sort - b.sort; });
    if (state.subjectId && !subjectById(state.subjectId)) { state.subjectId = ''; state.stageId = ''; }
    const stageOptions = state.subjectId ? DB.stages.filter(function (sg) { return sg.subjectId === state.subjectId; }).sort(function (a, b) { return a.sort - b.sort; }) : [];
    if (state.stageId && !stageOptions.some(function (sg) { return sg.id === state.stageId; })) state.stageId = '';
    let list = DB.questions.slice();
    if (state.q) list = list.filter(function (q) { return q.stem.indexOf(state.q) >= 0; });
    if (state.subjectId) list = list.filter(function (q) { const sg = stageById(q.stageId); return sg && sg.subjectId === state.subjectId; });
    if (state.stageId) list = list.filter(function (q) { return q.stageId === state.stageId; });
    if (state.type) list = list.filter(function (q) { return q.type === state.type; });
    if (state.level) list = list.filter(function (q) { return (q.level || 'basic') === state.level; });
    if (state.status) list = list.filter(function (q) { return q.status === state.status; });
    const subOrder = {}; subjectOptions.forEach(function (s, i) { subOrder[s.id] = i; });
    list.sort(function (a, b) {
      const sa = stageById(a.stageId), sb = stageById(b.stageId);
      const oa = sa ? (subOrder[sa.subjectId] * 10000 + sa.sort * 100 + a.sort) : 0;
      const ob = sb ? (subOrder[sb.subjectId] * 10000 + sb.sort * 100 + b.sort) : 0;
      return oa - ob;
    });
    const res = pageSlice(list, state.page, 8);
    const rows = res.items.map(function (q) {
      const sg = stageById(q.stageId); const sub = sg ? subjectById(sg.subjectId) : null;
      const lv = q.level === 'advanced'
        ? '<span class="lv advanced" style="flex:none">进阶</span>'
        : '<span class="lv basic" style="flex:none">基础</span>';
      return '<tr><td><div style="display:flex;gap:6px;align-items:flex-start"><span class="badge ' + QTYPE_CLASS[q.type] + '" style="flex:none">' + QTYPE_LABEL[q.type] + '</span>' + lv + '<div><b>' + esc(U.truncate(q.stem, 34)) + '</b></div></div></td>' +
        '<td>' + esc(sub ? sub.name : '—') + '<div class="muted sm">' + esc(sg ? sg.name : '（阶段已删除）') + '</div></td>' +
        '<td>' + QTYPE_LABEL[q.type] + '</td><td>' + q.sort + '</td><td>' + statusBadge(q.status) + '</td>' +
        '<td class="ops">' +
        (can('question', 'edit') ? '<button class="btn sm ghost" data-edit="' + q.id + '" type="button">编辑</button>' : '') +
        (can('question', 'toggle') ? '<button class="btn sm ghost" data-toggle="' + q.id + '" type="button">' + (q.status === 'on' ? '下架' : '上架') + '</button>' : '') +
        (can('question', 'delete') ? '<button class="btn sm ghost danger-text" data-del="' + q.id + '" type="button">删除</button>' : '') +
        '</td></tr>';
    }).join('');
    const content =
      pageHd('刷题题库', '题目挂在阶段上，支持判断题、单选题、多选题、简答题，并按「基础 / 进阶」难度梯度编排；客观题全对才得分，简答题由 AI 对照参考答案与评分要点批改', can('question', 'add') ? '<button class="btn primary" id="btn-add-q" type="button">' + icon('plus', 16) + ' 新增题目</button>' : '') +
      '<div class="card"><div class="toolbar pad">' +
      '<input class="input" id="f-q" placeholder="搜索题干关键字" value="' + esc(state.q) + '" style="width:190px">' +
      '<select class="select" id="f-sub"><option value="">全部学科</option>' + subjectOptions.map(function (s) { return '<option value="' + s.id + '" ' + (state.subjectId === s.id ? 'selected' : '') + '>' + esc(s.name) + '</option>'; }).join('') + '</select>' +
      '<select class="select" id="f-stage" ' + (state.subjectId ? '' : 'disabled') + '><option value="">' + (state.subjectId ? '全部阶段' : '先选择学科') + '</option>' + stageOptions.map(function (sg) { return '<option value="' + sg.id + '" ' + (state.stageId === sg.id ? 'selected' : '') + '>' + esc(sg.name) + '</option>'; }).join('') + '</select>' +
      '<select class="select" id="f-type"><option value="">全部题型</option>' + ['judge', 'single', 'multi', 'short'].map(function (t) { return '<option value="' + t + '" ' + (state.type === t ? 'selected' : '') + '>' + QTYPE_LABEL[t] + '</option>'; }).join('') + '</select>' +
      '<select class="select" id="f-level"><option value="">全部难度</option><option value="basic" ' + (state.level === 'basic' ? 'selected' : '') + '>基础</option><option value="advanced" ' + (state.level === 'advanced' ? 'selected' : '') + '>进阶</option></select>' +
      '<select class="select" id="f-status"><option value="">全部状态</option><option value="on" ' + (state.status === 'on' ? 'selected' : '') + '>上架</option><option value="off" ' + (state.status === 'off' ? 'selected' : '') + '>下架</option></select>' +
      '<button class="btn" id="f-go" type="button">' + icon('search', 15) + ' 查询</button></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>题目</th><th>学科 / 阶段</th><th>题型</th><th>排序</th><th>状态</th><th style="width:220px">操作</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="6"><div class="empty">暂无数据</div></td></tr>') + '</tbody></table></div>' + pagerHtml(res) + '</div>';
    adminShell('question', '刷题题库', content);
    const doSearch = function () {
      state.q = document.getElementById('f-q').value.trim();
      state.subjectId = document.getElementById('f-sub').value;
      state.stageId = document.getElementById('f-stage').value;
      state.type = document.getElementById('f-type').value;
      state.level = document.getElementById('f-level').value;
      state.status = document.getElementById('f-status').value;
      state.page = 1;
      refresh();
    };
    document.getElementById('f-go').onclick = doSearch;
    document.getElementById('f-q').onkeydown = function (e) { if (e.key === 'Enter') doSearch(); };
    document.getElementById('f-sub').onchange = function () { state.subjectId = this.value; state.stageId = ''; state.q = document.getElementById('f-q').value.trim(); state.type = document.getElementById('f-type').value; state.level = document.getElementById('f-level').value; state.status = document.getElementById('f-status').value; state.page = 1; refresh(); };
    ['f-stage', 'f-type', 'f-level', 'f-status'].forEach(function (id) { document.getElementById(id).onchange = doSearch; });
    bindPager(document.getElementById('app'), state);
    const addBtn = document.getElementById('btn-add-q');
    if (addBtn) addBtn.onclick = function () { openQuestionModal(null); };
    $$('[data-edit]').forEach(function (b) { b.onclick = function () { openQuestionModal(b.dataset.edit); }; });
    $$('[data-toggle]').forEach(function (b) {
      b.onclick = function () {
        const q = DB.questions.find(function (x) { return x.id === b.dataset.toggle; });
        if (!q) return;
        q.status = q.status === 'on' ? 'off' : 'on';
        logAct('刷题题库', q.status === 'on' ? '上架' : '下架', '题目「' + U.truncate(q.stem, 16) + '」');
        Store.save();
        toast('已' + (q.status === 'on' ? '上架' : '下架'), 'ok');
        refresh();
      };
    });
    $$('[data-del]').forEach(function (b) {
      b.onclick = function () {
        const q = DB.questions.find(function (x) { return x.id === b.dataset.del; });
        if (!q) return;
        if (DB.answers.some(function (a) { return a.questionId === q.id; })) { toast('该题目已有学员作答记录，不能删除，请改为下架', 'warn'); return; }
        if (DB.wrongItems.some(function (w) { return w.questionId === q.id; })) { toast('该题目已被收录进学员错题本，不能删除，请改为下架', 'warn'); return; }
        U.confirm('确定删除题目「' + esc(U.truncate(q.stem, 24)) + '」吗？', {
          okText: '删除', danger: true,
          onOk: function () { DB.questions = DB.questions.filter(function (x) { return x.id !== q.id; }); logAct('刷题题库', '删除', '题目「' + U.truncate(q.stem, 16) + '」'); Store.save(); toast('已删除', 'ok'); refresh(); }
        });
      };
    });
  }, { auth: 'admin', title: '刷题题库' });

  /* ========================================================
     面试题库
     ======================================================== */
  function openIqModal(id) {
    const cur = id ? DB.interviewQuestions.find(function (q) { return q.id === id; }) : null;
    formModal({
      title: cur ? '编辑面试题' : '新增面试题',
      width: 680,
      fields: [
        { name: 'subjectId', label: '所属学科', type: 'select', required: true, options: DB.subjects.slice().sort(function (a, b) { return a.sort - b.sort; }).map(function (s) { return { value: s.id, label: s.name + (s.status === 'off' ? '（下架）' : '') }; }), hint: '学员按学科开考，从该学科上架题目中随机抽取 N 道' },
        { name: 'status', label: '状态', type: 'select', options: [{ value: 'off', label: '下架' }, { value: 'on', label: '上架' }], required: true },
        { name: 'content', label: '题目内容', type: 'textarea', rows: 3, full: true, required: true, placeholder: '面试官向学员提出的问题' },
        { name: 'reference', label: '参考答案要点', type: 'textarea', rows: 4, full: true, required: true, hint: '评分完成后展示在面试报告中' },
        { name: 'points', label: '评分要点', type: 'textarea', rows: 3, full: true, required: true, hint: '供 AI 评分使用；建议用顿号或逗号分隔关键词，原型中模拟 AI 按关键词命中情况打分' }
      ],
      values: cur ? cur : { subjectId: S.iq.subjectId || (DB.subjects[0] || {}).id, status: 'off', content: '', reference: '', points: '' },
      onSubmit: function (v) {
        if (cur) {
          Object.assign(cur, { subjectId: v.subjectId, status: v.status, content: v.content, reference: v.reference, points: v.points });
          logAct('面试题库', '编辑', '面试题「' + U.truncate(v.content, 16) + '」');
        } else {
          DB.interviewQuestions.push({ id: U.uid('iq'), subjectId: v.subjectId, status: v.status, content: v.content, reference: v.reference, points: v.points });
          logAct('面试题库', '新增', '面试题「' + U.truncate(v.content, 16) + '」');
        }
        Store.save();
        toast('面试题已保存', 'ok');
        refresh();
      }
    });
  }

  route(/^\/admin\/interview-questions$/, function () {
    if (!can('interviewQ', 'view')) { adminShell('interviewQ', '面试题库', noPerm()); return; }
    const state = S.iq;
    const subjectOptions = DB.subjects.slice().sort(function (a, b) { return a.sort - b.sort; });
    if (state.subjectId && !subjectById(state.subjectId)) state.subjectId = '';
    let list = DB.interviewQuestions.slice();
    if (state.q) list = list.filter(function (q) { return q.content.indexOf(state.q) >= 0; });
    if (state.subjectId) list = list.filter(function (q) { return q.subjectId === state.subjectId; });
    if (state.status) list = list.filter(function (q) { return q.status === state.status; });
    const subOrder = {}; subjectOptions.forEach(function (s, i) { subOrder[s.id] = i; });
    list.sort(function (a, b) { return (subOrder[a.subjectId] || 0) - (subOrder[b.subjectId] || 0); });
    const res = pageSlice(list, state.page, 8);
    const rows = res.items.map(function (q) {
      const sub = subjectById(q.subjectId);
      return '<tr><td><b>' + esc(U.truncate(q.content, 46)) + '</b><div class="muted sm">评分要点：' + esc(U.truncate(q.points, 40)) + '</div></td>' +
        '<td>' + esc(sub ? sub.name : '—') + '</td><td>' + statusBadge(q.status) + '</td>' +
        '<td class="ops">' +
        (can('interviewQ', 'edit') ? '<button class="btn sm ghost" data-edit="' + q.id + '" type="button">编辑</button>' : '') +
        (can('interviewQ', 'toggle') ? '<button class="btn sm ghost" data-toggle="' + q.id + '" type="button">' + (q.status === 'on' ? '下架' : '上架') + '</button>' : '') +
        (can('interviewQ', 'delete') ? '<button class="btn sm ghost danger-text" data-del="' + q.id + '" type="button">删除</button>' : '') +
        '</td></tr>';
    }).join('');
    const subjectCounts = subjectOptions.map(function (s) {
      const onCnt = DB.interviewQuestions.filter(function (q) { return q.subjectId === s.id && q.status === 'on'; }).length;
      return s.name + '：上架 ' + onCnt + ' 题 / 面试抽题数 N=' + s.n;
    }).join('；');
    const content =
      pageHd('面试题库', '面试题按学科组织，学员开考时随机抽取 N 道（N 在学科管理中配置）', can('interviewQ', 'add') ? '<button class="btn primary" id="btn-add-iq" type="button">' + icon('plus', 16) + ' 新增面试题</button>' : '') +
      '<div class="tips-card" style="margin:0 0 14px"><h4>当前各学科题目情况</h4><div class="sm" style="color:var(--ink-2)">' + esc(subjectCounts || '暂无学科') + '</div></div>' +
      '<div class="card"><div class="toolbar pad">' +
      '<input class="input" id="f-q" placeholder="搜索题目关键字" value="' + esc(state.q) + '" style="width:210px">' +
      '<select class="select" id="f-sub"><option value="">全部学科</option>' + subjectOptions.map(function (s) { return '<option value="' + s.id + '" ' + (state.subjectId === s.id ? 'selected' : '') + '>' + esc(s.name) + '</option>'; }).join('') + '</select>' +
      '<select class="select" id="f-status"><option value="">全部状态</option><option value="on" ' + (state.status === 'on' ? 'selected' : '') + '>上架</option><option value="off" ' + (state.status === 'off' ? 'selected' : '') + '>下架</option></select>' +
      '<button class="btn" id="f-go" type="button">' + icon('search', 15) + ' 查询</button></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>题目内容</th><th>所属学科</th><th>状态</th><th style="width:220px">操作</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="4"><div class="empty">暂无数据</div></td></tr>') + '</tbody></table></div>' + pagerHtml(res) + '</div>';
    adminShell('interviewQ', '面试题库', content);
    const doSearch = function () {
      state.q = document.getElementById('f-q').value.trim();
      state.subjectId = document.getElementById('f-sub').value;
      state.status = document.getElementById('f-status').value;
      state.page = 1;
      refresh();
    };
    document.getElementById('f-go').onclick = doSearch;
    document.getElementById('f-q').onkeydown = function (e) { if (e.key === 'Enter') doSearch(); };
    document.getElementById('f-sub').onchange = doSearch;
    document.getElementById('f-status').onchange = doSearch;
    bindPager(document.getElementById('app'), state);
    const addBtn = document.getElementById('btn-add-iq');
    if (addBtn) addBtn.onclick = function () { openIqModal(null); };
    $$('[data-edit]').forEach(function (b) { b.onclick = function () { openIqModal(b.dataset.edit); }; });
    $$('[data-toggle]').forEach(function (b) {
      b.onclick = function () {
        const q = DB.interviewQuestions.find(function (x) { return x.id === b.dataset.toggle; });
        if (!q) return;
        q.status = q.status === 'on' ? 'off' : 'on';
        logAct('面试题库', q.status === 'on' ? '上架' : '下架', '面试题「' + U.truncate(q.content, 16) + '」');
        Store.save();
        toast('已' + (q.status === 'on' ? '上架' : '下架'), 'ok');
        refresh();
      };
    });
    $$('[data-del]').forEach(function (b) {
      b.onclick = function () {
        const q = DB.interviewQuestions.find(function (x) { return x.id === b.dataset.del; });
        if (!q) return;
        if (DB.interviews.some(function (iv) { return (iv.questionIds || []).indexOf(q.id) >= 0; })) { toast('该面试题已被面试记录引用，不能删除，请改为下架', 'warn'); return; }
        U.confirm('确定删除该面试题吗？', {
          okText: '删除', danger: true,
          onOk: function () { DB.interviewQuestions = DB.interviewQuestions.filter(function (x) { return x.id !== q.id; }); logAct('面试题库', '删除', '面试题「' + U.truncate(q.content, 16) + '」'); Store.save(); toast('已删除', 'ok'); refresh(); }
        });
      };
    });
  }, { auth: 'admin', title: '面试题库' });

  /* ========================================================
     学员管理
     ======================================================== */
  function exportStudents(list) {
    const header = ['手机号', '昵称', '状态', '注册时间', '最近登录时间', '已学完课程数', '累计作答次数', '正确率', '面试次数'];
    const rows = list.map(function (s) {
      const comps = DB.completions.filter(function (c) { return c.studentId === s.id; }).length;
      const ans = DB.answers.filter(function (a) { return a.studentId === s.id; });
      const ok = ans.filter(function (a) { return a.result === 'correct'; }).length;
      const ivs = DB.interviews.filter(function (iv) { return iv.studentId === s.id; }).length;
      return [s.phone, s.nickname, s.status === 'on' ? '启用' : '禁用', U.fmtDT(s.createdAt), U.fmtDT(s.lastLoginAt), comps, ans.length, (ans.length ? Math.round(ok * 100 / ans.length) + '%' : '—'), ivs];
    });
    const csv = '\ufeff' + [header].concat(rows).map(function (r) {
      return r.map(function (c) { return '"' + String(c == null ? '' : c).replace(/"/g, '""') + '"'; }).join(',');
    }).join('\r\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = '学员列表_' + U.dayKey(U.now()) + '.csv';
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    setTimeout(function () { URL.revokeObjectURL(a.href); }, 1000);
  }

  function openResetPwdModal(stu) {
    formModal({
      title: '重置密码 · ' + esc(stu.nickname),
      width: 440,
      submitText: '重置密码',
      fields: [
        { name: 'p1', label: '新密码', type: 'password', required: true, full: true, hint: '6～20 位，至少包含字母和数字' },
        { name: 'p2', label: '确认新密码', type: 'password', required: true, full: true }
      ],
      onSubmit: function (v) {
        if (!PW_RE.test(v.p1)) return '新密码需为 6～20 位，且至少包含字母和数字';
        if (v.p1 !== v.p2) return '两次输入的新密码不一致';
        stu.password = v.p1;
        Store.save();
        logAct('学员管理', '重置密码', '学员 ' + stu.phone + ' ' + stu.nickname);
        toast('密码已重置，请将新密码告知学员', 'ok');
        refresh();
      }
    });
  }

  route(/^\/admin\/students$/, function () {
    if (!can('student', 'view')) { adminShell('student', '学员管理', noPerm()); return; }
    const state = S.student;
    let list = DB.students.slice();
    if (state.q) list = list.filter(function (s) { return s.phone.indexOf(state.q) >= 0 || s.nickname.indexOf(state.q) >= 0; });
    if (state.status) list = list.filter(function (s) { return s.status === state.status; });
    if (state.from) list = list.filter(function (s) { return U.dayKey(s.createdAt) >= state.from; });
    if (state.to) list = list.filter(function (s) { return U.dayKey(s.createdAt) <= state.to; });
    list.sort(function (a, b) { return new Date(b.createdAt) - new Date(a.createdAt); });
    const res = pageSlice(list, state.page, 10);
    const rows = res.items.map(function (s) {
      const av = s.avatarImg ? '<span class="avatar avatar-sm"><img src="' + esc(s.avatarImg) + '" alt=""></span>' : '<span class="avatar avatar-sm tone-' + (s.avatarTone || 1) + '">' + esc(s.avatarEmoji || '🙂') + '</span>';
      return '<tr><td><div style="display:flex;align-items:center;gap:9px">' + av + '<b>' + esc(s.nickname) + '</b></div></td>' +
        '<td>' + esc(s.phone) + '</td><td>' + enableBadge(s.status) + '</td><td>' + U.fmtDT(s.createdAt) + '</td><td>' + U.fmtDT(s.lastLoginAt) + '</td>' +
        '<td class="ops"><a class="btn sm ghost" href="#/admin/students/' + s.id + '">详情</a>' +
        (can('student', 'toggle') ? '<button class="btn sm ghost" data-toggle="' + s.id + '" type="button">' + (s.status === 'on' ? '禁用' : '启用') + '</button>' : '') +
        (can('student', 'reset') ? '<button class="btn sm ghost" data-reset="' + s.id + '" type="button">重置密码</button>' : '') +
        '</td></tr>';
    }).join('');
    const content =
      pageHd('学员管理', '查看学员信息与学习、刷题、面试记录；可启用 / 禁用账号、重置密码、导出列表',
        can('student', 'export') ? '<button class="btn outline" id="btn-export" type="button">' + icon('download', 15) + ' 导出当前筛选结果（' + list.length + ' 条）</button>' : '') +
      '<div class="card"><div class="toolbar pad">' +
      '<input class="input" id="f-q" placeholder="搜索手机号 / 昵称" value="' + esc(state.q) + '" style="width:200px">' +
      '<select class="select" id="f-status"><option value="">全部状态</option><option value="on" ' + (state.status === 'on' ? 'selected' : '') + '>启用</option><option value="off" ' + (state.status === 'off' ? 'selected' : '') + '>禁用</option></select>' +
      '<span class="muted sm">注册时间</span><input class="input" type="date" id="f-from" value="' + esc(state.from) + '" style="width:150px"><span class="muted sm">至</span><input class="input" type="date" id="f-to" value="' + esc(state.to) + '" style="width:150px">' +
      '<button class="btn" id="f-go" type="button">' + icon('search', 15) + ' 查询</button></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>学员</th><th>手机号</th><th>状态</th><th>注册时间</th><th>最近登录</th><th style="width:250px">操作</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="6"><div class="empty">暂无符合条件的学员</div></td></tr>') + '</tbody></table></div>' + pagerHtml(res) + '</div>';
    adminShell('student', '学员管理', content);
    function readFilters() {
      state.q = document.getElementById('f-q').value.trim();
      state.status = document.getElementById('f-status').value;
      state.from = document.getElementById('f-from').value;
      state.to = document.getElementById('f-to').value;
    }
    const doSearch = function () { readFilters(); state.page = 1; refresh(); };
    document.getElementById('f-go').onclick = doSearch;
    document.getElementById('f-q').onkeydown = function (e) { if (e.key === 'Enter') doSearch(); };
    document.getElementById('f-status').onchange = doSearch;
    document.getElementById('f-from').onchange = doSearch;
    document.getElementById('f-to').onchange = doSearch;
    bindPager(document.getElementById('app'), state);
    const exportBtn = document.getElementById('btn-export');
    if (exportBtn) exportBtn.onclick = function () {
      exportStudents(list);
      logAct('学员管理', '导出', '学员列表（' + list.length + ' 条）');
      toast('已导出 CSV 文件（' + list.length + ' 条）', 'ok');
    };
    $$('[data-toggle]').forEach(function (b) {
      b.onclick = function () {
        const stu = DB.students.find(function (x) { return x.id === b.dataset.toggle; });
        if (!stu) return;
        const toOff = stu.status === 'on';
        const doIt = function () {
          stu.status = toOff ? 'off' : 'on';
          logAct('学员管理', toOff ? '禁用' : '启用', '学员 ' + stu.phone + ' ' + stu.nickname);
          Store.save();
          toast('已' + (toOff ? '禁用' : '启用') + '学员「' + stu.nickname + '」', 'ok');
          refresh();
        };
        if (toOff) U.confirm('禁用后该学员将无法登录，且已登录的会话会立即失效。确定禁用学员「' + esc(stu.nickname) + '」吗？', { okText: '禁用', danger: true, onOk: doIt });
        else doIt();
      };
    });
    $$('[data-reset]').forEach(function (b) {
      b.onclick = function () {
        const stu = DB.students.find(function (x) { return x.id === b.dataset.reset; });
        if (stu) openResetPwdModal(stu);
      };
    });
  }, { auth: 'admin', title: '学员管理' });

  function adminReportHtml(iv) {
    const sub = subjectById(iv.subjectId);
    if (iv.status !== 'done') {
      let msg = '';
      if (iv.status === 'failed') msg = '评分失败：' + (iv.failReason || '—') + '（学员可在学员端「面试记录」中点击「重新评分」）';
      else if (iv.status === 'scoring') msg = 'AI 评分中，报告尚未生成。';
      else if (iv.status === 'ongoing') msg = '面试进行中，学员尚未提交。';
      else msg = '该场面试已过期未完成，无面试报告。';
      return '<div class="empty-box" style="border:none;box-shadow:none;padding:26px 8px"><span class="big">📄</span><div>' + esc(msg) + '</div></div>';
    }
    return '<div class="report-top" style="margin-bottom:6px">' +
      '<div class="score-box" style="min-width:160px;padding:14px 18px"><div class="score-circle" style="--p:' + iv.score + ';width:96px;height:96px"><div class="score-num" style="font-size:26px">' + iv.score + '</div><div class="score-lbl">总分</div></div><span class="grade-badge grade-' + gradeClass(iv.grade) + '">' + esc(iv.grade) + '</span></div>' +
      '<div class="card card-pad report-summary"><h3>' + icon('sparkles', 18) + ' 综合评语与学习建议</h3><p>' + esc(iv.summary || '') + '</p>' +
      '<div class="muted sm">学科：' + esc(sub ? sub.name : '—') + ' · 开始 ' + U.fmtDT(iv.startedAt) + ' · 提交 ' + U.fmtDT(iv.submittedAt) + '</div></div></div>' +
      (iv.details || []).map(function (d, i) {
        const q = DB.interviewQuestions.find(function (x) { return x.id === d.qid; }) || {};
        return '<div class="card d-item" style="box-shadow:none"><div class="d-head"><div class="d-q"><span class="badge indigo">第 ' + (i + 1) + ' 题</span><span>' + esc(q.content || '（题目已删除）') + '</span></div><div class="d-score">' + d.score + '<small>分</small></div></div>' +
          '<div class="d-row"><span class="fb-k">学员回答</span><div class="pre muted-box">' + esc(d.answer || '（未作答）') + '</div></div>' +
          '<div class="d-row"><span class="fb-k">AI 点评</span><div>' + esc(d.comment || '') + '</div></div>' +
          '<div class="d-row"><span class="fb-k">参考答案要点</span><div class="pre">' + esc(d.reference || q.reference || '') + '</div></div></div>';
      }).join('');
  }

  route(/^\/admin\/students\/([^\/]+)$/, function (ctx) {
    if (!can('student', 'view')) { adminShell('student', '学员详情', noPerm()); return; }
    const stu = DB.students.find(function (x) { return x.id === decodeURIComponent(ctx.params[0]); });
    if (!stu) { adminShell('student', '学员详情', pageHd('学员详情', '') + '<div class="card"><div class="empty">学员不存在</div></div>'); return; }
    const av = stu.avatarImg ? '<span class="avatar avatar-lg"><img src="' + esc(stu.avatarImg) + '" alt=""></span>' : '<span class="avatar avatar-lg tone-' + (stu.avatarTone || 1) + '">' + esc(stu.avatarEmoji || '🙂') + '</span>';
    const comps = DB.completions.filter(function (c) { return c.studentId === stu.id; }).sort(function (a, b) { return new Date(b.completedAt) - new Date(a.completedAt); });
    const ans = DB.answers.filter(function (a) { return a.studentId === stu.id; });
    const ok = ans.filter(function (a) { return a.result === 'correct'; }).length;
    const rate = ans.length ? Math.round(ok * 100 / ans.length) : 0;
    const prs = DB.practices.filter(function (p) { return p.studentId === stu.id && p.finishedAt; }).sort(function (a, b) { return new Date(b.finishedAt) - new Date(a.finishedAt); });
    const ivs = DB.interviews.filter(function (iv) { return iv.studentId === stu.id; }).sort(function (a, b) { return new Date(b.startedAt) - new Date(a.startedAt); });
    const wrongCnt = DB.wrongItems.filter(function (w) { return w.studentId === stu.id && w.status === 'active'; }).length;

    const compRows = comps.map(function (c) {
      const course = DB.courses.find(function (x) { return x.id === c.courseId; });
      const sg = course ? stageById(course.stageId) : null; const sub = sg ? subjectById(sg.subjectId) : null;
      return '<tr><td>' + esc(course ? course.name : '（课程已删除）') + '</td><td>' + esc(sub ? sub.name : '—') + ' / ' + esc(sg ? sg.name : '—') + '</td><td>' + U.fmtDT(c.completedAt) + '</td></tr>';
    }).join('');
    const prRows = prs.map(function (p) {
      const sg = p.stageId ? stageById(p.stageId) : null;
      return '<tr><td>' + (p.mode === 'wrong' ? '<span class="badge amber">错题重练</span>' : esc(sg ? sg.name : '练习')) + '</td><td>' + U.fmtDT(p.finishedAt) + '</td><td>' + p.total + '</td><td>' + p.correct + '</td><td>' + (p.total ? Math.round(p.correct * 100 / p.total) : 0) + '%</td></tr>';
    }).join('');
    const IV_STATUS = { ongoing: ['进行中', 'amber'], scoring: ['评分中', 'blue'], done: ['已完成', 'green'], failed: ['评分失败', 'red'], expired: ['已过期未完成', 'gray'] };
    const ivRows = ivs.map(function (iv) {
      const sub = subjectById(iv.subjectId); const sm = IV_STATUS[iv.status] || ['未知', 'gray'];
      return '<tr><td>' + esc(sub ? sub.name : '—') + '</td><td>' + U.fmtDT(iv.startedAt) + '</td><td><span class="badge ' + sm[1] + '">' + sm[0] + '</span></td>' +
        '<td>' + (iv.status === 'done' ? '<b>' + iv.score + '</b> 分 · ' + esc(iv.grade) : '—') + '</td>' +
        '<td class="ops"><button class="btn sm ghost" data-report="' + iv.id + '" type="button">' + (iv.status === 'done' ? '查看报告' : '查看详情') + '</button></td></tr>';
    }).join('');

    const content =
      '<div class="page-hd"><div><a class="link muted" href="#/admin/students">← 学员管理</a><h1 style="margin-top:4px">学员详情</h1></div>' +
      '<div style="display:flex;gap:8px;flex-wrap:wrap">' +
      (can('student', 'toggle') ? '<button class="btn ' + (stu.status === 'on' ? 'outline danger-text' : 'primary') + '" id="dt-toggle" type="button">' + (stu.status === 'on' ? '禁用账号' : '启用账号') + '</button>' : '') +
      (can('student', 'reset') ? '<button class="btn outline" id="dt-reset" type="button">重置密码</button>' : '') +
      '</div></div>' +
      '<div class="card card-pad" style="margin-bottom:16px"><div style="display:flex;gap:16px;align-items:center;flex-wrap:wrap">' + av +
      '<div style="flex:1;min-width:220px"><div style="font-size:19px;font-weight:800">' + esc(stu.nickname) + ' ' + enableBadge(stu.status) + '</div>' +
      '<div class="kv"><span class="k">手机号</span><span>' + esc(stu.phone) + '</span></div>' +
      '<div class="kv"><span class="k">注册时间</span><span>' + U.fmtDT(stu.createdAt) + '</span></div>' +
      '<div class="kv"><span class="k">最近登录</span><span>' + U.fmtDT(stu.lastLoginAt) + '</span></div></div>' +
      '<div class="rec-stats" style="flex:1.2;min-width:260px;margin:0;grid-template-columns:repeat(4,1fr)">' +
      '<div class="stat-mini"><div class="label">已学完课程</div><div class="value">' + comps.length + '</div></div>' +
      '<div class="stat-mini"><div class="label">刷题作答</div><div class="value">' + ans.length + '</div></div>' +
      '<div class="stat-mini"><div class="label">正确率</div><div class="value">' + rate + '<small>%</small></div></div>' +
      '<div class="stat-mini"><div class="label">当前错题</div><div class="value">' + wrongCnt + '</div></div>' +
      '</div></div></div>' +
      '<div class="card" style="margin-bottom:16px"><div class="toolbar pad"><b style="font-size:15px">学习完成记录（' + comps.length + '）</b></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>课程</th><th>学科 / 阶段</th><th>完成时间</th></tr></thead><tbody>' + (compRows || '<tr><td colspan="3"><div class="empty">暂无学习完成记录</div></td></tr>') + '</tbody></table></div></div>' +
      '<div class="card" style="margin-bottom:16px"><div class="toolbar pad"><b style="font-size:15px">刷题情况 · 累计作答 ' + ans.length + ' 次，答对 ' + ok + ' 次，正确率 ' + rate + '%</b></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>练习</th><th>完成时间</th><th>题数</th><th>答对</th><th>正确率</th></tr></thead><tbody>' + (prRows || '<tr><td colspan="5"><div class="empty">暂无已完成的练习记录</div></td></tr>') + '</tbody></table></div></div>' +
      '<div class="card"><div class="toolbar pad"><b style="font-size:15px">面试记录（' + ivs.length + '）</b></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>学科</th><th>开始时间</th><th>状态</th><th>结果</th><th style="width:130px">操作</th></tr></thead><tbody>' + (ivRows || '<tr><td colspan="5"><div class="empty">暂无面试记录</div></td></tr>') + '</tbody></table></div></div>';
    adminShell('student', '学员详情 · ' + stu.nickname, content);

    const tgl = document.getElementById('dt-toggle');
    if (tgl) tgl.onclick = function () {
      const toOff = stu.status === 'on';
      const doIt = function () {
        stu.status = toOff ? 'off' : 'on';
        logAct('学员管理', toOff ? '禁用' : '启用', '学员 ' + stu.phone + ' ' + stu.nickname);
        Store.save();
        toast('已' + (toOff ? '禁用' : '启用') + '该学员', 'ok');
        refresh();
      };
      if (toOff) U.confirm('禁用后该学员将无法登录，且已登录的会话会立即失效。确定禁用吗？', { okText: '禁用', danger: true, onOk: doIt }); else doIt();
    };
    const rst = document.getElementById('dt-reset');
    if (rst) rst.onclick = function () { openResetPwdModal(stu); };
    $$('[data-report]').forEach(function (b) {
      b.onclick = function () {
        const iv = DB.interviews.find(function (x) { return x.id === b.dataset.report; });
        if (!iv) return;
        const sub = subjectById(iv.subjectId);
        U.openModal({
          title: '面试报告 · ' + (sub ? sub.name : ''), width: 760, body: adminReportHtml(iv),
          footer: '<button class="btn primary js-close" type="button">关闭</button>',
          onMount: function (el, close) { el.querySelector('.js-close').onclick = close; }
        });
      };
    });
  }, { auth: 'admin', title: '学员详情' });

  /* ========================================================
     系统用户管理
     ======================================================== */
  function openUserModal(id) {
    const cur = id ? DB.adminUsers.find(function (u) { return u.id === id; }) : null;
    const adm = Store.getAdmin();
    const roleOptions = DB.roles.map(function (r) { return { value: r.id, label: r.name + (r.builtin ? '（内置）' : '') }; });
    const fields = [];
    if (!cur) fields.push({ name: 'account', label: '账号', required: true, maxlength: 20, placeholder: '登录账号，创建后不可修改', hint: '仅允许字母、数字、下划线，3～20 位' });
    fields.push({ name: 'name', label: '姓名', required: true, maxlength: 20 });
    if (!cur) fields.push({ name: 'password', label: '初始密码', type: 'password', required: true, hint: '6～20 位，至少包含字母和数字' });
    fields.push({ name: 'roleIds', label: '角色（可多选，最终权限为各角色并集）', type: 'checks', full: true, required: true, options: roleOptions });
    fields.push({ name: 'status', label: '状态', type: 'select', options: [{ value: 'on', label: '启用' }, { value: 'off', label: '禁用' }], required: true });
    formModal({
      title: cur ? '编辑系统用户' : '新增系统用户', width: 600, fields: fields,
      values: cur ? { name: cur.name, roleIds: cur.roleIds.slice(), status: cur.status } : { name: '', password: '', roleIds: [], status: 'on' },
      onSubmit: function (v) {
        if (cur) {
          if (cur.builtin) {
            // 内置超管：角色锁定为超级管理员，避免误操作导致系统无人可管
            const superRole = DB.roles.find(function (r) { return r.builtin; });
            cur.name = v.name;
            cur.status = 'on';
            if (superRole && cur.roleIds.indexOf(superRole.id) < 0) cur.roleIds = [superRole.id];
          } else {
            if (cur.id === adm.id && v.status !== 'on') return '不能禁用当前登录的账号';
            cur.name = v.name; cur.roleIds = v.roleIds; cur.status = v.status;
          }
          logAct('系统用户管理', '编辑', '系统用户 ' + cur.account);
        } else {
          if (!/^[A-Za-z0-9_]{3,20}$/.test(v.account)) return '账号仅允许字母、数字、下划线，3～20 位';
          if (DB.adminUsers.some(function (u) { return u.account === v.account; })) return '账号已存在';
          if (!PW_RE.test(v.password)) return '初始密码需为 6～20 位，且至少包含字母和数字';
          DB.adminUsers.push({ id: U.uid('u'), account: v.account, password: v.password, name: v.name, roleIds: v.roleIds, status: v.status, builtin: false, createdAt: U.now(), lastLoginAt: null });
          logAct('系统用户管理', '新增', '系统用户 ' + v.account);
        }
        Store.save();
        toast('系统用户已保存', 'ok');
        refresh();
      }
    });
  }

  function openResetAdminPwdModal(u) {
    formModal({
      title: '重置密码 · ' + esc(u.name), width: 440, submitText: '重置密码',
      fields: [
        { name: 'p1', label: '新密码', type: 'password', required: true, full: true, hint: '6～20 位，至少包含字母和数字' },
        { name: 'p2', label: '确认新密码', type: 'password', required: true, full: true }
      ],
      onSubmit: function (v) {
        if (!PW_RE.test(v.p1)) return '新密码需为 6～20 位，且至少包含字母和数字';
        if (v.p1 !== v.p2) return '两次输入的新密码不一致';
        u.password = v.p1;
        Store.save();
        logAct('系统用户管理', '重置密码', '系统用户 ' + u.account);
        toast('密码已重置', 'ok');
        refresh();
      }
    });
  }

  route(/^\/admin\/users$/, function () {
    if (!can('user', 'view')) { adminShell('user', '系统用户管理', noPerm()); return; }
    const state = S.user;
    const adm = Store.getAdmin();
    let list = DB.adminUsers.slice();
    if (state.q) list = list.filter(function (u) { return u.account.indexOf(state.q) >= 0 || u.name.indexOf(state.q) >= 0; });
    const rows = list.map(function (u) {
      const rn = u.roleIds.map(function (rid) { const r = DB.roles.find(function (x) { return x.id === rid; }); return r ? r.name : ''; }).filter(Boolean);
      return '<tr><td><b>' + esc(u.account) + '</b>' + (u.builtin ? ' <span class="badge indigo">内置</span>' : '') + (u.id === adm.id ? ' <span class="badge gray">当前登录</span>' : '') + '</td>' +
        '<td>' + esc(u.name) + '</td><td>' + (rn.length ? rn.map(function (n) { return '<span class="badge purple">' + esc(n) + '</span>'; }).join(' ') : '<span class="badge red">未分配角色</span>') + '</td>' +
        '<td>' + enableBadge(u.status) + '</td><td>' + U.fmtDT(u.createdAt) + '</td>' +
        '<td class="ops">' +
        (can('user', 'edit') ? '<button class="btn sm ghost" data-edit="' + u.id + '" type="button">编辑</button>' : '') +
        (can('user', 'toggle') && u.id !== adm.id && !u.builtin ? '<button class="btn sm ghost" data-toggle="' + u.id + '" type="button">' + (u.status === 'on' ? '禁用' : '启用') + '</button>' : '') +
        (can('user', 'reset') ? '<button class="btn sm ghost" data-reset="' + u.id + '" type="button">重置密码</button>' : '') +
        (can('user', 'delete') && !u.builtin && u.id !== adm.id ? '<button class="btn sm ghost danger-text" data-del="' + u.id + '" type="button">删除</button>' : '') +
        '</td></tr>';
    }).join('');
    const content =
      pageHd('系统用户管理', '后台人员使用独立账号体系，与学员账号相互隔离；系统用户权限为其所有角色权限的并集', can('user', 'add') ? '<button class="btn primary" id="btn-add-user" type="button">' + icon('plus', 16) + ' 新增系统用户</button>' : '') +
      '<div class="card"><div class="toolbar pad"><input class="input" id="f-q" placeholder="搜索账号 / 姓名" value="' + esc(state.q) + '" style="width:220px"><button class="btn" id="f-go" type="button">' + icon('search', 15) + ' 查询</button></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>账号</th><th>姓名</th><th>角色</th><th>状态</th><th>创建时间</th><th style="width:280px">操作</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="6"><div class="empty">暂无数据</div></td></tr>') + '</tbody></table></div></div>';
    adminShell('user', '系统用户管理', content);
    const doSearch = function () { state.q = document.getElementById('f-q').value.trim(); refresh(); };
    document.getElementById('f-go').onclick = doSearch;
    document.getElementById('f-q').onkeydown = function (e) { if (e.key === 'Enter') doSearch(); };
    const addBtn = document.getElementById('btn-add-user');
    if (addBtn) addBtn.onclick = function () { openUserModal(null); };
    $$('[data-edit]').forEach(function (b) { b.onclick = function () { openUserModal(b.dataset.edit); }; });
    $$('[data-toggle]').forEach(function (b) {
      b.onclick = function () {
        const u = DB.adminUsers.find(function (x) { return x.id === b.dataset.toggle; });
        if (!u) return;
        u.status = u.status === 'on' ? 'off' : 'on';
        logAct('系统用户管理', u.status === 'on' ? '启用' : '禁用', '系统用户 ' + u.account);
        Store.save();
        toast('已' + (u.status === 'on' ? '启用' : '禁用') + '系统用户「' + u.account + '」', 'ok');
        refresh();
      };
    });
    $$('[data-reset]').forEach(function (b) {
      b.onclick = function () {
        const u = DB.adminUsers.find(function (x) { return x.id === b.dataset.reset; });
        if (u) openResetAdminPwdModal(u);
      };
    });
    $$('[data-del]').forEach(function (b) {
      b.onclick = function () {
        const u = DB.adminUsers.find(function (x) { return x.id === b.dataset.del; });
        if (!u) return;
        if (u.builtin) { toast('内置超级管理员不可删除', 'warn'); return; }
        if (u.id === adm.id) { toast('不能删除当前登录的账号', 'warn'); return; }
        U.confirm('确定删除系统用户「' + esc(u.name) + '（' + esc(u.account) + '）」吗？', {
          okText: '删除', danger: true,
          onOk: function () { DB.adminUsers = DB.adminUsers.filter(function (x) { return x.id !== u.id; }); logAct('系统用户管理', '删除', '系统用户 ' + u.account); Store.save(); toast('已删除', 'ok'); refresh(); }
        });
      };
    });
  }, { auth: 'admin', title: '系统用户管理' });

  /* ========================================================
     角色管理（RBAC）
     ======================================================== */
  function openRoleModal(id) {
    const cur = id ? DB.roles.find(function (r) { return r.id === id; }) : null;
    formModal({
      title: cur ? '编辑角色' : '新增角色', width: 480, submitText: cur ? '保存' : '创建角色',
      fields: [
        { name: 'name', label: '角色名称', required: true, full: true, maxlength: 20 },
        { name: 'desc', label: '描述', type: 'textarea', rows: 2, full: true }
      ],
      values: cur ? cur : { name: '', desc: '' },
      onSubmit: function (v) {
        if (DB.roles.some(function (r) { return r.name === v.name && (!cur || r.id !== cur.id); })) return '角色名称已存在';
        if (cur) {
          cur.name = v.name; cur.desc = v.desc;
          logAct('角色管理', '编辑', '角色「' + cur.name + '」');
        } else {
          DB.roles.push({ id: U.uid('role'), name: v.name, desc: v.desc, builtin: false, perms: [] });
          logAct('角色管理', '新增', '角色「' + v.name + '」');
          toast('角色已创建，请继续为其配置权限', 'ok');
        }
        Store.save();
        if (cur) toast('角色已保存', 'ok');
        refresh();
      }
    });
  }

  function openPermModal(roleId) {
    const role = DB.roles.find(function (r) { return r.id === roleId; });
    if (!role) return;
    const isSuper = role.builtin || (role.perms || []).indexOf('*') >= 0;
    const has = function (p) { return isSuper || (role.perms || []).indexOf(p) >= 0; };
    const body = (isSuper ? '<div class="tips-card" style="margin:0 0 14px"><h4>内置角色</h4><div class="sm" style="color:var(--ink-2)">超级管理员拥有全部后台权限，不可修改或删除。</div></div>' : '') +
      Store.PERM_DEFS.map(function (mod) {
        return '<div class="perm-group"><h4>' + esc(mod.name) + '</h4><div class="checks">' + mod.actions.map(function (a) {
          return '<label class="chk"><input type="checkbox" data-perm="' + mod.key + ':' + a + '" ' + (has(mod.key + ':' + a) ? 'checked' : '') + ' ' + (isSuper ? 'disabled' : '') + '><span>' + esc(Store.actionLabel(mod.key, a)) + '</span></label>';
        }).join('') + '</div></div>';
      }).join('');
    U.openModal({
      title: '配置权限 · ' + role.name, width: 760, body: body,
      footer: '<button class="btn ghost js-cancel" type="button">关闭</button>' + (isSuper ? '' : '<button class="btn primary js-save" type="button">保存权限</button>'),
      onMount: function (el, close) {
        el.querySelector('.js-cancel').onclick = close;
        const saveBtn = el.querySelector('.js-save');
        if (saveBtn) saveBtn.onclick = function () {
          const perms = $$('input[data-perm]:checked', el).map(function (x) { return x.dataset.perm; });
          role.perms = perms;
          logAct('角色管理', '配置权限', '角色「' + role.name + '」（' + perms.length + ' 项权限）');
          Store.save();
          toast('权限已保存', 'ok');
          close();
          refresh();
        };
      }
    });
  }

  route(/^\/admin\/roles$/, function () {
    if (!can('role', 'view')) { adminShell('role', '角色管理', noPerm()); return; }
    const rows = DB.roles.map(function (r) {
      const userCnt = DB.adminUsers.filter(function (u) { return u.roleIds.indexOf(r.id) >= 0; }).length;
      const permDesc = (r.perms || []).indexOf('*') >= 0 ? '全部权限' : ((r.perms || []).length ? '已配置 ' + r.perms.length + ' 项权限' : '未配置任何权限');
      return '<tr><td><b>' + esc(r.name) + '</b>' + (r.builtin ? ' <span class="badge indigo">内置</span>' : '') + '<div class="muted sm">' + esc(r.desc || '') + '</div></td>' +
        '<td>' + permDesc + '</td><td>' + userCnt + '</td>' +
        '<td class="ops">' +
        (can('role', 'perm') ? '<button class="btn sm ghost" data-perm="' + r.id + '" type="button">' + (r.builtin ? '查看权限' : '配置权限') + '</button>' : '') +
        (!r.builtin && can('role', 'edit') ? '<button class="btn sm ghost" data-edit="' + r.id + '" type="button">编辑</button>' : '') +
        (!r.builtin && can('role', 'delete') ? '<button class="btn sm ghost danger-text" data-del="' + r.id + '" type="button">删除</button>' : '') +
        '</td></tr>';
    }).join('');
    const content =
      pageHd('角色管理', '基于角色的访问控制（RBAC）：按「模块菜单 + 操作功能点」为角色勾选权限，系统用户可绑定多个角色', can('role', 'add') ? '<button class="btn primary" id="btn-add-role" type="button">' + icon('plus', 16) + ' 新增角色</button>' : '') +
      '<div class="card"><div class="table-wrap"><table class="table"><thead><tr><th style="width:300px">角色</th><th>权限概况</th><th>关联用户数</th><th style="width:260px">操作</th></tr></thead>' +
      '<tbody>' + rows + '</tbody></table></div></div>';
    adminShell('role', '角色管理', content);
    const addBtn = document.getElementById('btn-add-role');
    if (addBtn) addBtn.onclick = function () { openRoleModal(null); };
    $$('[data-perm]').forEach(function (b) { b.onclick = function () { openPermModal(b.dataset.perm); }; });
    $$('[data-edit]').forEach(function (b) { b.onclick = function () { openRoleModal(b.dataset.edit); }; });
    $$('[data-del]').forEach(function (b) {
      b.onclick = function () {
        const r = DB.roles.find(function (x) { return x.id === b.dataset.del; });
        if (!r) return;
        if (r.builtin) { toast('内置角色不可删除', 'warn'); return; }
        const userCnt = DB.adminUsers.filter(function (u) { return u.roleIds.indexOf(r.id) >= 0; }).length;
        if (userCnt > 0) { toast('仍有 ' + userCnt + ' 个系统用户绑定了该角色，请先解除绑定后再删除', 'warn'); return; }
        U.confirm('确定删除角色「' + esc(r.name) + '」吗？', {
          okText: '删除', danger: true,
          onOk: function () { DB.roles = DB.roles.filter(function (x) { return x.id !== r.id; }); logAct('角色管理', '删除', '角色「' + r.name + '」'); Store.save(); toast('已删除', 'ok'); refresh(); }
        });
      };
    });
  }, { auth: 'admin', title: '角色管理' });

  /* ========================================================
     操作日志
     ======================================================== */
  route(/^\/admin\/logs$/, function () {
    if (!can('log', 'view')) { adminShell('log', '操作日志', noPerm()); return; }
    const state = S.log;
    let list = DB.logs.slice().sort(function (a, b) { return new Date(b.at) - new Date(a.at); });
    if (state.q) list = list.filter(function (l) { return l.operatorAccount.indexOf(state.q) >= 0 || l.operatorName.indexOf(state.q) >= 0 || l.target.indexOf(state.q) >= 0; });
    if (state.module) list = list.filter(function (l) { return l.module === state.module; });
    if (state.action) list = list.filter(function (l) { return l.action === state.action; });
    if (state.from) list = list.filter(function (l) { return U.dayKey(l.at) >= state.from; });
    if (state.to) list = list.filter(function (l) { return U.dayKey(l.at) <= state.to; });
    const res = pageSlice(list, state.page, 12);
    const rows = res.items.map(function (l) {
      return '<tr><td style="white-space:nowrap">' + U.fmtDT(l.at) + '</td>' +
        '<td><b>' + esc(l.operatorName) + '</b><div class="muted sm">' + esc(l.operatorAccount) + '</div></td>' +
        '<td>' + esc(l.module) + '</td><td>' + esc(l.action) + '</td><td>' + esc(l.target || '—') + '</td>' +
        '<td>' + (l.result === '成功' ? '<span class="badge green">成功</span>' : '<span class="badge red">失败</span>') + '</td><td class="muted sm">' + esc(l.ip || '—') + '</td></tr>';
    }).join('');
    const content =
      pageHd('操作日志', '记录后台登录（成功 / 失败）与全部写操作，日志只读不可修改或删除') +
      '<div class="card"><div class="toolbar pad">' +
      '<input class="input" id="f-q" placeholder="操作人 / 操作对象" value="' + esc(state.q) + '" style="width:180px">' +
      '<select class="select" id="f-module"><option value="">全部模块</option>' + LOG_MODULES.map(function (m) { return '<option value="' + m + '" ' + (state.module === m ? 'selected' : '') + '>' + m + '</option>'; }).join('') + '</select>' +
      '<select class="select" id="f-action"><option value="">全部操作类型</option>' + LOG_ACTIONS.map(function (a) { return '<option value="' + a + '" ' + (state.action === a ? 'selected' : '') + '>' + a + '</option>'; }).join('') + '</select>' +
      '<span class="muted sm">时间</span><input class="input" type="date" id="f-from" value="' + esc(state.from) + '" style="width:150px"><span class="muted sm">至</span><input class="input" type="date" id="f-to" value="' + esc(state.to) + '" style="width:150px">' +
      '<button class="btn" id="f-go" type="button">' + icon('search', 15) + ' 查询</button></div>' +
      '<div class="table-wrap"><table class="table"><thead><tr><th>操作时间</th><th>操作人</th><th>模块</th><th>操作类型</th><th>操作对象</th><th>结果</th><th>IP</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="7"><div class="empty">暂无符合条件的日志</div></td></tr>') + '</tbody></table></div>' + pagerHtml(res) + '</div>';
    adminShell('log', '操作日志', content);
    const doSearch = function () {
      state.q = document.getElementById('f-q').value.trim();
      state.module = document.getElementById('f-module').value;
      state.action = document.getElementById('f-action').value;
      state.from = document.getElementById('f-from').value;
      state.to = document.getElementById('f-to').value;
      state.page = 1;
      refresh();
    };
    document.getElementById('f-go').onclick = doSearch;
    document.getElementById('f-q').onkeydown = function (e) { if (e.key === 'Enter') doSearch(); };
    ['f-module', 'f-action', 'f-from', 'f-to'].forEach(function (id) { document.getElementById(id).onchange = doSearch; });
    bindPager(document.getElementById('app'), state);
  }, { auth: 'admin', title: '操作日志' });

})();
