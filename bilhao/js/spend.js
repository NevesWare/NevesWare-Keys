'use strict';
/* v1.7: novos jeitos de gastar com voce mesmo + central de empresas.
   Apps do celular: Empresas, Leilao, Oficina (personalizar veiculos), Viagens, Festas e Cassino. */

/* ---------- pagar com escolha de banco ---------- */
function payBox(o) {
  const all = BANK_IDS.concat(['cash']);
  const st = { src: o.src || all.slice().sort(function (a, b) { return bankBal(b) - bankBal(a); })[0] };
  const w = sheet({ title: o.title, sub: o.sub, icon: o.icon || 'cart', color: o.color || '#ffc94d', cls: 'dlg', pause: true, body: '', foot: '<button class="btn primary" data-ok>' + (o.okLabel || 'Pagar') + ' · ' + short(o.cost) + '</button>' });
  function dr() {
    const ok = bankBal(st.src) >= o.cost;
    w.setBody('<div class="ev-amt">' + money(o.cost) + '</div>' + (o.html || '') +
      '<div class="lbl">Pagar com</div><div class="src-row">' + all.map(function (k) { return srcChip(k, k === st.src); }).join('') + '</div>' +
      (ok ? '' : '<div class="kp-info err">' + ic('alert') + 'Falta ' + short(o.cost - bankBal(st.src)) + ' em ' + srcName(st.src) + '. Toque em pagar para juntar com outras contas.</div>'));
  }
  w.body.onclick = function (e) { const s = e.target.closest('[data-src]'); if (s) { st.src = s.dataset.src; SFX.play('tap'); dr(); } };
  w.querySelector('[data-ok]').onclick = function () {
    const go = function () {
      if (!charge(o.cost, st.src)) return toast('Saldo insuficiente.', 'err');
      S.stats.spent += o.cost; closeSheet(w); SFX.play('buy'); o.ok(st.src); G.save(); drawHud(); if (UI.view === 'home') drawHome();
    };
    ensureFunds(o.cost, st.src, function () { if (typeof needPin === 'function' && needPin(o.cost)) return pinConfirm(o.cost, go); go(); }, { title: o.title });
  };
  dr();
  return w;
}
function memory(name, v, kind) { S.memories.unshift({ id: uid(), item: null, name: name, kind: kind || 'exp', value: v, to: null, day: S.day, m: month() }); }
function happyAll(ids, v) { ids.forEach(function (id) { const p = person(id); if (p) p.happy = Math.min(100, p.happy + v); }); }
function hero(cls, icon, title, sub, kpis) {
  return '<div class="sp-hero ' + cls + '"><i>' + ic(icon) + '</i><div><b>' + title + '</b><small>' + sub + '</small></div></div>' +
    (kpis ? '<div class="sp-kpis">' + kpis.map(function (k) { return '<span><small>' + k[0] + '</small><b class="hv ' + (k[2] || '') + '">' + k[1] + '</b></span>'; }).join('') + '</div>' : '');
}
function opt(name, i, cur, n, sub, price) { return '<button class="sp-opt' + (i === cur ? ' on' : '') + '" data-' + name + '="' + i + '"><b>' + n + '</b>' + (sub ? '<small>' + sub + '</small>' : '') + (price != null ? '<em>' + price + '</em>' : '') + '</button>'; }

/* =================== EMPRESAS =================== */
function appEmpresas(b) {
  const tab = UI.empTab || 'minhas';
  const H = holding();
  let h = hero('emp', 'building2', 'Sua holding', H.n ? H.n + (H.n === 1 ? ' empresa' : ' empresas') + ' · ' + fmtInt(H.staff) + ' funcionários' : 'Abra sua primeira empresa e veja o dinheiro entrar todo mês',
    [['Valor', short(H.val)], ['Lucro/mês', (H.prof >= 0 ? '+' : '') + short(H.prof), H.prof >= 0 ? 'up' : 'down'], ['Já lucrou', short(H.earned), 'up']]);
  if (fame() >= 1) h += '<div class="sp-fame">' + ic('star') + '<span>Fama ' + Math.round(fame()) + '/100 · suas empresas vendem +' + Math.round(fame() / 4) + '%</span><em><u style="width:' + fame() + '%"></u></em></div>';
  h += '<div class="seg wide" id="emp-tabs">' + [['minhas', 'Minhas'], ['familia', 'Família'], ['abrir', 'Abrir nova']].map(function (t) { return '<button class="' + (t[0] === tab ? 'on' : '') + '" data-tab="' + t[0] + '">' + t[1] + '</button>'; }).join('') + '</div>';
  if (tab === 'minhas') {
    const list = H.list.slice().sort(function (x, y) { return bzExpect(y) - bzExpect(x); });
    h += list.length ? list.map(function (r) {
      const d = bzDef(r), e0 = bzExpect(r) * (1 - ((r.c && r.c.inv) || 0) / 100), m = bzM(bzObj(r));
      const sub = r.c ? CORP_SIZE[m.lv - 1] + ' · ' + esc(r.c.city) + (m.mgr ? ' · gerente' : '') : 'No terreno em ' + esc(r.l.city) + ' · nível ' + (m.lv || 1);
      return '<button class="row-item btnish emp-row" data-k="' + bizKey(r) + '" style="--c:' + d.c + '">' + ic(d.ic) + '<span>' + (r.c ? esc(r.c.name) : d.n) + '<small>' + sub + '</small><em class="spark-in">' + spark((bzObj(r).hist || []).slice(-8)) + '</em></span><b class="' + (e0 >= 0 ? 'up' : 'down') + '">' + (e0 >= 0 ? '+' : '') + short(e0) + '/mês</b>' + ic('chevR') + '</button>';
    }).join('') : '<p class="empty">Você ainda não tem empresas. Toque em "Abrir nova": dá pra abrir em qualquer cidade, sem terreno.</p>';
    h += '<button class="btn primary wide" data-tab="abrir">' + ic('plus') + 'Abrir nova empresa</button>';
  } else if (tab === 'familia') {
    const fam = allBiz().filter(function (r) { return r.owner; });
    h += fam.length ? fam.map(function (r) {
      const d = bzDef(r), e0 = bzExpect(r);
      return '<button class="row-item btnish" data-k="' + bizKey(r) + '" style="--c:' + d.c + '">' + ic(d.ic) + '<span>' + d.n + '<small>De ' + esc(r.pb ? r.p.name : pname(r.owner)) + (r.pb && r.pb.share ? ' · sua parte ' + r.pb.share + '%' : '') + '</small></span><b class="' + (e0 >= 0 ? 'up' : 'down') + '">' + (e0 >= 0 ? '+' : '') + short(e0) + '/mês</b>' + ic('chevR') + '</button>';
    }).join('') : '<p class="empty">Ninguém da família tem negócio ainda. Abra um pelo perfil da pessoa (Pessoas &gt; perfil &gt; Abrir negócio).</p>';
  } else {
    const cat = UI.empCat || 'comida';
    h += '<div class="chips scroll" id="emp-cat">' + CORP_CATS.map(function (c) { return '<button class="chip' + (c[0] === cat ? ' on' : '') + '" data-cat="' + c[0] + '" style="--c:' + c[3] + '">' + ic(c[2]) + c[1] + '</button>'; }).join('') + '</div>';
    h += Object.keys(CORPS).filter(function (t) { return CORPS[t].cat === cat; }).sort(function (x, y) { return CORPS[x].cost - CORPS[y].cost; }).map(function (t) {
      const T = CORPS[t], back = T.cost / Math.max(1, T.inc), have = (S.corps || []).filter(function (c) { return c.t === t; }).length;
      return '<button class="item" data-t="' + t + '" style="--c:' + T.c + '"><div class="item-ic">' + ic(T.ic) + '</div><div class="item-t"><b>' + T.n + (have ? ' · você tem ' + have : '') + '</b><small>lucro ~' + short(T.inc) + '/mês · se paga em ~' + Math.round(back) + ' meses' + (T.risk ? ' · ' + (T.risk >= 0.9 ? 'arriscado' : 'oscila') : '') + '<br>' + T.g.map(function (g) { return g[0]; }).slice(0, 3).join(', ') + '</small></div><div class="item-p"><b>' + short(T.cost) + '</b></div></button>';
    }).join('');
  }
  b.innerHTML = h;
  b.onclick = function (e) {
    const t = e.target.closest('[data-tab]'), c = e.target.closest('[data-cat]'), k = e.target.closest('[data-k]'), o = e.target.closest('[data-t]');
    if (t) { UI.empTab = t.dataset.tab; SFX.play('tap'); b.scrollTop = 0; return appEmpresas(b); }
    if (c) { UI.empCat = c.dataset.cat; SFX.play('tap'); return appEmpresas(b); }
    if (k) { SFX.play('tap'); openBiz(k.dataset.k); const ws = $$('#layer .sheet-wrap'), w = ws[ws.length - 1]; if (w) w.onclose = function () { if (PH && PH.app === 'empresas') phoneRefresh(); }; return; }
    if (o) { SFX.play('tap'); return openCorpFlow(o.dataset.t, function () { UI.empTab = 'minhas'; phoneRefresh(); }); }
  };
}
function openCorpFlow(t, after) {
  const T = CORPS[t];
  const st = { ci: 0, name: T.n, src: BANK_IDS.concat(['cash']).sort(function (a, b) { return bankBal(b) - bankBal(a); })[0] };
  const local = !(T.cat === 'industria' || T.cat === 'tech' || T.cat === 'grande');
  const w = sheet({ title: 'Abrir: ' + T.n, sub: local ? 'Cidade cara custa mais, mas vende mais' : 'Atende o país todo: a cidade não muda o preço', icon: T.ic, color: T.c, cls: 'tall', pause: true, body: '', foot: '<button class="btn primary" data-ok></button>' });
  function dr() {
    const cost = corpCost(t, st.ci), mul = corpCityMul(t, st.ci), inc = T.inc * mul.dem, ok = bankBal(st.src) >= cost;
    w.setBody('<div class="ev-amt">' + money(cost) + '</div>' +
      '<div class="sp-kpis"><span><small>Lucro médio</small><b class="up">+' + short(inc) + '/mês</b></span><span><small>Se paga em</small><b>~' + Math.round(cost / Math.max(1, inc)) + ' meses</b></span><span><small>Equipe</small><b>' + T.staff[0] + ' pessoas</b></span></div>' +
      '<div class="bz-mini">' + T.g.map(function (g) { return '<span>' + g[0] + '<small>' + money(g[1]) + ' · custa ' + money(g[2]) + '</small></span>'; }).join('') + '</div>' +
      '<div class="lbl">Nome da empresa</div><button class="set-row" data-x="name">' + ic('edit') + '<span>' + esc(st.name) + '<small>Toque para mudar</small></span>' + ic('chevR') + '</button>' +
      '<div class="lbl">Cidade</div><div class="chips wrap">' + CITIES.map(function (C, i) { const cm = corpCityMul(t, i); return '<button class="chip' + (i === st.ci ? ' on' : '') + '" data-ci="' + i + '">' + C.n + (local ? ' <small>' + (cm.dem >= 1 ? '+' : '') + Math.round((cm.dem - 1) * 100) + '%</small>' : '') + '</button>'; }).join('') + '</div>' +
      '<div class="lbl">Pagar com</div><div class="src-row">' + BANK_IDS.concat(['cash']).map(function (k) { return srcChip(k, k === st.src); }).join('') + '</div>' +
      (ok ? '' : '<div class="kp-info err">' + ic('alert') + 'Falta ' + short(cost - bankBal(st.src)) + ' em ' + srcName(st.src) + '. Toque em Abrir para juntar com outras contas.</div>') +
      '<p class="mute small">Depois de aberta você controla preço, equipe, marketing, qualidade, salários, gerente e o tamanho (de Pequena até Gigante).</p>');
    const okb = w.querySelector('[data-ok]'); okb.textContent = 'Abrir empresa · ' + short(cost);
  }
  w.body.onclick = function (e) {
    const ci = e.target.closest('[data-ci]'), s = e.target.closest('[data-src]'), x = e.target.closest('[data-x]');
    if (ci) st.ci = +ci.dataset.ci; if (s) st.src = s.dataset.src;
    if (ci || s) { SFX.play('tap'); dr(); }
    if (x) askText({ title: 'Nome da empresa', value: st.name, max: 28, fieldIcon: 'building2', ok: function (v) { st.name = v; dr(); } });
  };
  w.querySelector('[data-ok]').onclick = function () {
    const cost = corpCost(t, st.ci);
    const go = function () { const r = corpOpen(t, st.ci, st.name, st.src); res(r); if (r.ok) { SFX.play('success'); closeSheet(w); G.save(); drawHud(); drawMapSoft(); after && after(r.c); } };
    ensureFunds(cost, st.src, function () { if (typeof needPin === 'function' && needPin(cost)) return pinConfirm(cost, go); go(); }, { title: T.n });
  };
  dr();
}

/* =================== LEILAO =================== */
const AUC_POOL = [
  ['Carro esportivo clássico de 1967', 'carro', 2.5*M, 9*M], ['Supercarro edição limitada (1 de 99)', 'carro', 12*M, 30*M], ['Moto de corrida autografada', 'moto', 300*k, 1.2*M],
  ['Quadro de pintor modernista', 'luxo', 1*M, 25*M], ['Escultura de bronze do século 19', 'luxo', 400*k, 3*M], ['Diamante rosa de 5 quilates', 'luxo', 6*M, 20*M],
  ['Relógio suíço raro de 1950', 'luxo', 800*k, 5*M], ['Colar de esmeraldas da realeza', 'luxo', 2*M, 9*M], ['Bolsa de couro de crocodilo edição única', 'moda', 300*k, 1.5*M],
  ['Camisa autografada da final da Copa', 'hobby', 80*k, 900*k], ['Guitarra de um astro do rock', 'hobby', 200*k, 2*M], ['Coleção de vinhos raros (300 garrafas)', 'hobby', 500*k, 3*M],
  ['Fóssil de dinossauro completo', 'hobby', 3*M, 15*M], ['Lancha clássica restaurada', 'barco', 1.5*M, 6*M], ['Helicóptero seminovo', 'aero', 5*M, 14*M],
  ['Primeira edição de um livro famoso', 'hobby', 100*k, 800*k], ['Moeda de ouro do Império', 'luxo', 150*k, 1.2*M], ['Cavalo de raça campeão', 'hobby', 1*M, 6*M],
];
const AUC_NPC = ['Colecionador suíço', 'Sheik do Golfo', 'Bilionária de Hong Kong', 'Museu de Nova York', 'Investidor paulista', 'Magnata do petróleo', 'Galeria de Paris', 'Herdeiro italiano'];
function aucLots() {
  if (S.auc && S.auc.m === month() && S.auc.lots) return S.auc.lots;
  const pool = AUC_POOL.slice().sort(function () { return Math.random() - 0.5; }).slice(0, 6);
  S.auc = { m: month(), lots: pool.map(function (p) { const v = evMoney(rnd(p[2], p[3])); return { id: uid(), n: p[0], kind: p[1], v: v, start: evMoney(v * rnd(0.35, 0.55)), done: null }; }), won: (S.auc && S.auc.won) || 0, spent: (S.auc && S.auc.spent) || 0 };
  return S.auc.lots;
}
function appLeilao(b) {
  const lots = aucLots();
  b.innerHTML = hero('auc', 'gavel', 'Casa de Leilões', 'Lotes novos todo mês. Dispute ao vivo com colecionadores do mundo todo: às vezes sai bem abaixo do valor!', [['Arrematados', S.auc.won || 0], ['Gasto em leilões', short(S.auc.spent || 0)], ['Lotes novos', 'mês ' + (month() + 1)]]) +
    '<div class="lbl">Lotes deste mês</div>' + lots.map(function (l) {
      return '<button class="auc-lot' + (l.done ? ' done' : '') + '" data-l="' + l.id + '"' + (l.done ? ' disabled' : '') + '><i>' + ic(KINDS[l.kind].icon) + '</i><span><b>' + esc(l.n) + '</b><small>Avaliado em ' + short(l.v) + ' · lance inicial ' + short(l.start) + '</small></span>' + (l.done ? '<em class="' + (l.done === 'win' ? 'up' : 'mute') + '">' + (l.done === 'win' ? 'Seu!' : 'Vendido') + '</em>' : '<em>' + ic('gavel') + 'Disputar</em>') + '</button>';
    }).join('');
  b.onclick = function (e) { const l = e.target.closest('[data-l]'); if (l && !l.disabled) { SFX.play('tap'); auction(l.dataset.l, function () { if (PH && PH.app === 'leilao') appLeilao(b); }); } };
}
function auction(id, after) {
  const L = aucLots().find(function (x) { return x.id === id; }); if (!L || L.done) return;
  if (KINDS[L.kind].vehicle && vehicles().length + 1 > garageCap()) return toast('Sem vaga na garagem para esse lote. Compre uma casa ou garagem antes.', 'err');
  const max = L.v * rnd(0.75, 1.25); // ate onde os outros vao
  const st = { bid: L.start, who: null, t: 12, over: false, log: [] };
  const inc = function () { return evMoney(Math.max(L.start * 0.08, st.bid * 0.06)); };
  const w = sheet({ title: esc(L.n), sub: 'Leilão ao vivo · avaliado em ' + short(L.v), icon: 'gavel', color: '#ffb020', cls: 'dlg auc-dlg', pause: true, body: '', foot: '<button class="btn glass" data-x="out">Sair</button><button class="btn primary" data-x="bid"></button>' });
  function dr() {
    const me = st.who === 'me';
    w.setBody('<div class="auc-live"><small>' + (st.over ? (me ? 'ARREMATADO!' : 'Encerrado') : 'Lance atual') + '</small><b class="' + (me ? 'up' : '') + '">' + money(st.bid) + '</b><span>' + (st.who ? (me ? ic('crown') + 'Você está ganhando' : ic('user') + st.who) : 'Ninguém deu lance ainda') + '</span>' +
      '<div class="auc-timer"><u style="width:' + Math.max(0, st.t / 12 * 100) + '%"></u></div><em>' + (st.over ? '' : Math.ceil(st.t) + 's · dou-lhe uma, dou-lhe duas...') + '</em></div>' +
      '<div class="auc-log">' + st.log.slice(0, 5).map(function (x) { return '<div>' + x + '</div>'; }).join('') + '</div>');
    const bb = w.querySelector('[data-x="bid"]');
    bb.textContent = st.over ? 'Fechar' : 'Dar lance · ' + short(st.bid + (st.who ? inc() : 0));
    bb.disabled = !st.over && me;
    w.querySelector('[data-x="out"]').style.display = st.over ? 'none' : '';
  }
  function finish() {
    st.over = true; clearInterval(tm);
    if (st.who === 'me' && banksTotal() + 1e-6 < st.bid && !st.tried) {
      st.tried = true; L.done = 'lost'; st.log.unshift('Falta saldo para pagar o lote: junte contas ou resgate investimentos.'); G.save(); dr();
      return ensureBanks(st.bid, function () { L.done = null; finish(); }, { title: L.n });
    }
    if (st.who === 'me') {
      if (!chargeAuto(st.bid)) { L.done = 'lost'; st.log.unshift('Pagamento recusado: saldo insuficiente. O lote foi para o segundo lugar.'); toast('Saldo insuficiente para pagar o lote.', 'err'); }
      else {
        L.done = 'win'; S.auc.won = (S.auc.won || 0) + 1; S.auc.spent = (S.auc.spent || 0) + st.bid; S.stats.spent += st.bid;
        S.assets.push({ id: uid(), item: null, name: L.n, kind: L.kind, value: L.v, paid: st.bid, vagas: 0, owner: null, reg: null, day: S.day, auc: true });
        log('Arrematou em leilão: ' + L.n, -st.bid, 'buy'); addFame(2);
        SFX.play('success'); toast(L.n + ' é seu! ' + (st.bid < L.v ? 'Pagou ' + short(L.v - st.bid) + ' abaixo do valor.' : ''), 'ok');
      }
    } else { L.done = 'lost'; SFX.play('err'); }
    G.save(); dr(); after && after();
  }
  const tm = setInterval(function () {
    if (st.over) return;
    st.t -= 0.5;
    // os outros dao lance
    if (st.who === 'me' || !st.who) {
      const next = st.bid + inc();
      const p = st.who ? (next < max ? 0.16 : 0.01) : 0.12;
      if (Math.random() < p) { st.bid = st.who ? next : st.bid; st.who = pick(AUC_NPC); st.log.unshift(ic('user') + st.who + ': ' + short(st.bid)); st.t = Math.max(st.t, 6); SFX.play('tick'); }
    }
    if (st.t <= 0) return finish();
    dr();
  }, 500);
  w.onclose = function () { if (!st.over) { st.over = true; clearInterval(tm); if (st.who === 'me') finish(); else { L.done = 'lost'; G.save(); after && after(); } } };
  w.foot.onclick = function (e) {
    const x = e.target.closest('[data-x]'); if (!x) return;
    if (x.dataset.x === 'out' || st.over) return closeSheet(w);
    if (st.who) st.bid += inc();
    st.who = 'me'; st.t = Math.max(st.t, 6); st.log.unshift(ic('crown') + 'Você: ' + short(st.bid)); SFX.play('coin'); buzz(15); dr();
  };
  dr();
}

/* =================== OFICINA (personalizar veiculos) =================== */
const MODS = [
  { k: 'paint', n: 'Pintura', ic: 'brush', o: [['Preto fosco', 0.03], ['Branco perolado', 0.035], ['Azul elétrico', 0.03], ['Vermelho metálico', 0.03], ['Verde neon', 0.03], ['Dourado', 0.06], ['Camaleão (muda de cor)', 0.08]] },
  { k: 'wrap', n: 'Envelopamento', ic: 'layers', o: [['Fibra de carbono', 0.025], ['Cromado', 0.05], ['Fosco cinza', 0.02], ['Arte exclusiva', 0.04]] },
  { k: 'wheels', n: 'Rodas', ic: 'wheel', o: [['Aro 20 esportivas', 0.02], ['Aro 22 forjadas', 0.04], ['Fibra de carbono', 0.07], ['Douradas', 0.05]] },
  { k: 'sound', n: 'Som', ic: 'volume', o: [['Premium de fábrica', 0.015], ['Som de competição', 0.03], ['Home theater sobre rodas', 0.05]] },
  { k: 'inside', n: 'Interior', ic: 'sparkle', o: [['Couro caramelo', 0.03], ['Couro vermelho', 0.03], ['Alcântara e carbono', 0.05], ['Teto estrelado', 0.06]] },
  { k: 'armor', n: 'Blindagem', ic: 'shield', o: [['Nível III-A', 0.08], ['Nível III (fuzil)', 0.14]] },
  { k: 'engine', n: 'Motor', ic: 'bolt', o: [['Stage 1 (+15% potência)', 0.04], ['Stage 2 (+30%)', 0.08], ['Stage 3 (+60%)', 0.15]] },
];
function modCost(a, pct) { return evMoney(Math.max(5000, (a.paid || a.value) * pct)); }
function appOficina(b) {
  const v = vehicles().concat(S.assets.filter(function (a) { return mine(a) && (a.kind === 'barco' || a.kind === 'aero'); }));
  const spent = S.assets.reduce(function (s, a) { return s + (a.modSpent || 0); }, 0);
  b.innerHTML = hero('ofi', 'brush', 'Oficina dos Sonhos', 'Pintura, rodas, envelopamento, som, interior, blindagem e motor. Deixe cada veículo com a sua cara.', [['Veículos', v.length], ['Já investido', short(spent)], ['Personalizados', v.filter(function (a) { return a.mods && Object.keys(a.mods).length; }).length]]) +
    (v.length ? '<div class="lbl">Escolha o veículo</div>' + v.map(function (a) {
      const mods = a.mods ? Object.keys(a.mods).length : 0;
      return '<button class="row-item btnish" data-a="' + a.id + '" style="--c:' + (a.paint || '#ff8a3d') + '">' + ic(KINDS[a.kind].icon) + '<span>' + esc(a.name) + '<small>' + (mods ? mods + ' personalizações · ' + Object.keys(a.mods).map(function (k) { return a.mods[k]; }).slice(0, 2).join(', ') : 'Original de fábrica') + '</small></span><b>' + short(a.value) + '</b>' + ic('chevR') + '</button>';
    }).join('') : '<p class="empty">Você não tem veículos ainda. Compre um carro na Loja ou arremate um no Leilão!</p>');
  b.onclick = function (e) { const r = e.target.closest('[data-a]'); if (r) { SFX.play('tap'); openTuning(r.dataset.a, function () { if (PH && PH.app === 'oficina') appOficina(b); }); } };
}
function openTuning(id, after) {
  const a = S.assets.find(function (x) { return x.id === id; }); if (!a) return;
  a.mods = a.mods || {};
  const w = sheet({ title: esc(a.name), sub: 'Oficina · ' + short(a.value), icon: 'brush', color: '#ff8a3d', cls: 'tall', pause: true, body: '' });
  function dr() {
    w.setBody('<div class="tune-car">' + ic(KINDS[a.kind].icon) + '<div>' + MODS.map(function (M0) { return a.mods[M0.k] ? '<span>' + ic(M0.ic) + esc(a.mods[M0.k]) + '</span>' : ''; }).join('') + (Object.keys(a.mods).length ? '' : '<span class="mute">Original de fábrica</span>') + '</div></div>' +
      MODS.map(function (M0) {
        return '<section class="bk-sec"><div class="bk-t"><b>' + ic(M0.ic) + M0.n + '</b><span class="mute small">' + (a.mods[M0.k] ? 'atual: ' + esc(a.mods[M0.k]) : 'original') + '</span></div><div class="sp-opts">' +
          M0.o.map(function (o, i) { const on = a.mods[M0.k] === o[0]; return '<button class="sp-opt' + (on ? ' on' : '') + '" data-m="' + M0.k + '" data-i="' + i + '"' + (on ? ' disabled' : '') + '><b>' + o[0] + '</b><em>' + (on ? 'Instalado' : short(modCost(a, o[1]))) + '</em></button>'; }).join('') + '</div></section>';
      }).join(''));
  }
  w.body.onclick = function (e) {
    const o = e.target.closest('[data-m]'); if (!o || o.disabled) return;
    const M0 = MODS.find(function (x) { return x.k === o.dataset.m; }), op = M0.o[+o.dataset.i], cost = modCost(a, op[1]);
    payBox({ title: M0.n + ': ' + op[0], sub: esc(a.name), icon: M0.ic, color: '#ff8a3d', cost: cost, okLabel: 'Instalar',
      html: '<p class="mute small">Valoriza o veículo em cerca de ' + short(cost * 0.5) + (M0.k === 'armor' ? ' e protege contra assaltos' : '') + '.</p>',
      ok: function () { a.mods[M0.k] = op[0]; a.value += cost * 0.5; a.modSpent = (a.modSpent || 0) + cost; log('Oficina: ' + op[0] + ' no ' + a.name, -cost, 'buy'); toast(op[0] + ' instalado!', 'ok'); dr(); after && after(); } });
  };
  dr();
}

/* =================== VIAGENS =================== */
const TRIP_DEST = [
  ['Fernando de Noronha', 'sun', 2500], ['Jericoacoara', 'sun', 1200], ['Gramado no inverno', 'tree2', 1500], ['Paris', 'star', 4000], ['Maldivas', 'sun', 9000], ['Tóquio', 'globe', 5000],
  ['Nova York', 'building', 4500], ['Dubai', 'building2', 6000], ['Safári na África', 'paw', 7000], ['Alpes suíços (esqui)', 'tree2', 6500], ['Bora Bora', 'anchor', 11000], ['Volta ao mundo', 'plane', 8000],
];
const TRIP_DAYS = [3, 7, 15, 30];
const TRIP_FLY = [['Econômica', 1], ['Executiva', 4], ['Primeira classe', 9], ['Jatinho fretado', 25]];
const TRIP_HOTEL = [['Pousada boa', 0.6], ['Hotel 5 estrelas', 1.6], ['Resort tudo incluído', 2.6], ['Villa privativa com equipe', 6]];
function tripCost(st) {
  const D = TRIP_DEST[st.d], pax = 1 + st.who.length, days = TRIP_DAYS[st.days];
  const fly = (D[2] * 1.4) * TRIP_FLY[st.fly][1] * (st.fly === 3 ? 1 : pax) * (st.d === 11 ? 3 : 1);
  const stay = D[2] * TRIP_HOTEL[st.hotel][1] * days * Math.ceil(pax / 2);
  const fun = D[2] * 0.5 * days * pax * (st.vip ? 4 : 1);
  return evMoney(fly + stay + fun);
}
function appViagens(b) {
  const st = UI.trip = UI.trip || { d: 3, days: 1, fly: 1, hotel: 1, who: [], vip: false };
  const trips = S.memories.filter(function (m) { return m.trip; });
  function dr() {
    const c = tripCost(st);
    b.innerHTML = hero('trip', 'suitcase', 'Agência de Viagens', 'Monte a viagem do seu jeito: destino, dias, voo, hotel e quem vai junto.', [['Viagens feitas', trips.length], ['Gasto', short(trips.reduce(function (s, m) { return s + m.value; }, 0))], ['Países', new Set(trips.map(function (m) { return m.dest; })).size]]) +
      '<div class="lbl">Destino</div><div class="sp-opts three">' + TRIP_DEST.map(function (D, i) { return '<button class="sp-opt' + (i === st.d ? ' on' : '') + '" data-d="' + i + '">' + ic(D[1]) + '<b>' + D[0] + '</b></button>'; }).join('') + '</div>' +
      '<div class="lbl">Quantos dias</div><div class="seg wide">' + TRIP_DAYS.map(function (d, i) { return '<button class="' + (i === st.days ? 'on' : '') + '" data-days="' + i + '">' + d + ' dias</button>'; }).join('') + '</div>' +
      '<div class="lbl">Voo</div><div class="sp-opts">' + TRIP_FLY.map(function (f, i) { return opt('fly', i, st.fly, f[0]); }).join('') + '</div>' +
      '<div class="lbl">Hospedagem</div><div class="sp-opts">' + TRIP_HOTEL.map(function (f, i) { return opt('hotel', i, st.hotel, f[0]); }).join('') + '</div>' +
      '<button class="set-row" data-vip>' + ic('crown') + '<span>Pacote VIP<small>Passeios privados, chef, iate e motorista</small></span><i class="switch' + (st.vip ? ' on' : '') + '"></i></button>' +
      '<div class="lbl">Quem vai com você</div><div class="chips wrap">' + (S.people.length ? S.people.map(function (p) { return '<button class="chip' + (st.who.indexOf(p.id) >= 0 ? ' on' : '') + '" data-p="' + p.id + '">' + esc(p.name) + '</button>'; }).join('') : '<span class="mute small">Adicione pessoas para levar junto.</span>') + '</div>' +
      '<div class="sp-total"><span><small>' + (1 + st.who.length) + ' pessoa(s) · ' + TRIP_DAYS[st.days] + ' dias</small><b class="hv">' + money(c) + '</b></span><button class="btn primary" data-go>' + ic('plane') + 'Reservar</button></div>' +
      (trips.length ? '<div class="lbl">Suas viagens</div>' + trips.slice(0, 8).map(function (m) { return '<div class="row-item">' + ic('suitcase') + '<span>' + esc(m.name) + '<small>Mês ' + m.m + '</small></span><b>' + short(m.value) + '</b></div>'; }).join('') : '');
  }
  b.onclick = function (e) {
    const t = e.target.closest('button'); if (!t) return; const ds = t.dataset;
    if (ds.d != null) st.d = +ds.d; else if (ds.days != null) st.days = +ds.days; else if (ds.fly != null) st.fly = +ds.fly; else if (ds.hotel != null) st.hotel = +ds.hotel;
    else if (ds.vip != null) st.vip = !st.vip;
    else if (ds.p) { const i = st.who.indexOf(ds.p); if (i >= 0) st.who.splice(i, 1); else st.who.push(ds.p); }
    else if (ds.go != null) {
      const D = TRIP_DEST[st.d], c = tripCost(st), nm = D[0] + ' · ' + TRIP_DAYS[st.days] + ' dias';
      return payBox({ title: 'Viagem: ' + D[0], sub: TRIP_DAYS[st.days] + ' dias · ' + TRIP_FLY[st.fly][0] + ' · ' + TRIP_HOTEL[st.hotel][0], icon: 'suitcase', color: '#5ec8ff', cost: c, okLabel: 'Reservar',
        html: st.who.length ? '<p class="mute small">Vão com você: ' + st.who.map(pname).map(esc).join(', ') + '. Todo mundo fica mais feliz.</p>' : '',
        ok: function () {
          S.memories.unshift({ id: uid(), item: null, name: 'Viagem: ' + nm, kind: 'exp', value: c, to: null, day: S.day, m: month(), trip: true, dest: D[0] });
          happyAll(st.who, Math.min(30, 8 + TRIP_DAYS[st.days])); st.who.forEach(function (id) { const p = person(id); if (p) giftLog(p, 'Viagem para ' + D[0] + ' com você', c / (1 + st.who.length)); });
          addFame(st.vip || st.fly === 3 ? 3 : 1);
          log('Viagem: ' + nm, -c, 'buy'); toast('Boa viagem! ' + D[0] + ' te espera.', 'ok'); dr();
        } });
    } else return;
    SFX.play('tap'); dr();
  };
  dr();
}

/* =================== FESTAS =================== */
const PARTY_T = [['Aniversário', 'party', 1], ['Churrasco dos amigos', 'sun', 0.6], ['Réveillon', 'sparkle', 1.6], ['Festa à fantasia', 'star', 1.1], ['Casamento dos sonhos', 'heart', 2.2], ['Baile de gala', 'crown', 1.8]];
const PARTY_V = [['Sua casa', 0, 'home'], ['Salão de festas', 40*k, 'building'], ['Casa de praia alugada', 120*k, 'sun'], ['Iate', 300*k, 'boat'], ['Castelo na serra', 600*k, 'landmark'], ['Ilha particular', 2*M, 'anchor']];
const PARTY_G = [30, 100, 300, 1000, 3000];
const PARTY_F = [['Buffet simples', 120], ['Buffet completo', 300], ['Chef renomado', 800], ['Chef estrelado internacional', 2000]];
const PARTY_A = [['DJ', 15*k, 1], ['Banda ao vivo', 60*k, 2], ['Cantor famoso', 500*k, 6], ['Show internacional', 3*M, 12], ['Fogos + drones', 250*k, 3]];
function partyCost(st) {
  const g = PARTY_G[st.g];
  return evMoney((PARTY_V[st.v][1] * (1 + g / 600) + g * PARTY_F[st.f][1] + st.a.reduce(function (s, i) { return s + PARTY_A[i][1]; }, 0) + g * 90) * PARTY_T[st.t][2]);
}
function partyFame(st) { return Math.min(25, Math.round((Math.log10(PARTY_G[st.g]) * 1.5 + st.a.reduce(function (s, i) { return s + PARTY_A[i][2]; }, 0) + st.v + st.f) * PARTY_T[st.t][2])); }
function appFestas(b) {
  const st = UI.party = UI.party || { t: 0, v: 0, g: 1, f: 1, a: [0] };
  if (!hasHouse() && st.v === 0) st.v = 1;
  const done = S.memories.filter(function (m) { return m.party; });
  function dr() {
    const c = partyCost(st);
    b.innerHTML = hero('party', 'party', 'Organizador de Festas', 'Monte a festa: tipo, lugar, convidados, comida e atrações. Festa grande dá fama, e fama faz suas empresas venderem mais.', [['Festas', done.length], ['Gasto', short(done.reduce(function (s, m) { return s + m.value; }, 0))], ['Fama', Math.round(fame()) + '/100']]) +
      '<div class="lbl">Tipo</div><div class="sp-opts three">' + PARTY_T.map(function (x, i) { return '<button class="sp-opt' + (i === st.t ? ' on' : '') + '" data-t="' + i + '">' + ic(x[1]) + '<b>' + x[0] + '</b></button>'; }).join('') + '</div>' +
      '<div class="lbl">Lugar</div><div class="sp-opts">' + PARTY_V.map(function (x, i) { const lock = i === 0 && !hasHouse(); return '<button class="sp-opt' + (i === st.v ? ' on' : '') + '" data-v="' + i + '"' + (lock ? ' disabled' : '') + '><b>' + x[0] + '</b><em>' + (lock ? 'Sem casa' : x[1] ? short(x[1]) : 'grátis') + '</em></button>'; }).join('') + '</div>' +
      '<div class="lbl">Convidados</div><div class="seg wide">' + PARTY_G.map(function (g, i) { return '<button class="' + (i === st.g ? 'on' : '') + '" data-g="' + i + '">' + fmtInt(g) + '</button>'; }).join('') + '</div>' +
      '<div class="lbl">Comida</div><div class="sp-opts">' + PARTY_F.map(function (x, i) { return opt('f', i, st.f, x[0], null, short(x[1]) + '/pessoa'); }).join('') + '</div>' +
      '<div class="lbl">Atrações (várias)</div><div class="sp-opts">' + PARTY_A.map(function (x, i) { return '<button class="sp-opt' + (st.a.indexOf(i) >= 0 ? ' on' : '') + '" data-a="' + i + '"><b>' + x[0] + '</b><em>' + short(x[1]) + '</em></button>'; }).join('') + '</div>' +
      '<div class="sp-total"><span><small>' + fmtInt(PARTY_G[st.g]) + ' convidados · fama +' + partyFame(st) + '</small><b class="hv">' + money(c) + '</b></span><button class="btn primary" data-go>' + ic('party') + 'Fazer a festa</button></div>' +
      (done.length ? '<div class="lbl">Festas que você deu</div>' + done.slice(0, 8).map(function (m) { return '<div class="row-item">' + ic('party') + '<span>' + esc(m.name) + '<small>Mês ' + m.m + '</small></span><b>' + short(m.value) + '</b></div>'; }).join('') : '');
  }
  b.onclick = function (e) {
    const t = e.target.closest('button'); if (!t || t.disabled) return; const ds = t.dataset;
    if (ds.t != null) st.t = +ds.t; else if (ds.v != null) st.v = +ds.v; else if (ds.g != null) st.g = +ds.g; else if (ds.f != null) st.f = +ds.f;
    else if (ds.a != null) { const i = st.a.indexOf(+ds.a); if (i >= 0) st.a.splice(i, 1); else st.a.push(+ds.a); }
    else if (ds.go != null) {
      const c = partyCost(st), fm = partyFame(st), nm = PARTY_T[st.t][0] + ' · ' + PARTY_V[st.v][0];
      return payBox({ title: nm, sub: fmtInt(PARTY_G[st.g]) + ' convidados · ' + PARTY_F[st.f][0], icon: 'party', color: '#a78bfa', cost: c, okLabel: 'Fazer a festa',
        html: '<p class="mute small">' + (st.a.length ? 'Atrações: ' + st.a.map(function (i) { return PARTY_A[i][0]; }).join(', ') + '. ' : '') + 'Fama +' + fm + '. Toda a família e os amigos são convidados e ficam mais felizes.</p>',
        ok: function () {
          S.memories.unshift({ id: uid(), item: null, name: nm + ' (' + fmtInt(PARTY_G[st.g]) + ' pessoas)', kind: 'exp', value: c, to: null, day: S.day, m: month(), party: true });
          addFame(fm); happyAll(S.people.map(function (p) { return p.id; }), Math.min(15, 3 + fm / 2));
          log('Festa: ' + nm, -c, 'buy'); toast('Que festa! Fama +' + fm + '.', 'ok'); dr();
        } });
    } else return;
    SFX.play('tap'); dr();
  };
  dr();
}

/* =================== CASSINO =================== */
const CAS_BETS = [1*k, 10*k, 100*k, 1*M, 10*M];
const SLOT_SYM = [['7', 50, 1], ['crown', 20, 2], ['gem', 10, 3], ['star', 5, 4], ['coin', 3, 5], ['heart', 2, 6]];
const ROUL_RED = [1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36];
function casStats() { return S.casino = S.casino || { in: 0, out: 0, big: 0, n: 0 }; }
function appCassino(b) {
  const cs = casStats(), st = UI.cas = UI.cas || { g: 'slot', bet: 1, pick: 'red', spin: false };
  function dr(msg) {
    const net = cs.out - cs.in;
    b.innerHTML = hero('cas', 'dice', 'Cassino Estrela do Mar', 'Diversão para quem tem dinheiro sobrando. A casa sempre tem vantagem: jogue sabendo que é pra gastar!', [['Jogadas', cs.n], ['Resultado', (net >= 0 ? '+' : '−') + short(Math.abs(net)), net >= 0 ? 'up' : 'down'], ['Maior prêmio', short(cs.big)]]) +
      '<div class="seg wide">' + [['slot', 'Caça-níquel'], ['roul', 'Roleta'], ['dice', 'Dados']].map(function (g) { return '<button class="' + (g[0] === st.g ? 'on' : '') + '" data-g="' + g[0] + '">' + g[1] + '</button>'; }).join('') + '</div>' +
      '<div class="cas-table" id="cas-t">' + table() + '</div>' +
      '<p class="cas-msg" id="cas-msg">' + (msg || '&nbsp;') + '</p>' +
      '<div class="lbl">Aposta</div><div class="seg wide">' + CAS_BETS.map(function (v, i) { return '<button class="' + (i === st.bet ? 'on' : '') + '" data-bet="' + i + '">' + short(v) + '</button>'; }).join('') + '</div>' +
      (st.g === 'roul' ? '<div class="lbl">Apostar em</div><div class="sp-opts three">' + [['red', 'Vermelho', 'paga 2×'], ['black', 'Preto', 'paga 2×'], ['zero', 'Zero', 'paga 36×'], ['low', '1 a 18', 'paga 2×'], ['high', '19 a 36', 'paga 2×'], ['n7', 'Número 7', 'paga 36×']].map(function (o) { return '<button class="sp-opt' + (o[0] === st.pick ? ' on' : '') + '" data-pick="' + o[0] + '"><b>' + o[1] + '</b><em>' + o[2] + '</em></button>'; }).join('') + '</div>' : '') +
      (st.g === 'dice' ? '<p class="mute small">Dois dados: soma 7 ou 11 paga 3×, dois iguais pagam 5×, dois seis pagam 20×.</p>' : '') +
      '<button class="btn primary wide cas-go" data-go' + (st.spin ? ' disabled' : '') + '>' + ic(st.g === 'slot' ? 'play' : st.g === 'roul' ? 'refresh' : 'dice') + (st.g === 'slot' ? 'Girar' : st.g === 'roul' ? 'Rodar a roleta' : 'Jogar os dados') + ' · ' + short(CAS_BETS[st.bet]) + '</button>' +
      '<p class="mute small">O dinheiro sai e entra no ' + BANKS.roxo.n + '.</p>';
  }
  function sym(s) { return s === '7' ? '<b class="s7">7</b>' : ic(s); }
  function table(r) {
    if (st.g === 'slot') { const x = r || st.last || ['7', 'crown', 'gem']; return '<div class="slot">' + x.map(function (s) { return '<span>' + sym(s) + '</span>'; }).join('') + '</div>'; }
    if (st.g === 'roul') { const n = r != null ? r : st.lastN != null ? st.lastN : 0; return '<div class="roul ' + (n === 0 ? 'g' : ROUL_RED.indexOf(n) >= 0 ? 'r' : 'k') + '"><b>' + n + '</b></div>'; }
    const d = r || st.lastD || [6, 6]; return '<div class="dice2">' + d.map(function (v) { return '<span>' + v + '</span>'; }).join('') + '</div>';
  }
  function rollSlot() { const w = []; SLOT_SYM.forEach(function (s) { for (let i = 0; i < s[2]; i++) w.push(s[0]); }); return pick(w); }
  function play() {
    const bet = CAS_BETS[st.bet];
    if (bankBal('roxo') < bet) return toast('Saldo insuficiente no ' + BANKS.roxo.n + '.', 'err');
    bankAdd('roxo', -bet); cs.in += bet; cs.n++; S.stats.spent += bet; st.spin = true; dr(); buzz(10);
    let n = 0; const T = $('#cas-t', b);
    const iv = setInterval(function () {
      n++;
      if (st.g === 'slot') T.innerHTML = table([rollSlot(), rollSlot(), rollSlot()]);
      else if (st.g === 'roul') T.innerHTML = table(Math.floor(Math.random() * 37));
      else T.innerHTML = table([1 + Math.floor(Math.random() * 6), 1 + Math.floor(Math.random() * 6)]);
      SFX.play('tick');
      if (n < 14) return;
      clearInterval(iv);
      let win = 0, msg = '';
      if (st.g === 'slot') {
        const r = [rollSlot(), rollSlot(), rollSlot()]; st.last = r;
        if (r[0] === r[1] && r[1] === r[2]) { const S0 = SLOT_SYM.find(function (s) { return s[0] === r[0]; }); win = bet * S0[1]; msg = 'Trinca! ' + S0[1] + '×'; }
        else if (r[0] === r[1] || r[1] === r[2]) { win = bet * 2; msg = 'Par! 2×'; }
      } else if (st.g === 'roul') {
        const x = Math.floor(Math.random() * 37); st.lastN = x;
        const red = ROUL_RED.indexOf(x) >= 0, p = st.pick;
        if ((p === 'red' && red) || (p === 'black' && x && !red) || (p === 'low' && x >= 1 && x <= 18) || (p === 'high' && x >= 19)) win = bet * 2;
        if ((p === 'zero' && x === 0) || (p === 'n7' && x === 7)) win = bet * 36;
        msg = 'Deu ' + x + (x ? (red ? ' vermelho' : ' preto') : ' (zero)') + '.';
      } else {
        const d = [1 + Math.floor(Math.random() * 6), 1 + Math.floor(Math.random() * 6)], s = d[0] + d[1]; st.lastD = d;
        if (d[0] === 6 && d[1] === 6) win = bet * 20; else if (d[0] === d[1]) win = bet * 5; else if (s === 7 || s === 11) win = bet * 3;
        msg = 'Soma ' + s + '.';
      }
      st.spin = false;
      if (win) { bankAdd('roxo', win); cs.out += win; cs.big = Math.max(cs.big, win); SFX.play('coin'); buzz(30); log('Cassino: ganhou', win - bet, 'sell'); }
      else log('Cassino: perdeu', -bet, 'buy');
      G.save(); drawHud();
      dr((win ? '<b class="up">' + ic('trophy') + msg + ' Ganhou ' + short(win) + '!</b>' : '<span class="mute">' + msg + ' Não foi dessa vez.</span>'));
    }, 90);
  }
  b.onclick = function (e) {
    const t = e.target.closest('button'); if (!t || t.disabled || st.spin) return; const ds = t.dataset;
    if (ds.g) { st.g = ds.g; SFX.play('tap'); return dr(); }
    if (ds.bet != null) { st.bet = +ds.bet; SFX.play('tap'); return dr(); }
    if (ds.pick) { st.pick = ds.pick; SFX.play('tap'); return dr(); }
    if (ds.go != null) play();
  };
  dr();
}

/* =================== central "Gastar" (tela inicial) =================== */
const SPEND_HUB = [['shop', 'Loja', 'cart', '#ff7ab6', 'Carros, casas, joias...'], ['leilao', 'Leilão', 'gavel', '#ffb020', 'Itens raros ao vivo'], ['oficina', 'Oficina', 'brush', '#ff8a3d', 'Personalize veículos'], ['viagens', 'Viagens', 'suitcase', '#5ec8ff', 'Monte sua viagem'], ['festas', 'Festas', 'party', '#a78bfa', 'Festas e fama'], ['cassino', 'Cassino', 'dice', '#6ee7a8', 'Roleta, slots, dados'], ['empresas', 'Empresas', 'building2', '#ffc94d', 'Abra e gerencie']];
function spendHubHTML() {
  return '<section class="sp-hub"><div class="sp-hub-t"><b>Gastar com você</b><small>novas formas de aproveitar</small></div><div class="sp-hub-row">' +
    SPEND_HUB.map(function (x) { return '<button class="sp-card" data-sp="' + x[0] + '" style="--c:' + x[3] + '"><i>' + ic(x[2]) + '</i><b>' + x[1] + '</b><small>' + x[4] + '</small></button>'; }).join('') + '</div></section>';
}
