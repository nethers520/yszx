/* ==========================================================
   云枢智学 · 应用入口（Hash 路由调度 + 原型 Portal 首页）
   ========================================================== */
(function () {
  const U = window.U, esc = U.esc, icon = U.icon, Store = window.Store;
  let lastPath = null;

  function landing() {
    document.getElementById('app').innerHTML =
      '<div class="landing">' +
      '<header class="landing-nav"><div class="brand"><span class="brand-logo">云</span><span class="brand-name">云枢智学</span></div><span class="badge indigo">可交互页面原型 v1.0</span></header>' +
      '<section class="landing-hero">' +
      '<h1>云枢智学 · 页面原型</h1>' +
      '<p>基于《需求文档 PRD》v1.0 制作的可交互前端原型：覆盖学员端（C 端）与管理后台（B 端）的核心流程。所有数据均为保存在本机浏览器中的演示数据，不涉及服务端逻辑；AI 批改与面试评分在原型中由本地规则模拟。</p>' +
      '<div class="entry-grid">' +
      '<a class="entry-card" href="#/student/home">' +
      '<div class="entry-ico tone-1">' + icon('flag', 26) + '</div>' +
      '<h2>学员端（C 端）</h2>' +
      '<p>学习路线与 B 站课程（标记已学完 / 进度）、学科 → 阶段刷题（四种题型 · 即时判定 · AI 批改简答）、错题本与错题重练、AI 面试与面试报告（含续答 / 失败重评）、学习记录、面试记录、个人信息。</p>' +
      '<div class="entry-go">进入学员端 →</div></a>' +
      '<a class="entry-card" href="#/admin/dashboard">' +
      '<div class="entry-ico tone-4">' + icon('chart', 26) + '</div>' +
      '<h2>管理后台（B 端）</h2>' +
      '<p>数据看板（指标卡片 + 7/30 天趋势图）、学科与阶段、学习路线（阶段编排）、B 站课程库、刷题题库、面试题库、学员管理（详情 / 禁用 / 重置密码 / 导出）、系统用户、RBAC 角色权限、操作日志。</p>' +
      '<div class="entry-go">进入管理后台 →</div></a>' +
      '</div>' +
      '<div class="demo-accounts">' +
      '<div><b>学员演示账号</b>13800138000 / 123456（已预置学习、刷题、错题与面试记录）</div>' +
      '<div><b>后台演示账号</b>admin / admin123（超级管理员） · yunying / yunying123（运营人员，无用户 / 角色 / 日志权限）</div>' +
      '</div>' +
      '</section></div>';
  }

  function render() {
    U.closeModal();
    const parsed = U.parseHash();
    const path = parsed.path;
    for (let i = 0; i < window.ROUTES.length; i++) {
      const r = window.ROUTES[i];
      const m = path.match(r.pattern);
      if (!m) continue;
      const meta = r.meta || {};
      if (meta.auth === 'student' && !Store.getStudent()) { location.hash = '#/student/login'; return; }
      if (meta.auth === 'admin' && !Store.getAdmin()) { location.hash = '#/admin/login'; return; }
      document.title = (meta.title ? meta.title + ' · ' : '') + '云枢智学';
      try {
        r.handler({ path: path, query: parsed.query, params: m.slice(1) });
      } catch (e) {
        console.error(e);
        document.getElementById('app').innerHTML = '<div class="empty-box" style="margin:40px auto;max-width:560px"><span class="big">😵</span><div>页面渲染出错：' + esc(e.message) + '</div><div class="actions"><a class="btn primary" href="#/">返回原型首页</a></div></div>';
      }
      if (path !== lastPath) { window.scrollTo(0, 0); lastPath = path; }
      return;
    }
    document.getElementById('app').innerHTML = '<div class="empty-box" style="margin:60px auto;max-width:520px"><span class="big">🧭</span><div>页面不存在：' + esc(path) + '</div><div class="actions"><a class="btn primary" href="#/">返回原型首页</a></div></div>';
  }

  route(/^\/$/, function () { landing(); }, { title: '页面原型' });

  window.App = { render: render };
  window.addEventListener('hashchange', render);
  render();
})();
