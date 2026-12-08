'use strict';
/* Dois bancos (Roxo Bank e VerdePay): conta, transferencia entre eles, caixinhas/cofrinhos que rendem,
   investimentos. Regra: guardou/investiu no mes, fica travado; resgate cai no fechamento do mes. */

function hvToggle() { PREFS.hideVals = !PREFS.hideVals; savePrefs(); SFX.play('tap'); phoneRefresh(); }
function eyeBtn() { return '<button class="bk-ic" data-bk="eye" aria-label="Mostrar ou esconder valores">' + ic(PREFS.hideVals ? 'eyeoff' : 'eye') + '</button>'; }
function bkAct(id, label, icon) { return '<button class="bk-act" data-bk="' + id + '"><i>' + ic(icon) + '</i><span>' + label + '</span></button>'; }
function boxCard(b) {
  const pct = b.goal ? Math.min(100, b.bal / b.goal * 100) : 0;
  return '<button class="bx" data-box="' + b.id + '" style="--c:' + b.color + '"><i>' + ic(b.icon) + '</i><span><b>' + esc(b.name) + '</b>' +
    '<small>' + (b.lock ? ic('lock') + short(b.lock) + ' travado · ' : '') + (b.out ? ic('unlock') + short(b.out) + ' saindo · ' : '') + 'rendeu ' + short(b.earned || 0) + '</small>' +
    (b.goal ? '<em class="bx-bar"><u style="width:' + pct.toFixed(1) + '%"></u></em>' : '') + '</span><b class="hv">' + short(b.bal) + (b.goal ? '<small>de ' + short(b.goal) + '</small>' : '') + '</b></button>';
}
function lastMoves(bankWord) {
  const L = S.log.filter(function (l) { return l.ty === 'bank' || l.ty === 'pix' || l.ty === 'buy' || l.ty === 'gift' || l.ty === 'month'; }).slice(0, 5);
  return L.length ? L.map(function (l) { return '<div class="mv"><i class="' + (l.a >= 0 ? 'in' : 'out') + '">' + ic(l.a >= 0 ? 'plus' : 'minus') + '</i><span>' + esc(l.t) + '<small>Mês ' + l.m + '</small></span>' + (l.a ? '<b class="hv ' + (l.a >= 0 ? 'up' : '') + '">' + (l.a >= 0 ? '+' : '−') + short(Math.abs(l.a)) + '</b>' : '') + '</div>'; }).join('') : '<p class="empty">Sem movimentações ainda.</p>';
}

/* ================= ROXO BANK ================= */
function appRoxo(b) {
  const boxes = S.boxes.filter(function (x) { return x.bank === 'roxo'; });
  const ys = invYieldGross() ? (Object.keys(S.inv).reduce(function (s, k) { return s + S.inv[k] * S.rates[k] / 100; }, 0) + boxes.reduce(function (s, x) { return s + x.bal * S.rates.roxo / 100; }, 0)) : 0;
  const dc = daysToClose();
  b.className = 'ph-body bank-body bk roxo';
  b.innerHTML =
    '<header class="bk-head"><div class="bk-row"><button class="bk-av" data-bk="home" aria-label="Voltar">' + ic('chevL') + '</button><div class="bk-hi"><small>Roxo Bank</small><b>Olá, ' + esc(S.player.name.split(' ')[0]) + '</b></div>' + eyeBtn() + '<button class="bk-ic" data-bk="ext" aria-label="Extrato">' + ic('file') + '</button></div></header>' +
    '<section class="bk-sec bk-bal"><small>Saldo em conta</small><div class="bk-amt hv">' + money(S.conta) + '</div>' +
      '<div class="bk-yield">' + ic('trend') + 'Rende até <b class="hv">+' + short(ys) + '</b> no fechamento · faltam ' + dc + ' dia' + (dc > 1 ? 's' : '') + '</div></section>' +
    '<div class="bk-acts">' + bkAct('pix', 'Área Pix', 'pix') + bkAct('tr', 'Transferir', 'swap') + bkAct('box', 'Caixinhas', 'coin') + bkAct('inv', 'Investir', 'trend') + bkAct('dep', 'Depositar', 'plus') + bkAct('saq', 'Sacar', 'cash') + '</div>' +
    '<section class="bk-sec"><div class="bk-t"><b>Caixinhas</b><span class="hv">' + short(boxesTotal('roxo')) + '</span></div><p class="bk-sub">Rendem ' + cdiPct('roxo') + '% do CDI · nunca caem · IR só no resgate, sobre o lucro</p>' +
      (boxes.length ? boxes.map(boxCard).join('') : '') + '<button class="bk-new" data-bk="newbox">' + ic('plus') + 'Nova caixinha</button></section>' +
    '<section class="bk-sec"><div class="bk-t"><b>Investimentos</b><span class="hv">' + short(invTotal()) + '</span></div><p class="bk-sub">' + ic('lock') + 'Aplicou, fica travado até o fim do mês. O resgate cai no fechamento, já com o rendimento.</p>' +
      Object.keys(INV).map(function (k) {
        const I = INV[k], L = S.invLock[k] || 0, O = S.invOut[k] || 0, pr = invProfit(k);
        return '<button class="bk-inv" data-inv="' + k + '" style="--c:' + I.c + '"><i class="dot big"></i><span><b>' + I.n + '</b><small>' + String(S.rates[k]).replace('.', ',') + '% a.m.' + (I.vol ? ' · <em class="warn">oscila</em>' : ' · <em class="ok">nunca cai</em>') + (L ? ' · ' + ic('lock') + short(L) : '') + (O ? ' · ' + ic('unlock') + short(O) : '') + '</small></span><b class="hv">' + short(S.inv[k]) + (pr > 1 ? '<small class="up">+' + short(pr) + '</small>' : '') + '</b></button>';
      }).join('') + '</section>' +
    '<section class="bk-sec"><div class="bk-t"><b>Últimas movimentações</b><button class="bk-link" data-bk="ext">Ver tudo</button></div>' + lastMoves() + '</section>' +
    '<p class="bk-foot">Banco fictício do jogo. IR ' + (S.cfg.ir === false ? 'desligado' : S.cfg.irRate + '% só sobre o lucro, no resgate (poupança isenta)') + '. Você nunca perde dinheiro na renda fixa.</p>';
  b.onclick = function (e) { bankClick(e, 'roxo'); };
}

/* ================= VERDEPAY ================= */
function appVerde(b) {
  const boxes = S.boxes.filter(function (x) { return x.bank === 'verde'; });
  const y = boxes.reduce(function (s, x) { return s + x.bal * S.rates.verde / 100; }, 0);
  b.className = 'ph-body bank-body bk verde';
  b.innerHTML =
    '<header class="bk-head"><div class="bk-row"><button class="bk-av" data-bk="home" aria-label="Voltar">' + ic('chevL') + '</button><div class="bk-hi"><small>VerdePay</small><b>' + esc(S.player.name.split(' ')[0]) + '</b></div>' + eyeBtn() + '<button class="bk-ic" data-bk="ext" aria-label="Extrato">' + ic('file') + '</button></div>' +
      '<div class="vp-card"><small>Saldo VerdePay</small><div class="bk-amt hv">' + money(S.conta2) + '</div><span>Em cofrinhos: <b class="hv">' + short(boxesTotal('verde')) + '</b> · rende ' + cdiPct('verde') + '% do CDI</span></div></header>' +
    '<div class="bk-acts four">' + bkAct('pix', 'Pagar', 'pix') + bkAct('tr', 'Transferir', 'swap') + bkAct('box', 'Cofrinhos', 'coin') + bkAct('dep', 'Depositar', 'plus') + bkAct('saq', 'Sacar', 'cash') + bkAct('ext', 'Extrato', 'file') + bkAct('sim', 'Simular', 'chart') + bkAct('newbox', 'Novo cofrinho', 'sparkle') + '</div>' +
    '<section class="vp-promo">' + ic('trend') + '<div><b>Seu dinheiro rende ' + cdiPct('verde') + '% do CDI</b><small>Guarde num cofrinho e veja crescer todo mês. Previsto: <b class="hv">+' + short(y) + '</b>/mês</small></div></section>' +
    '<section class="bk-sec"><div class="bk-t"><b>Meus cofrinhos</b><span class="hv">' + short(boxesTotal('verde')) + '</span></div>' +
      (boxes.length ? boxes.map(boxCard).join('') : '<p class="empty">Crie um cofrinho pra uma meta: viagem, carro, reserva...</p>') + '<button class="bk-new" data-bk="newbox">' + ic('plus') + 'Novo cofrinho</button></section>' +
    '<section class="bk-sec"><div class="bk-t"><b>Atividade</b><button class="bk-link" data-bk="ext">Ver tudo</button></div>' + lastMoves() + '</section>' +
    '<p class="bk-foot">Carteira fictícia do jogo. Cofrinhos nunca caem; IR só sobre o lucro quando você resgata.</p>';
  b.onclick = function (e) { bankClick(e, 'verde'); };
}

function bankClick(e, bank) {
  const a = e.target.closest('[data-bk]'), bx = e.target.closest('[data-box]'), iv = e.target.closest('[data-inv]');
  if (bx) { SFX.play('tap'); return openBox(bx.dataset.box); }
  if (iv) { SFX.play('tap'); return invChoice(iv.dataset.inv); }
  if (!a) return;
  SFX.play('tap');
  const t = a.dataset.bk, B = BANKS[bank];
  if (t === 'home') return phoneGo('home');
  if (t === 'eye') return hvToggle();
  if (t === 'ext') return extrato(['bank', 'month', 'win', 'sell', 'deal', 'pix', 'buy', 'gift']);
  if (t === 'pix') return phoneGo('pix');
  if (t === 'sim') return phoneGo('sim');
  if (t === 'tr') return openTransfer(bank);
  if (t === 'inv') return pickInv(function (k) { invDialog(k, true); });
  if (t === 'newbox') return newBox(bank);
  if (t === 'box') { const L = S.boxes.filter(function (x) { return x.bank === bank; }); return L.length ? phoneRefreshScrollTo('.bx') : newBox(bank); }
  if (t === 'dep') return askAmount({ title: 'Depositar no ' + B.n, sub: 'Do dinheiro na mão', icon: 'plus', color: B.c, max: S.cash, ok: function (v) { const r = deposit(v, bank); res(r); if (r.ok) phoneRefresh(); return r.ok; } });
  if (t === 'saq') return askAmount({ title: 'Sacar do ' + B.n, sub: 'Vira dinheiro na mão', icon: 'cash', color: B.c, max: bankBal(bank), presets: [1000, 10000, 100000, 1000000], ok: function (v) { const r = withdraw(v, bank); res(r); if (r.ok) phoneRefresh(); return r.ok; } });
}
function phoneRefreshScrollTo(sel) { const el = PH && PH.querySelector(sel); if (el) el.scrollIntoView({ behavior: 'smooth', block: 'center' }); }

function openTransfer(from) {
  const st = { from: from || 'roxo' };
  function to() { return st.from === 'roxo' ? 'verde' : 'roxo'; }
  askAmount({ title: 'Transferir entre bancos', sub: 'Na hora, sem taxa', icon: 'swap', color: BANKS[st.from].c, max: bankBal(st.from), presets: ['25%', '50%', 'Tudo'],
    top: '<div class="tr-box"><div class="tr-b" style="--c:' + BANKS[st.from].c + '"><small>De</small><b>' + BANKS[st.from].n + '</b><span>' + short(bankBal(st.from)) + '</span></div><button class="tr-sw" data-swap>' + ic('swap') + '</button><div class="tr-b" style="--c:' + BANKS[to()].c + '"><small>Para</small><b>' + BANKS[to()].n + '</b><span>' + short(bankBal(to())) + '</span></div></div>',
    okLabel: 'Transferir', secure: true,
    ok: function (v) { const r = transferBank(st.from, to(), v); res(r); if (r.ok) { SFX.play('coin'); phoneRefresh(); } return r.ok; } });
  const w = $$('#layer .sheet-wrap').pop();
  const sw = w && w.querySelector('[data-swap]');
  if (sw) sw.onclick = function () { closeSheet(w); openTransfer(to()); };
}

const BOX_ICONS = ['coin', 'plane', 'car', 'home', 'heart', 'gift', 'shield', 'crown', 'gamepad', 'baby', 'paw', 'star'];
const BOX_COLORS = ['#8a3ffc', '#16c784', '#ffc94d', '#ff7ab6', '#7cc4ff', '#ff8a3d', '#2fc3e0', '#ff6b6b'];
function newBox(bank) {
  const B = BANKS[bank], st = { icon: 'coin', color: B.c };
  const w = sheet({ title: 'Novo ' + B.box.toLowerCase(), sub: B.n + ' · rende ' + cdiPct(bank) + '% do CDI', icon: 'coin', color: B.c, cls: 'dlg', pause: true, body: '', foot: '<button class="btn primary" data-ok>Criar</button>' });
  function draw() {
    const n = w.querySelector('#bxn') ? w.querySelector('#bxn').value : '', g = w.querySelector('#bxg') ? w.querySelector('#bxg').value : '';
    w.setBody('<label class="field">' + ic('edit') + '<input id="bxn" maxlength="22" placeholder="Nome (ex.: Viagem pro Japão)" value="' + esc(n) + '"></label>' +
      '<label class="field">' + ic('target') + '<input id="bxg" inputmode="numeric" placeholder="Meta em R$ (opcional)" value="' + esc(g) + '"></label>' +
      '<div class="lbl">Ícone</div><div class="bx-pick">' + BOX_ICONS.map(function (i) { return '<button data-i="' + i + '" class="' + (st.icon === i ? 'on' : '') + '" style="--c:' + st.color + '">' + ic(i) + '</button>'; }).join('') + '</div>' +
      '<div class="lbl">Cor</div><div class="bx-pick col">' + BOX_COLORS.map(function (c) { return '<button data-c="' + c + '" class="' + (st.color === c ? 'on' : '') + '" style="--c:' + c + '"></button>'; }).join('') + '</div>');
  }
  w.body.onclick = function (e) {
    const i = e.target.closest('[data-i]'), c = e.target.closest('[data-c]');
    if (i) st.icon = i.dataset.i; if (c) st.color = c.dataset.c;
    if (i || c) { SFX.play('tap'); draw(); }
  };
  w.querySelector('[data-ok]').onclick = function () {
    const name = w.querySelector('#bxn').value.trim() || B.box + ' ' + (S.boxes.filter(function (x) { return x.bank === bank; }).length + 1);
    const goal = parseMoney(w.querySelector('#bxg').value);
    const bx = boxCreate(bank, name, goal, st.icon, st.color);
    closeSheet(w); SFX.play('success'); G.save(); phoneRefresh();
    openBox(bx.id, true);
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
      (b.out ? '<div class="info">' + ic('calendar') + 'Resgate de <b>' + short(b.out) + '</b> cai no ' + B.n + ' no fechamento (' + dc + ' dia' + (dc > 1 ? 's' : '') + ').</div>' : '') +
      (justMade ? '<p class="mute small center">Pronto! Agora guarde um valor. Ele rende todo fim de mês e nunca cai.</p>' : '<p class="mute small center">Guardou, fica travado até o fim do mês. O resgate é agendado e cai no fechamento, já com o rendimento.</p>'),
    foot: (b.out ? '<button class="btn glass" data-x="cancel">Cancelar resgate</button>' : b.bal > 0.5 ? '<button class="btn glass" data-x="take"' + (free > 0 ? '' : ' disabled') + '>Resgatar</button>' : '<button class="btn glass" data-x="del">Apagar</button>') + '<button class="btn primary" data-x="put">Guardar</button>' });
  w.querySelector('.sheet-foot').onclick = function (e) {
    const x = e.target.closest('[data-x]'); if (!x || x.disabled) return;
    const t = x.dataset.x;
    if (t === 'put') { closeSheet(w); askAmount({ title: 'Guardar em ' + esc(b.name), sub: 'Sai do saldo do ' + B.n, icon: 'coin', color: b.color, max: bankBal(b.bank), ok: function (v) { const r = boxPut(id, v); res(r); if (r.ok) { SFX.play('coin'); phoneRefresh(); } return r.ok; } }); }
    if (t === 'take') { closeSheet(w); askAmount({ title: 'Resgatar de ' + esc(b.name), sub: 'Cai no fechamento do mês', icon: 'unlock', color: b.color, max: free, okLabel: 'Agendar resgate', ok: function (v) { const r = boxTake(id, v); res(r); if (r.ok) phoneRefresh(); return r.ok; } }); }
    if (t === 'cancel') { b.out = 0; G.save(); toast('Resgate cancelado. Continua rendendo.'); closeSheet(w); phoneRefresh(); }
    if (t === 'del') { const r = boxDelete(id); res(r); if (r.ok) { closeSheet(w); phoneRefresh(); } }
  };
}

/* ================= AVISOS (central de notificacoes) ================= */
function appNotif(b) {
  const L = S.notes || [];
  b.innerHTML = (L.length ? '<div class="row between" style="margin:0 2px 10px"><span class="mute small">' + L.length + ' avisos</span><button class="link" data-n="clear">Limpar tudo</button></div>' +
    L.map(function (n) { return '<div class="nt' + (n.read ? '' : ' new') + '" style="--c:' + (NOTIF_CAT[n.cat] || NOTIF_CAT.geral).c + '"><i>' + ic((NOTIF_CAT[n.cat] || NOTIF_CAT.geral).i) + '</i><span><b>' + esc(n.t) + '</b><small>' + esc(n.m) + '</small><em>Mês ' + n.mo + ' · dia ' + n.d + '</em></span></div>'; }).join('')
    : '<div class="empty-big">' + ic('bell') + '<b>Nenhum aviso</b><p class="mute">Fechamento do mês, rendimentos, obras e metas aparecem aqui.</p></div>');
  L.forEach(function (n) { n.read = true; });
  G.save(); drawHud();
  b.onclick = function (e) { if (e.target.closest('[data-n=clear]')) { S.notes = []; G.save(); phoneRefresh(); } };
}
