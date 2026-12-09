'use strict';
/* v1.7: eventos aleatorios variados (mercado, empresas, imoveis, fama, ofertas so pra voce, sorte e azar).
   Ninguem fica pedindo dinheiro: sao situacoes com escolhas e consequencias. */

function saleOff() { return S && S.sale && S.day < S.sale.until ? S.sale.off : 0; }
function fame() { return S ? (S.fame || 0) : 0; }
function addFame(v) { S.fame = Math.max(0, Math.min(100, (S.fame || 0) + v)); }
function myBizList() { return allBiz().filter(function (r) { return !r.owner; }); }
function myHomes() { return S.assets.filter(function (a) { return mine(a) && a.kind === 'imovel'; }); }
function evMoney(v) { return Math.max(1000, Math.round(v / 1000) * 1000); }

const EVK = {
  golpe: {
    w: function () { return 0.8; },
    make: function () { const fake = pick(['sua mãe', 'sua irmã', 'seu primo', 'seu pai', 'seu gerente do banco']), a = Math.round(rnd(3, 25)) * 1000; return { title: 'Número desconhecido', icon: 'chat', color: '#ff6b6b', text: '"Oi, aqui é ' + fake + ', troquei de número! Tô numa emergência, me faz um Pix de ' + short(a) + ' agora?"', amt: a, opts: ['Bloquear', 'Fazer o Pix'] }; },
    res: function (e, i) {
      if (i === 0) { log('Escapou de um golpe do Pix', 0, 'event'); return R(true, 'Boa! Era golpe. Nunca faça Pix sem confirmar por ligação.'); }
      if (!chargeAuto(e.amt)) return R(false, 'Sem saldo... ainda bem.');
      S.stats.scams += e.amt; log('Caiu no golpe do Pix', -e.amt, 'fine'); return R(false, 'Era golpe! Você perdeu ' + short(e.amt) + '.');
    } },
  mercado: {
    w: function () { return (S.pos || []).some(function (p) { return INV[p.prod] && INV[p.prod].vol; }) ? 1.2 : 0; },
    make: function () { const up = Math.random() < 0.55, pct = Math.round(rnd(8, 25)); return { title: up ? 'A bolsa disparou!' : 'A bolsa despencou!', icon: up ? 'trend' : 'alert', color: up ? '#6ee7a8' : '#ff6b6b', text: (up ? 'Notícia boa da economia: ações e cripto subiram ' : 'Crise lá fora: ações e cripto caíram ') + pct + '% hoje. O que você faz?', pct: up ? pct : -pct, opts: [up ? 'Vender e garantir o lucro' : 'Vender antes que caia mais', 'Segurar'] }; },
    res: function (e, i) {
      let tot = 0;
      (S.pos || []).forEach(function (p) { if (INV[p.prod] && INV[p.prod].vol) { const g = p.bal * e.pct / 100; p.bal = Math.max(0, p.bal + g); tot += g; } });
      log('Mercado: ações e cripto ' + (e.pct > 0 ? '+' : '') + e.pct + '%', tot, 'yield');
      if (i === 0) { (S.pos || []).forEach(function (p) { if (INV[p.prod] && INV[p.prod].vol && posFree(p) > 0) redeem(p.id, posFree(p), p.bank); }); return R(true, 'Resgate pedido: o dinheiro cai no fechamento do mês. Variação: ' + (tot >= 0 ? '+' : '') + short(tot) + '.'); }
      return R(true, 'Você segurou. Variação de hoje: ' + (tot >= 0 ? '+' : '') + short(tot) + '. Renda variável sobe e desce.');
    } },
  multa: {
    w: function () { return vehicles().length ? 0.9 : 0; },
    make: function () { const v = vehicles(), c = pick(v), a = pick([195, 293, 880, 1467, 2934]); return { title: 'Multa de trânsito', icon: 'car', color: '#ffb020', text: 'Seu ' + c.name + ' passou num radar acima da velocidade. Multa de ' + money(a) + '.', amt: a, opts: ['Pagar', 'Recorrer (pode anular ou dobrar)'] }; },
    res: function (e, i) {
      if (i === 1) { if (Math.random() < 0.5) return R(true, 'Recurso aceito! Multa anulada.'); e.amt *= 2; }
      chargeAuto(e.amt) || (S.conta -= e.amt); S.stats.fines += e.amt; log('Multa de trânsito', -e.amt, 'fine');
      return R(i === 0, i === 0 ? 'Multa paga.' : 'Recurso negado: pagou ' + money(e.amt) + '.');
    } },
  restituicao: {
    w: function () { return S.stats.taxes > 10000 ? 0.6 : 0; },
    make: function () { const a = evMoney(Math.max(2000, S.stats.taxes * rnd(0.01, 0.04))); return { title: 'Restituição do Imposto de Renda', icon: 'file', color: '#6ee7a8', text: 'A Receita liberou sua restituição! Cai direto na conta.', amt: a, opts: ['Receber'] }; },
    res: function (e) { S.conta += e.amt; log('Restituição do IR', e.amt, 'income'); return R(true, '+' + short(e.amt) + ' na conta!'); } },
  oferta: {
    w: function () { return 1.3; },
    make: function () {
      const nw = Math.max(1e6, netWorth()), kinds = ['carro', 'moto', 'barco', 'aero', 'luxo', 'imovel', 'hobby'];
      const list = Object.keys(ITEMS).map(function (k) { return ITEMS[k]; }).filter(function (it) { const p = price(it); return kinds.indexOf(it.kind) >= 0 && p > nw * 0.002 && p < nw * 0.08 && (it.lvl || 0) <= level(); });
      if (!list.length) return null;
      const it = pick(list), off = Math.round(rnd(15, 35));
      return { title: 'Oferta exclusiva pra você', icon: 'sparkle', color: '#ffc94d', it: it.id, off: off, text: 'Um vendedor VIP separou ' + (it.brand ? it.brand + ' ' : '') + it.name + ' com ' + off + '% de desconto. Só hoje!', amt: price(it) * (1 - off / 100), opts: ['Passar', 'Comprar com ' + off + '% off'] };
    },
    res: function (e, i) {
      if (i === 0) return R(true, 'Fica pra próxima.');
      const it = ITEMS[e.it], err = buyCheck(it, null); if (err) return R(false, err);
      if (!chargeAuto(e.amt)) return R(false, 'Saldo insuficiente.');
      const nm = it.brand ? it.brand + ' ' + it.name : it.name;
      S.assets.push({ id: uid(), item: it.id, name: nm, kind: it.kind, value: price(it), paid: e.amt, vagas: it.vagas || 0, owner: null, reg: null, day: S.day });
      S.stats.spent += e.amt; log('Comprou ' + nm + ' com ' + e.off + '% off', -e.amt, 'buy');
      return R(true, nm + ' é seu! Economizou ' + short(price(it) - e.amt) + '.');
    } },
  viral: {
    w: function () { return myBizList().length ? 1 : 0; },
    make: function () { const r = pick(myBizList()), d = bzDef(r); return { title: d.n + ' viralizou!', icon: 'sparkle', color: '#ff7ab6', key: bizKey(r), text: 'Um vídeo sobre ' + (r.c ? r.c.name || d.n : d.n) + ' bombou nas redes. Dá pra aproveitar com uma campanha de marketing.', amt: evMoney(Math.max(5000, d.inc * 0.3)), opts: ['Deixar rolar', 'Investir na campanha'] }; },
    res: function (e, i) {
      const r = bizRef(e.key); if (!r) return R(true, 'Ok.');
      const o = r.pb || r.b || r.c;
      if (i === 1) { if (!chargeAuto(e.amt)) return R(false, 'Saldo insuficiente.'); log('Campanha de marketing (viral)', -e.amt, 'cost'); o.boost = 2.0; addFame(3); return R(true, 'Campanha no ar: vendas dobram neste mês!'); }
      o.boost = 1.4; return R(true, 'As vendas vão subir 40% neste mês.');
    } },
  greve: {
    w: function () { return myBizList().some(function (r) { return (bzM(r.pb || r.b || r.c).sal || 1) === 0; }) ? 1.4 : myBizList().length ? 0.3 : 0; },
    make: function () {
      const l = myBizList(), r = l.find(function (x) { return (bzM(x.pb || x.b || x.c).sal || 1) === 0; }) || pick(l), d = bzDef(r);
      return { title: 'Funcionários ameaçam greve', icon: 'users', color: '#ff8a3d', key: bizKey(r), text: 'A equipe de ' + (r.c && r.c.name || d.n) + ' quer aumento. Se você negar, o negócio para metade do mês.', opts: ['Negar', 'Dar aumento'] };
    },
    res: function (e, i) {
      const r = bizRef(e.key); if (!r) return R(true, 'Ok.');
      const m = bzM(r.pb || r.b || r.c), o = r.pb || r.b || r.c;
      if (i === 1) { m.sal = Math.min(2, (m.sal == null ? 1 : m.sal) + 1); return R(true, 'Aumento dado. Equipe motivada: atende melhor.'); }
      o.boost = 0.5; return R(false, 'Greve! O lucro deste mês cai pela metade.');
    } },
  fiscal: {
    w: function () { return myBizList().length ? 0.7 : 0; },
    make: function () { const r = pick(myBizList()), d = bzDef(r), f = evMoney(Math.max(8000, d.inc * rnd(0.3, 0.8))); return { title: 'Fiscalização na empresa', icon: 'file', color: '#ffb020', key: bizKey(r), text: 'A fiscalização achou problemas em ' + (r.c && r.c.name || d.n) + '. Multa de ' + short(f) + ', ou você contrata um advogado por ' + short(f * 0.35) + ' (70% de chance de anular).', amt: f, opts: ['Pagar a multa', 'Contratar advogado'] }; },
    res: function (e, i) {
      if (i === 1) { const fee = e.amt * 0.35; chargeAuto(fee) || (S.conta -= fee); log('Advogado (fiscalização)', -fee, 'cost'); if (Math.random() < 0.7) return R(true, 'O advogado resolveu! Multa anulada.'); }
      chargeAuto(e.amt) || (S.conta -= e.amt); S.stats.fines += e.amt; log('Multa da fiscalização', -e.amt, 'fine');
      return R(false, 'Multa paga: ' + short(e.amt) + '.');
    } },
  tempestade: {
    w: function () { return myHomes().length ? 0.6 : 0; },
    make: function () { const a = pick(myHomes()), c = evMoney(a.value * rnd(0.01, 0.03)); return { title: 'Tempestade!', icon: 'alert', color: '#7cc4ff', aid: a.id, text: 'Uma tempestade destelhou parte de ' + a.name + '. Consertar custa ' + short(c) + '. Se deixar, o imóvel perde 6% do valor.', amt: c, opts: ['Deixar pra depois', 'Consertar já'] }; },
    res: function (e, i) {
      const a = S.assets.find(function (x) { return x.id === e.aid; }); if (!a) return R(true, 'Ok.');
      if (i === 1) { if (!chargeAuto(e.amt)) return R(false, 'Saldo insuficiente.'); log('Conserto de ' + a.name, -e.amt, 'cost'); return R(true, 'Consertado. O imóvel continua valendo o mesmo.'); }
      a.value *= 0.94; return R(false, a.name + ' perdeu 6% do valor.');
    } },
  heranca: {
    w: function () { return 0.25; },
    make: function () { const a = evMoney(rnd(50, 900) * 1000); return { title: 'Herança inesperada', icon: 'gift', color: '#6ee7a8', text: 'Um tio-avô de ' + pick(['Portugal', 'Minas', 'Goiás', 'Santa Catarina', 'Itália']) + ' que você nem conheceu deixou uma herança pra você. Desconta ' + S.cfg.itcmd + '% de ITCMD.', amt: a, opts: ['Receber'] }; },
    res: function (e) { const net = e.amt * (1 - S.cfg.itcmd / 100); S.conta += net; S.stats.taxes += e.amt - net; log('Herança (já com ITCMD)', net, 'income'); return R(true, '+' + short(net) + ' na conta.'); } },
  tv: {
    w: function () { return 0.6; },
    make: function () { return { title: 'Convite para a TV', icon: 'star', color: '#ff7ab6', text: 'Um programa de domingo quer contar sua história de ganhador do bilhão. Ficar famoso faz suas empresas venderem mais... e chama atenção.', opts: ['Recusar', 'Ir ao programa'] }; },
    res: function (e, i) { if (i === 0) return R(true, 'Discreto(a). Respeito.'); addFame(12); return R(true, 'Você virou assunto no país todo! Fama +12 (suas empresas vendem mais).'); } },
  festa_vip: {
    w: function () { return fame() > 10 ? 0.7 : 0.2; },
    make: function () { const c = evMoney(rnd(20, 120) * 1000); return { title: 'Festa dos famosos', icon: 'party', color: '#a78bfa', text: 'Você foi convidado(a) para uma festa com artistas e jogadores. Roupa, transporte e presentes custam ' + short(c) + '.', amt: c, opts: ['Ficar em casa', 'Ir à festa'] }; },
    res: function (e, i) { if (i === 0) return R(true, 'Noite tranquila.'); if (!chargeAuto(e.amt)) return R(false, 'Saldo insuficiente.'); S.stats.spent += e.amt; addFame(6); log('Festa dos famosos', -e.amt, 'buy'); S.memories.unshift({ id: uid(), item: null, name: 'Festa dos famosos', kind: 'exp', value: e.amt, to: null, day: S.day, m: month() }); return R(true, 'Noite inesquecível! Fama +6.'); } },
  vizinho: {
    w: function () { return S.lands.some(function (l) { return !l.owner; }) ? 0.5 : 0; },
    make: function () { const l = pick(S.lands.filter(function (x) { return !x.owner; })), k2 = rnd(1.2, 1.55), v = evMoney(landValue(l) * k2); return { title: 'Proposta pelo seu terreno', icon: 'map', color: '#6ee7a8', lid: l.id, text: 'Uma construtora quer seu terreno em ' + l.city + ' (com tudo que tem nele) e oferece ' + short(v) + ' — ' + Math.round((k2 - 1) * 100) + '% acima do valor.', amt: v, opts: ['Recusar', 'Vender'] }; },
    res: function (e, i) {
      if (i === 0) return R(true, 'Você recusou a proposta.');
      const l = S.lands.find(function (x) { return x.id === e.lid; }); if (!l) return R(false, 'O terreno não existe mais.');
      if (vehicles().length > garageCap() - l.builds.reduce(function (s, b) { return s + (b.ready ? BUILD[b.t].vagas || 0 : 0); }, 0)) return R(false, 'Seus veículos ficariam sem vaga.');
      S.lands.splice(S.lands.indexOf(l), 1); S.conta += e.amt; log('Vendeu terreno em ' + l.city + ' (proposta)', e.amt, 'sell'); return R(true, 'Vendido por ' + short(e.amt) + '!');
    } },
  compra_emp: {
    w: function () { return (S.corps || []).length ? 0.6 : 0; },
    make: function () { const c = pick(S.corps), r = { c: c }, k2 = rnd(1.2, 1.7), v = evMoney(corpValue(c) * k2); return { title: 'Querem comprar sua empresa', icon: 'briefcase', color: '#ffc94d', cid: c.id, text: 'Um grupo grande quer comprar ' + c.name + ' por ' + short(v) + ' (' + Math.round((k2 - 1) * 100) + '% acima do valor de mercado).', amt: v, opts: ['Recusar', 'Vender a empresa'] }; },
    res: function (e, i) { if (i === 0) return R(true, 'A empresa continua sua.'); return corpSell(e.cid, e.amt); } },
  leilao: {
    w: function () { return 0.6; },
    make: function () { return { title: 'Leilão especial hoje', icon: 'gavel', color: '#e0a526', text: 'A casa de leilões vai vender peças raras: carros clássicos, obras de arte e relógios. Quer dar uma olhada?', opts: ['Depois', 'Ir ao leilão'] }; },
    res: function (e, i) { if (i === 1) setTimeout(function () { openPhone('leilao'); }, 400); return R(true, i === 1 ? 'Abrindo o leilão...' : 'O leilão fica no celular, no app Leilão.'); } },
  blackfriday: {
    w: function () { return saleOff() ? 0 : 0.5; },
    make: function () { const off = pick([10, 15, 20, 25]); return { title: 'Black Friday!', icon: 'cart', color: '#ff7ab6', off: off, text: 'Tudo da loja com ' + off + '% de desconto até o fim deste mês.', opts: ['Ok', 'Ver a loja'] }; },
    res: function (e, i) { S.sale = { off: e.off / 100, until: (Math.floor(S.day / S.cfg.monthDays) + 1) * S.cfg.monthDays }; if (i === 1) setTimeout(function () { setView('shop'); }, 300); return R(true, 'Descontos de ' + e.off + '% valendo até o fim do mês!'); } },
  premio: {
    w: function () { return 0.4; },
    make: function () { const a = pick([5000, 10000, 25000, 50000, 100000]), why = pick(['o sorteio do cartão Roxo', 'a raspadinha da padaria', 'o bolão do escritório', 'o sorteio do shopping', 'um concurso de fotos']); return { title: 'Você ganhou!', icon: 'trophy', color: '#6ee7a8', text: 'Acredita? Você ganhou ' + why + '. Sorte não acaba.', amt: a, opts: ['Receber'] }; },
    res: function (e) { S.conta += e.amt; log('Prêmio de sorteio', e.amt, 'income'); return R(true, '+' + short(e.amt) + '!'); } },
  carro: {
    w: function () { return vehicles().length ? 0.6 : 0; },
    make: function () { const c = pick(vehicles()), a = evMoney(Math.max(1500, c.value * rnd(0.01, 0.04))); return { title: 'Problema no carro', icon: 'car', color: '#ff8a3d', aid: c.id, text: 'Seu ' + c.name + ' acendeu a luz do motor. A revisão sai ' + short(a) + '. Sem revisão, ele perde 8% do valor.', amt: a, opts: ['Ignorar', 'Fazer a revisão'] }; },
    res: function (e, i) {
      const a = S.assets.find(function (x) { return x.id === e.aid; }); if (!a) return R(true, 'Ok.');
      if (i === 1) { if (!chargeAuto(e.amt)) return R(false, 'Saldo insuficiente.'); log('Revisão de ' + a.name, -e.amt, 'cost'); return R(true, 'Revisado! Carro novinho.'); }
      a.value *= 0.92; return R(false, a.name + ' perdeu 8% do valor.');
    } },
  investidor: {
    w: function () { return (S.corps || []).some(function (c) { return !c.inv; }) ? 0.4 : 0; },
    make: function () { const c = pick(S.corps.filter(function (x) { return !x.inv; })), v = evMoney(corpValue(c) * 0.2 * rnd(1.1, 1.5)); return { title: 'Investidor quer entrar', icon: 'briefcase', color: '#7cc4ff', cid: c.id, text: 'Um fundo oferece ' + short(v) + ' por 20% de ' + c.name + '. Você recebe agora e passa a ficar com 80% do lucro.', amt: v, opts: ['Recusar', 'Aceitar o investidor'] }; },
    res: function (e, i) { if (i === 0) return R(true, 'Você continua com 100%.'); const c = corpById(e.cid); if (!c) return R(false, 'Ops.'); c.inv = 20; S.conta += e.amt; log('Vendeu 20% de ' + c.name + ' para um fundo', e.amt, 'income'); return R(true, '+' + short(e.amt) + ' na conta. O fundo fica com 20% do lucro.'); } },
  deal: {
    w: function () { return S.people.some(function (p) { return p.group !== 'familia'; }) ? 0.35 : 0; },
    make: function () { const fr = S.people.filter(function (x) { return x.group !== 'familia'; }); if (!fr.length) return null; const p = pick(fr), a = Math.round(rnd(1, 20)) * 25000; return { title: p.name + ' tem uma ideia de negócio', icon: 'briefcase', color: '#ffc94d', pid: p.id, text: p.name + ' quer abrir ' + pick(['uma hamburgueria', 'um app de delivery', 'uma marca de açaí', 'uma criação de tilápia']) + ' e propõe sociedade: você entra com ' + short(a) + '. Pode dar lucro... ou não.', amt: a, opts: ['Recusar', 'Virar sócio(a)'] }; },
    res: function (e, i) {
      const p = person(e.pid); if (!p) return R(true, 'Ok.');
      if (i === 0) return R(true, 'Você recusou a sociedade.');
      if (!chargeAuto(e.amt)) return R(false, 'Saldo insuficiente.');
      const roll = Math.random(), mult = roll < 0.4 ? rnd(1.5, 3) : roll < 0.75 ? rnd(0.3, 1) : 0;
      S.deals.push({ who: p.name, amt: e.amt, mult: mult, until: S.day + S.cfg.monthDays * Math.round(rnd(2, 4)) });
      log('Sociedade com ' + p.name, -e.amt, 'deal'); return R(true, 'Você virou sócio(a)! Resultado em alguns meses.');
    } },
};
function genEvent(force) {
  if (force && EVK[force]) { const e = EVK[force].make(); if (!e) return null; e.id = uid(); e.k = force; e.d = S.day; return e; }
  const ks = Object.keys(EVK).map(function (k) { return [k, EVK[k].w()]; }).filter(function (x) { return x[1] > 0; });
  const tot = ks.reduce(function (s, x) { return s + x[1]; }, 0);
  for (let tries = 0; tries < 4; tries++) {
    let r = Math.random() * tot, k = ks[0][0];
    for (let i = 0; i < ks.length; i++) { r -= ks[i][1]; if (r <= 0) { k = ks[i][0]; break; } }
    const e = EVK[k].make(); if (!e) continue;
    e.id = uid(); e.k = k; e.d = S.day;
    return e;
  }
  return null;
}
function resolveEvent(e, i) {
  S.events = S.events.filter(function (x) { return x.id !== e.id; });
  const K = EVK[e.k];
  if (!K) return R(true, 'Ok.');
  if (i === true) i = (e.opts || []).length - 1; if (i === false) i = 0;
  return K.res(e, i);
}
function showEvent(e) {
  if (!e || !S.events.find(function (x) { return x.id === e.id; })) return;
  if ($('.sheet-wrap.ev')) return;
  if (!e.opts) { S.events = S.events.filter(function (x) { return x.id !== e.id; }); return; }
  const w = sheet({ title: e.title, icon: e.icon, color: e.color || '#ffc94d', cls: 'dlg ev', pause: true, noclose: true,
    body: '<p class="txt big">' + esc(e.text) + '</p>' + (e.amt ? '<div class="ev-amt">' + money(e.amt) + '</div>' : ''),
    foot: e.opts.map(function (o, i) { return '<button class="btn ' + (i === e.opts.length - 1 ? 'primary' : 'glass') + '" data-i="' + i + '">' + o + '</button>'; }).join('') });
  w.querySelectorAll('[data-i]').forEach(function (b) {
    b.onclick = function () { closeSheet(w); const r = resolveEvent(e, +b.dataset.i); if (r) { toast(r.msg, r.ok ? 'ok' : 'err'); SFX.play(r.ok ? 'success' : 'err'); } refresh(); };
  });
}
