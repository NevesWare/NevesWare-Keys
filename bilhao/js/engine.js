'use strict';
/* Motor do jogo: estado, economia, tempo, eventos. Sem DOM aqui. */
const VERSION = '1.6.0';
let S = null; // estado do jogo atual

const _fmt = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL', maximumFractionDigits: 0 });
function money(v) { return _fmt.format(Math.round(v || 0)); }
function short(v) {
  v = v || 0;
  const a = Math.abs(v), s = v < 0 ? '-' : '';
  const f = function (x, d) { return x.toFixed(d).replace('.', ',').replace(/,0+$/, ''); };
  if (a >= 1e9) return s + 'R$ ' + f(a / 1e9, a >= 1e10 ? 1 : 2) + ' bi';
  if (a >= 1e6) return s + 'R$ ' + f(a / 1e6, a >= 1e7 ? 1 : 2) + ' mi';
  if (a >= 1e3) return s + 'R$ ' + f(a / 1e3, a >= 1e4 ? 0 : 1) + ' mil';
  return s + 'R$ ' + Math.round(a);
}
function rnd(a, b) { return a + Math.random() * (b - a); }
function gauss() { let u = 0, v = 0; while (!u) u = Math.random(); while (!v) v = Math.random(); return Math.sqrt(-2 * Math.log(u)) * Math.cos(2 * Math.PI * v); }
function pick(arr) { return arr[Math.floor(Math.random() * arr.length)]; }

function newState(player, prize) {
  return {
    v: 1, player: player, prize: prize || 1e9, started: false, numbers: [],
    day: 0, acc: 0,
    cfg: { monthDays: 5, daySecs: 6, speed: 1, itcmd: 4, events: false, bal: 'total', ir: true, irRate: 15 },
    conta: 0, conta2: 0, conta3: 0, cash: 0,
    pos: [], subs: [],
    rates: { poup: 0.6, cdb: 1.0, tesouro: 0.98, acoes: 1.2, cripto: 2.0, roxo: 1.0, verde: 1.05, ipe: 0.95 },
    boxes: [], notes: [], lastSeen: Date.now(),
    assets: [], lands: [], people: [], deals: [], log: [], hist: [], events: [],
    stats: { spent: 0, given: 0, taxes: 0, income: 0, fines: 0, charity: 0, scams: 0, invGain: 0 },
    seq: 1, priceOverride: {}, custom: [], coach: true, lastMonth: null, cart: [], memories: [],
    sv: 5,
  };
}

const G = {
  key: null,
  load: function (key) {
    this.key = key;
    try { const raw = localStorage.getItem('bilhao_save_' + key); S = raw ? JSON.parse(raw) : null; } catch (e) { S = null; }
    if (S) {
      (S.custom || []).forEach(function (c) { ITEMS[c.id] = c; });
      S.cart = S.cart || []; S.memories = S.memories || [];
      S.cart = S.cart.filter(function (l) { return ITEMS[l.id]; });
      if (!S.cfg.bal) S.cfg.bal = 'total';
      if ((S.sv || 1) < 2) { S.cfg.events = false; S.sv = 2; }
      if (S.sv < 3) {
        // v1.3: dois bancos, cofrinhos, IR so no resgate (sobre o lucro)
        S.conta2 = S.conta2 || 0; S.boxes = S.boxes || []; S.notes = S.notes || [];
        S.invBase = {}; for (const k in S.inv) S.invBase[k] = S.inv[k];
        S.rates.roxo = S.rates.roxo || 1.0; S.rates.verde = S.rates.verde || 1.05;
        if (S.rates.acoes > 1.6) S.rates.acoes = 1.2; if (S.rates.cripto > 2.2) S.rates.cripto = 2.0;
        S.cfg.ir = true; S.cfg.irRate = 15; S.sv = 3;
      }
      if (S.sv < 4) {
        // v1.5: tres bancos; investimentos viram posicoes por banco (o que existia fica no Roxo Bank)
        S.conta3 = S.conta3 || 0; S.pos = []; S.subs = S.subs || []; S.rates.ipe = S.rates.ipe || 0.95;
        for (const k in (S.inv || {})) if (S.inv[k] > 0.5) {
          const bank = BANKS.roxo.prods.indexOf(k) >= 0 ? 'roxo' : 'ipe';
          const p = posOf(bank, k, true); p.bal = S.inv[k]; p.base = Math.min(S.inv[k], (S.invBase || {})[k] || S.inv[k]);
          p.out = (S.invOut || {})[k] || 0;
        }
        (S.boxes || []).forEach(function (b) { b.mode = b.mode || 'reinvest'; b.dest = b.dest || b.bank; });
        delete S.inv; delete S.invBase; delete S.invLock; delete S.invOut;
        S.sv = 4;
      }
      if (S.sv < 5) {
        // v1.6: cada pessoa tem a propria carteira (rende, gasta e compra sozinha) e negocios
        S.people.forEach(function (p) { if (p.wallet == null) { p.wallet = Math.round((p.received || 0) * 0.6); p.cashGiven = p.received || 0; } p.biz = p.biz || []; });
        S.sv = 5;
      }
      S.lastSeen = S.lastSeen || Date.now();
      S.events = (S.events || []).filter(function (e) { return e.type !== 'ask' && e.type !== 'primo'; });
      S.people = S.people || []; S.memories = S.memories || [];
      S.people.forEach(function (p) { if (p.gen == null) p.gen = personGen(p); p.gifts = p.gifts || []; });
      autoLinkFamily();
    }
    return S;
  },
  save: function () { if (S && this.key && S.started) S.lastSeen = Date.now(); if (S && this.key) try { localStorage.setItem('bilhao_save_' + this.key, JSON.stringify(S)); } catch (e) {} },
  fresh: function (player, prize) { S = newState(player, prize); this.save(); return S; },
  wipe: function () { if (this.key) localStorage.removeItem('bilhao_save_' + this.key); S = null; },
};

/* ---------- consultas ---------- */
function uid() { return 'i' + (S.seq++) + Math.random().toString(36).slice(2, 5); }
function month() { return Math.floor(S.day / S.cfg.monthDays) + 1; }
function dayOfMonth() { return (S.day % S.cfg.monthDays) + 1; }
function price(it) { return S.priceOverride[it.id] != null ? S.priceOverride[it.id] : it.price; }
function invTotal(bank) { return (S.pos || []).reduce(function (s, p) { return s + (!bank || p.bank === bank ? p.bal : 0); }, 0); }
function boxesTotal(bank) { return (S.boxes || []).reduce(function (s, b) { return s + (!bank || b.bank === bank ? b.bal : 0); }, 0); }
function invested() { return invTotal() + boxesTotal(); }
function banksTotal() { return (S.conta || 0) + (S.conta2 || 0) + (S.conta3 || 0); }
function cashFree() { return banksTotal() + S.cash; }
function liquid() { return cashFree() + invested(); }
function person(id) { return S.people.find(function (p) { return p.id === id; }); }
function pname(id) { const p = person(id); return p ? p.name : '?'; }
function mine(a) { return !a.owner; }
function landValue(l) { return l.value + l.builds.reduce(function (s, b) { return s + (b.value || 0); }, 0); }
function assetsValue() {
  let t = 0;
  S.assets.forEach(function (a) { if (mine(a)) t += a.value; });
  S.lands.forEach(function (l) { if (!l.owner) t += landValue(l); });
  return t;
}
function netWorth() { return liquid() + assetsValue(); }
function points() { return S.stats.spent + S.stats.given; }
function level() { let l = 0; LEVELS.forEach(function (L, i) { if (points() >= L.min) l = i; }); return l; }
function garageCap() {
  let v = 0;
  S.assets.forEach(function (a) { if (mine(a) && a.kind === 'imovel') v += a.vagas || 0; });
  S.lands.forEach(function (l) { if (!l.owner) l.builds.forEach(function (b) { if (b.ready) v += BUILD[b.t].vagas || 0; }); });
  return v;
}
function vehicles() { return S.assets.filter(function (a) { return mine(a) && KINDS[a.kind] && KINDS[a.kind].vehicle; }); }
function hasHouse() {
  if (S.assets.some(function (a) { return mine(a) && a.kind === 'imovel'; })) return true;
  return S.lands.some(function (l) { return !l.owner && l.builds.some(function (b) { return b.ready && (b.t === 'casa' || b.t === 'mansao'); }); });
}
function recurringOut() { return S.people.reduce(function (s, p) { return s + (p.mesada || 0) + (p.salario || 0); }, 0); }
function assetCosts() {
  let t = 0;
  S.assets.forEach(function (a) { if (mine(a)) t += a.value * ((KINDS[a.kind] || {}).cost || 0); });
  S.lands.forEach(function (l) { if (!l.owner) { t += l.value * 0.001; l.builds.forEach(function (b) { if (b.ready) t += b.cost * 0.0015; }); } });
  return t;
}
function fixedCosts() { return recurringOut() + assetCosts() + subsMonthly(); }
function irOf(k) { return S.cfg.ir === false ? 0 : (INV[k] && INV[k].ir ? (S.cfg.irRate || 15) / 100 : k === 'box' ? (S.cfg.irRate || 15) / 100 : 0); }
/* rendimento bruto por mes (o IR so e cobrado no resgate, sobre o lucro) */
function invYieldGross(bank) {
  let t = 0;
  (S.pos || []).forEach(function (p) { if (!bank || p.bank === bank) t += p.bal * posRate(p) / 100; });
  (S.boxes || []).forEach(function (b) { if (!bank || b.bank === bank) t += b.bal * S.rates[b.bank] / 100; });
  return t;
}
function invYieldNet(bank) {
  let t = 0;
  (S.pos || []).forEach(function (p) { if (!bank || p.bank === bank) t += p.bal * posRate(p) / 100 * (1 - irOf(p.prod)); });
  (S.boxes || []).forEach(function (b) { if (!bank || b.bank === bank) t += b.bal * S.rates[b.bank] / 100 * (1 - irOf('box')); });
  return t;
}
function passiveIncome() { return invYieldNet() + businessIncome(); }
function ownedCount(itemId) { return S.assets.filter(function (a) { return a.item === itemId; }).length; }

/* ---------- log ---------- */
function log(txt, amt, type) {
  S.log.unshift({ d: S._closing ? S._closeD : S.day, m: S._closing ? S._closeM : month(), t: txt, a: amt || 0, ty: type || 'info' });
  if (S.log.length > 1500) S.log.length = 1500;
}

/* ---------- dinheiro ---------- */
// from: 'conta' (Roxo), 'conta2' (VerdePay), 'conta3' (Ipê), 'cash' ou o id do banco
function charge(amt, from) {
  const b = srcOf(from);
  if (bankBal(b) + 1e-6 < amt) return false;
  bankAdd(b, -amt); return true;
}
/* tira dos bancos; se faltar, resgata investimentos na ordem de liquidez (so no fechamento do mes) */
function chargeAuto(amt, first) {
  const order = (BANKS[first] ? [first] : []).concat(BANK_IDS.filter(function (b) { return b !== first; }));
  function take() { let need = amt; order.forEach(function (b) { const v = Math.min(Math.max(0, bankBal(b)), need); if (v > 0) { bankAdd(b, -v); need -= v; } }); }
  if (banksTotal() + 1e-6 >= amt) { take(); return true; }
  if (!S._closing) return false; // investimento so mexe no fechamento do mes
  let need = amt - banksTotal();
  ['poup', 'cdb', 'tesouro', 'acoes', 'cripto'].forEach(function (k) { (S.pos || []).forEach(function (p) { if (need <= 0 || p.prod !== k) return; need -= posPay(p, Math.min(p.bal, need / (1 - irOf(k) * 0.99)), 'roxo'); }); });
  (S.boxes || []).forEach(function (b) { if (need <= 0) return; need -= boxPay(b, Math.min(b.bal, need)); });
  if (banksTotal() + 1e-6 >= amt) { take(); return true; }
  return false;
}
function R(ok, msg, extra) { return Object.assign({ ok: ok, msg: msg }, extra || {}); }

function buyCheck(it, to) {
  const K = KINDS[it.kind];
  if ((it.lvl || 0) > level()) return 'Bloqueado: chegue ao nível ' + (it.lvl + 1) + ' (' + LEVELS[it.lvl].n + ').';
  if (K.giftOnly && !to) return 'Esse item é um presente: escolha para quem.';
  if (K.vehicle && !to && vehicles().length + 1 > garageCap()) return 'Sem vaga na garagem! Compre uma casa ou construa uma garagem no terreno.';
  if (K.needsHouse && !to && !hasHouse()) return 'Você precisa ter uma casa antes.';
  return null;
}
function buy(itemId, opt) {
  const it = ITEMS[itemId], K = KINDS[it.kind], p = price(it);
  const to = opt.to || null, reg = opt.reg || null;
  const err = buyCheck(it, to);
  if (err) return R(false, err);
  const tax = (to && !K.consumable) ? p * S.cfg.itcmd / 100 : 0;
  if (!charge(p + tax, opt.pay)) return R(false, opt.pay === 'cash' ? 'Dinheiro na mão insuficiente.' : 'Saldo insuficiente na conta. Resgate investimentos no Banco.');
  const nm = it.brand ? it.brand + ' ' + it.name : it.name;
  if (to) { S.stats.given += p; const pp = person(to); pp.received += p; pp.happy = Math.min(100, pp.happy + happyGain(p)); giftLog(pp, nm, p); }
  else S.stats.spent += p;
  if (K.charity) S.stats.charity += p;
  S.stats.taxes += tax;
  if (K.consumable) S.memories.unshift({ id: uid(), item: itemId, name: nm, kind: it.kind, value: p, to: to, day: S.day, m: month() });
  if (!K.consumable) {
    S.assets.push({ id: uid(), item: itemId, name: nm, kind: it.kind, value: p, paid: p, vagas: it.vagas || 0, owner: to, reg: to || reg, day: S.day });
  }
  if (to) log('Presente para ' + pname(to) + ': ' + nm + (tax ? ' (ITCMD ' + short(tax) + ')' : ''), -(p + tax), 'gift');
  else if (K.charity) log('Doação: ' + nm, -p, 'gift');
  else log('Comprou ' + nm + (reg ? ' (no nome de ' + pname(reg) + ')' : ''), -p, 'buy');
  return R(true, to ? 'Presente enviado para ' + pname(to) + '!' : (K.consumable ? 'Aproveite: ' + nm + '!' : nm + ' é seu!'));
}
function happyGain(v) { return Math.max(2, Math.min(40, Math.log10(Math.max(v, 10)) * 5 - 8)); }

function sellAsset(id) {
  const a = S.assets.find(function (x) { return x.id === id; });
  if (!a || !mine(a)) return R(false, 'Não da para vender.');
  const v = a.value * 0.9;
  if (a.kind === 'imovel') {
    const cap = garageCap() - (a.vagas || 0);
    if (vehicles().length > cap) return R(false, 'Seus veículos ficariam sem vaga. Venda algum veiculo antes.');
  }
  S.assets.splice(S.assets.indexOf(a), 1);
  S.conta += v;
  log('Vendeu ' + a.name, v, 'sell');
  return R(true, 'Vendido por ' + short(v));
}

/* ---------- pessoas ---------- */
function addPerson(o) {
  const p = { id: uid(), name: o.name, rel: o.rel, group: o.group, parent: o.parent || null, parent2: o.parent2 || null, spouse: o.spouse || null, sib: o.sib || null,
    gen: 0, mesada: 0, salario: 0, role: null, received: 0, happy: 60, since: S.day, gifts: [], wallet: o.wallet || 0, biz: [] };
  p.gen = o.gen != null ? o.gen : personGen(p);
  if (p.spouse) { const sp = person(p.spouse); if (sp) sp.spouse = p.id; }
  S.people.push(p);
  log('Adicionou ' + p.name + ' (' + p.rel + ')', 0, 'people');
  return p;
}
function removePerson(id) {
  S.people.forEach(function (p) {
    if (p.spouse === id) p.spouse = null;
    if (p.parent === id) { p.parent = p.parent2; p.parent2 = null; }
    if (p.parent2 === id) p.parent2 = null;
    if (p.sib === id) p.sib = null;
  });
  S.people.filter(function (p) { return p.group === 'amigofam' && !p.parent && !p.spouse && !p.sib; }).forEach(function (c) { if (c.id !== id) removePerson(c.id); });
  S.assets.forEach(function (a) { if (a.reg === id && !a.owner) a.reg = null; });
  S.lands.forEach(function (l) { if (l.reg === id && !l.owner) l.reg = null; });
  S.people = S.people.filter(function (p) { return p.id !== id; });
}
function pix(id, amt, from) {
  const p = person(id);
  if (!p || !(amt > 0)) return R(false, 'Valor inválido.');
  const tax = amt >= 100e3 ? amt * S.cfg.itcmd / 100 : 0;
  if (!charge(amt + tax, from)) return R(false, 'Saldo insuficiente.');
  p.received += amt; pGive(p, amt); p.happy = Math.min(100, p.happy + happyGain(amt)); giftLog(p, 'Pix', amt);
  S.stats.given += amt; S.stats.taxes += tax;
  log('Pix para ' + p.name + (tax ? ' (+ITCMD ' + short(tax) + ')' : ''), -(amt + tax), 'pix');
  return R(true, 'Pix de ' + short(amt) + ' enviado para ' + p.name + '!');
}
function setMesada(id, v) { const p = person(id); p.mesada = Math.max(0, v || 0); log('Pix automático de ' + p.name + ': ' + short(p.mesada) + '/mês', 0, 'pix'); }
function hire(id, role, sal) { const p = person(id); p.role = role; p.salario = sal; p.happy = Math.min(100, p.happy + 15); log('Contratou ' + p.name + ' como ' + role + ' (' + short(sal) + '/mês)', 0, 'people'); }
function fire(id) { const p = person(id); log('Demitiu ' + p.name, 0, 'people'); p.role = null; p.salario = 0; p.happy = Math.max(0, p.happy - 25); }

/* ---------- cartorio ---------- */
function findReg(type, id) { return type === 'land' ? S.lands.find(function (l) { return l.id === id; }) : S.assets.find(function (a) { return a.id === id; }); }
function regValue(type, o) { return type === 'land' ? landValue(o) : o.value; }
function cartDoar(type, id, pid) {
  const o = findReg(type, id), v = regValue(type, o);
  if (type === 'asset' && o.kind === 'imovel' && vehicles().length > garageCap() - (o.vagas || 0)) return R(false, 'Seus veículos ficariam sem vaga.');
  const fee = v * (S.cfg.itcmd / 100 + 0.005);
  if (!chargeAuto(fee)) return R(false, 'Saldo insuficiente para impostos/taxas.');
  o.owner = pid; o.reg = pid;
  const p = person(pid); p.received += v; p.happy = Math.min(100, p.happy + happyGain(v));
  S.stats.given += v; S.stats.taxes += fee;
  log('Cartório: doou ' + (o.name || 'terreno em ' + o.city) + ' para ' + p.name, -fee, 'cart');
  return R(true, 'Escritura passada para ' + p.name + '. ITCMD + taxas: ' + short(fee));
}
function cartLaranja(type, id, pid) {
  const o = findReg(type, id), fee = Math.max(2000, regValue(type, o) * 0.005);
  if (!chargeAuto(fee)) return R(false, 'Saldo insuficiente para a taxa.');
  o.reg = pid; S.stats.taxes += fee;
  log('Cartório: ' + (o.name || 'terreno') + ' registrado no nome de ' + pname(pid), -fee, 'cart');
  return R(true, 'Registrado no nome de ' + pname(pid) + '. Cuidado com a Receita...');
}
function cartVoltar(type, id) {
  const o = findReg(type, id), fee = Math.max(2000, regValue(type, o) * 0.005);
  if (!chargeAuto(fee)) return R(false, 'Saldo insuficiente para a taxa.');
  o.reg = null; S.stats.taxes += fee;
  log('Cartório: ' + (o.name || 'terreno') + ' voltou pro seu nome', -fee, 'cart');
  return R(true, 'Voltou para o seu nome.');
}
function laranjas() {
  return S.assets.filter(function (a) { return mine(a) && a.reg; }).map(function (a) { return { t: 'asset', o: a }; })
    .concat(S.lands.filter(function (l) { return !l.owner && l.reg; }).map(function (l) { return { t: 'land', o: l }; }));
}

/* ---------- banco ---------- */
function deposit(v, bank) { bank = bank || 'roxo'; if (!(v > 0) || v > S.cash + 1e-6) return R(false, 'Você não tem isso na mão.'); S.cash -= v; bankAdd(bank, v); log('Depósito no ' + BANKS[bank].short, 0, 'move'); return R(true, 'Depositado ' + short(v) + ' no ' + BANKS[bank].n); }
function withdraw(v, bank) { bank = bank || 'roxo'; if (!(v > 0) || v > bankBal(bank) + 1e-6) return R(false, 'Saldo insuficiente.'); bankAdd(bank, -v); S.cash += v; log('Saque no ' + BANKS[bank].short + ': ' + short(v), 0, 'move'); return R(true, 'Sacou ' + short(v)); }
function prodName(bank, k) { return k === 'cdb' ? 'CDB ' + Math.round(BANKS[bank].cdb * 100) + '% CDI' : INV[k].n; }
function posRate(p) { return S.rates[p.prod] * (p.prod === 'cdb' ? BANKS[p.bank].cdb : 1); }
function posOf(bank, k, make) {
  let p = (S.pos || []).find(function (x) { return x.bank === bank && x.prod === k; });
  if (!p && make) { p = { id: uid(), bank: bank, prod: k, bal: 0, base: 0, lock: 0, out: 0, earned: 0, paid: 0, mode: 'reinvest', dest: bank, since: S.day }; S.pos.push(p); }
  return p;
}
function posById(id) { return (S.pos || []).find(function (p) { return p.id === id; }); }
function posFree(p) { return Math.max(0, p.bal - (p.lock || 0) - (p.out || 0)); }
function posProfit(p) { return Math.max(0, p.bal - Math.min(p.base, p.bal)); }
/* aplica v no produto k do banco; o dinheiro pode sair de outro banco ou da mao (src) */
function invest(bank, k, v, src, opt) {
  src = src || bank;
  if (!BANKS[bank] || BANKS[bank].prods.indexOf(k) < 0) return R(false, 'Esse banco não oferece esse investimento.');
  if (!(v > 0)) return R(false, 'Digite um valor.');
  if (bankBal(src) + 1e-6 < v) return R(false, 'Saldo insuficiente em ' + srcName(src) + ' (' + short(bankBal(src)) + ').');
  bankAdd(src, -v);
  const p = posOf(bank, k, true);
  p.bal += v; p.base += v; p.lock += v;
  if (opt && opt.mode) { p.mode = opt.mode; p.dest = opt.dest || bank; }
  log('Aplicou em ' + prodName(bank, k) + ' · ' + BANKS[bank].short + (src !== bank ? ' (saiu de ' + srcName(src) + ')' : ''), -v, 'inv');
  return R(true, short(v) + ' aplicado em ' + prodName(bank, k) + ' no ' + BANKS[bank].n + '. Fica travado até o fechamento do mês.', { pos: p });
}
function invLocked() { return (S.pos || []).reduce(function (s, p) { return s + (p.lock || 0); }, 0) + (S.boxes || []).reduce(function (s, b) { return s + (b.lock || 0); }, 0); }
function invOutTotal() { return (S.pos || []).reduce(function (s, p) { return s + (p.out || 0); }, 0); }
function daysToClose() { return S.cfg.monthDays - (S.day % S.cfg.monthDays); }
/* resgate e agendado: o dinheiro rende o mes e cai no destino no fechamento */
function redeem(id, v, dest) {
  const p = posById(id);
  if (!p) return R(false, 'Investimento não encontrado.');
  const av = posFree(p);
  if (!(v > 0)) return R(false, 'Digite um valor.');
  if (av <= 0) return R(false, p.lock ? 'O que você aplicou este mês fica travado até o fechamento.' : 'Nada disponível para resgatar.');
  v = Math.min(v, av);
  p.out = (p.out || 0) + v; p.outTo = dest || p.bank;
  log('Resgate agendado de ' + prodName(p.bank, p.prod) + ' · ' + BANKS[p.bank].short + ': ' + short(v), 0, 'inv');
  return R(true, 'Resgate de ' + short(v) + ' agendado. Cai em ' + srcName(p.outTo) + ' no fim do mês (' + daysToClose() + ' dia' + (daysToClose() > 1 ? 's' : '') + ').');
}
function cancelRedeem(id) { const p = posById(id); if (!p) return R(false, 'Ops.'); p.out = 0; log('Cancelou resgate de ' + prodName(p.bank, p.prod), 0, 'inv'); return R(true, 'Resgate cancelado. Continua rendendo.'); }
/* tira v da posicao e paga em dest, com IR so sobre a parte que e lucro */
function posPay(p, v, dest) {
  v = Math.min(v, p.bal); if (v <= 0) return 0;
  const base = Math.min(p.base, p.bal), share = p.bal > 0 ? Math.max(0, (p.bal - base) / p.bal) : 0;
  const tax = v * share * irOf(p.prod);
  p.base = Math.max(0, base - v * (base / p.bal));
  p.bal -= v; bankAdd(dest || p.bank, v - tax); S.stats.taxes += tax;
  if (tax > 0) log('IR sobre o lucro · ' + prodName(p.bank, p.prod), -tax, 'tax');
  return v - tax;
}
/* rendimento: reinvestir sozinho ou sacar automatico pra um banco / pra mao */
function setAuto(kind, id, mode, dest) {
  const o = kind === 'box' ? S.boxes.find(function (b) { return b.id === id; }) : posById(id);
  if (!o) return R(false, 'Ops.');
  o.mode = mode === 'withdraw' ? 'withdraw' : 'reinvest'; o.dest = dest || o.bank;
  return R(true, o.mode === 'withdraw' ? 'O rendimento vai cair sozinho em ' + srcName(o.dest) + ' todo fechamento.' : 'O rendimento vai ser reinvestido sozinho.');
}

/* ---------- assinaturas (Pix automatico) ---------- */
function subOf(id) { return (S.subs || []).find(function (x) { return x.id === id; }); }
function subsMonthly(bank) { return (S.subs || []).reduce(function (s, x) { return s + (x.on && (!bank || x.bank === bank) ? SUBS[x.sid].p : 0); }, 0); }
function subscribe(sid, bank) {
  const X = SUBS[sid]; if (!X) return R(false, 'Ops.');
  if ((S.subs || []).some(function (x) { return x.sid === sid && x.on; })) return R(false, 'Você já assina ' + X.n + '.');
  if (!charge(X.p, bank)) return R(false, 'Saldo insuficiente no ' + BANKS[bank].n + ' para a 1ª mensalidade.');
  S.stats.spent += X.p;
  S.subs.push({ id: uid(), sid: sid, bank: bank, on: true, since: S.day, paid: X.p });
  log('Assinatura ' + X.n + ' · Pix automático ' + BANKS[bank].short, -X.p, 'sub');
  return R(true, 'Assinou ' + X.n + '! Todo mês sai ' + short(X.p) + ' do ' + BANKS[bank].n + ' no Pix automático.');
}
function subSetBank(id, bank) { const x = subOf(id); if (!x) return R(false, 'Ops.'); x.bank = bank; x.on = true; return R(true, 'Pix automático de ' + SUBS[x.sid].n + ' agora sai do ' + BANKS[bank].n + '.'); }
function subCancel(id) { const x = subOf(id); if (!x) return R(false, 'Ops.'); x.on = false; log('Cancelou assinatura ' + SUBS[x.sid].n, 0, 'sub'); return R(true, 'Assinatura de ' + SUBS[x.sid].n + ' cancelada.'); }

/* ---------- terrenos ---------- */
function landPrice(city, area) { return CITIES[city].m2 * area; }
function buyLand(city, area, pay) {
  const p = landPrice(city, area);
  if (!charge(p, pay)) return R(false, 'Saldo insuficiente.');
  const l = { id: uid(), city: CITIES[city].n, ci: city, area: area, price: p, value: p, builds: [], owner: null, reg: null, day: S.day };
  S.lands.push(l); S.stats.spent += p;
  log('Comprou terreno de ' + area.toLocaleString('pt-BR') + ' m² em ' + l.city, -p, 'land');
  return R(true, 'Terreno comprado!', { land: l });
}
function landUsed(l) { return l.builds.reduce(function (s, b) { return s + BUILD[b.t].area; }, 0); }
function build(landId, t) {
  const l = S.lands.find(function (x) { return x.id === landId; }), B = BUILD[t];
  if (landUsed(l) + B.area > l.area) return R(false, 'Falta área: precisa de ' + B.area.toLocaleString('pt-BR') + ' m2 livres.');
  if (!charge(B.cost, 'conta')) return R(false, 'Saldo insuficiente na conta.');
  l.builds.push({ id: uid(), t: t, cost: B.cost, value: B.cost * 0.85, start: S.day, done: S.day + B.days, ready: false });
  S.stats.spent += B.cost;
  log('Obra iniciada: ' + B.n + ' em ' + l.city, -B.cost, 'land');
  return R(true, 'Obra iniciada! Fica pronta em ' + B.days + ' dias.');
}
function demolish(landId, bid) {
  const l = S.lands.find(function (x) { return x.id === landId; });
  const b = l.builds.find(function (x) { return x.id === bid; });
  if (b.ready && BUILD[b.t].vagas && vehicles().length > garageCap() - BUILD[b.t].vagas) return R(false, 'Seus veículos ficariam sem vaga.');
  l.builds.splice(l.builds.indexOf(b), 1);
  log('Demoliu ' + BUILD[b.t].n, 0, 'land');
  return R(true, 'Demolido.');
}
function sellLand(id) {
  const l = S.lands.find(function (x) { return x.id === id; });
  const vg = l.builds.reduce(function (s, b) { return s + (b.ready ? BUILD[b.t].vagas || 0 : 0); }, 0);
  if (vg && vehicles().length > garageCap() - vg) return R(false, 'Seus veículos ficariam sem vaga.');
  const v = landValue(l) * 0.9;
  S.lands.splice(S.lands.indexOf(l), 1); S.conta += v;
  log('Vendeu terreno em ' + l.city, v, 'sell');
  return R(true, 'Vendido por ' + short(v));
}

/* ---------- tempo ---------- */
const HOOKS = { day: null, month: null, event: null, built: null };

function endDay() {
  S.day++;
  S.lands.forEach(function (l) {
    l.builds.forEach(function (b) {
      if (!b.ready && S.day >= b.done) { b.ready = true; log('Obra concluída: ' + BUILD[b.t].n + ' (' + l.city + ')', 0, 'land'); if (HOOKS.built) HOOKS.built(b, l); }
    });
  });
  if (S.day % S.cfg.monthDays === 0) endMonth();
  if (S.cfg.events && !S.events.length && Math.random() < 0.12) { const e = genEvent(); if (e) { S.events.push(e); if (HOOKS.event) HOOKS.event(e); } }
  if (HOOKS.day) HOOKS.day();
}

function endMonth() {
  const before = netWorth();
  const rep = { m: month() - 1, yields: 0, tax: 0, inc: 0, out: 0, costs: 0, redeemed: 0, notes: [] };
  S._closing = true; S._closeM = rep.m; S._closeD = S.day - 1;
  rep.auto = 0;
  // rendimentos das aplicacoes (cada uma reinveste ou saca sozinha)
  (S.pos || []).forEach(function (p) {
    if (p.bal <= 0) return;
    const I = INV[p.prod], nm = prodName(p.bank, p.prod) + ' · ' + BANKS[p.bank].short;
    const g = p.bal * (posRate(p) / 100 + (I.vol ? gauss() * I.vol / 100 : 0));
    p.earned = (p.earned || 0) + g; p.last = g; rep.yields += g;
    if (g < 0) { p.bal = Math.max(0, p.bal + g); rep.notes.push(nm + ' caiu este mês (' + short(g) + '). Renda variável oscila; renda fixa e cofrinhos nunca caem.'); log(nm + ' caiu no mês', g, 'yield'); return; }
    if (p.mode === 'withdraw') {
      const tax = g * irOf(p.prod), net = g - tax;
      bankAdd(p.dest || p.bank, net); S.stats.taxes += tax; rep.tax += tax; rep.auto += net; p.paid = (p.paid || 0) + net;
      log('Rendimento ' + nm + ' → ' + srcName(p.dest || p.bank) + (tax > 0 ? ' (IR ' + short(tax) + ')' : ''), net, 'yield');
    } else { p.bal += g; log('Rendeu ' + nm + ' (reinvestido)', g, 'yield'); }
  });
  (S.boxes || []).forEach(function (b) {
    if (b.bal <= 0) return;
    const g = b.bal * S.rates[b.bank] / 100; b.earned = (b.earned || 0) + g; rep.yields += g;
    if (b.mode === 'withdraw') {
      const tax = g * irOf('box'), net = g - tax;
      bankAdd(b.dest || b.bank, net); S.stats.taxes += tax; rep.tax += tax; rep.auto += net;
      log('Rendimento ' + BANKS[b.bank].box.toLowerCase() + ' "' + b.name + '" → ' + srcName(b.dest || b.bank), net, 'yield');
    } else { b.bal += g; log('Rendeu ' + BANKS[b.bank].box.toLowerCase() + ' "' + b.name + '"', g, 'yield'); }
  });
  // resgates agendados caem agora; o que foi aplicado no mes destrava
  (S.pos || []).forEach(function (p) {
    const v = Math.min(p.out || 0, p.bal);
    if (v > 0) { const t0 = S.stats.taxes, got = posPay(p, v, p.outTo || p.bank); rep.redeemed += got; rep.tax += S.stats.taxes - t0; log('Resgate de ' + prodName(p.bank, p.prod) + ' caiu em ' + srcName(p.outTo || p.bank), got, 'move'); }
    p.out = 0; p.lock = 0;
  });
  S.pos = (S.pos || []).filter(function (p) { return p.bal > 0.5 || p.mode === 'withdraw' && p.keep; });
  (S.boxes || []).forEach(function (b) {
    const v = Math.min(b.out || 0, b.bal);
    if (v > 0) { const t0 = S.stats.taxes, got = boxPay(b, v); rep.redeemed += got; rep.tax += S.stats.taxes - t0; log(BANKS[b.bank].box + ' "' + b.name + '" resgatado', got, 'move'); }
    b.out = 0; b.lock = 0;
  });
  // negócios (cada um vende, paga equipe, contas e imposto: veja biz.js)
  bizMonth(rep);
  // custos dos bens
  rep.costs = assetCosts();
  if (rep.costs > 0) {
    if (!chargeAuto(rep.costs)) { S.conta -= rep.costs; rep.notes.push('Conta no vermelho pagando IPVA/IPTU/manutenção!'); }
    log('IPVA, IPTU e manutenção dos bens', -rep.costs, 'cost');
  }
  // assinaturas: Pix automatico do banco escolhido
  rep.subs = 0;
  (S.subs || []).forEach(function (x) {
    if (!x.on) return;
    const X = SUBS[x.sid];
    if (charge(X.p, x.bank)) { x.paid += X.p; rep.subs += X.p; S.stats.spent += X.p; log('Assinatura ' + X.n + ' · Pix automático ' + BANKS[x.bank].short, -X.p, 'sub'); }
    else { x.on = false; rep.notes.push('Pix automático de ' + X.n + ' falhou: sem saldo no ' + BANKS[x.bank].n + '. Assinatura pausada.'); log('Pix automático de ' + X.n + ' falhou (sem saldo)', 0, 'sub'); }
  });
  // pix mensais e salarios
  S.people.forEach(function (p) {
    const v = (p.mesada || 0) + (p.salario || 0);
    if (!v) return;
    if (chargeAuto(v, p.payBank)) {
      p.received += v; S.stats.given += v; rep.out += v; pGive(p, v);
      p.happy = Math.min(100, p.happy + 4);
      if (p.mesada) { giftLog(p, 'Pix mensal', p.mesada); log('Pix automático para ' + p.name, -p.mesada, 'auto'); }
      if (p.salario) log('Salário de ' + p.name + ' (' + (p.role || 'funcionário') + ')', -p.salario, 'salary');
    } else { rep.notes.push('Sem saldo para pagar ' + p.name + '. Pagamentos cancelados.'); p.mesada = 0; p.salario = 0; p.role = null; p.happy = Math.max(0, p.happy - 30); }
  });
  // cada pessoa: rende, paga a vida e decide compras sozinha (IA)
  peopleMonth(rep);
  // felicidade cai um pouco
  S.people.forEach(function (p) { if (!p.mesada && !p.salario) p.happy = Math.max(0, p.happy - 3); });
  // valorizacao / depreciacao
  const av0 = assetsValue();
  S.assets.forEach(function (a) { const K = KINDS[a.kind]; if (K && K.dep) a.value = Math.max(a.paid * 0.05, a.value * (1 + K.dep)); });
  S.lands.forEach(function (l) { l.value *= 1.005; l.builds.forEach(function (b) { if (b.ready) b.value *= 1.002; }); });
  rep.dep = assetsValue() - av0;
  // fiscalizacao de laranjas
  laranjas().forEach(function (x) {
    const o = x.o, v = regValue(x.t, o), who = person(o.reg);
    if (Math.random() < 0.03) {
      const fine = v * 0.2;
      chargeAuto(fine) || (S.conta -= fine);
      S.stats.fines += fine; o.reg = null;
      rep.notes.push('Receita Federal pegou o laranja (' + (who ? who.name : '?') + ')! Multa de ' + short(fine) + '.');
      log('Multa da Receita: bem em nome de laranja', -fine, 'fine');
    } else if (who && who.group !== 'familia' && who.happy < 35 && Math.random() < 0.15) {
      o.owner = o.reg;
      rep.notes.push((who.name) + ' estava insatisfeito(a) e ficou com ' + (o.name || 'seu terreno') + ' que estava no nome dele(a)!');
      log(who.name + ' ficou com um bem seu (laranja)', 0, 'fine');
    }
  });
  // negócios com amigos
  S.deals = S.deals.filter(function (d) {
    if (S.day < d.until) return true;
    const ret = d.amt * d.mult;
    S.conta += ret; S.stats.income += Math.max(0, ret - d.amt);
    rep.notes.push('Negócio com ' + d.who + ': ' + (d.mult >= 1 ? 'deu certo! Voltou ' + short(ret) : d.mult > 0 ? 'deu mais ou menos. Voltou ' + short(ret) : 'faliu. Você perdeu ' + short(d.amt)));
    log('Negócio com ' + d.who, ret, 'deal');
    return false;
  });
  rep.nw = netWorth(); rep.delta = rep.nw - before;
  S.hist.push({ m: rep.m, nw: rep.nw, liq: liquid() });
  if (S.hist.length > 240) S.hist.shift();
  S.stats.invGain += rep.yields;
  S.lastMonth = rep;
  log('Fechamento do mês ' + rep.m + ': rendeu ' + short(rep.yields + rep.inc), 0, 'month');
  S._closing = false;
  if (HOOKS.month) HOOKS.month(rep);
}

/* ---------- eventos aleatorios ---------- */
const ASK_REASONS = [
  ['quitar o aluguel atrasado', 3e3, 15e3], ['trocar de carro', 40e3, 150e3], ['pagar uma cirurgia', 20e3, 120e3],
  ['abrir um salão de beleza', 50e3, 200e3], ['fazer intercâmbio', 60e3, 180e3], ['pagar a festa de 15 anos da filha', 30e3, 90e3],
  ['quitar o cartão de crédito', 5e3, 40e3], ['dar entrada numa casa', 80e3, 300e3], ['comprar uma moto pra trabalhar', 15e3, 30e3],
];
function genEvent() {
  const r = Math.random();
  const ppl = S.people.filter(function (p) { return true; });
  if (r < 0.22) {
    const fake = pick(['sua mãe', 'sua irmã', 'seu primo', 'seu pai']), gamt = Math.round(rnd(3, 25)) * 1000;
    return { id: uid(), type: 'golpe', title: 'Número desconhecido', icon: 'chat',
      text: '"Oi, aqui é ' + fake + ', troquei de número! Tô numa emergência, me faz um Pix de ' + short(gamt) + ' agora?"',
      amt: gamt };
  }
  if (false) {
    const amt = Math.round(rnd(5, 60)) * 1000;
    return { id: uid(), type: 'primo', title: 'Parente que você nem conhecia', icon: 'users',
      text: 'Um "primo de terceiro grau" apareceu dizendo que sempre te amou e pediu ' + short(amt) + '.', amt: amt, nm: pick(['Josivaldo', 'Creuza', 'Edileusa', 'Valdisney', 'Rosicleide', 'Gilmar']) };
  }
  const fr = ppl.filter(function (p) { return p.group !== 'familia'; });
  if (!fr.length) return null;
  const p = pick(fr);
  if (r < 0.55) {
    const amt = Math.round(rnd(1, 20)) * 25000;
    return { id: uid(), type: 'deal', pid: p.id, title: p.name + ' tem uma ideia de negócio', icon: 'briefcase',
      text: p.name + ' quer abrir ' + pick(['uma hamburgueria', 'uma loja de roupas', 'um app de delivery', 'uma marca de açaí', 'uma barbearia', 'uma criacao de tilápia']) + ' e pede ' + short(amt) + ' de investimento. Pode dar lucro... ou não.', amt: amt };
  }
  return null;
  return { id: uid(), type: 'ask', pid: p.id, title: p.name + ' pediu ajuda', icon: 'hand', text: p.name + ' (' + p.rel + ') pediu ' + short(amt) + ' para ' + rs[0] + '.', amt: amt };
}
function resolveEvent(e, yes) {
  S.events = S.events.filter(function (x) { return x.id !== e.id; });
  if (e.type === 'golpe') {
    if (!yes) { log('Escapou de um golpe do Pix', 0, 'event'); return R(true, 'Boa! Era golpe. Nunca faça Pix sem confirmar por ligação.'); }
    if (!chargeAuto(e.amt)) return R(false, 'Sem saldo... ainda bem.');
    S.stats.scams += e.amt; log('Caiu no golpe do Pix', -e.amt, 'fine');
    return R(false, 'Era golpe! Você perdeu ' + short(e.amt) + '.');
  }
  if (e.type === 'primo') {
    if (!yes) return R(true, 'Você ignorou o primo. Ele postou indireta no Facebook.');
    const p = addPerson({ name: e.nm, rel: 'Primo distante', group: 'familia' });
    return pix(p.id, e.amt, 'conta');
  }
  const p = person(e.pid);
  if (!p) return R(true, 'Ok.');
  if (!yes) { p.happy = Math.max(0, p.happy - 15); return R(true, p.name + ' ficou chateado(a).'); }
  if (e.type === 'ask') return pix(p.id, e.amt, 'conta');
  if (e.type === 'deal') {
    if (!chargeAuto(e.amt)) return R(false, 'Saldo insuficiente.');
    const roll = Math.random();
    const mult = roll < 0.35 ? rnd(1.5, 3) : roll < 0.7 ? rnd(0.3, 1) : 0;
    S.deals.push({ who: p.name, amt: e.amt, mult: mult, until: S.day + S.cfg.monthDays * Math.round(rnd(2, 4)) });
    p.happy = Math.min(100, p.happy + 20);
    log('Investiu no negócio de ' + p.name, -e.amt, 'deal');
    return R(true, 'Você virou sócio(a) de ' + p.name + '! Resultado em alguns meses.');
  }
  return R(true, 'Ok.');
}

/* ---------- projecao (simulador) ---------- */
function project(months, extraMonthly) {
  const inv = {}, rk = {}, irk = {};
  (S.pos || []).forEach(function (p) { inv[p.id] = p.bal; rk[p.id] = posRate(p); irk[p.id] = irOf(p.prod); });
  (S.boxes || []).forEach(function (b) { inv['b_' + b.id] = b.bal; rk['b_' + b.id] = S.rates[b.bank]; irk['b_' + b.id] = irOf('box'); });
  let conta = cashFree();
  const assets = S.assets.filter(mine).map(function (a) { return { v: a.value, k: a.kind }; });
  let landV = S.lands.filter(function (l) { return !l.owner; }).reduce(function (s, l) { return s + landValue(l); }, 0);
  const inc = businessIncome(), rec = recurringOut() + subsMonthly() + (extraMonthly || 0);
  const out = [];
  let totY = 0, totC = 0, broke = null;
  for (let m = 1; m <= months; m++) {
    let y = 0;
    for (const k in inv) { const g = inv[k] * rk[k] / 100; const n = g * (1 - irk[k]); inv[k] += n; y += n; }
    let costs = rec + landV * 0.001;
    assets.forEach(function (a) { costs += a.v * ((KINDS[a.k] || {}).cost || 0); });
    conta += inc - costs;
    if (conta < 0) {
      let need = -conta;
      for (const k in inv) { const t = Math.min(inv[k], need); inv[k] -= t; need -= t; }
      conta = -need;
      if (need > 0 && broke == null) broke = m;
    }
    assets.forEach(function (a) { const K = KINDS[a.k]; if (K && K.dep) a.v *= (1 + K.dep); });
    landV *= 1.005;
    totY += y + inc; totC += costs;
    let iv = 0; for (const k in inv) iv += inv[k];
    out.push(conta + iv + landV + assets.reduce(function (s, a) { return s + a.v; }, 0));
  }
  return { series: out, yields: totY, costs: totC, broke: broke };
}

/* ---------- sacola (carrinho) ---------- */
function cartCount() { return S.cart.reduce(function (s, l) { return s + l.q; }, 0); }
function cartTotal() { return S.cart.reduce(function (s, l) { return s + price(ITEMS[l.id]) * l.q; }, 0); }
function cartAdd(id, q) {
  const l = S.cart.find(function (x) { return x.id === id; });
  if (l) l.q += q || 1; else S.cart.push({ id: id, q: q || 1 });
}
function cartSet(id, q) {
  const l = S.cart.find(function (x) { return x.id === id; });
  if (!l) return;
  l.q = Math.max(0, Math.min(999, q));
  if (!l.q) S.cart.splice(S.cart.indexOf(l), 1);
}
function checkout(opt) {
  let n = 0, spent = 0;
  const fails = [];
  S.cart.slice().forEach(function (l) {
    while (l.q > 0) {
      const p = price(ITEMS[l.id]);
      const r = buy(l.id, opt);
      if (!r.ok) { fails.push(ITEMS[l.id].name + ': ' + r.msg); break; }
      n++; spent += p; l.q--;
    }
    if (!l.q) S.cart.splice(S.cart.indexOf(l), 1);
  });
  return { ok: !fails.length, n: n, spent: spent, msg: fails.length ? 'Ficou na sacola: ' + fails.join(' · ') : n + ' itens comprados por ' + short(spent) + '!' };
}

/* ---------- familia: geracoes, parentesco e presentes ---------- */
const REL_GEN = {
  'Bisavó': -3, 'Bisavô': -3, 'Avó': -2, 'Avô': -2, 'Tia-avó': -2, 'Tio-avô': -2,
  'Mãe': -1, 'Pai': -1, 'Tia': -1, 'Tio': -1, 'Sogra': -1, 'Sogro': -1, 'Madrinha': -1, 'Padrinho': -1, 'Madrasta': -1, 'Padrasto': -1,
  'Filha': 1, 'Filho': 1, 'Sobrinha': 1, 'Sobrinho': 1, 'Nora': 1, 'Genro': 1, 'Afilhada': 1, 'Afilhado': 1, 'Neta': 2, 'Neto': 2,
};
function personGen(p) {
  if (p.parent) { const pa = person(p.parent); if (pa) return (pa.gen != null ? pa.gen : personGen(pa)) + 1; }
  if (p.spouse) { const sp = person(p.spouse); if (sp && sp.gen != null) return sp.gen; }
  if (p.group !== 'familia') return 0;
  return REL_GEN[p.rel] != null ? REL_GEN[p.rel] : 0;
}
function giftLog(p, what, v) { p.gifts = p.gifts || []; p.gifts.unshift({ d: S.day, m: month(), t: what, v: v }); if (p.gifts.length > 150) p.gifts.length = 150; }
/* nome da relacao com VOCE de um parente de alguem */
const REL_HOW = {
  filho:  { f: 'Filha', m: 'Filho', map: { 'Tia': ['Prima', 'Primo'], 'Tio': ['Prima', 'Primo'], 'Irmã': ['Sobrinha', 'Sobrinho'], 'Irmão': ['Sobrinha', 'Sobrinho'], 'Filha': ['Neta', 'Neto'], 'Filho': ['Neta', 'Neto'], 'Mãe': ['Irmã', 'Irmão'], 'Pai': ['Irmã', 'Irmão'], 'Avó': ['Tia', 'Tio'], 'Avô': ['Tia', 'Tio'], 'Prima': ['Prima de 2º grau', 'Primo de 2º grau'], 'Primo': ['Prima de 2º grau', 'Primo de 2º grau'], 'Esposa': ['Filha', 'Filho'], 'Marido': ['Filha', 'Filho'], 'Sobrinha': ['Sobrinha-neta', 'Sobrinho-neto'], 'Sobrinho': ['Sobrinha-neta', 'Sobrinho-neto'], 'Tia-avó': ['Tia', 'Tio'], 'Tio-avô': ['Tia', 'Tio'] } },
  conj:   { f: 'Esposa', m: 'Marido', map: { 'Tia': ['Tia', 'Tio'], 'Tio': ['Tia', 'Tio'], 'Irmã': ['Cunhada', 'Cunhado'], 'Irmão': ['Cunhada', 'Cunhado'], 'Filha': ['Nora', 'Genro'], 'Filho': ['Nora', 'Genro'], 'Mãe': ['Madrasta', 'Pai'], 'Pai': ['Mãe', 'Padrasto'], 'Avó': ['Avó', 'Avô'], 'Avô': ['Avó', 'Avô'] } },
  pai:    { f: 'Mãe', m: 'Pai', map: { 'Mãe': ['Avó', 'Avô'], 'Pai': ['Avó', 'Avô'], 'Tia': ['Avó', 'Avô'], 'Tio': ['Avó', 'Avô'], 'Irmã': ['Mãe', 'Pai'], 'Irmão': ['Mãe', 'Pai'], 'Prima': ['Tia', 'Tio'], 'Primo': ['Tia', 'Tio'], 'Avó': ['Bisavó', 'Bisavô'], 'Avô': ['Bisavó', 'Bisavô'], 'Esposa': ['Sogra', 'Sogro'], 'Marido': ['Sogra', 'Sogro'], 'Sobrinha': ['Irmã', 'Irmão'], 'Sobrinho': ['Irmã', 'Irmão'] } },
  irmao:  { f: 'Irmã', m: 'Irmão', map: { 'Mãe': ['Tia', 'Tio'], 'Pai': ['Tia', 'Tio'], 'Tia': ['Tia', 'Tio'], 'Tio': ['Tia', 'Tio'], 'Avó': ['Tia-avó', 'Tio-avô'], 'Avô': ['Tia-avó', 'Tio-avô'], 'Prima': ['Prima', 'Primo'], 'Primo': ['Prima', 'Primo'], 'Irmã': ['Irmã', 'Irmão'], 'Irmão': ['Irmã', 'Irmão'], 'Filha': ['Filha', 'Filho'], 'Filho': ['Filha', 'Filho'], 'Sobrinha': ['Sobrinha', 'Sobrinho'], 'Sobrinho': ['Sobrinha', 'Sobrinho'] } },
};
function relFor(base, how, fem) {
  const H = REL_HOW[how], i = fem ? 0 : 1;
  if (base.group === 'familia' && H.map[base.rel]) return H.map[base.rel][i];
  const word = fem ? H.f : H.m;
  return word + (base.group === 'familia' ? ' de ' : ' de ') + base.name;
}
function addRelative(baseId, how, fem, name) {
  const b = person(baseId); if (!b) return null;
  const group = b.group === 'familia' ? 'familia' : 'amigofam';
  const rel = relFor(b, how, fem);
  const o = { name: name || rel, rel: rel, group: group };
  if (how === 'filho') { o.parent = b.id; o.parent2 = b.spouse || null; o.gen = b.gen + 1; }
  if (how === 'conj') { o.spouse = b.id; o.gen = b.gen; }
  if (how === 'irmao') { o.parent = b.parent; o.parent2 = b.parent2; o.sib = b.parent ? null : b.id; o.gen = b.gen; }
  if (how === 'pai') { o.gen = b.gen - 1; }
  const p = addPerson(o);
  if (how === 'pai') {
    if (!b.parent) b.parent = p.id; else if (!b.parent2) b.parent2 = p.id;
    // os irmaos de b tambem sao filhos
    S.people.forEach(function (x) { if (x !== b && x.sib === b.id) { if (!x.parent) x.parent = p.id; else if (!x.parent2) x.parent2 = p.id; } });
    if (b.parent2 === p.id && person(b.parent) && !person(b.parent).spouse) { person(b.parent).spouse = p.id; p.spouse = b.parent; }
  }
  if (how === 'filho' && b.spouse) { /* ja ligado aos dois */ }
  return p;
}
function setParents(id, p1, p2) {
  const p = person(id); p.parent = p1 || null; p.parent2 = (p2 && p2 !== p1) ? p2 : null;
  if (p.parent && p.parent2) { const a = person(p.parent), b = person(p.parent2); if (a && b && !a.spouse && !b.spouse) { a.spouse = b.id; b.spouse = a.id; } }
  if (p.parent) { p.gen = person(p.parent).gen + 1; S.people.forEach(function (c) { if (c.parent === p.id || c.parent2 === p.id) c.gen = p.gen + 1; }); }
}
function setSpouse(id, sid) {
  const p = person(id);
  if (p.spouse) { const o = person(p.spouse); if (o) o.spouse = null; }
  p.spouse = sid || null;
  if (sid) { const o = person(sid); if (o.spouse && o.spouse !== id) { const x = person(o.spouse); if (x) x.spouse = null; } o.spouse = id; }
}
/* presentes: pegar de volta ou passar para outra pessoa */
function takeBack(assetId) {
  const a = S.assets.find(function (x) { return x.id === assetId; }); if (!a || !a.owner) return R(false, 'Esse bem já é seu.');
  if (KINDS[a.kind].vehicle && vehicles().length + 1 > garageCap()) return R(false, 'Sem vaga na sua garagem para trazer de volta.');
  const p = person(a.owner);
  if (p) { p.happy = Math.max(0, p.happy - 25); giftLog(p, 'Devolveu ' + a.name, -a.value); }
  a.owner = null; a.reg = null;
  log('Pegou de volta: ' + a.name + (p ? ' (de ' + p.name + ')' : ''), 0, 'gift');
  return R(true, a.name + ' voltou para você.' + (p ? ' ' + p.name + ' não gostou muito...' : ''));
}
function moveGift(assetId, toId) {
  const a = S.assets.find(function (x) { return x.id === assetId; }); const to = person(toId);
  if (!a || !to) return R(false, 'Ops.');
  const from = person(a.owner);
  if (from) { from.happy = Math.max(0, from.happy - 20); giftLog(from, 'Passou ' + a.name + ' para ' + to.name, -a.value); }
  a.owner = to.id; a.reg = to.id; to.received += a.value; to.happy = Math.min(100, to.happy + happyGain(a.value)); giftLog(to, a.name, a.value);
  log(a.name + ' agora é de ' + to.name, 0, 'gift');
  return R(true, a.name + ' agora é de ' + to.name + '!');
}
/* familia do dono do app: vem do pacote decifrado no login (fica so no aparelho do dono) */
function seedOwnerFamily() {
  S.people = [];
  let fam = null;
  try { fam = JSON.parse(localStorage.getItem('bilhao_ownfam') || 'null'); } catch (e) { fam = null; }
  if (!Array.isArray(fam)) return;
  const made = [];
  fam.forEach(function (f) {
    const x = { name: f[0], rel: f[1], group: f[2] === 'a' ? 'amigo' : 'familia' };
    if (f[3] >= 0 && made[f[3]]) x.spouse = made[f[3]].id;
    if (f[4] >= 0 && made[f[4]]) x.parent = made[f[4]].id;
    if (f[5] >= 0 && made[f[5]]) x.parent2 = made[f[5]].id;
    made.push(addPerson(x));
  });
  autoLinkFamily();
  S.log = [];
}

/* ---------- tres bancos (ficticios) ---------- */
const BANKS = {
  roxo:  { n: 'Roxo Bank', short: 'Roxo', f: 'conta', pay: 'conta', c: '#8a3ffc', c2: '#5b16c9', ic: 'bank', box: 'Caixinha', boxes: 'Caixinhas', cdb: 1.0, prods: ['cdb', 'tesouro', 'acoes', 'cripto'] },
  verde: { n: 'VerdePay', short: 'VerdePay', f: 'conta2', pay: 'conta2', c: '#16c784', c2: '#0a8f5c', ic: 'wallet', box: 'Cofrinho', boxes: 'Cofrinhos', cdb: 1.02, prods: ['cdb', 'cripto'] },
  ipe:   { n: 'Banco Ipê', short: 'Ipê', f: 'conta3', pay: 'conta3', c: '#f5c400', c2: '#1d3f9a', ic: 'landmark', box: 'Reserva', boxes: 'Reservas', cdb: 0.98, prods: ['poup', 'cdb', 'tesouro', 'acoes'] },
};
const BANK_IDS = ['roxo', 'verde', 'ipe'];
function srcOf(k) { return k === 'cash' ? 'cash' : k === 'conta2' ? 'verde' : k === 'conta3' ? 'ipe' : BANKS[k] ? k : 'roxo'; }
function srcName(k) { k = srcOf(k); return k === 'cash' ? 'dinheiro na mão' : BANKS[k].n; }
function bankBal(bank) { bank = srcOf(bank); return bank === 'cash' ? S.cash : (S[BANKS[bank].f] || 0); }
function bankAdd(bank, v) { bank = srcOf(bank); if (bank === 'cash') S.cash += v; else S[BANKS[bank].f] = (S[BANKS[bank].f] || 0) + v; }
function cdiPct(bank) { return Math.round(S.rates[bank] / S.rates.cdb * 100); }
function transferBank(from, to, v) {
  if (from === to) return R(false, 'Escolha bancos diferentes.');
  if (!(v > 0) || bankBal(from) + 1e-6 < v) return R(false, 'Saldo insuficiente no ' + BANKS[from].n + '.');
  bankAdd(from, -v); bankAdd(to, v);
  log('Transferência ' + BANKS[from].short + ' → ' + BANKS[to].short + ': ' + short(v), 0, 'move');
  return R(true, short(v) + ' transferido para o ' + BANKS[to].n + '. Na hora e sem taxa.');
}
/* cofrinhos / caixinhas: rendem todo mes, nunca caem. Mesma regra: guardou, fica travado ate o fechamento */
function boxCreate(bank, name, goal, icon, color) {
  const b = { id: uid(), bank: bank, name: name, goal: goal || 0, icon: icon || 'coin', color: color || BANKS[bank].c, bal: 0, base: 0, lock: 0, out: 0, earned: 0, day: S.day, mode: 'reinvest', dest: bank };
  S.boxes.push(b); log(BANKS[bank].box + ' "' + name + '" criado', 0, 'move'); return b;
}
function boxPut(id, v, src) {
  const b = S.boxes.find(function (x) { return x.id === id; });
  src = src || (b && b.bank);
  if (!b || !(v > 0)) return R(false, 'Digite um valor.');
  if (bankBal(src) + 1e-6 < v) return R(false, 'Saldo insuficiente em ' + srcName(src) + '.');
  bankAdd(src, -v); b.bal += v; b.base += v; b.lock += v;
  log('Guardou no ' + BANKS[b.bank].box.toLowerCase() + ' "' + b.name + '"', 0, 'move');
  return R(true, short(v) + ' guardado em "' + b.name + '". Rende ' + cdiPct(b.bank) + '% do CDI e fica travado até o fim do mês.');
}
function boxFree(b) { return Math.max(0, b.bal - (b.lock || 0) - (b.out || 0)); }
function boxTake(id, v) {
  const b = S.boxes.find(function (x) { return x.id === id; });
  const av = b ? boxFree(b) : 0;
  if (!(v > 0)) return R(false, 'Valor inválido.');
  if (av <= 0) return R(false, b && b.lock ? 'O que você guardou este mês fica travado até o fechamento.' : 'Nada disponível para resgatar.');
  v = Math.min(v, av); b.out = (b.out || 0) + v;
  return R(true, 'Resgate de ' + short(v) + ' agendado. Cai no ' + BANKS[b.bank].n + ' no fim do mês (' + daysToClose() + ' dia' + (daysToClose() > 1 ? 's' : '') + ').');
}
function boxPay(b, v) {
  v = Math.min(v, b.bal); if (v <= 0) return 0;
  const profitShare = b.bal > 0 ? Math.max(0, (b.bal - Math.min(b.base, b.bal)) / b.bal) : 0;
  const tax = v * profitShare * irOf('box');
  b.base = Math.max(0, b.base - v * (Math.min(b.base, b.bal) / b.bal));
  b.bal -= v; bankAdd(b.bank, v - tax); S.stats.taxes += tax;
  if (tax > 0) log('IR sobre o lucro · ' + b.name, -tax, 'tax');
  return v - tax;
}
function boxDelete(id) {
  const b = S.boxes.find(function (x) { return x.id === id; });
  if (!b) return R(false, 'Ops.');
  if (b.bal > 0.5) return R(false, 'Resgate tudo antes de apagar.');
  S.boxes = S.boxes.filter(function (x) { return x !== b; });
  return R(true, BANKS[b.bank].box + ' apagado.');
}

/* ---------- familia: liga sozinho avo -> mae/tios e mae -> irmaos ---------- */
function autoLinkFamily() {
  const F = S.people.filter(function (p) { return p.group === 'familia'; });
  const elder = F.filter(function (p) { return (p.rel === 'Avó' || p.rel === 'Avô') && !p.noAuto; });
  const g1 = F.filter(function (p) { return ['Mãe', 'Pai', 'Tia', 'Tio'].indexOf(p.rel) >= 0; });
  if (elder.length) {
    const a = elder[0], a2 = a.spouse && person(a.spouse) && elder.indexOf(person(a.spouse)) >= 0 ? a.spouse : (elder[1] && !elder[1].spouse ? null : null);
    g1.forEach(function (p) {
      if (p.parent || p.noAuto) return;
      const sp = p.spouse && person(p.spouse);
      if (sp && (sp.parent || g1.indexOf(sp) < g1.indexOf(p))) return; // quem casou com tio/tia nao vira filho da avo
      p.parent = a.id; p.parent2 = a2 || null; p.gen = a.gen + 1;
    });
  }
  const mom = F.find(function (p) { return p.rel === 'Mãe' || p.rel === 'Pai'; });
  if (mom) {
    const dad = mom.spouse && person(mom.spouse) ? mom.spouse : null;
    F.forEach(function (p) { if ((p.rel === 'Irmão' || p.rel === 'Irmã') && !p.parent && !p.noAuto) { p.parent = mom.id; p.parent2 = dad; p.gen = mom.gen + 1; } });
  }
}

/* ---------- rendimento offline ---------- */
// cada 10 min fora = 1 dia do jogo (no maximo PREFS.offMax meses). Roda sem popups e devolve um resumo
function offlineCatchUp(maxMonths, minPerDay) {
  if (!S || !S.started || !S.lastSeen) return null;
  const away = Date.now() - S.lastSeen;
  const days = Math.min(Math.floor(away / ((minPerDay || 10) * 60000)), (maxMonths || 3) * S.cfg.monthDays);
  if (days < 1) return null;
  const h = { day: HOOKS.day, month: HOOKS.month, event: HOOKS.event, built: HOOKS.built };
  HOOKS.day = HOOKS.month = HOOKS.event = HOOKS.built = null;
  const ev = S.cfg.events; S.cfg.events = false;
  const before = { nw: netWorth(), cash: cashFree(), inv: invested(), stats: Object.assign({}, S.stats) };
  let months = 0, yields = 0, paid = 0;
  for (let i = 0; i < days; i++) { const m0 = month(); endDay(); if (month() !== m0 && S.lastMonth) { months++; yields += S.lastMonth.yields + S.lastMonth.inc; paid += S.lastMonth.costs + S.lastMonth.out; } }
  S.cfg.events = ev; Object.assign(HOOKS, h);
  S.lastSeen = Date.now();
  return { away: away, days: days, months: months, yields: yields, paid: paid, nw: netWorth() - before.nw, invNow: invested() };
}
