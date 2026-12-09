'use strict';
/* Configuracoes em abas: Aparencia, Jogo, Bancos, Som, Acessibilidade, Notificacoes, Seguranca, Conta, Sobre.
   Tambem: temas, icone do app, avisos, PIN, rendimento offline e ponte com o Android. */

/* ---------- ponte com o app Android (se existir) ---------- */
const NATIVE = {
  ok: function () { return typeof window.Android !== 'undefined' && window.Android; },
  call: function (fn) { const A = this.ok(); if (!A || typeof A[fn] !== 'function') return null; try { return A[fn].apply(A, Array.prototype.slice.call(arguments, 1)); } catch (e) { return null; } },
};

/* ---------- temas ---------- */
const THEMES = {
  escuro:   { n: 'Escuro', bg: '#09090b', sw: ['#09090b', '#1c1c22', '#ffc94d'] },
  amoled:   { n: 'AMOLED', bg: '#000000', sw: ['#000', '#111', '#ffffff'] },
  claro:    { n: 'Claro', bg: '#f2f3f7', sw: ['#f2f3f7', '#ffffff', '#15151c'], light: 1 },
  creme:    { n: 'Creme', bg: '#f6efe3', sw: ['#f6efe3', '#fffaf2', '#8a5a1a'], light: 1 },
  meianoite:{ n: 'Meia-noite', bg: '#070b1a', sw: ['#070b1a', '#121a35', '#7cc4ff'] },
  roxo:     { n: 'Roxo', bg: '#0e0718', sw: ['#0e0718', '#1d1030', '#a78bfa'] },
  esmeralda:{ n: 'Esmeralda', bg: '#04110c', sw: ['#04110c', '#0c2219', '#6ee7a8'] },
  luxo:     { n: 'Luxo', bg: '#0d0a05', sw: ['#0d0a05', '#1f190d', '#ffc94d'] },
};
const ACCENTS = [null, '#ffc94d', '#7cc4ff', '#6ee7a8', '#ff7ab6', '#a78bfa', '#ff8a3d', '#2fc3e0', '#ff6b6b'];
const APP_ICONS = [
  { id: 'escuro', n: 'Escuro' }, { id: 'claro', n: 'Claro' }, { id: 'ouro', n: 'Ouro' }, { id: 'roxo', n: 'Roxo' },
  { id: 'verde', n: 'Verde' }, { id: 'azul', n: 'Azul' }, { id: 'rosa', n: 'Rosa' }, { id: 'mono', n: 'Preto e branco' },
];
Object.assign(PREFS, Object.assign({ theme: 'escuro', accent: null, icon: 'escuro', wall: 'aurora', zoom: 1, reduceMotion: false, contrast: false, cb: false, bigTouch: false,
  hideVals: false, compat: true, volume: 0.9, offline: true, offMax: 3, offMin: 10, pin: null, pinBig: 100000, lockLeave: false, monthPopup: false,
  notif: { month: true, yield: true, build: true, goal: true, deal: true, native: false, nativeMin: 120 } }, PREFS));
if (!APP_ICONS.some(function (a) { return a.id === PREFS.icon; })) PREFS.icon = 'escuro'; // icones da v1.3.0 viraram cores da moeda
if ((PREFS.pv || 0) < 15) { PREFS.monthPopup = false; PREFS.pv = 15; } // v1.5: fechamento do mes so nos avisos
PREFS.notif = Object.assign({ month: true, yield: true, build: true, goal: true, deal: true, native: false, nativeMin: 120 }, PREFS.notif || {});

function applyLook() {
  const h = document.documentElement, b = document.body, T = THEMES[PREFS.theme] || THEMES.escuro;
  h.dataset.skin = PREFS.theme;
  h.classList.toggle('light', !!T.light);
  if (PREFS.accent) h.style.setProperty('--acc', PREFS.accent); else h.style.removeProperty('--acc');
  h.classList.toggle('has-acc', !!PREFS.accent);
  fitScreen();
  b.classList.toggle('reduce-motion', !!PREFS.reduceMotion);
  b.classList.toggle('hi-contrast', !!PREFS.contrast);
  b.classList.toggle('cb', !!PREFS.cb);
  b.classList.toggle('big-touch', !!PREFS.bigTouch);
  b.classList.toggle('hide-vals', !!PREFS.hideVals);
  const meta = document.querySelector('meta[name=theme-color]'); if (meta) meta.content = T.bg;
  if (SFX.out) SFX.out.gain.value = PREFS.volume;
  NATIVE.call('setBg', T.bg);
}
/* ---------- modo compatibilidade: tamanho de tela e Androids antigos ---------- */
const DEV = (function () {
  const m = /Chrome\/(\d+)/.exec(navigator.userAgent), cv = m ? +m[1] : 0;
  const sup = function (p, v) { try { return window.CSS && CSS.supports(p, v); } catch (e) { return false; } };
  return { chrome: cv, touch: 'ontouchstart' in window || navigator.maxTouchPoints > 0,
    blur: sup('backdrop-filter', 'blur(2px)') || sup('-webkit-backdrop-filter', 'blur(2px)'), mix: sup('color', 'color-mix(in srgb, red 50%, blue)') };
})();
function fitScreen() {
  const h = document.documentElement, b = document.body, meta = document.querySelector('meta[name=viewport]');
  const z = PREFS.zoom || 1, on = PREFS.compat !== false;
  const dw = Math.min(screen.width, screen.height) || innerWidth, dh = Math.max(screen.width, screen.height) || innerHeight;
  let vw = 0;
  if (on) {
    if (dw >= 600) vw = Math.max(480, Math.min(560, dw * 860 / dh)); // tablet: o jogo inteiro aumenta e ocupa a tela
    else if (dw < 350) vw = 360; // celular pequeno: encolhe um pouco pra caber
  }
  if (z !== 1) vw = (vw || dw) / z;
  DEV.fit = vw ? Math.round(dw / vw * 100) / 100 : 1;
  if (DEV.touch && meta) {
    meta.content = (vw ? 'width=' + Math.round(vw) : 'width=device-width,initial-scale=1,maximum-scale=1') + ',user-scalable=no,viewport-fit=cover';
    b.style.zoom = '';
  } else b.style.zoom = z !== 1 ? z : '';
  const old = on && DEV.chrome && DEV.chrome < 90;
  h.classList.toggle('no-blur', !DEV.blur || (on && old));
  h.classList.toggle('old-wv', old);
  h.classList.toggle('tablet', on && dw >= 600);
  if (old) b.classList.add('no-particles');
}
addEventListener('orientationchange', function () { setTimeout(fitScreen, 300); });

(function () { const old = applyPrefs; window.applyPrefs = applyPrefs = function () { old(); applyLook(); }; })();

/* ---------- avisos (notificacoes do jogo) ---------- */
const NOTIF_CAT = {
  month: { n: 'Fechamento do mês', i: 'calendar', c: '#7cc4ff' },
  yield: { n: 'Rendimentos e resgates', i: 'trend', c: '#6ee7a8' },
  build: { n: 'Obras prontas', i: 'crane', c: '#ffc94d' },
  goal:  { n: 'Metas dos cofrinhos', i: 'target', c: '#ff7ab6' },
  deal:  { n: 'Negócios e golpes', i: 'briefcase', c: '#ff8a3d' },
  fam:   { n: 'O que a família fez (IA)', i: 'users', c: '#ff7ab6' },
  geral: { n: 'Geral', i: 'bell', c: '#9aa3b5' },
};
function notify(cat, title, msg, opt) {
  if (!S) return;
  if (PREFS.notif[cat] === false) return;
  S.notes = S.notes || [];
  S.notes.unshift({ cat: cat, t: title, m: msg, mo: month(), d: dayOfMonth(), read: false, ref: opt && opt.ref || null, rep: opt && opt.rep ? JSON.parse(JSON.stringify(opt.rep)) : null });
  if (S.notes.length > 80) S.notes.length = 80;
  if (!(opt && opt.silent)) toast(title + (msg ? ': ' + msg : ''), 'info');
  drawHud();
}

/* ---------- seguranca: SHA-256 (puro JS), PIN ---------- */
function sha256(str) {
  function r(n, x) { return (x >>> n) | (x << (32 - n)); }
  const K = [], H = [];
  let p = 0;
  for (let c = 2; p < 64; c++) { let isP = true; for (let d = 2; d * d <= c; d++) if (c % d === 0) { isP = false; break; } if (isP) { if (p < 8) H[p] = (Math.pow(c, 0.5) % 1) * 4294967296 | 0; K[p++] = (Math.pow(c, 1 / 3) % 1) * 4294967296 | 0; } }
  const bytes = unescape(encodeURIComponent(str)), l = bytes.length, words = [];
  for (let i = 0; i < l; i++) words[i >> 2] |= bytes.charCodeAt(i) << (24 - (i % 4) * 8);
  words[l >> 2] |= 0x80 << (24 - (l % 4) * 8);
  words[((l + 8) >> 6 << 4) + 15] = l * 8;
  for (let j = 0; j < words.length; j += 16) {
    const w = [], h = H.slice(0);
    for (let k = 0; k < 16; k++) w[k] = words[j + k] | 0;
    for (let i = 0; i < 64; i++) {
      if (i >= 16) { const a = w[i - 15], b = w[i - 2]; w[i] = (w[i - 16] + (r(7, a) ^ r(18, a) ^ (a >>> 3)) + w[i - 7] + (r(17, b) ^ r(19, b) ^ (b >>> 10))) | 0; }
      const t1 = (h[7] + (r(6, h[4]) ^ r(11, h[4]) ^ r(25, h[4])) + ((h[4] & h[5]) ^ (~h[4] & h[6])) + K[i] + (w[i] | 0)) | 0;
      const t2 = ((r(2, h[0]) ^ r(13, h[0]) ^ r(22, h[0])) + ((h[0] & h[1]) ^ (h[0] & h[2]) ^ (h[1] & h[2]))) | 0;
      h.unshift((t1 + t2) | 0); h[4] = (h[4] + t1) | 0; h.pop();
    }
    for (let i = 0; i < 8; i++) H[i] = (H[i] + h[i]) | 0;
  }
  return H.map(function (x) { return ('00000000' + (x >>> 0).toString(16)).slice(-8); }).join('');
}
function sha256old(str) { // versao antiga (com bug), so pra conferir PIN criado na v1.3
  function r(n, x) { return (x >>> n) | (x << (32 - n)); }
  const K = [], H = [];
  let p = 0;
  for (let c = 2; p < 64; c++) { let isP = true; for (let d = 2; d * d <= c; d++) if (c % d === 0) { isP = false; break; } if (isP) { if (p < 8) H[p] = (Math.pow(c, 0.5) % 1) * 4294967296 | 0; K[p++] = (Math.pow(c, 1 / 3) % 1) * 4294967296 | 0; } }
  const bytes = unescape(encodeURIComponent(str)), l = bytes.length, words = [];
  for (let i = 0; i < l; i++) words[i >> 2] |= bytes.charCodeAt(i) << (24 - (i % 4) * 8);
  words[l >> 2] |= 0x80 << (24 - (l % 4) * 8);
  words[((l + 8) >> 6 << 4) + 15] = l * 8;
  for (let j = 0; j < words.length; j += 16) {
    const w = words.slice(j, j + 16), h = H.slice(0);
    for (let i = 0; i < 64; i++) {
      if (i >= 16) { const a = w[i - 15], b = w[i - 2]; w[i] = (w[i - 16] + (r(7, a) ^ r(18, a) ^ (a >>> 3)) + w[i - 7] + (r(17, b) ^ r(19, b) ^ (b >>> 10))) | 0; }
      const t1 = (h[7] + (r(6, h[4]) ^ r(11, h[4]) ^ r(25, h[4])) + ((h[4] & h[5]) ^ (~h[4] & h[6])) + K[i] + (w[i] | 0)) | 0;
      const t2 = ((r(2, h[0]) ^ r(13, h[0]) ^ r(22, h[0])) + ((h[0] & h[1]) ^ (h[0] & h[2]) ^ (h[1] & h[2]))) | 0;
      h.unshift((t1 + t2) | 0); h[4] = (h[4] + t1) | 0; h.pop();
    }
    for (let i = 0; i < 8; i++) H[i] = (H[i] + h[i]) | 0;
  }
  return H.map(function (x) { return ('00000000' + (x >>> 0).toString(16)).slice(-8); }).join('');
}
function pinHash(pin) { return sha256('bilhao-pin:' + pin); }
// confere o PIN; se foi criado na v1.3 (hash antigo), atualiza pro novo
function pinOk(pin) {
  if (pinHash(pin) === PREFS.pin) return true;
  if (sha256old('bilhao-pin:' + pin) === PREFS.pin) { PREFS.pin = pinHash(pin); savePrefs(); return true; }
  return false;
}
/* teclado de PIN em tela cheia */
function pinPad(o) {
  const w = document.createElement('div');
  w.className = 'pin-wrap';
  w.innerHTML = '<div class="pin-box"><div class="pin-ic">' + ic(o.icon || 'lock') + '</div><b>' + o.title + '</b><small>' + (o.sub || '') + '</small><div class="pin-dots">' + '<i></i><i></i><i></i><i></i>' + '</div>' +
    '<div class="pin-keys">' + [1, 2, 3, 4, 5, 6, 7, 8, 9, 'x', 0, 'del'].map(function (k) { return '<button data-k="' + k + '" aria-label="' + (k === 'del' ? 'Apagar' : k === 'x' ? 'Cancelar' : k) + '">' + (k === 'del' ? ic('chevL') : k === 'x' ? (o.cancel === false ? '' : ic('x')) : k) + '</button>'; }).join('') + '</div>' +
    (o.forgot ? '<button class="link pin-forgot">Esqueci o PIN</button>' : '') + '</div>';
  document.body.appendChild(w);
  requestAnimationFrame(function () { w.classList.add('in'); });
  let v = '', fails = 0, waitUntil = 0;
  function dots() { $$('.pin-dots i', w).forEach(function (d, i) { d.classList.toggle('on', i < v.length); }); }
  function close() { w.classList.remove('in'); setTimeout(function () { w.remove(); }, 250); }
  w.querySelector('.pin-keys').onclick = function (e) {
    const k = e.target.closest('[data-k]'); if (!k) return;
    if (Date.now() < waitUntil) { toast('Muitas tentativas. Espere ' + Math.ceil((waitUntil - Date.now()) / 1000) + 's.', 'err'); return; }
    SFX.play('tick'); buzz(6);
    const key = k.dataset.k;
    if (key === 'x') { if (o.cancel === false) return; close(); if (o.onCancel) o.onCancel(); return; }
    if (key === 'del') { v = v.slice(0, -1); dots(); return; }
    if (v.length >= 4) return;
    v += key; dots();
    if (v.length === 4) setTimeout(function () {
      const r = o.done(v);
      if (r === false) { fails++; const box = w.querySelector('.pin-dots'); shake(box); v = ''; dots(); if (fails >= 5) { waitUntil = Date.now() + 30000; fails = 0; } }
      else close();
    }, 120);
  };
  if (o.forgot) w.querySelector('.pin-forgot').onclick = function () { close(); o.forgot(); };
  return w;
}
function pinGate(cb) {
  if (!PREFS.pin) return cb();
  pinPad({ title: 'Digite seu PIN', sub: 'Bilhão protegido', cancel: false, done: function (v) { if (!pinOk(v)) return false; SFX.play('success'); cb(); },
    forgot: function () { confirmBox({ title: 'Esqueceu o PIN?', text: 'O PIN será removido e você volta para a tela de login. Seu progresso continua salvo.', okLabel: 'Remover PIN', onOk: function () { PREFS.pin = null; savePrefs(); AUTH.set(null); screenLogin(); } }); } });
}
function needPin(v) { return PREFS.pin && PREFS.pinBig != null && v >= PREFS.pinBig; }
function pinConfirm(v, cb) {
  if (!needPin(v)) return cb();
  pinPad({ title: 'Confirme com seu PIN', sub: 'Valor de ' + short(v), done: function (x) { if (!pinOk(x)) return false; cb(); } });
}
// bloqueio ao voltar para o app
let _hiddenAt = 0;
document.addEventListener('visibilitychange', function () {
  if (document.hidden) { _hiddenAt = Date.now(); if (S) G.save(); syncNative(); return; }
  if (PREFS.pin && PREFS.lockLeave && _hiddenAt && Date.now() - _hiddenAt > 20000 && !document.querySelector('.pin-wrap')) pinGate(function () {});
  if (S && GAME.on) setTimeout(offlineCheck, 200);
});

/* ---------- rendimento offline ---------- */
function offlineCheck() {
  if (!S || !S.started || PREFS.offline === false) { if (S) S.lastSeen = Date.now(); return; }
  const r = offlineCatchUp(PREFS.offMax, PREFS.offMin);
  if (!r) return;
  G.save(); refresh();
  const hrs = r.away / 3600000;
  sheet({ title: 'Enquanto você estava fora', sub: (hrs >= 24 ? Math.floor(hrs / 24) + ' dia(s)' : hrs >= 1 ? Math.floor(hrs) + 'h' : Math.round(hrs * 60) + ' min') + ' longe · ' + r.days + ' dias do jogo', icon: 'trend', color: '#6ee7a8', cls: 'dlg', pause: true,
    body: '<div class="done"><div class="done-ic">' + ic('coin') + '</div><b class="up">+' + short(r.yields) + '</b><p>rendeu nos seus investimentos, caixinhas e negócios</p></div>' +
      '<div class="stat-grid three"><div class="st glass"><small>Meses fechados</small><b>' + r.months + '</b></div><div class="st glass"><small>Pago (contas e pessoas)</small><b class="down">−' + short(r.paid) + '</b></div><div class="st glass"><small>Patrimônio</small><b class="' + (r.nw >= 0 ? 'up' : 'down') + '">' + (r.nw >= 0 ? '+' : '−') + short(Math.abs(r.nw)) + '</b></div></div>' +
      '<p class="mute small center">A cada ' + PREFS.offMin + ' min fora passa 1 dia do jogo (máx. ' + PREFS.offMax + ' mês' + (PREFS.offMax > 1 ? 'es' : '') + '). Ajuste em Configurações › Jogo.</p>',
    foot: '<button class="btn primary" data-x>Boa!</button>' }).querySelector('[data-x]').onclick = function (e) { closeSheet(e.target.closest('.sheet-wrap')); };
  SFX.play('success');
  notify('yield', 'Rendimento offline', '+' + short(r.yields) + ' enquanto você estava fora', { silent: true });
}
function syncNative() {
  if (!NATIVE.ok()) return;
  const y = S && S.started ? invYieldNet() : 0;
  NATIVE.call('setReminder', !!PREFS.notif.native, PREFS.notif.nativeMin || 120, 'Seu dinheiro rendeu 💰', y > 0 ? 'Rendendo uns ' + short(y) + ' por mês. Venha ver quanto entrou!' : 'Volte pra ver como está seu bilhão.');
}

/* ================= TELA DE CONFIGURACOES ================= */
const SET_TABS = [['look', 'Aparência', 'sparkle'], ['game', 'Jogo', 'gamepad'], ['bank', 'Bancos', 'bank'], ['sound', 'Som', 'volume'], ['a11y', 'Acessibilidade', 'eye'], ['notif', 'Avisos', 'bell'], ['sec', 'Segurança', 'shield'], ['acc', 'Conta', 'user'], ['about', 'Sobre', 'info']];
function openSettings(tab) {
  const st = { tab: tab || UI.setTab || 'look' };
  const w = sheet({ title: 'Configurações', sub: 'Bilhão: E agora? · v' + VERSION, icon: 'gear', color: '#9aa3b5', cls: 'tall settings' });
  const tabsEl = document.createElement('div'); tabsEl.className = 'set-tabs';
  w.querySelector('.sheet-head').after(tabsEl);
  function sw(k, on, label, sub, icn) { return '<button class="set-row" data-sw="' + k + '" role="switch" aria-checked="' + !!on + '">' + ic(icn) + '<span>' + label + (sub ? '<small>' + sub + '</small>' : '') + '</span><i class="switch' + (on ? ' on' : '') + '"></i></button>'; }
  function vr(k, label, val, icn, sub) { return '<button class="set-row" data-v="' + k + '">' + ic(icn) + '<span>' + label + (sub ? '<small>' + sub + '</small>' : '') + '</span><b>' + val + '</b>' + ic('chevR') + '</button>'; }
  function seg(k, opts, cur) { return '<div class="seg wide" data-seg="' + k + '">' + opts.map(function (o) { return '<button data-o="' + o[0] + '" class="' + (String(cur) === String(o[0]) ? 'on' : '') + '">' + o[1] + '</button>'; }).join('') + '</div>'; }
  function card(t, h) { return '<div class="lbl">' + t + '</div><div class="glass set-card">' + h + '</div>'; }
  const inGame = function () { return !!S && S.started; };
  function body() {
    const t = st.tab;
    if (t === 'look') return card('Tema', '<div class="th-grid">' + Object.keys(THEMES).map(function (k) { const T = THEMES[k]; return '<button class="th' + (PREFS.theme === k ? ' on' : '') + '" data-theme="' + k + '"><i style="background:linear-gradient(135deg,' + T.sw[0] + ' 0 50%,' + T.sw[1] + ' 50%)"><u style="background:' + T.sw[2] + '"></u></i><span>' + T.n + '</span></button>'; }).join('') + '</div>') +
      card('Cor de destaque', '<div class="acc-row">' + ACCENTS.map(function (c) { return '<button class="acc' + (PREFS.accent === c ? ' on' : '') + '" data-acc="' + (c || '') + '" style="--c:' + (c || 'var(--tx)') + '" aria-label="' + (c || 'Padrão') + '">' + (c ? '' : 'A') + '</button>'; }).join('') + '</div>') +
      card('Ícone do app', '<div class="ico-grid">' + APP_ICONS.map(function (a) { return '<button class="ico' + (PREFS.icon === a.id ? ' on' : '') + '" data-icon="' + a.id + '"><img src="icons/' + a.id + '.png" alt=""><span>' + a.n + '</span></button>'; }).join('') + '</div><p class="mute small">' + (NATIVE.ok() ? 'O ícone na tela inicial do celular muda na hora (alguns launchers demoram uns segundos).' : 'No APK o ícone da tela inicial do Android também muda.') + '</p>') +
      card('Papel de parede do celular', '<div class="wall-row">' + Object.keys(WALLS).map(function (k) { return '<button class="wall' + (PREFS.wall === k ? ' on' : '') + '" data-wall="' + k + '" style="background:' + WALLS[k] + '"></button>'; }).join('') + '</div>') +
      card('Gráficos', '<div class="set-row static">' + ic('layers') + '<span>Qualidade</span></div>' + seg('quality', [['baixo', 'Baixo'], ['medio', 'Médio'], ['alto', 'Alto']], PREFS.quality) +
        sw('particles', PREFS.particles, 'Partículas no fundo', null, 'sparkle') + sw('tilt', PREFS.tilt, 'Movimento 3D', 'Árvores inclinam e flutuam', 'focus') + sw('fps', PREFS.fps, 'Mostrar FPS', null, 'chart'));
    if (t === 'game') return inGame() ? card('Tempo', vr('monthDays', 'Dias por mês', S.cfg.monthDays, 'calendar') + vr('daySecs', 'Segundos reais por dia', S.cfg.daySecs + 's', 'refresh') + sw('monthPopup', PREFS.monthPopup === true, 'Mostrar resumo do mês na tela', 'Desligado: o fechamento fica só em Avisos e no Extrato', 'calendar')) +
      card('Rendimento offline', sw('offline', PREFS.offline !== false, 'Render com o app fechado', 'Seu dinheiro continua rendendo quando você sai', 'trend') +
        '<div class="set-row static">' + ic('refresh') + '<span>1 dia do jogo a cada<small>tempo real fora do app</small></span></div>' + seg('offMin', [[5, '5 min'], [10, '10 min'], [30, '30 min'], [60, '1 h']], PREFS.offMin) +
        '<div class="set-row static">' + ic('calendar') + '<span>Limite por vez</span></div>' + seg('offMax', [[1, '1 mês'], [3, '3 meses'], [6, '6 meses'], [12, '1 ano']], PREFS.offMax)) +
      card('Regras', vr('itcmd', 'ITCMD (imposto de doação)', S.cfg.itcmd + '%', 'file') + sw('events', S.cfg.events, 'Eventos aleatórios', 'Golpes do Pix e propostas de negócio (família não pede nada)', 'dice') + vr('prize', 'Valor do prêmio', short(S.prize), 'crown', 'Só muda num novo jogo')) : '<p class="empty">Entre num jogo para ver estas opções.</p>';
    if (t === 'bank') return inGame() ? card('Imposto de renda', sw('ir', S.cfg.ir !== false, 'Cobrar IR', 'Só no resgate e só sobre o lucro. Você nunca perde o que colocou', 'file') + (S.cfg.ir !== false ? seg('irRate', [[10, '10%'], [15, '15%'], [17.5, '17,5%'], [22.5, '22,5%']], S.cfg.irRate) : '') +
        '<p class="mute small">Ex.: guardou R$ 100 mil e rendeu R$ 1 mil. No resgate o IR de ' + (S.cfg.irRate || 15) + '% é só sobre os R$ 1 mil = ' + money(10 * (S.cfg.irRate || 15)) + '. Poupança é isenta.</p>') +
      card('Bancos (% ao mês)', vr('rate_roxo', 'Caixinhas Roxo Bank', String(S.rates.roxo).replace('.', ',') + '%', 'bank', cdiPct('roxo') + '% do CDI') + vr('rate_verde', 'Cofrinhos VerdePay', String(S.rates.verde).replace('.', ',') + '%', 'wallet', cdiPct('verde') + '% do CDI') + vr('rate_ipe', 'Reservas Banco Ipê', String(S.rates.ipe).replace('.', ',') + '%', 'landmark', cdiPct('ipe') + '% do CDI')) +
      card('Investimentos (% ao mês)', Object.keys(INV).map(function (k) { return vr('rate_' + k, INV[k].n, String(S.rates[k]).replace('.', ',') + '%', 'trend', INV[k].vol ? 'Oscila ±' + INV[k].vol + '% por mês' : 'Nunca cai'); }).join('')) : '<p class="empty">Entre num jogo para ver estas opções.</p>';
    if (t === 'sound') return card('Som', sw('sound', PREFS.sound, 'Efeitos sonoros', null, 'volume') + '<div class="set-row static">' + ic('volume') + '<span>Volume</span><b>' + Math.round(PREFS.volume * 100) + '%</b></div><input type="range" class="range" min="0" max="100" value="' + Math.round(PREFS.volume * 100) + '" data-range="volume">') +
      card('Toque', sw('haptics', PREFS.haptics, 'Vibração', 'Ao tocar e comprar', 'phone'));
    if (t === 'a11y') return card('Compatibilidade', sw('compat', PREFS.compat !== false, 'Modo compatibilidade', 'Ajusta o jogo ao tamanho da tela (celular pequeno, tablet) e deixa leve em Android antigo', 'phone') +
        '<p class="mute small">Tela ' + Math.min(screen.width, screen.height) + '×' + Math.max(screen.width, screen.height) + (DEV.chrome ? ' · WebView ' + DEV.chrome : '') + ' · escala ' + String(DEV.fit || 1).replace('.', ',') + 'x' + (DEV.blur ? '' : ' · sem desfoque') + '</p>') + card('Leitura', '<div class="set-row static">' + ic('search') + '<span>Tamanho da tela e do texto</span><b>' + Math.round(PREFS.zoom * 100) + '%</b></div>' + seg('zoom', [[0.9, 'P'], [1, 'Normal'], [1.1, 'G'], [1.2, 'GG']], PREFS.zoom) +
        sw('contrast', PREFS.contrast, 'Alto contraste', 'Textos e bordas mais fortes', 'eye') + sw('cb', PREFS.cb, 'Modo daltônico', 'Ganho em azul e perda em laranja', 'sliders')) +
      card('Movimento e toque', sw('reduceMotion', PREFS.reduceMotion, 'Reduzir animações', 'Menos movimento na tela', 'pause') + sw('bigTouch', PREFS.bigTouch, 'Botões maiores', 'Áreas de toque mais fáceis', 'hand') + sw('tilt', PREFS.tilt, 'Movimento 3D', null, 'focus'));
    if (t === 'notif') return card('Avisos no jogo', Object.keys(NOTIF_CAT).filter(function (k) { return k !== 'geral'; }).map(function (k) { return sw('n_' + k, PREFS.notif[k] !== false, NOTIF_CAT[k].n, null, NOTIF_CAT[k].i); }).join('') +
        '<button class="set-row" data-x="inbox">' + ic('bell') + '<span>Abrir central de avisos<small>' + ((S && S.notes) || []).length + ' avisos</small></span>' + ic('chevR') + '</button>') +
      card('Notificação do Android', sw('n_native', PREFS.notif.native, 'Lembrete de rendimento', NATIVE.ok() ? 'Avisa no celular que seu dinheiro rendeu enquanto você está fora' : 'Funciona no APK instalado', 'bell') +
        (PREFS.notif.native ? '<div class="set-row static">' + ic('calendar') + '<span>Avisar depois de</span></div>' + seg('nativeMin', [[60, '1 h'], [120, '2 h'], [360, '6 h'], [1440, '1 dia']], PREFS.notif.nativeMin) : '') +
        (NATIVE.ok() ? '<button class="set-row" data-x="ntest">' + ic('play') + '<span>Enviar notificação de teste</span></button>' : ''));
    if (t === 'sec') return card('PIN do app', (PREFS.pin ? vr('pinChange', 'Trocar PIN', '••••', 'key') + '<button class="set-row" data-x="pinOff">' + ic('unlock') + '<span>Remover PIN</span></button>' : '<button class="set-row" data-x="pinOn">' + ic('lock') + '<span>Criar PIN de 4 dígitos<small>Pede o PIN ao abrir o jogo</small></span>' + ic('chevR') + '</button>') +
        (PREFS.pin ? sw('lockLeave', PREFS.lockLeave, 'Bloquear ao sair do app', 'Pede o PIN quando volta depois de 20s', 'lock') +
          '<div class="set-row static">' + ic('shield') + '<span>Pedir PIN em Pix e transferências acima de</span></div>' + seg('pinBig', [[0, 'Sempre'], [10000, '10 mil'], [100000, '100 mil'], [1000000, '1 mi']], PREFS.pinBig) : '')) +
      card('Privacidade', sw('hideVals', PREFS.hideVals, 'Modo discreto', 'Esconde os valores; toque no olho dos bancos pra ver', 'eyeoff') +
        '<p class="mute small">Seus dados ficam só neste aparelho. Senhas são guardadas com SHA-256 e sal; o jogo não usa internet.</p>');
    if (t === 'acc') return card('Conta', (inGame() ? vr('name', 'Nome no jogo', esc(S.player.name), 'user') : '') +
        (inGame() ? '<button class="set-row" data-x="reset">' + ic('refresh') + '<span>Novo jogo<small>Apaga o progresso e sorteia de novo</small></span></button>' : '') +
        '<button class="set-row" data-x="logout">' + ic('logout') + '<span>Sair da conta</span></button>') +
      card('Backup do progresso', '<p class="mute small">' + (window.Android && Android.backupWrite ? 'O jogo guarda uma cópia automática no próprio app. Ao atualizar o APK tudo continua: dinheiro, empresas, família e configurações.' : 'Seu progresso fica salvo neste aparelho.') + ' Você também pode copiar um código de backup e guardar onde quiser.</p>' +
        '<button class="set-row" data-x="bkExport">' + ic('download') + '<span>Copiar código de backup<small>Guarde num bloco de notas ou mande pra você mesmo</small></span></button>' +
        '<button class="set-row" data-x="bkImport">' + ic('upload') + '<span>Restaurar de um código<small>Cola o código copiado antes</small></span></button>');
    return '<div class="glass set-card about"><img src="icons/' + PREFS.icon + '.png" alt=""><div><b>FlowLabs Studio</b><small>Bilhão: E agora? · versão ' + VERSION + '<br>© ' + new Date().getFullYear() + ' FlowLabs Studio. Todos os direitos reservados.<br>Preços aproximados, apenas para simulação. Bancos do jogo são fictícios.</small></div></div>' +
      '<div class="auth-links in-set"><button class="link-pill" data-soon="Discord">' + ic('discord') + 'Discord<em>em breve</em></button><button class="link-pill" data-soon="Site FlowLabs">' + ic('globe') + 'Site<em>em breve</em></button></div>';
  }
  function render() {
    UI.setTab = st.tab;
    tabsEl.innerHTML = SET_TABS.map(function (t) { return '<button class="stab' + (st.tab === t[0] ? ' on' : '') + '" data-tab="' + t[0] + '">' + ic(t[2]) + '<span>' + t[1] + '</span></button>'; }).join('');
    const y = w.body.scrollTop; w.setBody(body()); w.body.scrollTop = y;
    bindSoon(w.body);
    const rg = w.body.querySelector('[data-range]');
    if (rg) rg.oninput = function () { PREFS.volume = rg.value / 100; savePrefs(); rg.previousElementSibling.querySelector('b').textContent = rg.value + '%'; };
    if (rg) rg.onchange = function () { SFX.play('coin'); };
  }
  tabsEl.onclick = function (e) { const t = e.target.closest('[data-tab]'); if (!t) return; st.tab = t.dataset.tab; SFX.play('tap'); w.body.scrollTop = 0; render(); t.scrollIntoView({ inline: 'center', block: 'nearest', behavior: 'smooth' }); };
  function after() { savePrefs(); if (S) G.save(); render(); drawHud && S && drawHud(); if (S && UI.view === 'home') drawHome(); syncNative(); }
  w.body.onclick = function (e) {
    function cl(sel) { const el = e.target.closest(sel); return el && w.body.contains(el) ? el : null; }
    const th = cl('[data-theme]'), ac = cl('[data-acc]'), icn = cl('[data-icon]'), wl = cl('[data-wall]'),
      sg = cl('[data-seg] [data-o]'), s = cl('[data-sw]'), v = cl('[data-v]'), x = cl('[data-x]');
    if (th) { PREFS.theme = th.dataset.theme; SFX.play('tap'); return after(); }
    if (ac) { PREFS.accent = ac.dataset.acc || null; SFX.play('tap'); return after(); }
    if (wl) { PREFS.wall = wl.dataset.wall; SFX.play('tap'); return after(); }
    if (icn) { PREFS.icon = icn.dataset.icon; NATIVE.call('setIcon', PREFS.icon); SFX.play('success'); toast('Ícone: ' + APP_ICONS.find(function (a) { return a.id === PREFS.icon; }).n); return after(); }
    if (sg) {
      const k = sg.parentNode.dataset.seg, raw = sg.dataset.o, val = isNaN(+raw) ? raw : +raw;
      if (k === 'irRate') S.cfg.irRate = val; else if (k === 'nativeMin') PREFS.notif.nativeMin = val; else PREFS[k] = val;
      SFX.play('tap'); return after();
    }
    if (s) {
      const k = s.dataset.sw;
      if (k === 'events') S.cfg.events = !S.cfg.events;
      else if (k === 'ir') S.cfg.ir = S.cfg.ir === false;
      else if (k === 'monthPopup') PREFS.monthPopup = PREFS.monthPopup !== true;
      else if (k === 'offline') { PREFS.offline = PREFS.offline === false; if (S) S.lastSeen = Date.now(); }
      else if (k.indexOf('n_') === 0) { const c = k.slice(2); PREFS.notif[c] = PREFS.notif[c] === false || (c === 'native' && !PREFS.notif.native); if (c === 'native' && PREFS.notif.native) NATIVE.call('askNotif'); }
      else PREFS[k] = !PREFS[k];
      SFX.play('tap'); return after();
    }
    if (v) {
      const k = v.dataset.v;
      if (k === 'name') return askText({ title: 'Seu nome', value: S.player.name, ok: function (t) { S.player.name = t; after(); } });
      if (k === 'monthDays') return numAsk('Dias por mês', S.cfg.monthDays, 1, 30, function (n) { S.cfg.monthDays = n; });
      if (k === 'daySecs') return numAsk('Segundos por dia', S.cfg.daySecs, 1, 120, function (n) { S.cfg.daySecs = n; });
      if (k === 'itcmd') return numAsk('ITCMD %', S.cfg.itcmd, 0, 20, function (n) { S.cfg.itcmd = n; });
      if (k === 'prize') return askAmount({ title: 'Valor do prêmio', sub: 'Vale no próximo novo jogo', icon: 'crown', value: S.prize, presets: [1e6, 100e6, 1e9, 5e9], ok: function (n) { S.prize = n; after(); } });
      if (k === 'pinChange') return newPin();
      if (k.indexOf('rate_') === 0) { const r = k.slice(5); return numAsk('Taxa ' + (INV[r] ? INV[r].n : BANKS[r].n) + ' (% ao mês)', S.rates[r], INV[r] && INV[r].vol ? -10 : 0, 20, function (n) { S.rates[r] = n; }, true); }
    }
    if (x) {
      const k = x.dataset.x;
      if (k === 'inbox') { closeSheet(w); openPhone('notif'); }
      if (k === 'ntest') { NATIVE.call('askNotif'); NATIVE.call('notify', 'Bilhão: E agora?', 'Notificações ligadas! Vamos te avisar quando o dinheiro render.'); }
      if (k === 'pinOn') newPin();
      if (k === 'pinOff') pinPad({ title: 'PIN atual', sub: 'Para remover', done: function (p) { if (!pinOk(p)) return false; PREFS.pin = null; after(); toast('PIN removido.'); } });
      if (k === 'bkExport') { if (S) G.save(); bkExport(); }
      if (k === 'bkImport') bkImport();
      if (k === 'logout') confirmBox({ title: 'Sair?', text: 'Seu progresso fica salvo.', okLabel: 'Sair', onOk: function () { closeSheet(w); logout(); } });
      if (k === 'reset') confirmBox({ title: 'Começar um novo jogo?', text: 'Todo o progresso será apagado.', danger: true, okLabel: 'Apagar e recomeçar', onOk: function () {
        const pl = S.player, pz = S.prize; stopGame(); if (pl.owner) ownerFresh(pl, pz); else G.fresh(pl, pz); closeSheet(w); screenLottery(); } });
    }
  };
  function newPin() {
    pinPad({ title: 'Novo PIN', sub: 'Escolha 4 números', done: function (p1) {
      setTimeout(function () { pinPad({ title: 'Repita o PIN', sub: 'Para confirmar', done: function (p2) { if (p1 !== p2) { toast('Os PINs não batem.', 'err'); return; } PREFS.pin = pinHash(p1); after(); SFX.play('success'); toast('PIN criado! O jogo vai pedir ao abrir.'); } }); }, 300);
    } });
  }
  function numAsk(t, val, mn, mx, set, dec) {
    askText({ title: t, value: String(val).replace('.', ','), fieldIcon: 'sliders', okLabel: 'Salvar', ok: function (s) {
      const n = parseFloat(s.replace(',', '.'));
      if (isNaN(n) || n < mn || n > mx) { toast('Valor entre ' + mn + ' e ' + mx + '.', 'err'); return false; }
      set(dec ? Math.round(n * 100) / 100 : Math.round(n)); after();
    } });
  }
  render();
}

function bkExport() {
  const txt = btoa(unescape(encodeURIComponent(backupData())));
  const w = sheet({ title: 'Código de backup', sub: Math.round(txt.length / 1024) + ' KB · guarde em lugar seguro', icon: 'download', color: '#6ee7a8', cls: 'dlg', pause: true,
    body: '<textarea class="bk-txt" readonly>' + txt + '</textarea><p class="mute small">Quem tiver este código consegue ver seu jogo. Não compartilhe.</p>', foot: '<button class="btn primary" data-ok>' + ic('copy') + 'Copiar</button>' });
  const ta = w.querySelector('textarea');
  w.querySelector('[data-ok]').onclick = function () {
    ta.select();
    const done = function () { toast('Código copiado!'); SFX.play('success'); };
    if (navigator.clipboard && navigator.clipboard.writeText) navigator.clipboard.writeText(txt).then(done, function () { document.execCommand('copy'); done(); });
    else { document.execCommand('copy'); done(); }
  };
}
function bkImport() {
  const w = sheet({ title: 'Restaurar backup', sub: 'Substitui o progresso deste aparelho', icon: 'upload', color: '#ffc94d', cls: 'dlg', pause: true,
    body: '<textarea class="bk-txt" placeholder="Cole aqui o código de backup"></textarea>', foot: '<button class="btn primary" data-ok>Restaurar</button>' });
  w.querySelector('[data-ok]').onclick = function () {
    let raw = w.querySelector('textarea').value.trim(), txt = '';
    try { txt = decodeURIComponent(escape(atob(raw))); } catch (e) { txt = raw; }
    confirmBox({ title: 'Restaurar este backup?', text: 'O progresso atual deste aparelho será trocado pelo do código.', danger: true, okLabel: 'Restaurar', onOk: function () {
      if (typeof stopGame === 'function') stopGame();
      if (!restoreData(txt, true)) return toast('Código inválido.', 'err');
      try { if (window.Android && Android.backupWrite) Android.backupWrite(backupData()); } catch (e) {}
      toast('Backup restaurado! Reiniciando...'); setTimeout(function () { location.reload(); }, 900);
    } });
  };
}
