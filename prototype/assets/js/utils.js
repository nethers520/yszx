/* ==========================================================
   云枢智学 · 通用工具（转义、提示、弹窗、图标、时间格式化、路由注册）
   ========================================================== */
(function () {
  const U = {};

  U.esc = function (s) {
    return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  };

  U.$ = function (sel, root) { return (root || document).querySelector(sel); };
  U.$$ = function (sel, root) { return Array.from((root || document).querySelectorAll(sel)); };

  U.uid = function (p) {
    return (p || 'id') + '_' + Math.random().toString(36).slice(2, 8) + Date.now().toString(36).slice(-3);
  };
  U.now = function () { return new Date().toISOString(); };

  /* ---------- 日期 ---------- */
  const pad = function (n) { return String(n).padStart(2, '0'); };
  U.pad = pad;
  U.fmtD = function (iso) {
    if (!iso) return '—';
    const d = new Date(iso);
    return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
  };
  U.fmtDT = function (iso) {
    if (!iso) return '—';
    const d = new Date(iso);
    return U.fmtD(iso) + ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes());
  };
  U.fmtT = function (iso) {
    if (!iso) return '—';
    const d = new Date(iso);
    return pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds());
  };
  U.fmtMD = function (iso) {
    const d = new Date(iso);
    return (d.getMonth() + 1) + '/' + d.getDate();
  };
  U.dayKey = function (iso) {
    const d = new Date(iso);
    return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
  };
  U.daysAgo = function (n, h, m) {
    const d = new Date();
    d.setDate(d.getDate() - n);
    d.setHours(h == null ? 10 : h, m == null ? 0 : m, 0, 0);
    return d.toISOString();
  };
  U.hoursAgo = function (h) { return new Date(Date.now() - h * 3600 * 1000).toISOString(); };
  U.minsAgo = function (m) { return new Date(Date.now() - m * 60 * 1000).toISOString(); };

  U.maskPhone = function (p) {
    if (!p) return '';
    return p.length >= 7 ? p.slice(0, 3) + '****' + p.slice(7) : p;
  };
  U.truncate = function (s, n) {
    s = String(s == null ? '' : s);
    return s.length > n ? s.slice(0, n) + '…' : s;
  };
  U.debounce = function (fn, ms) {
    let t;
    return function () {
      const a = arguments, c = this;
      clearTimeout(t);
      t = setTimeout(function () { fn.apply(c, a); }, ms);
    };
  };

  /* ---------- Hash 路由 ---------- */
  U.parseHash = function () {
    const raw = (location.hash || '').replace(/^#/, '') || '/';
    const idx = raw.indexOf('?');
    const path = idx >= 0 ? raw.slice(0, idx) : raw;
    const qs = idx >= 0 ? raw.slice(idx + 1) : '';
    const query = {};
    new URLSearchParams(qs).forEach(function (v, k) { query[k] = v; });
    return { path: path || '/', query: query };
  };

  /* ---------- 路由注册表（供各业务脚本注册，由 app.js 统一调度） ---------- */
  window.ROUTES = [];
  window.route = function (pattern, handler, meta) {
    window.ROUTES.push({ pattern: pattern, handler: handler, meta: meta || {} });
  };

  /* ---------- Toast ---------- */
  U.toast = function (msg, type) {
    const root = document.getElementById('toast-root');
    if (!root) return;
    const el = document.createElement('div');
    el.className = 'toast ' + (type || 'info');
    el.textContent = msg;
    root.appendChild(el);
    setTimeout(function () {
      el.classList.add('out');
      setTimeout(function () { el.remove(); }, 280);
    }, 2400);
  };

  /* ---------- 弹窗 ---------- */
  let modalKeyHandler = null;
  U.closeModal = function () {
    const mr = document.getElementById('modal-root');
    if (mr) mr.innerHTML = '';
    if (modalKeyHandler) {
      document.removeEventListener('keydown', modalKeyHandler);
      modalKeyHandler = null;
    }
  };
  U.openModal = function (opts) {
    U.closeModal();
    const width = opts.width || 560;
    const mr = document.getElementById('modal-root');
    mr.innerHTML = '<div class="modal-mask"><div class="modal" role="dialog" style="max-width:' + width + 'px">' +
      '<div class="modal-hd"><h3>' + U.esc(opts.title || '') + '</h3><button class="icon-btn js-modal-x" type="button" aria-label="关闭">' + U.icon('x') + '</button></div>' +
      '<div class="modal-bd">' + (opts.body || '') + '</div>' +
      (opts.footer ? '<div class="modal-ft">' + opts.footer + '</div>' : '') +
      '</div></div>';
    const mask = mr.querySelector('.modal-mask');
    const close = U.closeModal;
    mask.addEventListener('mousedown', function (e) { if (e.target === mask) close(); });
    mr.querySelector('.js-modal-x').onclick = close;
    modalKeyHandler = function (e) { if (e.key === 'Escape') close(); };
    document.addEventListener('keydown', modalKeyHandler);
    if (opts.onMount) opts.onMount(mr.querySelector('.modal'), close);
    return { el: mr.querySelector('.modal'), close: close };
  };
  U.confirm = function (message, opts) {
    opts = opts || {};
    U.openModal({
      title: opts.title || '请确认',
      width: 430,
      body: '<div style="font-size:14px;line-height:1.8;color:var(--ink-2)">' + message + '</div>',
      footer: '<button class="btn ghost js-cancel" type="button">取消</button><button class="btn ' + (opts.danger ? 'danger' : 'primary') + ' js-ok" type="button">' + U.esc(opts.okText || '确定') + '</button>',
      onMount: function (el, close) {
        el.querySelector('.js-cancel').onclick = close;
        el.querySelector('.js-ok').onclick = function () { close(); if (opts.onOk) opts.onOk(); };
      }
    });
  };

  /* ---------- 图标（内联 SVG，无外部依赖） ---------- */
  const ICONS = {
    home: '<path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.5V21h14V9.5"/><path d="M9 21v-6h6v6"/>',
    flag: '<path d="M5 21V4"/><path d="M5 5h12l-2.5 4L17 13H5"/>',
    target: '<circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="5"/><circle cx="12" cy="12" r="1"/>',
    sparkles: '<path d="M12 3l1.8 4.7L18.5 9.5l-4.7 1.8L12 16l-1.8-4.7L5.5 9.5l4.7-1.8z"/><path d="M19 15l.9 2.1L22 18l-2.1.9L19 21l-.9-2.1L16 18l2.1-.9z"/>',
    book: '<path d="M4 5a2 2 0 0 1 2-2h13v16H6a2 2 0 0 0-2 2z"/><path d="M4 19a2 2 0 0 0 2 2h13"/>',
    clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
    message: '<path d="M21 12a8 8 0 0 1-11.6 7.1L4 20l1-4.6A8 8 0 1 1 21 12z"/>',
    chart: '<path d="M4 20V10"/><path d="M10 20V4"/><path d="M16 20v-7"/><path d="M21 20H3"/>',
    layers: '<path d="M12 3 3 8l9 5 9-5z"/><path d="M3 13l9 5 9-5"/>',
    video: '<rect x="3" y="5" width="14" height="14" rx="2"/><path d="M17 10l4-2v8l-4-2z"/>',
    list: '<path d="M8 6h13M8 12h13M8 18h13"/><path d="M3.5 6h.01M3.5 12h.01M3.5 18h.01"/>',
    clipboard: '<rect x="5" y="4" width="14" height="17" rx="2"/><path d="M9 4V3h6v1"/><path d="M9 10h6M9 14h6"/>',
    users: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20a6.5 6.5 0 0 1 13 0"/><path d="M16 4.6a3.5 3.5 0 0 1 0 6.8"/><path d="M17.5 13.6A6.5 6.5 0 0 1 21.5 20"/>',
    user: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
    shield: '<path d="M12 3l8 3v6c0 4.5-3.2 7.8-8 9-4.8-1.2-8-4.5-8-9V6z"/>',
    key: '<circle cx="8" cy="15" r="4"/><path d="M11 12l9-9M17 6l3 3M14 9l2 2"/>',
    fileText: '<path d="M6 3h8l4 4v14H6z"/><path d="M14 3v4h4"/><path d="M9 12h6M9 16h6"/>',
    logout: '<path d="M10 4H5v16h5"/><path d="M14 8l4 4-4 4"/><path d="M18 12H9"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    search: '<circle cx="11" cy="11" r="7"/><path d="M20 20l-3.5-3.5"/>',
    trash: '<path d="M4 7h16"/><path d="M9 7V4h6v3"/><path d="M6 7l1 13h10l1-13"/>',
    edit: '<path d="M4 20h4L19 9l-4-4L4 16z"/><path d="M13.5 6.5l4 4"/>',
    eye: '<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>',
    power: '<path d="M12 3v9"/><path d="M6.5 6.5a8 8 0 1 0 11 0"/>',
    refresh: '<path d="M20 11a8 8 0 0 0-14.5-3.5"/><path d="M4 4v4h4"/><path d="M4 13a8 8 0 0 0 14.5 3.5"/><path d="M20 20v-4h-4"/>',
    check: '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
    x: '<path d="M6 6l12 12M18 6 6 18"/>',
    play: '<path d="M8 5v14l11-7z" fill="currentColor" stroke="none"/>',
    upload: '<path d="M12 16V4"/><path d="M7 9l5-5 5 5"/><path d="M4 20h16"/>',
    download: '<path d="M12 4v12"/><path d="M7 11l5 5 5-5"/><path d="M4 20h16"/>',
    chevronLeft: '<path d="M15 5l-7 7 7 7"/>',
    chevronRight: '<path d="M9 5l7 7-7 7"/>',
    arrowRight: '<path d="M5 12h14M13 6l6 6-6 6"/>',
    award: '<circle cx="12" cy="9" r="6"/><path d="M8.5 14 7 21l5-3 5 3-1.5-7"/>',
    lock: '<rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V8a4 4 0 0 1 8 0v3"/>',
    dot: '<circle cx="12" cy="12" r="4" fill="currentColor" stroke="none"/>'
  };
  U.icon = function (name, size) {
    const s = size || 18;
    return '<svg class="ic" width="' + s + '" height="' + s + '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + (ICONS[name] || ICONS.dot) + '</svg>';
  };

  window.U = U;
})();
