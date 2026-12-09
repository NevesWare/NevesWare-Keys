'use strict';
/* Tres bancos ficticios (Roxo Bank, VerdePay, Banco Ipê): conta, transferencia, caixinhas/cofrinhos/reservas,
   investimentos por banco (reinvestir ou sacar o rendimento sozinho), assinaturas no Pix automatico e extrato do mes.
   Regra: aplicou/guardou no mes, fica travado; resgate cai no fechamento do mes. */

function hvToggle() { PREFS.hideVals = !PREFS.hideVals; savePrefs(); SFX.play('tap'); phoneRefresh(); }
function eyeBtn() { return '<button class="bk-ic" data-bk="eye" aria-label="Mostrar ou esconder valores">' + ic(PREFS.hideVals ? 'eyeoff' : 'eye') + '</button>'; }
function bkAct(id, label, icon) { return '<button class="bk-act" data-bk="' + id + '"><i>' + ic(icon) + '</i><span>' + label + '</span></button>'; }
function pctTxt(v) { return String(Math.round(v * 100) / 100).replace('.', ',') + '%'; }
function autoTxt(o) { return o.mode === 'withdraw' ? ic('repeat') + 'saca pra ' + (o.dest === 'cash' ? 'mão' : BANKS[o.dest || o.bank].short) : ic('refresh') + 'reinveste'; }
function boxCard(b) {
  const pct = b.goal ? Math.min(100, b.bal / b.goal * 100) : 0;
  return '<button class="bx" data-box="' + b.id + '" style="--c:' + b.color + '"><i>' + ic(b.icon) + '</i><span><b>' + esc(b.name) + '</b>' +
    '<small>' + (b.lock ? ic('lock') + short(b.lock) + ' travado · ' : '') + (b.out ? ic('unlock') + short(b.out) + ' saindo · ' : '') + 'rendeu ' + short(b.earned || 0) + ' · ' + autoTxt(b) + '</small>' +
    (b.goal ? '<em class="bx-bar"><u style="width:' + pct.toFixed(1) + '%"></u></em>' : '') + '</span><b class="hv">' + short(b.bal) + (b.goal ? '<small>de ' + short(b.goal) + '</small>' : '') + '</b></button>';
}
function posCard(p, showBank) {
  const I = INV[p.prod], B = BANKS[p.bank], pr = posProfit(p);
  return '<button class="bk-inv" data-pos="' + p.id + '" style="--c:' + I.c + '"><i class="dot big"></i><span><b>' + prodName(p.bank, p.prod) + (showBank ? ' <em class="bk-tag" style="--c:' + B.c + '">' + B.short + '</em>' : '') + '</b>' +
    '<small>' + pctTxt(posRate(p)) + ' a.m.' + (I.vol ? ' · <em class="warn">oscila</em>' : '') + ' · ' + autoTxt(p) + (p.lock ? ' · ' + ic('lock') + short(p.lock) : '') + (p.out ? ' · ' + ic('unlock') + short(p.out) : '') + '</small></span>' +
    '<b class="hv">' + short(p.bal) + (pr > 1 ? '<small class="up">+' + short(pr) + '</small>' : p.paid > 1 ? '<small class="up">sacou ' + short(p.paid) + '</small>' : '') + '</b></button>';
}
function bankInvSec(bank) {
  const L = S.pos.filter(function (p) { return p.bank === bank; });
  return '<section class="bk-sec"><div class="bk-t"><b>Investimentos</b><span class="hv">' + short(invTotal(bank)) + '</span></div>' +
    '<p class="bk-sub">' + ic('lock') + 'Aplicou, fica travado até o fim do mês. Escolha se o rendimento reinveste ou cai sozinho na conta.</p>' +
    (L.length ? L.map(function (p) { return posCard(p); }).join('') : '') +
    '<button class="bk-new" data-bk="inv">' + ic('plus') + 'Nova aplicação</button></section>';
}
function lastMoves(bank) {
  const B = bank && BANKS[bank];
  const L = S.log.filter(function (l) { return l.ty !== 'people' && l.ty !== 'info' && l.ty !== 'month' && (!B || l.t.indexOf(B.short) >= 0 || l.t.indexOf(B.n) >= 0); }).slice(0, 5);
  return L.length ? L.map(moveRow).join('') : '<p class="empty">Sem movimentações ainda.</p>';
}
function moveRow(l) {
  const C = STMT_CAT[l.ty] || STMT_CAT.move;
  return '<div class="mv" style="--c:' + C.c + '"><i class="' + (l.a > 0 ? 'in' : l.a < 0 ? 'out' : 'nt') + '">' + ic(C.i) + '</i><span>' + esc(l.t) + '<small>' + C.n + ' · mês ' + l.m + '</small></span>' + (l.a ? '<b class="hv ' + (l.a >= 0 ? 'up' : '') + '">' + (l.a >= 0 ? '+' : '−') + short(Math.abs(l.a)) + '</b>' : '') + '</div>';
}
function bankHead(bank, extra) {
  const B = BANKS[bank];
  return '<header class="bk-head"><div class="bk-row"><button class="bk-av" data-bk="home" aria-label="Voltar">' + ic('chevL') + '</button><div class="bk-hi"><small>' + B.n + '</small><b>' + (bank === 'roxo' ? 'Olá, ' : '') + esc(S.player.name.split(' ')[0]) + '</b></div>' + eyeBtn() + '<button class="bk-ic" data-bk="ext" aria-label="Extrato">' + ic('list') + '</button></div>' + (extra || '') + '</header>';
}
function bankBoxSec(bank, empty) {
  const B = BANKS[bank], boxes = S.boxes.filter(function (x) { return x.bank === bank; });
  return '<section class="bk-sec" id="bk-boxes"><div class="bk-t"><b>' + B.boxes + '</b><span class="hv">' + short(boxesTotal(bank)) + '</span></div><p class="bk-sub">Rendem ' + cdiPct(bank) + '% do CDI · nunca caem · IR só sobre o lucro</p>' +
    (boxes.length ? boxes.map(boxCard).join('') : empty ? '<p class="empty">' + empty + '</p>' : '') + '<button class="bk-new" data-bk="newbox">' + ic('plus') + 'Nova ' + (B.box === 'Cofrinho' ? 'meta (cofrinho)' : B.box.toLowerCase()) + '</button></section>';
}
function bankSubsSec(bank) {
  const L = S.subs.filter(function (x) { return x.on && x.bank === bank; });
  if (!L.length) return '';
  return '<section class="bk-sec"><div class="bk-t"><b>Pix automático</b><span class="hv">−' + short(subsMonthly(bank)) + '/mês</span></div>' +
    L.map(function (x) { const X = SUBS[x.sid]; return '<button class="mv" data-sub="' + x.id + '" style="--c:' + X.c + '"><i class="out">' + ic(X.i) + '</i><span>' + X.n + '<small>Todo fechamento de mês</small></span><b class="hv">−' + money(X.p) + '</b></button>'; }).join('') + '</section>';
}
function bankFoot(txt) { return '<p class="bk-foot">' + txt + ' IR ' + (S.cfg.ir === false ? 'desligado' : S.cfg.irRate + '% só sobre o lucro (poupança isenta)') + '.</p>'; }

/* ================= ROXO BANK ================= */
function appRoxo(b) {
  const dc = daysToClose();
  b.className = 'ph-body bank-body bk roxo';
  b.innerHTML = bankHead('roxo') +
    '<section class="bk-sec bk-bal"><small>Saldo em conta</small><div class="bk-amt hv">' + money(S.conta) + '</div>' +
      '<div class="bk-yield">' + ic('trend') + 'Rende <b class="hv">+' + short(invYieldGross('roxo')) + '</b> no fechamento · faltam ' + dc + ' dia' + (dc > 1 ? 's' : '') + '</div></section>' +
    '<div class="bk-acts">' + bkAct('pix', 'Área Pix', 'pix') + bkAct('tr', 'Transferir', 'swap') + bkAct('inv', 'Investir', 'trend') + bkAct('box', 'Caixinhas', 'coin') + bkAct('dep', 'Depositar', 'plus') + bkAct('saq', 'Sacar', 'cash') + '</div>' +
    bankBoxSec('roxo') + bankInvSec('roxo') + bankSubsSec('roxo') +
    '<section class="bk-sec"><div class="bk-t"><b>Últimas movimentações</b><button class="bk-link" data-bk="ext">Extrato do mês</button></div>' + lastMoves('roxo') + '</section>' +
    bankFoot('Banco fictício do jogo.');
  b.onclick = function (e) { bankClick(e, 'roxo'); };
}

/* ================= VERDEPAY ================= */
function appVerde(b) {
  const y = invYieldGross('verde');
  b.className = 'ph-body bank-body bk verde';
  b.innerHTML = bankHead('verde', '<div class="vp-card"><small>Saldo VerdePay</small><div class="bk-amt hv">' + money(S.conta2) + '</div><span>Guardado: <b class="hv">' + short(boxesTotal('verde') + invTotal('verde')) + '</b> · cofrinhos rendem ' + cdiPct('verde') + '% do CDI</span></div>') +
    '<div class="bk-acts four">' + bkAct('pix', 'Pagar', 'pix') + bkAct('tr', 'Transferir', 'swap') + bkAct('newbox', 'Cofrinho', 'coin') + bkAct('inv', 'Investir', 'trend') + bkAct('dep', 'Depositar', 'plus') + bkAct('saq', 'Sacar', 'cash') + bkAct('ext', 'Extrato', 'list') + bkAct('subs', 'Assinaturas', 'repeat') + '</div>' +
    '<section class="vp-promo">' + ic('trend') + '<div><b>Seu dinheiro rende ' + cdiPct('verde') + '% do CDI</b><small>Guarde num cofrinho e veja crescer todo mês. Previsto: <b class="hv">+' + short(y) + '</b>/mês</small></div></section>' +
    bankBoxSec('verde', 'Crie um cofrinho pra uma meta: viagem, carro, reserva...') + bankInvSec('verde') + bankSubsSec('verde') +
    '<section class="bk-sec"><div class="bk-t"><b>Atividade</b><button class="bk-link" data-bk="ext">Extrato do mês</button></div>' + lastMoves('verde') + '</section>' +
    bankFoot('Carteira fictícia do jogo. Cofrinhos nunca caem.');
  b.onclick = function (e) { bankClick(e, 'verde'); };
}

/* ================= BANCO IPÊ (banco tradicional) ================= */
function appIpe(b) {
  b.className = 'ph-body bank-body bk ipe';
  b.innerHTML = bankHead('ipe', '<div class="ipe-card"><div><small>Conta corrente</small><div class="bk-amt hv">' + money(S.conta3) + '</div></div><span>Ag. 1822 · C/C ' + String(1e5 + (S.player.name.length * 7919) % 899999).slice(0, 6) + '-' + (S.player.name.length % 9) + '</span></div>') +
    '<div class="bk-acts four">' + bkAct('pix', 'Pix', 'pix') + bkAct('tr', 'Transferir', 'swap') + bkAct('inv', 'Investir', 'trend') + bkAct('newbox', 'Reserva', 'coin') + bkAct('dep', 'Depositar', 'plus') + bkAct('saq', 'Sacar', 'cash') + bkAct('ext', 'Extrato', 'list') + bkAct('subs', 'Débito auto.', 'repeat') + '</div>' +
    '<section class="ipe-strip">' + ic('shield') + '<span><b>Poupança, Tesouro e CDB</b><small>Banco tradicional. Poupança isenta de IR e fundos garantidos.</small></span></section>' +
    bankInvSec('ipe') + bankBoxSec('ipe', 'Separe uma reserva de emergência ou pra uma meta.') + bankSubsSec('ipe') +
    '<section class="bk-sec"><div class="bk-t"><b>Lançamentos</b><button class="bk-link" data-bk="ext">Extrato do mês</button></div>' + lastMoves('ipe') + '</section>' +
    bankFoot('Banco fictício do jogo.');
  b.onclick = function (e) { bankClick(e, 'ipe'); };
}

function bankClick(e, bank) {
  const a = e.target.closest('[data-bk]'), bx = e.target.closest('[data-box]'), ps = e.target.closest('[data-pos]'), sb = e.target.closest('[data-sub]');
  if (bx) { SFX.play('tap'); return openBox(bx.dataset.box); }
  if (ps) { SFX.play('tap'); return openPos(ps.dataset.pos); }
  if (sb) { SFX.play('tap'); return openSub(sb.dataset.sub); }
  if (!a) return;
  SFX.play('tap');
  const t = a.dataset.bk, B = BANKS[bank];
  if (t === 'home') return phoneGo('home');
  if (t === 'eye') return hvToggle();
  if (t === 'ext') return phoneGo('extrato');
  if (t === 'subs') return phoneGo('subs');
  if (t === 'pix') return phoneGo('pix');
  if (t === 'tr') return openTransfer(bank);
  if (t === 'inv') return newInvest(bank);
  if (t === 'newbox') return newBox(bank);
  if (t === 'box') { const L = S.boxes.filter(function (x) { return x.bank === bank; }); return L.length ? phoneRefreshScrollTo('#bk-boxes') : newBox(bank); }
  if (t === 'dep') return askAmount({ title: 'Depositar no ' + B.n, sub: 'Do dinheiro na mão', icon: 'plus', color: B.c, max: S.cash, ok: function (v) { const r = deposit(v, bank); res(r); if (r.ok) phoneRefresh(); return r.ok; } });
  if (t === 'saq') return askAmount({ title: 'Sacar do ' + B.n, sub: 'Vira dinheiro na mão', icon: 'cash', color: B.c, max: bankBal(bank), presets: [1000, 10000, 100000, 'Tudo'], ok: function (v) { const r = withdraw(v, bank); res(r); if (r.ok) phoneRefresh(); return r.ok; } });
}
function phoneRefreshScrollTo(sel) { const el = PH && PH.querySelector(sel), sc = PH && PH.querySelector('#ph-body'); if (el && sc) sc.scrollTo({ top: sc.scrollTop + el.getBoundingClientRect().top - sc.getBoundingClientRect().top - 8, behavior: 'smooth' }); }
function refreshAny() { if (PH) phoneRefresh(); else { drawHud(); if (UI.view === 'home') drawHome(); G.save(); } }

/* ---------- transferencia entre os 3 bancos ---------- */
function openTransfer(from, to) {
  from = from || 'roxo';
  const st = { to: to && to !== from ? to : BANK_IDS.find(function (b) { return b !== from; }) };
  function toRow(src) { return '<div class="lbl">Para</div><div class="src-row" id="tr-to">' + BANK_IDS.filter(function (b) { return b !== src; }).map(function (b) { return srcChip(b, b === st.to, 'to'); }).join('') + '</div>'; }
  const w = askAmount({ title: 'Transferir entre bancos', sub: 'Na hora, sem taxa', icon: 'swap', color: BANKS[from].c, from: BANK_IDS.slice(), src: from, fromLabel: 'De', presets: ['25%', '50%', 'Tudo'],
    extra: toRow(from), okLabel: 'Transferir', secure: true,
    onSrc: function (src, w) { if (st.to === src) st.to = BANK_IDS.find(function (b) { return b !== src; }); w.querySelector('#kp-extra').innerHTML = toRow(src); },
    ok: function (v, w, src) { const r = transferBank(src, st.to, v); res(r); if (r.ok) { SFX.play('coin'); refreshAny(); } return r.ok; } });
  w.body.addEventListener('click', function (e) { const t = e.target.closest('#tr-to [data-to]'); if (!t) return; st.to = t.dataset.to; SFX.play('tap'); w.querySelector('#kp-extra').innerHTML = toRow(w.st.src); });
}

/* ---------- escolher para onde vai o rendimento ---------- */
function destChips(cur, bank) { return '<div class="src-row">' + BANK_IDS.concat(['cash']).map(function (k) { return srcChip(k, k === cur, 'dest').replace('<small>' + (BANKS[k] ? BANKS[k].n : 'Na mão') + '</small>', '<small>' + (BANKS[k] ? BANKS[k].n : 'Na mão') + (k === bank ? ' · mesmo banco' : '') + '</small>'); }).join('') + '</div>'; }
function autoPicker(st, bank) {
  return '<div class="lbl">Rendimento todo mês</div><div class="seg wide" data-mode><button data-m="reinvest" class="' + (st.mode !== 'withdraw' ? 'on' : '') + '">' + ic('refresh') + 'Reinvestir sozinho</button><button data-m="withdraw" class="' + (st.mode === 'withdraw' ? 'on' : '') + '">' + ic('repeat') + 'Sacar automático</button></div>' +
    (st.mode === 'withdraw' ? '<p class="mute small">O rendimento cai sozinho no destino em todo fechamento e já conta como saldo. O valor aplicado continua rendendo.</p><div class="lbl">Sacar pra onde</div>' + destChips(st.dest || bank, bank) : '<p class="mute small">O rendimento entra no próprio investimento e rende junto (juros compostos).</p>');
}
function openAuto(kind, id) {
  const o = kind === 'box' ? S.boxes.find(function (x) { return x.id === id; }) : posById(id);
  if (!o) return;
  const st = { mode: o.mode || 'reinvest', dest: o.dest || o.bank };
  const w = sheet({ title: 'Rendimento automático', sub: kind === 'box' ? esc(o.name) : prodName(o.bank, o.prod) + ' · ' + BANKS[o.bank].n, icon: 'repeat', color: BANKS[o.bank].c, cls: 'dlg', pause: true, body: '', foot: '<button class="btn primary" data-ok>Salvar</button>' });
  function draw() { w.setBody(autoPicker(st, o.bank)); }
  w.body.onclick = function (e) { const m = e.target.closest('[data-m]'), d = e.target.closest('[data-dest]'); if (m) st.mode = m.dataset.m; if (d) st.dest = d.dataset.dest; if (m || d) { SFX.play('tap'); draw(); } };
  w.querySelector('[data-ok]').onclick = function () { res(setAuto(kind, id, st.mode, st.dest)); closeSheet(w); G.save(); refreshAny(); };
  draw();
}

/* ---------- nova aplicacao: banco > produto > rendimento > valor (tecladinho) ---------- */
function newInvest(bank, prod) {
  const st = { bank: bank || 'roxo', prod: prod || null, mode: 'reinvest', dest: null };
  const w = sheet({ title: 'Nova aplicação', sub: 'Escolha o banco e o investimento', icon: 'trend', color: BANKS[st.bank].c, cls: 'tall inv-new', pause: true, body: '', foot: '<button class="btn primary" data-ok>Continuar</button>' });
  function draw() {
    const B = BANKS[st.bank];
    if (st.prod && B.prods.indexOf(st.prod) < 0) st.prod = null;
    if (!st.prod) st.prod = B.prods[0];
    const ex = posOf(st.bank, st.prod);
    if (ex && !st.touched) { st.mode = ex.mode; st.dest = ex.dest; }
    w.setBody('<div class="lbl">Banco</div><div class="src-row">' + BANK_IDS.map(function (b) { return srcChip(b, b === st.bank, 'bank'); }).join('') + '</div>' +
      '<div class="lbl">Investimento</div>' + B.prods.map(function (k) {
        const I = INV[k], r = S.rates[k] * (k === 'cdb' ? B.cdb : 1), p = posOf(st.bank, k);
        return '<button class="row-item btnish' + (k === st.prod ? ' on' : '') + '" data-k="' + k + '" style="--c:' + I.c + '"><i class="dot big"></i><span>' + prodName(st.bank, k) + '<small>' + I.d + (p ? ' · você tem ' + short(p.bal) : '') + '</small></span><b>' + pctTxt(r) + '<small>a.m.</small></b></button>';
      }).join('') + autoPicker(st, st.bank));
    w.querySelector('.sheet-head .sh-ic').style.setProperty('--c', B.c);
  }
  w.body.onclick = function (e) {
    const bk = e.target.closest('[data-bank]'), k = e.target.closest('[data-k]'), m = e.target.closest('[data-m]'), d = e.target.closest('[data-dest]');
    if (bk) { st.bank = bk.dataset.bank; st.touched = false; }
    if (k) { st.prod = k.dataset.k; st.touched = false; }
    if (m) { st.mode = m.dataset.m; st.touched = true; }
    if (d) { st.dest = d.dataset.dest; st.touched = true; }
    if (bk || k || m || d) { SFX.play('tap'); draw(); }
  };
  w.querySelector('[data-ok]').onclick = function () {
    closeSheet(w);
    const B = BANKS[st.bank], I = INV[st.prod], r = S.rates[st.prod] * (st.prod === 'cdb' ? B.cdb : 1);
    askAmount({ title: 'Aplicar em ' + prodName(st.bank, st.prod), sub: B.n + ' · ' + pctTxt(r) + ' ao mês', icon: 'trend', color: I.c,
      from: [st.bank].concat(BANK_IDS.filter(function (b) { return b !== st.bank; })).concat(['cash']), src: st.bank,
      hint: function (v, src) { return v ? 'Rende ~<b class="hv">' + short(v * r / 100) + '</b>/mês' + (src !== st.bank ? ' · sai de ' + srcName(src) + ' e vai pro ' + B.short : '') : ''; },
      okLabel: 'Aplicar e travar', secure: true,
      ok: function (v, w2, src) { const res2 = invest(st.bank, st.prod, v, src, { mode: st.mode, dest: st.dest || st.bank }); res(res2); if (res2.ok) { SFX.play('coin'); refreshAny(); } return res2.ok; } });
  };
  draw();
}

/* ---------- detalhe de uma aplicacao ---------- */
function openPos(id) {
  const p = posById(id); if (!p) return;
  const B = BANKS[p.bank], I = INV[p.prod], dc = daysToClose(), free = posFree(p), g = p.bal * posRate(p) / 100, ir = irOf(p.prod);
  const w = sheet({ title: prodName(p.bank, p.prod), sub: B.n + ' · ' + pctTxt(posRate(p)) + ' ao mês' + (I.vol ? ' · oscila ±' + I.vol + '%' : ' · nunca cai'), icon: 'trend', color: I.c, cls: 'tall', pause: true,
    body: '<div class="ev-amt hv">' + money(p.bal) + '</div>' +
      '<div class="stat-grid three"><div class="st glass"><small>Você aplicou</small><b class="hv">' + short(Math.min(p.base, p.bal)) + '</b></div><div class="st glass"><small>Lucro agora</small><b class="up hv">+' + short(posProfit(p)) + '</b></div><div class="st glass"><small>Rende/mês</small><b class="up hv">+' + short(g) + '</b></div></div>' +
      '<div class="stat-grid three"><div class="st glass"><small>Já rendeu</small><b class="up hv">+' + short(p.earned || 0) + '</b></div><div class="st glass"><small>Já sacou sozinho</small><b class="hv">' + short(p.paid || 0) + '</b></div><div class="st glass"><small>' + ic('lock') + 'Travado</small><b class="hv">' + short(p.lock || 0) + '</b></div></div>' +
      '<button class="set-row" data-x="auto">' + ic('repeat') + '<span>Rendimento automático<small>' + (p.mode === 'withdraw' ? 'Saca todo mês pra ' + srcName(p.dest || p.bank) : 'Reinveste sozinho (juros compostos)') + '</small></span>' + ic('chevR') + '</button>' +
      (p.out ? '<div class="info">' + ic('calendar') + 'Resgate de <b>' + short(p.out) + '</b> cai em ' + srcName(p.outTo || p.bank) + ' no fechamento (' + dc + ' dia' + (dc > 1 ? 's' : '') + ').</div>' : '') +
      '<p class="mute small">' + (ir ? 'IR de ' + Math.round(ir * 100) + '% só sobre o lucro, quando o dinheiro sai (resgate ou saque automático).' : 'Isento de IR.') + ' O que foi aplicado este mês fica travado até o fechamento.</p>',
    foot: (p.out ? '<button class="btn glass" data-x="cancel">Cancelar resgate</button>' : '<button class="btn glass" data-x="take"' + (free > 0 ? '' : ' disabled') + '>Resgatar</button>') + '<button class="btn primary" data-x="put">Aplicar mais</button>' });
  w.addEventListener('click', function (e) {
    const x = e.target.closest('[data-x]'); if (!x || x.disabled) return;
    const t = x.dataset.x; SFX.play('tap');
    if (t === 'auto') { closeSheet(w); return openAuto('pos', id); }
    if (t === 'cancel') { res(cancelRedeem(id)); closeSheet(w); return refreshAny(); }
    if (t === 'put') { closeSheet(w); return askAmount({ title: 'Aplicar mais', sub: prodName(p.bank, p.prod) + ' · ' + B.n, icon: 'trend', color: I.c, from: [p.bank].concat(BANK_IDS.filter(function (b) { return b !== p.bank; })).concat(['cash']), src: p.bank, okLabel: 'Aplicar e travar', secure: true,
      ok: function (v, w2, src) { const r = invest(p.bank, p.prod, v, src); res(r); if (r.ok) { SFX.play('coin'); refreshAny(); } return r.ok; } }); }
    if (t === 'take') {
      closeSheet(w);
      const st = { dest: p.bank };
      function row() { return '<div class="lbl">Cai em</div>' + destChips(st.dest, p.bank).replace(/data-dest=/g, 'data-rto='); }
      const w2 = askAmount({ title: 'Resgatar', sub: prodName(p.bank, p.prod) + ' · cai no fechamento do mês', icon: 'unlock', color: I.c, max: free, okLabel: 'Agendar resgate', extra: row(),
        hint: function (v) { if (!v || !ir) return ''; const sh = p.bal > 0 ? Math.max(0, (p.bal - Math.min(p.base, p.bal)) / p.bal) : 0; return 'IR estimado: ' + short(v * sh * ir) + ' (só sobre o lucro)'; },
        ok: function (v) { const r = redeem(id, v, st.dest); res(r); if (r.ok) refreshAny(); return r.ok; } });
      w2.body.addEventListener('click', function (e) { const d = e.target.closest('[data-rto]'); if (!d) return; st.dest = d.dataset.rto; SFX.play('tap'); w2.querySelector('#kp-extra').innerHTML = row(); });
    }
  });
}

/* ---------- caixinhas / cofrinhos / reservas ---------- */
const BOX_ICONS = ['coin', 'plane', 'car', 'home', 'heart', 'gift', 'shield', 'crown', 'gamepad', 'baby', 'paw', 'star'];
const BOX_COLORS = ['#8a3ffc', '#16c784', '#f5c400', '#ff7ab6', '#7cc4ff', '#ff8a3d', '#2fc3e0', '#ff6b6b'];
function newBox(bank) {
  const B = BANKS[bank], st = { icon: 'coin', color: B.c };
  const w = sheet({ title: 'Nova ' + B.box.toLowerCase().replace('cofrinho', 'meta'), sub: B.n + ' · rende ' + cdiPct(bank) + '% do CDI', icon: 'coin', color: B.c, cls: 'dlg', pause: true, body: '', foot: '<button class="btn primary" data-ok>Criar</button>' });
  function draw() {
    const n = w.querySelector('#bxn') ? w.querySelector('#bxn').value : '';
    w.setBody('<label class="field">' + ic('edit') + '<input id="bxn" maxlength="22" placeholder="Nome (ex.: Viagem pro Japão)" value="' + esc(n) + '"></label>' +
      '<button class="set-row" data-goal>' + ic('target') + '<span>Meta<small>' + (st.goal ? money(st.goal) : 'Opcional · toque pra definir') + '</small></span>' + ic('chevR') + '</button>' +
      '<div class="lbl">Ícone</div><div class="bx-pick">' + BOX_ICONS.map(function (i) { return '<button data-i="' + i + '" class="' + (st.icon === i ? 'on' : '') + '" style="--c:' + st.color + '">' + ic(i) + '</button>'; }).join('') + '</div>' +
      '<div class="lbl">Cor</div><div class="bx-pick col">' + BOX_COLORS.map(function (c) { return '<button data-c="' + c + '" class="' + (st.color === c ? 'on' : '') + '" style="--c:' + c + '"></button>'; }).join('') + '</div>');
  }
  w.body.onclick = function (e) {
    const i = e.target.closest('[data-i]'), c = e.target.closest('[data-c]'), g = e.target.closest('[data-goal]');
    if (i) st.icon = i.dataset.i; if (c) st.color = c.dataset.c;
    if (g) return askAmount({ title: 'Meta', sub: 'Quanto você quer juntar?', icon: 'target', color: st.color, presets: [100000, 1000000, 10000000, 100000000], value: st.goal, okLabel: 'Definir meta', ok: function (v) { st.goal = v; draw(); } });
    if (i || c) { SFX.play('tap'); draw(); }
  };
  w.querySelector('[data-ok]').onclick = function () {
    const name = w.querySelector('#bxn').value.trim() || B.box + ' ' + (S.boxes.filter(function (x) { return x.bank === bank; }).length + 1);
    const bx = boxCreate(bank, name, st.goal || 0, st.icon, st.color);
    closeSheet(w); SFX.play('success'); G.save(); refreshAny();
    setTimeout(function () { openBox(bx.id, true); }, 250);
  };
  draw();
}
function parseMoney(t) { const n = parseFloat(String(t || '').replace(/[^\d,]/g, '').replace(',', '.')); return isNaN(n) ? 0 : n; }
function openBox(id, justMade) {
  const b = S.boxes.find(function (x) { return x.id === id; }); if (!b) return;
  const B = BANKS[b.bank], dc = daysToClose(), free = boxFree(b), pct = b.goal ? Math.min(100, b.bal / b.goal * 100) : 0;
  const w = sheet({ title: esc(b.name), sub: B.n + ' · ' + cdiPct(b.bank) + '% do CDI', icon: b.icon, color: b.color, cls: 'dlg', pause: true,
    body: '<div class="ev-amt hv">' + money(b.bal) + '</div>' +
      (b.goal ? '<div class="bx-goal"><em class="bx-bar"><u style="width:' + pct.toFixed(1) + '%"></u></em><small>' + pct.toFixed(0) + '% da meta de ' + short(b.goal) + '</small></div>' : '') +
      '<div class="stat-grid three"><div class="st glass"><small>Já rendeu</small><b class="up">+' + short(b.earned || 0) + '</b></div><div class="st glass"><small>Rende/mês</small><b class="up">+' + short(b.bal * S.rates[b.bank] / 100) + '</b></div><div class="st glass"><small>' + ic('lock') + 'Travado</small><b>' + short(b.lock || 0) + '</b></div></div>' +
      '<button class="set-row" data-x="auto">' + ic('repeat') + '<span>Rendimento automático<small>' + (b.mode === 'withdraw' ? 'Saca todo mês pra ' + srcName(b.dest || b.bank) : 'Fica no ' + B.box.toLowerCase() + ' e rende junto') + '</small></span>' + ic('chevR') + '</button>' +
      (b.out ? '<div class="info">' + ic('calendar') + 'Resgate de <b>' + short(b.out) + '</b> cai no ' + B.n + ' no fechamento (' + dc + ' dia' + (dc > 1 ? 's' : '') + ').</div>' : '') +
      (justMade ? '<p class="mute small center">Pronto! Agora guarde um valor. Ele rende todo fim de mês e nunca cai.</p>' : '<p class="mute small center">Guardou, fica travado até o fim do mês. O resgate cai no fechamento, já com o rendimento.</p>'),
    foot: (b.out ? '<button class="btn glass" data-x="cancel">Cancelar resgate</button>' : b.bal > 0.5 ? '<button class="btn glass" data-x="take"' + (free > 0 ? '' : ' disabled') + '>Resgatar</button>' : '<button class="btn glass" data-x="del">Apagar</button>') + '<button class="btn primary" data-x="put">Guardar</button>' });
  w.addEventListener('click', function (e) {
    const x = e.target.closest('[data-x]'); if (!x || x.disabled) return;
    const t = x.dataset.x;
    if (t === 'auto') { closeSheet(w); return openAuto('box', id); }
    if (t === 'put') { closeSheet(w); askAmount({ title: 'Guardar em ' + esc(b.name), sub: B.n, icon: 'coin', color: b.color, from: [b.bank].concat(BANK_IDS.filter(function (k) { return k !== b.bank; })).concat(['cash']), src: b.bank, ok: function (v, w2, src) { const r = boxPut(id, v, src); res(r); if (r.ok) { SFX.play('coin'); refreshAny(); } return r.ok; } }); }
    if (t === 'take') { closeSheet(w); askAmount({ title: 'Resgatar de ' + esc(b.name), sub: 'Cai no fechamento do mês', icon: 'unlock', color: b.color, max: free, okLabel: 'Agendar resgate', ok: function (v) { const r = boxTake(id, v); res(r); if (r.ok) refreshAny(); return r.ok; } }); }
    if (t === 'cancel') { b.out = 0; G.save(); toast('Resgate cancelado. Continua rendendo.'); closeSheet(w); refreshAny(); }
    if (t === 'del') { const r = boxDelete(id); res(r); if (r.ok) { closeSheet(w); refreshAny(); } }
  });
}

/* ================= INVESTIMENTOS (todos os bancos) ================= */
function appInvest(b) {
  const tot = invested(), gy = invYieldGross(), ny = invYieldNet();
  const byBank = BANK_IDS.map(function (k) { return { k: k, v: invTotal(k) + boxesTotal(k) }; });
  const byProd = Object.keys(INV).map(function (k) { return { k: k, v: S.pos.filter(function (p) { return p.prod === k; }).reduce(function (s, p) { return s + p.bal; }, 0) }; }).filter(function (x) { return x.v > 0; });
  const bx = boxesTotal(); if (bx > 0) byProd.push({ k: 'box', v: bx });
  const auto = S.pos.filter(function (p) { return p.mode === 'withdraw'; }).length + S.boxes.filter(function (x) { return x.mode === 'withdraw'; }).length;
  const bar = function (L, col, name) { return tot > 0 ? '<div class="iv-bar">' + L.map(function (x) { return '<u style="width:' + (x.v / tot * 100).toFixed(2) + '%;background:' + col(x.k) + '"></u>'; }).join('') + '</div>' + '<div class="iv-leg">' + L.map(function (x) { return '<span><i style="background:' + col(x.k) + '"></i>' + name(x.k) + ' <b class="hv">' + short(x.v) + '</b> <em>' + (x.v / tot * 100).toFixed(0) + '%</em></span>'; }).join('') + '</div>' : ''; };
  b.className = 'ph-body iv-body';
  b.innerHTML = '<section class="iv-hero"><small>Total investido · todos os bancos</small><div class="bk-amt hv">' + money(tot) + '</div>' +
      '<div class="iv-kpis"><span><small>Rende/mês (bruto)</small><b class="up hv">+' + short(gy) + '</b></span><span><small>Líquido de IR</small><b class="up hv">+' + short(ny) + '</b></span><span><small>' + ic('lock') + 'Travado</small><b class="hv">' + short(invLocked()) + '</b></span></div>' +
      '<div class="iv-acts"><button class="btn primary sm" data-iv="new">' + ic('plus') + 'Nova aplicação</button><button class="btn glass sm" data-iv="sim">' + ic('chart') + 'Simular</button></div></section>' +
    '<section class="bk-sec"><div class="bk-t"><b>Por banco</b></div>' + (tot > 0 ? bar(byBank.filter(function (x) { return x.v > 0; }), function (k) { return BANKS[k].c; }, function (k) { return BANKS[k].short; }) : '') +
      BANK_IDS.map(function (k) { const B = BANKS[k], v = invTotal(k) + boxesTotal(k); return '<button class="iv-bank" data-app="' + k + '" style="--c:' + B.c + '"><i>' + ic(B.ic) + '</i><span><b>' + B.n + '</b><small>' + S.pos.filter(function (p) { return p.bank === k; }).length + ' aplicações · ' + S.boxes.filter(function (x) { return x.bank === k; }).length + ' ' + B.boxes.toLowerCase() + ' · rende +' + short(invYieldGross(k)) + '/mês</small></span><b class="hv">' + short(v) + '</b>' + ic('chevR') + '</button>'; }).join('') + '</section>' +
    (byProd.length ? '<section class="bk-sec"><div class="bk-t"><b>Por tipo</b></div>' + bar(byProd, function (k) { return k === 'box' ? '#ffc94d' : INV[k].c; }, function (k) { return k === 'box' ? 'Cofrinhos/caixinhas' : INV[k].n; }) + '</section>' : '') +
    '<section class="bk-sec"><div class="bk-t"><b>Suas aplicações</b><span class="mute small">' + (auto ? auto + ' com saque automático' : '') + '</span></div>' +
      (S.pos.length ? S.pos.slice().sort(function (x, y) { return y.bal - x.bal; }).map(function (p) { return posCard(p, true); }).join('') : '<p class="empty">Nenhuma aplicação ainda. Toque em "Nova aplicação".</p>') + '</section>' +
    (S.boxes.length ? '<section class="bk-sec"><div class="bk-t"><b>Cofrinhos, caixinhas e reservas</b></div>' + S.boxes.map(boxCard).join('') + '</section>' : '') +
    '<p class="bk-foot">' + ic('info') + 'Aplicou ou guardou: fica travado até o fechamento. Resgate e saque automático caem no fechamento do mês. IR só sobre o lucro.</p>';
  b.onclick = function (e) {
    const ps = e.target.closest('[data-pos]'), bx2 = e.target.closest('[data-box]'), ap = e.target.closest('[data-app]'), iv = e.target.closest('[data-iv]');
    if (ps) { SFX.play('tap'); return openPos(ps.dataset.pos); }
    if (bx2) { SFX.play('tap'); return openBox(bx2.dataset.box); }
    if (ap) { SFX.play('tap'); return phoneGo(ap.dataset.app); }
    if (iv) { SFX.play('tap'); return iv.dataset.iv === 'new' ? newInvest() : phoneGo('sim'); }
  };
}

/* ================= ASSINATURAS (Pix automatico) ================= */
function appSubs(b) {
  const mine = S.subs.filter(function (x) { return x.on; }), off = S.subs.filter(function (x) { return !x.on; });
  b.className = 'ph-body subs-body';
  b.innerHTML = '<section class="iv-hero subs-hero"><small>Assinaturas ativas</small><div class="bk-amt hv">−' + money(subsMonthly()) + '<small>/mês</small></div>' +
      '<div class="iv-kpis">' + BANK_IDS.map(function (k) { return '<span style="--c:' + BANKS[k].c + '"><small>' + BANKS[k].short + '</small><b class="hv">' + short(subsMonthly(k)) + '</b></span>'; }).join('') + '</div></section>' +
    (mine.length || off.length ? '<section class="bk-sec"><div class="bk-t"><b>Minhas assinaturas</b><span class="mute small">Pix automático no fechamento</span></div>' +
      mine.concat(off).map(function (x) { const X = SUBS[x.sid]; return '<button class="sub-row' + (x.on ? '' : ' off') + '" data-sub="' + x.id + '" style="--c:' + X.c + '"><i>' + ic(X.i) + '</i><span><b>' + X.n + '</b><small>' + (x.on ? 'Pix automático · ' + BANKS[x.bank].n : 'Pausada ou cancelada') + '</small></span><b class="hv">' + money(X.p) + '</b></button>'; }).join('') + '</section>' : '') +
    Object.keys(SUB_CATS).map(function (c) {
      return '<section class="bk-sec"><div class="bk-t"><b>' + SUB_CATS[c] + '</b></div>' + Object.keys(SUBS).filter(function (k) { return SUBS[k].cat === c; }).map(function (k) {
        const X = SUBS[k], has = S.subs.some(function (x) { return x.sid === k && x.on; });
        return '<button class="sub-row" data-sid="' + k + '" style="--c:' + X.c + '"><i>' + ic(X.i) + '</i><span><b>' + X.n + '</b><small>' + X.d + '</small></span><em class="' + (has ? 'has' : '') + '">' + (has ? ic('check') + 'Assinado' : money(X.p) + '/mês') + '</em></button>';
      }).join('') + '</section>';
    }).join('') +
    '<p class="bk-foot">Serviços fictícios, preços aproximados. A mensalidade sai sozinha do banco escolhido em todo fechamento do mês. Sem saldo, a assinatura é pausada.</p>';
  b.onclick = function (e) {
    const sd = e.target.closest('[data-sid]'), sb = e.target.closest('[data-sub]');
    if (sb) { SFX.play('tap'); return openSub(sb.dataset.sub); }
    if (!sd) return;
    SFX.play('tap');
    const has = S.subs.find(function (x) { return x.sid === sd.dataset.sid && x.on; });
    return has ? openSub(has.id) : subscribeFlow(sd.dataset.sid);
  };
}
function bankPick(cur, attr) { return '<div class="src-row">' + BANK_IDS.map(function (k) { return srcChip(k, k === cur, attr || 'bank'); }).join('') + '</div>'; }
function subscribeFlow(sid, subId) {
  const X = SUBS[sid], st = { bank: subId ? subOf(subId).bank : BANK_IDS.slice().sort(function (a, b) { return bankBal(b) - bankBal(a); })[0] };
  const w = sheet({ title: subId ? 'Trocar banco do Pix automático' : 'Assinar ' + X.n, sub: X.d, icon: X.i, color: X.c, cls: 'dlg', pause: true, body: '', foot: '<button class="btn primary" data-ok>' + (subId ? 'Salvar' : 'Assinar · ' + money(X.p) + '/mês') + '</button>' });
  function draw() {
    const ok = bankBal(st.bank) + 1e-6 >= X.p;
    w.setBody('<div class="ev-amt">' + money(X.p) + '<small>/mês</small></div>' +
      '<div class="lbl">Pix automático de qual banco?</div>' + bankPick(st.bank) +
      (subId ? '' : '<div class="info' + (ok ? '' : ' err') + '">' + ic(ok ? 'repeat' : 'alert') + (ok ? 'A 1ª mensalidade sai agora. Depois, todo fechamento de mês sai sozinho do ' + BANKS[st.bank].n + '.' : 'Saldo insuficiente no ' + BANKS[st.bank].n + ' para a 1ª mensalidade.') + '</div>'));
    w.querySelector('[data-ok]').disabled = !subId && !ok;
  }
  w.body.onclick = function (e) { const k = e.target.closest('[data-bank]'); if (k) { st.bank = k.dataset.bank; SFX.play('tap'); draw(); } };
  w.querySelector('[data-ok]').onclick = function () { const r = subId ? subSetBank(subId, st.bank) : subscribe(sid, st.bank); res(r); if (r.ok) { if (!subId) SFX.play('success'); closeSheet(w); refreshAny(); } };
  draw();
}
function openSub(id) {
  const x = subOf(id); if (!x) return;
  const X = SUBS[x.sid];
  const w = sheet({ title: X.n, sub: X.d, icon: X.i, color: X.c, cls: 'dlg', pause: true,
    body: '<div class="ev-amt">' + money(X.p) + '<small>/mês</small></div>' +
      '<div class="stat-grid two"><div class="st glass"><small>Pix automático</small><b>' + (x.on ? BANKS[x.bank].n : 'Pausado') + '</b></div><div class="st glass"><small>Já pagou</small><b>' + short(x.paid || 0) + '</b></div></div>' +
      '<p class="mute small center">Assinante desde o mês ' + (Math.floor(x.since / S.cfg.monthDays) + 1) + '. A mensalidade sai no fechamento de cada mês.</p>',
    foot: (x.on ? '<button class="btn glass danger-t" data-x="cancel">Cancelar</button><button class="btn primary" data-x="bank">Trocar banco</button>' : '<button class="btn primary" data-x="re">Reativar</button>') });
  w.querySelector('.sheet-foot').onclick = function (e) {
    const b = e.target.closest('[data-x]'); if (!b) return;
    const t = b.dataset.x; SFX.play('tap');
    if (t === 'cancel') confirmBox({ title: 'Cancelar ' + X.n + '?', text: 'O Pix automático para de sair do ' + BANKS[x.bank].n + '.', danger: true, okLabel: 'Cancelar assinatura', onOk: function () { res(subCancel(id)); closeSheet(w); refreshAny(); } });
    if (t === 'bank') { closeSheet(w); subscribeFlow(x.sid, id); }
    if (t === 're') { closeSheet(w); S.subs = S.subs.filter(function (y) { return y.id !== id; }); subscribeFlow(x.sid); }
  };
}

/* ================= EXTRATO DO MES ================= */
const STMT_CAT = {
  yield:  { n: 'Rendimentos', i: 'trend', c: '#6ee7a8' },
  income: { n: 'Lucro dos negócios', i: 'briefcase', c: '#ffc94d' },
  sell:   { n: 'Vendas', i: 'cash', c: '#7cc4ff' },
  deal:   { n: 'Negócios com amigos', i: 'briefcase', c: '#ff8a3d' },
  win:    { n: 'Prêmio da Mega', i: 'crown', c: '#ffc94d' },
  buy:    { n: 'Compras', i: 'cart', c: '#ff7ab6' },
  gift:   { n: 'Presentes e doações', i: 'gift', c: '#ff6b81' },
  pix:    { n: 'Pix enviados', i: 'pix', c: '#32bcad' },
  auto:   { n: 'Pix automáticos (mesadas)', i: 'repeat', c: '#2fc3e0' },
  sub:    { n: 'Assinaturas', i: 'repeat', c: '#a78bfa' },
  salary: { n: 'Salários', i: 'user', c: '#ffb020' },
  cost:   { n: 'IPVA, IPTU e manutenção', i: 'car', c: '#ff8f8f' },
  land:   { n: 'Terrenos e obras', i: 'map', c: '#6ee7a8' },
  tax:    { n: 'Imposto de renda', i: 'file', c: '#9aa3b5' },
  cart:   { n: 'Cartório e ITCMD', i: 'stamp', c: '#e0a526' },
  fine:   { n: 'Multas', i: 'alert', c: '#ff6b6b' },
  event:  { n: 'Golpes', i: 'alert', c: '#ff6b6b' },
  move:   { n: 'Entre suas contas', i: 'swap', c: '#9aa3b5', neutral: true },
  inv:    { n: 'Aplicações e resgates', i: 'trend', c: '#7cc4ff', neutral: true },
  bank:   { n: 'Banco', i: 'bank', c: '#9aa3b5', neutral: true },
  month:  { n: 'Fechamento', i: 'calendar', c: '#7cc4ff', neutral: true },
  people: { n: 'Pessoas', i: 'users', c: '#ff6b81', neutral: true },
  info:   { n: 'Info', i: 'info', c: '#9aa3b5', neutral: true },
};
function monthStats(m) {
  const L = S.log.filter(function (l) { return l.m === m; });
  const cats = {}; let inn = 0, out = 0;
  L.forEach(function (l) {
    const C = STMT_CAT[l.ty] || STMT_CAT.info;
    if (C.neutral || !l.a) return;
    cats[l.ty] = cats[l.ty] || { inn: 0, out: 0, n: 0 };
    cats[l.ty].n++;
    if (l.a > 0) { cats[l.ty].inn += l.a; inn += l.a; } else { cats[l.ty].out -= l.a; out -= l.a; }
  });
  return { L: L, cats: cats, inn: inn, out: out };
}
function appExtrato(b) {
  const cur = month();
  if (!PH.stmt) PH.stmt = { m: cur, f: null };
  const st = PH.stmt, ms = [];
  for (let m = cur; m >= Math.max(1, cur - 23); m--) ms.push(m);
  const M = monthStats(st.m);
  const pixT = (M.cats.pix ? M.cats.pix.out : 0) + (M.cats.auto ? M.cats.auto.out : 0);
  const keys = Object.keys(M.cats).sort(function (a, c) { return (M.cats[c].inn + M.cats[c].out) - (M.cats[a].inn + M.cats[a].out); });
  const big = Math.max.apply(null, [1].concat(keys.map(function (k) { return M.cats[k].inn + M.cats[k].out; })));
  const L = M.L.filter(function (l) { return !st.f || l.ty === st.f || (st.f === 'move' && (STMT_CAT[l.ty] || {}).neutral && l.ty !== 'month' && l.ty !== 'people'); });
  b.className = 'ph-body st-body';
  b.innerHTML = '<div class="chips scroll st-months">' + ms.map(function (m) { return '<button class="chip' + (m === st.m ? ' on' : '') + '" data-m="' + m + '">' + (m === cur ? 'Mês atual' : 'Mês ' + m) + '</button>'; }).join('') + '</div>' +
    '<section class="iv-hero st-hero"><small>' + (st.m === cur ? 'Mês ' + cur + ' (em andamento · dia ' + dayOfMonth() + ' de ' + S.cfg.monthDays + ')' : 'Mês ' + st.m + ' · fechado') + '</small>' +
      '<div class="st-io"><span><small>Entrou</small><b class="up hv">+' + short(M.inn) + '</b></span><span><small>Saiu</small><b class="down hv">−' + short(M.out) + '</b></span><span><small>Resultado</small><b class="' + (M.inn - M.out >= 0 ? 'up' : 'down') + ' hv">' + (M.inn - M.out >= 0 ? '+' : '−') + short(Math.abs(M.inn - M.out)) + '</b></span></div>' +
      '<div class="iv-kpis"><span><small>Rendeu</small><b class="up hv">' + short(M.cats.yield ? M.cats.yield.inn - M.cats.yield.out : 0) + '</b></span><span><small>Pix total</small><b class="hv">' + short(pixT) + '</b></span><span><small>Pix automático</small><b class="hv">' + short(M.cats.auto ? M.cats.auto.out : 0) + '</b></span><span><small>Assinaturas</small><b class="hv">' + short(M.cats.sub ? M.cats.sub.out : 0) + '</b></span></div></section>' +
    '<section class="bk-sec"><div class="bk-t"><b>Onde entrou e onde saiu</b>' + (st.f ? '<button class="bk-link" data-f="">Ver tudo</button>' : '') + '</div>' +
      (keys.length ? keys.map(function (k) {
        const C = STMT_CAT[k], c = M.cats[k], net = c.inn - c.out;
        return '<button class="st-cat' + (st.f === k ? ' on' : '') + '" data-f="' + k + '" style="--c:' + C.c + '"><i>' + ic(C.i) + '</i><span><b>' + C.n + '</b><small>' + c.n + ' lançamento' + (c.n > 1 ? 's' : '') + '</small><em><u style="width:' + ((c.inn + c.out) / big * 100).toFixed(1) + '%"></u></em></span><b class="hv ' + (net >= 0 ? 'up' : 'down') + '">' + (net >= 0 ? '+' : '−') + short(Math.abs(net)) + '</b></button>';
      }).join('') : '<p class="empty">Nada entrou nem saiu neste mês ainda.</p>') +
      '<button class="st-cat neutral' + (st.f === 'move' ? ' on' : '') + '" data-f="move" style="--c:#9aa3b5"><i>' + ic('swap') + '</i><span><b>Entre suas contas</b><small>Transferências, depósitos, saques, aplicações e resgates (não contam como gasto)</small></span>' + ic('chevR') + '</button></section>' +
    '<section class="bk-sec"><div class="bk-t"><b>' + (st.f ? (STMT_CAT[st.f] || {}).n : 'Todos os lançamentos') + '</b><span class="mute small">' + L.length + '</span></div>' +
      (L.length ? L.slice(0, 200).map(moveRow).join('') : '<p class="empty">Nenhum lançamento.</p>') + '</section>';
  b.onclick = function (e) {
    const m = e.target.closest('[data-m]'), f = e.target.closest('[data-f]');
    if (m) { st.m = +m.dataset.m; st.f = null; SFX.play('tap'); phoneGo('extrato'); }
    if (f) { st.f = f.dataset.f ? (st.f === f.dataset.f ? null : f.dataset.f) : null; SFX.play('tap'); phoneRefresh(); }
  };
}
function openStatement(m) { openPhone('extrato'); if (PH) { PH.stmt = { m: m || month(), f: null }; phoneGo('extrato'); } }

/* ================= AVISOS (central de notificacoes) ================= */
function appNotif(b) {
  const L = S.notes || [];
  b.innerHTML = (L.length ? '<div class="row between" style="margin:0 2px 10px"><span class="mute small">' + L.length + ' avisos</span><button class="link" data-n="clear">Limpar tudo</button></div>' +
    L.map(function (n, i) { return '<button class="nt' + (n.read ? '' : ' new') + '" data-i="' + i + '" style="--c:' + (NOTIF_CAT[n.cat] || NOTIF_CAT.geral).c + '"><i>' + ic((NOTIF_CAT[n.cat] || NOTIF_CAT.geral).i) + '</i><span><b>' + esc(n.t) + '</b><small>' + esc(n.m) + '</small><em>Mês ' + n.mo + ' · dia ' + n.d + (n.ref ? ' · toque pra ver o resumo' : '') + '</em></span></button>'; }).join('')
    : '<div class="empty-big">' + ic('bell') + '<b>Nenhum aviso</b><p class="mute">Fechamento do mês, rendimentos, obras e metas aparecem aqui.</p></div>');
  L.forEach(function (n) { n.read = true; });
  G.save(); drawHud();
  b.onclick = function (e) {
    if (e.target.closest('[data-n=clear]')) { S.notes = []; G.save(); return phoneRefresh(); }
    const it = e.target.closest('[data-i]'); if (!it) return;
    const n = L[+it.dataset.i];
    if (n && n.ref) { SFX.play('tap'); if (n.rep) { UI.forceMonth = true; showMonth(n.rep); UI.forceMonth = false; return; } PH.stmt = { m: n.ref, f: null }; phoneGo('extrato'); }
  };
}
