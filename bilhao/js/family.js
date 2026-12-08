'use strict';
/* Pessoas: arvore genealogica organizada por geracao (familia) + amigos e os parentes deles.
   Toque numa pessoa para ver/editar tudo que voce deu, Pix mensal, parentes etc. */

const GEN_NAME = { '-3': 'Bisavós', '-2': 'Avós', '-1': 'Pais e tios', '0': 'Você, irmãos e primos', '1': 'Filhos e sobrinhos', '2': 'Netos', '3': 'Bisnetos' };
const FC = { W: 96, H: 112, GAP: 16, RH: 158, CPL: 10 };

/* ---------- layout por geracoes ---------- */
function famLayout(list, withMe) {
  const ids = {}; list.forEach(function (p) { ids[p.id] = p; });
  const nodes = list.slice();
  if (withMe) nodes.push({ id: '_me', name: S.player.name, rel: 'Você', gen: 0, group: 'me' });
  // unidades: casal fica junto
  const unitOf = {}, units = [];
  nodes.forEach(function (p) {
    if (unitOf[p.id]) return;
    const sp = p.spouse && ids[p.spouse] && ids[p.spouse].gen === p.gen && !unitOf[p.spouse] ? ids[p.spouse] : null;
    const u = { m: sp ? [p, sp] : [p], gen: p.gen, x: 0 };
    u.w = sp ? FC.W * 2 + FC.CPL : FC.W;
    u.m.forEach(function (x) { unitOf[x.id] = u; });
    units.push(u);
  });
  // pais implicitos: Mae/Pai da familia sao pais de voce e dos irmaos sem pais definidos
  const mom = withMe ? list.find(function (p) { return p.group === 'familia' && (p.rel === 'Mãe' || p.rel === 'Pai'); }) : null;
  function parentsOf(p) {
    const out = [];
    [p.parent, p.parent2].forEach(function (id) { if (id && unitOf[id] && out.indexOf(unitOf[id]) < 0) out.push(unitOf[id]); });
    if (!out.length && mom && (p.id === '_me' || (p.group === 'familia' && (p.rel === 'Irmão' || p.rel === 'Irmã')))) out.push(unitOf[mom.id]);
    return out;
  }
  units.forEach(function (u) {
    u.par = []; u.m.forEach(function (p) { parentsOf(p).forEach(function (q) { if (u.par.indexOf(q) < 0 && q !== u) u.par.push(q); }); });
    u.sib = null; u.m.forEach(function (p) { if (p.sib && unitOf[p.sib]) u.sib = unitOf[p.sib]; });
  });
  units.forEach(function (u) { u.kids = units.filter(function (k) { return k.par.indexOf(u) >= 0; }); });
  const gens = Array.from(new Set(units.map(function (u) { return u.gen; }))).sort(function (a, b) { return a - b; });
  const rows = gens.map(function (g) { return units.filter(function (u) { return u.gen === g; }); });
  // posicao inicial: ordem de cadastro, com "voce" entre os irmaos
  rows.forEach(function (r) {
    const me = r.find(function (u) { return u.m[0].id === '_me'; });
    if (me) { r.splice(r.indexOf(me), 1); const sibs = r.filter(function (u) { return u.par.length && u.par[0] === me.par[0]; }); r.splice(Math.min(r.length, Math.ceil(sibs.length / 2)), 0, me); }
    let x = 0; r.forEach(function (u) { u.x = x + u.w / 2; x += u.w + FC.GAP; });
  });
  function place(r, want) {
    r.forEach(function (u, i) { u._d = want(u); if (u._d == null) u._d = u.x; u._i = i; });
    r.sort(function (a, b) { return a._d - b._d || a._i - b._i; });
    let prev = null;
    r.forEach(function (u) { u.x = prev ? Math.max(u._d, prev.x + prev.w / 2 + FC.GAP + u.w / 2) : u._d; prev = u; });
    const off = r.reduce(function (s, u) { return s + (u.x - u._d); }, 0) / r.length;
    r.forEach(function (u) { u.x -= off; });
  }
  function avg(L) { return L.length ? L.reduce(function (s, u) { return s + u.x; }, 0) / L.length : null; }
  for (let pass = 0; pass < 3; pass++) {
    for (let i = 0; i < rows.length; i++) place(rows[i], function (u) { return u.par.length ? avg(u.par) : u.sib ? u.sib.x + 1 : null; });
    for (let i = rows.length - 1; i >= 0; i--) place(rows[i], function (u) { return u.kids.length ? avg(u.kids) : u.par.length ? avg(u.par) : null; });
  }
  for (let i = 0; i < rows.length; i++) place(rows[i], function (u) { return u.par.length ? avg(u.par) : u.sib ? u.sib.x + 1 : null; });
  // coordenadas finais
  let minX = Infinity, maxX = -Infinity;
  const pos = {};
  rows.forEach(function (r, ri) {
    r.forEach(function (u) {
      u.y = ri * FC.RH;
      u.m.forEach(function (p, k) {
        const cx = u.m.length === 2 ? u.x + (k ? 1 : -1) * (FC.W + FC.CPL) / 2 : u.x;
        pos[p.id] = { x: cx, y: u.y, p: p, par: parentsOf(p) };
        minX = Math.min(minX, cx - FC.W / 2); maxX = Math.max(maxX, cx + FC.W / 2);
      });
    });
  });
  return { units: units, rows: rows, gens: gens, pos: pos, minX: minX, maxX: maxX, h: rows.length * FC.RH - (FC.RH - FC.H) };
}

function famCard(p, x, y) {
  if (p.id === '_me') return '<button class="fc-card me" data-pid="_me" style="left:' + (x - FC.W / 2) + 'px;top:' + y + 'px;--c:#ffc94d"><div class="fc-av"><b>' + esc(initials(p.name)) + '</b></div><b class="fc-n">' + esc(p.name) + '</b><small>Você</small></button>';
  const gifts = S.assets.filter(function (a) { return a.owner === p.id; }).length;
  const tags = (p.mesada ? '<em class="pix">' + ic('pix') + short(p.mesada).replace('R$ ', '') + '</em>' : '') + (gifts ? '<em class="gf">' + ic('gift') + gifts + '</em>' : '') + (p.role ? '<em class="job">' + ic('briefcase') + '</em>' : '');
  return '<button class="fc-card' + (p.received > 0 ? ' got' : '') + '" data-pid="' + p.id + '" style="left:' + (x - FC.W / 2) + 'px;top:' + y + 'px;--c:' + GROUP_C[p.group] + '">' +
    '<div class="fc-av"><b>' + esc(initials(p.name)) + '</b><svg viewBox="0 0 40 40"><circle cx="20" cy="20" r="18" pathLength="100" style="stroke-dasharray:' + p.happy.toFixed(0) + ' 100"/></svg></div>' +
    '<b class="fc-n">' + esc(p.name) + '</b><small>' + esc(p.rel) + '</small>' + (tags ? '<div class="fc-tags">' + tags + '</div>' : '') +
    '<i class="fc-add" data-addrel="' + p.id + '">' + ic('plus') + '</i></button>';
}
function famLines(L, oy) {
  let d = '', hearts = '';
  L.units.forEach(function (u) {
    if (u.m.length === 2) {
      const y = oy + u.y + 26;
      d += 'M' + (u.x - FC.CPL / 2 - 4) + ' ' + y + 'H' + (u.x + FC.CPL / 2 + 4);
      hearts += '<div class="fc-heart" style="left:' + (u.x - 7) + 'px;top:' + (y - 7) + 'px">' + ic('heart') + '</div>';
    }
    if (!u.kids.length) return;
    const py = oy + u.y + FC.H, my = py + (FC.RH - FC.H) / 2, xs = [];
    u.kids.forEach(function (k) {
      // filho de casal: liga no ponto entre os dois; varios pais: cada um
      k.m.forEach(function (p) {
        if (L.pos[p.id].par.indexOf(u) >= 0) xs.push(L.pos[p.id].x);
      });
    });
    if (!xs.length) return;
    const lo = Math.min.apply(null, xs.concat([u.x])), hi = Math.max.apply(null, xs.concat([u.x]));
    d += 'M' + u.x + ' ' + py + 'V' + my + 'M' + lo + ' ' + my + 'H' + hi;
    xs.forEach(function (x) { d += 'M' + x + ' ' + my + 'V' + (my + (FC.RH - FC.H) / 2); });
  });
  return { d: d, hearts: hearts };
}

/* ---------- aba Pessoas ---------- */
function drawPeople(first) {
  const V = $('#view'); if (!V) return;
  UI.pmode = UI.pmode || 'tree';
  if (first || !$('#fc-host')) {
    V.innerHTML = '<div class="ppl-top glass" id="pstats"></div>' +
      '<div class="ppl-bar"><div class="seg" id="pmode"><button data-m="tree">' + ic('tree2') + 'Árvore</button><button data-m="list">' + ic('layers') + 'Lista</button></div>' +
      '<div class="ppl-btns"><button class="icbtn glass" id="t-center">' + ic('focus') + '</button><button class="icbtn glass primary" id="p-add">' + ic('userplus') + '</button></div></div>' +
      '<div class="fc-host" id="fc-host"><div class="fc-world" id="fc-world"></div></div>' +
      '<div class="tree-hint" id="p-hint">Toque na pessoa · <b>+</b> adiciona parente · pinça = zoom</div>';
    $('#pmode').onclick = function (e) { const b = e.target.closest('[data-m]'); if (!b) return; UI.pmode = b.dataset.m; SFX.play('tap'); drawPeople(true); };
    $('#t-center').onclick = function () { SFX.play('tap'); famFit(true); };
    $('#p-add').onclick = function () { addPersonFlow(); };
    famBindPan();
    UI.fcView = null;
  }
  $$('#pmode button').forEach(function (b) { b.classList.toggle('on', b.dataset.m === UI.pmode); });
  $('#t-center').style.display = UI.pmode === 'tree' ? '' : 'none';
  $('#p-hint').style.display = UI.pmode === 'tree' ? '' : 'none';
  const mes = S.people.reduce(function (s, p) { return s + p.mesada; }, 0), sal = S.people.reduce(function (s, p) { return s + p.salario; }, 0);
  $('#pstats').innerHTML = '<div><small>Pessoas</small><b>' + S.people.length + '</b></div><div><small>Pix mensal</small><b>' + short(mes) + '</b></div><div><small>Salários</small><b>' + short(sal) + '</b></div><div><small>Já doado</small><b>' + short(S.stats.given) + '</b></div>';
  const host = $('#fc-host'), world = $('#fc-world');
  host.classList.toggle('list', UI.pmode === 'list');
  if (UI.pmode === 'list') { world.style.transform = ''; world.innerHTML = famListHTML(); return; }
  const fam = S.people.filter(function (p) { return p.group === 'familia'; });
  const fr = S.people.filter(function (p) { return p.group !== 'familia'; });
  fr.sort(function (a, b) { return (a.group === 'amigo' && /Melhor/.test(a.rel) ? 0 : 1) - (b.group === 'amigo' && /Melhor/.test(b.rel) ? 0 : 1); });
  const LF = famLayout(fam, true), LA = fr.length ? famLayout(fr, false) : null;
  const famW = LF.maxX - LF.minX, frW = LA ? LA.maxX - LA.minX : 0, W = Math.max(famW, frW, 300);
  const pad = 30, offF = pad - LF.minX + (W - famW) / 2;
  let html = '', svg = '', y0 = 44;
  html += '<div class="fc-sec" style="top:0;left:' + pad + 'px;width:' + W + 'px">' + ic('heart') + 'Família <small>' + fam.length + '</small></div>';
  LF.rows.forEach(function (r, i) { html += '<div class="fc-gen" style="top:' + (y0 + i * FC.RH + FC.H / 2 - 8) + 'px">' + (GEN_NAME[LF.gens[i]] || '') + '</div>'; });
  for (const id in LF.pos) { const q = LF.pos[id]; html += famCard(q.p, q.x + offF, y0 + q.y); }
  const lf = famLines(LF, y0);
  svg += '<path d="' + lf.d + '" transform="translate(' + offF + ' 0)"/>';
  html += '<div style="position:absolute;left:' + offF + 'px;top:0">' + lf.hearts + '</div>';
  let H = y0 + LF.h;
  if (LA) {
    const ya = H + 70, offA = pad - LA.minX + (W - frW) / 2;
    html += '<div class="fc-sec fr" style="top:' + (ya - 44) + 'px;left:' + pad + 'px;width:' + W + 'px">' + ic('users') + 'Amigos <small>' + fr.filter(function (p) { return p.group === 'amigo'; }).length + '</small></div>';
    for (const id in LA.pos) { const q = LA.pos[id]; html += famCard(q.p, q.x + offA, ya + q.y); }
    const la = famLines(LA, ya);
    svg += '<path d="' + la.d + '" transform="translate(' + offA + ' 0)"/>';
    html += '<div style="position:absolute;left:' + offA + 'px;top:0">' + la.hearts + '</div>';
    H = ya + LA.h;
  }
  const add = '<button class="fc-new" data-new="familia" style="left:' + pad + 'px;top:' + (H + 24) + 'px">' + ic('userplus') + 'Família</button><button class="fc-new fr" data-new="amigo" style="left:' + (pad + 130) + 'px;top:' + (H + 24) + 'px">' + ic('userplus') + 'Amigo</button>';
  UI.fcSize = { w: W + pad * 2, h: H + 90 };
  world.style.width = UI.fcSize.w + 'px'; world.style.height = UI.fcSize.h + 'px';
  world.innerHTML = '<svg class="fc-lines" width="' + UI.fcSize.w + '" height="' + UI.fcSize.h + '">' + svg + '</svg>' + html + add;
  UI.fcMe = { x: offF + LF.pos._me.x, y: y0 + LF.pos._me.y };
  if (!UI.fcView) famFit(false); else famApply();
}
function famFit(all) {
  const host = $('#fc-host'); if (!host || !UI.fcSize) return;
  const hw = host.clientWidth, hh = host.clientHeight;
  const fit = Math.min(hw / UI.fcSize.w, hh / UI.fcSize.h);
  if (all) UI.fcView = { z: Math.max(0.35, Math.min(1.1, fit)), x: 0, y: 0 };
  else UI.fcView = { z: Math.max(0.62, Math.min(1, fit)), x: 0, y: 0 };
  const z = UI.fcView.z;
  if (all || fit >= 0.62) { UI.fcView.x = (hw - UI.fcSize.w * z) / 2; UI.fcView.y = Math.max(8, (hh - UI.fcSize.h * z) / 2); }
  else { UI.fcView.x = hw / 2 - UI.fcMe.x * z; UI.fcView.y = 8; }
  famApply(true);
}
function famApply(anim) {
  const w = $('#fc-world'); if (!w || !UI.fcView) return;
  w.style.transition = anim ? 'transform .45s cubic-bezier(.2,.8,.2,1)' : 'none';
  w.style.transform = 'translate(' + UI.fcView.x + 'px,' + UI.fcView.y + 'px) scale(' + UI.fcView.z + ')';
}
function famBindPan() {
  const host = $('#fc-host'), P = new Map();
  let moved = 0, pinch = null;
  host.addEventListener('pointerdown', function (e) {
    if (UI.pmode === 'list') return;
    P.set(e.pointerId, { x: e.clientX, y: e.clientY });
    if (P.size === 1) moved = 0;
    if (P.size === 2) { const a = Array.from(P.values()); pinch = { d: Math.hypot(a[0].x - a[1].x, a[0].y - a[1].y), z: UI.fcView.z }; }
  });
  host.addEventListener('pointermove', function (e) {
    if (!P.has(e.pointerId) || !UI.fcView) return;
    const o = P.get(e.pointerId), dx = e.clientX - o.x, dy = e.clientY - o.y;
    P.set(e.pointerId, { x: e.clientX, y: e.clientY });
    const r = host.getBoundingClientRect();
    if (P.size === 2 && pinch) {
      const a = Array.from(P.values()), d = Math.hypot(a[0].x - a[1].x, a[0].y - a[1].y);
      const cx = (a[0].x + a[1].x) / 2 - r.left, cy = (a[0].y + a[1].y) / 2 - r.top;
      zoomAt(cx, cy, Math.max(0.3, Math.min(2, pinch.z * d / pinch.d))); moved = 99;
    } else if (P.size === 1) {
      moved += Math.abs(dx) + Math.abs(dy);
      if (moved > 6) { UI.fcView.x += dx; UI.fcView.y += dy; famApply(); }
    }
  });
  function up(e) { P.delete(e.pointerId); if (P.size < 2) pinch = null; }
  host.addEventListener('pointerup', up); host.addEventListener('pointercancel', up);
  function zoomAt(cx, cy, nz) {
    const v = UI.fcView, k = nz / v.z;
    v.x = cx - (cx - v.x) * k; v.y = cy - (cy - v.y) * k; v.z = nz; famApply();
  }
  host.addEventListener('wheel', function (e) {
    if (UI.pmode === 'list') return;
    e.preventDefault(); const r = host.getBoundingClientRect();
    zoomAt(e.clientX - r.left, e.clientY - r.top, Math.max(0.3, Math.min(2, UI.fcView.z * (e.deltaY > 0 ? 0.9 : 1.1))));
  }, { passive: false });
  host.addEventListener('click', function (e) {
    if (moved > 6 && UI.pmode !== 'list') { moved = 0; return; }
    const add = e.target.closest('[data-addrel]'); if (add) { e.stopPropagation(); SFX.play('tap'); return addRelativeFlow(add.dataset.addrel); }
    const nw = e.target.closest('[data-new]'); if (nw) return addPersonFlow(nw.dataset.new);
    const c = e.target.closest('[data-pid]'); if (!c) return;
    SFX.play('tap'); buzz(8);
    if (c.dataset.pid === '_me') return openProfile();
    openPerson(c.dataset.pid);
  });
}
function famListHTML() {
  function row(p) {
    const gifts = S.assets.filter(function (a) { return a.owner === p.id; }).length;
    const par = [p.parent, p.parent2].filter(Boolean).map(pname);
    return '<button class="fl-row" data-pid="' + p.id + '" style="--c:' + GROUP_C[p.group] + '"><div class="fc-av sm"><b>' + esc(initials(p.name)) + '</b><svg viewBox="0 0 40 40"><circle cx="20" cy="20" r="18" pathLength="100" style="stroke-dasharray:' + p.happy.toFixed(0) + ' 100"/></svg></div>' +
      '<span><b>' + esc(p.name) + '</b><small>' + esc(p.rel) + (par.length ? ' · filho(a) de ' + esc(par.join(' e ')) : '') + (p.spouse ? ' · ' + ic('heart') + esc(pname(p.spouse)) : '') + '</small></span>' +
      '<em>' + (p.mesada ? short(p.mesada) + '/mês' : '') + (gifts ? ' · ' + gifts + ' presente' + (gifts > 1 ? 's' : '') : '') + '</em><i class="fc-add" data-addrel="' + p.id + '">' + ic('plus') + '</i></button>';
  }
  const fam = S.people.filter(function (p) { return p.group === 'familia'; });
  const gens = Array.from(new Set(fam.map(function (p) { return p.gen; }))).sort(function (a, b) { return a - b; });
  let h = '<div class="fl"><div class="fl-sec">' + ic('heart') + 'Família</div>';
  gens.forEach(function (g) { h += '<div class="lbl">' + (GEN_NAME[g] || 'Geração ' + g) + '</div>' + fam.filter(function (p) { return p.gen === g; }).map(row).join(''); });
  const fr = S.people.filter(function (p) { return p.group === 'amigo'; });
  h += '<div class="fl-sec fr">' + ic('users') + 'Amigos</div>';
  fr.sort(function (a, b) { return (/Melhor/.test(a.rel) ? 0 : 1) - (/Melhor/.test(b.rel) ? 0 : 1); });
  fr.forEach(function (f) {
    h += row(f);
    const rel = S.people.filter(function (p) { return p.group === 'amigofam' && (p.parent === f.id || p.parent2 === f.id || p.spouse === f.id || p.sib === f.id || (f.parent && (f.parent === p.id || f.parent2 === p.id))); });
    if (rel.length) h += '<div class="fl-sub">' + rel.map(row).join('') + '</div>';
  });
  const loose = S.people.filter(function (p) { return p.group === 'amigofam' && !fr.some(function (f) { return p.parent === f.id || p.parent2 === f.id || p.spouse === f.id || p.sib === f.id || f.parent === p.id || f.parent2 === p.id; }); });
  if (loose.length) h += '<div class="lbl">Parentes dos amigos</div>' + loose.map(row).join('');
  h += '<div class="fl-new"><button class="btn glass" data-new="familia">' + ic('userplus') + 'Família</button><button class="btn glass" data-new="amigo">' + ic('userplus') + 'Amigo</button></div></div>';
  return h;
}

/* ---------- adicionar ---------- */
function addPersonFlow(group, parent) {
  if (parent) return addRelativeFlow(parent);
  const st = { group: group || 'familia', rel: null };
  const w = sheet({ title: 'Adicionar pessoa', sub: 'Família ou amigo', icon: 'userplus', color: GROUP_C[st.group], cls: 'dlg', pause: true, body: '', foot: '<button class="btn primary" data-ok>Adicionar</button>' });
  function rels() { return st.group === 'familia' ? RELS_FAM : RELS_FRIEND; }
  function draw() {
    if (!st.rel || rels().indexOf(st.rel) < 0) st.rel = rels()[0];
    const keepName = w.querySelector('#pn') ? w.querySelector('#pn').value : '';
    w.setBody('<div class="seg wide" id="pg"><button data-g="familia" class="' + (st.group === 'familia' ? 'on' : '') + '">' + ic('heart') + 'Família</button><button data-g="amigo" class="' + (st.group === 'amigo' ? 'on' : '') + '">' + ic('users') + 'Amigo</button></div>' +
      '<label class="field">' + ic('user') + '<input id="pn" maxlength="20" placeholder="Nome" value="' + esc(keepName) + '"></label>' +
      '<div class="lbl">Ele(a) é seu/sua</div><div class="chips wrap" id="pr">' + rels().map(function (r) { return '<button class="chip' + (r === st.rel ? ' on' : '') + '" data-r="' + r + '">' + r + '</button>'; }).join('') + '</div>' +
      (st.group === 'familia' ? '<p class="mute small">Dica: pra parente de alguém (ex.: filho da sua tia), toque no <b>+</b> da pessoa na árvore.</p>' : ''));
  }
  w.body.onclick = function (e) {
    const g = e.target.closest('[data-g]'), r = e.target.closest('[data-r]');
    if (g) { st.group = g.dataset.g; st.rel = null; draw(); }
    if (r) { st.rel = r.dataset.r; draw(); }
  };
  w.querySelector('[data-ok]').onclick = function () {
    const name = w.querySelector('#pn').value.trim() || st.rel;
    const p = addPerson({ name: name, rel: st.rel, group: st.group });
    autoLinkFamily();
    closeSheet(w); toast(name + ' adicionado(a)!'); SFX.play('success');
    refreshPeople();
    void p;
  };
  draw();
}
function addRelativeFlow(baseId) {
  const b = person(baseId); if (!b) return;
  const st = { how: 'filho', fem: true };
  const w = sheet({ title: 'Parente de ' + esc(b.name), sub: esc(b.rel), icon: 'userplus', color: GROUP_C[b.group], cls: 'dlg', pause: true, body: '', foot: '<button class="btn primary" data-ok>Adicionar</button>' });
  const HOW = [['filho', 'Filho(a)'], ['conj', 'Marido / esposa'], ['pai', 'Pai / mãe'], ['irmao', 'Irmão(ã)']];
  function draw() {
    const keep = w.querySelector('#rn') ? w.querySelector('#rn').value : '';
    const rel = relFor(b, st.how, st.fem);
    w.setBody('<label class="field">' + ic('user') + '<input id="rn" maxlength="20" placeholder="Nome" value="' + esc(keep) + '"></label>' +
      '<div class="lbl">É o quê de ' + esc(b.name) + '?</div><div class="chips wrap">' + HOW.map(function (h) { return '<button class="chip' + (st.how === h[0] ? ' on' : '') + '" data-h="' + h[0] + '">' + h[1] + '</button>'; }).join('') + '</div>' +
      '<div class="seg wide" style="margin-top:10px"><button data-f="1" class="' + (st.fem ? 'on' : '') + '">Mulher</button><button data-f="0" class="' + (!st.fem ? 'on' : '') + '">Homem</button></div>' +
      '<div class="info">' + ic('tree2') + 'Vai aparecer como <b>' + esc(rel) + '</b>' + (b.group === 'familia' ? '' : ' (parente de amigo)') + '</div>');
  }
  w.body.onclick = function (e) {
    const h = e.target.closest('[data-h]'), f = e.target.closest('[data-f]');
    if (h) { st.how = h.dataset.h; SFX.play('tap'); draw(); }
    if (f) { st.fem = f.dataset.f === '1'; SFX.play('tap'); draw(); }
  };
  w.querySelector('[data-ok]').onclick = function () {
    const p = addRelative(baseId, st.how, st.fem, w.querySelector('#rn').value.trim());
    closeSheet(w); toast(p.name + ' entrou na árvore!'); SFX.play('success');
    refreshPeople();
  };
  draw();
}

/* ---------- ficha da pessoa ---------- */
function openPerson(id) {
  const p = person(id); if (!p) return;
  const w = sheet({ title: esc(p.name), sub: esc(p.rel) + ' · ' + (p.group === 'familia' ? 'Família' : p.group === 'amigo' ? 'Amigo(a)' : 'Parente de amigo'), icon: 'user', color: GROUP_C[p.group], cls: 'tall' });
  function act(a, l, i, c) { return '<button class="act" data-a="' + a + '" style="--c:' + c + '"><i>' + ic(i) + '</i><span>' + l + '</span></button>'; }
  function chip(q, lab) { return '<button class="chip" data-open="' + q.id + '" style="--c:' + GROUP_C[q.group] + '"><i class="dot"></i>' + esc(q.name) + ' <small>' + lab + '</small></button>'; }
  function render() {
    const all = S.assets.filter(function (a) { return a.owner === id; }), bens = all.filter(function (a) { return !a.byAi; }), own = all.filter(function (a) { return a.byAi; });
    const ps = pStats(p), P = ps.persona, pk = personaOf(p);
    const lands = S.lands.filter(function (l) { return l.owner === id; });
    const lar = laranjas().filter(function (x) { return x.o.reg === id; });
    const mem = S.memories.filter(function (m) { return m.to === id; });
    const rels = [];
    [p.parent, p.parent2].forEach(function (x) { const q = person(x); if (q) rels.push(chip(q, 'pai/mãe')); });
    if (p.spouse && person(p.spouse)) rels.push(chip(person(p.spouse), 'casal'));
    S.people.forEach(function (q) {
      if (q.parent === id || q.parent2 === id) rels.push(chip(q, 'filho(a)'));
      else if (q !== p && ((p.parent && (q.parent === p.parent || q.parent2 === p.parent)) || q.sib === id || p.sib === q.id)) rels.push(chip(q, 'irmão(ã)'));
    });
    const giftTot = bens.reduce(function (s, a) { return s + a.value; }, 0) + lands.reduce(function (s, l) { return s + landValue(l); }, 0);
    w.setBody(
      '<div class="pp-hero" style="--c:' + GROUP_C[p.group] + '"><div class="pp-av"><b>' + esc(initials(p.name)) + '</b><svg viewBox="0 0 40 40"><circle cx="20" cy="20" r="18" pathLength="100" style="stroke-dasharray:' + p.happy.toFixed(0) + ' 100"/></svg></div>' +
        '<div class="pp-stats"><div><small>Tem agora</small><b class="hv">' + short(ps.wallet) + '</b></div><div><small>Patrimônio</small><b class="hv">' + short(ps.nw) + '</b></div><div><small>Felicidade</small><b>' + p.happy.toFixed(0) + '%</b></div></div></div>' +
      '<section class="pp-money" style="--c:' + GROUP_C[p.group] + '">' +
        '<div class="pp-mrow"><div><small>Lucra por mês</small><b class="' + (ps.monthNet >= 0 ? 'up' : 'down') + ' hv">' + (ps.monthNet >= 0 ? '+' : '−') + short(Math.abs(ps.monthNet)) + '</b></div><div><small>Lucro total (juros + negócios)</small><b class="up hv">+' + short(ps.earned) + '</b></div></div>' +
        spark(p.hist, GROUP_C[p.group]) + '<small class="pp-sl">Patrimônio de ' + esc(p.name) + ' mês a mês</small>' +
        '<div class="pp-grid">' +
          '<div><small>' + ic('pix') + 'Você deu em dinheiro</small><b class="hv">' + short(ps.givenCash) + '</b></div>' +
          '<div><small>' + ic('gift') + 'Bens que você deu</small><b class="hv">' + short(ps.givenGoods) + '</b></div>' +
          '<div><small>' + ic('trend') + 'Juros rendidos</small><b class="up hv">+' + short(ps.earnY) + '</b><em>' + P.rate.toFixed(2).replace('.', ',') + '% ao mês · rende ' + short(ps.yieldM) + '</em></div>' +
          '<div><small>' + ic('store') + 'Lucro dos negócios</small><b class="up hv">+' + short(ps.earnB) + '</b><em>' + short(ps.bizM) + '/mês</em></div>' +
          '<div><small>' + ic('cart') + 'Comprou sozinho(a)</small><b class="hv">' + short(ps.spent) + '</b></div>' +
          '<div><small>' + ic('home') + 'Custo de vida</small><b class="down hv">−' + short(ps.live) + '</b><em>por mês</em></div>' +
        '</div>' +
        '<button class="row-item btnish pp-ai" data-a="ai" style="--c:#a78bfa">' + ic('sparkle') + '<span>IA: ' + P.n + (p.ai === false ? ' · desligada' : '') + '<small>' + P.d + '</small></span><b>' + (p.ai === false ? 'Ligar' : 'Ajustar') + '</b>' + ic('chevR') + '</button>' +
      '</section>' +
      '<div class="actions">' +
        act('pix', 'Pix agora', 'pix', '#6ee7a8') + act('gift', 'Dar presente', 'gift', '#ff7ab6') + act('biz', 'Abrir negócio', 'store', '#ffb36b') + act('rel', 'Add parente', 'userplus', '#a78bfa') + act('edit', 'Editar', 'edit', '#ffc94d') +
        (p.group !== 'familia' ? act('hire', p.role ? 'Demitir' : 'Contratar', 'briefcase', '#7cc4ff') : '') +
        act('del', 'Remover', 'trash', '#ff6b6b') +
      '</div>' +
      '<div class="lbl">Dinheiro todo mês</div>' +
      '<button class="row-item btnish" data-a="mesada" style="--c:#7cc4ff">' + ic('calendar') + '<span>Pix mensal<small>' + (p.mesada ? 'Cai todo fim de mês' : 'Nenhum agendado') + '</small></span><b>' + (p.mesada ? short(p.mesada) : 'Definir') + '</b>' + ic('chevR') + '</button>' +
      (p.role ? '<button class="row-item btnish" data-a="salary" style="--c:#ffc94d">' + ic('briefcase') + '<span>' + esc(p.role) + '<small>Salário mensal</small></span><b>' + short(p.salario) + '</b>' + ic('chevR') + '</button>' : '') +
      ((p.biz || []).length || pLands(p).length ? '<div class="lbl">Negócios de ' + esc(p.name) + '</div>' + (p.biz || []).map(function (b) {
        const P0 = PBIZ[b.t], e0 = bzExpect({ p: p, pb: b });
        return '<button class="row-item btnish" data-biz="' + b.id + '" style="--c:' + P0.c + '">' + ic(P0.ic) + '<span>' + P0.n + (b.m && b.m.lv > 1 ? ' · nível ' + b.m.lv : '') + '<small>' + (b.byAi ? 'Abriu sozinho(a)' : 'Você deu') + ' · já lucrou ' + short(b.earned || 0) + (b.share ? ' · sua parte ' + b.share + '%' : '') + '</small></span><b class="' + (e0 >= 0 ? 'up' : 'down') + '">' + (e0 >= 0 ? '+' : '') + short(e0) + '/mês</b>' + ic('chevR') + '</button>';
      }).join('') + pLands(p).map(function (l) { return l.builds.filter(function (b) { return b.ready && BUILD[b.t].inc; }).map(function (b) { const e0 = bzExpect({ l: l, b: b }); return '<button class="row-item btnish" data-lbiz="' + l.id + ':' + b.id + '" style="--c:' + BUILD[b.t].c + '">' + ic(BUILD[b.t].icon) + '<span>' + BUILD[b.t].n + '<small>No terreno em ' + esc(l.city) + '</small></span><b class="up">+' + short(e0) + '/mês</b>' + ic('chevR') + '</button>'; }).join(''); }).join('') : '') +
      (own.length ? '<div class="lbl">O que ' + esc(p.name) + ' comprou sozinho(a)</div>' + own.map(function (a) { return '<button class="row-item btnish" data-own="' + a.id + '" style="--c:' + NODE_COLOR(a.item) + '">' + ic(KINDS[a.kind].icon) + '<span>' + esc(a.name) + '<small>' + KINDS[a.kind].label + (a.kind === 'imovel' ? ' · toque para ver em 3D' : '') + '</small></span><b>' + short(a.value) + '</b>' + (a.kind === 'imovel' ? ic('cube') : '') + '</button>'; }).join('') : '') +
      ((p.feed || []).length ? '<div class="lbl">O que ' + esc(p.name) + ' fez (IA)</div>' + p.feed.slice(0, 15).map(function (g) { return '<div class="row-item small">' + ic(g.i || 'sparkle') + '<span>' + esc(g.t) + '<small>Mês ' + g.m + '</small></span>' + (g.v ? '<b class="' + (g.v < 0 ? 'down' : 'up') + '">' + (g.v < 0 ? '−' : '+') + short(Math.abs(g.v)) + '</b>' : '') + '</div>'; }).join('') : '') +
      (rels.length ? '<div class="lbl">Parentes na árvore</div><div class="chips wrap">' + rels.join('') + '</div>' : '') +
      '<div class="lbl">O que você deu para ' + esc(p.name) + ' · toque para controlar</div>' +
      (bens.length || lands.length || lar.length || mem.length ?
        bens.map(function (a) { return '<button class="row-item btnish" data-gift="' + a.id + '" style="--c:' + NODE_COLOR(a.item) + '">' + ic(KINDS[a.kind].icon) + '<span>' + esc(a.name) + '<small>Presente · é dele(a)' + (a.kind === 'imovel' ? ' · tem visão 3D' : '') + '</small></span><b>' + short(a.value) + '</b>' + ic('chevR') + '</button>'; }).join('') +
        lands.map(function (l) { return '<div class="row-item" style="--c:#6ee7a8">' + ic('map') + '<span>Terreno em ' + esc(l.city) + '<small>Doado no cartório</small></span><b>' + short(landValue(l)) + '</b></div>'; }).join('') +
        lar.map(function (x) { return '<button class="row-item btnish warn" data-lar="' + x.t + ':' + x.o.id + '">' + ic('alert') + '<span>' + esc(x.o.name || 'Terreno em ' + x.o.city) + '<small>Laranja · seu, no nome dele(a)</small></span><b>' + short(regValue(x.t, x.o)) + '</b>' + ic('chevR') + '</button>'; }).join('') +
        mem.map(function (m) { return '<div class="row-item" style="--c:' + NODE_COLOR(m.item) + '">' + ic(KINDS[m.kind].icon) + '<span>' + esc(m.name) + '<small>' + KINDS[m.kind].label + ' · mês ' + m.m + '</small></span><b>' + short(m.value) + '</b></div>'; }).join('')
        : '<p class="empty">Nada ainda. Que tal um carro zero?</p>') +
      ((p.gifts || []).length ? '<div class="lbl">Histórico com ' + esc(p.name) + '</div>' + p.gifts.slice(0, 40).map(function (g) { return '<div class="row-item small">' + ic(g.v < 0 ? 'undo' : g.t.indexOf('Pix') === 0 ? 'pix' : 'gift') + '<span>' + esc(g.t) + '<small>Mês ' + g.m + '</small></span><b class="' + (g.v < 0 ? 'down' : 'up') + '">' + (g.v < 0 ? '−' : '+') + short(Math.abs(g.v)) + '</b></div>'; }).join('') : ''));
  }
  w.body.onclick = function (e) {
    const o = e.target.closest('[data-open]'); if (o) { closeSheet(w); return openPerson(o.dataset.open); }
    const bz = e.target.closest('[data-biz]'); if (bz) { SFX.play('tap'); return openBiz('P:' + id + ':' + bz.dataset.biz); }
    const lb = e.target.closest('[data-lbiz]'); if (lb) { SFX.play('tap'); return openBiz('L:' + lb.dataset.lbiz.replace(':', ':')); }
    const ow = e.target.closest('[data-own]'); if (ow) { const a0 = S.assets.find(function (x) { return x.id === ow.dataset.own; }); if (a0 && a0.kind === 'imovel') return openHome3D(a0, p); return toast(esc(a0.name) + ': ' + short(a0.value), 'info'); }
    const g = e.target.closest('[data-gift]'); if (g) { SFX.play('tap'); return giftMenu(g.dataset.gift, function () { render(); refreshPeople(); }); }
    const l = e.target.closest('[data-lar]');
    if (l) {
      const t = l.dataset.lar.split(':');
      return confirmBox({ title: 'Voltar pro seu nome?', text: 'O cartório cobra uma taxa pequena e o bem sai do nome de ' + esc(p.name) + '.', okLabel: 'Voltar pro meu nome', onOk: function () { res(cartVoltar(t[0], t[1])); render(); refreshPeople(); } });
    }
    const b = e.target.closest('[data-a]'); if (!b) return;
    SFX.play('tap');
    const a = b.dataset.a;
    if (a === 'pix') askAmount({ title: 'Pix para ' + esc(p.name), icon: 'pix', color: '#6ee7a8', from: BANK_IDS.slice(), presets: [1000, 10000, 100000, 'Tudo'], extra: '<p class="mute small center">Acima de R$ 100 mil incide ITCMD de ' + S.cfg.itcmd + '% (doação).</p>', okLabel: 'Enviar Pix', secure: true,
      ok: function (v, w0, src) { const ok = res(pix(id, v, src)); if (ok) { render(); refreshPeople(); } return ok; } });
    if (a === 'mesada') askAmount({ title: 'Pix automático para ' + esc(p.name), sub: 'Sai sozinho todo fechamento de mês', allowOver: true, from: BANK_IDS.slice(), src: p.payBank || 'roxo', fromLabel: 'Sai de qual banco', icon: 'calendar', color: '#7cc4ff', value: p.mesada, allowZero: true, presets: [1500, 5000, 20000, 100000], secondary: p.mesada ? 'Cancelar Pix' : null, okLabel: 'Salvar',
      ok: function (v, w0, src) { setMesada(id, v); p.payBank = src; toast(v ? 'Pix mensal de ' + short(v) + ' agendado!' : 'Pix mensal cancelado.'); render(); refreshPeople(); },
      onSecondary: function () { setMesada(id, 0); toast('Pix mensal cancelado.', 'info'); render(); refreshPeople(); } });
    if (a === 'salary') askAmount({ title: 'Salário de ' + esc(p.name), sub: p.role, icon: 'briefcase', value: p.salario, presets: [p.salario / 2, p.salario, p.salario * 2], okLabel: 'Salvar',
      ok: function (v) { p.salario = v; G.save(); render(); refreshPeople(); } });
    if (a === 'biz') return openBizCatalog(id, function () { render(); });
    if (a === 'ai') return aiSheet(p, function () { render(); refreshPeople(); });
    if (a === 'gift') { UI.giftTo = id; closeSheet(w); setView('shop'); drawShop(); toast('Escolha um presente para ' + p.name + ' na árvore', 'info'); }
    if (a === 'rel') { closeSheet(w); addRelativeFlow(id); }
    if (a === 'edit') editPerson(id, function () { closeSheet(w); refreshPeople(); openPerson(id); });
    if (a === 'hire') {
      if (p.role) return confirmBox({ title: 'Demitir ' + esc(p.name) + '?', text: 'Ele(a) vai ficar chateado(a)...', danger: true, okLabel: 'Demitir', onOk: function () { fire(id); render(); refreshPeople(); } });
      const c = sheet({ title: 'Contratar ' + esc(p.name), sub: 'Pra andar junto com você', icon: 'briefcase', color: '#ffc94d', cls: 'dlg', pause: true,
        body: ROLES.map(function (r, i) { return '<button class="row-item btnish" data-r="' + i + '">' + ic('briefcase') + '<span>' + r.n + '<small>Sugestão: ' + short(r.s) + '/mês</small></span>' + ic('chevR') + '</button>'; }).join('') });
      c.body.onclick = function (e) {
        const r = e.target.closest('[data-r]'); if (!r) return;
        const R0 = ROLES[+r.dataset.r]; closeSheet(c);
        askAmount({ title: 'Salário de ' + esc(p.name), sub: R0.n, icon: 'briefcase', value: R0.s, presets: [R0.s / 2, R0.s, R0.s * 2, R0.s * 5], okLabel: 'Contratar',
          ok: function (v) { hire(id, R0.n, v); toast(p.name + ' agora anda com você!'); SFX.play('success'); render(); refreshPeople(); } });
      };
    }
    if (a === 'del') confirmBox({ title: 'Remover ' + esc(p.name) + '?', text: 'Pix mensal e salário param. Bens já doados continuam com ele(a); bens seus no nome dele(a) voltam pra você.', danger: true, okLabel: 'Remover',
      onOk: function () { removePerson(id); closeSheet(w); refreshPeople(); } });
  };
  render();
}
function giftMenu(assetId, after) {
  const a = S.assets.find(function (x) { return x.id === assetId; }); if (!a) return;
  const from = person(a.owner);
  const m = sheet({ title: esc(a.name), sub: 'Presente de ' + esc(from ? from.name : '?'), icon: KINDS[a.kind].icon, color: NODE_COLOR(a.item), cls: 'dlg', pause: true,
    body: '<div class="stat-grid two"><div class="st glass"><small>Valor hoje</small><b>' + short(a.value) + '</b></div><div class="st glass"><small>Você pagou</small><b>' + short(a.paid) + '</b></div></div>' +
      '<button class="row-item btnish" data-g="back" style="--c:#ffc94d">' + ic('undo') + '<span>Pegar de volta<small>Volta pra você (ele(a) fica chateado(a))</small></span>' + ic('chevR') + '</button>' +
      (S.people.length > 1 ? '<button class="row-item btnish" data-g="move" style="--c:#a78bfa">' + ic('swap') + '<span>Passar para outra pessoa<small>Ela vira a dona</small></span>' + ic('chevR') + '</button>' : '') });
  m.body.onclick = function (e) {
    const g = e.target.closest('[data-g]'); if (!g) return;
    if (g.dataset.g === 'back') { const r = takeBack(assetId); res(r); if (r.ok) { closeSheet(m); after(); } }
    if (g.dataset.g === 'move') {
      closeSheet(m);
      pickPersonSheet('Passar ' + esc(a.name) + ' para', a.owner, function (pid) { res(moveGift(assetId, pid)); after(); });
    }
  };
}
function pickPersonSheet(title, exclude, cb) {
  const w = sheet({ title: title, icon: 'users', color: '#a78bfa', cls: 'dlg', pause: true,
    body: '<div class="chips wrap">' + S.people.filter(function (p) { return p.id !== exclude; }).map(function (p) { return '<button class="chip" data-p="' + p.id + '" style="--c:' + GROUP_C[p.group] + '"><i class="dot"></i>' + esc(p.name) + ' <small>' + esc(p.rel) + '</small></button>'; }).join('') + '</div>' });
  w.body.onclick = function (e) { const c = e.target.closest('[data-p]'); if (c) { closeSheet(w); cb(c.dataset.p); } };
}
function editPerson(id, after) {
  const p = person(id);
  const st = { rel: p.rel, p1: p.parent, p2: p.parent2, sp: p.spouse };
  const w = sheet({ title: 'Editar ' + esc(p.name), icon: 'edit', color: GROUP_C[p.group], cls: 'tall', pause: true, body: '', foot: '<button class="btn primary" data-ok>Salvar</button>' });
  const rels = p.group === 'familia' ? RELS_FAM : p.group === 'amigo' ? RELS_FRIEND : [];
  function cands(fn) { return S.people.filter(function (q) { return q.id !== id && fn(q); }); }
  function draw() {
    const keep = w.querySelector('#en') ? w.querySelector('#en').value : p.name;
    const keepRel = w.querySelector('#er') ? w.querySelector('#er').value : st.rel;
    const parC = cands(function (q) { return q.gen < p.gen || q.id === st.p1 || q.id === st.p2; });
    const spC = cands(function (q) { return Math.abs(q.gen - p.gen) <= 1; });
    w.setBody('<label class="field">' + ic('user') + '<input id="en" maxlength="20" value="' + esc(keep) + '"></label>' +
      '<label class="field">' + ic('tree2') + '<input id="er" maxlength="28" value="' + esc(keepRel) + '" placeholder="Relação (ex.: Tia)"></label>' +
      (rels.length ? '<div class="chips wrap">' + rels.map(function (r) { return '<button class="chip' + (r === keepRel ? ' on' : '') + '" data-r="' + r + '">' + r + '</button>'; }).join('') + '</div>' : '') +
      '<div class="lbl">Filho(a) de (até 2)</div><div class="chips wrap">' + (parC.length ? parC.map(function (q) { const on = q.id === st.p1 || q.id === st.p2; return '<button class="chip' + (on ? ' on' : '') + '" data-par="' + q.id + '">' + esc(q.name) + ' <small>' + esc(q.rel) + '</small></button>'; }).join('') : '<span class="mute small">Ninguém de geração acima.</span>') + '</div>' +
      '<div class="lbl">Casado(a) / junto(a) com</div><div class="chips wrap"><button class="chip' + (!st.sp ? ' on' : '') + '" data-sp="">Ninguém</button>' + spC.map(function (q) { return '<button class="chip' + (q.id === st.sp ? ' on' : '') + '" data-sp="' + q.id + '">' + esc(q.name) + '</button>'; }).join('') + '</div>');
  }
  w.body.onclick = function (e) {
    const r = e.target.closest('[data-r]'), pa = e.target.closest('[data-par]'), sp = e.target.closest('[data-sp]');
    if (r) { w.querySelector('#er').value = r.dataset.r; }
    if (pa) {
      const q = pa.dataset.par;
      if (st.p1 === q) { st.p1 = st.p2; st.p2 = null; } else if (st.p2 === q) st.p2 = null;
      else if (!st.p1) st.p1 = q; else if (!st.p2) st.p2 = q; else { st.p1 = st.p2; st.p2 = q; }
    }
    if (sp) st.sp = sp.dataset.sp || null;
    if (r || pa || sp) { SFX.play('tap'); draw(); }
  };
  w.querySelector('[data-ok]').onclick = function () {
    p.name = w.querySelector('#en').value.trim() || p.name;
    const nr = w.querySelector('#er').value.trim() || p.rel;
    if (nr !== p.rel) { p.rel = nr; if (!st.p1 && p.group === 'familia' && REL_GEN[nr] != null) p.gen = REL_GEN[nr]; else if (!st.p1 && p.group === 'familia') p.gen = 0; }
    p.noAuto = !st.p1;
    setParents(id, st.p1, st.p2);
    if (st.sp !== p.spouse) setSpouse(id, st.sp);
    if (st.sp && person(st.sp)) person(st.sp).gen = p.gen;
    G.save(); closeSheet(w); toast('Salvo!'); SFX.play('success');
    after();
  };
  draw();
}

function openHome3D(a, p) {
  open3D(esc(a.name), (p ? 'De ' + esc(p.name) + ' · ' : '') + short(a.value), function (sc, info) {
    const r = sceneHome(sc, a), E = ENV[r.env] || ENV.city;
    info.innerHTML = '<div class="stat-grid three"><div class="st glass"><small>Tipo</small><b>' + HOME_T[r.t] + '</b></div><div class="st glass"><small>Onde</small><b>' + E.n + '</b></div><div class="st glass"><small>Vagas</small><b>' + (a.vagas || 0) + '</b></div></div>' +
      (a.byAi ? '<p class="mute small center">' + esc(p ? p.name : '') + ' comprou com o próprio dinheiro.</p>' : '');
  });
}
function aiSheet(p, after) {
  const w = sheet({ title: 'IA de ' + esc(p.name), sub: 'Como ' + esc(p.name) + ' cuida do próprio dinheiro', icon: 'sparkle', color: '#a78bfa', cls: 'dlg', pause: true, body: '' });
  function draw() {
    const cur = personaOf(p);
    w.setBody('<button class="set-row" data-on>' + ic('sparkle') + '<span>Decide sozinho(a)<small>Compra casa, carro, viaja, investe e abre negócio com o dinheiro dele(a)</small></span><i class="switch' + (p.ai === false ? '' : ' on') + '"></i></button>' +
      '<div class="lbl">Jeito de ser</div>' + Object.keys(PERSONA).filter(function (k) { return k !== 'tio'; }).map(function (k) { const P = PERSONA[k]; return '<button class="row-item btnish' + (k === cur ? ' on' : '') + '" data-pe="' + k + '" style="--c:#a78bfa">' + ic(k === cur ? 'check' : 'user') + '<span>' + P.n + ' · ' + { avo: 'avó/avô', pais: 'pais', irmao: 'irmãos/primos', filho: 'filhos/sobrinhos', conj: 'casal', amigo: 'amigos' }[k] + '<small>' + P.d + ' Rende ' + P.rate.toFixed(2).replace('.', ',') + '%/mês.</small></span></button>'; }).join(''));
  }
  w.body.onclick = function (e) {
    if (e.target.closest('[data-on]')) { p.ai = p.ai === false ? true : false; SFX.play('tap'); draw(); G.save(); after(); }
    const pe = e.target.closest('[data-pe]'); if (pe) { p.persona = pe.dataset.pe; SFX.play('tap'); draw(); G.save(); after(); }
  };
  draw();
}
