'use strict';
/* v1.6: empresas e fabrica como minigame, negocios para amigos e familia, e uma IA para cada pessoa.
   Tudo e simulacao: cada negocio vende produtos com preco e custo, paga funcionarios, contas fixas e imposto. */

/* ---------- o que cada construcao vende: [produto, preco, custo unitario, peso] ---------- */
const BIZ_GOODS = {
  lavajato:    { g: [['Lavagem simples', 50, 12, 6], ['Lavagem completa', 120, 30, 3], ['Polimento e cristalização', 350, 90, 1]], staff: [4, 2200], fx: 0.15, unit: 'serviços' },
  loja:        { g: [['Roupas', 120, 55, 5], ['Calçados', 220, 110, 2], ['Acessórios', 60, 22, 3]], staff: [3, 2500], fx: 0.2 },
  restaurante: { g: [['Prato executivo', 38, 15, 6], ['À la carte', 95, 38, 3], ['Bebidas', 14, 4, 6]], staff: [10, 2300], fx: 0.2 },
  academia:    { g: [['Mensalidades', 120, 10, 8], ['Personal trainer', 90, 30, 2], ['Suplementos', 150, 85, 1]], staff: [8, 2800], fx: 0.25 },
  mercado:     { g: [['Mercearia', 18, 13, 8], ['Hortifrúti', 9, 5.5, 5], ['Açougue', 45, 31, 3], ['Bebidas', 12, 8, 5]], staff: [25, 2400], fx: 0.2 },
  posto:       { g: [['Gasolina (litro)', 6.2, 5.6, 10], ['Diesel (litro)', 6.0, 5.5, 5], ['Conveniência', 25, 14, 3], ['Troca de óleo', 180, 90, 1]], staff: [12, 2500], fx: 0.2 },
  empresa:     { g: [['Consultoria (hora)', 400, 120, 4], ['Projetos de software', 25000, 9000, 1], ['Suporte mensal', 3000, 900, 2]], staff: [30, 7000], fx: 0.15 },
  predio:      { g: [['Aluguel de apartamentos', 3500, 400, 6], ['Salas comerciais', 5000, 600, 2], ['Vagas de garagem', 300, 20, 3]], staff: [4, 3000], fx: 0.25 },
  hotel:       { g: [['Diárias', 650, 160, 8], ['Restaurante do hotel', 120, 45, 4], ['Eventos', 12000, 5000, 1]], staff: [80, 3200], fx: 0.2 },
  logistica:   { g: [['Armazenagem (m²)', 45, 12, 6], ['Entregas', 35, 20, 6], ['Cross-docking', 900, 400, 1]], staff: [60, 3000], fx: 0.2 },
  usina:       { g: [['Energia vendida (MWh)', 380, 40, 1]], staff: [3, 6000], fx: 0.1 },
};
/* produtos da fabrica (mk = tamanho do mercado em linhas de producao) */
const FAB = {
  roupas:  { n: 'Confecção de roupas', ic: 'shirt', c: '#ff9ec7', mk: 1.2, g: [['Camisetas', 39, 14, 6], ['Calças jeans', 120, 48, 3], ['Moletons', 140, 55, 2]] },
  moveis:  { n: 'Móveis', ic: 'home', c: '#c79a6b', mk: 1.1, g: [['Cadeiras', 280, 120, 3], ['Mesas', 900, 420, 1], ['Guarda-roupas', 1600, 780, 1]] },
  choco:   { n: 'Chocolates', ic: 'gift', c: '#a8673d', mk: 1.25, season: { 4: 1.8, 12: 1.3 }, g: [['Barras', 9, 3.2, 10], ['Caixas de bombom', 32, 12, 4], ['Ovos de Páscoa', 60, 22, 2]] },
  bebidas: { n: 'Bebidas', ic: 'sparkle', c: '#ff6b6b', mk: 1.35, season: { 1: 1.3, 12: 1.3 }, g: [['Refrigerante 2L', 7.5, 3.1, 10], ['Água 500ml', 2.5, 0.7, 10], ['Energético', 9, 3.5, 4]] },
  eletro:  { n: 'Eletrônicos', ic: 'gamepad', c: '#7cc4ff', mk: 1.15, season: { 11: 1.6, 12: 1.4 }, g: [['Fones de ouvido', 180, 70, 3], ['Caixas de som', 400, 170, 2], ['Carregadores', 70, 22, 4]] },
  pecas:   { n: 'Autopeças', ic: 'car', c: '#9aa3b5', mk: 1.2, g: [['Pastilhas de freio', 120, 45, 4], ['Filtros', 45, 15, 5], ['Amortecedores', 380, 170, 2]] },
  cosm:    { n: 'Cosméticos', ic: 'heart', c: '#e58bff', mk: 1.25, season: { 5: 1.4, 12: 1.3 }, g: [['Shampoo', 25, 7, 6], ['Perfumes', 160, 40, 2], ['Cremes', 45, 14, 4]] },
  brinq:   { n: 'Brinquedos', ic: 'gamepad', c: '#ffd76b', mk: 1.15, season: { 10: 1.5, 12: 2.0 }, g: [['Carrinhos', 40, 15, 5], ['Bonecas', 90, 35, 3], ['Jogos de tabuleiro', 120, 48, 2]] },
};
const FAB_STAFF = [120, 2600], FAB_FX = 0.2;

/* negocios que voce pode abrir para alguem (amigo ou familia) */
const PBIZ = {
  foodtruck:  { n: 'Food truck', ic: 'car', c: '#ff8f6b', cost: 120*k, inc: 6*k, staff: [2, 2000], fx: 0.15, g: [['Lanches', 28, 10, 8], ['Bebidas', 8, 3, 6]] },
  acai:       { n: 'Açaiteria', ic: 'heart', c: '#a78bfa', cost: 180*k, inc: 8*k, staff: [3, 1900], fx: 0.18, g: [['Açaí 500ml', 22, 8, 8], ['Sorvetes', 12, 4, 4]] },
  barbearia:  { n: 'Barbearia', ic: 'user', c: '#7cc4ff', cost: 150*k, inc: 7*k, staff: [3, 2200], fx: 0.2, g: [['Cortes', 50, 5, 8], ['Barba', 35, 4, 4], ['Produtos', 60, 30, 1]] },
  salao:      { n: 'Salão de beleza', ic: 'sparkle', c: '#ff7ab6', cost: 250*k, inc: 11*k, staff: [5, 2300], fx: 0.2, g: [['Cabelo', 120, 20, 5], ['Unhas', 60, 12, 6], ['Estética', 180, 40, 2]] },
  lanchonete: { n: 'Lanchonete', ic: 'store', c: '#ffb36b', cost: 300*k, inc: 13*k, staff: [5, 2100], fx: 0.2, g: [['Salgados', 8, 3, 10], ['Lanches', 25, 10, 6], ['Sucos', 10, 3, 6]] },
  petshop:    { n: 'Pet shop', ic: 'paw', c: '#6ee7a8', cost: 400*k, inc: 18*k, staff: [6, 2600], fx: 0.2, g: [['Banho e tosa', 90, 20, 5], ['Ração', 180, 120, 4], ['Veterinário', 200, 60, 2]] },
  roupas:     { n: 'Loja de roupas', ic: 'shirt', c: '#ff9ec7', cost: 500*k, inc: 20*k, staff: [4, 2400], fx: 0.25, g: [['Roupas', 120, 55, 5], ['Calçados', 220, 110, 2], ['Acessórios', 60, 22, 3]] },
  padaria:    { n: 'Padaria', ic: 'store', c: '#e8c07a', cost: 600*k, inc: 25*k, staff: [10, 2200], fx: 0.2, g: [['Pães', 1, 0.35, 30], ['Doces e bolos', 45, 18, 3], ['Café', 8, 2, 8]] },
  oficina:    { n: 'Oficina mecânica', ic: 'car', c: '#9aa3b5', cost: 700*k, inc: 30*k, staff: [7, 2800], fx: 0.2, g: [['Mão de obra', 150, 30, 6], ['Peças', 400, 280, 3], ['Revisões', 600, 250, 2]] },
  mercadinho: { n: 'Mercadinho', ic: 'cart', c: '#ffd76b', cost: 1.2*M, inc: 45*k, staff: [10, 2300], fx: 0.2, g: [['Mercearia', 18, 13, 8], ['Hortifrúti', 9, 5.5, 5], ['Bebidas', 12, 8, 5]] },
  farmacia:   { n: 'Farmácia', ic: 'heart', c: '#5ee0c0', cost: 1.5*M, inc: 55*k, staff: [10, 2600], fx: 0.2, g: [['Remédios', 45, 30, 10], ['Higiene e beleza', 30, 17, 6], ['Manipulados', 90, 30, 2]] },
  academia:   { n: 'Academia', ic: 'dumbbell', c: '#a6f0c6', cost: 2*M, inc: 70*k, staff: [9, 2800], fx: 0.25, g: [['Mensalidades', 120, 10, 8], ['Personal trainer', 90, 30, 2], ['Suplementos', 150, 85, 1]] },
  restaurante:{ n: 'Restaurante', ic: 'store', c: '#ffb36b', cost: 2.5*M, inc: 90*k, staff: [18, 2400], fx: 0.2, g: [['Prato executivo', 38, 15, 6], ['À la carte', 95, 38, 3], ['Bebidas', 14, 4, 6]] },
  franquia:   { n: 'Franquia de fast-food', ic: 'store', c: '#ff6b6b', cost: 3.5*M, inc: 120*k, staff: [25, 2100], fx: 0.25, g: [['Combos', 42, 16, 8], ['Sobremesas', 15, 5, 4], ['Delivery', 50, 22, 4]] },
  pousada:    { n: 'Pousada na praia', ic: 'hotel', c: '#5ec8ff', cost: 4*M, inc: 140*k, staff: [12, 2500], fx: 0.2, g: [['Diárias', 480, 110, 6], ['Passeios', 150, 70, 2], ['Restaurante', 90, 35, 3]] },
  clinica:    { n: 'Clínica médica', ic: 'heart', c: '#7cc4ff', cost: 5*M, inc: 180*k, staff: [20, 5500], fx: 0.2, g: [['Consultas', 350, 90, 6], ['Exames', 220, 90, 5], ['Procedimentos', 1800, 700, 1]] },
  carros:     { n: 'Loja de carros', ic: 'car', c: '#c7ccd9', cost: 6*M, inc: 220*k, staff: [15, 4000], fx: 0.2, g: [['Seminovos', 85000, 74000, 1], ['Financiamentos', 3000, 300, 1], ['Garantias', 2500, 800, 1]] },
};

/* opcoes de gestao */
const BZ_PRICE = [{ n: 'Barato', m: 0.85 }, { n: 'Normal', m: 1 }, { n: 'Caro', m: 1.15 }, { n: 'Premium', m: 1.35 }];
const BZ_STAFF = [{ n: 'Enxuta', cap: 0.85, cost: 0.7, sv: 0.92 }, { n: 'Normal', cap: 1, cost: 1, sv: 1 }, { n: 'Reforçada', cap: 1.3, cost: 1.35, sv: 1.05 }];
const BZ_MKT = [{ n: 'Nenhum', d: 1, c: 0 }, { n: 'Local', d: 1.12, c: 0.04 }, { n: 'Regional', d: 1.28, c: 0.1 }, { n: 'Nacional', d: 1.5, c: 0.2 }];
const BZ_TAX = 0.08;

/* ---------- modelo economico ---------- */
/* def: { inc, g:[[n,p,c,w]], staff:[n,sal], fx, mk?, season?, fab? } */
function bzDef(ref) {
  if (ref.c) { const T = CORPS[ref.c.t]; if (!T) return null; const cm = corpCityMul(ref.c.t, ref.c.ci); return { n: T.n, ic: T.ic, c: T.c, inc: T.inc, g: T.g, staff: T.staff, fx: T.fx, cost: T.cost * cm.cost, dm: cm.dem, risk: T.risk || 0, corp: true }; }
  if (ref.pb) { const P = PBIZ[ref.pb.t]; return { n: P.n, ic: P.ic, c: P.c, inc: P.inc, g: P.g, staff: P.staff, fx: P.fx, cost: P.cost }; }
  const b = ref.b, B = BUILD[b.t];
  if (b.t === 'fabrica') { const F = FAB[(b.m && b.m.prod) || 'roupas']; return { n: B.n + ' · ' + F.n, ic: F.ic, c: F.c, inc: B.inc, g: F.g, staff: FAB_STAFF, fx: FAB_FX, mk: F.mk, season: F.season, fab: true, cost: B.cost }; }
  const G0 = BIZ_GOODS[b.t]; if (!G0) return null;
  return { n: B.n, ic: B.icon, c: B.c, inc: B.inc, g: G0.g, staff: G0.staff, fx: G0.fx, cost: B.cost };
}
function bzM(o) { o.m = o.m || {}; const m = o.m; if (m.pr == null) m.pr = 1; if (m.st == null) m.st = 1; if (m.mk == null) m.mk = 0; if (!m.lv) m.lv = 1; if (!m.ln) m.ln = 1; if (m.au == null) m.au = 0; if (m.qu == null) m.qu = 1; if (m.sal == null) m.sal = 1; return m; }
function bzCalc(def, m, opt) {
  opt = opt || {};
  const tax = BZ_TAX, F = def.staff[0] * def.staff[1] + def.fx * def.inc;
  const gm = def.g.reduce(function (s, g) { return s + g[3] * (g[1] * (1 - tax) - g[2]); }, 0);
  const kq = (def.inc + F) / Math.max(1, gm);
  const P = BZ_PRICE[m.pr], ST = BZ_STAFF[m.st], MK = BZ_MKT[m.mk], QU = BZ_QU[m.qu == null ? 1 : m.qu], SA = BZ_SAL[m.sal == null ? 1 : m.sal];
  const extra = QU.d * SA.sv * (m.mgr ? 1.03 : 1) * (1 + fame() / 400) * (def.dm || 1) * (opt.boost || 1);
  const mon = ((opt.month != null ? opt.month : month()) - 1) % 12 + 1;
  const season = def.season && def.season[mon] || 1;
  let cap, dem, staffMul, fixMul;
  if (def.fab) {
    cap = m.ln * ST.cap * (1 + 0.08 * m.au);
    dem = def.mk * Math.pow(1 / P.m, 3 * QU.el) * MK.d * season * ST.sv * extra;
    staffMul = (1 + 0.6 * (m.ln - 1)) * ST.cost * (1 - 0.18 * m.au); fixMul = 1 + 0.35 * (m.ln - 1);
  } else {
    const lv = 1 + 0.7 * (m.lv - 1);
    cap = 1.15 * lv * ST.cap;
    dem = lv * Math.pow(1 / P.m, 1.8 * QU.el) * MK.d * season * ST.sv * extra;
    staffMul = ST.cost * (1 + 0.6 * (m.lv - 1)); fixMul = 1 + 0.5 * (m.lv - 1);
  }
  if (opt.luck) dem *= opt.luck;
  const sold = Math.max(0, Math.min(dem, cap));
  const baseRev = def.g.reduce(function (s, g) { return s + g[3] * kq * g[1]; }, 0);
  const uc = (def.fab ? 1 - 0.03 * m.au : 1) * QU.c;
  const items = def.g.map(function (g) {
    const q = g[3] * kq * sold, rev = q * g[1] * P.m, cogs = q * g[2] * uc;
    return { n: g[0], q: q, p: g[1] * P.m, c: g[2] * uc, rev: rev, cogs: cogs, prof: rev * (1 - tax) - cogs };
  });
  const rev = items.reduce(function (s, x) { return s + x.rev; }, 0), cogs = items.reduce(function (s, x) { return s + x.cogs; }, 0);
  const staffN = Math.max(1, Math.round(def.staff[0] * (def.fab ? (1 + 0.6 * (m.ln - 1)) * (1 - 0.18 * m.au) : (1 + 0.6 * (m.lv - 1))) * (m.st === 0 ? 0.75 : m.st === 2 ? 1.3 : 1)));
  const staff = def.staff[0] * def.staff[1] * staffMul * SA.c, fixed = def.fx * def.inc * fixMul, mkt = MK.c * baseRev, taxes = rev * tax;
  const mgr = m.mgr ? 15000 + 0.03 * def.inc * (1 + 0.4 * (m.lv - 1)) : 0;
  return { items: items, rev: rev, cogs: cogs, staff: staff, staffN: staffN, sal: def.staff[1] * SA.c, fixed: fixed, mkt: mkt, tax: taxes, mgr: mgr, profit: rev - cogs - staff - fixed - mkt - taxes - mgr,
    util: cap > 0 ? sold / cap : 0, demand: dem, cap: cap, season: season, lost: Math.max(0, dem - cap) };
}
function bzObj(ref) { return ref.pb || ref.b || ref.c; }
function bzExpect(ref) { const d = bzDef(ref); if (!d) return 0; return bzCalc(d, bzM(bzObj(ref)), {}).profit; }
/* custos de melhorias */
function bzUpCost(ref, what) {
  const d = bzDef(ref), m = bzM(bzObj(ref));
  if (what === 'lv') return d.cost * 0.5 * m.lv;
  if (what === 'ln') return d.cost * 0.35 * m.ln;
  if (what === 'au') return 6 * M * (m.au + 1);
  if (what === 'prod') return 1.5 * M;
  return 0;
}
function bzMax(what, ref) { return what === 'lv' ? (ref && ref.c ? 8 : 5) : what === 'ln' ? 6 : what === 'au' ? 3 : 0; }
/* quem paga as melhorias: negocio de terreno seu = voce; negocio da pessoa = voce tambem (presente) */
function bzUpgrade(ref, what, val) {
  const m = bzM(bzObj(ref));
  if (what === 'prod') {
    if (m.prod === val) return R(false, 'Já produz isso.');
    const c = bzUpCost(ref, 'prod');
    if (!chargeAuto(c)) return R(false, 'Saldo insuficiente (' + short(c) + ').');
    m.prod = val; log('Fábrica mudou para ' + FAB[val].n, -c, 'land');
    return R(true, 'Fábrica agora produz ' + FAB[val].n + '.');
  }
  if (m[what] >= bzMax(what, ref)) return R(false, 'Já está no máximo.');
  const c = bzUpCost(ref, what);
  if (!chargeAuto(c)) return R(false, 'Saldo insuficiente (' + short(c) + ').');
  m[what]++;
  const nm = what === 'lv' ? 'Ampliou ' : what === 'ln' ? 'Nova linha de produção · ' : 'Automação · ';
  log(nm + (ref.c ? ref.c.name : bzDef(ref).n) + (ref.pb ? ' (' + pname(ref.p.id) + ')' : ''), -c, ref.pb ? 'gift' : 'land');
  if (ref.c) ref.c.invested = (ref.c.invested || 0) + c;
  if (ref.pb) { ref.pb.inv = (ref.pb.inv || 0) + c; ref.p.received += c; S.stats.given += c; }
  return R(true, what === 'lv' ? (ref.c ? ref.c.name + ' agora é: ' + CORP_SIZE[m.lv - 1] + '!' : 'Negócio ampliado para o nível ' + m.lv + '!') : what === 'ln' ? 'Agora são ' + m.ln + ' linhas de produção!' : 'Automação nível ' + m.au + '!');
}
function bzSet(ref, k, v) { bzM(bzObj(ref))[k] = v; }
function bzHist(o, v) { o.hist = o.hist || []; o.hist.push(Math.round(v)); if (o.hist.length > 24) o.hist.shift(); o.last = v; o.earned = (o.earned || 0) + v; }
/* lista de todos os negocios (terrenos seus, terrenos doados e negocios das pessoas) */
function allBiz() {
  const out = [];
  S.lands.forEach(function (l) { l.builds.forEach(function (b) { if (b.ready && BUILD[b.t].inc) out.push({ l: l, b: b, owner: l.owner || null }); }); });
  (S.corps || []).forEach(function (c) { out.push({ c: c, owner: null }); });
  S.people.forEach(function (p) { (p.biz || []).forEach(function (pb) { out.push({ p: p, pb: pb, owner: p.id }); }); });
  return out;
}
function bizRef(key) {
  const s = key.split(':');
  if (s[0] === 'C') { const c = corpById(s[1]); return c ? { c: c, owner: null } : null; }
  if (s[0] === 'L') { const l = S.lands.find(function (x) { return x.id === s[1]; }); const b = l && l.builds.find(function (x) { return x.id === s[2]; }); return b ? { l: l, b: b, owner: l.owner || null } : null; }
  const p = person(s[1]), pb = p && (p.biz || []).find(function (x) { return x.id === s[2]; });
  return pb ? { p: p, pb: pb, owner: p.id } : null;
}
function bizKey(r) { return r.c ? 'C:' + r.c.id : r.pb ? 'P:' + r.p.id + ':' + r.pb.id : 'L:' + r.l.id + ':' + r.b.id; }

/* ---------- fechamento: negocios ---------- */
function bizMonth(rep) {
  rep.inc = 0; rep.bizLoss = 0; rep.share = 0; rep.landInc = 0;
  if (S.fame) S.fame = Math.max(0, S.fame - 1.5);
  allBiz().forEach(function (r) {
    const d = bzDef(r); if (!d) return;
    const o = bzObj(r), m = bzM(o);
    if (m.mgr) bzAutoTune(r);
    const sp = 0.09 + (d.risk || 0) * 0.3;
    const luck = Math.max(0.05, rnd(1 - sp, 1 + sp)) * (Math.random() < 0.04 ? 0.5 : 1) * (Math.random() < 0.04 ? 1.5 : 1);
    const c = bzCalc(d, m, { luck: luck, boost: o.boost || 1 }), v = c.profit;
    delete o.boost;
    bzHist(o, v); o.lastRev = c.rev;
    if (r.c) {
      const mineV = v > 0 ? v * (1 - (r.c.inv || 0) / 100) : v;
      if (mineV >= 0) { bankAdd(r.c.dest || 'roxo', mineV); rep.inc += mineV; S.stats.income += mineV; log('Lucro de ' + r.c.name + ' → ' + BANKS[r.c.dest || 'roxo'].short, mineV, 'income'); }
      else { rep.bizLoss += -mineV; if (!charge(-mineV, r.c.dest || 'roxo') && !chargeAuto(-mineV)) S.conta += mineV; log('Prejuízo · ' + r.c.name, mineV, 'cost'); }
      return;
    }
    if (r.pb) {
      const share = (r.pb.share || 0) / 100, mineV = v > 0 ? v * share : 0, his = v - mineV;
      if (mineV > 0) { S.conta += mineV; rep.share += mineV; r.pb.paid = (r.pb.paid || 0) + mineV; S.stats.income += mineV; log('Sua parte (' + r.pb.share + '%) · ' + d.n + ' de ' + r.p.name, mineV, 'income'); }
      pWallet(r.p, his, 'biz');
    } else if (r.owner) {
      pWallet(person(r.owner) || { wallet: 0 }, v, 'biz');
    } else if (v >= 0) { rep.inc += v; rep.landInc = (rep.landInc || 0) + v; }
    else { rep.bizLoss += -v; if (!chargeAuto(-v)) S.conta += v; log('Prejuízo · ' + d.n + ' (' + r.l.city + ')', v, 'cost'); }
  });
  if (rep.landInc > 0) { S.conta += rep.landInc; S.stats.income += rep.landInc; log('Lucro dos negócios nos seus terrenos', rep.landInc, 'income'); }
  if (rep.bizLoss) rep.notes.push('Algum negócio deu prejuízo este mês (' + short(rep.bizLoss) + '). Veja preço, equipe e marketing no mapa.');
}
function businessIncome() {
  let t = 0;
  allBiz().forEach(function (r) { if (!r.owner) t += bzExpect(r) * (r.c && r.c.inv ? 1 - r.c.inv / 100 : 1); else if (r.pb && r.pb.share) t += Math.max(0, bzExpect(r)) * r.pb.share / 100; });
  return t;
}

/* ---------- negocio para uma pessoa ---------- */
function openBizFor(pid, t, src, share) {
  const p = person(pid), P = PBIZ[t];
  if (!p || !P) return R(false, 'Ops.');
  if (!charge(P.cost, src)) return R(false, 'Saldo insuficiente em ' + srcName(src) + ' (' + short(P.cost) + ').');
  p.biz = p.biz || [];
  const pb = { id: uid(), t: t, since: S.day, sm: month(), inv: P.cost, earned: 0, paid: 0, share: share || 0, hist: [], m: { pr: 1, st: 1, mk: 0, lv: 1 } };
  p.biz.push(pb);
  p.received += P.cost; p.given = (p.given || 0) + P.cost; S.stats.given += P.cost;
  p.happy = Math.min(100, p.happy + happyGain(P.cost) + 5);
  giftLog(p, 'Abriu ' + P.n, P.cost); pFeed(p, 'Ganhou de você: ' + P.n, P.cost, 'store');
  log('Abriu ' + P.n + ' para ' + p.name, -P.cost, 'gift');
  return R(true, P.n + ' aberto(a) para ' + p.name + '! O lucro cai na conta dele(a) todo mês.');
}
function closeBizFor(pid, bid) {
  const p = person(pid), i = (p.biz || []).findIndex(function (x) { return x.id === bid; });
  if (i < 0) return R(false, 'Ops.');
  const pb = p.biz[i], v = PBIZ[pb.t].cost * 0.5;
  p.biz.splice(i, 1); pWallet(p, v, 'sell');
  pFeed(p, 'Vendeu ' + PBIZ[pb.t].n, v, 'store');
  return R(true, PBIZ[pb.t].n + ' vendido(a). ' + p.name + ' recebeu ' + short(v) + '.');
}

/* ---------- IA das pessoas ---------- */
const PERSONA = {
  avo:   { n: 'Conservadora', d: 'Guarda quase tudo na poupança e no CDB. Só compra o necessário.', rate: 0.65, vol: 0, base: 2.5*k, lux: 0.0005, car: 0.15, home: 0.5, trip: 0.25, shop: 0.1, biz: 0.01, give: 0.35 },
  pais:  { n: 'Cuidadosa', d: 'Pensa na família: casa própria primeiro, depois um carro bom.', rate: 0.85, vol: 0.5, base: 4*k, lux: 0.0015, car: 0.45, home: 0.85, trip: 0.4, shop: 0.2, biz: 0.03, give: 0.25 },
  irmao: { n: 'Ousada', d: 'Investe em ações e cripto, ama carro e abre negócio.', rate: 1.1, vol: 3, base: 6*k, lux: 0.003, car: 0.85, home: 0.5, trip: 0.6, shop: 0.4, biz: 0.08, give: 0.08 },
  filho: { n: 'Gastadora', d: 'Curte a vida: viagens, roupas, tecnologia e carro.', rate: 0.7, vol: 1, base: 7*k, lux: 0.006, car: 0.9, home: 0.3, trip: 0.8, shop: 0.8, biz: 0.03, give: 0.05 },
  conj:  { n: 'Parceira', d: 'Equilibra conforto, viagens e investimentos.', rate: 0.9, vol: 0.8, base: 6*k, lux: 0.002, car: 0.6, home: 0.7, trip: 0.7, shop: 0.4, biz: 0.04, give: 0.15 },
  tio:   { n: 'Equilibrada', d: 'Investe um pouco, gasta um pouco.', rate: 0.85, vol: 1, base: 4*k, lux: 0.0015, car: 0.55, home: 0.6, trip: 0.45, shop: 0.3, biz: 0.04, give: 0.15 },
  amigo: { n: 'Equilibrada', d: 'Investe um pouco, gasta um pouco.', rate: 0.85, vol: 1.2, base: 5*k, lux: 0.002, car: 0.65, home: 0.55, trip: 0.5, shop: 0.4, biz: 0.05, give: 0.05 },
};
function personaOf(p) {
  if (p.persona && PERSONA[p.persona]) return p.persona;
  const r = (p.rel || '').toLowerCase();
  if (/av[óôo]|bisav/.test(r)) return 'avo';
  if (/^m[ãa]e|^pai|sogr|madrasta|padrasto|madrinha|padrinho/.test(r)) return 'pais';
  if (/irm|prim|cunhad/.test(r)) return 'irmao';
  if (/filh|sobrinh|net|afilhad/.test(r)) return 'filho';
  if (/espos|marido|namorad/.test(r)) return 'conj';
  if (/^ti/.test(r)) return 'tio';
  return 'amigo';
}
function pFeed(p, t, v, i) { p.feed = p.feed || []; p.feed.unshift({ m: month(), d: S.day, t: t, v: v || 0, i: i || 'sparkle' }); if (p.feed.length > 80) p.feed.length = 80; }
function pWallet(p, v, why) {
  if (!p || !p.id) return;
  p.wallet = Math.max(0, (p.wallet || 0) + v);
  if (why === 'biz') p.earnB = (p.earnB || 0) + v;
  if (why === 'yield') p.earnY = (p.earnY || 0) + v;
}
function pAssets(p) { return S.assets.filter(function (a) { return a.owner === p.id; }); }
function pLands(p) { return S.lands.filter(function (l) { return l.owner === p.id; }); }
function pStats(p) {
  const P = PERSONA[personaOf(p)];
  const as = pAssets(p), ls = pLands(p);
  const av = as.reduce(function (s, a) { return s + a.value; }, 0) + ls.reduce(function (s, l) { return s + landValue(l); }, 0);
  const biz = (p.biz || []), bizV = biz.reduce(function (s, b) { return s + PBIZ[b.t].cost * 0.6 * (1 + 0.5 * ((b.m && b.m.lv || 1) - 1)); }, 0);
  const landBiz = ls.reduce(function (s, l) { return s + l.builds.reduce(function (t, b) { return t + (b.ready && BUILD[b.t].inc ? bzExpect({ l: l, b: b }) : 0); }, 0); }, 0);
  const bizM = biz.reduce(function (s, b) { return s + bzExpect({ p: p, pb: b }) * (1 - (b.share || 0) / 100); }, 0) + landBiz;
  const yieldM = (p.wallet || 0) * P.rate / 100;
  const cost = as.reduce(function (s, a) { return s + a.value * ((KINDS[a.kind] || {}).cost || 0); }, 0);
  const live = P.base + (p.wallet || 0) * P.lux + cost;
  const givenGoods = as.filter(function (a) { return !a.byAi; }).reduce(function (s, a) { return s + a.paid; }, 0) + ls.reduce(function (s, l) { return s + l.price; }, 0) + biz.reduce(function (s, b) { return s + (b.inv || 0); }, 0);
  return { wallet: p.wallet || 0, assets: av, bizV: bizV, nw: (p.wallet || 0) + av + bizV, yieldM: yieldM, bizM: bizM, live: live, monthNet: yieldM + bizM - live,
    earned: (p.earnY || 0) + (p.earnB || 0), earnY: p.earnY || 0, earnB: p.earnB || 0, spent: p.spentAi || 0, givenCash: p.cashGiven || 0, givenGoods: givenGoods, persona: P };
}
/* compra feita pela IA da pessoa */
function aiPick(kind, maxP, minP, filter) {
  const list = Object.keys(ITEMS).map(function (id) { return ITEMS[id]; }).filter(function (it) {
    const pr = price(it); return it.kind === kind && pr <= maxP && pr >= (minP || 0) && (!filter || filter(it));
  }).sort(function (a, b) { return price(b) - price(a); });
  if (!list.length) return null;
  return list[Math.floor(Math.random() * Math.min(5, list.length))];
}
function aiBuy(p, it, why) {
  const pr = price(it), K = KINDS[it.kind];
  if (pr > (p.wallet || 0)) return false;
  p.wallet -= pr; p.spentAi = (p.spentAi || 0) + pr;
  const nm = it.brand ? it.brand + ' ' + it.name : it.name;
  if (!K.consumable) S.assets.push({ id: uid(), item: it.id, name: nm, kind: it.kind, value: pr, paid: pr, vagas: it.vagas || 0, owner: p.id, reg: p.id, day: S.day, byAi: true });
  p.happy = Math.min(100, p.happy + 3);
  pFeed(p, (why || 'Comprou') + ' ' + nm, -pr, K.icon);
  return nm;
}
function aiSell(p, a, why) {
  const v = a.value * 0.85;
  S.assets.splice(S.assets.indexOf(a), 1); p.wallet = (p.wallet || 0) + v;
  pFeed(p, (why || 'Vendeu') + ' ' + a.name, v, KINDS[a.kind].icon);
}
function personMonth(p, rep) {
  const P = PERSONA[personaOf(p)];
  p.wallet = p.wallet || 0;
  // rendimento do dinheiro dele(a)
  if (p.wallet > 0) {
    const g = p.wallet * (P.rate + (P.vol ? gauss() * P.vol : 0)) / 100;
    pWallet(p, g, 'yield');
  }
  // custo de vida e dos bens
  const st = pStats(p);
  const live = Math.min(p.wallet, st.live);
  p.wallet -= live; p.spentLive = (p.spentLive || 0) + live;
  const did = [];
  if (p.ai !== false && p.wallet > 0) {
    const as = pAssets(p);
    const home = as.filter(function (a) { return a.kind === 'imovel'; }).sort(function (a, b) { return b.value - a.value; })[0];
    const car = as.filter(function (a) { return KINDS[a.kind] && KINDS[a.kind].vehicle; }).sort(function (a, b) { return b.value - a.value; })[0];
    const w = p.wallet;
    // casa propria
    if (!home && Math.random() < P.home * 0.55) {
      const it = aiPick('imovel', w * 0.6, 150 * k);
      if (it) { const n = aiBuy(p, it, 'Comprou a casa própria:'); if (n) did.push(p.name + ' comprou ' + n); }
    } else if (home && w > home.value * 6 && Math.random() < P.home * 0.08) {
      const it = aiPick('imovel', w * 0.5, home.value * 1.8);
      if (it) { aiSell(p, home, 'Vendeu'); const n = aiBuy(p, it, 'Mudou para'); if (n) did.push(p.name + ' se mudou para ' + n); }
    }
    // carro
    if (!car && p.wallet > 50 * k && Math.random() < P.car * 0.6) {
      const it = aiPick('carro', p.wallet * 0.25, 40 * k);
      if (it) { const n = aiBuy(p, it, 'Comprou'); if (n) did.push(p.name + ' comprou um ' + n); }
    } else if (car && p.wallet > car.value * 8 && Math.random() < P.car * 0.12) {
      const it = aiPick('carro', p.wallet * 0.15, car.value * 1.5);
      if (it) { aiSell(p, car, 'Vendeu o'); const n = aiBuy(p, it, 'Trocou de carro:'); if (n) did.push(p.name + ' trocou de carro: ' + n); }
    }
    // viagem / passeio
    if (p.wallet > 60 * k && Math.random() < P.trip * 0.18) {
      const it = aiPick('exp', p.wallet * 0.04, 2 * k);
      if (it) { const n = aiBuy(p, it, 'Viajou/curtiu:'); if (n) did.push(p.name + ': ' + n); }
    }
    // comprinhas
    if (p.wallet > 20 * k && Math.random() < P.shop * 0.25) {
      const kinds = ['moda', 'tech', 'luxo'], kd = kinds[Math.floor(Math.random() * 3)];
      const it = aiPick(kd, p.wallet * 0.015, 500);
      if (it) aiBuy(p, it, 'Comprou');
    }
    // abre o proprio negocio
    if (p.wallet > 1.5 * M && (p.biz || []).length < 3 && Math.random() < P.biz) {
      const opts = Object.keys(PBIZ).filter(function (t) { return PBIZ[t].cost <= p.wallet * 0.3; }).sort(function (a, b) { return PBIZ[b].cost - PBIZ[a].cost; });
      const t = opts[Math.floor(Math.random() * Math.min(3, opts.length))];
      if (t) {
        p.wallet -= PBIZ[t].cost; p.spentAi = (p.spentAi || 0) + PBIZ[t].cost;
        p.biz = p.biz || []; p.biz.push({ id: uid(), t: t, since: S.day, sm: month(), inv: 0, own: PBIZ[t].cost, earned: 0, paid: 0, share: 0, hist: [], m: { pr: 1, st: 1, mk: 0, lv: 1 }, byAi: true });
        pFeed(p, 'Abriu o próprio negócio: ' + PBIZ[t].n, -PBIZ[t].cost, 'store'); did.push(p.name + ' abriu um(a) ' + PBIZ[t].n);
      }
    }
  }
  // patrimonio ao longo do tempo
  p.hist = p.hist || []; p.hist.push(Math.round(pStats(p).nw)); if (p.hist.length > 60) p.hist.shift();
  return did;
}
function peopleMonth(rep) {
  rep.fam = [];
  S.people.forEach(function (p) { rep.fam = rep.fam.concat(personMonth(p, rep)); });
}
/* dinheiro que voce manda vai para a carteira da pessoa */
function pGive(p, v) { p.wallet = (p.wallet || 0) + v; p.cashGiven = (p.cashGiven || 0) + v; }
