'use strict';
/* Arvore 3D (skill tree): plano inclinado com perspectiva, arrastar, pinca, zoom e foco animado. */
function Tree3D(host, opts) {
  this.host = host; this.opts = opts || {};
  this.cam = { x: 0, y: 0, z: opts.zoom || 0.85 };
  this.camT = null;
  this.tilt = { x: 26, y: 0 };
  this.ptr = { x: 0.5, y: 0.5 };
  this.pos = new Map();
  this.els = new Map();
  host.innerHTML = '<div class="t3-stage"><div class="t3-world"><svg class="t3-lines" width="6000" height="6000" viewBox="-3000 -3000 6000 6000"></svg><div class="t3-nodes"></div></div></div>';
  this.stage = host.firstChild;
  this.world = this.stage.firstChild;
  this.svg = this.world.firstChild;
  this.layer = this.world.lastChild;
  this._bind();
  this._t0 = performance.now();
  const self = this;
  this._loop = function (t) { if (self.dead) return; self._frame(t); self._raf = requestAnimationFrame(self._loop); };
  this._raf = requestAnimationFrame(this._loop);
}
Tree3D.prototype.destroy = function () { this.dead = true; cancelAnimationFrame(this._raf); };

Tree3D.prototype._bind = function () {
  const self = this, st = this.stage, pts = new Map();
  let down = null, moved = false, pinch0 = 0, z0 = 1;
  st.addEventListener('pointerdown', function (e) {
    st.setPointerCapture && st.setPointerCapture(e.pointerId);
    pts.set(e.pointerId, { x: e.clientX, y: e.clientY });
    if (pts.size === 1) { down = { x: e.clientX, y: e.clientY, cx: self.cam.x, cy: self.cam.y, node: e.target.closest('.t3-node') }; moved = false; self.camT = null; }
    if (pts.size === 2) { const a = Array.from(pts.values()); pinch0 = Math.hypot(a[0].x - a[1].x, a[0].y - a[1].y); z0 = self.cam.z; moved = true; }
  });
  st.addEventListener('pointermove', function (e) {
    const r = st.getBoundingClientRect();
    self.ptr.x = (e.clientX - r.left) / r.width; self.ptr.y = (e.clientY - r.top) / r.height;
    if (!pts.has(e.pointerId)) return;
    pts.set(e.pointerId, { x: e.clientX, y: e.clientY });
    if (pts.size === 2) {
      const a = Array.from(pts.values()), d = Math.hypot(a[0].x - a[1].x, a[0].y - a[1].y);
      self.cam.z = Math.max(0.3, Math.min(2.2, z0 * d / (pinch0 || 1)));
      return;
    }
    if (!down) return;
    const dx = e.clientX - down.x, dy = e.clientY - down.y;
    if (Math.abs(dx) + Math.abs(dy) > 7) moved = true;
    if (moved) {
      const cy = Math.cos(self.tilt.x * Math.PI / 180);
      self.cam.x = down.cx + dx / self.cam.z;
      self.cam.y = down.cy + dy / (self.cam.z * cy);
    }
  });
  function up(e) {
    pts.delete(e.pointerId);
    if (pts.size === 0 && down) {
      if (!moved && down.node && self.opts.onTap) {
        const node = down.node, id = node.dataset.id, p = self.pos.get(id);
        if (p) {
          node.classList.remove('tap'); void node.offsetWidth; node.classList.add('tap');
          self._pend = function () { self._pend = null; clearTimeout(self._pt); self.opts.onTap(p.n, p); };
          self._pt = setTimeout(function () { if (self._pend) self._pend(); }, 380);
        }
      }
      down = null;
    }
  }
  st.addEventListener('pointerup', up);
  st.addEventListener('click', function (e) { if (self._pend) { e.preventDefault(); e.stopPropagation(); self._pend(); } });
  st.addEventListener('pointercancel', up);
  st.addEventListener('wheel', function (e) { e.preventDefault(); self.cam.z = Math.max(0.3, Math.min(2.2, self.cam.z * (e.deltaY > 0 ? 0.9 : 1.1))); self.camT = null; }, { passive: false });
};

Tree3D.prototype._frame = function (t) {
  if (this.camT) {
    const c = this.cam, T = this.camT, k = 0.12;
    c.x += (T.x - c.x) * k; c.y += (T.y - c.y) * k; c.z += (T.z - c.z) * k;
    if (Math.abs(T.x - c.x) + Math.abs(T.y - c.y) < 0.5 && Math.abs(T.z - c.z) < 0.002) this.camT = null;
  }
  const P = window.PREFS || {};
  let tx = this.opts.tiltX != null ? this.opts.tiltX : 26, ty = 0;
  if (P.tilt !== false && P.quality !== 'baixo') {
    const s = (t - this._t0) / 1000;
    tx += Math.cos(s * 0.35) * 2.5 + (this.ptr.y - 0.5) * -6;
    ty = Math.sin(s * 0.27) * 4 + (this.ptr.x - 0.5) * 8;
  } else if (P.quality === 'baixo') { tx = 0; }
  this.tilt.x += (tx - this.tilt.x) * 0.08; this.tilt.y += (ty - this.tilt.y) * 0.08;
  this.world.style.transform = 'rotateX(' + this.tilt.x.toFixed(2) + 'deg) rotateY(' + this.tilt.y.toFixed(2) + 'deg) scale(' + this.cam.z.toFixed(3) + ') translate(' + this.cam.x.toFixed(1) + 'px,' + this.cam.y.toFixed(1) + 'px)';
};

/* layout: nivel 1 em anel ao redor da raiz; filhos dos demais niveis em leque saindo do pai */
Tree3D.prototype._layout = function (root) {
  const pos = new Map();
  pos.set(root.id, { x: 0, y: 0, d: 0, n: root, a: -Math.PI / 2 });
  const kids = root.children || [];
  const r1 = Math.max(this.opts.r1 || 175, kids.length * 92 / (2 * Math.PI));
  kids.forEach(function (c, i) {
    const a = -Math.PI / 2 + i * 2 * Math.PI / Math.max(1, kids.length);
    pos.set(c.id, { x: Math.cos(a) * r1, y: Math.sin(a) * r1, d: 1, n: c, a: a, par: root.id });
  });
  const self = this;
  function fan(n, d) {
    const P = pos.get(n.id), ch = n.children || [];
    if (!ch.length) return;
    const base = P.a;
    let idx = 0, row = 0;
    while (idx < ch.length) {
      const dist = (self.opts.gap || 135) + row * 92;
      const step = (self.opts.spacing || 80) / dist;
      const cap = Math.max(1, Math.floor(2.6 / step) + 1);
      const cnt = Math.min(cap, ch.length - idx);
      const span = (cnt - 1) * step;
      for (let j = 0; j < cnt; j++) {
        const a = base - span / 2 + j * step + (row % 2 ? step / 2 : 0) * (cnt < cap ? 0 : 1);
        const c = ch[idx++];
        pos.set(c.id, { x: P.x + Math.cos(a) * dist, y: P.y + Math.sin(a) * dist, d: d + 1, n: c, a: a, par: n.id });
      }
      row++;
    }
    ch.forEach(function (c) { fan(c, d + 1); });
  }
  kids.forEach(function (c) { fan(c, 1); });
  return pos;
};

Tree3D.prototype.set = function (root) {
  this.root = root;
  this.pos = this._layout(root);
  const seen = new Set(), self = this;
  this.pos.forEach(function (p, id) {
    seen.add(id);
    const n = p.n;
    let el = self.els.get(id);
    if (!el) {
      el = document.createElement('div');
      el.dataset.id = id;
      el.style.transform = 'translate3d(' + (self.pos.get(p.par) || p).x + 'px,' + (self.pos.get(p.par) || p).y + 'px,0) scale(.2)';
      el.style.opacity = '0';
      self.layer.appendChild(el);
      self.els.set(id, el);
      requestAnimationFrame(function () { el.style.opacity = ''; });
    }
    el.className = 't3-node k-' + (n.kind || 'leaf') + (n.owned ? ' owned' : '') + (n.locked ? ' locked' : '') + (n.expanded ? ' exp' : '') + (n.cls ? ' ' + n.cls : '');
    el.style.setProperty('--c', n.color || '#ffc94d');
    const z = Math.max(0, 3 - p.d) * 14;
    el.style.transform = 'translate3d(' + p.x.toFixed(1) + 'px,' + p.y.toFixed(1) + 'px,' + z + 'px)';
    el.style.zIndex = String(10 - p.d);
    const html = '<div class="t3-orb">' + (n.html || ic(n.icon || 'sparkle')) +
      (n.badge ? '<span class="t3-badge">' + n.badge + '</span>' : '') +
      (n.locked ? '<span class="t3-lock">' + ic('lock') + '</span>' : '') +
      (n.ring != null ? '<svg class="t3-ring" viewBox="0 0 40 40"><circle cx="20" cy="20" r="18.5" pathLength="100" style="stroke-dasharray:' + n.ring + ' 100"/></svg>' : '') +
      '</div><div class="t3-label">' + n.label + (n.sub ? '<small>' + n.sub + '</small>' : '') + '</div>';
    if (el._h !== html) { el.innerHTML = html; el._h = html; }
  });
  this.els.forEach(function (el, id) {
    if (!seen.has(id)) { self.els.delete(id); el.style.opacity = '0'; el.style.pointerEvents = 'none'; setTimeout(function () { el.remove(); }, 350); }
  });
  // linhas
  let s = '';
  this.pos.forEach(function (p) {
    if (!p.par) return;
    const q = self.pos.get(p.par);
    const mx = (p.x + q.x) / 2, my = (p.y + q.y) / 2;
    const len = Math.hypot(q.x, q.y) || 1;
    const bend = q.d === 0 ? 0 : 0.18;
    const cx = mx + (q.x / len) * Math.hypot(p.x - q.x, p.y - q.y) * bend, cy = my + (q.y / len) * Math.hypot(p.x - q.x, p.y - q.y) * bend;
    const d = 'M' + q.x.toFixed(1) + ' ' + q.y.toFixed(1) + 'Q' + cx.toFixed(1) + ' ' + cy.toFixed(1) + ' ' + p.x.toFixed(1) + ' ' + p.y.toFixed(1);
    const col = p.n.color || '#fff';
    if (p.n.owned || p.n.expanded) s += '<path d="' + d + '" class="ln-glow" stroke="' + col + '"/>';
    s += '<path d="' + d + '" class="ln' + (p.n.owned ? ' on' : '') + (p.n.expanded ? ' flow' : '') + '" stroke="' + ((p.n.owned || p.n.expanded) ? col : '') + '"/>';
  });
  this.svg.innerHTML = s;
};

Tree3D.prototype.focus = function (id, z) {
  const p = this.pos.get(id);
  if (!p) return;
  this.camT = { x: -p.x, y: -p.y, z: z || this.cam.z };
};
Tree3D.prototype.focusBox = function (ids, pad) {
  let x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9, self = this, n = 0;
  ids.forEach(function (id) { const p = self.pos.get(id); if (!p) return; n++; x0 = Math.min(x0, p.x); y0 = Math.min(y0, p.y); x1 = Math.max(x1, p.x); y1 = Math.max(y1, p.y); });
  if (!n) return;
  const r = this.stage.getBoundingClientRect();
  const w = x1 - x0 + (pad || 160), h = (y1 - y0) * 0.9 + (pad || 160);
  const z = Math.max(0.35, Math.min(1.25, Math.min(r.width / w, r.height / h)));
  this.camT = { x: -(x0 + x1) / 2, y: -(y0 + y1) / 2, z: z };
};
