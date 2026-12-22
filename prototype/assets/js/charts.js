/* ==========================================================
   云枢智学 · 轻量 SVG 折线图（无第三方依赖）
   ========================================================== */
(function () {
  window.Charts = {
    line: function (container, labels, values, color) {
      if (typeof container === 'string') container = document.querySelector(container);
      if (!container) return;
      const W = 380, H = 200, P = { l: 32, r: 14, t: 14, b: 28 };
      const maxVal = Math.max.apply(null, values.concat([1]));
      const step = Math.max(1, Math.ceil(maxVal / 4));
      const niceMax = step * 4;
      const n = values.length;
      const x = function (i) { return n <= 1 ? P.l + (W - P.l - P.r) / 2 : P.l + i * (W - P.l - P.r) / (n - 1); };
      const y = function (v) { return P.t + (1 - v / niceMax) * (H - P.t - P.b); };

      let grid = '';
      for (let k = 0; k <= 4; k++) {
        const yy = P.t + k * (H - P.t - P.b) / 4;
        const val = Math.round(niceMax * (4 - k) / 4);
        grid += '<line x1="' + P.l + '" y1="' + yy + '" x2="' + (W - P.r) + '" y2="' + yy + '" stroke="#e2e8f0" stroke-width="1"' + (k === 4 ? '' : ' stroke-dasharray="3 3"') + '/>';
        grid += '<text x="' + (P.l - 6) + '" y="' + (yy + 4) + '" text-anchor="end" font-size="10" fill="#94a3b8">' + val + '</text>';
      }

      const stepX = Math.max(1, Math.ceil(n / 6));
      let xLabels = '';
      labels.forEach(function (lb, i) {
        if (i % stepX === 0 || i === n - 1) {
          xLabels += '<text x="' + x(i) + '" y="' + (H - 8) + '" text-anchor="middle" font-size="10" fill="#94a3b8">' + lb + '</text>';
        }
      });

      const pts = values.map(function (v, i) { return x(i).toFixed(1) + ',' + y(v).toFixed(1); }).join(' ');
      const area = P.l + ',' + (H - P.b) + ' ' + pts + ' ' + x(n - 1).toFixed(1) + ',' + (H - P.b);
      const gid = 'grad' + Math.random().toString(36).slice(2, 8);
      const dots = values.map(function (v, i) {
        return '<circle cx="' + x(i).toFixed(1) + '" cy="' + y(v).toFixed(1) + '" r="3" fill="#fff" stroke="' + color + '" stroke-width="2"><title>' + labels[i] + '：' + v + '</title></circle>';
      }).join('');

      container.innerHTML = '<svg viewBox="0 0 ' + W + ' ' + H + '" class="chart-svg" role="img">' +
        '<defs><linearGradient id="' + gid + '" x1="0" y1="0" x2="0" y2="1">' +
        '<stop offset="0" stop-color="' + color + '" stop-opacity=".22"/><stop offset="1" stop-color="' + color + '" stop-opacity="0"/>' +
        '</linearGradient></defs>' +
        grid +
        '<polygon points="' + area + '" fill="url(#' + gid + ')"/>' +
        '<polyline points="' + pts + '" fill="none" stroke="' + color + '" stroke-width="2.2" stroke-linejoin="round" stroke-linecap="round"/>' +
        dots + xLabels + '</svg>';
    }
  };
})();
