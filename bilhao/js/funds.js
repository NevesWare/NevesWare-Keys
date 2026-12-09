'use strict';
/* v1.7.1: quando falta saldo na conta escolhida, o jogo oferece juntar dinheiro de outras contas
   (pode marcar varias, inclusive o dinheiro na mao) ou resgatar dos investimentos (com aviso). */

const FUND_SRCS = ['roxo', 'verde', 'ipe', 'cash'];
function invAvail() { return (S.pos || []).reduce(function (t, p) { return t + posFree(p) * (1 - share(p.bal, p.base) * irOf(p.prod)); }, 0) + (S.boxes || []).reduce(function (t, x) { return t + boxFree(x) * (1 - share(x.bal, x.base) * irOf('box')); }, 0); }
function share(bal, base) { return bal > 0 ? Math.max(0, (bal - Math.min(base, bal)) / bal) : 0; }
/* saque imediato (fora do fechamento) do que nao esta travado, do mais liquido pro menos; deposita o liquido em `dest` */
function resgateTo(need, dest) {
  dest = srcOf(dest); let got = 0;
  function gross(left, bal, base, k, free) { const f = 1 - share(bal, base) * irOf(k); return Math.min(free, left / Math.max(0.01, f)); }
  (S.boxes || []).forEach(function (x) {
    const free = boxFree(x); if (got >= need - 0.5 || free <= 0) return;
    const net = boxPay(x, gross(need - got, x.bal, x.base, 'box', free));
    if (srcOf(x.bank) !== dest) { bankAdd(x.bank, -net); bankAdd(dest, net); }
    got += net;
  });
  ['poup', 'cdb', 'tesouro', 'acoes', 'cripto'].concat(Object.keys(INV)).forEach(function (k) {
    (S.pos || []).forEach(function (p) { const free = posFree(p); if (got >= need - 0.5 || p.prod !== k || free <= 0) return; got += posPay(p, gross(need - got, p.bal, p.base, k, free), dest); });
  });
  if (got > 0) log('Saque imediato dos investimentos: ' + short(got), 0, 'move');
  return got;
}
/* garante `need` em `src` e entao chama go(). o.title: o que esta sendo pago */
function ensureFunds(need, src, go, o) {
  o = o || {}; src = srcOf(src);
  if (bankBal(src) + 1e-6 >= need) return go();
  const others = FUND_SRCS.filter(function (k) { return k !== src && bankBal(k) > 0.5; }).sort(function (a, b) { return bankBal(b) - bankBal(a); });
  const st = { sel: [] };
  // ja marca automaticamente as contas necessarias (da mais cheia pra mais vazia)
  (function () { let need0 = need - bankBal(src); others.forEach(function (k) { if (need0 > 0.5) { st.sel.push(k); need0 -= bankBal(k); } }); })();
  const w = sheet({ title: 'Saldo insuficiente', sub: (o.title ? esc(o.title) + ' · ' : '') + 'custa ' + short(need), icon: 'wallet', color: '#ffb020', cls: 'dlg funds', pause: true, body: '', foot: '<button class="btn glass" data-x="no">Cancelar</button><button class="btn primary" data-x="pay"></button>' });
  function missing() { return Math.max(0, need - bankBal(src)); }
  function chosen() { return st.sel.reduce(function (s, k) { return s + Math.max(0, bankBal(k)); }, 0); }
  function dr() {
    const miss = missing(), got = chosen(), ok = got + 1e-6 >= miss, inv = invAvail(), left = Math.max(0, miss - got);
    w.setBody('<div class="fd-top"><div><small>Em ' + srcName(src) + '</small><b class="hv">' + short(bankBal(src)) + '</b></div><div><small>Falta</small><b class="down hv">' + short(miss) + '</b></div><div><small>Juntando</small><b class="' + (ok ? 'up' : '') + ' hv">' + short(Math.min(got, miss)) + '</b></div></div>' +
      '<div class="fd-bar"><u style="width:' + Math.min(100, (bankBal(src) + Math.min(got, miss)) / need * 100).toFixed(1) + '%"></u></div>' +
      (others.length ? '<div class="lbl">Completar com (pode marcar mais de uma)</div><div class="fd-list">' + others.map(function (k) {
        const on = st.sel.indexOf(k) >= 0, B = BANKS[k];
        return '<button class="fd-src' + (on ? ' on' : '') + '" data-k="' + k + '" style="--c:' + (B ? B.c : '#9aa3b5') + '"><i>' + ic(B ? B.ic : 'cash') + '</i><span>' + (B ? B.n : 'Dinheiro na mão') + '<small>Saldo ' + short(bankBal(k)) + '</small></span><em class="fd-ck">' + (on ? ic('check') : '') + '</em></button>';
      }).join('') + '</div>' : '<p class="mute small">Suas outras contas estão sem saldo.</p>') +
      (ok ? '<p class="mute small">' + ic('info') + 'O dinheiro das contas marcadas vai para ' + srcName(src) + ' e a compra sai de lá.</p>'
        : '<div class="kp-info err">' + ic('alert') + 'Ainda faltam ' + short(left) + '.</div>' +
          (inv > 0.5 ? '<button class="row-item btnish fd-inv" data-x="inv">' + ic('pie') + '<span>Sacar do investimento agora<small>' + short(inv) + ' disponível (sem o travado do mês) · saca ' + short(Math.min(left, inv)) + '</small></span>' + ic('chevR') + '</button>' : (invested() > 0.5 ? '<p class="mute small">Seus investimentos foram aplicados neste mês e estão travados até o fechamento.</p>' : '<p class="mute small">Também não há investimentos para sacar.</p>'))));
    const pb = w.querySelector('[data-x="pay"]');
    pb.disabled = !ok; pb.textContent = st.sel.length ? 'Juntar e pagar' : 'Pagar';
  }
  function moveSel() {
    let rest = missing();
    st.sel.forEach(function (k) { if (rest <= 0) return; const v = Math.min(Math.max(0, bankBal(k)), rest); if (v > 0) { bankAdd(k, -v); bankAdd(src, v); rest -= v; log('Juntou ' + short(v) + ' de ' + srcName(k) + ' para ' + srcName(src), 0, 'move'); } });
  }
  function done() { closeSheet(w); G.save(); drawHud(); go(); }
  w.body.onclick = function (e) {
    const k = e.target.closest('[data-k]'), x = e.target.closest('[data-x]');
    if (k) { const i = st.sel.indexOf(k.dataset.k); if (i >= 0) st.sel.splice(i, 1); else st.sel.push(k.dataset.k); SFX.play('tap'); return dr(); }
    if (x && x.dataset.x === 'inv') {
      const left = Math.max(0, missing() - chosen()), amt = Math.min(left, invAvail());
      confirmBox({ title: 'Sacar do investimento?', icon: 'alert', color: '#ffb020',
        text: 'Tem certeza que quer sacar <b>' + money(amt) + '</b> do seu investimento?<br><br>' + ic('alert') + ' Normalmente o resgate só cai no <b>próximo mês</b>. Aqui o saque é na hora: esse dinheiro <b>deixa de render</b> no próximo fechamento e você paga <b>IR sobre o lucro</b> do que sacar.<br><br>O que foi aplicado neste mês continua travado e não entra.' + (st.sel.length ? '<br><br>As contas marcadas também serão usadas.' : ''),
        okLabel: 'Sim, sacar e pagar', onOk: function () {
          moveSel();
          resgateTo(missing() + 1, src);
          if (bankBal(src) + 1e-6 < need) { toast('Mesmo resgatando, o dinheiro não deu.', 'err'); return dr(); }
          toast('Resgatado dos investimentos.', 'info'); done();
        } });
    }
  };
  w.foot.onclick = function (e) {
    const x = e.target.closest('[data-x]'); if (!x || x.disabled) return;
    if (x.dataset.x === 'no') return closeSheet(w);
    if (x.dataset.x === 'pay') { moveSel(); if (bankBal(src) + 1e-6 < need) return toast('Saldo insuficiente.', 'err'); done(); }
  };
  dr();
}
/* para pagamentos que saem do total dos bancos (chargeAuto), juntando tudo no Roxo se precisar */
function ensureBanks(need, go, o) {
  if (banksTotal() + 1e-6 >= need) return go();
  ensureFunds(need, 'roxo', go, o);
}
