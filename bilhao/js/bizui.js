'use strict';
/* v1.6: telas de gestao dos negocios (minigame de empresa e fabrica) e abrir negocio para alguem */

function bars(hist, h) {
  hist = (hist || []).slice(-12); h = h || 54;
  if (!hist.length) return '<div class="bz-empty">' + ic('chart') + 'O gráfico aparece depois do primeiro fechamento de mês.</div>';
  const mx = Math.max.apply(null, hist.map(function (v) { return Math.abs(v); }).concat([1])), bw = 100 / hist.length;
  return '<svg class="bz-bars" viewBox="0 0 100 ' + h + '" preserveAspectRatio="none">' + hist.map(function (v, i) {
    const hh = Math.max(1.5, Math.abs(v) / mx * (h - 6)), y = v >= 0 ? h - hh : h - 1.5;
    return '<rect x="' + (i * bw + bw * 0.15).toFixed(2) + '" y="' + y.toFixed(2) + '" width="' + (bw * 0.7).toFixed(2) + '" height="' + hh.toFixed(2) + '" rx="1.2" class="' + (v >= 0 ? 'up' : 'down') + (i === hist.length - 1 ? ' last' : '') + '"/>';
  }).join('') + '</svg>';
}
function spark(vals, c) {
  vals = (vals || []).slice(-24);
  if (vals.length < 2) return '';
  const mn = Math.min.apply(null, vals), mx = Math.max.apply(null, vals), r = mx - mn || 1;
  const pts = vals.map(function (v, i) { return (i / (vals.length - 1) * 100).toFixed(1) + ',' + (38 - (v - mn) / r * 34).toFixed(1); }).join(' ');
  return '<svg class="pp-spark" viewBox="0 0 100 40" preserveAspectRatio="none"><polyline points="0,40 ' + pts + ' 100,40" fill="' + c + '" fill-opacity=".16" stroke="none"/><polyline points="' + pts + '" fill="none" stroke="' + c + '" stroke-width="1.6" vector-effect="non-scaling-stroke"/></svg>';
}
function qtyTxt(q) { return q >= 1e6 ? (q / 1e6).toFixed(1).replace('.', ',') + ' mi' : q >= 1e4 ? Math.round(q / 1e3) + ' mil' : fmtInt(Math.round(q)); }
function seg(name, opts, cur, extra) { return '<div class="seg wide bz-seg">' + opts.map(function (o, i) { return '<button class="' + (i === cur ? 'on' : '') + '" data-' + name + '="' + i + '">' + o.n + '</button>'; }).join('') + '</div>' + (extra || ''); }

function openBiz(key) {
  let r = bizRef(key); if (!r) return;
  const d0 = bzDef(r), who = r.pb ? r.p.name : r.owner ? pname(r.owner) : null;
  const w = sheet({ title: r.c ? esc(r.c.name) : d0.n, sub: r.c ? d0.n + ' · ' + esc(r.c.city) : (r.pb ? 'Negócio de ' + esc(who) : (r.l.city + (who ? ' · de ' + esc(who) : ' · seu'))), icon: d0.ic, color: d0.c, cls: 'tall bz', pause: true, body: '' });
  function draw() {
    r = bizRef(key); if (!r) return closeSheet(w);
    const o = bzObj(r), d = bzDef(r), m = bzM(o), c = bzCalc(d, m, {}), costs = c.cogs + c.staff + c.fixed + c.mkt + c.tax + (c.mgr || 0);
    const margin = c.rev ? c.profit / c.rev * 100 : 0;
    const mineShare = r.pb ? (r.pb.share || 0) : 100;
    let h = '<section class="bz-hero" style="--c:' + d.c + '"><small>Lucro previsto por mês</small><div class="bk-amt ' + (c.profit >= 0 ? '' : 'neg') + ' hv">' + (c.profit >= 0 ? '+' : '−') + money(Math.abs(c.profit)) + '</div>' +
      '<div class="iv-kpis"><span><small>' + ic('trend') + 'Vende</small><b class="hv">' + short(c.rev) + '</b></span><span><small>' + ic('cart') + 'Gasta</small><b class="down hv">' + short(costs) + '</b></span><span><small>Margem</small><b class="' + (margin >= 0 ? 'up' : 'down') + '">' + margin.toFixed(0) + '%</b></span></div>' +
      '<div class="iv-kpis"><span><small>Mês passado</small><b class="' + ((o.last || 0) >= 0 ? 'up' : 'down') + ' hv">' + (o.last != null ? short(o.last) : '—') + '</b></span><span><small>Já lucrou</small><b class="up hv">' + short(o.earned || 0) + '</b></span><span><small>' + (r.pb ? 'Sua parte' : r.c ? 'Valor de mercado' : 'Equipe') + '</small><b class="hv">' + (r.pb ? mineShare + '%' : r.c ? short(corpValue(r.c)) : c.staffN + ' pessoas') + '</b></span></div>' +
      (r.c ? '<div class="bz-tags"><span>' + ic('building2') + CORP_SIZE[m.lv - 1] + '</span><span>' + ic('users') + c.staffN + ' funcionários</span>' + (m.mgr ? '<span>' + ic('user') + 'Gerente</span>' : '') + (r.c.inv ? '<span>' + ic('briefcase') + 'Fundo tem ' + r.c.inv + '%</span>' : '') + (fame() > 5 ? '<span>' + ic('star') + 'Sua fama vende +' + Math.round(fame() / 4) + '%</span>' : '') + '</div>' : '') +
      '<div class="bz-chart">' + bars(o.hist) + '<small>Lucro dos últimos meses</small></div></section>';
    // capacidade x demanda
    const util = Math.round(c.util * 100), demPct = Math.round(c.demand / Math.max(0.01, c.cap) * 100);
    h += '<section class="bk-sec"><div class="bk-t"><b>Produção e clientes</b><span class="mute small">' + (c.season !== 1 ? ic('sparkle') + 'Mês de alta: ×' + c.season.toFixed(1).replace('.', ',') : '') + '</span></div>' +
      '<div class="bz-cap"><div><small>Capacidade usada</small><b>' + util + '%</b></div><div class="bar"><i style="width:' + Math.min(100, util) + '%"></i></div></div>' +
      '<p class="mute small">' + (demPct > 105 ? ic('alert') + 'Tem mais cliente do que você consegue atender (' + demPct + '% da capacidade). ' + (d.fab ? 'Coloque mais linhas de produção' : 'Amplie ou reforce a equipe') + ' ou suba o preço.' : demPct < 85 ? ic('info') + 'Sobrando capacidade. Baixe o preço ou faça marketing para vender mais.' : ic('check') + 'Produção e procura equilibradas.') + '</p></section>';
    // o que vende
    h += '<section class="bk-sec"><div class="bk-t"><b>' + (d.fab ? 'O que a fábrica produz e vende' : 'O que vende') + '</b><span class="mute small">por mês</span></div>' +
      c.items.map(function (x) {
        const pct = c.rev ? x.rev / c.rev * 100 : 0;
        return '<div class="bz-item"><span><b>' + x.n + '</b><small>' + qtyTxt(x.q) + ' un. × ' + money(x.p) + ' · custa ' + money(x.c) + ' cada</small><em><u style="width:' + pct.toFixed(0) + '%"></u></em></span><b class="' + (x.prof >= 0 ? 'up' : 'down') + ' hv">' + (x.prof >= 0 ? '+' : '') + short(x.prof) + '</b></div>';
      }).join('') + '</section>';
    // custos
    h += '<section class="bk-sec"><div class="bk-t"><b>Para onde vai o dinheiro</b><span class="mute small">' + short(costs) + '/mês</span></div>' +
      [[d.fab ? 'Matéria-prima e fabricação' : 'Mercadoria / insumos', c.cogs, 'box'], ['Equipe · ' + c.staffN + ' pessoas × ' + short(c.sal), c.staff, 'users'], ['Energia, aluguel e manutenção', c.fixed, 'bolt'], ['Marketing', c.mkt, 'sparkle'], ['Gerente', c.mgr || 0, 'user'], ['Impostos (' + Math.round(BZ_TAX * 100) + '% da venda)', c.tax, 'file']].filter(function (x) { return x[1] > 0.5; }).map(function (x) {
        return '<div class="bz-cost">' + ic(x[2]) + '<span>' + x[0] + '<em><u style="width:' + (costs ? x[1] / costs * 100 : 0).toFixed(0) + '%"></u></em></span><b class="hv">−' + short(x[1]) + '</b></div>';
      }).join('') + '</section>';
    // gestao
    h += '<section class="bk-sec"><div class="bk-t"><b>Gestão</b><span class="mute small">muda o lucro na hora</span></div>' +
      '<div class="lbl">Preço</div>' + seg('pr', BZ_PRICE, m.pr) +
      '<div class="lbl">Equipe</div>' + seg('st', BZ_STAFF, m.st) +
      '<div class="lbl">Marketing</div>' + seg('mk', BZ_MKT, m.mk) +
      '<div class="lbl">Qualidade dos produtos</div>' + seg('qu', BZ_QU, m.qu) +
      '<div class="lbl">Salários</div>' + seg('sal', BZ_SAL, m.sal) +
      (m.sal === 0 ? '<p class="mute small">' + ic('alert') + 'Salário abaixo do mercado aumenta a chance de greve.</p>' : '') +
      '<button class="set-row" data-x="mgr">' + ic('user') + '<span>Gerente automático<small>Acerta preço, equipe e marketing sozinho todo mês · custa ' + short(15000 + 0.03 * d.inc * (1 + 0.4 * ((m.lv || 1) - 1))) + '/mês</small></span><i class="switch' + (m.mgr ? ' on' : '') + '"></i></button></section>';
    if (d.fab) {
      h += '<section class="bk-sec"><div class="bk-t"><b>Fábrica</b><span class="mute small">investimentos</span></div>' +
        '<div class="lbl">Produto · trocar custa ' + short(bzUpCost(r, 'prod')) + '</div><div class="chips wrap">' + Object.keys(FAB).map(function (k) { return '<button class="chip' + (k === (m.prod || 'roupas') ? ' on' : '') + '" data-prod="' + k + '" style="--c:' + FAB[k].c + '">' + ic(FAB[k].ic) + FAB[k].n + '</button>'; }).join('') + '</div>' +
        upRow('ln', 'Linhas de produção', m.ln + ' de ' + bzMax('ln'), 'Cada linha produz mais e contrata mais gente', 'layers') +
        upRow('au', 'Automação', 'nível ' + m.au + ' de ' + bzMax('au'), 'Menos funcionários e custo menor por peça', 'bolt') + '</section>';
    } else {
      h += '<section class="bk-sec">' + (r.c ? '<div class="bk-t"><b>Tamanho da empresa</b><span class="mute small">' + CORP_SIZE[m.lv - 1] + '</span></div><div class="bz-steps">' + CORP_SIZE.map(function (n, i) { return '<i class="' + (i < m.lv ? 'on' : '') + '"></i>'; }).join('') + '</div>' : '') +
        upRow('lv', r.c ? (m.lv < 8 ? 'Crescer para ' + CORP_SIZE[m.lv] : 'Tamanho máximo') : 'Ampliar o negócio', r.c ? m.lv + ' de 8' : 'nível ' + m.lv + ' de ' + bzMax('lv', r), 'Atende ~70% mais clientes (equipe e contas crescem)', 'crane') + '</section>';
    }
    if (r.c) {
      h += '<section class="bk-sec"><div class="bk-t"><b>Empresa</b><span class="mute small">aberta no mês ' + r.c.sm + '</span></div>' +
        '<div class="lbl">O lucro cai no</div><div class="src-row">' + BANK_IDS.map(function (k) { return srcChip(k, k === (r.c.dest || 'roxo'), 'dest'); }).join('') + '</div>' +
        '<p class="mute small">Você já investiu ' + short(r.c.invested || 0) + ' nesta empresa' + (r.c.inv ? ' · um fundo tem ' + r.c.inv + '% e leva essa parte do lucro' : '') + '.</p>' +
        '<button class="set-row" data-x="rename">' + ic('edit') + '<span>Mudar o nome<small>' + esc(r.c.name) + '</small></span>' + ic('chevR') + '</button>' +
        '<button class="btn glass danger-t" data-x="csell">' + ic('trash') + 'Vender a empresa · ~' + short(corpValue(r.c) * 0.95) + '</button></section>';
    }
    if (r.pb) {
      h += '<section class="bk-sec"><div class="bk-t"><b>Sociedade</b><span class="mute small">o resto do lucro fica com ' + esc(r.p.name) + '</span></div>' +
        '<div class="lbl">Sua parte do lucro</div><div class="seg wide bz-seg">' + [0, 10, 30, 50].map(function (s) { return '<button class="' + ((r.pb.share || 0) === s ? 'on' : '') + '" data-sh="' + s + '">' + s + '%</button>'; }).join('') + '</div>' +
        '<p class="mute small">' + (r.pb.paid ? 'Você já recebeu ' + short(r.pb.paid) + ' deste negócio. ' : '') + (r.pb.byAi ? esc(r.p.name) + ' abriu este negócio com o próprio dinheiro.' : 'Você investiu ' + short(r.pb.inv || 0) + '.') + '</p>' +
        '<button class="btn glass danger-t" data-x="sell">' + ic('trash') + 'Vender o negócio (' + esc(r.p.name) + ' recebe ' + short(PBIZ[r.pb.t].cost * 0.5) + ')</button></section>';
    }
    w.setBody(h);
  }
  function upRow(k, t, cur, d, i) {
    const mx = bzM(bzObj(r))[k] >= bzMax(k, r);
    return '<button class="row-item btnish bz-up" data-up="' + k + '"' + (mx ? ' disabled' : '') + '>' + ic(i) + '<span>' + t + ' · ' + cur + '<small>' + d + '</small></span><b>' + (mx ? 'Máximo' : short(bzUpCost(r, k))) + '</b></button>';
  }
  w.body.onclick = function (e) {
    const t = e.target.closest('button'); if (!t || t.disabled) return;
    const ds = t.dataset, before = bzExpect(r);
    if (ds.pr != null || ds.st != null || ds.mk != null || ds.qu != null || ds.sal != null) {
      const k = ds.pr != null ? 'pr' : ds.st != null ? 'st' : ds.mk != null ? 'mk' : ds.qu != null ? 'qu' : 'sal';
      bzSet(r, k, +ds[k]); SFX.play('tap');
      const after = bzExpect(r), dl = after - before;
      if (Math.abs(dl) > 1) toast('Lucro previsto: ' + (dl >= 0 ? '+' : '−') + short(Math.abs(dl)) + '/mês', dl >= 0 ? 'ok' : 'err');
      G.save(); draw(); drawMapSoft(); return;
    }
    if (ds.x === 'mgr') { const m0 = bzM(bzObj(r)); m0.mgr = !m0.mgr; if (m0.mgr) bzAutoTune(r); SFX.play('tap'); toast(m0.mgr ? 'Gerente contratado: ele ajusta tudo sozinho todo mês.' : 'Gerente dispensado.', 'info'); G.save(); draw(); drawMapSoft(); return; }
    if (ds.dest) { r.c.dest = ds.dest; SFX.play('tap'); G.save(); draw(); return; }
    if (ds.x === 'rename') return askText({ title: 'Nome da empresa', value: r.c.name, max: 28, fieldIcon: 'building2', ok: function (v) { r.c.name = v; G.save(); w.querySelector('.sh-t b').textContent = v; draw(); if (PH) phoneRefresh(); } });
    if (ds.x === 'csell') return confirmBox({ title: 'Vender ' + esc(r.c.name) + '?', text: 'Você recebe ~' + money(corpValue(r.c) * 0.95) + ' na conta. Não dá pra desfazer.', danger: true, okLabel: 'Vender', onOk: function () { res(corpSell(r.c.id)); closeSheet(w); refresh(); if (PH) phoneRefresh(); } });
    if (ds.sh != null) { r.pb.share = +ds.sh; SFX.play('tap'); G.save(); draw(); return; }
    if (ds.up) {
      const cost = bzUpCost(r, ds.up);
      return confirmBox({ title: ds.up === 'ln' ? 'Nova linha de produção?' : ds.up === 'au' ? 'Investir em automação?' : 'Ampliar o negócio?', text: 'Custa ' + money(cost) + '. Sai da sua conta.', okLabel: 'Investir', onOk: function () { ensureBanks(cost, function () { if (res(bzUpgrade(r, ds.up))) { SFX.play('coin'); G.save(); draw(); refresh(); } }, { title: 'Investimento na empresa' }); } });
    }
    if (ds.prod) {
      if (ds.prod === (bzM(bzObj(r)).prod || 'roupas')) return;
      return confirmBox({ title: 'Produzir ' + FAB[ds.prod].n + '?', text: 'Trocar as máquinas custa ' + money(bzUpCost(r, 'prod')) + '.', okLabel: 'Trocar', onOk: function () { ensureBanks(bzUpCost(r, 'prod'), function () { if (res(bzUpgrade(r, 'prod', ds.prod))) { G.save(); draw(); refresh(); } }, { title: 'Trocar produção' }); } });
    }
    if (ds.x === 'sell') return confirmBox({ title: 'Vender o negócio?', text: esc(r.p.name) + ' recebe metade do valor do negócio.', danger: true, okLabel: 'Vender', onOk: function () { res(closeBizFor(r.p.id, r.pb.id)); closeSheet(w); refreshPeople(); } });
  };
  draw();
}

/* ---------- abrir negocio para alguem ---------- */
function openBizCatalog(pid, after) {
  const p = person(pid); if (!p) return;
  const w = sheet({ title: 'Abrir negócio para ' + esc(p.name), sub: 'O lucro cai na conta dele(a) todo mês', icon: 'store', color: '#ffb36b', cls: 'tall', pause: true,
    body: '<p class="mute small">Você paga a abertura. Depois o negócio é dele(a): o lucro vai pra carteira de ' + esc(p.name) + ' (você pode ficar com uma parte). Os valores são médias: o mês pode ser melhor ou pior.</p>' +
      Object.keys(PBIZ).map(function (t) {
        const P = PBIZ[t], back = P.cost / Math.max(1, P.inc);
        return '<button class="item" data-t="' + t + '" style="--c:' + P.c + '"><div class="item-ic">' + ic(P.ic) + '</div><div class="item-t"><b>' + P.n + '</b><small>lucro ~' + short(P.inc) + '/mês · se paga em ~' + Math.round(back) + ' meses · ' + P.g.map(function (g) { return g[0]; }).slice(0, 2).join(', ') + '</small></div><div class="item-p"><b>' + short(P.cost) + '</b></div></button>';
      }).join('') });
  w.body.onclick = function (e) {
    const b = e.target.closest('[data-t]'); if (!b) return;
    const t = b.dataset.t, P = PBIZ[t]; SFX.play('tap');
    const st = { share: 0, src: BANK_IDS.concat(['cash']).sort(function (a, b) { return bankBal(b) - bankBal(a); })[0] };
    const c = sheet({ title: P.n + ' para ' + esc(p.name), sub: 'Lucro médio ' + short(P.inc) + '/mês · varia todo mês', icon: P.ic, color: P.c, cls: 'dlg', pause: true, body: '', foot: '<button class="btn primary" data-ok>Abrir · ' + short(P.cost) + '</button>' });
    function dr() {
      const ok = bankBal(st.src) >= P.cost;
      c.setBody('<div class="ev-amt">' + money(P.cost) + '</div>' +
        '<div class="bz-mini">' + P.g.map(function (g) { return '<span>' + g[0] + '<small>' + money(g[1]) + ' · custa ' + money(g[2]) + '</small></span>'; }).join('') + '</div>' +
        '<div class="lbl">Sua parte do lucro</div><div class="seg wide bz-seg">' + [0, 10, 30, 50].map(function (x) { return '<button class="' + (x === st.share ? 'on' : '') + '" data-sh="' + x + '">' + x + '%</button>'; }).join('') + '</div>' +
        '<p class="mute small">' + (st.share ? 'Todo mês ' + st.share + '% do lucro (~' + short(P.inc * st.share / 100) + ') cai na sua conta e o resto fica com ' + esc(p.name) + '.' : 'Todo o lucro (~' + short(P.inc) + '/mês) fica com ' + esc(p.name) + '.') + '</p>' +
        '<div class="lbl">Pagar com</div><div class="src-row">' + BANK_IDS.concat(['cash']).map(function (k) { return srcChip(k, k === st.src); }).join('') + '</div>' +
        (ok ? '' : '<div class="kp-info err">' + ic('alert') + 'Falta ' + short(P.cost - bankBal(st.src)) + ' em ' + srcName(st.src) + '. Toque em Abrir para juntar com outras contas.</div>'));
    }
    c.body.onclick = function (ev) {
      const sh = ev.target.closest('[data-sh]'), sr = ev.target.closest('[data-src]');
      if (sh) st.share = +sh.dataset.sh; if (sr) st.src = sr.dataset.src;
      if (sh || sr) { SFX.play('tap'); dr(); }
    };
    c.querySelector('[data-ok]').onclick = function () {
      const go = function () { const r0 = openBizFor(pid, t, st.src, st.share); res(r0); if (r0.ok) { SFX.play('success'); closeSheet(c); closeSheet(w); refreshPeople(); after && after(); } };
      ensureFunds(P.cost, st.src, function () { if (typeof needPin === 'function' && needPin(P.cost)) return pinConfirm(P.cost, go); go(); }, { title: P.n });
    };
    dr();
  };
}
