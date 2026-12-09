'use strict';
/* Base de interface: preferencias, som, toasts, folhas (sheets), intro, login, cadastro, loteria. */
const $ = function (s, r) { return (r || document).querySelector(s); };
const $$ = function (s, r) { return Array.from((r || document).querySelectorAll(s)); };
function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
function fmtInt(v) { return Math.round(v).toLocaleString('pt-BR'); }
function parseAmt(s) { const d = String(s).replace(/\D/g, ''); return d ? parseInt(d, 10) : 0; }
function initials(n) { return String(n || '?').trim().split(/\s+/).slice(0, 2).map(function (w) { return w[0]; }).join('').toUpperCase(); }

restoreIfEmpty(); // recupera o progresso do arquivo do app se o WebView foi limpo
const PREFS = window.PREFS = (function () {
  const d = { quality: 'alto', fps: false, particles: true, tilt: true, sound: true, haptics: true };
  try { return Object.assign(d, JSON.parse(localStorage.getItem('bilhao_prefs') || '{}')); } catch (e) { return d; }
})();
function savePrefs() { localStorage.setItem('bilhao_prefs', JSON.stringify(PREFS)); applyPrefs(); }
function applyPrefs() {
  const b = document.body;
  b.classList.remove('q-alto', 'q-medio', 'q-baixo');
  b.classList.add('q-' + PREFS.quality);
  b.classList.toggle('no-particles', !PREFS.particles || PREFS.quality === 'baixo');
  $('#fps').hidden = !PREFS.fps;
}

const UI = { blocking: 0, view: 'home', giftTo: null, shopPath: [], tree: null };

/* ---------- som ---------- */
const SFX = {
  ctx: null, out: null, last: {},
  init: function () {
    if (this.ctx) { if (this.ctx.state === 'suspended') this.ctx.resume(); return this.ctx; }
    const c = this.ctx = new (window.AudioContext || window.webkitAudioContext)();
    const comp = c.createDynamicsCompressor(); comp.threshold.value = -14; comp.ratio.value = 4;
    const master = c.createGain(); master.gain.value = PREFS.volume != null ? PREFS.volume : 0.9;
    const dl = c.createDelay(); dl.delayTime.value = 0.16; const fb = c.createGain(); fb.gain.value = 0.22; const wet = c.createGain(); wet.gain.value = 0.18;
    master.connect(comp); master.connect(dl); dl.connect(fb); fb.connect(dl); dl.connect(wet); wet.connect(comp); comp.connect(c.destination);
    this.out = master; return c;
  },
  // nota com envelope suave e harmonicos (sino)
  tone: function (f, t, d, v, wave, bell) {
    const c = this.ctx, g = c.createGain();
    g.gain.setValueAtTime(0.0001, t); g.gain.exponentialRampToValueAtTime(v, t + 0.006); g.gain.exponentialRampToValueAtTime(0.0001, t + d);
    g.connect(this.out);
    (bell ? [[1, 1], [2.01, 0.35], [3.98, 0.12]] : [[1, 1]]).forEach(function (h) {
      const o = c.createOscillator(), hg = c.createGain(); o.type = wave || 'sine'; o.frequency.setValueAtTime(f * h[0], t);
      hg.gain.value = h[1]; o.connect(hg); hg.connect(g); o.start(t); o.stop(t + d + 0.05);
    });
  },
  sweep: function (f0, f1, t, d, v, wave) {
    const c = this.ctx, o = c.createOscillator(), g = c.createGain(); o.type = wave || 'sine';
    o.frequency.setValueAtTime(f0, t); o.frequency.exponentialRampToValueAtTime(f1, t + d);
    g.gain.setValueAtTime(0.0001, t); g.gain.exponentialRampToValueAtTime(v, t + 0.008); g.gain.exponentialRampToValueAtTime(0.0001, t + d);
    o.connect(g); g.connect(this.out); o.start(t); o.stop(t + d + 0.03);
  },
  noise: function (t, d, v, hp) {
    const c = this.ctx, n = Math.floor(c.sampleRate * d), buf = c.createBuffer(1, n, c.sampleRate), ch = buf.getChannelData(0);
    for (let i = 0; i < n; i++) ch[i] = (Math.random() * 2 - 1) * (1 - i / n);
    const src = c.createBufferSource(), f = c.createBiquadFilter(), g = c.createGain(); src.buffer = buf;
    f.type = 'bandpass'; f.frequency.setValueAtTime(hp || 3000, t); f.frequency.exponentialRampToValueAtTime((hp || 3000) * 2.5, t + d); f.Q.value = 0.8;
    g.gain.value = v; src.connect(f); f.connect(g); g.connect(this.out); src.start(t);
  },
  play: function (type) {
    if (!PREFS.sound) return;
    try {
      const c = this.init(), t = c.currentTime + 0.005, now = performance.now();
      if (this.last[type] && now - this.last[type] < 45) return; this.last[type] = now;
      const T = this.tone.bind(this), W = this.sweep.bind(this), N = this.noise.bind(this);
      switch (type) {
        case 'tick': W(1900, 1300, t, 0.035, 0.05, 'triangle'); break;
        case 'tap': W(900, 1400, t, 0.05, 0.07, 'sine'); T(2200, t, 0.03, 0.015); break;
        case 'open': W(380, 760, t, 0.11, 0.08); T(1046, t + 0.06, 0.12, 0.03, 'sine', true); break;
        case 'close': N(t, 0.12, 0.05, 1800); W(700, 340, t, 0.1, 0.05); break;
        case 'bag': T(1318, t, 0.09, 0.08, 'triangle'); T(1975, t + 0.06, 0.22, 0.07, 'sine', true); N(t, 0.04, 0.03, 6000); break;
        case 'buy': // ka-ching: abertura da gaveta + sino
          N(t, 0.07, 0.08, 2500); T(196, t, 0.08, 0.1, 'triangle');
          T(1568, t + 0.08, 0.5, 0.09, 'sine', true); T(2093, t + 0.13, 0.6, 0.08, 'sine', true); break;
        case 'success': [523, 659, 784, 1047].forEach(function (f, i) { T(f, t + i * 0.07, 0.45, 0.07, 'sine', true); }); T(1568, t + 0.3, 0.7, 0.05, 'sine', true); break;
        case 'err': T(220, t, 0.12, 0.08, 'triangle'); T(185, t + 0.1, 0.18, 0.08, 'triangle'); break;
        case 'win': [523, 659, 784, 1047, 1319, 1568].forEach(function (f, i) { T(f, t + i * 0.09, 0.6, 0.07, 'sine', true); }); N(t + 0.5, 0.5, 0.04, 5000); break;
        case 'ball': W(600, 1500, t, 0.07, 0.07, 'triangle'); T(1760, t + 0.05, 0.12, 0.03); break;
        case 'month': T(659, t, 0.25, 0.06, 'sine', true); T(988, t + 0.09, 0.4, 0.06, 'sine', true); break;
        case 'coin': T(1976, t, 0.08, 0.07, 'square'); T(2637, t + 0.07, 0.35, 0.05, 'sine', true); break;
        default: W(800, 1100, t, 0.04, 0.05);
      }
    } catch (e) {}
  },
};
// clique sutil em qualquer botao (sem repetir com sons especificos)
document.addEventListener('pointerdown', function (e) {
  if (e.target.closest && e.target.closest('button, .chip, [data-item], .app')) SFX.play('tick');
}, true);
function buzz(ms) { if (PREFS.haptics && navigator.vibrate) try { navigator.vibrate(ms || 10); } catch (e) {} }

/* ---------- toast ---------- */
function toast(msg, type) {
  const el = document.createElement('div');
  el.className = 'toast ' + (type || 'ok');
  el.innerHTML = ic(type === 'err' ? 'alert' : type === 'info' ? 'info' : 'check') + '<span>' + esc(msg) + '</span>';
  $('#toasts').appendChild(el);
  requestAnimationFrame(function () { el.classList.add('in'); });
  setTimeout(function () { el.classList.remove('in'); setTimeout(function () { el.remove(); }, 400); }, type === 'err' ? 3400 : 2600);
  const all = $$('#toasts .toast'); if (all.length > 3) all[0].remove();
  if (type === 'err') SFX.play('err');
}
function res(r) { toast(r.msg, r.ok ? 'ok' : 'err'); if (r.ok) SFX.play('buy'); return r.ok; }

/* ---------- folhas / modais ---------- */
function sheet(o) {
  const w = document.createElement('div');
  w.className = 'sheet-wrap ' + (o.cls || '');
  w.innerHTML = '<div class="scrim"></div><div class="sheet glass">' + (o.cls && o.cls.indexOf('dlg') >= 0 ? '' : '<div class="grab"></div>') +
    '<div class="sheet-head">' + (o.icon ? '<div class="sh-ic" style="--c:' + (o.color || '#ffc94d') + '">' + ic(o.icon) + '</div>' : '') +
    '<div class="sh-t"><b>' + o.title + '</b>' + (o.sub ? '<small>' + o.sub + '</small>' : '') + '</div>' +
    (o.noclose ? '' : '<button class="icbtn sm" data-close>' + ic('x') + '</button>') + '</div>' +
    '<div class="sheet-body">' + (o.body || '') + '</div>' + (o.foot ? '<div class="sheet-foot">' + o.foot + '</div>' : '') + '</div>';
  $('#layer').appendChild(w);
  w._pause = !!o.pause; if (w._pause) UI.blocking++;
  requestAnimationFrame(function () { requestAnimationFrame(function () { w.classList.add('in'); }); });
  w._t = performance.now();
  if (!o.noclose) { w.querySelector('.scrim').onclick = function () { if (performance.now() - w._t > 450) closeSheet(w); }; w.querySelector('[data-close]').onclick = function () { closeSheet(w); }; }
  w.close = function () { closeSheet(w); };
  w.body = w.querySelector('.sheet-body');
  w.foot = w.querySelector('.sheet-foot');
  w.setBody = function (h) { w.body.innerHTML = h; };
  SFX.play('open');
  return w;
}
function closeSheet(w) {
  if (!w || w._closed) return;
  w._closed = true; w.classList.remove('in'); SFX.play('close');
  if (w._pause) UI.blocking--;
  if (w.onclose) w.onclose();
  setTimeout(function () { w.remove(); }, 320);
}
function closeAllSheets() { $$('#layer .sheet-wrap').forEach(closeSheet); }

function confirmBox(o) {
  const w = sheet({ title: o.title, icon: o.icon || 'info', color: o.color || (o.danger ? '#ff6b6b' : '#ffc94d'), cls: 'dlg', pause: true,
    body: '<p class="txt">' + o.text + '</p>',
    foot: '<button class="btn glass" data-no>' + (o.noLabel || 'Cancelar') + '</button><button class="btn ' + (o.danger ? 'danger' : 'primary') + '" data-yes>' + (o.okLabel || 'Confirmar') + '</button>' });
  w.querySelector('[data-no]').onclick = function () { closeSheet(w); o.onNo && o.onNo(); };
  w.querySelector('[data-yes]').onclick = function () { closeSheet(w); o.onOk && o.onOk(); };
  return w;
}

function askText(o) {
  const w = sheet({ title: o.title, sub: o.sub, icon: o.icon || 'edit', color: o.color, cls: 'dlg', pause: true,
    body: '<label class="field">' + ic(o.fieldIcon || 'user') + '<input id="ask-t" maxlength="' + (o.max || 24) + '" placeholder="' + esc(o.placeholder || '') + '" value="' + esc(o.value || '') + '"></label>' + (o.extra || ''),
    foot: '<button class="btn primary" data-ok>' + (o.okLabel || 'Salvar') + '</button>' });
  const inp = w.querySelector('#ask-t');
  setTimeout(function () { inp.focus(); }, 300);
  function go() { const v = inp.value.trim(); if (!v && !o.allowEmpty) { shake(inp.parentNode); return; } if (o.ok(v, w) !== false) closeSheet(w); }
  w.querySelector('[data-ok]').onclick = go;
  inp.onkeydown = function (e) { if (e.key === 'Enter') go(); };
  return w;
}

/* valor em dinheiro com o tecladinho do proprio banco (nao abre o teclado do celular).
   o.from: de onde pode sair (['roxo','verde','ipe','cash']); checa o saldo da origem escolhida.
   o.ok(valor, janela, origem) */
function srcChip(k, on, attr) {
  const B = BANKS[k], c = B ? B.c : '#9aa3b5';
  return '<button class="src' + (on ? ' on' : '') + '" data-' + (attr || 'src') + '="' + k + '" style="--c:' + c + '"><i>' + ic(B ? B.ic : 'cash') + '</i><span><small>' + (B ? B.short : 'Na mão') + '</small><b class="hv">' + short(bankBal(k)) + '</b></span></button>';
}
function payChips(cur, attr) {
  const v = { conta: 'roxo', conta2: 'verde', conta3: 'ipe', cash: 'cash' };
  return '<div class="src-row">' + Object.keys(v).map(function (k) { return srcChip(v[k], cur === k, attr).replace('class="src', 'class="chip src').replace('data-' + (attr || 'src') + '="' + v[k] + '"', 'data-' + attr + '="' + k + '"'); }).join('') + '</div>';
}
function askAmount(o) {
  const st = { v: o.value ? Math.floor(o.value) : 0, src: o.src || (o.from ? o.from[0] : null), fresh: !!o.value };
  if (o.from && st.src && !(bankBal(st.src) > 0)) { const rich = o.from.filter(function (k) { return bankBal(k) > 0; }).sort(function (x, y) { return bankBal(y) - bankBal(x); })[0]; if (rich) st.src = rich; }
  const presets = o.presets || (o.max != null || o.from ? ['10%', '25%', '50%', 'Tudo'] : [1000, 10000, 100000, 1000000]);
  function max() { return st.src ? bankBal(st.src) : o.max; }
  const w = sheet({ title: o.title, sub: o.sub, icon: o.icon || 'coin', color: o.color || '#ffc94d', cls: 'dlg kp-dlg', pause: true,
    body: '<div id="kp-top">' + (o.top || '') + '</div>' +
      (o.from ? '<div class="lbl">' + (o.fromLabel || 'Tirar de') + '</div><div class="src-row" id="kp-src"></div>' : '') +
      '<div class="kp-disp"><span>R$</span><b id="kp-v">0</b></div><div class="kp-info" id="kp-info"></div>' +
      '<div class="chips center kp-pre">' + presets.map(function (p) { return '<button class="chip" data-p="' + p + '">' + (typeof p === 'number' ? short(p) : p) + '</button>'; }).join('') + '</div>' +
      '<div id="kp-extra">' + (o.extra || '') + '</div>' +
      '<div class="kp">' + ['1', '2', '3', '4', '5', '6', '7', '8', '9', '000', '0', 'del'].map(function (k) { return '<button data-k="' + k + '"' + (k === 'del' ? ' aria-label="Apagar"' : '') + '>' + (k === 'del' ? ic('chevL') : k) + '</button>'; }).join('') + '</div>',
    foot: (o.secondary ? '<button class="btn glass" data-sec>' + o.secondary + '</button>' : '') + '<button class="btn primary" data-ok>' + (o.okLabel || 'Confirmar') + '</button>' });
  const vEl = w.querySelector('#kp-v'), info = w.querySelector('#kp-info'), okb = w.querySelector('[data-ok]');
  function draw() {
    vEl.textContent = st.v ? fmtInt(st.v) : '0';
    vEl.parentNode.classList.toggle('zero', !st.v);
    const m = max();
    let h = '', bad = false;
    if (m != null) {
      if (st.v > m + 1e-6) { bad = true; h = ic('alert') + 'Saldo insuficiente' + (st.src ? ' em ' + srcName(st.src) : '') + ' · você tem ' + money(m); }
      else h = 'Disponível' + (st.src ? ' em ' + srcName(st.src) : '') + ': <b class="hv">' + money(m) + '</b>';
    }
    if (o.hint) { const t = o.hint(st.v, st.src); if (t) h += (h ? '<br>' : '') + t; }
    info.innerHTML = h; info.classList.toggle('err', bad);
    okb.disabled = bad && !o.allowOver;
    const sr = w.querySelector('#kp-src');
    if (sr) sr.innerHTML = o.from.map(function (k) { return srcChip(k, k === st.src); }).join('');
  }
  w.st = st; w.redraw = draw;
  function key(k) {
    if (k === 'del') st.v = Math.floor(st.v / 10);
    else { if (st.fresh) { st.v = 0; } const n = String(st.v || '') + k; if (n.replace(/^0+/, '').length <= 13) st.v = parseInt(n, 10) || 0; }
    st.fresh = false; SFX.play('tick'); buzz(5); draw();
  }
  w.querySelector('.kp').onclick = function (e) { const b = e.target.closest('[data-k]'); if (b) key(b.dataset.k); };
  let lp = null;
  const del = w.querySelector('[data-k=del]');
  del.onpointerdown = function () { lp = setTimeout(function () { st.v = 0; draw(); buzz(20); }, 550); };
  del.onpointerup = del.onpointerleave = function () { clearTimeout(lp); };
  w.body.addEventListener('click', function (e) {
    const p = e.target.closest('[data-p]'), sc = e.target.closest('#kp-src [data-src]');
    if (p) {
      const t = p.dataset.p, m = max();
      st.v = Math.floor(t === 'Tudo' ? m : t.slice(-1) === '%' ? m * parseFloat(t) / 100 : +t);
      st.fresh = true; SFX.play('tap'); draw();
    }
    if (sc) { st.src = sc.dataset.src; SFX.play('tap'); if (o.onSrc) o.onSrc(st.src, w); draw(); }
  });
  function onKey(e) {
    if (w._closed || $$('#layer .sheet-wrap').filter(function (x) { return !x._closed; }).pop() !== w) return;
    if (/^[0-9]$/.test(e.key)) { key(e.key); e.preventDefault(); }
    else if (e.key === 'Backspace') { key('del'); e.preventDefault(); }
    else if (e.key === 'Enter') { okb.click(); e.preventDefault(); }
  }
  document.addEventListener('keydown', onKey);
  w.onclose = function () { document.removeEventListener('keydown', onKey); };
  okb.onclick = function () {
    const v = st.v;
    if (!v && !o.allowZero) { shake(vEl.parentNode); return; }
    if (max() != null && v > max() + 1e-6 && !o.allowOver) { shake(info); return; }
    const go = function () { if (o.ok(v, w, st.src) !== false) closeSheet(w); };
    if (o.secure && typeof needPin === 'function' && needPin(v)) { pinConfirm(v, go); return; }
    go();
  };
  if (o.secondary) w.querySelector('[data-sec]').onclick = function () { if (o.onSecondary(w) !== false) closeSheet(w); };
  draw();
  return w;
}
/* rola so a lista (nunca a pagina inteira) ate deixar o item centralizado */
function scrollInto(box, el) {
  if (!box || !el) return;
  const b = box.getBoundingClientRect(), r = el.getBoundingClientRect();
  box.scrollLeft += (r.left + r.width / 2) - (b.left + b.width / 2);
}
/* trava: a pagina nunca pode ficar deslocada para o lado (bug de layout "jogado pro lado") */
(function lockX() {
  function fix(t) { if (t && t.scrollLeft && (t === document.scrollingElement || t === document.body || t === document.documentElement || t.id === 'app' || t.id === 'view' || t.id === 'layer' || (t.classList && (t.classList.contains('m3-wrap') || t.classList.contains('home') || t.classList.contains('sheet') || t.classList.contains('sheet-body') || t.classList.contains('ph-screen') || t.id === 'ph-body')))) t.scrollLeft = 0; }
  document.addEventListener('scroll', function (e) { fix(e.target === document ? document.scrollingElement : e.target); }, true);
  window.addEventListener('resize', function () { fix(document.scrollingElement); fix(document.getElementById('app')); fix(document.getElementById('view')); });
})();
function shake(el) { el.classList.remove('shake'); void el.offsetWidth; el.classList.add('shake'); buzz(30); SFX.play('err'); }

/* ---------- navegacao de telas ---------- */
let CUR = null;
function mount(html, cls) {
  const app = $('#screens');
  const old = app.firstElementChild;
  const el = document.createElement('div');
  el.className = 'screen ' + (cls || '');
  el.innerHTML = html;
  app.appendChild(el);
  requestAnimationFrame(function () { requestAnimationFrame(function () { el.classList.add('in'); }); });
  if (old) { old.classList.add('out'); old.classList.remove('in'); setTimeout(function () { old.remove(); }, 450); }
  CUR = cls;
  closeAllSheets();
  return el;
}

/* ---------- INTRO ---------- */
function screenIntro() {
  const letters = 'FlowLabs Studio'.split('').map(function (c, i) { return '<span style="animation-delay:' + (0.55 + i * 0.045) + 's">' + (c === ' ' ? '&nbsp;' : c) + '</span>'; }).join('');
  const el = mount(
    '<div class="intro-rays"></div>' +
    '<div class="intro-a">' +
      '<div class="logo3d"><div class="logo-face"><img src="icon.png" alt=""></div><div class="logo-shine"></div></div>' +
      '<div class="intro-name">' + letters + '</div>' +
      '<div class="intro-sub">apresenta</div>' +
    '</div>' +
    '<div class="intro-b">' +
      '<div class="coin3d big">' + coinHTML() + '</div>' +
      '<div class="game-title">Bilhão<span>E agora?</span></div>' +
    '</div>' +
    '<div class="intro-bar"><i></i></div>' +
    '<div class="intro-copy">© ' + new Date().getFullYear() + ' FlowLabs Studio. Todos os direitos reservados.<br>Versão ' + VERSION + ' · toque para pular</div>', 'intro');
  let done = false;
  function next() { if (done) return; done = true; afterIntro(); }
  el.addEventListener('click', next);
  setTimeout(function () { el.classList.add('phase-b'); }, 2500);
  setTimeout(next, 5000);
}
function coinHTML() {
  let s = '';
  for (let i = 0; i < 10; i++) s += '<i class="coin-edge" style="transform:translateZ(' + (i - 4.5) * 1.1 + 'px)"></i>';
  return '<div class="coin-body">' + s + '<b class="coin-face f">R$</b><b class="coin-face b">1bi</b></div>';
}

/* ---------- AUTH ---------- */
const AUTH = {
  acc: function () { try { return JSON.parse(localStorage.getItem('bilhao_accounts') || '{}'); } catch (e) { return {}; } },
  saveAcc: function (a) { localStorage.setItem('bilhao_accounts', JSON.stringify(a)); },
  // senha nova: SHA-256 com sal aleatorio. A antiga (FNV) ainda entra e e atualizada no login
  mk: function (pw) { const salt = Math.random().toString(36).slice(2, 12) + Date.now().toString(36); return { s: salt, h2: sha256(salt + ':' + pw) }; },
  check: function (rec, pw) { return rec.h2 ? rec.h2 === sha256(rec.s + ':' + pw) : rec.h === AUTH.hash(pw); },
  hash: function (s) { let h = 2166136261; for (let i = 0; i < s.length; i++) { h ^= s.charCodeAt(i); h = Math.imul(h, 16777619); } return (h >>> 0).toString(36) + s.length; },
  session: function () { try { return JSON.parse(localStorage.getItem('bilhao_session') || sessionStorage.getItem('bilhao_session') || 'null'); } catch (e) { return null; } },
  set: function (s, remember) { localStorage.removeItem('bilhao_session'); sessionStorage.removeItem('bilhao_session'); if (s) (remember === false ? sessionStorage : localStorage).setItem('bilhao_session', JSON.stringify(s)); },
};

function afterIntro() {
  let s = AUTH.session();
  if (s && (s.type === 'anon' && (s.owner || s.key === 'dono') || s.type === 'acc' && !s.owner)) { AUTH.set(null); s = null; }
  if (s && s.owner && !localStorage.getItem('bilhao_ownfam') && !localStorage.getItem('bilhao_save_dono')) { AUTH.set(null); s = null; }
  if (s) return pinGate(function () { enterProfile(s); });
  screenLogin();
}

function authShell(inner, cls) {
  return '<div class="auth-top"><img src="icon.png" class="logo-sm" alt=""><div class="auth-brand"><b>Bilhão</b><span>E agora?</span></div><span class="ver-pill">v' + VERSION + '</span></div>' +
    '<div class="auth-hero"><div class="hero-orbit"><div class="coin3d">' + coinHTML() + '</div><i class="orb o1"></i><i class="orb o2"></i><i class="orb o3"></i></div></div>' +
    '<div class="glass auth-card ' + (cls || '') + '">' + inner + '</div>' +
    '<div class="auth-links"><button class="link-pill" data-soon="Discord">' + ic('discord') + 'Discord<em>em breve</em></button><button class="link-pill" data-soon="Site FlowLabs">' + ic('globe') + 'Site FlowLabs<em>em breve</em></button></div>' +
    '<div class="copy">© ' + new Date().getFullYear() + ' FlowLabs Studio · Todos os direitos reservados</div>';
}
function bindSoon(el) { $$('[data-soon]', el).forEach(function (b) { b.onclick = function () { toast(b.dataset.soon + ': em breve!', 'info'); SFX.play('tap'); }; }); }
function eyeToggle(el) {
  $$('[data-eye]', el).forEach(function (b) { b.onclick = function () { const i = b.parentNode.querySelector('input'); i.type = i.type === 'password' ? 'text' : 'password'; b.classList.toggle('on'); }; });
}

function screenLogin() {
  const el = mount(authShell(
    '<h2>Entrar</h2><p class="mute">Sua fortuna te espera.</p>' +
    '<label class="field">' + ic('user') + '<input id="lg-nick" autocomplete="username" autocapitalize="off" spellcheck="false" maxlength="24" placeholder="Nick"></label>' +
    '<label class="field">' + ic('key') + '<input id="lg-pass" type="password" autocomplete="current-password" placeholder="Senha"><button type="button" class="eye" data-eye>' + ic('eye') + '</button></label>' +
    '<div class="row between"><label class="check"><input type="checkbox" id="lg-rem" checked><i></i>Lembrar de mim</label><button class="link" data-soon="Recuperar senha">Esqueci a senha</button></div>' +
    '<button class="btn primary" id="do-login">Entrar</button>' +
    '<div class="or"><i></i><span>ou</span><i></i></div>' +
    '<button class="btn glass" id="do-anon">' + ic('play') + 'Jogar como convidado</button>' +
    '<div class="center small mute">Não tem conta? <button class="link" data-soon="Cadastro">Cadastrar</button> <em class="soon">em breve</em></div>'), 'auth');
  bindSoon(el); eyeToggle(el);
  $('#do-anon', el).onclick = anonFlow;
  $('#lg-nick', el).onkeydown = function (e) { if (e.key === 'Enter') $('#lg-pass', el).focus(); };
  $('#lg-pass', el).onkeydown = function (e) { if (e.key === 'Enter') $('#do-login', el).click(); };
  $('#do-login', el).onclick = function () {
    const nick = $('#lg-nick', el).value.trim(), pw = $('#lg-pass', el).value;
    if (!nick || !pw) { toast('Preencha nick e senha.', 'err'); return; }
    const btn = $('#do-login', el); btn.disabled = true;
    setTimeout(function () {
      btn.disabled = false;
      const fam = ownerUnlock(nick, pw);
      if (!fam) { shake($('#lg-pass', el).parentNode); SFX.play('err'); toast('Nick ou senha incorretos.', 'err'); return; }
      localStorage.setItem('bilhao_ownfam', JSON.stringify(fam));
      const s = { type: 'acc', key: OWNER.key, name: OWNER.name, owner: true };
      AUTH.set(s, $('#lg-rem', el).checked);
      SFX.play('success'); toast('Bem-vindo de volta, ' + OWNER.name + '!');
      enterProfile(s);
    }, 30);
  };
}

/* conta do dono: confere a senha e decifra a familia (nada disso fica legivel no codigo) */
const OWNER_ACC = {"n": "neves", "s": "cd1f17fa1f095bae", "c": "b84d11b56170a0ebb83ae54e1c4820798f55f8e34200d3065f322ad7bf621ef9", "d": "yxGvIRapiDy9BDTAgu3oYvf3kZM5Cr1lH8jWwE45biMrW0wQFQelaWuYqGbBaHv6ktHOGN7B5oG39aOOHZ9uiWwiujX5j97K04rmml/xNPDbrJ45KFR9okpo4acO+FQO52f0aaXvRt983N70VI0qyOpiu3VNrtwOWQSuKs8xU8GH28XxDAY8MEXCB71jesxlARpZILHq9J29rfO0SGYsWDW217zQptFJccQYEs892nDQYoefQ9rmvBaDbtnosDRe7b0MWMRA5denTFsnGfNogRhO3hYrHUAiurYFQWYENBqbzyEoWsthJi8AmU/Z684l2eLVvo5KiXvU5x89klnexEpJbFnMCWQq79tmUT8y4dalazausZoLVo3THKuVEuBhMMWPRiuH/+uRC4JBIoJj23KusWhb+xZHGbcHYsRgrGCPVSCMdHhOttSZTe4BEhIBa2BCLU+/eHIYSQ41JJiGbvEQjMUVwBCGQbZAmbQg1XpE5OzsQa+vE6paB/DZstJFBvMkUqnZfXJQplzFJm+IuzYCi+U5/Cd3NZNqWXEFiCJwYiYKS9en24wtfBLfqNiK0W7qTHsxFz9KK2dXgWLE6jNUkXZM4G8uDipr4Gq5Q2oVxCrGFvxYCX/GV5lY2pXJxoT52TEUBxE="};
function ownerStretch(x) { for (let i = 0; i < 3000; i++) x = sha256(x + OWNER_ACC.s); return x; }
function ownerUnlock(nick, pw) {
  if (String(nick).trim().toLowerCase() !== OWNER_ACC.n) return null;
  if (ownerStretch(sha256(OWNER_ACC.s + ':' + OWNER_ACC.n + ':' + pw)) !== OWNER_ACC.c) return null;
  const key = ownerStretch(sha256('k:' + OWNER_ACC.s + ':' + pw));
  const enc = atob(OWNER_ACC.d);
  let ks = '', out = '';
  for (let i = 0; ks.length < enc.length * 2; i++) ks += sha256(key + ':' + i);
  for (let i = 0; i < enc.length; i++) out += String.fromCharCode(enc.charCodeAt(i) ^ parseInt(ks.substr(i * 2, 2), 16));
  try { return JSON.parse(decodeURIComponent(escape(out))); } catch (e) { return null; }
}

function screenSignup() {
  const el = mount(authShell(
    '<div class="row"><button class="icbtn sm" id="back">' + ic('chevL') + '</button><h2>Criar conta</h2></div>' +
    '<label class="field">' + ic('user') + '<input id="su-name" maxlength="24" placeholder="Seu nome"></label>' +
    '<label class="field">' + ic('mail') + '<input id="su-email" type="email" placeholder="E-mail"></label>' +
    '<label class="field">' + ic('key') + '<input id="su-pass" type="password" placeholder="Senha (mín. 6)"><button type="button" class="eye" data-eye>' + ic('eye') + '</button></label>' +
    '<label class="field">' + ic('key') + '<input id="su-pass2" type="password" placeholder="Confirmar senha"></label>' +
    '<label class="check"><input type="checkbox" id="su-terms"><i></i>Aceito os termos de uso</label>' +
    '<button class="btn primary" id="do-signup">Criar conta</button>' +
    '<button class="btn glass" data-soon="Cadastro com Google"><b class="g">G</b>Cadastrar com Google<em class="soon">em breve</em></button>' +
    '<div class="center small mute">Já tem conta? <button class="link" id="go-login">Entrar</button></div>', 'signup'), 'auth');
  bindSoon(el); eyeToggle(el);
  $('#back', el).onclick = screenLogin; $('#go-login', el).onclick = screenLogin;
  $('#do-signup', el).onclick = function () {
    const n = $('#su-name', el).value.trim(), em = $('#su-email', el).value.trim().toLowerCase(), p = $('#su-pass', el).value, p2 = $('#su-pass2', el).value;
    if (!n) return shake($('#su-name', el).parentNode);
    if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(em)) { toast('E-mail inválido.', 'err'); return shake($('#su-email', el).parentNode); }
    if (p.length < 6) { toast('A senha precisa de 6 caracteres ou mais.', 'err'); return shake($('#su-pass', el).parentNode); }
    if (p !== p2) { toast('As senhas não conferem.', 'err'); return shake($('#su-pass2', el).parentNode); }
    if (!$('#su-terms', el).checked) { toast('Aceite os termos para continuar.', 'err'); return; }
    const A = AUTH.acc();
    if (A[em]) { toast('Esse e-mail já tem conta. Entre!', 'err'); return; }
    A[em] = Object.assign({ name: n, at: Date.now() }, AUTH.mk(p)); AUTH.saveAcc(A);
    const s = { type: 'acc', key: em, name: n, email: em };
    AUTH.set(s, true);
    toast('Conta criada! Boa sorte, ' + n + '.');
    enterProfile(s);
  };
}

function screenForgot() {
  let step = 1, code = null, em = '';
  const el = mount(authShell('<div id="fg"></div>', 'forgot'), 'auth');
  bindSoon(el);
  function draw() {
    const box = $('#fg', el);
    if (step === 1) {
      box.innerHTML = '<div class="row"><button class="icbtn sm" id="back">' + ic('chevL') + '</button><h2>Esqueci a senha</h2></div>' +
        '<p class="mute">Digite o e-mail da conta. Vamos enviar um código de 6 dígitos.</p>' +
        '<label class="field">' + ic('mail') + '<input id="fg-email" type="email" placeholder="E-mail"></label>' +
        '<button class="btn primary" id="fg-send">Enviar código</button>';
      $('#back', el).onclick = screenLogin;
      $('#fg-send', el).onclick = function () {
        em = $('#fg-email', el).value.trim().toLowerCase();
        if (!AUTH.acc()[em]) { toast('Não achamos esse e-mail.', 'err'); return shake($('#fg-email', el).parentNode); }
        code = String(Math.floor(100000 + Math.random() * 900000));
        step = 2; draw();
        setTimeout(function () { toast('Código (modo offline): ' + code, 'info'); }, 400);
      };
    } else {
      box.innerHTML = '<div class="row"><button class="icbtn sm" id="back">' + ic('chevL') + '</button><h2>Nova senha</h2></div>' +
        '<p class="mute">Código enviado para <b>' + esc(em) + '</b>. Sem internet, ele aparece na notificação.</p>' +
        '<div class="otp">' + [0, 1, 2, 3, 4, 5].map(function (i) { return '<input maxlength="1" inputmode="numeric" data-i="' + i + '">'; }).join('') + '</div>' +
        '<label class="field">' + ic('key') + '<input id="fg-p" type="password" placeholder="Nova senha (mín. 6)"><button type="button" class="eye" data-eye>' + ic('eye') + '</button></label>' +
        '<button class="btn primary" id="fg-ok">Redefinir senha</button><button class="btn ghost" id="fg-re">Reenviar código</button>';
      eyeToggle(el);
      const ins = $$('.otp input', el);
      ins.forEach(function (inp, i) {
        inp.oninput = function () { inp.value = inp.value.replace(/\D/g, '').slice(-1); if (inp.value && ins[i + 1]) ins[i + 1].focus(); };
        inp.onkeydown = function (e) { if (e.key === 'Backspace' && !inp.value && ins[i - 1]) ins[i - 1].focus(); };
      });
      $('#back', el).onclick = function () { step = 1; draw(); };
      $('#fg-re', el).onclick = function () { code = String(Math.floor(100000 + Math.random() * 900000)); toast('Novo código: ' + code, 'info'); };
      $('#fg-ok', el).onclick = function () {
        const c = ins.map(function (i) { return i.value; }).join(''), p = $('#fg-p', el).value;
        if (c !== code) { toast('Código incorreto.', 'err'); return shake($('.otp', el)); }
        if (p.length < 6) { toast('Senha muito curta.', 'err'); return shake($('#fg-p', el).parentNode); }
        const A = AUTH.acc(); Object.assign(A[em], AUTH.mk(p)); delete A[em].h; AUTH.saveAcc(A);
        toast('Senha redefinida! Faça login.'); screenLogin();
      };
    }
  }
  draw();
}

/* "Jogar como anonimo" entra direto na conta do dono do app (com a familia ja cadastrada) */
const OWNER = { key: 'dono', name: 'Neves' };
function guestKey(n) { return 'g_' + n.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^a-z0-9]+/g, '_').replace(/^_|_$/g, '').slice(0, 24); }
function anonFlow() {
  askText({ title: 'Como você se chama?', sub: 'Seu jogo fica salvo com esse nome neste aparelho', icon: 'user', color: '#ffc94d', placeholder: 'Seu nome', max: 20, okLabel: 'Jogar', ok: function (n) {
    const name = n.replace(/\s+/g, ' ').trim();
    if (name.length < 2) { toast('Digite pelo menos 2 letras.', 'err'); return false; }
    const s = { type: 'anon', key: guestKey(name) || 'g_jogador', name: name };
    AUTH.set(s, true);
    setTimeout(function () { enterProfile(s); }, 200);
  } });
}
function ownerFresh(pl, prize) {
  G.fresh(pl, prize || 1e9);
  S.player.owner = true;
  seedOwnerFamily();
  G.save();
}
function enterProfile(s) {
  try { G.load(s.key); } catch (e) { S = null; }
  if (S && !s.owner && S.player && S.player.owner) S = null; // convidado nunca abre o jogo do dono
  if (!S && s.owner) ownerFresh({ name: s.name, email: null, owner: true }, 1e9);
  else if (!S) { G.fresh({ name: s.name, email: null, anon: s.type === 'anon' }, 1e9); S.people = []; }
  S.player.name = s.name;
  if (!S.started) screenLottery(); else startGame();
}
function logout() {
  G.save(); stopGame();
  if (typeof closeAllSheets === 'function') closeAllSheets();
  if (typeof PH !== 'undefined' && PH) { PH.remove(); PH = null; }
  $$('#layer > *').forEach(function (el) { el.remove(); });
  AUTH.set(null); S = null; screenLogin();
}

/* ---------- LOTERIA ---------- */
function screenLottery() {
  const picked = [];
  let cells = '';
  for (let i = 1; i <= 60; i++) cells += '<button class="num" data-n="' + i + '">' + String(i).padStart(2, '0') + '</button>';
  const el = mount(
    '<div class="lot-head"><div><small>Olá, ' + esc(S.player.name) + '</small><h1>Faça seu jogo</h1><p class="mute">Escolha 6 dezenas. Hoje é seu dia.</p></div>' +
    '<button class="prize-pill" id="lot-prize">' + ic('edit') + '<span>Prêmio<br><b>' + short(S.prize) + '</b></span></button></div>' +
    '<div class="glass lot-card"><div class="grid60">' + cells + '</div>' +
    '<div class="lot-row"><div class="picked" id="picked">' + '<i></i>'.repeat(6) + '</div><button class="chip" id="surp">' + ic('dice') + 'Surpresinha</button><button class="chip" id="clr">' + ic('trash') + '</button></div></div>' +
    '<div class="lot-foot"><button class="btn primary big" id="lot-go" disabled>Apostar R$ 6,00</button><button class="link small" id="lot-out">Sair</button></div>', 'lottery');
  function draw() {
    $$('.num', el).forEach(function (b) { b.classList.toggle('on', picked.indexOf(+b.dataset.n) >= 0); });
    const sorted = picked.slice().sort(function (a, b) { return a - b; });
    $('#picked', el).innerHTML = [0, 1, 2, 3, 4, 5].map(function (i) { return sorted[i] ? '<i class="on">' + String(sorted[i]).padStart(2, '0') + '</i>' : '<i></i>'; }).join('');
    $('#lot-go', el).disabled = picked.length !== 6;
  }
  $('.grid60', el).onclick = function (e) {
    const b = e.target.closest('.num'); if (!b) return;
    const n = +b.dataset.n, i = picked.indexOf(n);
    if (i >= 0) picked.splice(i, 1); else if (picked.length < 6) picked.push(n); else { shake($('#picked', el)); return; }
    SFX.play('tap'); buzz(8); draw();
  };
  $('#surp', el).onclick = function () { picked.length = 0; while (picked.length < 6) { const n = 1 + Math.floor(Math.random() * 60); if (picked.indexOf(n) < 0) picked.push(n); } SFX.play('ball'); draw(); };
  $('#clr', el).onclick = function () { picked.length = 0; draw(); };
  $('#lot-out', el).onclick = logout;
  $('#lot-prize', el).onclick = function () {
    askAmount({ title: 'Valor do prêmio', sub: 'Simule qualquer valor', icon: 'crown', value: S.prize, presets: [100e6, 500e6, 1e9, 5e9],
      ok: function (v) { S.prize = Math.max(1e6, v); G.save(); $('#lot-prize b', el).textContent = short(S.prize); } });
  };
  $('#lot-go', el).onclick = function () { lotteryDraw(picked.slice().sort(function (a, b) { return a - b; })); };
  draw();
}

function lotteryDraw(nums) {
  const el = mount(
    '<div class="draw-top"><small>Concurso especial</small><h1>Sorteio ao vivo</h1></div>' +
    '<div class="globe"><div class="globe-glass"></div><div class="globe-balls" id="gb"></div><div class="globe-shine"></div></div>' +
    '<div class="tray" id="tray">' + nums.map(function () { return '<div class="ball slot"><span>?</span></div>'; }).join('') + '</div>' +
    '<div class="draw-status" id="dstat">Girando o globo...</div>' +
    '<div class="win" id="win"><div class="win-tag">SENA!</div><div class="win-title">Você acertou as 6 dezenas!</div><div class="win-amt" id="wamt">R$ 0</div><p class="mute">O prêmio já caiu na sua conta. E agora, o que você vai fazer?</p><button class="btn primary big" id="start">Começar a gastar</button></div>' +
    '<canvas id="confetti"></canvas>', 'draw');
  // bolinhas pulando no globo
  const gb = $('#gb', el), balls = [];
  for (let i = 0; i < 26; i++) {
    const b = document.createElement('i'); b.className = 'gball'; b.textContent = String(1 + Math.floor(Math.random() * 60)).padStart(2, '0');
    gb.appendChild(b);
    balls.push({ el: b, x: Math.random() * 140 + 20, y: Math.random() * 140 + 20, vx: rnd(-3, 3), vy: rnd(-3, 3) });
  }
  let alive = true, spin = 1;
  (function anim() {
    if (!alive) return;
    balls.forEach(function (b) {
      b.vy += 0.25; b.x += b.vx * spin; b.y += b.vy * spin;
      const cx = b.x - 90, cy = b.y - 90, d = Math.hypot(cx, cy);
      if (d > 72) { const nx = cx / d, ny = cy / d, dot = b.vx * nx + b.vy * ny; b.vx -= 2.1 * dot * nx; b.vy -= 2.1 * dot * ny; b.vx += rnd(-1.5, 1.5); b.vy -= rnd(0, 2.5); b.x = 90 + nx * 72; b.y = 90 + ny * 72; }
      b.el.style.transform = 'translate(' + b.x.toFixed(1) + 'px,' + b.y.toFixed(1) + 'px)';
    });
    requestAnimationFrame(anim);
  })();
  const slots = $$('#tray .ball', el);
  nums.forEach(function (n, i) {
    setTimeout(function () {
      const s = slots[i];
      s.classList.remove('slot'); s.classList.add('pop');
      s.innerHTML = '<span>' + String(n).padStart(2, '0') + '</span>';
      $('#dstat', el).innerHTML = (i + 1) + 'ª dezena: <b>' + String(n).padStart(2, '0') + '</b> ' + ic('check');
      SFX.play('ball'); buzz(20);
      if (balls[i]) balls[i].el.remove();
    }, 1400 + i * 1050);
  });
  setTimeout(function () {
    alive = false;
    S.numbers = nums; S.started = true; S.conta = S.prize;
    log('Prêmio da Mega-Sena!', S.prize, 'win');
    G.save();
    el.classList.add('won');
    SFX.play('win'); buzz(200);
    confetti($('#confetti', el));
    const amt = $('#wamt', el), t0 = performance.now();
    (function count(t) { const k = Math.min(1, (t - t0) / 2200), e = 1 - Math.pow(1 - k, 3); amt.textContent = money(S.prize * e); if (k < 1) requestAnimationFrame(count); })(t0);
  }, 1400 + 6 * 1050 + 500);
  $('#start', el).onclick = function () { startGame(); };
}

function confetti(cv) {
  const ctx = cv.getContext('2d'), dpr = Math.min(2, window.devicePixelRatio || 1);
  const W = cv.width = cv.clientWidth * dpr, H = cv.height = cv.clientHeight * dpr;
  const cols = ['#ffc94d', '#7cc4ff', '#6ee7a8', '#ff7ab6', '#a78bfa', '#ffffff'];
  const P = [];
  const n = PREFS.quality === 'baixo' ? 60 : 180;
  for (let i = 0; i < n; i++) P.push({ x: W / 2 + rnd(-40, 40) * dpr, y: H * 0.35, vx: rnd(-9, 9) * dpr, vy: rnd(-16, -4) * dpr, s: rnd(4, 9) * dpr, r: rnd(0, 6), vr: rnd(-0.3, 0.3), c: pick(cols) });
  let f = 0;
  (function go() {
    ctx.clearRect(0, 0, W, H);
    P.forEach(function (p) { p.vy += 0.35 * dpr; p.vx *= 0.99; p.x += p.vx; p.y += p.vy; p.r += p.vr; ctx.save(); ctx.translate(p.x, p.y); ctx.rotate(p.r); ctx.fillStyle = p.c; ctx.fillRect(-p.s / 2, -p.s / 4, p.s, p.s / 2); ctx.restore(); });
    if (++f < 260 && cv.isConnected) requestAnimationFrame(go); else ctx.clearRect(0, 0, W, H);
  })();
}

/* ---------- fundo com particulas + FPS ---------- */
const BG = {
  init: function () {
    const cv = $('#bg'), ctx = cv.getContext('2d');
    const P = [];
    function size() { const d = Math.min(2, window.devicePixelRatio || 1); cv.width = innerWidth * d; cv.height = innerHeight * d; cv.style.width = innerWidth + 'px'; cv.style.height = innerHeight + 'px'; BG.d = d; }
    size(); addEventListener('resize', size);
    for (let i = 0; i < 38; i++) P.push({ x: Math.random(), y: Math.random(), r: rnd(0.6, 2.6), v: rnd(0.00002, 0.00008), a: rnd(0.1, 0.5), h: pick(['255,201,77', '124,196,255', '255,255,255', '167,139,250']) });
    let last = performance.now(), frames = 0, acc = 0;
    function loop(t) {
      const dt = t - last; last = t; frames++; acc += dt;
      if (acc >= 500) { const f = Math.round(frames * 1000 / acc); if (PREFS.fps) $('#fps').textContent = f + ' FPS'; frames = 0; acc = 0; }
      if (!document.body.classList.contains('no-particles')) {
        ctx.clearRect(0, 0, cv.width, cv.height);
        const n = PREFS.quality === 'alto' ? P.length : 18;
        for (let i = 0; i < n; i++) {
          const p = P[i]; p.y -= p.v * dt; if (p.y < -0.05) { p.y = 1.05; p.x = Math.random(); }
          const x = (p.x + Math.sin(t / 4000 + i) * 0.01) * cv.width, y = p.y * cv.height;
          ctx.beginPath(); ctx.fillStyle = 'rgba(' + p.h + ',' + (p.a * (0.6 + 0.4 * Math.sin(t / 900 + i))) + ')';
          ctx.arc(x, y, p.r * BG.d, 0, 7); ctx.fill();
        }
      } else if (!BG.cleared) { ctx.clearRect(0, 0, cv.width, cv.height); }
      BG.cleared = document.body.classList.contains('no-particles');
      if (window.gameTick) window.gameTick(dt);
      requestAnimationFrame(loop);
    }
    requestAnimationFrame(loop);
  },
};
