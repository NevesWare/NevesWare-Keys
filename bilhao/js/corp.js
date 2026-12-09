'use strict';
/* v1.7: empresas como um jogo de empresa: abrir em qualquer cidade (sem precisar de terreno), crescer de
   pequena a gigante, qualidade, salarios, gerente automatico, investidores, valor de mercado e venda. */

const CORP_CATS = [['comida', 'Alimentação', 'store', '#ffb36b'], ['comercio', 'Comércio', 'cart', '#ff9ec7'], ['servicos', 'Serviços', 'users', '#7cc4ff'], ['tech', 'Tecnologia', 'rocket', '#a78bfa'], ['industria', 'Indústria e agro', 'factory', '#c79a6b'], ['imob', 'Turismo e imóveis', 'hotel', '#5ec8ff'], ['grande', 'Gigantes', 'building2', '#ffc94d']];
/* novos tipos (os de PBIZ tambem podem ser abertos para voce) */
const CORP_NEW = {
  hamburgueria: { n: 'Hamburgueria gourmet', cat: 'comida', ic: 'store', c: '#ff8f6b', cost: 900*k, inc: 38*k, staff: [9, 2300], fx: 0.2, g: [['Hambúrgueres', 42, 15, 8], ['Batatas e porções', 25, 7, 5], ['Bebidas', 12, 4, 6]] },
  cafeteria:    { n: 'Rede de cafeterias', cat: 'comida', ic: 'store', c: '#c79a6b', cost: 8*M, inc: 280*k, staff: [60, 2200], fx: 0.22, g: [['Cafés', 12, 2.5, 10], ['Doces', 18, 6, 5], ['Lanches', 28, 10, 4]] },
  cervejaria:   { n: 'Cervejaria artesanal', cat: 'comida', ic: 'sparkle', c: '#e8c07a', cost: 4*M, inc: 150*k, staff: [18, 3000], fx: 0.2, g: [['Chope', 18, 4, 8], ['Garrafas', 25, 8, 6], ['Barris para bares', 900, 350, 1]] },
  luxorest:     { n: 'Restaurante de luxo', cat: 'comida', ic: 'star', c: '#ffd76b', cost: 6*M, inc: 200*k, staff: [30, 4200], fx: 0.2, g: [['Menu degustação', 650, 180, 4], ['Vinhos', 400, 160, 3], ['Eventos privados', 25000, 9000, 1]] },
  celulares:    { n: 'Loja de celulares', cat: 'comercio', ic: 'gamepad', c: '#7cc4ff', cost: 800*k, inc: 32*k, staff: [6, 2500], fx: 0.2, g: [['Celulares', 3500, 2900, 3], ['Acessórios', 80, 25, 8], ['Assistência', 250, 60, 3]] },
  joalheria:    { n: 'Joalheria', cat: 'comercio', ic: 'watch', c: '#ffd76b', cost: 3*M, inc: 110*k, staff: [8, 3500], fx: 0.2, g: [['Anéis e alianças', 4500, 2200, 3], ['Colares', 6000, 3000, 2], ['Relógios', 12000, 8500, 1]] },
  luxocar:      { n: 'Concessionária de luxo', cat: 'comercio', ic: 'car', c: '#c7ccd9', cost: 25*M, inc: 700*k, staff: [30, 6000], fx: 0.15, g: [['Carros importados', 900000, 820000, 1], ['Blindagem', 120000, 70000, 1], ['Revisões', 6000, 2000, 2]] },
  supermercados:{ n: 'Rede de supermercados', cat: 'comercio', ic: 'cart', c: '#ffd76b', cost: 60*M, inc: 1.6*M, staff: [600, 2400], fx: 0.18, g: [['Mercearia', 18, 13, 8], ['Hortifrúti', 9, 5.5, 5], ['Açougue', 45, 31, 3], ['Bebidas', 12, 8, 5]] },
  estetica:     { n: 'Clínica de estética', cat: 'servicos', ic: 'sparkle', c: '#ff7ab6', cost: 3*M, inc: 120*k, staff: [14, 4500], fx: 0.2, g: [['Botox e preenchimento', 1800, 500, 3], ['Laser', 600, 120, 4], ['Limpeza de pele', 250, 50, 6]] },
  escola:       { n: 'Escola particular', cat: 'servicos', ic: 'file', c: '#6ee7a8', cost: 12*M, inc: 380*k, staff: [90, 4200], fx: 0.2, g: [['Mensalidades', 2800, 300, 6], ['Material', 900, 500, 2], ['Cursos extras', 400, 120, 3]] },
  eventos:      { n: 'Produtora de eventos', cat: 'servicos', ic: 'party', c: '#a78bfa', cost: 2*M, inc: 80*k, staff: [12, 3500], fx: 0.15, risk: 0.5, g: [['Casamentos', 90000, 60000, 1], ['Festas corporativas', 60000, 38000, 1], ['Shows', 250000, 190000, 1]] },
  transportadora:{ n: 'Transportadora', cat: 'servicos', ic: 'car', c: '#9aa3b5', cost: 15*M, inc: 450*k, staff: [120, 3600], fx: 0.2, g: [['Fretes', 4500, 3100, 6], ['Mudanças', 6000, 3500, 2], ['Armazenagem', 1500, 500, 2]] },
  faculdade:    { n: 'Faculdade', cat: 'servicos', ic: 'trophy', c: '#6ee7a8', cost: 80*M, inc: 2.2*M, staff: [500, 6000], fx: 0.18, g: [['Mensalidades', 1500, 150, 10], ['Pós e MBA', 2500, 600, 3], ['EAD', 199, 30, 10]] },
  hospital:     { n: 'Hospital', cat: 'servicos', ic: 'heart', c: '#ff6b6b', cost: 200*M, inc: 5*M, staff: [1500, 6500], fx: 0.18, g: [['Internações', 9000, 4500, 4], ['Cirurgias', 25000, 11000, 2], ['Exames', 300, 110, 10], ['Pronto-socorro', 600, 200, 6]] },
  startup:      { n: 'Startup de app', cat: 'tech', ic: 'rocket', c: '#a78bfa', cost: 1*M, inc: 40*k, staff: [8, 9000], fx: 0.1, risk: 1.2, g: [['Assinaturas', 30, 3, 10], ['Anúncios', 5, 0.5, 10]] },
  software:     { n: 'Software house', cat: 'tech', ic: 'chip', c: '#7cc4ff', cost: 5*M, inc: 190*k, staff: [40, 11000], fx: 0.12, g: [['Sistemas sob medida', 180000, 60000, 1], ['Licenças', 900, 80, 10], ['Suporte', 4000, 900, 4]] },
  games:        { n: 'Estúdio de games', cat: 'tech', ic: 'gamepad', c: '#ff7ab6', cost: 10*M, inc: 320*k, staff: [70, 10000], fx: 0.12, risk: 0.9, g: [['Jogos vendidos', 120, 15, 10], ['Itens no jogo', 20, 1, 10], ['Parcerias', 300000, 80000, 1]] },
  banco:        { n: 'Banco digital', cat: 'tech', ic: 'bank', c: '#8a3ffc', cost: 300*M, inc: 8*M, staff: [900, 13000], fx: 0.15, g: [['Tarifas e cartões', 25, 4, 10], ['Juros de empréstimos', 900, 420, 6], ['Seguros', 80, 25, 6]] },
  tv:           { n: 'Emissora de TV', cat: 'tech', ic: 'star', c: '#ffb020', cost: 500*M, inc: 12*M, staff: [2000, 9000], fx: 0.2, g: [['Publicidade', 350000, 90000, 6], ['Streaming', 25, 4, 10], ['Novelas vendidas', 2000000, 900000, 1]] },
  vinicola:     { n: 'Vinícola', cat: 'industria', ic: 'sparkle', c: '#a8323e', cost: 30*M, inc: 850*k, staff: [140, 3200], fx: 0.2, g: [['Vinhos finos', 180, 45, 6], ['Espumantes', 120, 30, 5], ['Enoturismo', 400, 120, 3]] },
  construtora:  { n: 'Construtora', cat: 'industria', ic: 'crane', c: '#ffc21a', cost: 40*M, inc: 1.2*M, staff: [400, 3800], fx: 0.15, risk: 0.6, g: [['Apartamentos vendidos', 650000, 470000, 1], ['Casas', 900000, 640000, 1], ['Obras públicas', 3000000, 2300000, 1]] },
  agro:         { n: 'Fazenda de soja (agro)', cat: 'industria', ic: 'tree2', c: '#86b25a', cost: 120*M, inc: 3.2*M, staff: [220, 4000], fx: 0.2, risk: 0.6, g: [['Soja (saca)', 140, 75, 10], ['Milho (saca)', 70, 40, 6], ['Gado', 4500, 2800, 2]] },
  mineradora:   { n: 'Mineradora', cat: 'industria', ic: 'layers', c: '#9aa3b5', cost: 600*M, inc: 14*M, staff: [3000, 6000], fx: 0.2, risk: 0.7, g: [['Minério de ferro (ton)', 650, 300, 10], ['Ouro (g)', 380, 190, 6]] },
  hoteis:       { n: 'Rede de hotéis', cat: 'imob', ic: 'hotel', c: '#ffe2a8', cost: 150*M, inc: 4*M, staff: [1800, 3200], fx: 0.2, g: [['Diárias', 650, 160, 8], ['Restaurantes', 120, 45, 4], ['Eventos', 12000, 5000, 1]] },
  shopping:     { n: 'Shopping center', cat: 'imob', ic: 'cart', c: '#ff9ec7', cost: 400*M, inc: 9*M, staff: [600, 3500], fx: 0.2, g: [['Aluguel de lojas', 45000, 6000, 6], ['Estacionamento', 18, 2, 10], ['Eventos e mídia', 80000, 20000, 1]] },
  galpoes:      { n: 'Condomínio logístico', cat: 'imob', ic: 'layers', c: '#a0a8ba', cost: 90*M, inc: 2.4*M, staff: [80, 3500], fx: 0.15, g: [['Aluguel de galpões', 180000, 15000, 4], ['Serviços', 25000, 9000, 2]] },
  academias:    { n: 'Rede de academias', cat: 'grande', ic: 'dumbbell', c: '#a6f0c6', cost: 25*M, inc: 750*k, staff: [300, 2800], fx: 0.25, g: [['Mensalidades', 120, 10, 8], ['Personal trainer', 90, 30, 2], ['Suplementos', 150, 85, 1]] },
  aerea:        { n: 'Companhia aérea regional', cat: 'grande', ic: 'plane', c: '#7cc4ff', cost: 900*M, inc: 20*M, staff: [3500, 9000], fx: 0.25, risk: 0.9, g: [['Passagens', 650, 470, 10], ['Bagagem e extras', 120, 20, 6], ['Cargas', 9000, 5500, 3]] },
};
const PBIZ_CAT = { foodtruck: 'comida', acai: 'comida', barbearia: 'servicos', salao: 'servicos', lanchonete: 'comida', petshop: 'servicos', roupas: 'comercio', padaria: 'comida', oficina: 'servicos', mercadinho: 'comercio', farmacia: 'comercio', academia: 'servicos', restaurante: 'comida', franquia: 'comida', pousada: 'imob', clinica: 'servicos', carros: 'comercio' };
const CORPS = (function () { const o = {}; Object.keys(PBIZ).forEach(function (k) { o[k] = Object.assign({ cat: PBIZ_CAT[k] || 'servicos' }, PBIZ[k]); }); Object.keys(CORP_NEW).forEach(function (k) { o[k] = CORP_NEW[k]; }); return o; })();
const CORP_SIZE = ['Pequena', 'Média', 'Grande', 'Rede · 3 unidades', 'Rede · 6 unidades', 'Regional', 'Nacional', 'Gigante'];
const BZ_QU = [{ n: 'Básica', d: 0.9, c: 0.88, el: 1.2 }, { n: 'Boa', d: 1, c: 1, el: 1 }, { n: 'Ótima', d: 1.1, c: 1.14, el: 0.85 }, { n: 'Luxo', d: 1.18, c: 1.32, el: 0.7 }];
const BZ_SAL = [{ n: 'Abaixo', c: 0.85, sv: 0.93 }, { n: 'Mercado', c: 1, sv: 1 }, { n: 'Acima', c: 1.18, sv: 1.07 }];

function cityRel(ci) { const C = CITIES[ci] || CITIES[0]; return Math.min(1, C.m2 / 5000); }
function corpCityMul(t, ci) { const T = CORPS[t]; if (!T || T.cat === 'industria' || T.cat === 'tech' || T.cat === 'grande') return { cost: 1, dem: 1 }; const r = cityRel(ci); return { cost: 0.8 + 0.4 * r, dem: 0.88 + 0.24 * r }; }
function corpById(id) { return (S.corps || []).find(function (c) { return c.id === id; }); }
function corpCost(t, ci) { return Math.round(CORPS[t].cost * corpCityMul(t, ci).cost); }
function corpOpen(t, ci, name, src) {
  const T = CORPS[t]; if (!T) return R(false, 'Ops.');
  const cost = corpCost(t, ci);
  if (!charge(cost, src)) return R(false, 'Saldo insuficiente em ' + srcName(src) + ' (' + short(cost) + ').');
  S.corps = S.corps || [];
  const c = { id: uid(), t: t, name: name || T.n, ci: ci, city: CITIES[ci].n, since: S.day, sm: month(), invested: cost, earned: 0, hist: [], dest: BANK_IDS.indexOf(src) >= 0 ? src : 'roxo', m: { pr: 1, st: 1, mk: 0, lv: 1, qu: 1, sal: 1, mgr: false } };
  S.corps.push(c); S.stats.spent += cost;
  log('Abriu a empresa ' + c.name + ' (' + c.city + ')', -cost, 'land');
  return R(true, c.name + ' aberta em ' + c.city + '! O lucro cai no ' + BANKS[c.dest].n + ' todo fechamento de mês.', { c: c });
}
function corpValue(c) { const e = bzExpect({ c: c }); return Math.max((c.invested || 0) * 0.6, Math.max(0, e) * 24 * (1 + fame() / 300)) * (1 - (c.inv || 0) / 100); }
function corpSell(id, price) {
  const c = corpById(id); if (!c) return R(false, 'Empresa não encontrada.');
  const v = price || corpValue(c) * 0.95;
  S.corps.splice(S.corps.indexOf(c), 1); S.conta += v;
  log('Vendeu a empresa ' + c.name, v, 'sell');
  return R(true, c.name + ' vendida por ' + short(v) + '!');
}
/* gerente: escolhe o melhor preco, equipe e marketing todo mes */
function bzAutoTune(r) {
  const d = bzDef(r), m = bzM(r.pb || r.b || r.c);
  let best = null;
  for (let pr = 0; pr < 4; pr++) for (let st = 0; st < 3; st++) for (let mk = 0; mk < 4; mk++) {
    const t = Object.assign({}, m, { pr: pr, st: st, mk: mk }), p = bzCalc(d, t, {}).profit;
    if (!best || p > best.p) best = { p: p, pr: pr, st: st, mk: mk };
  }
  if (best) { m.pr = best.pr; m.st = best.st; m.mk = best.mk; }
}
function holding() {
  const mine = allBiz().filter(function (r) { return !r.owner && !r.pb; });
  let rev = 0, prof = 0, staff = 0, val = 0, earned = 0;
  mine.forEach(function (r) {
    const d = bzDef(r); if (!d) return;
    const c = bzCalc(d, bzM(r.pb || r.b || r.c), {});
    rev += c.rev; prof += c.profit * (1 - ((r.c && r.c.inv) || 0) / 100); staff += c.staffN; earned += (r.pb || r.b || r.c).earned || 0;
    val += r.c ? corpValue(r.c) : Math.max((r.b.cost || 0) * 0.8, Math.max(0, c.profit) * 30);
  });
  return { n: mine.length, rev: rev, prof: prof, staff: staff, val: val, earned: earned, list: mine };
}
