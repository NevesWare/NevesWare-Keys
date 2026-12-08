'use strict';
/* Tela principal do jogo: HUD, abas (Inicio, Arvore, Pessoas, Mapa), celular e folhas de acao. */

const GROUP_C = { familia: '#ff7ab6', amigo: '#7cc4ff', amigofam: '#a78bfa' };
const SPEEDS = [0, 1, 2, 4];

function startGame() {
  const el = mount(
    '<header class="hud">' +
      '<button class="avatar" id="hud-av"><span>' + esc(initials(S.player.name)) + '</span><i class="lvl-dot"></i></button>' +
      '<div class="hud-mid"><div class="hud-name"><b id="hud-nm"></b><span class="lvl" id="hud-lvl"></span></div>' +
        '<div class="hud-time"><span id="hud-date"></span><i class="dayprog"><b id="hud-dp"></b></i></div></div>' +
      '<button class="speed" id="hud-speed"></button>' +
      '<button class="icbtn" id="hud-set">' + ic('gear') + '</button>' +
    '</header>' +
    '<div class="money-strip glass" id="mstrip"></div>' +
    '<main id="view"></main>' +
    '<nav class="tabbar glass">' +
      tab('home', 'home', 'Início') + tab('shop', 'tree', 'Árvore') +
      '<button class="fab" id="fab-phone">' + ic('phone') + '<i class="fab-dot" id="fab-dot"></i></button>' +
      tab('people', 'users', 'Pessoas') + tab('map', 'map', 'Mapa') +
    '</nav>', 'game');
  function tab(id, icon, label) { return '<button class="tab" data-tab="' + id + '">' + ic(icon) + '<span>' + label + '</span></button>'; }
  $$('.tab', el).forEach(function (b) { b.onclick = function () { setView(b.dataset.tab); SFX.play('tap'); }; });
  $('#fab-phone', el).onclick = function () { openPhone(); };
  $('#hud-set', el).onclick = openSettings;
  $('#hud-av', el).onclick = openProfile;
  $('#hud-speed', el).onclick = function () {
    const i = SPEEDS.indexOf(S.cfg.speed); S.cfg.speed = SPEEDS[(i + 1) % SPEEDS.length]; drawHud(); SFX.play('tap');
    toast(S.cfg.speed ? 'Velocidade ' + S.cfg.speed + 'x' : 'Tempo pausado', 'info');
  };
  $('#mstrip', el).onclick = function () { openPhone('banco'); };
  HOOKS.day = function () { drawHud(); if (UI.view === 'home') drawHome(); if (UI.view === 'map') drawMapSoft(); };
  HOOKS.month = function (rep) { SFX.play('month'); showMonth(rep); };
  HOOKS.event = function (e) { $('#fab-dot') && $('#fab-dot').classList.add('on'); setTimeout(function () { showEvent(e); }, 300); };
  HOOKS.built = function (b, l) { toast('Obra pronta: ' + BUILD[b.t].n + '!', 'ok'); SFX.play('buy'); };
  UI.view = null;
  setView('home');
  drawHud();
  if (S.coach) setTimeout(coach, 600);
  if (S.events.length) setTimeout(function () { showEvent(S.events[0]); }, 800);
  GAME.on = true;
}
function stopGame() { GAME.on = false; if (UI.tree) { UI.tree.destroy(); UI.tree = null; } }

const GAME = { on: false, hudT: 0, saveT: 0 };
window.gameTick = function (dt) {
  if (!GAME.on || !S) return;
  dt = Math.min(dt, 250);
  if (S.cfg.speed && UI.blocking <= 0 && !document.hidden) {
    S.acc += dt / 1000 * S.cfg.speed;
    while (S.acc >= S.cfg.daySecs) { S.acc -= S.cfg.daySecs; endDay(); }
  }
  GAME.hudT += dt; GAME.saveT += dt;
  if (GAME.hudT > 120) { GAME.hudT = 0; const b = $('#hud-dp'); if (b) b.style.width = (Math.min(1, S.acc / S.cfg.daySecs) * 100).toFixed(1) + '%'; }
  if (GAME.saveT > 4000) { GAME.saveT = 0; G.save(); }
};
document.addEventListener('visibilitychange', function () { if (document.hidden) G.save(); });

function drawHud() {
  if (!$('#hud-nm')) return;
  $('#hud-nm').textContent = S.player.name;
  const L = level();
  $('#hud-lvl').textContent = 'Nv ' + (L + 1) + ' · ' + LEVELS[L].n;
  $('#hud-date').textContent = 'Mês ' + month() + ' · Dia ' + dayOfMonth() + '/' + S.cfg.monthDays;
  const sp = $('#hud-speed');
  sp.innerHTML = S.cfg.speed ? ic(S.cfg.speed > 1 ? 'fast' : 'play') + '<b>' + S.cfg.speed + 'x</b>' : ic('pause') + '<b>||</b>';
  sp.classList.toggle('paused', !S.cfg.speed);
  $('#mstrip').innerHTML =
    '<div><small>' + ic('bank') + 'Conta</small><b>' + short(S.conta) + '</b></div>' +
    '<div><small>' + ic('cash') + 'Na mão</small><b>' + short(S.cash) + '</b></div>' +
    '<div><small>' + ic('trend') + 'Investido</small><b>' + short(invested()) + '</b></div>' +
    '<div><small>' + ic('car') + 'Vagas</small><b>' + vehicles().length + '/' + garageCap() + '</b></div>';
  $('#fab-dot').classList.toggle('on', S.events.length > 0);
}

function setView(v) {
  if (UI.view === v) { if (v === 'shop' && UI.tree) { UI.shopPath = []; drawShop(true); } return; }
  UI.view = v;
  $$('.tab').forEach(function (b) { b.classList.toggle('on', b.dataset.tab === v); });
  if (UI.tree) { UI.tree.destroy(); UI.tree = null; }
  const V = $('#view');
  V.className = 'view-' + v; V.innerHTML = '';
  V.classList.add('enter'); setTimeout(function () { V.classList.remove('enter'); }, 400);
  if (v === 'home') drawHome();
  if (v === 'shop') drawShop(true);
  if (v === 'people') drawPeople(true);
  if (v === 'map') drawMap();
}
function refresh() { drawHud(); if (UI.view === 'home') drawHome(); if (UI.view === 'shop') drawShop(); if (UI.view === 'people') drawPeople(); if (UI.view === 'map') drawMap(); G.save(); }

/* ================= INICIO ================= */
function drawHome() {
  const V = $('#view'); if (!V || UI.view !== 'home') return;
  const nw = netWorth(), pas = passiveIncome(), fx = fixedCosts(), net = pas - fx;
  const d = S.lastMonth ? S.lastMonth.delta : 0;
  const ppl = S.people.length, given = S.stats.given;
  if (!V.querySelector('.home')) {
    V.innerHTML = '<div class="home">' +
      '<section class="glass hero-card"><div class="hero-l"><small>Patrimônio total</small><div class="nw" id="h-nw"></div><div class="delta" id="h-d"></div></div>' +
        '<div class="coin3d sm">' + coinHTML() + '</div></section>' +
      '<section class="tiles" id="h-tiles"></section>' +
      '<section class="glass chart-card"><div class="cc-head"><b>Evolução</b><div class="seg" id="h-seg"><button data-m="12" class="on">1 ano</button><button data-m="60">5 anos</button><button data-m="120">10 anos</button></div></div><canvas id="h-chart"></canvas><div class="cc-leg"><span><i class="l1"></i>Histórico</span><span><i class="l2"></i>Projeção</span><span id="h-broke"></span></div></section>' +
      '<section class="quick" id="h-quick">' +
        qa('pix', 'Pix', 'pix', '#6ee7a8') + qa('banco', 'Banco', 'bank', '#7cc4ff') + qa('cartorio', 'Cartório', 'stamp', '#ffc94d') + qa('inv', 'Inventário', 'layers', '#a78bfa') + qa('skip', 'Pular mês', 'skip', '#ff7ab6') +
      '</section></div>';
    $('#h-seg', V).onclick = function (e) { const b = e.target.closest('button'); if (!b) return; $$('#h-seg button', V).forEach(function (x) { x.classList.toggle('on', x === b); }); UI.projM = +b.dataset.m; drawHome(); };
    $('#h-quick', V).onclick = function (e) {
      const b = e.target.closest('[data-q]'); if (!b) return; SFX.play('tap');
      const q = b.dataset.q;
      if (q === 'skip') return skipMonth();
      if (q === 'inv') return openInventory();
      openPhone(q);
    };
  }
  $('#h-nw', V).textContent = money(nw);
  $('#h-d', V).innerHTML = '<span class="' + (d >= 0 ? 'up' : 'down') + '">' + (d >= 0 ? '▲ ' : '▼ ') + short(Math.abs(d)) + '</span> no último mês · ' + LEVELS[level()].n;
  $('#h-tiles', V).innerHTML =
    tile('Renda passiva', short(pas) + '/mês', 'trend', '#6ee7a8') +
    tile('Gastos fixos', short(fx) + '/mês', 'calendar', '#ff8f8f') +
    tile('Sobra por mês', short(net), net >= 0 ? 'wallet' : 'alert', net >= 0 ? '#7cc4ff' : '#ff6b6b') +
    tile('Pessoas ajudadas', ppl + ' · ' + short(given), 'heart', '#ff7ab6');
  drawChart($('#h-chart', V), UI.projM || 12);
}
function tile(t, v, icon, c) { return '<div class="tile glass" style="--c:' + c + '"><i>' + ic(icon) + '</i><small>' + t + '</small><b>' + v + '</b></div>'; }
function qa(q, label, icon, c) { return '<button class="qa" data-q="' + q + '" style="--c:' + c + '"><i>' + ic(icon) + '</i><span>' + label + '</span></button>'; }

function drawChart(cv, months) {
  if (!cv) return;
  const dpr = Math.min(2, devicePixelRatio || 1), W = cv.clientWidth, H = cv.clientHeight;
  if (!W || !H) return;
  cv.width = W * dpr; cv.height = H * dpr;
  const ctx = cv.getContext('2d'); ctx.scale(dpr, dpr);
  const hist = [S.prize].concat(S.hist.map(function (h) { return h.nw; }));
  hist.push(netWorth());
  const pr = project(months);
  const proj = [netWorth()].concat(pr.series);
  const all = hist.concat(proj);
  let mn = Math.min.apply(null, all), mx = Math.max.apply(null, all);
  if (mx - mn < mx * 0.02) { mn -= mx * 0.02; mx += mx * 0.02; }
  const n = hist.length - 1 + proj.length - 1;
  const X = function (i) { return 8 + (W - 16) * i / Math.max(1, n); }, Y = function (v) { return 10 + (H - 26) * (1 - (v - mn) / (mx - mn)); };
  ctx.strokeStyle = 'rgba(255,255,255,.06)'; ctx.lineWidth = 1;
  for (let i = 0; i < 4; i++) { const y = 10 + (H - 26) * i / 3; ctx.beginPath(); ctx.moveTo(0, y); ctx.lineTo(W, y); ctx.stroke(); }
  // historico
  const g = ctx.createLinearGradient(0, 0, 0, H); g.addColorStop(0, 'rgba(255,201,77,.35)'); g.addColorStop(1, 'rgba(255,201,77,0)');
  ctx.beginPath(); hist.forEach(function (v, i) { i ? ctx.lineTo(X(i), Y(v)) : ctx.moveTo(X(i), Y(v)); });
  ctx.lineTo(X(hist.length - 1), H); ctx.lineTo(X(0), H); ctx.closePath(); ctx.fillStyle = g; ctx.fill();
  ctx.beginPath(); hist.forEach(function (v, i) { i ? ctx.lineTo(X(i), Y(v)) : ctx.moveTo(X(i), Y(v)); });
  ctx.strokeStyle = '#ffc94d'; ctx.lineWidth = 2.2; ctx.lineJoin = 'round'; ctx.stroke();
  // projecao
  const o = hist.length - 1;
  ctx.beginPath(); proj.forEach(function (v, i) { i ? ctx.lineTo(X(o + i), Y(v)) : ctx.moveTo(X(o + i), Y(v)); });
  ctx.setLineDash([5, 5]); ctx.strokeStyle = pr.broke ? '#ff6b6b' : '#7cc4ff'; ctx.lineWidth = 2; ctx.stroke(); ctx.setLineDash([]);
  ctx.beginPath(); ctx.arc(X(o), Y(hist[o]), 4, 0, 7); ctx.fillStyle = '#fff'; ctx.fill();
  ctx.fillStyle = 'rgba(255,255,255,.45)'; ctx.font = '600 10px system-ui'; ctx.textAlign = 'right';
  ctx.fillText(short(mx), W - 4, 20); ctx.fillText(short(mn), W - 4, H - 4);
  ctx.textAlign = 'left'; ctx.fillText('+' + months + ' meses: ' + short(proj[proj.length - 1]), 8, H - 4);
  const br = $('#h-broke'); if (br) br.innerHTML = pr.broke ? '<b class="down">Dinheiro acaba no mês ' + (month() + pr.broke) + '!</b>' : '';
}

function skipMonth() {
  const left = S.cfg.monthDays - (S.day % S.cfg.monthDays);
  for (let i = 0; i < left; i++) endDay();
  S.acc = 0; refresh();
}

function showMonth(rep) {
  drawHud();
  if (UI.view === 'home') drawHome();
  if (UI.blocking > 0 || !PREFS.monthPopup && PREFS.monthPopup !== undefined) { toast('Mês ' + rep.m + ' fechado: ' + (rep.delta >= 0 ? '+' : '') + short(rep.delta), rep.delta >= 0 ? 'ok' : 'err'); return; }
  const w = sheet({ title: 'Fechamento do mês ' + rep.m, sub: 'Resumo do seu dinheiro', icon: 'calendar', color: '#7cc4ff', cls: 'dlg', pause: true,
    body: '<div class="rep">' +
      row('Rendimentos (líquido)', rep.yields, 'trend') + row('Lucro dos negócios', rep.inc, 'store') + row('Impostos sobre rendimento', -rep.tax, 'file') +
      row('IPVA, IPTU e manutenção', -rep.costs, 'car') + row('Pix mensais e salários', -rep.out, 'pix') +
      '<div class="rep-total"><span>Variação do patrimônio</span><b class="' + (rep.delta >= 0 ? 'up' : 'down') + '">' + (rep.delta >= 0 ? '+' : '') + money(rep.delta) + '</b></div>' +
      (rep.notes.length ? '<div class="notes">' + rep.notes.map(function (n) { return '<p>' + ic('alert') + esc(n) + '</p>'; }).join('') + '</div>' : '') + '</div>',
    foot: '<button class="btn primary" data-ok>Continuar</button>' });
  w.querySelector('[data-ok]').onclick = function () { closeSheet(w); };
  function row(t, v, icn) { return '<div class="rep-row">' + ic(icn) + '<span>' + t + '</span><b class="' + (v >= 0 ? 'up' : 'down') + '">' + (v >= 0 ? '+' : '') + short(v) + '</b></div>'; }
}

function showEvent(e) {
  if (!e || !S.events.find(function (x) { return x.id === e.id; })) return;
  if ($('.sheet-wrap.ev')) return;
  const w = sheet({ title: e.title, icon: e.icon, color: e.type === 'golpe' ? '#ff6b6b' : '#ffc94d', cls: 'dlg ev', pause: true, noclose: true,
    body: '<p class="txt big">' + esc(e.text) + '</p>' + (e.amt ? '<div class="ev-amt">' + money(e.amt) + '</div>' : ''),
    foot: '<button class="btn glass" data-no>' + (e.type === 'golpe' ? 'Bloquear' : 'Recusar') + '</button><button class="btn primary" data-yes>' + (e.type === 'deal' ? 'Investir' : e.type === 'golpe' ? 'Fazer Pix' : 'Ajudar') + '</button>' });
  w.querySelector('[data-no]').onclick = function () { closeSheet(w); const r = resolveEvent(e, false); toast(r.msg, 'info'); refresh(); };
  w.querySelector('[data-yes]').onclick = function () { closeSheet(w); res(resolveEvent(e, true)); refresh(); };
}

function coach() {
  const steps = [
    ['coin', 'Você é bilionário(a)!', 'O prêmio caiu na sua <b>conta</b>. Dinheiro parado não rende: abra o <b>Banco</b> no celular e invista.'],
    ['tree', 'Árvore de compras', 'Na aba <b>Árvore</b>, toque nos galhos para abrir categorias: carros, motos, casas, moda, viagens... Gastar sobe seu <b>nível</b> e desbloqueia galhos.'],
    ['garage', 'Garagem importa', 'Cada carro ou moto ocupa <b>1 vaga</b>. Compre casas (dão vagas) ou construa garagens nos <b>terrenos</b> do Mapa.'],
    ['users', 'Ajude quem você ama', 'Em <b>Pessoas</b>, adicione família e amigos, mande Pix, mesada mensal, presentes, ou contrate amigos para andar com você.'],
    ['calendar', 'O tempo passa', 'Cada mês tem ' + S.cfg.monthDays + ' dias. No fim do mês: rendimentos, impostos, salários. Pause ou acelere no topo.'],
  ];
  let i = 0;
  const w = sheet({ title: '', cls: 'dlg coach', pause: true, noclose: true, body: '<div id="coach"></div>', foot: '<button class="btn ghost" data-skip>Pular</button><button class="btn primary" data-next>Próximo</button>' });
  function draw() {
    const s = steps[i];
    w.querySelector('#coach').innerHTML = '<div class="coach-ic">' + ic(s[0]) + '</div><h3>' + s[1] + '</h3><p>' + s[2] + '</p><div class="dots">' + steps.map(function (_, j) { return '<i class="' + (j === i ? 'on' : '') + '"></i>'; }).join('') + '</div>';
    w.querySelector('[data-next]').textContent = i === steps.length - 1 ? 'Bora!' : 'Próximo';
  }
  function end() { S.coach = false; G.save(); closeSheet(w); }
  w.querySelector('[data-skip]').onclick = end;
  w.querySelector('[data-next]').onclick = function () { if (++i >= steps.length) end(); else { draw(); SFX.play('tap'); } };
  draw();
}

/* ================= ARVORE DE COMPRAS ================= */
function subtreeItems(n, out) {
  out = out || [];
  if (n.items) out.push.apply(out, n.items);
  if (n.children) n.children.forEach(function (c) { subtreeItems(c, out); });
  if (n.id === 'custom') S.custom.forEach(function (c) { out.push(c.id); });
  return out;
}
function shopRoot() {
  const counts = {};
  S.assets.forEach(function (a) { counts[a.item] = (counts[a.item] || 0) + 1; });
  const L = level();
  function mk(n, depth) {
    const items = subtreeItems(n);
    const owned = items.reduce(function (s, id) { return s + (counts[id] || 0); }, 0);
    const exp = depth > 0 && UI.shopPath[depth - 1] === n.id;
    const locked = (n.lvl || 0) > L;
    const o = { id: n.id, label: esc(n.name), icon: n.icon || (n.brand ? null : 'sparkle'), color: n.color, owned: owned > 0, badge: owned || '', locked: locked, expanded: exp,
      kind: depth === 0 ? 'root' : n.children ? 'cat' : 'leaf' };
    if (n.brand) { o.html = '<b class="brand-mono">' + esc(n.name.replace(/[^A-Za-z0-9 -]/g, '').split(/[\s-]+/).map(function (w) { return w[0]; }).join('').slice(0, 3)) + '</b>'; }
    if (depth === 0) {
      o.label = 'Seu bilhão'; o.sub = 'Nv ' + (L + 1) + ' · ' + LEVELS[L].n;
      o.html = '<div class="coin3d xs">' + coinHTML() + '</div>';
      const nx = LEVELS[L + 1]; o.ring = nx ? Math.min(100, (points() - LEVELS[L].min) / (nx.min - LEVELS[L].min) * 100).toFixed(1) : 100;
    } else if (n.items) {
      const ps = n.items.map(function (id) { return price(ITEMS[id]); });
      o.sub = locked ? 'Nível ' + (n.lvl + 1) : n.brand ? '' : 'a partir de ' + short(Math.min.apply(null, ps));
    } else if (n.children) o.sub = n.children.length + (n.id === 'carros' || n.id === 'motos' ? ' marcas' : ' galhos');
    else if (n.action === 'map') o.sub = 'compre e construa';
    else if (n.action === 'custom') o.sub = S.custom.length ? S.custom.length + ' itens' : 'crie o seu';
    if (n.children && (depth === 0 || exp)) o.children = n.children.map(function (c) { return mk(c, depth + 1); });
    return o;
  }
  return mk(TREE, 0);
}
function drawShop(first) {
  const V = $('#view');
  if (first || !UI.tree) {
    V.innerHTML = '<div class="tree-host" id="tree"></div>' +
      '<div class="tree-top"><div class="crumbs glass" id="crumbs"></div><button class="icbtn glass" id="t-search">' + ic('search') + '</button></div>' +
      '<div class="gift-banner glass" id="giftb"></div>' +
      '<div class="tree-tools"><button class="icbtn glass" id="t-center">' + ic('focus') + '</button><button class="icbtn glass" id="t-zin">' + ic('plus') + '</button><button class="icbtn glass" id="t-zout">' + ic('minus') + '</button></div>' +
      '<div class="tree-hint">Arraste para mover · pinça para zoom</div>';
    UI.tree = new Tree3D($('#tree'), { onTap: shopTap, zoom: 0.8, r1: 165, gap: 130, spacing: 84 });
    $('#t-search').onclick = openSearch;
    $('#t-center').onclick = function () { UI.shopPath = []; drawShop(); UI.tree.focusBox(Array.from(UI.tree.pos.keys())); };
    $('#t-zin').onclick = function () { UI.tree.camT = { x: UI.tree.cam.x, y: UI.tree.cam.y, z: Math.min(2.2, UI.tree.cam.z * 1.25) }; };
    $('#t-zout').onclick = function () { UI.tree.camT = { x: UI.tree.cam.x, y: UI.tree.cam.y, z: Math.max(0.3, UI.tree.cam.z / 1.25) }; };
  }
  UI.tree.set(shopRoot());
  const cr = ['<button data-d="0">' + ic('coin') + '</button>'].concat(UI.shopPath.map(function (id, i) { return '<button data-d="' + (i + 1) + '">' + esc(NODE[id].name) + '</button>'; }));
  $('#crumbs').innerHTML = cr.join(ic('chevR', 'sep'));
  $('#crumbs').onclick = function (e) { const b = e.target.closest('[data-d]'); if (!b) return; UI.shopPath = UI.shopPath.slice(0, +b.dataset.d); drawShop(); focusPath(); };
  const gb = $('#giftb');
  if (UI.giftTo && person(UI.giftTo)) { gb.innerHTML = ic('gift') + '<span>Presenteando <b>' + esc(pname(UI.giftTo)) + '</b></span><button class="icbtn sm">' + ic('x') + '</button>'; gb.classList.add('on'); gb.querySelector('button').onclick = function () { UI.giftTo = null; drawShop(); }; }
  else { gb.classList.remove('on'); UI.giftTo = null; }
  if (first) setTimeout(function () { UI.tree && UI.tree.focusBox(Array.from(UI.tree.pos.keys()), 120); }, 60);
}
function focusPath() {
  if (!UI.tree) return;
  const last = UI.shopPath[UI.shopPath.length - 1];
  if (!last) return UI.tree.focusBox(Array.from(UI.tree.pos.keys()), 120);
  const n = NODE[last], ids = [last].concat((n.children || []).map(function (c) { return c.id; }));
  UI.tree.focusBox(ids, 140);
}
function shopTap(v, p) {
  const n = NODE[v.id];
  SFX.play('tap'); buzz(8);
  if (p.d === 0) { UI.shopPath = []; drawShop(); focusPath(); return; }
  if (v.locked) { toast('Bloqueado: chegue ao nível ' + (n.lvl + 1) + ' (' + LEVELS[n.lvl].n + '). Gaste ou presenteie mais!', 'err'); return; }
  if (n.children) {
    const d = p.d;
    if (UI.shopPath[d - 1] === n.id) UI.shopPath = UI.shopPath.slice(0, d - 1);
    else UI.shopPath = UI.shopPath.slice(0, d - 1).concat(n.id);
    drawShop(); setTimeout(focusPath, 30);
    return;
  }
  if (n.action === 'map') { setView('map'); setTimeout(openBuyLand, 250); return; }
  if (n.action === 'custom') return openCustom();
  openItemList(n);
}

function itemCard(id) {
  const it = ITEMS[id], K = KINDS[it.kind], p = price(it), own = ownedCount(id);
  const locked = (it.lvl || 0) > level();
  const tags = [];
  if (K.vehicle) tags.push('1 vaga');
  if (it.vagas != null && it.kind === 'imovel') tags.push('+' + it.vagas + ' vagas');
  if (K.cost) tags.push('~' + short(p * K.cost) + '/mês');
  if (K.giftOnly) tags.push('presente');
  if (K.consumable && !K.giftOnly) tags.push(K.charity ? 'doação' : 'experiência');
  return '<div class="item' + (locked ? ' locked' : '') + '" data-item="' + id + '" style="--c:' + (NODE_COLOR(id) || '#ffc94d') + '">' +
    '<div class="item-ic">' + ic(locked ? 'lock' : K.icon) + (own ? '<em>' + own + '</em>' : '') + '</div>' +
    '<div class="item-t"><b>' + esc(it.name) + '</b><small>' + (it.brand ? esc(it.brand) + ' · ' : '') + tags.join(' · ') + '</small></div>' +
    '<div class="item-p"><b>' + short(p) + '</b><button class="mini" data-edit="' + id + '">' + ic('edit') + '</button></div></div>';
}
const _colorCache = {};
function NODE_COLOR(id) {
  if (_colorCache[id]) return _colorCache[id];
  for (const k in NODE) { const n = NODE[k]; if (n.items && n.items.indexOf(id) >= 0) return (_colorCache[id] = n.color); }
  return '#ffc94d';
}
function bindItems(w, rerender) {
  w.body.onclick = function (e) {
    const ed = e.target.closest('[data-edit]');
    if (ed) {
      e.stopPropagation();
      const it = ITEMS[ed.dataset.edit];
      askAmount({ title: 'Editar preço', sub: it.brand ? it.brand + ' ' + it.name : it.name, icon: 'edit', value: price(it), presets: [it.price], secondary: 'Restaurar',
        ok: function (v) { S.priceOverride[it.id] = v; G.save(); rerender(); },
        onSecondary: function () { delete S.priceOverride[it.id]; G.save(); rerender(); } });
      return;
    }
    const c = e.target.closest('[data-item]');
    if (c) buyDialog(c.dataset.item, rerender);
  };
}
function openItemList(n) {
  const w = sheet({ title: esc(n.name), sub: n.items.length + ' opções · toque para comprar', icon: n.brand ? 'car' : n.icon, color: n.color, cls: 'tall' });
  function render() { w.setBody(n.items.map(itemCard).join('')); }
  render(); bindItems(w, function () { render(); drawShop(); });
}
function openSearch() {
  const w = sheet({ title: 'Buscar no catálogo', sub: Object.keys(ITEMS).length + ' itens', icon: 'search', color: '#7cc4ff', cls: 'tall',
    body: '<label class="field">' + ic('search') + '<input id="q" placeholder="Ex.: Corolla, XRE, Rolex, mansão..."></label><div id="qr"></div>' });
  const q = w.querySelector('#q'), out = w.querySelector('#qr');
  function go() {
    const t = q.value.trim().toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '');
    const ids = Object.keys(ITEMS).filter(function (id) { const it = ITEMS[id]; return !t || ((it.brand || '') + ' ' + it.name).toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '').indexOf(t) >= 0; }).slice(0, 60);
    out.innerHTML = ids.length ? ids.map(itemCard).join('') : '<p class="empty">Nada encontrado. Crie um item personalizado!</p>';
  }
  q.oninput = go; go();
  setTimeout(function () { q.focus(); }, 300);
  w.body.onclick = null;
  out.onclick = function (e) { const c = e.target.closest('[data-item]'); if (c && !e.target.closest('[data-edit]')) buyDialog(c.dataset.item, function () { go(); refreshSoft(); }); };
}
function refreshSoft() { drawHud(); if (UI.view === 'shop') drawShop(); G.save(); }

function personChips(sel, name, withMe, meLabel) {
  let h = withMe ? '<button class="chip' + (!sel ? ' on' : '') + '" data-' + name + '="">' + ic('user') + (meLabel || 'Eu') + '</button>' : '';
  S.people.forEach(function (p) { h += '<button class="chip' + (sel === p.id ? ' on' : '') + '" data-' + name + '="' + p.id + '" style="--c:' + GROUP_C[p.group] + '"><i class="dot"></i>' + esc(p.name) + '</button>'; });
  return h;
}
function buyDialog(id, after) {
  const it = ITEMS[id], K = KINDS[it.kind];
  const st = { pay: 'conta', to: UI.giftTo || (K.giftOnly && S.people[0] ? S.people[0].id : null), reg: null };
  const w = sheet({ title: esc(it.brand ? it.brand + ' ' + it.name : it.name), sub: K.label, icon: K.icon, color: NODE_COLOR(id), cls: 'dlg buy', pause: true, body: '', foot: '<button class="btn glass bagb" data-bag>' + ic('bag') + 'Sacola</button><button class="btn primary" data-ok>Comprar</button>' });
  w.querySelector('[data-bag]').onclick = function () { cartAdd(id, 1); G.save(); SFX.play('bag'); buzz(12); toast(it.name + ' na sacola (' + cartCount() + ')', 'info'); closeSheet(w); if (after) after(); };
  function draw() {
    const p = price(it), tax = st.to && !K.consumable ? p * S.cfg.itcmd / 100 : 0;
    const err = buyCheck(it, st.to);
    let info = '';
    if (K.vehicle) info += '<div class="info">' + ic('garage') + 'Vagas: ' + vehicles().length + '/' + garageCap() + (st.to ? ' (presente não ocupa sua vaga)' : '') + '</div>';
    if (it.kind === 'imovel') info += '<div class="info">' + ic('garage') + 'Garagem com ' + (it.vagas || 0) + ' vaga(s)</div>';
    if (K.cost) info += '<div class="info">' + ic('calendar') + 'Custo mensal (' + (K.vehicle ? 'IPVA, seguro, manutenção' : it.kind === 'imovel' ? 'IPTU, condomínio, manutenção' : 'manutenção') + '): ~' + short(p * K.cost) + '</div>';
    if (K.dep) info += '<div class="info">' + ic(K.dep > 0 ? 'trend' : 'chart') + (K.dep > 0 ? 'Valoriza ' : 'Desvaloriza ') + Math.abs(K.dep * 100).toFixed(1).replace('.', ',') + '% ao mês</div>';
    w.setBody('<div class="buy-hero" style="--c:' + NODE_COLOR(id) + '"><div class="buy-orb">' + ic(K.icon) + '</div><div class="buy-price">' + money(p) + '</div>' + (ownedCount(id) ? '<small>Você já tem ' + ownedCount(id) + '</small>' : '') + '</div>' +
      info +
      '<div class="lbl">Pagar com</div><div class="chips"><button class="chip' + (st.pay === 'conta' ? ' on' : '') + '" data-pay="conta">' + ic('bank') + 'Conta · ' + short(S.conta) + '</button><button class="chip' + (st.pay === 'cash' ? ' on' : '') + '" data-pay="cash">' + ic('cash') + 'Na mão · ' + short(S.cash) + '</button></div>' +
      (S.people.length ? '<div class="lbl">Para quem?</div><div class="chips scroll">' + personChips(st.to, 'to', !K.giftOnly, K.charity ? 'Em meu nome' : 'Pra mim') + '</div>' : (K.giftOnly ? '<div class="info warn">' + ic('userplus') + 'Adicione pessoas na aba Pessoas para presentear.</div>' : '')) +
      (K.reg && !st.to && S.people.length ? '<div class="lbl">Registrar no nome de</div><div class="chips scroll">' + personChips(st.reg, 'reg', true, 'Meu nome') + '</div>' + (st.reg ? '<div class="info warn">' + ic('alert') + 'Laranja: você usa, mas fica no nome de outra pessoa. Risco de multa da Receita.</div>' : '') : '') +
      (tax ? '<div class="info">' + ic('file') + 'ITCMD (doação ' + S.cfg.itcmd + '%): ' + short(tax) + '</div>' : '') +
      (err ? '<div class="info err">' + ic('alert') + err + '</div>' : ''));
    const okb = w.querySelector('[data-ok]');
    okb.textContent = st.to ? 'Presentear · ' + short(p + tax) : K.charity ? 'Doar · ' + short(p) : 'Comprar · ' + short(p);
    okb.disabled = !!err;
  }
  w.body.onclick = function (e) {
    const b = e.target.closest('.chip'); if (!b) return;
    if (b.dataset.pay != null) st.pay = b.dataset.pay;
    if (b.dataset.to != null) { st.to = b.dataset.to || null; if (st.to) st.reg = null; }
    if (b.dataset.reg != null) st.reg = b.dataset.reg || null;
    SFX.play('tap'); draw();
  };
  w.querySelector('[data-ok]').onclick = function () {
    const r = buy(id, st);
    if (res(r)) { closeSheet(w); buzz(25); if (after) after(); refreshSoft(); }
  };
  draw();
}

function openCustom() {
  const w = sheet({ title: 'Personalizado', sub: 'Crie qualquer coisa para comprar', icon: 'sparkle', color: '#ffc94d', cls: 'tall',
    body: '<div id="cl"></div>', foot: '<button class="btn primary" data-new>' + ic('plus') + 'Criar item</button>' });
  function render() { w.querySelector('#cl').innerHTML = S.custom.length ? S.custom.map(function (c) { return itemCard(c.id); }).join('') : '<p class="empty">Nada aqui ainda. Crie um item com nome e preço do seu jeito: "Cavalo manga-larga", "Time de futebol", "Restaurante pro meu pai"...</p>'; }
  render(); bindItems(w, render);
  w.querySelector('[data-new]').onclick = function () {
    const kinds = ['custom', 'carro', 'moto', 'imovel', 'tech', 'moda', 'luxo', 'exp', 'presente', 'caridade'];
    let kind = 'custom';
    const a = askText({ title: 'Novo item', icon: 'sparkle', fieldIcon: 'edit', placeholder: 'Nome do item', max: 40, okLabel: 'Próximo',
      extra: '<div class="lbl">Tipo</div><div class="chips" id="kk">' + kinds.map(function (k) { return '<button class="chip' + (k === kind ? ' on' : '') + '" data-k="' + k + '">' + KINDS[k].label + '</button>'; }).join('') + '</div>',
      ok: function (name) {
        askAmount({ title: 'Preço de ' + name, icon: 'coin', presets: [10e3, 100e3, 1e6, 10e6], ok: function (v) {
          const id = 'cus_' + Date.now().toString(36);
          const it = { id: id, name: name, price: v, kind: kind, vagas: kind === 'imovel' ? 2 : undefined, custom: 1 };
          S.custom.push(it); ITEMS[id] = it; _colorCache[id] = '#ffc94d'; G.save(); render(); drawShop();
          buyDialog(id, render);
        } });
      } });
    a.querySelector('#kk').onclick = function (e) { const b = e.target.closest('[data-k]'); if (!b) return; kind = b.dataset.k; $$('#kk .chip', a).forEach(function (x) { x.classList.toggle('on', x === b); }); };
  };
}

/* ================= PESSOAS ================= */
function peopleRoot() {
  const pFam = S.people.filter(function (p) { return !p.parent; });
  function node(p) {
    const kids = S.people.filter(function (c) { return c.parent === p.id; });
    const ownedBy = S.assets.filter(function (a) { return a.owner === p.id; }).length;
    return { id: p.id, label: esc(p.name), sub: esc(p.rel) + (p.mesada ? ' · ' + short(p.mesada) + '/mês' : '') + (p.role ? ' · ' + esc(p.role.split(' ')[0]) : ''),
      html: '<b class="ini">' + esc(initials(p.name)) + '</b>', color: GROUP_C[p.group], kind: p.parent ? 'leaf' : 'cat', owned: p.received > 0, badge: ownedBy || '', ring: p.happy.toFixed(0), cls: p.role ? 'hired' : '',
      children: kids.map(node) };
  }
  const ch = pFam.map(node);
  ch.push({ id: '_addfam', label: 'Família', sub: 'adicionar', icon: 'userplus', color: '#ff7ab6', kind: 'add' });
  ch.push({ id: '_addfr', label: 'Amigo', sub: 'adicionar', icon: 'userplus', color: '#7cc4ff', kind: 'add' });
  return { id: '_me', label: esc(S.player.name), sub: 'Você · ' + S.people.length + ' pessoas', html: '<b class="ini">' + esc(initials(S.player.name)) + '</b>', color: '#ffc94d', kind: 'root', owned: true, children: ch };
}
function drawPeople(first) {
  const V = $('#view');
  if (first || !UI.tree) {
    V.innerHTML = '<div class="tree-host" id="tree"></div>' +
      '<div class="ppl-top glass" id="pstats"></div>' +
      '<div class="tree-tools"><button class="icbtn glass" id="t-center">' + ic('focus') + '</button><button class="icbtn glass primary" id="p-add">' + ic('userplus') + '</button></div>' +
      '<div class="tree-hint">Anel = felicidade · toque numa pessoa</div>';
    UI.tree = new Tree3D($('#tree'), { onTap: peopleTap, zoom: 0.9, r1: 150, gap: 120, spacing: 86 });
    $('#t-center').onclick = function () { UI.tree.focusBox(Array.from(UI.tree.pos.keys()), 140); };
    $('#p-add').onclick = function () { addPersonFlow(); };
  }
  UI.tree.set(peopleRoot());
  if (!first && UI.pplN !== S.people.length) setTimeout(function () { UI.tree && UI.tree.focusBox(Array.from(UI.tree.pos.keys()), 140); }, 60);
  UI.pplN = S.people.length;
  const mes = S.people.reduce(function (s, p) { return s + p.mesada; }, 0), sal = S.people.reduce(function (s, p) { return s + p.salario; }, 0);
  $('#pstats').innerHTML = '<div><small>Pessoas</small><b>' + S.people.length + '</b></div><div><small>Pix mensal</small><b>' + short(mes) + '</b></div><div><small>Salários</small><b>' + short(sal) + '</b></div><div><small>Já doado</small><b>' + short(S.stats.given) + '</b></div>';
  if (first) setTimeout(function () { UI.tree && UI.tree.focusBox(Array.from(UI.tree.pos.keys()), 140); }, 60);
}
function peopleTap(v) {
  SFX.play('tap'); buzz(8);
  if (v.id === '_me') return openProfile();
  if (v.id === '_addfam') return addPersonFlow('familia');
  if (v.id === '_addfr') return addPersonFlow('amigo');
  openPerson(v.id);
}
function addPersonFlow(group, parent) {
  const st = { group: group || 'familia', rel: null, parent: parent || null };
  if (parent) st.group = 'amigofam';
  const w = sheet({ title: parent ? 'Parente de ' + esc(pname(parent)) : 'Adicionar pessoa', sub: 'Quem você quer ajudar?', icon: 'userplus', color: GROUP_C[st.group], cls: 'dlg', pause: true, body: '', foot: '<button class="btn primary" data-ok>Adicionar</button>' });
  function rels() { return st.group === 'familia' ? RELS_FAM : st.group === 'amigo' ? RELS_FRIEND : RELS_FRIEND_FAM; }
  function draw() {
    if (!st.rel || rels().indexOf(st.rel) < 0) st.rel = rels()[0];
    const keepName = w.querySelector('#pn') ? w.querySelector('#pn').value : '';
    w.setBody((parent ? '' : '<div class="seg wide" id="pg"><button data-g="familia" class="' + (st.group === 'familia' ? 'on' : '') + '">' + ic('heart') + 'Família</button><button data-g="amigo" class="' + (st.group === 'amigo' ? 'on' : '') + '">' + ic('users') + 'Amigo</button></div>') +
      '<div class="lbl">Relação</div><div class="chips wrap" id="pr">' + rels().map(function (r) { return '<button class="chip' + (r === st.rel ? ' on' : '') + '" data-r="' + r + '">' + r + '</button>'; }).join('') + '</div>' +
      '<label class="field">' + ic('user') + '<input id="pn" maxlength="20" placeholder="Nome (ex.: Dona Maria)" value="' + esc(keepName) + '"></label>');
  }
  w.body.onclick = function (e) {
    const g = e.target.closest('[data-g]'), r = e.target.closest('[data-r]');
    if (g) { st.group = g.dataset.g; st.rel = null; draw(); }
    if (r) { st.rel = r.dataset.r; draw(); }
  };
  w.querySelector('[data-ok]').onclick = function () {
    let name = w.querySelector('#pn').value.trim();
    if (!name) {
      const same = S.people.filter(function (p) { return p.rel === st.rel && p.parent === st.parent; }).length;
      name = st.rel + (same ? ' ' + (same + 1) : '');
    }
    const p = addPerson({ name: name, rel: st.rel, group: st.group, parent: st.parent });
    closeSheet(w); toast(name + ' adicionado(a)!'); SFX.play('buy');
    G.save();
    if (UI.view === 'people') { drawPeople(); setTimeout(function () { UI.tree && UI.tree.focus(p.id, 1); }, 50); }
  };
  draw();
}

function openPerson(id) {
  const p = person(id); if (!p) return;
  const w = sheet({ title: esc(p.name), sub: esc(p.rel) + ' · ' + (p.group === 'familia' ? 'Família' : p.group === 'amigo' ? 'Amigo(a)' : 'Parente de ' + esc(pname(p.parent))), icon: 'user', color: GROUP_C[p.group], cls: 'tall' });
  function render() {
    const bens = S.assets.filter(function (a) { return a.owner === id; });
    const lar = laranjas().filter(function (x) { return x.o.reg === id; });
    const kids = S.people.filter(function (c) { return c.parent === id; });
    w.setBody(
      '<div class="pp-hero" style="--c:' + GROUP_C[p.group] + '"><div class="pp-av"><b>' + esc(initials(p.name)) + '</b><svg viewBox="0 0 40 40"><circle cx="20" cy="20" r="18" pathLength="100" style="stroke-dasharray:' + p.happy.toFixed(0) + ' 100"/></svg></div>' +
        '<div class="pp-stats"><div><small>Recebeu</small><b>' + short(p.received) + '</b></div><div><small>Felicidade</small><b>' + p.happy.toFixed(0) + '%</b></div><div><small>Pix mensal</small><b>' + short(p.mesada) + '</b></div></div></div>' +
      (p.role ? '<div class="info gold">' + ic('briefcase') + 'Contratado(a) como <b>' + esc(p.role) + '</b> · ' + short(p.salario) + '/mês</div>' : '') +
      '<div class="actions">' +
        act('pix', 'Pix agora', 'pix', '#6ee7a8') + act('mesada', 'Pix mensal', 'calendar', '#7cc4ff') + act('gift', 'Presentear', 'gift', '#ff7ab6') +
        (p.group !== 'familia' ? act('hire', p.role ? 'Demitir' : 'Contratar', 'briefcase', '#ffc94d') : act('rename', 'Renomear', 'edit', '#ffc94d')) +
        (p.group === 'amigo' ? act('fam', 'Parente dele(a)', 'userplus', '#a78bfa') : '') +
        (p.group !== 'familia' ? act('rename', 'Renomear', 'edit', '#9aa3b5') : '') +
        act('del', 'Remover', 'trash', '#ff6b6b') +
      '</div>' +
      (kids.length ? '<div class="lbl">Família de ' + esc(p.name) + '</div><div class="chips wrap">' + kids.map(function (c) { return '<button class="chip" data-open="' + c.id + '" style="--c:' + GROUP_C[c.group] + '"><i class="dot"></i>' + esc(c.name) + ' · ' + esc(c.rel) + '</button>'; }).join('') + '</div>' : '') +
      '<div class="lbl">Bens no nome de ' + esc(p.name) + '</div>' +
      (bens.length || lar.length ? bens.map(function (a) { return '<div class="row-item">' + ic(KINDS[a.kind].icon) + '<span>' + esc(a.name) + '<small>Doado · dele(a)</small></span><b>' + short(a.value) + '</b></div>'; }).join('') +
        lar.map(function (x) { return '<div class="row-item warn">' + ic('alert') + '<span>' + esc(x.o.name || 'Terreno em ' + x.o.city) + '<small>Laranja · seu, no nome dele(a)</small></span><b>' + short(regValue(x.t, x.o)) + '</b></div>'; }).join('')
        : '<p class="empty">Nada ainda. Que tal um carro zero?</p>'));
  }
  function act(a, l, i, c) { return '<button class="act" data-a="' + a + '" style="--c:' + c + '"><i>' + ic(i) + '</i><span>' + l + '</span></button>'; }
  w.body.onclick = function (e) {
    const o = e.target.closest('[data-open]'); if (o) { closeSheet(w); return openPerson(o.dataset.open); }
    const b = e.target.closest('[data-a]'); if (!b) return;
    SFX.play('tap');
    const a = b.dataset.a;
    if (a === 'pix') askAmount({ title: 'Pix para ' + esc(p.name), icon: 'pix', color: '#6ee7a8', max: S.conta, presets: [1000, 10000, 100000, 1000000], extra: '<p class="mute small center">Acima de R$ 100 mil incide ITCMD de ' + S.cfg.itcmd + '% (doação).</p>', okLabel: 'Enviar Pix',
      ok: function (v) { const ok = res(pix(id, v, 'conta')); if (ok) { render(); refreshPeople(); } return ok; } });
    if (a === 'mesada') askAmount({ title: 'Pix mensal para ' + esc(p.name), sub: 'Cai todo fim de mês', icon: 'calendar', color: '#7cc4ff', value: p.mesada, allowZero: true, presets: [1500, 5000, 20000, 100000], secondary: 'Cancelar Pix', okLabel: 'Salvar',
      ok: function (v) { setMesada(id, v); toast(v ? 'Pix mensal de ' + short(v) + ' agendado!' : 'Pix mensal cancelado.'); render(); refreshPeople(); },
      onSecondary: function () { setMesada(id, 0); toast('Pix mensal cancelado.', 'info'); render(); refreshPeople(); } });
    if (a === 'gift') { UI.giftTo = id; closeSheet(w); setView('shop'); drawShop(); toast('Escolha um presente para ' + p.name + ' na árvore', 'info'); }
    if (a === 'hire') {
      if (p.role) return confirmBox({ title: 'Demitir ' + esc(p.name) + '?', text: 'Ele(a) vai ficar chateado(a)...', danger: true, okLabel: 'Demitir', onOk: function () { fire(id); render(); refreshPeople(); } });
      const c = sheet({ title: 'Contratar ' + esc(p.name), sub: 'Pra andar junto com você', icon: 'briefcase', color: '#ffc94d', cls: 'dlg', pause: true,
        body: ROLES.map(function (r, i) { return '<button class="row-item btnish" data-r="' + i + '">' + ic('briefcase') + '<span>' + r.n + '<small>Sugestão: ' + short(r.s) + '/mês</small></span>' + ic('chevR') + '</button>'; }).join('') });
      c.body.onclick = function (e) {
        const r = e.target.closest('[data-r]'); if (!r) return;
        const R0 = ROLES[+r.dataset.r]; closeSheet(c);
        askAmount({ title: 'Salário de ' + esc(p.name), sub: R0.n, icon: 'briefcase', value: R0.s, presets: [R0.s / 2, R0.s, R0.s * 2, R0.s * 5], okLabel: 'Contratar',
          ok: function (v) { hire(id, R0.n, v); toast(p.name + ' agora anda com você!'); SFX.play('buy'); render(); refreshPeople(); } });
      };
    }
    if (a === 'fam') { closeSheet(w); addPersonFlow('amigofam', id); }
    if (a === 'rename') askText({ title: 'Renomear', value: p.name, ok: function (v) { p.name = v; G.save(); closeSheet(w); refreshPeople(); openPerson(id); } });
    if (a === 'del') confirmBox({ title: 'Remover ' + esc(p.name) + '?', text: 'Pix mensal e salário param. Bens já doados continuam com ele(a); bens em seu nome no nome dele(a) voltam pra você.', danger: true, okLabel: 'Remover',
      onOk: function () { removePerson(id); closeSheet(w); refreshPeople(); } });
  };
  render();
}
function refreshPeople() { G.save(); drawHud(); if (UI.view === 'people') drawPeople(); if (UI.view === 'home') drawHome(); }

function openProfile() {
  const L = level(), nx = LEVELS[L + 1];
  const w = sheet({ title: esc(S.player.name), sub: (S.player.anon ? 'Jogando como anônimo' : esc(S.player.email || '')) + ' · v' + VERSION, icon: 'crown', color: '#ffc94d', cls: 'tall',
    body: '<div class="lv-card glass"><div class="lv-top"><b>Nível ' + (L + 1) + '</b><span>' + LEVELS[L].n + '</span></div><div class="bar"><i style="width:' + (nx ? Math.min(100, (points() - LEVELS[L].min) / (nx.min - LEVELS[L].min) * 100) : 100) + '%"></i></div><small>' + (nx ? 'Gaste/presenteie mais ' + short(nx.min - points()) + ' para virar ' + nx.n : 'Nível máximo!') + '</small></div>' +
      '<div class="stat-grid">' +
      st('Prêmio', short(S.prize)) + st('Patrimônio', short(netWorth())) + st('Gasto em compras', short(S.stats.spent)) + st('Dado a pessoas', short(S.stats.given)) +
      st('Impostos pagos', short(S.stats.taxes)) + st('Lucro de negócios', short(S.stats.income)) + st('Ganho com investimentos', short(S.stats.invGain)) + st('Caridade', short(S.stats.charity)) +
      st('Multas', short(S.stats.fines)) + st('Perdido em golpes', short(S.stats.scams)) + st('Bens', String(S.assets.filter(mine).length)) + st('Terrenos', String(S.lands.length)) + '</div>' +
      '<div class="lbl">Seus números da sorte</div><div class="tray mini">' + S.numbers.map(function (n) { return '<div class="ball"><span>' + String(n).padStart(2, '0') + '</span></div>'; }).join('') + '</div>' });
  function st(a, b) { return '<div class="st glass"><small>' + a + '</small><b>' + b + '</b></div>'; }
}

/* ================= MAPA ================= */
function mapItems() {
  const houses = S.assets.filter(function (a) { return mine(a) && a.kind === 'imovel'; }).map(function (a) { return { t: 'house', o: a }; });
  return houses.concat(S.lands.filter(function (l) { return !l.owner; }).map(function (l) { return { t: 'land', o: l }; }));
}
function drawMap() {
  const V = $('#view');
  UI.mapCam = UI.mapCam || { x: 0, y: 0, z: 0.72 };
  V.innerHTML = '<div class="map-stage" id="mstage"><div class="map-cam" id="mcam"><div class="map-board" id="mboard"></div></div></div>' +
    '<div class="map-top glass" id="mtop"></div>' +
    '<div class="map-act"><button class="btn primary" id="buyland">' + ic('plus') + 'Comprar terreno</button></div>' +
    '<div class="tree-hint">Toque num lote para construir</div>';
  $('#buyland').onclick = openBuyLand;
  renderBoard();
  bindMapPan();
}
function drawMapSoft() { if ($('#mboard')) renderBoard(); }
function renderBoard() {
  const items = mapItems();
  const cols = 3, cell = 170;
  const n = Math.max(items.length, 1), rows = Math.ceil((n + 1) / cols);
  const bw = cols * cell + 40, bh = Math.max(rows, 2) * cell + 40;
  const B = $('#mboard');
  B.style.width = bw + 'px'; B.style.height = bh + 'px';
  B.style.marginLeft = (-bw / 2) + 'px'; B.style.marginTop = (-bh / 2) + 'px';
  let h = '<div class="road h"></div>';
  items.forEach(function (x, i) {
    const cx = 20 + (i % cols) * cell, cy = 20 + Math.floor(i / cols) * cell;
    if (x.t === 'house') {
      const a = x.o, s = 120;
      h += '<div class="lot house" data-house="' + a.id + '" style="left:' + (cx + (cell - s) / 2) + 'px;top:' + (cy + (cell - s) / 2) + 'px;width:' + s + 'px;height:' + s + 'px">' +
        box(18, 22, 70, 60, /mans|ilha|fazenda|quinta/i.test(a.name) ? 40 : 30, '#eae6dc', 'roof') + (a.vagas ? box(88, 70, 26, 34, 12, '#9aa3b5') : '') + (a.reg ? '<i class="flag-warn"></i>' : '') +
        '<div class="bill"><b>' + esc(a.name.replace(/\s*\(.*\)/, '')) + '</b><small>' + (a.vagas || 0) + ' vagas · ' + short(a.value) + '</small></div></div>';
    } else {
      const l = x.o;
      const s = Math.round(70 + 80 * Math.min(1, Math.log10(l.area / 200) / Math.log10(500)));
      const used = landUsed(l);
      h += '<div class="lot land' + (l.reg ? ' laranja' : '') + '" data-land="' + l.id + '" style="left:' + (cx + (cell - s) / 2) + 'px;top:' + (cy + (cell - s) / 2) + 'px;width:' + s + 'px;height:' + s + 'px">';
      const nb = l.builds.length, g = Math.ceil(Math.sqrt(Math.max(1, nb))), bs = (s - 16) / g;
      l.builds.forEach(function (b, j) {
        const B0 = BUILD[b.t];
        const bx = 8 + (j % g) * bs, by = 8 + Math.floor(j / g) * bs, w = bs * 0.78;
        const hh = Math.max(3, B0.h * (0.6 + 0.4 * Math.min(1.5, bs / 60)));
        if (!b.ready) {
          const prog = Math.min(1, (S.day - b.start) / Math.max(1, b.done - b.start));
          h += box(bx, by, w, w, Math.max(3, hh * prog), B0.c, 'wip');
        } else h += box(bx, by, w, w, hh, B0.c, B0.pool ? 'pool' : (B0.h > 40 ? 'tower' : ''));
      });
      h += '<div class="bill"><b>' + esc(l.city) + '</b><small>' + fmtInt(l.area) + ' m² · ' + fmtInt(used) + ' usados</small></div></div>';
    }
  });
  const i = items.length, cx = 20 + (i % cols) * cell, cy = 20 + Math.floor(i / cols) * cell;
  h += '<div class="lot ghost" data-new="1" style="left:' + (cx + 25) + 'px;top:' + (cy + 25) + 'px;width:120px;height:120px"><div class="bill"><b>+ Terreno</b><small>toque para comprar</small></div></div>';
  B.innerHTML = h;
  const tl = S.lands.filter(function (l) { return !l.owner; });
  const area = tl.reduce(function (s, l) { return s + l.area; }, 0), inc = businessIncome();
  $('#mtop').innerHTML = '<div><small>Imóveis</small><b>' + (items.length - tl.length) + '</b></div><div><small>Terrenos</small><b>' + tl.length + ' · ' + (area >= 1e4 ? (area / 1e4).toFixed(1).replace('.', ',') + ' ha' : fmtInt(area) + ' m²') + '</b></div><div><small>Lucro negócios</small><b>' + short(inc) + '/mês</b></div><div><small>Vagas</small><b>' + vehicles().length + '/' + garageCap() + '</b></div>';
}
function box(x, y, w, d, h, c, cls) {
  return '<div class="box ' + (cls || '') + '" style="left:' + x.toFixed(1) + 'px;top:' + y.toFixed(1) + 'px;width:' + w.toFixed(1) + 'px;height:' + d.toFixed(1) + 'px;--c:' + c + ';--h:' + h.toFixed(1) + 'px">' +
    '<i class="f top"></i><i class="f s1"></i><i class="f s2"></i><i class="f s3"></i><i class="f s4"></i></div>';
}
function bindMapPan() {
  const st = $('#mstage'), cam = UI.mapCam, pts = new Map();
  let down = null, moved = false, p0 = 0, z0 = 1;
  function apply() { $('#mcam').style.transform = 'translate(' + cam.x + 'px,' + cam.y + 'px) scale(' + cam.z + ')'; }
  apply();
  st.onpointerdown = function (e) { pts.set(e.pointerId, { x: e.clientX, y: e.clientY }); if (pts.size === 1) { down = { x: e.clientX, y: e.clientY, cx: cam.x, cy: cam.y, t: e.target.closest('.lot') }; moved = false; } else { const a = Array.from(pts.values()); p0 = Math.hypot(a[0].x - a[1].x, a[0].y - a[1].y); z0 = cam.z; moved = true; } st.setPointerCapture && st.setPointerCapture(e.pointerId); };
  st.onpointermove = function (e) {
    if (!pts.has(e.pointerId)) return; pts.set(e.pointerId, { x: e.clientX, y: e.clientY });
    if (pts.size === 2) { const a = Array.from(pts.values()); cam.z = Math.max(0.4, Math.min(2.2, z0 * Math.hypot(a[0].x - a[1].x, a[0].y - a[1].y) / (p0 || 1))); apply(); return; }
    if (!down) return; const dx = e.clientX - down.x, dy = e.clientY - down.y;
    if (Math.abs(dx) + Math.abs(dy) > 7) moved = true;
    if (moved) { cam.x = down.cx + dx; cam.y = down.cy + dy; apply(); }
  };
  st.onpointerup = st.onpointercancel = function (e) {
    pts.delete(e.pointerId);
    if (!pts.size && down) {
      if (!moved && down.t) {
        const t = down.t;
        UI.mapPend = function () { UI.mapPend = null; clearTimeout(UI.mapPt); if (t.dataset.land) openLand(t.dataset.land); else if (t.dataset.house) openAsset(t.dataset.house); else openBuyLand(); };
        UI.mapPt = setTimeout(function () { if (UI.mapPend) UI.mapPend(); }, 380);
      }
      down = null;
    }
  };
  st.onclick = function () { if (UI.mapPend) UI.mapPend(); };
  st.onwheel = function (e) { e.preventDefault(); cam.z = Math.max(0.4, Math.min(2.2, cam.z * (e.deltaY > 0 ? 0.9 : 1.1))); apply(); };
}

function openBuyLand() {
  const st = { city: 0, area: 1000, pay: 'conta' };
  const w = sheet({ title: 'Comprar terreno', sub: 'Escolha cidade e tamanho', icon: 'map', color: '#6ee7a8', cls: 'tall', pause: true, foot: '<button class="btn primary" data-ok></button>' });
  function draw() {
    const p = landPrice(st.city, st.area);
    w.setBody('<div class="lbl">Cidade · preço do m²</div><div class="chips wrap">' + CITIES.map(function (c, i) { return '<button class="chip' + (i === st.city ? ' on' : '') + '" data-c="' + i + '">' + c.n + ' · ' + money(c.m2) + '</button>'; }).join('') + '</div>' +
      '<div class="lbl">Tamanho</div><div class="chips wrap">' + LAND_SIZES.map(function (a) { return '<button class="chip' + (a === st.area ? ' on' : '') + '" data-a="' + a + '">' + (a >= 1e4 ? (a / 1e4) + ' ha' : fmtInt(a) + ' m²') + '</button>'; }).join('') + '<button class="chip" data-a="custom">' + ic('edit') + 'Outro</button></div>' +
      '<div class="land-prev"><div class="lp-iso"><i style="--s:' + (30 + 60 * Math.min(1, Math.log10(st.area / 200) / Math.log10(500))) + '%"></i></div><div><small>' + fmtInt(st.area) + ' m² em ' + CITIES[st.city].n + '</small><b>' + money(p) + '</b><small>Cabe: ' + Object.keys(BUILD).filter(function (k) { return BUILD[k].area <= st.area; }).length + ' tipos de construção</small></div></div>' +
      '<div class="lbl">Pagar com</div><div class="chips"><button class="chip' + (st.pay === 'conta' ? ' on' : '') + '" data-p="conta">' + ic('bank') + 'Conta · ' + short(S.conta) + '</button><button class="chip' + (st.pay === 'cash' ? ' on' : '') + '" data-p="cash">' + ic('cash') + 'Na mão · ' + short(S.cash) + '</button></div>');
    w.querySelector('[data-ok]').textContent = 'Comprar · ' + short(p);
  }
  w.body.onclick = function (e) {
    const b = e.target.closest('.chip'); if (!b) return; SFX.play('tap');
    if (b.dataset.c) st.city = +b.dataset.c;
    if (b.dataset.p) st.pay = b.dataset.p;
    if (b.dataset.a) {
      if (b.dataset.a === 'custom') return askText({ title: 'Área em m²', fieldIcon: 'map', placeholder: 'Ex.: 3000', ok: function (v) { const a = parseAmt(v); if (a >= 50) { st.area = a; draw(); } } });
      st.area = +b.dataset.a;
    }
    draw();
  };
  w.querySelector('[data-ok]').onclick = function () {
    const r = buyLand(st.city, st.area, st.pay);
    if (res(r)) { closeSheet(w); refresh(); if (UI.view !== 'map') setView('map'); setTimeout(function () { openLand(r.land.id); }, 350); }
  };
  draw();
}

function openLand(id) {
  const l = S.lands.find(function (x) { return x.id === id; }); if (!l) return;
  const w = sheet({ title: 'Terreno em ' + esc(l.city), sub: fmtInt(l.area) + ' m²' + (l.reg ? ' · no nome de ' + esc(pname(l.reg)) : ''), icon: 'map', color: '#6ee7a8', cls: 'tall',
    foot: '<button class="btn glass" data-sell>Vender</button><button class="btn primary" data-build>' + ic('crane') + 'Construir</button>' });
  function render() {
    const used = landUsed(l);
    w.setBody('<div class="land-bar"><div class="bar"><i style="width:' + (used / l.area * 100) + '%"></i></div><small>' + fmtInt(used) + ' de ' + fmtInt(l.area) + ' m² usados · valor ' + short(landValue(l)) + '</small></div>' +
      (l.builds.length ? l.builds.map(function (b) {
        const B = BUILD[b.t];
        const status = b.ready ? (B.inc ? 'Lucro ~' + short(B.inc) + '/mês' : B.vagas ? B.vagas + ' vagas' : 'Pronto') : 'Em obra · ' + Math.max(0, b.done - S.day) + ' dia(s)';
        return '<div class="row-item' + (b.ready ? '' : ' wip') + '" style="--c:' + B.c + '">' + ic(b.ready ? B.icon : 'crane') + '<span>' + B.n + '<small>' + status + '</small></span><button class="mini" data-demo="' + b.id + '">' + ic('trash') + '</button></div>';
      }).join('') : '<p class="empty">Terreno vazio. Construa uma casa, garagem, loja, mercado, fábrica...</p>'));
  }
  w.body.onclick = function (e) {
    const d = e.target.closest('[data-demo]'); if (!d) return;
    confirmBox({ title: 'Demolir?', text: 'Você não recupera o valor da obra.', danger: true, okLabel: 'Demolir', onOk: function () { if (res(demolish(id, d.dataset.demo))) { render(); refresh(); } } });
  };
  w.querySelector('[data-sell]').onclick = function () { confirmBox({ title: 'Vender terreno?', text: 'Você recebe 90% do valor: ' + short(landValue(l) * 0.9), okLabel: 'Vender', onOk: function () { if (res(sellLand(id))) { closeSheet(w); refresh(); } } }); };
  w.querySelector('[data-build]').onclick = function () { openBuild(l, render); };
  render();
}
function openBuild(l, after) {
  const free = l.area - landUsed(l);
  const w = sheet({ title: 'O que construir?', sub: fmtInt(free) + ' m² livres', icon: 'crane', color: '#ffc94d', cls: 'tall', pause: true,
    body: Object.keys(BUILD).map(function (k) {
      const B = BUILD[k], ok = B.area <= free;
      return '<button class="item' + (ok ? '' : ' locked') + '" data-b="' + k + '" style="--c:' + B.c + '"><div class="item-ic">' + ic(B.icon) + '</div><div class="item-t"><b>' + B.n + '</b><small>' + fmtInt(B.area) + ' m² · ' + B.days + ' dias' + (B.vagas ? ' · ' + B.vagas + ' vagas' : '') + (B.inc ? ' · lucro ~' + short(B.inc) + '/mês' : '') + '</small></div><div class="item-p"><b>' + short(B.cost) + '</b></div></button>';
    }).join('') });
  w.body.onclick = function (e) {
    const b = e.target.closest('[data-b]'); if (!b) return;
    const B = BUILD[b.dataset.b];
    if (B.area > free) return toast('Não cabe: precisa de ' + fmtInt(B.area) + ' m².', 'err');
    confirmBox({ title: 'Construir ' + B.n + '?', text: 'Custo ' + money(B.cost) + ' · fica pronto em ' + B.days + ' dias' + (B.inc ? '. Lucro médio ~' + short(B.inc) + '/mês (varia).' : '.'), okLabel: 'Construir',
      onOk: function () { if (res(build(l.id, b.dataset.b))) { closeSheet(w); after && after(); refresh(); } } });
  };
}
function openAsset(id) {
  const a = S.assets.find(function (x) { return x.id === id; }); if (!a) return;
  const K = KINDS[a.kind];
  const w = sheet({ title: esc(a.name), sub: K.label + (a.reg ? ' · no nome de ' + esc(pname(a.reg)) : ''), icon: K.icon, color: NODE_COLOR(a.item), cls: 'dlg',
    body: '<div class="stat-grid two"><div class="st glass"><small>Valor atual</small><b>' + short(a.value) + '</b></div><div class="st glass"><small>Pagou</small><b>' + short(a.paid) + '</b></div>' +
      (a.kind === 'imovel' ? '<div class="st glass"><small>Vagas</small><b>' + (a.vagas || 0) + '</b></div>' : '') + '<div class="st glass"><small>Custo/mês</small><b>' + short(a.value * (K.cost || 0)) + '</b></div></div>',
    foot: '<button class="btn glass" data-cart>' + ic('stamp') + 'Cartório</button><button class="btn danger" data-sell>Vender · ' + short(a.value * 0.9) + '</button>' });
  w.querySelector('[data-sell]').onclick = function () { if (res(sellAsset(id))) { closeSheet(w); refresh(); } };
  w.querySelector('[data-cart]').onclick = function () { closeSheet(w); openPhone('cartorio'); };
}
