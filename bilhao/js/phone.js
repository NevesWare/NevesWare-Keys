'use strict';
/* Celular dentro do jogo: Banco, Pix, Cartorio, Shopping, Simulador, Mensagens, Garagem, Contatos, Ajustes. */
const APPS = [
  { id: 'banco', n: 'Banco', i: 'bank', c: '#7cc4ff' },
  { id: 'pix', n: 'Pix', i: 'pix', c: '#6ee7a8' },
  { id: 'cartorio', n: 'Cartório', i: 'stamp', c: '#ffc94d' },
  { id: 'shop', n: 'Shopping', i: 'cart', c: '#ff7ab6' },
  { id: 'sim', n: 'Simulador', i: 'chart', c: '#a78bfa' },
  { id: 'msgs', n: 'Mensagens', i: 'chat', c: '#5ee0e6' },
  { id: 'garagem', n: 'Garagem', i: 'garage', c: '#ffa45c' },
  { id: 'contatos', n: 'Contatos', i: 'users', c: '#ff8f8f' },
  { id: 'ajustes', n: 'Ajustes', i: 'gear', c: '#9aa3b5' },
];
let PH = null;

function openPhone(app) {
  if (PH && PH.isConnected) { phoneGo(app || 'home'); return; }
  const w = document.createElement('div');
  w.className = 'phone-wrap';
  w.innerHTML = '<div class="scrim"></div><div class="phone"><div class="ph-island"></div>' +
    '<div class="ph-status"><b id="ph-clock"></b><span id="ph-date"></span><span class="ph-sig">5G ' + ic('volume') + '</span></div>' +
    '<div class="ph-screen" id="ph-screen"></div><button class="ph-bar" id="ph-bar" aria-label="Início"></button></div>';
  $('#layer').appendChild(w); PH = w;
  requestAnimationFrame(function () { requestAnimationFrame(function () { w.classList.add('in'); }); });
  w.querySelector('.scrim').onclick = closePhone;
  w.querySelector('#ph-bar').onclick = function () { if (PH.app === 'home') closePhone(); else phoneGo('home'); };
  SFX.play('open'); buzz(10);
  phoneGo(app || 'home');
}
function closePhone() { if (!PH) return; const w = PH; PH = null; w.classList.remove('in'); setTimeout(function () { w.remove(); }, 350); }
function phoneClock() {
  if (!PH) return;
  const d = new Date();
  PH.querySelector('#ph-clock').textContent = String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
  PH.querySelector('#ph-date').textContent = 'Mês ' + month() + ' · Dia ' + dayOfMonth();
}
function phoneGo(app) {
  if (!PH) return;
  PH.app = app; phoneClock();
  const scr = PH.querySelector('#ph-screen');
  scr.classList.remove('anim'); void scr.offsetWidth; scr.classList.add('anim');
  if (app === 'home') {
    scr.innerHTML = '<div class="ph-wall"><div class="ph-hello"><small>Saldo em conta</small><b>' + short(S.conta) + '</b><span>Patrimônio ' + short(netWorth()) + '</span></div>' +
      '<div class="ph-grid">' + APPS.map(function (a) { return '<button class="ph-app" data-app="' + a.id + '" style="--c:' + a.c + '"><i>' + ic(a.i) + (a.id === 'msgs' && S.events.length ? '<em>' + S.events.length + '</em>' : '') + '</i><span>' + a.n + '</span></button>'; }).join('') + '</div></div>';
    scr.onclick = function (e) { const b = e.target.closest('[data-app]'); if (b) { SFX.play('tap'); phoneGo(b.dataset.app); } };
    return;
  }
  const A = APPS.find(function (a) { return a.id === app; });
  scr.innerHTML = '<div class="ph-app-head" style="--c:' + A.c + '"><button class="icbtn sm" id="ph-back">' + ic('chevL') + '</button><b>' + A.n + '</b><i>' + ic(A.i) + '</i></div><div class="ph-body" id="ph-body"></div>';
  scr.onclick = null;
  scr.querySelector('#ph-back').onclick = function () { phoneGo('home'); };
  const body = scr.querySelector('#ph-body');
  ({ banco: appBanco, pix: appPix, cartorio: appCartorio, shop: appShop, sim: appSim, msgs: appMsgs, garagem: appGaragem, contatos: appContatos, ajustes: function () { closePhone(); openSettings(); } })[app](body);
}
function phoneRefresh() { if (PH) phoneGo(PH.app); drawHud(); if (UI.view === 'home') drawHome(); G.save(); }

/* ---- Banco ---- */
function appBanco(b) {
  const y = invYieldNet();
  b.innerHTML = '<div class="bank-card"><div class="bc-top"><b>Banco Bilhão</b><span>Black</span></div><small>Saldo em conta</small><div class="bc-amt">' + money(S.conta) + '</div>' +
    '<div class="bc-row"><div><small>Na mão</small><b>' + short(S.cash) + '</b></div><div><small>Investido</small><b>' + short(invested()) + '</b></div><div><small>Rende/mês</small><b class="up">' + short(y) + '</b></div></div><i class="bc-chip"></i></div>' +
    '<div class="ph-acts">' + pa('dep', 'Depositar', 'plus') + pa('saq', 'Sacar', 'cash') + pa('inv', 'Investir', 'trend') + pa('ext', 'Extrato', 'file') + '</div>' +
    '<div class="lbl">Investimentos · taxa ao mês</div>' +
    Object.keys(INV).map(function (k) {
      const I = INV[k];
      return '<button class="row-item btnish" data-inv="' + k + '" style="--c:' + I.c + '"><i class="dot big"></i><span>' + I.n + '<small>' + S.rates[k].toString().replace('.', ',') + '% a.m.' + (I.vol ? ' · oscila ±' + I.vol + '%' : '') + (I.ir ? ' · IR 15%' : ' · isento') + '</small></span><b>' + short(S.inv[k]) + '</b></button>';
    }).join('') +
    '<p class="mute small">Taxas editáveis em Ajustes. Rendimento cai no fim de cada mês do jogo.</p>';
  b.onclick = function (e) {
    const a = e.target.closest('[data-pa]'), r = e.target.closest('[data-inv]');
    if (a) {
      SFX.play('tap');
      const t = a.dataset.pa;
      if (t === 'dep') askAmount({ title: 'Depositar na conta', icon: 'plus', max: S.cash, ok: function (v) { const ok = res(deposit(v)); if (ok) phoneRefresh(); return ok; } });
      if (t === 'saq') askAmount({ title: 'Sacar (dinheiro na mão)', icon: 'cash', max: S.conta, presets: [1000, 10000, 100000, 1000000], ok: function (v) { const ok = res(withdraw(v)); if (ok) phoneRefresh(); return ok; } });
      if (t === 'inv') pickInv(function (k) { invDialog(k, true); });
      if (t === 'ext') extrato(['bank', 'month', 'win', 'sell', 'deal']);
    }
    if (r) invChoice(r.dataset.inv);
  };
}
function pa(id, l, i) { return '<button class="pa" data-pa="' + id + '"><i>' + ic(i) + '</i><span>' + l + '</span></button>'; }
function pickInv(cb) {
  const w = sheet({ title: 'Onde investir?', icon: 'trend', color: '#7cc4ff', cls: 'dlg', pause: true,
    body: Object.keys(INV).map(function (k) { return '<button class="row-item btnish" data-k="' + k + '" style="--c:' + INV[k].c + '"><i class="dot big"></i><span>' + INV[k].n + '<small>' + INV[k].d + '</small></span><b>' + String(S.rates[k]).replace('.', ',') + '%</b></button>'; }).join('') });
  w.body.onclick = function (e) { const b = e.target.closest('[data-k]'); if (b) { closeSheet(w); cb(b.dataset.k); } };
}
function invChoice(k) {
  const w = sheet({ title: INV[k].n, sub: INV[k].d, icon: 'trend', color: INV[k].c, cls: 'dlg', pause: true,
    body: '<div class="ev-amt">' + money(S.inv[k]) + '</div><p class="mute center small">Rende ~' + short(S.inv[k] * S.rates[k] / 100) + ' por mês (bruto)</p>',
    foot: '<button class="btn glass" data-r>Resgatar</button><button class="btn primary" data-a>Aplicar</button>' });
  w.querySelector('[data-r]').onclick = function () { closeSheet(w); invDialog(k, false); };
  w.querySelector('[data-a]').onclick = function () { closeSheet(w); invDialog(k, true); };
}
function invDialog(k, apply) {
  askAmount({ title: (apply ? 'Aplicar em ' : 'Resgatar de ') + INV[k].n, icon: 'trend', color: INV[k].c, max: apply ? S.conta : S.inv[k],
    ok: function (v) { const ok = res(apply ? invest(k, v) : redeem(k, v)); if (ok) phoneRefresh(); return ok; } });
}
function extrato(types) {
  const L = S.log.filter(function (l) { return !types || types.indexOf(l.ty) >= 0; }).slice(0, 120);
  sheet({ title: 'Extrato', sub: L.length + ' lançamentos', icon: 'file', color: '#7cc4ff', cls: 'tall',
    body: L.length ? L.map(logRow).join('') : '<p class="empty">Sem lançamentos.</p>' });
}
function logRow(l) { return '<div class="log-row"><small>M' + l.m + '</small><span>' + esc(l.t) + '</span>' + (l.a ? '<b class="' + (l.a >= 0 ? 'up' : 'down') + '">' + (l.a >= 0 ? '+' : '') + short(l.a) + '</b>' : '') + '</div>'; }

/* ---- Pix ---- */
function appPix(b) {
  const rec = S.people.filter(function (p) { return p.mesada > 0; }), hired = S.people.filter(function (p) { return p.salario > 0; });
  b.innerHTML = '<div class="pix-hero"><i>' + ic('pix') + '</i><div><small>Saindo todo mês</small><b>' + short(recurringOut()) + '</b><span>' + rec.length + ' Pix mensais · ' + hired.length + ' salários</span></div></div>' +
    '<div class="ph-acts">' + pa('send', 'Enviar Pix', 'pix') + pa('sched', 'Agendar mensal', 'calendar') + pa('hist', 'Histórico', 'file') + pa('add', 'Novo contato', 'userplus') + '</div>' +
    '<div class="lbl">Pix mensais</div>' + (rec.length ? rec.map(function (p) { return prow(p, short(p.mesada) + '/mês'); }).join('') : '<p class="empty">Nenhum Pix mensal. Ajude alguém todo mês!</p>') +
    (hired.length ? '<div class="lbl">Salários (contratados)</div>' + hired.map(function (p) { return prow(p, short(p.salario) + '/mês', p.role); }).join('') : '');
  b.onclick = function (e) {
    const a = e.target.closest('[data-pa]'), r = e.target.closest('[data-p]');
    if (r) { closePhone(); return openPerson(r.dataset.p); }
    if (!a) return; SFX.play('tap');
    const t = a.dataset.pa;
    if (t === 'add') { closePhone(); return addPersonFlow(); }
    if (t === 'hist') return extrato(['pix', 'gift']);
    if (!S.people.length) return toast('Adicione contatos em Pessoas primeiro.', 'err');
    pickPerson(t === 'send' ? 'Enviar Pix para' : 'Pix mensal para', function (pid) {
      const p = person(pid);
      if (t === 'send') askAmount({ title: 'Pix para ' + esc(p.name), icon: 'pix', color: '#6ee7a8', max: S.conta, presets: [500, 5000, 50000, 500000], okLabel: 'Enviar', ok: function (v) { const ok = res(pix(pid, v, 'conta')); if (ok) phoneRefresh(); return ok; } });
      else askAmount({ title: 'Pix mensal para ' + esc(p.name), icon: 'calendar', color: '#7cc4ff', value: p.mesada, allowZero: true, presets: [1500, 5000, 20000, 100000], ok: function (v) { setMesada(pid, v); toast('Pix mensal salvo!'); phoneRefresh(); } });
    });
  };
}
function prow(p, v, sub) { return '<button class="row-item btnish" data-p="' + p.id + '" style="--c:' + GROUP_C[p.group] + '"><b class="av">' + esc(initials(p.name)) + '</b><span>' + esc(p.name) + '<small>' + esc(sub || p.rel) + '</small></span><b>' + v + '</b></button>'; }
function pickPerson(title, cb, filter) {
  const list = S.people.filter(filter || function () { return true; });
  const w = sheet({ title: title, icon: 'users', color: '#ff7ab6', cls: 'dlg', pause: true,
    body: list.length ? list.map(function (p) { return prow(p, '', p.rel); }).join('') : '<p class="empty">Ninguém aqui ainda.</p>' });
  w.body.onclick = function (e) { const b = e.target.closest('[data-p]'); if (b) { closeSheet(w); cb(b.dataset.p); } };
}

/* ---- Cartorio ---- */
function appCartorio(b) {
  const regs = S.assets.filter(function (a) { return mine(a) && KINDS[a.kind].reg; }).map(function (a) { return { t: 'asset', o: a }; })
    .concat(S.lands.filter(function (l) { return !l.owner; }).map(function (l) { return { t: 'land', o: l }; }));
  const given = S.assets.filter(function (a) { return a.owner; }).concat(S.lands.filter(function (l) { return l.owner; }));
  b.innerHTML = '<div class="cart-hero"><i>' + ic('stamp') + '</i><div><b>Cartório de Registro</b><small>Passe escritura de casas, terrenos, carros e motos. Doação paga ITCMD (' + S.cfg.itcmd + '%). Colocar no nome de outra pessoa ("laranja") custa só a taxa, mas a Receita pode multar.</small></div></div>' +
    '<div class="lbl">Seus bens registráveis · ' + regs.length + '</div>' +
    (regs.length ? regs.map(function (x) {
      const o = x.o, nm = x.t === 'land' ? 'Terreno em ' + o.city : o.name, icn = x.t === 'land' ? 'map' : KINDS[o.kind].icon;
      return '<button class="row-item btnish' + (o.reg ? ' warn' : '') + '" data-t="' + x.t + '" data-id="' + o.id + '">' + ic(icn) + '<span>' + esc(nm) + '<small>' + (o.reg ? 'No nome de ' + esc(pname(o.reg)) + ' (laranja)' : 'No seu nome') + '</small></span><b>' + short(regValue(x.t, o)) + '</b></button>';
    }).join('') : '<p class="empty">Compre veículos, imóveis ou terrenos para registrar.</p>') +
    (given.length ? '<div class="lbl">Já doados</div>' + given.map(function (o) { return '<div class="row-item">' + ic('check') + '<span>' + esc(o.name || 'Terreno em ' + o.city) + '<small>De ' + esc(pname(o.owner)) + '</small></span><b>' + short(o.value) + '</b></div>'; }).join('') : '');
  b.onclick = function (e) {
    const r = e.target.closest('[data-id]'); if (!r) return;
    const t = r.dataset.t, id = r.dataset.id, o = findReg(t, id);
    const w = sheet({ title: esc(o.name || 'Terreno em ' + o.city), sub: o.reg ? 'Hoje: no nome de ' + esc(pname(o.reg)) : 'Hoje: no seu nome', icon: 'stamp', color: '#ffc94d', cls: 'dlg', pause: true,
      body: '<button class="row-item btnish" data-x="doar">' + ic('gift') + '<span>Doar (passar escritura)<small>Vira da pessoa de verdade · ITCMD ' + S.cfg.itcmd + '% + 0,5%</small></span>' + ic('chevR') + '</button>' +
        '<button class="row-item btnish warn" data-x="lar">' + ic('alert') + '<span>Colocar no nome de alguém<small>Continua seu, mas no nome dele(a) · taxa 0,5%</small></span>' + ic('chevR') + '</button>' +
        (o.reg ? '<button class="row-item btnish" data-x="volta">' + ic('refresh') + '<span>Voltar para o meu nome<small>Taxa 0,5%</small></span>' + ic('chevR') + '</button>' : '') });
    w.body.onclick = function (ev) {
      const x = ev.target.closest('[data-x]'); if (!x) return;
      closeSheet(w);
      if (x.dataset.x === 'volta') { if (res(cartVoltar(t, id))) phoneRefresh(); return; }
      if (!S.people.length) return toast('Adicione pessoas primeiro.', 'err');
      pickPerson(x.dataset.x === 'doar' ? 'Doar para' : 'Colocar no nome de', function (pid) {
        if (res(x.dataset.x === 'doar' ? cartDoar(t, id, pid) : cartLaranja(t, id, pid))) { phoneRefresh(); if (UI.view === 'map') drawMap(); }
      });
    };
  };
}

/* ---- Shopping ---- */
function appShop(b) {
  const cats = [['games', 'Games'], ['celulares', 'Celulares'], ['pcs', 'Computadores'], ['tvs', 'TV & Som'], ['roupas', 'Roupas'], ['tenis', 'Tênis'], ['bolsas', 'Bolsas'], ['relogios', 'Relógios'], ['joias', 'Joias'], ['presentes', 'Presentes']];
  let cur = UI.shopCat || 'games';
  function draw() {
    b.innerHTML = '<button class="field fake" id="sq">' + ic('search') + '<span>Buscar em todo o catálogo...</span></button>' +
      '<div class="chips scroll" id="sc">' + cats.map(function (c) { return '<button class="chip' + (c[0] === cur ? ' on' : '') + '" data-c="' + c[0] + '">' + c[1] + '</button>'; }).join('') + '</div>' +
      '<div class="shop-grid">' + NODE[cur].items.map(function (id) { const it = ITEMS[id]; return '<button class="sg" data-item="' + id + '" style="--c:' + NODE_COLOR(id) + '"><i>' + ic(KINDS[it.kind].icon) + (ownedCount(id) ? '<em>' + ownedCount(id) + '</em>' : '') + '</i><b>' + esc(it.name) + '</b><span>' + short(price(it)) + '</span></button>'; }).join('') + '</div>';
  }
  b.onclick = function (e) {
    if (e.target.closest('#sq')) return openSearch();
    const c = e.target.closest('[data-c]'); if (c) { cur = UI.shopCat = c.dataset.c; draw(); return; }
    const it = e.target.closest('[data-item]'); if (it) buyDialog(it.dataset.item, function () { draw(); });
  };
  draw();
}

/* ---- Simulador ---- */
function appSim(b) {
  const st = { m: 60, extra: 0 };
  function draw() {
    const pr = project(st.m, st.extra);
    const end = pr.series[pr.series.length - 1], pas = passiveIncome(), fx = fixedCosts() + st.extra, net = pas - fx;
    b.innerHTML = '<div class="seg wide" id="sm">' + [12, 60, 120, 240].map(function (m) { return '<button data-m="' + m + '" class="' + (m === st.m ? 'on' : '') + '">' + (m < 24 ? m + ' meses' : (m / 12) + ' anos') + '</button>'; }).join('') + '</div>' +
      '<div class="sim-big glass"><small>Patrimônio em ' + (st.m < 24 ? st.m + ' meses' : st.m / 12 + ' anos') + ' (' + Math.round(st.m * S.cfg.monthDays) + ' dias de jogo)</small><b class="' + (end >= netWorth() ? 'up' : 'down') + '">' + money(end) + '</b><canvas id="sim-cv"></canvas></div>' +
      '<div class="stat-grid two">' +
        '<div class="st glass"><small>Renda passiva/mês</small><b class="up">' + short(pas) + '</b></div><div class="st glass"><small>Gastos fixos/mês</small><b class="down">' + short(fx) + '</b></div>' +
        '<div class="st glass"><small>Total que vai render</small><b>' + short(pr.yields) + '</b></div><div class="st glass"><small>Total de gastos fixos</small><b>' + short(pr.costs) + '</b></div></div>' +
      '<div class="info ' + (net >= 0 ? 'gold' : 'err') + '">' + ic(net >= 0 ? 'sparkle' : 'alert') + (net >= 0 ? 'Você pode gastar até <b>' + short(net) + ' por mês</b> sem diminuir seu patrimônio.' : 'Você gasta <b>' + short(-net) + '/mês</b> a mais do que rende.' + (pr.broke ? ' O dinheiro acaba no mês ' + (month() + pr.broke) + '.' : '')) + '</div>' +
      '<button class="row-item btnish" id="sx">' + ic('sliders') + '<span>E se eu gastar mais por mês?<small>Simule um gasto mensal extra</small></span><b>' + short(st.extra) + '</b></button>';
    const cv = b.querySelector('#sim-cv');
    requestAnimationFrame(function () { miniChart(cv, [netWorth()].concat(pr.series), pr.broke ? '#ff6b6b' : '#a78bfa'); });
  }
  b.onclick = function (e) {
    const m = e.target.closest('[data-m]'); if (m) { st.m = +m.dataset.m; draw(); return; }
    if (e.target.closest('#sx')) askAmount({ title: 'Gasto extra por mês', icon: 'sliders', value: st.extra, allowZero: true, presets: [50e3, 500e3, 2e6, 10e6], ok: function (v) { st.extra = v; draw(); } });
  };
  draw();
}
function miniChart(cv, data, col) {
  if (!cv) return;
  const dpr = Math.min(2, devicePixelRatio || 1), W = cv.clientWidth, H = cv.clientHeight;
  cv.width = W * dpr; cv.height = H * dpr;
  const c = cv.getContext('2d'); c.scale(dpr, dpr);
  const mn = Math.min.apply(null, data) * 0.98, mx = Math.max.apply(null, data) * 1.02;
  const X = function (i) { return W * i / (data.length - 1); }, Y = function (v) { return 4 + (H - 8) * (1 - (v - mn) / (mx - mn || 1)); };
  const g = c.createLinearGradient(0, 0, 0, H); g.addColorStop(0, col + '66'); g.addColorStop(1, col + '00');
  c.beginPath(); data.forEach(function (v, i) { i ? c.lineTo(X(i), Y(v)) : c.moveTo(0, Y(v)); }); c.lineTo(W, H); c.lineTo(0, H); c.fillStyle = g; c.fill();
  c.beginPath(); data.forEach(function (v, i) { i ? c.lineTo(X(i), Y(v)) : c.moveTo(0, Y(v)); }); c.strokeStyle = col; c.lineWidth = 2; c.stroke();
}

/* ---- Mensagens ---- */
function appMsgs(b) {
  b.innerHTML = (S.events.length ? '<div class="lbl">Aguardando resposta</div>' + S.events.map(function (e) { return '<button class="row-item btnish warn" data-ev="' + e.id + '">' + ic(e.icon) + '<span>' + esc(e.title) + '<small>' + esc(e.text.slice(0, 60)) + '...</small></span>' + ic('chevR') + '</button>'; }).join('') : '') +
    '<div class="lbl">Notificações</div>' + (S.log.length ? S.log.slice(0, 80).map(logRow).join('') : '<p class="empty">Nada por aqui.</p>');
  b.onclick = function (e) { const r = e.target.closest('[data-ev]'); if (r) { const ev = S.events.find(function (x) { return x.id === r.dataset.ev; }); closePhone(); showEvent(ev); } };
}

/* ---- Garagem ---- */
function appGaragem(b) {
  const v = vehicles(), cap = garageCap();
  b.innerHTML = '<div class="gar-hero"><div class="gar-slots">' + Array.from({ length: Math.min(cap, 40) }).map(function (_, i) { return '<i class="' + (i < v.length ? 'on' : '') + '"></i>'; }).join('') + (cap > 40 ? '<em>+' + (cap - 40) + '</em>' : '') + '</div>' +
    '<div><small>Vagas ocupadas</small><b>' + v.length + ' / ' + cap + '</b><span>Casas e garagens construídas dão vagas.</span></div></div>' +
    (v.length ? v.map(function (a) { return '<button class="row-item btnish" data-a="' + a.id + '">' + ic(KINDS[a.kind].icon) + '<span>' + esc(a.name) + '<small>' + (a.reg ? 'No nome de ' + esc(pname(a.reg)) : 'No seu nome') + ' · pagou ' + short(a.paid) + '</small></span><b>' + short(a.value) + '</b></button>'; }).join('') : '<p class="empty">Garagem vazia. Bora para a Árvore &gt; Veículos!</p>') +
    '<div class="lbl">Outros bens</div>' + S.assets.filter(function (a) { return mine(a) && !KINDS[a.kind].vehicle && a.kind !== 'imovel'; }).map(function (a) { return '<button class="row-item btnish" data-a="' + a.id + '">' + ic(KINDS[a.kind].icon) + '<span>' + esc(a.name) + '<small>' + KINDS[a.kind].label + '</small></span><b>' + short(a.value) + '</b></button>'; }).join('');
  b.onclick = function (e) { const r = e.target.closest('[data-a]'); if (r) openAsset(r.dataset.a); };
}

/* ---- Contatos ---- */
function appContatos(b) {
  b.innerHTML = '<div class="ph-acts">' + pa('fam', 'Família', 'heart') + pa('fr', 'Amigo', 'users') + '</div>' +
    (S.people.length ? S.people.map(function (p) { return prow(p, short(p.received), p.rel + (p.parent ? ' de ' + pname(p.parent) : '')); }).join('') : '<p class="empty">Sem contatos ainda.</p>');
  b.onclick = function (e) {
    const a = e.target.closest('[data-pa]'), r = e.target.closest('[data-p]');
    if (a) { closePhone(); addPersonFlow(a.dataset.pa === 'fam' ? 'familia' : 'amigo'); }
    if (r) { closePhone(); openPerson(r.dataset.p); }
  };
}

/* ================= AJUSTES ================= */
function openSettings() {
  const w = sheet({ title: 'Configurações', sub: 'Bilhão: E agora? · v' + VERSION, icon: 'gear', color: '#9aa3b5', cls: 'tall' });
  function sw(k, on, label, sub, icn) { return '<button class="set-row" data-sw="' + k + '">' + ic(icn) + '<span>' + label + (sub ? '<small>' + sub + '</small>' : '') + '</span><i class="switch' + (on ? ' on' : '') + '"></i></button>'; }
  function vr(k, label, val, icn) { return '<button class="set-row" data-v="' + k + '">' + ic(icn) + '<span>' + label + '</span><b>' + val + '</b></button>'; }
  function render() {
    const inGame = !!S && S.started;
    w.setBody(
      '<div class="lbl">Gráficos</div><div class="glass set-card">' +
        '<div class="set-row static">' + ic('layers') + '<span>Qualidade</span></div><div class="seg wide" id="q">' + ['baixo', 'medio', 'alto'].map(function (q) { return '<button data-q="' + q + '" class="' + (PREFS.quality === q ? 'on' : '') + '">' + { baixo: 'Baixo', medio: 'Médio', alto: 'Alto' }[q] + '</button>'; }).join('') + '</div>' +
        sw('fps', PREFS.fps, 'Mostrar FPS', 'Contador de quadros no canto', 'chart') +
        sw('particles', PREFS.particles, 'Partículas no fundo', null, 'sparkle') +
        sw('tilt', PREFS.tilt, 'Movimento 3D', 'Árvores inclinam e flutuam', 'focus') +
      '</div>' +
      '<div class="lbl">Som e toque</div><div class="glass set-card">' + sw('sound', PREFS.sound, 'Efeitos sonoros', null, 'volume') + sw('haptics', PREFS.haptics, 'Vibração', null, 'phone') + '</div>' +
      (inGame ? '<div class="lbl">Jogo (tudo editável)</div><div class="glass set-card">' +
        vr('monthDays', 'Dias por mês', S.cfg.monthDays, 'calendar') +
        vr('daySecs', 'Segundos reais por dia', S.cfg.daySecs + 's', 'refresh') +
        vr('itcmd', 'ITCMD (imposto de doação)', S.cfg.itcmd + '%', 'file') +
        Object.keys(INV).map(function (k) { return vr('rate_' + k, 'Taxa ' + INV[k].n, String(S.rates[k]).replace('.', ',') + '% a.m.', 'trend'); }).join('') +
        sw('events', S.cfg.events, 'Eventos aleatórios', 'Pedidos de ajuda, golpes, negócios', 'bell') +
        sw('monthPopup', PREFS.monthPopup !== false, 'Resumo no fim do mês', null, 'calendar') +
      '</div>' : '') +
      '<div class="lbl">Conta</div><div class="glass set-card">' +
        (inGame ? vr('name', 'Nome no jogo', esc(S.player.name), 'user') : '') +
        (inGame ? '<button class="set-row" data-x="reset">' + ic('refresh') + '<span>Novo jogo<small>Apaga o progresso e sorteia de novo</small></span></button>' : '') +
        '<button class="set-row" data-x="logout">' + ic('logout') + '<span>Sair da conta</span></button>' +
      '</div>' +
      '<div class="lbl">Sobre</div><div class="glass set-card about"><img src="icon.png" alt=""><div><b>FlowLabs Studio</b><small>Bilhão: E agora? · versão ' + VERSION + '<br>© ' + new Date().getFullYear() + ' FlowLabs Studio. Todos os direitos reservados.<br>Preços aproximados, apenas para simulação.</small></div></div>' +
      '<div class="auth-links in-set"><button class="link-pill" data-soon="Discord">' + ic('discord') + 'Discord<em>em breve</em></button><button class="link-pill" data-soon="Site FlowLabs">' + ic('globe') + 'Site<em>em breve</em></button></div>');
    bindSoon(w.body);
  }
  w.body.onclick = function (e) {
    const q = e.target.closest('[data-q]'), s = e.target.closest('[data-sw]'), v = e.target.closest('[data-v]'), x = e.target.closest('[data-x]');
    if (q) { PREFS.quality = q.dataset.q; savePrefs(); render(); SFX.play('tap'); }
    if (s) {
      const k = s.dataset.sw;
      if (k === 'events') S.cfg.events = !S.cfg.events;
      else if (k === 'monthPopup') PREFS.monthPopup = PREFS.monthPopup === false;
      else PREFS[k] = !PREFS[k];
      savePrefs(); G.save(); render(); SFX.play('tap');
    }
    if (v) {
      const k = v.dataset.v;
      if (k === 'name') return askText({ title: 'Seu nome', value: S.player.name, ok: function (t) { S.player.name = t; G.save(); render(); drawHud(); } });
      if (k === 'monthDays') return numAsk('Dias por mês', S.cfg.monthDays, 1, 30, function (n) { S.cfg.monthDays = n; });
      if (k === 'daySecs') return numAsk('Segundos por dia', S.cfg.daySecs, 1, 120, function (n) { S.cfg.daySecs = n; });
      if (k === 'itcmd') return numAsk('ITCMD %', S.cfg.itcmd, 0, 20, function (n) { S.cfg.itcmd = n; });
      if (k.indexOf('rate_') === 0) { const r = k.slice(5); return numAsk('Taxa ' + INV[r].n + ' (% ao mês)', S.rates[r], -10, 50, function (n) { S.rates[r] = n; }, true); }
    }
    if (x && x.dataset.x === 'logout') confirmBox({ title: 'Sair?', text: 'Seu progresso fica salvo.', okLabel: 'Sair', onOk: function () { closeSheet(w); logout(); } });
    if (x && x.dataset.x === 'reset') confirmBox({ title: 'Começar um novo jogo?', text: 'Todo o progresso será apagado.', danger: true, okLabel: 'Apagar e recomeçar', onOk: function () {
      const pl = S.player, pz = S.prize; stopGame(); G.fresh(pl, pz); closeSheet(w); screenLottery(); } });
  };
  function numAsk(t, val, mn, mx, set, dec) {
    askText({ title: t, value: String(val).replace('.', ','), fieldIcon: 'sliders', okLabel: 'Salvar', ok: function (s) {
      const n = parseFloat(s.replace(',', '.'));
      if (isNaN(n) || n < mn || n > mx) { toast('Valor entre ' + mn + ' e ' + mx + '.', 'err'); return false; }
      set(dec ? Math.round(n * 100) / 100 : Math.round(n)); G.save(); render(); drawHud(); if (UI.view === 'home') drawHome();
    } });
  }
  render();
}
