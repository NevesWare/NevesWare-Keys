'use strict';
/* v1.6: mapa 3D de verdade (canvas 2D, sem bibliotecas): terreno, ambiente (cidade, praia, lago, campo, serra, ilha),
   construcoes com modelo proprio, sombras, agua animada, fumaca de fabrica, girar com o dedo, pinca para zoom e toque para abrir. */

function hexRgb(h) { h = h.replace('#', ''); if (h.length === 3) h = h.replace(/./g, '$&$&'); const n = parseInt(h, 16); return [n >> 16 & 255, n >> 8 & 255, n & 255]; }
function v3sub(a, b) { return [a[0] - b[0], a[1] - b[1], a[2] - b[2]]; }
function v3dot(a, b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
function v3cross(a, b) { return [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]; }
function v3norm(a) { const l = Math.hypot(a[0], a[1], a[2]) || 1; return [a[0] / l, a[1] / l, a[2] / l]; }
function seeded(seed) { let s = 0; for (let i = 0; i < String(seed).length; i++) s = (s * 31 + String(seed).charCodeAt(i)) | 0; return function () { s = (s * 1103515245 + 12345) | 0; return ((s >>> 8) & 0xffff) / 65536; }; }
const SUN = v3norm([-0.45, 0.85, 0.4]);

function Scene3D(canvas, opt) {
  this.cv = canvas; this.ctx = canvas.getContext('2d'); this.opt = opt || {};
  this.ground = []; this.shadows = []; this.objs = []; this.labels = []; this.smoke = []; this.waves = []; this.anim = false;
  this.cam = { yaw: 0.7, pitch: 0.62, dist: 80, tx: 0, ty: 0, tz: 0 };
  this.dirty = true; this.t0 = performance.now(); this.idle = performance.now();
  this.sky = ['#8cc3ff', '#e2f1ff'];
  this.picks = [];
  this._bind();
  const self = this;
  this._loop = function (t) {
    if (!self.cv.isConnected) { self.dead = true; return; }
    self._raf = requestAnimationFrame(self._loop);
    if (self.opt.spin && t - self.idle > 3500) { self.cam.yaw += 0.0025; self.dirty = true; }
    if (self.camT) { const c = self.cam, T = self.camT, k2 = 0.14; let done = true; ['yaw', 'pitch', 'dist', 'tx', 'ty', 'tz'].forEach(function (k) { c[k] += (T[k] - c[k]) * k2; if (Math.abs(T[k] - c[k]) > 0.001) done = false; }); if (done) self.camT = null; self.dirty = true; }
    if (!self.dirty && !(self.anim && t - (self._last || 0) > 33)) return;
    self._last = t; self.dirty = false;
    self.render(t);
  };
  requestAnimationFrame(this._loop);
}
Scene3D.prototype.destroy = function () { this.dead = true; cancelAnimationFrame(this._raf); };
Scene3D.prototype.clear = function () { this.ground = []; this.shadows = []; this.objs = []; this.labels = []; this.smoke = []; this.waves = []; this.anim = false; this.dirty = true; };
Scene3D.prototype.fit = function (r, h, now, tx, tz, k) {
  const T = { yaw: this.cam.yaw, pitch: 0.6, dist: Math.max(34, r * (k || 2.3) + (h || 0) * 1.3), tx: tx || 0, ty: (h || 0) * 0.25, tz: tz || 0 };
  this.home = T;
  if (now) Object.assign(this.cam, T); else this.camT = Object.assign({}, T);
  this.dirty = true;
};
/* cor sombreada pela luz do sol (pre-calculada) */
Scene3D.prototype.shade = function (col, n, a) {
  const c = typeof col === 'string' ? hexRgb(col) : col;
  const l = n ? 0.6 + 0.42 * Math.max(0, v3dot(n, SUN)) + 0.06 * Math.max(0, n[1]) : 1;
  return 'rgba(' + Math.min(255, c[0] * l | 0) + ',' + Math.min(255, c[1] * l | 0) + ',' + Math.min(255, c[2] * l | 0) + ',' + (a == null ? 1 : a) + ')';
};
function polyNormal(pts) { let n = [0, 0, 0]; for (let i = 0; i < pts.length; i++) { const a = pts[i], b = pts[(i + 1) % pts.length]; n[0] += (a[1] - b[1]) * (a[2] + b[2]); n[1] += (a[2] - b[2]) * (a[0] + b[0]); n[2] += (a[0] - b[0]) * (a[1] + b[1]); } return v3norm(n); }
function centroid(pts) { const c = [0, 0, 0]; pts.forEach(function (p) { c[0] += p[0]; c[1] += p[1]; c[2] += p[2]; }); return [c[0] / pts.length, c[1] / pts.length, c[2] / pts.length]; }
/* superficie no chao (sem ordenar): grama, agua, terreno, ruas, piscina */
Scene3D.prototype.flat = function (pts, col, o) {
  o = o || {};
  const P = pts.map(function (p) { return [p[0], o.y || 0.02, p[1]]; });
  this.ground.push({ pts: P, fill: this.shade(col, [0, 1, 0], o.a), stroke: o.stroke, lw: o.lw, id: o.id, water: o.water });
};
Scene3D.prototype.rect = function (x0, z0, x1, z1, col, o) { this.flat([[x0, z0], [x1, z0], [x1, z1], [x0, z1]], col, o); };
Scene3D.prototype.disc = function (cx, cz, r, col, o, n) { const pts = []; n = n || 20; for (let i = 0; i < n; i++) { const a = i / n * Math.PI * 2; pts.push([cx + Math.cos(a) * r, cz + Math.sin(a) * r]); } this.flat(pts, col, o); };
/* face de um solido: center = centro do solido, para virar a normal para fora */
Scene3D.prototype.face = function (pts, col, center, o) {
  o = o || {};
  let n = polyNormal(pts);
  const c = centroid(pts);
  if (center && v3dot(n, v3sub(c, center)) < 0) n = [-n[0], -n[1], -n[2]];
  const f = { pts: pts, n: n, c: c, fill: this.shade(col, n, o.a), id: o.id, two: o.two, dec: null, stroke: o.stroke };
  this.objs.push(f);
  return f;
};
/* janela/porta colada numa face (desenhada logo depois dela) */
Scene3D.prototype.decal = function (f, pts, col, a) { (f.dec = f.dec || []).push({ pts: pts, fill: this.shade(col, f.n, a) }); };
Scene3D.prototype.shadowOf = function (base, h) {
  const k = h / SUN[1], ox = -SUN[0] * k, oz = -SUN[2] * k, pts = [];
  base.forEach(function (p) { pts.push([p[0], p[1]]); pts.push([p[0] + ox, p[1] + oz]); });
  pts.sort(function (a, b) { return a[0] - b[0] || a[1] - b[1]; });
  function cr(o, a, b) { return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0]); }
  const lo = [], up = [];
  pts.forEach(function (p) { while (lo.length >= 2 && cr(lo[lo.length - 2], lo[lo.length - 1], p) <= 0) lo.pop(); lo.push(p); });
  for (let i = pts.length - 1; i >= 0; i--) { const p = pts[i]; while (up.length >= 2 && cr(up[up.length - 2], up[up.length - 1], p) <= 0) up.pop(); up.push(p); }
  up.pop(); lo.pop();
  this.shadows.push({ pts: lo.concat(up).map(function (p) { return [p[0], 0.04, p[1]]; }) });
};
/* caixa: retorna as faces {top, front(+z), back, left, right} */
Scene3D.prototype.box = function (x0, z0, x1, z1, y0, y1, col, o) {
  o = o || {};
  const c = [(x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2], self = this;
  const cols = o.cols || {};
  function F(p, k) { return self.face(p, cols[k] || col, c, { id: o.id, a: o.a }); }
  const r = {
    top: F([[x0, y1, z0], [x1, y1, z0], [x1, y1, z1], [x0, y1, z1]], 'top'),
    front: F([[x0, y0, z1], [x1, y0, z1], [x1, y1, z1], [x0, y1, z1]], 'side'),
    back: F([[x0, y0, z0], [x1, y0, z0], [x1, y1, z0], [x0, y1, z0]], 'side'),
    left: F([[x0, y0, z0], [x0, y0, z1], [x0, y1, z1], [x0, y1, z0]], 'side'),
    right: F([[x1, y0, z0], [x1, y0, z1], [x1, y1, z1], [x1, y1, z0]], 'side'),
  };
  if (y0 < 0.5 && o.shadow !== false) this.shadowOf([[x0, z0], [x1, z0], [x1, z1], [x0, z1]], y1);
  else if (o.shadow) this.shadowOf([[x0, z0], [x1, z0], [x1, z1], [x0, z1]], y1);
  return r;
};
/* telhado de duas aguas ao longo de x */
Scene3D.prototype.gable = function (x0, z0, x1, z1, y0, h, col, o) {
  o = o || {}; const zm = (z0 + z1) / 2, c = [(x0 + x1) / 2, y0 + h / 3, zm];
  this.face([[x0, y0, z1], [x1, y0, z1], [x1, y0 + h, zm], [x0, y0 + h, zm]], col, c, o);
  this.face([[x0, y0, z0], [x1, y0, z0], [x1, y0 + h, zm], [x0, y0 + h, zm]], col, c, o);
  const wc = o.wall || col;
  this.face([[x0, y0, z0], [x0, y0, z1], [x0, y0 + h, zm]], wc, c, o);
  this.face([[x1, y0, z0], [x1, y0, z1], [x1, y0 + h, zm]], wc, c, o);
};
/* telhado de 4 aguas */
Scene3D.prototype.hip = function (x0, z0, x1, z1, y0, h, col, o) {
  o = o || {}; const cx = (x0 + x1) / 2, cz = (z0 + z1) / 2, ins = Math.min(x1 - x0, z1 - z0) * 0.35, c = [cx, y0 + h / 3, cz];
  const a = [cx - Math.max(0, (x1 - x0) / 2 - ins), y0 + h, cz], b = [cx + Math.max(0, (x1 - x0) / 2 - ins), y0 + h, cz];
  this.face([[x0, y0, z1], [x1, y0, z1], b, a], col, c, o);
  this.face([[x0, y0, z0], [x1, y0, z0], b, a], col, c, o);
  this.face([[x0, y0, z0], [x0, y0, z1], a], col, c, o);
  this.face([[x1, y0, z0], [x1, y0, z1], b], col, c, o);
};
Scene3D.prototype.cyl = function (cx, cz, r, y0, y1, col, o, n) {
  o = o || {}; n = n || 10; const c = [cx, (y0 + y1) / 2, cz], top = [], base = [];
  for (let i = 0; i < n; i++) {
    const a0 = i / n * Math.PI * 2, a1 = (i + 1) / n * Math.PI * 2;
    const p0 = [cx + Math.cos(a0) * r, cz + Math.sin(a0) * r], p1 = [cx + Math.cos(a1) * r, cz + Math.sin(a1) * r];
    this.face([[p0[0], y0, p0[1]], [p1[0], y0, p1[1]], [p1[0], y1, p1[1]], [p0[0], y1, p0[1]]], col, c, o);
    top.push([p0[0], y1, p0[1]]); base.push(p0);
  }
  this.face(top, o.topCol || col, c, o);
  if (y0 < 0.5) this.shadowOf(base, y1);
};
Scene3D.prototype.cone = function (cx, cz, r, y0, h, col, o, n) {
  o = o || {}; n = n || 7; const tip = [cx, y0 + h, cz], c = [cx, y0 + h / 3, cz], base = [];
  for (let i = 0; i < n; i++) {
    const a0 = i / n * Math.PI * 2, a1 = (i + 1) / n * Math.PI * 2;
    this.face([[cx + Math.cos(a0) * r, y0, cz + Math.sin(a0) * r], [cx + Math.cos(a1) * r, y0, cz + Math.sin(a1) * r], tip], col, c, o);
    base.push([cx + Math.cos(a0) * r, cz + Math.sin(a0) * r]);
  }
  if (o.shadow !== false) this.shadowOf(base, y0 + h * 0.6);
};
Scene3D.prototype.label = function (p, t, sub, id, c) { this.labels.push({ p: p, t: t, sub: sub, id: id, c: c }); };

/* ---------- camera e desenho ---------- */
Scene3D.prototype.basis = function () {
  const c = this.cam, cp = Math.cos(c.pitch);
  const eye = [c.tx + c.dist * cp * Math.sin(c.yaw), c.ty + c.dist * Math.sin(c.pitch), c.tz + c.dist * cp * Math.cos(c.yaw)];
  const f = v3norm(v3sub([c.tx, c.ty, c.tz], eye)), r = v3norm(v3cross(f, [0, 1, 0])), u = v3cross(r, f);
  return { eye: eye, f: f, r: r, u: u };
};
Scene3D.prototype.render = function (t) {
  const cv = this.cv, dpr = Math.min(2, window.devicePixelRatio || 1), W = cv.clientWidth, H = cv.clientHeight;
  if (!W || !H) return;
  if (cv.width !== Math.round(W * dpr) || cv.height !== Math.round(H * dpr)) { cv.width = Math.round(W * dpr); cv.height = Math.round(H * dpr); }
  const ctx = this.ctx; ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  const B = this.basis(), fl = H * 0.5 / Math.tan(0.42), near = 0.8, cx = W / 2, cy = H / 2;
  const g = ctx.createLinearGradient(0, 0, 0, H); g.addColorStop(0, this.sky[0]); g.addColorStop(1, this.sky[1]);
  ctx.fillStyle = g; ctx.fillRect(0, 0, W, H);
  function cam(p) { const d = v3sub(p, B.eye); return [v3dot(d, B.r), v3dot(d, B.u), v3dot(d, B.f)]; }
  function clipProj(pts) {
    const cp = pts.map(cam), out = [];
    for (let i = 0; i < cp.length; i++) {
      const a = cp[i], b = cp[(i + 1) % cp.length], ain = a[2] >= near, bin = b[2] >= near;
      if (ain) out.push(a);
      if (ain !== bin) { const k = (near - a[2]) / (b[2] - a[2]); out.push([a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, near]); }
    }
    if (out.length < 3) return null;
    return out.map(function (p) { return [cx + p[0] * fl / p[2], cy - p[1] * fl / p[2]]; });
  }
  function path(sp) { ctx.beginPath(); ctx.moveTo(sp[0][0], sp[0][1]); for (let i = 1; i < sp.length; i++) ctx.lineTo(sp[i][0], sp[i][1]); ctx.closePath(); }
  const picks = []; this.picks = picks;
  const time = (t - this.t0) / 1000;
  // chao
  this.ground.forEach(function (gq) {
    const sp = clipProj(gq.pts); if (!sp) return;
    path(sp); ctx.fillStyle = gq.fill; ctx.fill();
    if (gq.stroke) { ctx.strokeStyle = gq.stroke; ctx.lineWidth = gq.lw || 1; ctx.stroke(); }
    if (gq.id) picks.push({ sp: sp, id: gq.id, z: 1e9 });
  });
  // ondas
  const self = this;
  this.waves.forEach(function (w) {
    for (let i = 0; i < 5; i++) {
      const d = ((i * 7 + time * 2.2) % 35), a = Math.max(0, 0.55 - d / 50);
      const z = w.z - w.dir * d, pts = [];
      for (let x = w.x0; x <= w.x1; x += (w.x1 - w.x0) / 24) pts.push([x, 0.06, z + Math.sin(x * 0.15 + time + i) * 1.2]);
      const cp = pts.map(cam).filter(function (p) { return p[2] > near; }); if (cp.length < 2) continue;
      ctx.beginPath(); cp.forEach(function (p, j) { const X = cx + p[0] * fl / p[2], Y = cy - p[1] * fl / p[2]; if (j) ctx.lineTo(X, Y); else ctx.moveTo(X, Y); });
      ctx.strokeStyle = 'rgba(255,255,255,' + a + ')'; ctx.lineWidth = 1.6; ctx.stroke();
    }
  });
  // sombras
  ctx.fillStyle = 'rgba(20,30,40,.22)';
  this.shadows.forEach(function (s) { const sp = clipProj(s.pts); if (sp) { path(sp); ctx.fill(); } });
  // objetos: cull + ordena de longe pra perto
  const vis = [];
  this.objs.forEach(function (f) {
    const toEye = v3sub(B.eye, f.c);
    if (!f.two && v3dot(f.n, toEye) <= 0) return;
    vis.push({ f: f, d: v3dot(toEye, toEye) });
  });
  vis.sort(function (a, b) { return b.d - a.d; });
  vis.forEach(function (v) {
    const f = v.f, sp = clipProj(f.pts); if (!sp) return;
    path(sp); ctx.fillStyle = f.fill; ctx.fill();
    ctx.strokeStyle = 'rgba(0,0,0,.08)'; ctx.lineWidth = 0.6; ctx.stroke();
    if (f.dec) f.dec.forEach(function (d) { const s2 = clipProj(d.pts); if (s2) { path(s2); ctx.fillStyle = d.fill; ctx.fill(); } });
    if (f.id) picks.push({ sp: sp, id: f.id, z: v.d });
  });
  // fumaca
  this.smoke.forEach(function (s) {
    for (let i = 0; i < 7; i++) {
      const ph = (time * 0.35 + i / 7) % 1, p = cam([s[0] + ph * 6 + Math.sin(time + i) * 0.6, s[1] + ph * 16, s[2] - ph * 3]);
      if (p[2] < near) continue;
      const r = (1.2 + ph * 3.5) * fl / p[2];
      ctx.beginPath(); ctx.arc(cx + p[0] * fl / p[2], cy - p[1] * fl / p[2], r, 0, 7); ctx.fillStyle = 'rgba(235,238,245,' + (0.55 * (1 - ph)) + ')'; ctx.fill();
    }
  });
  // etiquetas
  const labs = this.labels.map(function (l) { const p = cam(l.p); return { l: l, p: p }; }).filter(function (x) { return x.p[2] > near; }).sort(function (a, b) { return a.p[2] - b.p[2]; });
  ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
  const taken = [];
  labs.forEach(function (x) {
    const X = cx + x.p[0] * fl / x.p[2], Y = cy - x.p[1] * fl / x.p[2] - 14;
    ctx.font = '700 11px system-ui, sans-serif';
    const w1 = ctx.measureText(x.l.t).width; ctx.font = '600 9.5px system-ui, sans-serif';
    const w2 = x.l.sub ? ctx.measureText(x.l.sub).width : 0, bw = Math.max(w1, w2) + 16, bh = x.l.sub ? 30 : 20;
    const box = [X - bw / 2, Y - bh / 2, X + bw / 2, Y + bh / 2 + 5];
    if (taken.some(function (t) { return box[0] < t[2] && box[2] > t[0] && box[1] < t[3] && box[3] > t[1]; })) return;
    taken.push(box);
    ctx.fillStyle = 'rgba(12,14,22,.78)';
    ctx.beginPath(); if (ctx.roundRect) ctx.roundRect(X - bw / 2, Y - bh / 2, bw, bh, 9); else ctx.rect(X - bw / 2, Y - bh / 2, bw, bh); ctx.fill();
    ctx.beginPath(); ctx.moveTo(X - 4, Y + bh / 2); ctx.lineTo(X + 4, Y + bh / 2); ctx.lineTo(X, Y + bh / 2 + 5); ctx.fill();
    ctx.fillStyle = '#fff'; ctx.font = '700 11px system-ui, sans-serif'; ctx.fillText(x.l.t, X, Y - (x.l.sub ? 6 : 0));
    if (x.l.sub) { ctx.fillStyle = x.l.c || '#8ff0bf'; ctx.font = '600 9.5px system-ui, sans-serif'; ctx.fillText(x.l.sub, X, Y + 7); }
    if (x.l.id) picks.push({ sp: [[X - bw / 2, Y - bh / 2], [X + bw / 2, Y - bh / 2], [X + bw / 2, Y + bh / 2], [X - bw / 2, Y + bh / 2]], id: x.l.id, z: -1 });
  });
};
Scene3D.prototype.pick = function (x, y) {
  function inside(pt, vs) { let c = false; for (let i = 0, j = vs.length - 1; i < vs.length; j = i++) { const a = vs[i], b = vs[j]; if ((a[1] > pt[1]) !== (b[1] > pt[1]) && pt[0] < (b[0] - a[0]) * (pt[1] - a[1]) / (b[1] - a[1]) + a[0]) c = !c; } return c; }
  let best = null;
  this.picks.forEach(function (p) { if (inside([x, y], p.sp) && (!best || p.z < best.z)) best = p; });
  return best && best.id;
};
Scene3D.prototype._bind = function () {
  const self = this, cv = this.cv, pts = new Map();
  let down = null, moved = false, d0 = 0, dist0 = 0, lastTap = 0;
  cv.style.touchAction = 'none';
  cv.addEventListener('pointerdown', function (e) {
    cv.setPointerCapture && cv.setPointerCapture(e.pointerId);
    pts.set(e.pointerId, { x: e.clientX, y: e.clientY }); self.idle = performance.now(); self.camT = null;
    if (pts.size === 1) { down = { x: e.clientX, y: e.clientY, yaw: self.cam.yaw, pitch: self.cam.pitch }; moved = false; }
    if (pts.size === 2) { const a = Array.from(pts.values()); d0 = Math.hypot(a[0].x - a[1].x, a[0].y - a[1].y); dist0 = self.cam.dist; moved = true; }
  });
  cv.addEventListener('pointermove', function (e) {
    if (!pts.has(e.pointerId)) return;
    pts.set(e.pointerId, { x: e.clientX, y: e.clientY }); self.idle = performance.now();
    if (pts.size === 2) { const a = Array.from(pts.values()), d = Math.hypot(a[0].x - a[1].x, a[0].y - a[1].y); self.cam.dist = Math.max(12, Math.min(2500, dist0 * d0 / (d || 1))); self.dirty = true; return; }
    if (!down) return;
    const dx = e.clientX - down.x, dy = e.clientY - down.y;
    if (Math.abs(dx) + Math.abs(dy) > 6) moved = true;
    if (moved) { self.cam.yaw = down.yaw - dx * 0.009; self.cam.pitch = Math.max(0.16, Math.min(1.4, down.pitch + dy * 0.006)); self.dirty = true; }
  });
  function up(e) {
    pts.delete(e.pointerId);
    if (!pts.size && down) {
      if (!moved) {
        const r = cv.getBoundingClientRect(), now = performance.now();
        if (now - lastTap < 300 && self.home) { self.camT = Object.assign({}, self.home); lastTap = 0; }
        else { lastTap = now; const id = self.pick(e.clientX - r.left, e.clientY - r.top); if (self.opt.onTap) self.opt.onTap(id); }
      }
      down = null;
    }
  }
  cv.addEventListener('pointerup', up); cv.addEventListener('pointercancel', up);
  cv.addEventListener('wheel', function (e) { e.preventDefault(); self.cam.dist = Math.max(12, Math.min(2500, self.cam.dist * (e.deltaY > 0 ? 1.1 : 0.9))); self.dirty = true; }, { passive: false });
};

/* ---------- ambientes ---------- */
const ENV = {
  city:     { n: 'Cidade', ic: 'building', sky: ['#9cc8f5', '#e6f1fb'] },
  beach:    { n: 'Praia', ic: 'sun', sky: ['#6fb8ff', '#e9f6ff'] },
  lake:     { n: 'Beira do lago', ic: 'boat', sky: ['#86c0f7', '#e6f3ff'] },
  rural:    { n: 'Interior', ic: 'tree2', sky: ['#8ec5ff', '#f1f7e6'] },
  farm:     { n: 'Zona rural', ic: 'tree2', sky: ['#94c8ff', '#f6f1df'] },
  mountain: { n: 'Serra', ic: 'map', sky: ['#7fb2e8', '#e9eef6'] },
  island:   { n: 'Ilha', ic: 'boat', sky: ['#5fb3ff', '#e5f7ff'] },
  suburb:   { n: 'Condomínio', ic: 'home', sky: ['#8cc3ff', '#eaf4ff'] },
};
const CITY_ENV = { 'São Paulo': 'city', 'Rio de Janeiro': 'beach', 'Balneário Camboriú': 'beach', 'Florianópolis': 'beach', 'Brasília': 'lake', 'Curitiba': 'city', 'Campinas': 'city', 'Belo Horizonte': 'city', 'Goiânia': 'city', 'Interior': 'rural', 'Zona rural': 'farm', 'Búzios': 'beach', 'Campos do Jordão': 'mountain', 'Gramado': 'mountain', 'Angra dos Reis': 'beach', 'Litoral Norte (SP)': 'beach', 'Lago de Furnas': 'lake' };
function envOfCity(n) { return CITY_ENV[n] || 'city'; }
function envOfName(n) {
  n = (n || '').toLowerCase();
  if (/ilha/.test(n)) return 'island';
  if (/praia|ubatuba|búzios|buzios|leblon|camboriú|camboriu|miami|guarujá|orla|noronha|angra|litoral|beira-mar/.test(n)) return 'beach';
  if (/lago/.test(n)) return 'lake';
  if (/fazenda|haras/.test(n)) return 'farm';
  if (/chácara|chacara|sítio|sitio|quinta|interior/.test(n)) return 'rural';
  if (/serra|campos do jordão|gramado|montanha/.test(n)) return 'mountain';
  if (/condomínio|orlando|alphaville/.test(n)) return 'suburb';
  return 'city';
}
function homeType(n) {
  n = (n || '').toLowerCase();
  if (/kitnet/.test(n)) return 'kitnet';
  if (/cobertura/.test(n)) return 'cobertura';
  if (/apê|apto|apartamento|flat|loft/.test(n)) return 'apto';
  if (/ilha/.test(n)) return 'ilha';
  if (/fazenda|haras/.test(n)) return 'fazenda';
  if (/chácara|chacara|sítio|sitio|quinta/.test(n)) return 'chacara';
  if (/mansão|mansao|castelo|palácio/.test(n)) return 'mansao';
  if (/sobrado|condomínio|lago sul/.test(n)) return 'sobrado';
  return 'casa';
}
const HOME_T = { casa: 'Casa', sobrado: 'Sobrado', mansao: 'Mansão', apto: 'Apartamento', cobertura: 'Cobertura', kitnet: 'Kitnet', chacara: 'Chácara', fazenda: 'Fazenda', ilha: 'Ilha particular' };

function tree(sc, x, z, s, kind) {
  s = s || 1;
  if (kind === 'palm') {
    sc.box(x - 0.25 * s, z - 0.25 * s, x + 0.25 * s, z + 0.25 * s, 0, 7 * s, '#9b7a4f', { shadow: false });
    sc.shadowOf([[x - 2 * s, z - 2 * s], [x + 2 * s, z - 2 * s], [x + 2 * s, z + 2 * s], [x - 2 * s, z + 2 * s]], 5 * s);
    for (let i = 0; i < 6; i++) { const a = i / 6 * Math.PI * 2 + s, dx = Math.cos(a), dz = Math.sin(a), y = 7 * s;
      sc.face([[x, y + 0.3, z], [x + dx * 3.6 * s - dz * 0.7 * s, y - 1.1 * s, z + dz * 3.6 * s + dx * 0.7 * s], [x + dx * 4.2 * s, y - 2 * s, z + dz * 4.2 * s], [x + dx * 3.6 * s + dz * 0.7 * s, y - 1.1 * s, z + dz * 3.6 * s - dx * 0.7 * s]], i % 2 ? '#3f9a4a' : '#52b05a', null, { two: true }); }
    return;
  }
  if (kind === 'pine') { sc.box(x - 0.3 * s, z - 0.3 * s, x + 0.3 * s, z + 0.3 * s, 0, 1.6 * s, '#7a5a3a', { shadow: false }); sc.cone(x, z, 2.2 * s, 1.4 * s, 6.5 * s, '#2f6e45'); return; }
  sc.box(x - 0.3 * s, z - 0.3 * s, x + 0.3 * s, z + 0.3 * s, 0, 2 * s, '#7a5a3a', { shadow: false });
  sc.cone(x, z, 2.4 * s, 1.6 * s, 2.4 * s, '#4c9a4e', null, 7);
  const c = [x, 4.4 * s, z];
  for (let i = 0; i < 7; i++) { const a0 = i / 7 * Math.PI * 2, a1 = (i + 1) / 7 * Math.PI * 2; sc.face([[x + Math.cos(a0) * 2.4 * s, 4 * s, z + Math.sin(a0) * 2.4 * s], [x + Math.cos(a1) * 2.4 * s, 4 * s, z + Math.sin(a1) * 2.4 * s], [x, 6.3 * s, z]], '#5cae58', c); }
}
function windowsOn(sc, f, x0, x1, y0, y1, zOrX, axis, o) {
  o = o || {};
  const fw = o.fw || 3.2, wh = o.wh || 1.4, ww = o.ww || 1.4, col = o.col || '#2b4a6e', cols = Math.max(1, Math.floor((x1 - x0) / (o.cw || 3.2))), rows = Math.max(1, Math.floor((y1 - y0) / fw));
  const lim = Math.min(rows, o.maxRows || 40);
  const off = o.off || 0.05;
  for (let r = 0; r < lim; r++) {
    const yb = y0 + r * fw + (fw - wh) / 2 + (o.y || 0);
    for (let c = 0; c < cols; c++) {
      const cw = (x1 - x0) / cols, xa = x0 + c * cw + (cw - ww) / 2, xb = xa + ww;
      if (o.skip && o.skip(r, c)) continue;
      const lit = o.lit && ((r * 7 + c * 13) % 5 === 0);
      const pts = axis === 'z' ? [[xa, yb, zOrX + off], [xb, yb, zOrX + off], [xb, yb + wh, zOrX + off], [xa, yb + wh, zOrX + off]]
        : axis === '-z' ? [[xa, yb, zOrX - off], [xb, yb, zOrX - off], [xb, yb + wh, zOrX - off], [xa, yb + wh, zOrX - off]]
        : axis === 'x' ? [[zOrX + off, yb, xa], [zOrX + off, yb, xb], [zOrX + off, yb + wh, xb], [zOrX + off, yb + wh, xa]]
        : [[zOrX - off, yb, xa], [zOrX - off, yb, xb], [zOrX - off, yb + wh, xb], [zOrX - off, yb + wh, xa]];
      sc.decal(f, pts, lit ? '#ffe9a8' : col);
    }
  }
}
function towerWin(sc, b, x0, z0, x1, z1, y0, y1, o) {
  windowsOn(sc, b.front, x0, x1, y0, y1, z1, 'z', o); windowsOn(sc, b.back, x0, x1, y0, y1, z0, '-z', o);
  windowsOn(sc, b.right, z0, z1, y0, y1, x1, 'x', o); windowsOn(sc, b.left, z0, z1, y0, y1, x0, '-x', o);
}
function doorOn(sc, f, xa, xb, h, z, col) { sc.decal(f, [[xa, 0.05, z + 0.06], [xb, 0.05, z + 0.06], [xb, h, z + 0.06], [xa, h, z + 0.06]], col || '#6b4a32'); }

/* ---------- modelos ---------- */
function model(sc, t, cx, cz, w, d, o) {
  o = o || {};
  const id = o.id, x0 = cx - w / 2, x1 = cx + w / 2, z0 = cz - d / 2, z1 = cz + d / 2, O = { id: id };
  if (o.wip) {
    const h = Math.max(1, (o.h || 8) * Math.max(0.15, o.prog || 0.2));
    sc.rect(x0, z0, x1, z1, '#b9a27e', { y: 0.05, id: id });
    sc.box(x0 + w * 0.1, z0 + d * 0.1, x1 - w * 0.1, z1 - d * 0.1, 0, h, '#c9c2b4', O);
    sc.box(x0 + w * 0.05, z0 + d * 0.05, x1 - w * 0.05, z1 - d * 0.05, 0, h + 1.2, '#ff9d2e', { id: id, a: 0.28, shadow: false });
    const tx = x1 - 1.2, tz = z0 + 1.2, th = h + 10;
    sc.box(tx - 0.5, tz - 0.5, tx + 0.5, tz + 0.5, 0, th, '#ffc21a', O);
    sc.box(tx - w * 0.7, tz - 0.35, tx + 3, tz + 0.35, th - 0.8, th, '#ffc21a', O);
    sc.box(tx - w * 0.5 - 0.4, tz - 0.4, tx - w * 0.5 + 0.4, tz + 0.4, th - 6, th - 5.2, '#555', { id: id, shadow: false });
    return { top: th };
  }
  switch (t) {
    case 'casa': case 'kitnetCasa': {
      const h = 3.2, b = sc.box(x0 + 1, z0 + 1, x1 - 1, z1 - 1, 0, h, '#efe7d8', O);
      sc.gable(x0 + 0.4, z0 + 0.4, x1 - 0.4, z1 - 0.4, h, Math.min(w, d) * 0.3, '#b9553c', { id: id, wall: '#efe7d8' });
      doorOn(sc, b.front, cx - 0.6, cx + 0.6, 2.2, z1 - 1); windowsOn(sc, b.front, x0 + 1.5, cx - 1, 0, h, z1 - 1, 'z', { fw: 3.2, ww: 1.3, wh: 1.1, y: 0.6 });
      windowsOn(sc, b.front, cx + 1, x1 - 1.5, 0, h, z1 - 1, 'z', { fw: 3.2, ww: 1.3, wh: 1.1, y: 0.6 });
      windowsOn(sc, b.right, z0 + 1.5, z1 - 1.5, 0, h, x1 - 1, 'x', { ww: 1.2, wh: 1.1, y: 0.6, cw: 3.5 });
      return { top: h + Math.min(w, d) * 0.3 };
    }
    case 'sobrado': {
      const h = 6.2, b = sc.box(x0 + 1, z0 + 1, x1 - 1, z1 - 1, 0, h, '#f2ece2', O);
      sc.hip(x0 + 0.5, z0 + 0.5, x1 - 0.5, z1 - 0.5, h, Math.min(w, d) * 0.22, '#7d4a3a', O);
      doorOn(sc, b.front, cx - 0.7, cx + 0.7, 2.3, z1 - 1);
      windowsOn(sc, b.front, x0 + 1.4, x1 - 1.4, 0, h, z1 - 1, 'z', { fw: 3.1, ww: 1.6, wh: 1.3, y: 0.5, skip: function (r, c) { return r === 0 && c === 1; } });
      windowsOn(sc, b.right, z0 + 1.4, z1 - 1.4, 0, h, x1 - 1, 'x', { fw: 3.1, ww: 1.4, wh: 1.2, y: 0.5 });
      return { top: h + 2 };
    }
    case 'mansao': {
      const h1 = 3.6, h2 = 7.2, mw = w * 0.62;
      const a = sc.box(x0 + 1, z0 + 1, x0 + 1 + mw, z1 - d * 0.35, 0, h2, '#f6f2ea', O);
      sc.box(x0 + 0.6, z0 + 0.6, x0 + 1.4 + mw, z1 - d * 0.35 + 0.4, h2, h2 + 0.5, '#d9d4ca', O);
      const bw = sc.box(x0 + 1 + mw, z0 + 2, x1 - 1, z1 - d * 0.4, 0, h1, '#ece6da', O);
      sc.box(x0 + 1 + mw - 0.3, z0 + 1.7, x1 - 0.7, z1 - d * 0.4 + 0.3, h1, h1 + 0.4, '#d9d4ca', O);
      windowsOn(sc, a.front, x0 + 1.5, x0 + mw, 0, h2, z1 - d * 0.35, 'z', { fw: 3.6, ww: 2.2, wh: 2.6, col: '#335b80', cw: 2.8 });
      windowsOn(sc, bw.front, x0 + 2 + mw, x1 - 1.5, 0, h1, z1 - d * 0.4, 'z', { fw: 3.6, ww: 2.4, wh: 2.6, col: '#335b80', cw: 3 });
      windowsOn(sc, a.right, z0 + 1.5, z1 - d * 0.35 - 1, h1, h2, x0 + 1 + mw, 'x', { fw: 3.6, ww: 2, wh: 2.2, col: '#335b80' });
      const pz = z1 - d * 0.3;
      sc.rect(x0 + w * 0.15, pz, x0 + w * 0.7, z1 - 1.2, '#f0eee8', { y: 0.05 });
      sc.rect(x0 + w * 0.15 + 0.7, pz + 0.7, x0 + w * 0.7 - 0.7, z1 - 1.9, '#3cb7ee', { y: 0.07, water: 1 });
      tree(sc, x1 - 2.5, z1 - 2.5, 0.9, o.palm ? 'palm' : null); tree(sc, x0 + 2.5, z1 - 2.5, 0.8, o.palm ? 'palm' : null);
      return { top: h2 + 1 };
    }
    case 'apto': case 'cobertura': case 'kitnet': {
      const fl = t === 'kitnet' ? 4 : t === 'apto' ? 12 : 15, h = fl * 3;
      const b = sc.box(x0 + 1, z0 + 1, x1 - 1, z1 - 1, 0, h, t === 'kitnet' ? '#d8c9b0' : '#e7e9ee', O);
      towerWin(sc, b, x0 + 1, z0 + 1, x1 - 1, z1 - 1, 0.4, h - (t === 'cobertura' ? 3 : 0), { fw: 3, ww: 1.5, wh: 1.6, col: '#3c5a7d', lit: true, maxRows: fl });
      const myF = t === 'cobertura' ? fl - 1 : Math.floor(fl * 0.6);
      sc.decal(b.front, [[x0 + 1.2, myF * 3 + 0.2, z1 - 0.9], [x1 - 1.2, myF * 3 + 0.2, z1 - 0.9], [x1 - 1.2, myF * 3 + 0.45, z1 - 0.9], [x0 + 1.2, myF * 3 + 0.45, z1 - 0.9]], '#ffc94d');
      if (t === 'cobertura') { sc.box(x0 + 2, z0 + 2, x1 - 4, z1 - 3, h, h + 3, '#bfe3ff', { id: id, a: 0.85 }); sc.rect(x1 - 3.8, z0 + 2, x1 - 1.4, z1 - 2, '#3cb7ee', { y: h + 0.1, water: 1 }); }
      doorOn(sc, b.front, cx - 1, cx + 1, 2.4, z1 - 1, '#24384f');
      return { top: h + 3, myF: myF };
    }
    case 'chacara': case 'fazenda': {
      const hw = Math.min(16, w * 0.3), hd = Math.min(11, d * 0.25), hx = cx - w * 0.2, hz = cz + d * 0.15;
      const b = sc.box(hx - hw / 2, hz - hd / 2, hx + hw / 2, hz + hd / 2, 0, 3.4, '#f1e6d2', O);
      sc.gable(hx - hw / 2 - 0.5, hz - hd / 2 - 0.8, hx + hw / 2 + 0.5, hz + hd / 2 + 0.8, 3.4, 2.8, '#a5503a', { id: id, wall: '#f1e6d2' });
      doorOn(sc, b.front, hx - 0.7, hx + 0.7, 2.2, hz + hd / 2); windowsOn(sc, b.front, hx - hw / 2 + 1, hx + hw / 2 - 1, 0, 3.4, hz + hd / 2, 'z', { y: 0.6, wh: 1.1, ww: 1.2, skip: function (r, c, n) { return false; } });
      if (t === 'fazenda') {
        const bx = cx + w * 0.22, bz = cz - d * 0.1;
        sc.box(bx - 7, bz - 5, bx + 7, bz + 5, 0, 5, '#b2352f', O); sc.gable(bx - 7.4, bz - 5.4, bx + 7.4, bz + 5.4, 5, 3.5, '#efe9df', { id: id, wall: '#b2352f' });
        sc.cyl(bx + 10, bz, 2.4, 0, 12, '#cfd3d8', { id: id, topCol: '#9aa0a8' });
        for (let i = 0; i < 8; i++) { const zz = cz - d * 0.45 + i * (d * 0.3 / 8); sc.rect(cx - w * 0.45, zz, cx - w * 0.05, zz + d * 0.02, i % 2 ? '#6aa04a' : '#83b85a', { y: 0.03 }); }
      }
      const rnd0 = seeded(id || t);
      for (let i = 0; i < Math.min(30, Math.round(w * d / 600) + 6); i++) { const tx = x0 + 2 + rnd0() * (w - 4), tz = z0 + 2 + rnd0() * (d - 4); if (Math.abs(tx - hx) < hw && Math.abs(tz - hz) < hd + 3) continue; tree(sc, tx, tz, 0.8 + rnd0() * 0.6); }
      return { top: 7 };
    }
    case 'garagem': { const b = sc.box(x0 + 0.5, z0 + 0.5, x1 - 0.5, z1 - 0.5, 0, 3, '#a8afbd', O); const n = Math.max(1, Math.floor(w / 3.2)); for (let i = 0; i < n; i++) { const xa = x0 + 1 + i * (w - 2) / n + 0.3; doorOn(sc, b.front, xa, xa + (w - 2) / n - 0.6, 2.4, z1 - 0.5, '#e4e7ec'); } return { top: 3 }; }
    case 'galpao': { const b = sc.box(x0 + 0.5, z0 + 0.5, x1 - 0.5, z1 - 0.5, 0, 6, '#9aa2b2', O); sc.gable(x0 + 0.3, z0 + 0.3, x1 - 0.3, z1 - 0.3, 6, 2, '#c4cad4', { id: id, wall: '#9aa2b2' }); for (let i = 0; i < 3; i++) { const xa = x0 + 2 + i * (w - 4) / 3 + 0.5; doorOn(sc, b.front, xa, xa + (w - 4) / 3 - 1, 4.5, z1 - 0.5, '#e4e7ec'); } return { top: 8 }; }
    case 'museu': { const b = sc.box(x0 + 1, z0 + 1, x1 - 1, z1 - 1, 0, 8, '#dfe3ea', O); windowsOn(sc, b.front, x0 + 2, x1 - 2, 0, 8, z1 - 1, 'z', { fw: 8, wh: 6, ww: 5, cw: 6, col: '#3f6d93', y: 0.3 }); sc.box(x0 + 3, z0 + 3, x1 - 3, z1 - 3, 8, 9, '#c4cad4', O); return { top: 9 }; }
    case 'piscina': { sc.rect(x0, z0, x1, z1, '#f2efe8', { y: 0.05, id: id }); sc.rect(x0 + 1, z0 + 1, x1 - 1, z1 - 1, '#38b6f0', { y: 0.08, id: id, water: 1 }); sc.anim = true; return { top: 1 }; }
    case 'heliponto': { sc.rect(x0, z0, x1, z1, '#3f4552', { y: 0.05, id: id }); sc.disc(cx, cz, Math.min(w, d) * 0.4, '#f4c21a', { y: 0.07, id: id }, 24); sc.disc(cx, cz, Math.min(w, d) * 0.34, '#3f4552', { y: 0.08, id: id }, 24); const s = Math.min(w, d) * 0.14; sc.rect(cx - s, cz - s * 1.4, cx - s * 0.55, cz + s * 1.4, '#fff', { y: 0.09 }); sc.rect(cx + s * 0.55, cz - s * 1.4, cx + s, cz + s * 1.4, '#fff', { y: 0.09 }); sc.rect(cx - s, cz - s * 0.22, cx + s, cz + s * 0.22, '#fff', { y: 0.09 }); return { top: 1 }; }
    case 'lavajato': { const b = sc.box(x0 + 1, z0 + 1, x0 + w * 0.45, z1 - 1, 0, 3.6, '#e9f3fb', O); windowsOn(sc, b.front, x0 + 1.5, x0 + w * 0.45 - 0.5, 0, 3.6, z1 - 1, 'z', { fw: 3.6, wh: 2, ww: 2.4, col: '#3f6d93', y: 0.3 }); canopy(sc, x0 + w * 0.5, z0 + 1.5, x1 - 1, z1 - 1.5, 4.4, '#2f8ee0', id); return { top: 5 }; }
    case 'posto': {
      canopy(sc, x0 + w * 0.08, z0 + d * 0.25, x0 + w * 0.68, z1 - d * 0.12, 5.6, '#e9443a', id, '#f5f5f5');
      for (let i = 0; i < 3; i++) { const px = x0 + w * 0.18 + i * w * 0.18; sc.box(px - 0.5, cz - 0.4, px + 0.5, cz + 0.4, 0, 1.6, '#f5f5f5', O); }
      const s = sc.box(x0 + w * 0.74, z0 + d * 0.2, x1 - 1, z0 + d * 0.62, 0, 3.5, '#f3f3f3', O); windowsOn(sc, s.front, x0 + w * 0.75, x1 - 1.5, 0, 3.5, z0 + d * 0.62, 'z', { fw: 3.5, wh: 2.2, ww: 2.5, col: '#3f6d93', y: 0.3 });
      return { top: 7 };
    }
    case 'loja': case 'restaurante': case 'academia': case 'mercado': {
      const C = { loja: ['#ffd1e3', '#ff5f9e', 4.2], restaurante: ['#ffe1c2', '#e8772e', 4.2], academia: ['#d9f7e6', '#21a366', 6.5], mercado: ['#fff1c4', '#e0a800', 5.5] }[t];
      const dz = t === 'mercado' ? d * 0.6 : d - 2, b = sc.box(x0 + 1, z0 + 1, x1 - 1, z0 + 1 + dz, 0, C[2], C[0], O);
      sc.decal(b.front, [[x0 + 1.2, C[2] - 1.2, z0 + 1 + dz + 0.06], [x1 - 1.2, C[2] - 1.2, z0 + 1 + dz + 0.06], [x1 - 1.2, C[2] - 0.2, z0 + 1 + dz + 0.06], [x0 + 1.2, C[2] - 0.2, z0 + 1 + dz + 0.06]], C[1]);
      windowsOn(sc, b.front, x0 + 1.5, x1 - 1.5, 0, C[2] - 1.4, z0 + 1 + dz, 'z', { fw: C[2] - 1.4, wh: C[2] - 2.2, ww: 2.6, cw: 3.2, col: '#355f86', y: 0.2 });
      if (t === 'mercado') for (let i = 0; i < Math.floor(w / 3); i++) sc.rect(x0 + 1 + i * 3, z0 + dz + 3, x0 + 1.15 + i * 3, z1 - 2, '#ffffff', { y: 0.05, a: 0.7 });
      return { top: C[2] + 1 };
    }
    case 'empresa': case 'predio': case 'hotel': {
      const h = t === 'predio' ? 48 : t === 'hotel' ? 56 : 38, tw = Math.min(w - 2, 24), td = Math.min(d - 2, 20);
      if (t === 'hotel') { const p = sc.box(x0 + 1, z0 + 1, x1 - 1, z1 - 1, 0, 6, '#f1e3c4', O); windowsOn(sc, p.front, x0 + 2, x1 - 2, 0, 6, z1 - 1, 'z', { fw: 6, wh: 4, ww: 3, col: '#3f6d93', y: 0.5 }); sc.rect(x1 - w * 0.35, z0 + 2, x1 - 2, z0 + d * 0.4, '#3cb7ee', { y: 6.1, water: 1 }); }
      const y0 = t === 'hotel' ? 6 : 0;
      const b = sc.box(cx - tw / 2, cz - td / 2, cx + tw / 2, cz + td / 2, y0, y0 + h, t === 'empresa' ? '#9fc7e8' : t === 'hotel' ? '#f7efe0' : '#eceef3', { id: id, shadow: true });
      towerWin(sc, b, cx - tw / 2, cz - td / 2, cx + tw / 2, cz + td / 2, y0 + 0.4, y0 + h, t === 'empresa' ? { fw: 3.4, wh: 2.8, ww: 2.9, cw: 3.1, col: '#2d5b86', lit: true } : { fw: 3, wh: 1.6, ww: 1.6, col: '#3c5a7d', lit: true });
      sc.box(cx - tw / 2 + 2, cz - td / 2 + 2, cx + tw / 2 - 2, cz + td / 2 - 2, y0 + h, y0 + h + 2.5, '#c9ced8', O);
      if (t === 'empresa') doorOn(sc, b.front, cx - 2, cx + 2, 3, cz + td / 2, '#1d3b5a');
      return { top: y0 + h + 3 };
    }
    case 'fabrica': {
      const fw = w - 3, fd = d * 0.62, h = 9, bz0 = z0 + 1.5;
      const b = sc.box(x0 + 1.5, bz0, x0 + 1.5 + fw, bz0 + fd, 0, h, o.col || '#c8c2dc', O);
      const n = Math.max(3, Math.floor(fw / 9));
      for (let i = 0; i < n; i++) { const xa = x0 + 1.5 + i * fw / n, xb = xa + fw / n; sc.face([[xa, h, bz0], [xb, h, bz0], [xb, h, bz0 + fd], [xa, h, bz0 + fd]], '#9e97b8', [xa + fw / n / 2, h - 1, bz0 + fd / 2], O); sc.face([[xa, h, bz0], [xa, h + 3.5, bz0], [xa, h + 3.5, bz0 + fd], [xa, h, bz0 + fd]], '#a9d4ff', [xa + 2, h, bz0 + fd / 2], O); sc.face([[xa, h + 3.5, bz0], [xb, h, bz0], [xb, h, bz0 + fd], [xa, h + 3.5, bz0 + fd]], '#8f88aa', [xa, h, bz0 + fd / 2], O); }
      for (let i = 0; i < Math.min(6, Math.floor(fw / 8)); i++) { const xa = x0 + 4 + i * (fw - 5) / Math.min(6, Math.floor(fw / 8)); doorOn(sc, b.front, xa, xa + 4, 4.5, bz0 + fd - 0.06, '#6f6a86'); }
      const ch = [[x0 + fw * 0.75, bz0 + fd * 0.3], [x0 + fw * 0.88, bz0 + fd * 0.3]];
      ch.slice(0, (o.ln || 1) > 1 ? 2 : 1).forEach(function (c) { sc.cyl(c[0], c[1], 1.3, 0, h + 12, '#b6b0c4', { id: id, topCol: '#555' }, 8); sc.smoke.push([c[0], h + 12.5, c[1]]); });
      sc.anim = true;
      for (let i = 0; i < 3; i++) { const tx = x0 + 6 + i * 9, tz = bz0 + fd + 5; sc.box(tx, tz, tx + 3, tz + 7, 0, 3, '#f5f5f5', O); sc.box(tx, tz + 7, tx + 3, tz + 9, 0, 2.4, o.col2 || '#7a5cff', O); }
      return { top: h + 13 };
    }
    case 'logistica': {
      const b = sc.box(x0 + 2, z0 + 2, x1 - 2, z0 + d * 0.6, 0, 11, '#c7ccd6', O);
      sc.box(x0 + 1.6, z0 + 1.6, x1 - 1.6, z0 + d * 0.6 + 0.4, 11, 11.6, '#a7aebb', O);
      const n = Math.max(3, Math.floor(w / 7)); for (let i = 0; i < n; i++) { const xa = x0 + 4 + i * (w - 8) / n; doorOn(sc, b.front, xa, xa + 3.5, 4, z0 + d * 0.6, '#5d6577'); if (i % 2 === 0) { sc.box(xa, z0 + d * 0.6 + 1, xa + 3, z0 + d * 0.6 + 10, 0, 3.4, '#ffffff', O); sc.box(xa, z0 + d * 0.6 + 10, xa + 3, z0 + d * 0.6 + 12.5, 0, 2.8, '#2f6fd6', O); } }
      return { top: 12 };
    }
    case 'usina': {
      const rows = Math.max(2, Math.floor(d / 6)), cols = Math.max(2, Math.floor(w / 9));
      for (let r = 0; r < Math.min(rows, 14); r++) for (let c = 0; c < Math.min(cols, 14); c++) {
        const px = x0 + 2 + c * (w - 4) / Math.min(cols, 14), pz = z0 + 2 + r * (d - 4) / Math.min(rows, 14), pw = (w - 4) / Math.min(cols, 14) - 1.2;
        sc.face([[px, 0.6, pz + 3], [px + pw, 0.6, pz + 3], [px + pw, 2.2, pz], [px, 2.2, pz]], '#22355e', null, { id: id, two: true, stroke: '#9fb3d9' });
      }
      sc.box(x1 - 6, z1 - 5, x1 - 1, z1 - 1, 0, 3, '#e8eaee', O);
      return { top: 4 };
    }
    case 'ilha': return model(sc, 'mansao', cx, cz, w, d, { id: id, palm: true });
    default: { const b = sc.box(x0 + 1, z0 + 1, x1 - 1, z1 - 1, 0, 4, '#ddd', O); return { top: 4, b: b }; }
  }
}
function canopy(sc, x0, z0, x1, z1, h, col, id, band) {
  [[x0 + 0.5, z0 + 0.5], [x1 - 1, z0 + 0.5], [x0 + 0.5, z1 - 1], [x1 - 1, z1 - 1]].forEach(function (p) { sc.box(p[0], p[1], p[0] + 0.5, p[1] + 0.5, 0, h, '#d8d8d8', { id: id, shadow: false }); });
  sc.box(x0, z0, x1, z1, h, h + 0.9, band || col, { id: id, shadow: true, cols: { top: '#f4f4f4', side: col } });
}

/* ambiente ao redor do lote (W x D, centrado na origem) */
function buildEnv(sc, env, W, D, seed) {
  const R = Math.max(W, D) * 2.2 + 140, r = seeded(seed), hw = W / 2, hd = D / 2;
  sc.sky = ENV[env] ? ENV[env].sky : ENV.city.sky;
  const grass = env === 'farm' ? '#86b25a' : env === 'mountain' ? '#6f9d5a' : env === 'beach' ? '#e9d8a8' : env === 'city' ? '#9aa392' : '#7fb35a';
  if (env === 'island') {
    sc.rect(-R * 2, -R * 2, R * 2, R * 2, '#2a90d8', { y: 0, water: 1 });
    sc.disc(0, 0, Math.max(W, D) * 0.9 + 18, '#e8d6a2', { y: 0.01 }, 22);
    sc.disc(0, 0, Math.max(W, D) * 0.75 + 8, '#7fb35a', { y: 0.015 }, 22);
    sc.waves.push({ x0: -R, x1: R, z: -(Math.max(W, D) * 0.9 + 20), dir: 1 });
    sc.anim = true;
    for (let i = 0; i < 14; i++) { const a = r() * Math.PI * 2, rr = Math.max(W, D) * 0.6 + 6 + r() * 10; tree(sc, Math.cos(a) * rr, Math.sin(a) * rr, 0.9 + r() * 0.4, 'palm'); }
    sc.rect(hw * 0.3, Math.max(W, D) * 0.85 + 12, hw * 0.3 + 3, Math.max(W, D) * 0.85 + 34, '#a77d52', { y: 0.2 });
    return;
  }
  sc.rect(-R, -R, R, R, grass, { y: 0 });
  if (env === 'beach' || env === 'lake') {
    const sz = -hd - 24;
    if (env === 'beach') sc.rect(-R, sz - 20, R, sz, '#f0e2b6', { y: 0.008 });
    sc.rect(-R, -R, R, sz - (env === 'beach' ? 20 : 0), env === 'beach' ? '#2b93d9' : '#3c88b5', { y: 0.01, water: 1 });
    sc.waves.push({ x0: -R * 0.8, x1: R * 0.8, z: sz - (env === 'beach' ? 20 : 0), dir: 1 }); sc.anim = true;
    for (let i = 0; i < 16; i++) { const x = -R * 0.6 + r() * R * 1.2, z = -hd - 6 - r() * 20; if (Math.abs(x) < hw + 3 && z > -hd - 8) continue; tree(sc, x, z, 0.8 + r() * 0.5, env === 'beach' ? 'palm' : null); }
    if (env === 'beach') for (let i = 0; i < 6; i++) { const x = -R * 0.5 + r() * R, z = sz - 6 - r() * 10; sc.disc(x, z, 1.6, i % 2 ? '#ff6b6b' : '#ffd166', { y: 0.06 }, 8); }
  }
  // rua na frente
  const roadZ = hd + 4;
  sc.rect(-R, roadZ, R, roadZ + 9, env === 'farm' || env === 'rural' ? '#b89a6c' : '#4b4f58', { y: 0.012 });
  if (!(env === 'farm' || env === 'rural')) {
    for (let x = -R; x < R; x += 8) sc.rect(x, roadZ + 4.3, x + 4, roadZ + 4.7, '#f2f2f2', { y: 0.02 });
    sc.rect(-R, roadZ - 2.6, R, roadZ, '#d2d4d8', { y: 0.014 });
  }
  if (env === 'city') {
    // vizinhos
    for (let side = -1; side <= 1; side += 2) for (let i = 0; i < 3; i++) {
      const w = 12 + r() * 10, d = 12 + r() * 10, h = (side > 0 ? 6 + r() * 12 : 8 + r() * 26), x = side * (hw + 14 + w / 2), z = -hd + i * (D / 3 + 10) - 4;
      const b = sc.box(x - w / 2, z - d / 2, x + w / 2, z + d / 2, 0, h, ['#cfd3db', '#e3dccf', '#bcc4d0', '#d9cfc2'][i % 4]);
      towerWin(sc, b, x - w / 2, z - d / 2, x + w / 2, z + d / 2, 0.5, h, { fw: 3, wh: 1.5, ww: 1.5, col: '#4d6a8a', maxRows: 18 });
    }
    for (let i = 0; i < 4; i++) { const w = 16 + r() * 12, h = 14 + r() * 46, x = -hw + i * (W / 3) - 6, z = -hd - 18 - w / 2; const b = sc.box(x - w / 2, z - w / 2, x + w / 2, z + w / 2, 0, h, '#c6ccd6'); windowsOn(sc, b.front, x - w / 2, x + w / 2, 0.5, h, z + w / 2, 'z', { fw: 3, wh: 1.5, ww: 1.5, col: '#4d6a8a', maxRows: 18 }); }
    for (let x = -hw; x <= hw; x += 9) tree(sc, x, roadZ - 1.3, 0.55);
  }
  if (env === 'suburb') for (let side = -1; side <= 1; side += 2) { const x = side * (hw + 16); model(sc, 'casa', x, 0, 12, 12, {}); tree(sc, x, 10, 0.8); }
  if (env === 'rural' || env === 'farm' || env === 'mountain') {
    for (let i = 0; i < 26; i++) { const a = r() * Math.PI * 2, rr = Math.max(hw, hd) + 10 + r() * 60, x = Math.cos(a) * rr, z = Math.sin(a) * rr; if (z > hd && z < roadZ + 12) continue; tree(sc, x, z, 0.8 + r() * 0.7, env === 'mountain' ? 'pine' : null); }
  }
  if (env === 'mountain') {
    for (let i = 0; i < 5; i++) { const x = -R * 0.7 + i * R * 0.35 + r() * 20, z = -R * 0.75 - r() * 40, rr = 60 + r() * 50; sc.cone(x, z, rr, 0, rr * 0.9, i % 2 ? '#6c8f6a' : '#7c9c76', { shadow: false }, 8); }
  }
  // lote
  sc.rect(-hw, -hd, hw, hd, env === 'beach' ? '#e3d19b' : env === 'city' ? '#a9b59a' : '#8cc062', { y: 0.02, stroke: 'rgba(255,255,255,.75)', lw: 1.6 });
}

/* distribui as construcoes no lote (prateleiras) */
function layoutBuilds(l) {
  const W = Math.sqrt(l.area * 1.3), D = l.area / W, items = l.builds.map(function (b) { const B = BUILD[b.t], s = Math.sqrt(B.area); return { b: b, w: s * 1.15, d: s * 0.87 }; });
  let f = 0.92, out = [];
  for (let tries = 0; tries < 12; tries++) {
    out = []; let x = -W / 2 + 1, z = -D / 2 + 1, rowD = 0, ok = true;
    items.forEach(function (it) {
      const w = it.w * f, d = it.d * f;
      if (x + w > W / 2 - 1 && x > -W / 2 + 1.5) { x = -W / 2 + 1; z += rowD + 1; rowD = 0; }
      out.push({ b: it.b, cx: x + w / 2, cz: z + d / 2, w: w, d: d });
      x += w + 1; rowD = Math.max(rowD, d);
    });
    if (z + rowD > D / 2 - 1) ok = false;
    if (ok) break; f *= 0.9;
  }
  return { W: W, D: D, items: out };
}

/* cena de um terreno seu (ou doado) */
function sceneLand(sc, l, sel) {
  sc.clear();
  const L = layoutBuilds(l), env = l.env || envOfCity(l.city);
  buildEnv(sc, env, L.W, L.D, l.id);
  let maxTop = 4;
  L.items.forEach(function (it) {
    const b = it.b, B = BUILD[b.t], id = 'b:' + b.id;
    const prog = b.ready ? 1 : Math.min(1, (S.day - b.start) / Math.max(1, b.done - b.start));
    const r = model(sc, b.t, it.cx, it.cz, it.w, it.d, { id: id, wip: !b.ready, prog: prog, h: B.h * 0.5, palm: env === 'beach', ln: b.m && b.m.ln, col: b.t === 'fabrica' && b.m && b.m.prod ? FAB[b.m.prod].c : null });
    maxTop = Math.max(maxTop, r.top || 4);
    const inc = b.ready && B.inc ? bzExpect({ l: l, b: b }) : 0;
    if (L.items.length <= 8 || sel === b.id) sc.label([it.cx, (r.top || 4) + 1.5, it.cz], B.n.replace(/\s*\(.*\)/, ''), b.ready ? (inc ? (inc >= 0 ? '+' : '') + short(inc) + '/mês' : B.vagas ? B.vagas + ' vagas' : 'Pronto') : 'Em obra · ' + Math.max(0, b.done - S.day) + 'd', id, inc < 0 ? '#ffaaaa' : b.ready ? '#8ff0bf' : '#ffd38a');
  });
  if (!L.items.length) sc.label([0, 2, 0], 'Terreno vazio', 'toque para construir', 'plot', '#ffd38a');
  sc.ground.push({ pts: [[-L.W / 2, 0.03, -L.D / 2], [L.W / 2, 0.03, -L.D / 2], [L.W / 2, 0.03, L.D / 2], [-L.W / 2, 0.03, L.D / 2]], fill: 'rgba(0,0,0,0)', id: 'plot' });
  if (L.items.length) {
    let a = 1e9, b = -1e9, c = 1e9, d = -1e9;
    L.items.forEach(function (it) { a = Math.min(a, it.cx - it.w / 2); b = Math.max(b, it.cx + it.w / 2); c = Math.min(c, it.cz - it.d / 2); d = Math.max(d, it.cz + it.d / 2); });
    const r = Math.max(18, (b - a) / 2, (d - c) / 2);
    sc.fit(r, maxTop, sc._first !== false, (a + b) / 2, (c + d) / 2, 2.4);
  } else sc.fit(Math.max(L.W, L.D) / 2, maxTop, sc._first !== false);
  sc._first = false;
  return L;
}
/* cena de uma casa/apartamento comprado na loja (seu ou de alguem) */
function sceneHome(sc, a) {
  sc.clear();
  const t = homeType(a.name), env = t === 'ilha' ? 'island' : envOfName(a.name);
  const size = { casa: [20, 18], sobrado: [22, 20], mansao: [46, 40], apto: [26, 22], cobertura: [28, 24], kitnet: [16, 14], chacara: [70, 60], fazenda: [150, 120], ilha: [40, 34] }[t] || [20, 18];
  const env2 = env === 'city' && (t === 'casa' || t === 'sobrado' || t === 'mansao') ? 'suburb' : env;
  buildEnv(sc, env2, size[0], size[1], a.id);
  const r = model(sc, t, 0, 0, size[0] - 2, size[1] - 2, { id: 'home', palm: env === 'beach' || env === 'island' });
  for (let i = 0; i < Math.min(a.vagas || 0, 4); i++) sc.rect(size[0] / 2 - 6 + 0, size[1] / 2 - 4 - i * 0, size[0] / 2 - 1, size[1] / 2 - 1, '#c9ccd2', { y: 0.03 });
  sc.label([0, (r.top || 6) + 2, 0], HOME_T[t] + (r.myF != null ? ' · ' + (r.myF + 1) + 'º andar' : ''), ENV[env2].n + ' · ' + short(a.value), 'home', '#ffd38a');
  sc.fit(Math.max(size[0], size[1]) / 2 + 6, r.top || 6, true, 0, 0, 2.8);
  return { t: t, env: env2 };
}
/* lote vazio (previa na compra) */
function sceneEmpty(sc, area, city) {
  sc.clear();
  const W = Math.sqrt(area * 1.3), D = area / W, env = envOfCity(city);
  buildEnv(sc, env, W, D, city + area);
  sc.label([0, 2, 0], fmtInt(area) + ' m²', ENV[env].n + ' · ' + city, null, '#ffd38a');
  sc.fit(Math.max(W, D) / 2, 4, sc._first !== false); sc._first = false;
}

/* ---------- tela do mapa ---------- */
function mapList() {
  const out = [];
  S.lands.filter(function (l) { return !l.owner; }).forEach(function (l) { out.push({ k: 'L:' + l.id, t: 'land', o: l, n: l.city, sub: fmtInt(l.area) + ' m² · ' + l.builds.length + ' obra' + (l.builds.length === 1 ? '' : 's'), env: l.env || envOfCity(l.city), v: landValue(l) }); });
  S.assets.filter(function (a) { return mine(a) && a.kind === 'imovel'; }).forEach(function (a) { out.push({ k: 'A:' + a.id, t: 'home', o: a, n: a.name.replace(/\s*\(.*\)/, ''), sub: HOME_T[homeType(a.name)] + ' · ' + (a.vagas || 0) + ' vagas', env: envOfName(a.name), v: a.value }); });
  return out;
}
function drawMap() {
  const V = $('#view');
  const list = mapList();
  if (!UI.mapSel || !list.some(function (x) { return x.k === UI.mapSel; })) UI.mapSel = list.length ? list[0].k : null;
  V.innerHTML = '<div class="m3-wrap"><div class="map-top glass" id="mtop"></div>' +
    '<div class="m3-row"><div class="m3-strip" id="mstrip"></div><div class="m3-fix"><button class="m3-fb" id="m3new" style="--c:#ffc94d">' + ic('plus') + '<small>Terreno</small></button><button class="m3-fb" id="m3all" style="--c:#7cc4ff">' + ic('grid') + '<small>Todos</small></button><button class="m3-fb" id="m3emp" style="--c:#a78bfa">' + ic('building2') + '<small>Empresas</small></button></div></div>' +
    '<div class="m3-stage"><canvas id="m3"></canvas><div class="m3-tag" id="m3tag"></div><div class="m3-help">Arraste para girar · pinça para zoom · toque duplo centraliza</div></div>' +
    '<div class="m3-acts" id="m3acts"></div></div>';
  UI.m3 = new Scene3D($('#m3'), { spin: true, onTap: mapTap });
  $('#m3new').onclick = function () { SFX.play('tap'); openBuyLand(); };
  $('#m3all').onclick = function () { SFX.play('tap'); openAllProps(); };
  $('#m3emp').onclick = function () { SFX.play('tap'); openPhone('empresas'); };
  dragScroll($('#mstrip'));
  mapRefresh(true);
}
function drawMapSoft() { if ($('#m3') && UI.m3 && !UI.m3.dead) mapRefresh(false); }
function mapRefresh(first) {
  const list = mapList(), cur = list.find(function (x) { return x.k === UI.mapSel; });
  const tl = S.lands.filter(function (l) { return !l.owner; }), area = tl.reduce(function (s, l) { return s + l.area; }, 0), inc = businessIncome();
  $('#mtop').innerHTML = '<div><small>Imóveis</small><b>' + (list.length - tl.length) + '</b></div><div><small>Terrenos</small><b>' + tl.length + ' · ' + (area >= 1e4 ? (area / 1e4).toFixed(1).replace('.', ',') + ' ha' : fmtInt(area) + ' m²') + '</b></div><div><small>Negócios</small><b class="' + (inc < 0 ? 'down' : 'up') + '">' + short(inc) + '/mês</b></div><div><small>Vagas</small><b>' + vehicles().length + '/' + garageCap() + '</b></div>';
  $('#mstrip').innerHTML = list.map(function (x) {
    const E = ENV[x.env] || ENV.city;
    return '<button class="m3-card' + (x.k === UI.mapSel ? ' on' : '') + '" data-k="' + x.k + '"><i>' + ic(x.t === 'land' ? 'map' : 'home') + '</i><span><b>' + esc(x.n) + '</b><small>' + x.sub + '</small><em>' + ic(E.ic) + E.n + ' · ' + short(x.v) + '</em></span></button>';
  }).join('') + '<button class="m3-card add" data-k="new"><i>' + ic('plus') + '</i><span><b>Comprar terreno</b><small>escolha cidade, praia, serra...</small></span></button>';
  const ab = $('#m3all'); if (ab) ab.querySelector('small').textContent = 'Todos · ' + list.length;
  $('#mstrip').onclick = function (e) {
    if ($('#mstrip')._dragged) return;
    const b = e.target.closest('[data-k]'); if (!b) return; SFX.play('tap');
    if (b.dataset.k === 'new') return openBuyLand();
    UI.mapSel = b.dataset.k; UI.m3._first = true; mapRefresh(true);
  };
  if (first) { const on = $('#mstrip .m3-card.on'); if (on) on.scrollIntoView({ block: 'nearest', inline: 'center' }); }
  const sc = UI.m3;
  if (!cur) {
    sceneEmpty(sc, 1000, 'Balneário Camboriú');
    $('#m3tag').innerHTML = ic('sparkle') + 'Você ainda não tem imóveis. Compre um terreno e construa!';
    $('#m3acts').innerHTML = '<button class="btn primary" id="m3buy">' + ic('plus') + 'Comprar terreno</button>';
    $('#m3buy').onclick = openBuyLand;
    return;
  }
  const E = ENV[cur.env] || ENV.city;
  if (cur.t === 'land') {
    const l = cur.o; sceneLand(sc, l);
    const inc0 = l.builds.reduce(function (s, b) { return s + (b.ready && BUILD[b.t].inc ? bzExpect({ l: l, b: b }) : 0); }, 0);
    $('#m3tag').innerHTML = ic(E.ic) + '<b>' + (E.n === l.city ? E.n : E.n + ' · ' + esc(l.city)) + '</b><span>' + fmtInt(landUsed(l)) + ' de ' + fmtInt(l.area) + ' m² usados' + (inc0 ? ' · ' + (inc0 >= 0 ? '+' : '') + short(inc0) + '/mês' : '') + '</span>';
    $('#m3acts').innerHTML = '<button class="btn glass" id="m3det">' + ic('list') + 'Detalhes</button><button class="btn primary" id="m3build">' + ic('crane') + 'Construir</button>';
    $('#m3det').onclick = function () { openLand(l.id); };
    $('#m3build').onclick = function () { openBuild(l, function () { drawMapSoft(); }); };
  } else {
    const a = cur.o, info = sceneHome(sc, a);
    $('#m3tag').innerHTML = ic(E.ic) + '<b>' + HOME_T[info.t] + ' · ' + (ENV[info.env] || E).n + '</b><span>' + esc(a.name) + '</span>';
    $('#m3acts').innerHTML = '<button class="btn glass" id="m3det">' + ic('list') + 'Detalhes</button><button class="btn primary" id="m3buy">' + ic('plus') + 'Comprar terreno</button>';
    $('#m3det').onclick = function () { openAsset(a.id); };
    $('#m3buy').onclick = openBuyLand;
  }
}
function mapTap(id) {
  const cur = mapList().find(function (x) { return x.k === UI.mapSel; });
  if (!cur) return openBuyLand();
  if (cur.t === 'home') { if (id) openAsset(cur.o.id); return; }
  const l = cur.o;
  if (!id) return;
  SFX.play('tap');
  if (id === 'plot') return openBuild(l, function () { drawMapSoft(); });
  const bid = id.slice(2), b = l.builds.find(function (x) { return x.id === bid; }); if (!b) return;
  if (b.ready && BUILD[b.t].inc) return openBiz('L:' + l.id + ':' + b.id);
  openBuildInfo(l, b);
}
function openBuildInfo(l, b) {
  const B = BUILD[b.t];
  const w = sheet({ title: B.n, sub: l.city + (b.ready ? ' · pronto' : ' · em obra'), icon: b.ready ? B.icon : 'crane', color: B.c, cls: 'dlg',
    body: '<div class="stat-grid two"><div class="st glass"><small>Custou</small><b>' + short(b.cost) + '</b></div><div class="st glass"><small>Vale hoje</small><b>' + short(b.value || b.cost) + '</b></div>' +
      (B.vagas ? '<div class="st glass"><small>Vagas</small><b>' + B.vagas + '</b></div>' : '') + '<div class="st glass"><small>' + (b.ready ? 'Área' : 'Fica pronto em') + '</small><b>' + (b.ready ? fmtInt(B.area) + ' m²' : Math.max(0, b.done - S.day) + ' dia(s)') + '</b></div></div>',
    foot: '<button class="btn danger" data-x="demo">' + ic('trash') + 'Demolir</button><button class="btn glass" data-x="ok">Fechar</button>' });
  w.querySelector('[data-x=ok]').onclick = function () { closeSheet(w); };
  w.querySelector('[data-x=demo]').onclick = function () { confirmBox({ title: 'Demolir ' + B.n + '?', text: 'Você não recupera o valor da obra.', danger: true, okLabel: 'Demolir', onOk: function () { if (res(demolish(l.id, b.id))) { closeSheet(w); refresh(); } } }); };
}
/* visao 3D numa janela (casa de alguem, previa) */
function open3D(title, sub, fill) {
  const w = sheet({ title: title, sub: sub, icon: 'home', color: '#7cc4ff', cls: 'tall m3-sheet', body: '<div class="m3-stage in-sheet"><canvas class="m3c"></canvas><div class="m3-help">Arraste para girar · pinça para zoom</div></div><div class="m3-info"></div>' });
  const sc = new Scene3D(w.querySelector('.m3c'), { spin: true });
  fill(sc, w.querySelector('.m3-info'));
  return w;
}

/* arrastar a faixa com o dedo ou o mouse (sem limite de cards) */
function dragScroll(el) {
  if (!el || el._ds) return; el._ds = true;
  let st = null;
  el.addEventListener('pointerdown', function (e) { if (e.pointerType === 'touch') return; st = { x: e.clientX, l: el.scrollLeft, m: 0 }; el._dragged = false; });
  el.addEventListener('pointermove', function (e) { if (!st) return; const dx = e.clientX - st.x; st.m = Math.max(st.m, Math.abs(dx)); if (st.m > 6) { el.scrollLeft = st.l - dx; el._dragged = true; } });
  window.addEventListener('pointerup', function () { if (!st) return; st = null; setTimeout(function () { el._dragged = false; }, 30); });
  el.addEventListener('wheel', function (e) { if (Math.abs(e.deltaY) > Math.abs(e.deltaX)) { el.scrollLeft += e.deltaY; e.preventDefault(); } }, { passive: false });
}
/* todos os imoveis e terrenos numa grade */
function openAllProps() {
  const list = mapList();
  const tot = list.reduce(function (s, x) { return s + (x.v || 0); }, 0);
  const w = sheet({ title: 'Todos os seus imóveis', sub: list.length + ' no total · ' + short(tot), icon: 'grid', color: '#7cc4ff', cls: 'tall', pause: true,
    body: '<div class="ap-grid">' + list.map(function (x) {
      const E = ENV[x.env] || ENV.city;
      return '<button class="ap-card" data-k="' + x.k + '" style="--c:' + (x.t === 'land' ? '#6ee7a8' : '#7cc4ff') + '"><i>' + ic(x.t === 'land' ? 'map' : 'home') + '</i><b>' + esc(x.n) + '</b><small>' + x.sub + '</small><em>' + ic(E.ic) + E.n + '</em><u class="hv">' + short(x.v) + '</u></button>';
    }).join('') + '<button class="ap-card add" data-k="new" style="--c:#ffc94d"><i>' + ic('plus') + '</i><b>Comprar terreno</b><small>cidade, praia, serra, campo...</small></button></div>' });
  w.body.onclick = function (e) {
    const b = e.target.closest('[data-k]'); if (!b) return; SFX.play('tap'); closeSheet(w);
    if (b.dataset.k === 'new') return openBuyLand();
    UI.mapSel = b.dataset.k; if (UI.view !== 'map') return setView('map');
    if (UI.m3) UI.m3._first = true; mapRefresh(true);
  };
}
