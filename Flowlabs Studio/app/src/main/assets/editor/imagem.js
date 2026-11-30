/* Editor de imagem / pixel art do FlowLabs Studio: lapis, borracha, balde, conta-gotas, linha, retangulo, circulo,
   espelho, grade, zoom com dois dedos, desfazer/refazer e salvar em PNG no projeto. */
(function () {
  'use strict';
  var el = U.el, icone = U.icone;
  var arquivo = PARAMS.arquivo || 'img/nova.png';
  var area = document.getElementById('area'), cv = document.getElementById('cv'), ctx = cv.getContext('2d');
  var pix = document.createElement('canvas'), px = pix.getContext('2d', { willReadFrequently: true });
  var W = 32, H = 32, dpr = 1;
  var vista = { zoom: 10, x: 0, y: 0 };
  var ferramenta = 'lapis', tamanho = 1, espelho = false, grade = true, preencher = false;
  var cor = '#ffffff', alfa = 255;
  var desfazer = [], refazer = [], sujo = false;
  var PALETA = ['#000000', '#1d2b53', '#7e2553', '#008751', '#ab5236', '#5f574f', '#c2c3c7', '#fff1e8', '#ff004d', '#ffa300', '#ffec27', '#00e436', '#29adff', '#83769c', '#ff77a8', '#ffccaa', '#ffffff', '#3b2f7a', '#8b7cff', '#5be3a5'];
  var recentes = [];

  // ---------- abrir / salvar ----------
  function iniciar(w, h, img) {
    W = w; H = h; pix.width = W; pix.height = H;
    px.imageSmoothingEnabled = false;
    px.clearRect(0, 0, W, H);
    if (img) px.drawImage(img, 0, 0);
    desfazer = []; refazer = [];
    centralizar(); topo(); desenhar();
  }
  function abrir() {
    var b64 = S.lerBase64(arquivo);
    var img = new Image();
    img.onload = function () { iniciar(img.naturalWidth || 32, img.naturalHeight || 32, img); sujo = false; };
    img.onerror = function () { pedirTamanho(true); };
    if (b64) img.src = 'data:image/png;base64,' + b64;
    else if (S.existe(arquivo) || !S.nativo) img.src = S.url(arquivo) + '?t=' + Date.now();
    else pedirTamanho(true);
  }
  function pedirTamanho(novo) {
    U.folha(novo ? 'Nova imagem' : 'Tamanho da imagem', function (c, fechar) {
      var g = el('div', { classe: 'grade' });
      [[16, 16], [24, 24], [32, 32], [48, 48], [64, 64], [128, 128], [32, 64], [128, 32], [256, 256]].forEach(function (t) {
        g.appendChild(el('div', { classe: 'peca', aoclick: function () { fechar(); aplicarTamanho(t[0], t[1], novo); } }, [el('span', { html: icone('pixel') }), el('span', { texto: t[0] + ' × ' + t[1] })]));
      });
      c.appendChild(g);
      c.appendChild(el('div', { estilo: 'padding:10px 8px 0' }, [el('button', { classe: 'botao vidro', texto: 'Outro tamanho...', aoclick: function () {
        fechar();
        U.pedir('Largura x altura (ex.: 40x40)', W + 'x' + H, function (v) { var m = String(v).match(/(\d+)\s*[x×*, ]\s*(\d+)/); if (m) aplicarTamanho(Math.min(1024, +m[1]), Math.min(1024, +m[2]), novo); });
      } })]));
    });
  }
  function aplicarTamanho(w, h, novo) {
    if (novo) { iniciar(w, h, null); sujo = true; return; }
    guardar();
    var tmp = document.createElement('canvas'); tmp.width = W; tmp.height = H; tmp.getContext('2d').drawImage(pix, 0, 0);
    U.menu('Redimensionar para ' + w + ' × ' + h, [
      { icone: 'escalar', texto: 'Esticar o desenho', acao: function () { W = w; H = h; pix.width = W; pix.height = H; px.imageSmoothingEnabled = false; px.drawImage(tmp, 0, 0, W, H); sujo = true; centralizar(); topo(); desenhar(); } },
      { icone: 'selecionar', texto: 'Recortar / aumentar a tela', detalhe: 'mantem os pixels no canto de cima', acao: function () { W = w; H = h; pix.width = W; pix.height = H; px.drawImage(tmp, 0, 0); sujo = true; centralizar(); topo(); desenhar(); } }
    ]);
  }
  function salvar(depois) {
    var url = pix.toDataURL('image/png');
    var ok = S.escreverBase64(arquivo, url.slice(url.indexOf(',') + 1));
    if (ok) { sujo = false; U.aviso('Salvo: ' + arquivo); topo(); } else U.aviso('Nao deu para salvar');
    if (depois) depois();
  }
  function salvarComo() {
    U.pedir('Salvar como', arquivo, function (n) { n = String(n).trim(); if (!n) return; if (!/\.png$/i.test(n)) n += '.png'; arquivo = n; salvar(); });
  }

  // ---------- historico ----------
  function guardar() {
    desfazer.push(px.getImageData(0, 0, W, H));
    if (desfazer.length > 50) desfazer.shift();
    refazer = [];
  }
  function voltarEstado(de, para) {
    if (!de.length) { U.aviso('Nada para desfazer'); return; }
    para.push(px.getImageData(0, 0, W, H));
    var d = de.pop();
    if (d.width !== W || d.height !== H) { W = d.width; H = d.height; pix.width = W; pix.height = H; centralizar(); }
    px.putImageData(d, 0, 0); sujo = true; desenhar(); topo();
  }

  // ---------- topo, ferramentas e paleta ----------
  function topo() {
    var t = document.getElementById('topo'); t.innerHTML = '';
    t.appendChild(U.bt('voltar', sair, 'Voltar'));
    t.appendChild(el('div', { classe: 'tit' }, [el('b', { texto: arquivo.split('/').pop() + (sujo ? ' •' : '') }), el('small', { texto: W + ' × ' + H + ' px' })]));
    t.appendChild(U.bt('desfazer', function () { voltarEstado(desfazer, refazer); }, 'Desfazer'));
    t.appendChild(U.bt('refazer', function () { voltarEstado(refazer, desfazer); }, 'Refazer'));
    t.appendChild(U.bt('salvar', function () { salvar(); }, 'Salvar', 'play'));
    t.appendChild(U.bt('menu', menu, 'Mais'));
  }
  var FERR = [['lapis', 'pincel', 'Lapis'], ['borracha', 'borracha', 'Borracha'], ['balde', 'balde', 'Balde (preencher)'], ['gotas', 'gotas', 'Conta-gotas'],
    ['linha', 'linha', 'Linha'], ['retangulo', 'retangulo', 'Retangulo'], ['circulo', 'circulo', 'Circulo'], ['mao', 'mao', 'Mover a vista']];
  function ferramentas() {
    var f = document.getElementById('ferr'); f.innerHTML = '';
    FERR.forEach(function (x) { f.appendChild(U.bt(x[1], function () { ferramenta = x[0]; ferramentas(); }, x[2], ferramenta === x[0] ? 'on' : '')); });
    f.appendChild(el('div', { classe: 'sep' }));
    f.appendChild(U.bt('espelho', function () { espelho = !espelho; ferramentas(); U.aviso(espelho ? 'Espelho ligado (desenha dos dois lados)' : 'Espelho desligado'); }, 'Espelho', espelho ? 'on' : ''));
    f.appendChild(U.bt('quadrado', function () { preencher = !preencher; ferramentas(); U.aviso(preencher ? 'Formas cheias' : 'Formas so com contorno'); }, 'Formas cheias', preencher ? 'on' : ''));
    f.appendChild(U.bt('grade', function () { grade = !grade; ferramentas(); desenhar(); }, 'Grade', grade ? 'on' : ''));
    var tam = el('button', { classe: 'bt', title: 'Tamanho do pincel', html: '<b style="font-size:13px">' + tamanho + 'px</b>', aoclick: function () { tamanho = tamanho >= 8 ? 1 : tamanho + 1; ferramentas(); } });
    f.appendChild(tam);
  }
  function paleta() {
    var p = document.getElementById('paleta'); p.innerHTML = '';
    var at = el('div', { classe: 'cor-at', title: 'Escolher cor' }, [el('i', { estilo: 'background:' + rgba(cor, alfa) })]);
    var inp = el('input', { type: 'color', value: cor });
    inp.addEventListener('input', function () { usarCor(inp.value, alfa, true); });
    at.appendChild(inp);
    p.appendChild(at);
    p.appendChild(el('button', { classe: 'bt peq', title: 'Transparencia', html: '<b style="font-size:10px">' + Math.round(alfa / 2.55) + '%</b>', aoclick: function () { alfa = alfa === 255 ? 128 : alfa === 128 ? 64 : 255; paleta(); } }));
    recentes.concat(PALETA.filter(function (c) { return recentes.indexOf(c) < 0; })).forEach(function (c) {
      p.appendChild(el('div', { classe: 'amostra' + (c === cor ? ' on' : ''), estilo: 'background:' + c, aoclick: function () { usarCor(c, alfa); } }));
    });
  }
  function usarCor(c, a, semPaleta) {
    cor = c; alfa = a == null ? 255 : a;
    if (PALETA.indexOf(c) < 0 && recentes.indexOf(c) < 0) { recentes.unshift(c); recentes = recentes.slice(0, 6); }
    if (!semPaleta) paleta(); else document.querySelector('.cor-at i').style.background = rgba(cor, alfa);
    if (ferramenta === 'borracha' || ferramenta === 'gotas') { ferramenta = 'lapis'; ferramentas(); }
  }
  function rgba(hex, a) { var v = parseInt(hex.slice(1), 16); return 'rgba(' + (v >> 16 & 255) + ',' + (v >> 8 & 255) + ',' + (v & 255) + ',' + (a / 255).toFixed(2) + ')'; }
  function menu() {
    U.menu('Imagem', [
      { icone: 'salvar', texto: 'Salvar como...', acao: salvarComo },
      { icone: 'escalar', texto: 'Mudar tamanho', detalhe: W + ' × ' + H, acao: function () { pedirTamanho(false); } },
      { icone: 'mais', texto: 'Nova imagem', acao: function () { var vai = function () { arquivo = (arquivo.indexOf('/') >= 0 ? arquivo.slice(0, arquivo.lastIndexOf('/') + 1) : 'img/') + 'nova' + Date.now() % 1000 + '.png'; pedirTamanho(true); }; if (sujo) U.confirmar('Descartar?', 'A imagem atual tem mudancas nao salvas.', 'Continuar', vai); else vai(); } },
      '-',
      { icone: 'espelho', texto: 'Virar na horizontal', acao: function () { transformar(function (g) { g.translate(W, 0); g.scale(-1, 1); }); } },
      { icone: 'cima', texto: 'Virar na vertical', acao: function () { transformar(function (g) { g.translate(0, H); g.scale(1, -1); }); } },
      { icone: 'girar', texto: 'Girar 90 graus', acao: girar90 },
      { icone: 'recarregar', texto: 'Trocar cor em toda a imagem', detalhe: 'toque depois numa cor do desenho', acao: function () { ferramenta = 'trocar'; ferramentas(); U.aviso('Toque na cor que vai ser trocada pela cor atual'); } },
      { icone: 'lixeira', texto: 'Limpar tudo', perigo: true, acao: function () { guardar(); px.clearRect(0, 0, W, H); sujo = true; desenhar(); topo(); } },
      '-',
      { icone: 'alvo', texto: 'Centralizar a vista', acao: function () { centralizar(); desenhar(); } }
    ]);
  }
  function transformar(f) {
    guardar();
    var tmp = document.createElement('canvas'); tmp.width = W; tmp.height = H; tmp.getContext('2d').drawImage(pix, 0, 0);
    px.save(); px.clearRect(0, 0, W, H); f(px); px.drawImage(tmp, 0, 0); px.restore();
    sujo = true; desenhar(); topo();
  }
  function girar90() {
    guardar();
    var tmp = document.createElement('canvas'); tmp.width = W; tmp.height = H; tmp.getContext('2d').drawImage(pix, 0, 0);
    var w = H, h = W; W = w; H = h; pix.width = W; pix.height = H;
    px.save(); px.translate(W, 0); px.rotate(Math.PI / 2); px.drawImage(tmp, 0, 0); px.restore();
    sujo = true; centralizar(); desenhar(); topo();
  }
  function sair() {
    if (!sujo) { S.sair(); return; }
    U.menu('Salvar antes de sair?', [
      { icone: 'salvar', texto: 'Salvar e sair', acao: function () { salvar(function () { S.sair(); }); } },
      { icone: 'lixeira', texto: 'Sair sem salvar', perigo: true, acao: function () { sujo = false; S.sair(); } }
    ]);
  }

  // ---------- desenho na tela ----------
  function redimensionar() {
    dpr = Math.min(window.devicePixelRatio || 1, 2);
    cv.width = Math.round(area.clientWidth * dpr); cv.height = Math.round(area.clientHeight * dpr);
    desenhar();
  }
  function centralizar() {
    var w = area.clientWidth || 300, h = area.clientHeight || 300;
    vista.zoom = Math.max(1, Math.floor(Math.min((w - 24) / W, (h - 24) / H)));
    vista.x = (w - W * vista.zoom) / 2; vista.y = (h - H * vista.zoom) / 2;
  }
  var previa = null; // forma sendo arrastada
  function desenhar() {
    var c = ctx, z = vista.zoom;
    c.setTransform(dpr, 0, 0, dpr, 0, 0);
    c.clearRect(0, 0, cv.width, cv.height);
    // xadrez de transparencia
    var lado = Math.max(4, z * (W > 64 ? 4 : 1));
    c.save(); c.beginPath(); c.rect(vista.x, vista.y, W * z, H * z); c.clip();
    c.fillStyle = '#2a2a2a'; c.fillRect(vista.x, vista.y, W * z, H * z);
    c.fillStyle = '#3a3a3a';
    for (var yy = 0; yy * lado < H * z; yy++) for (var xx = (yy % 2); xx * lado < W * z; xx += 2) c.fillRect(vista.x + xx * lado, vista.y + yy * lado, lado, lado);
    c.imageSmoothingEnabled = false;
    c.drawImage(pix, vista.x, vista.y, W * z, H * z);
    if (previa) {
      c.globalAlpha = 0.85;
      previa.pontos.forEach(function (p) { c.fillStyle = previa.apagar ? 'rgba(255,255,255,.35)' : rgba(cor, alfa); c.fillRect(vista.x + p[0] * z, vista.y + p[1] * z, z, z); });
      c.globalAlpha = 1;
    }
    if (grade && z >= 6) {
      c.strokeStyle = 'rgba(255,255,255,.09)'; c.lineWidth = 1;
      c.beginPath();
      for (var gx = 0; gx <= W; gx++) { c.moveTo(Math.round(vista.x + gx * z) + 0.5, vista.y); c.lineTo(Math.round(vista.x + gx * z) + 0.5, vista.y + H * z); }
      for (var gy = 0; gy <= H; gy++) { c.moveTo(vista.x, Math.round(vista.y + gy * z) + 0.5); c.lineTo(vista.x + W * z, Math.round(vista.y + gy * z) + 0.5); }
      c.stroke();
      if (espelho) { c.strokeStyle = 'rgba(79,195,247,.7)'; c.beginPath(); c.moveTo(vista.x + W * z / 2, vista.y); c.lineTo(vista.x + W * z / 2, vista.y + H * z); c.stroke(); }
    }
    c.restore();
    c.strokeStyle = 'rgba(255,255,255,.35)'; c.strokeRect(vista.x - 0.5, vista.y - 0.5, W * z + 1, H * z + 1);
    document.getElementById('info').textContent = W + '×' + H + '  ' + Math.round(z * 100) + '%' + (ultimoPx ? '  x ' + ultimoPx[0] + ' y ' + ultimoPx[1] : '');
  }

  // ---------- pixels ----------
  function pontoPincel(x, y, lista) {
    var r = tamanho, o = Math.floor((r - 1) / 2);
    for (var j = 0; j < r; j++) for (var i = 0; i < r; i++) {
      lista.push([x - o + i, y - o + j]);
      if (espelho) lista.push([W - 1 - (x - o + i), y - o + j]);
    }
  }
  function linhaPts(x0, y0, x1, y1, f) {
    var dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0), sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1, e = dx + dy;
    for (var n = 0; n < 4096; n++) {
      f(x0, y0);
      if (x0 === x1 && y0 === y1) break;
      var e2 = 2 * e;
      if (e2 >= dy) { e += dy; x0 += sx; }
      if (e2 <= dx) { e += dx; y0 += sy; }
    }
  }
  function formaPts(tipo, a, b) {
    var l = [];
    if (tipo === 'linha') linhaPts(a[0], a[1], b[0], b[1], function (x, y) { pontoPincel(x, y, l); });
    else {
      var x0 = Math.min(a[0], b[0]), x1 = Math.max(a[0], b[0]), y0 = Math.min(a[1], b[1]), y1 = Math.max(a[1], b[1]);
      if (tipo === 'retangulo') {
        for (var y = y0; y <= y1; y++) for (var x = x0; x <= x1; x++) if (preencher || x === x0 || x === x1 || y === y0 || y === y1) pontoPincel(x, y, l);
      } else {
        var cx = (x0 + x1) / 2, cy = (y0 + y1) / 2, rx = (x1 - x0) / 2 + 0.5, ry = (y1 - y0) / 2 + 0.5;
        var dentro = function (x, y) { var u = (x - cx) / rx, v = (y - cy) / ry; return u * u + v * v <= 1; };
        for (var yy = y0; yy <= y1; yy++) for (var xx = x0; xx <= x1; xx++) {
          if (!dentro(xx, yy)) continue;
          if (preencher || !dentro(xx - 1, yy) || !dentro(xx + 1, yy) || !dentro(xx, yy - 1) || !dentro(xx, yy + 1)) pontoPincel(xx, yy, l);
        }
      }
    }
    return l;
  }
  function pintar(lista, apagar) {
    lista.forEach(function (p) {
      if (p[0] < 0 || p[1] < 0 || p[0] >= W || p[1] >= H) return;
      if (apagar) px.clearRect(p[0], p[1], 1, 1);
      else { if (alfa === 255) px.clearRect(p[0], p[1], 1, 1); px.fillStyle = rgba(cor, alfa); px.fillRect(p[0], p[1], 1, 1); }
    });
    sujo = true;
  }
  function corEm(x, y) {
    var d = px.getImageData(x, y, 1, 1).data;
    return { hex: '#' + [d[0], d[1], d[2]].map(function (v) { return ('0' + v.toString(16)).slice(-2); }).join(''), a: d[3] };
  }
  function balde(x, y, trocarTudo) {
    var img = px.getImageData(0, 0, W, H), d = img.data, i0 = (y * W + x) * 4;
    var alvo = [d[i0], d[i0 + 1], d[i0 + 2], d[i0 + 3]];
    var v = parseInt(cor.slice(1), 16), nova = [v >> 16 & 255, v >> 8 & 255, v & 255, alfa];
    if (alvo.join() === nova.join()) return;
    var igual = function (i) { return d[i] === alvo[0] && d[i + 1] === alvo[1] && d[i + 2] === alvo[2] && d[i + 3] === alvo[3]; };
    var por = function (i) { d[i] = nova[0]; d[i + 1] = nova[1]; d[i + 2] = nova[2]; d[i + 3] = nova[3]; };
    if (trocarTudo) { for (var k = 0; k < d.length; k += 4) if (igual(k)) por(k); }
    else {
      var pilha = [[x, y]];
      while (pilha.length) {
        var p = pilha.pop(), i = (p[1] * W + p[0]) * 4;
        if (p[0] < 0 || p[1] < 0 || p[0] >= W || p[1] >= H || !igual(i)) continue;
        por(i);
        pilha.push([p[0] + 1, p[1]], [p[0] - 1, p[1]], [p[0], p[1] + 1], [p[0], p[1] - 1]);
      }
    }
    px.putImageData(img, 0, 0); sujo = true;
  }

  // ---------- toque ----------
  var toques = {}, gesto = null, ultimoPx = null;
  function telaPx(e) {
    var r = cv.getBoundingClientRect();
    var sx = e.clientX - r.left, sy = e.clientY - r.top;
    return { sx: sx, sy: sy, x: Math.floor((sx - vista.x) / vista.zoom), y: Math.floor((sy - vista.y) / vista.zoom) };
  }
  cv.addEventListener('pointerdown', function (e) {
    try { cv.setPointerCapture(e.pointerId); } catch (x) { }
    var p = telaPx(e);
    toques[e.pointerId] = p;
    var ids = Object.keys(toques);
    if (ids.length === 2) {
      if (gesto && gesto.guardou) { voltarEstado(desfazer, []); }
      previa = null;
      var a = toques[ids[0]], b = toques[ids[1]];
      gesto = { tipo: 'pinca', d: Math.hypot(a.sx - b.sx, a.sy - b.sy), zoom: vista.zoom, meio: { x: (a.sx + b.sx) / 2, y: (a.sy + b.sy) / 2 }, vx: vista.x, vy: vista.y };
      return;
    }
    if (ids.length > 2) return;
    ultimoPx = [p.x, p.y];
    if (ferramenta === 'mao') { gesto = { tipo: 'mao', ini: p, vx: vista.x, vy: vista.y }; return; }
    if (ferramenta === 'gotas') { if (p.x >= 0 && p.y >= 0 && p.x < W && p.y < H) { var c0 = corEm(p.x, p.y); if (c0.a) { usarCor(c0.hex, c0.a); U.aviso('Cor ' + c0.hex); } } desenhar(); return; }
    if (ferramenta === 'balde' || ferramenta === 'trocar') { if (p.x >= 0 && p.y >= 0 && p.x < W && p.y < H) { guardar(); balde(p.x, p.y, ferramenta === 'trocar'); if (ferramenta === 'trocar') { ferramenta = 'balde'; ferramentas(); } topo(); } desenhar(); return; }
    guardar();
    gesto = { tipo: ferramenta, ini: [p.x, p.y], ult: [p.x, p.y], guardou: true };
    if (ferramenta === 'lapis' || ferramenta === 'borracha') { var l = []; pontoPincel(p.x, p.y, l); pintar(l, ferramenta === 'borracha'); }
    else previa = { pontos: formaPts(ferramenta, gesto.ini, gesto.ini) };
    desenhar();
  });
  cv.addEventListener('pointermove', function (e) {
    var p = telaPx(e);
    if (!toques[e.pointerId]) { ultimoPx = [p.x, p.y]; return; }
    toques[e.pointerId] = p;
    if (!gesto) return;
    var ids = Object.keys(toques);
    if (gesto.tipo === 'pinca' && ids.length >= 2) {
      var a = toques[ids[0]], b = toques[ids[1]];
      var z = Math.max(0.5, Math.min(80, gesto.zoom * Math.hypot(a.sx - b.sx, a.sy - b.sy) / Math.max(10, gesto.d)));
      var meio = { x: (a.sx + b.sx) / 2, y: (a.sy + b.sy) / 2 };
      // mantem o ponto debaixo dos dedos
      var wx = (gesto.meio.x - gesto.vx) / gesto.zoom, wy = (gesto.meio.y - gesto.vy) / gesto.zoom;
      vista.zoom = z; vista.x = meio.x - wx * z; vista.y = meio.y - wy * z;
      desenhar(); return;
    }
    if (gesto.tipo === 'mao') { vista.x = gesto.vx + p.sx - gesto.ini.sx; vista.y = gesto.vy + p.sy - gesto.ini.sy; desenhar(); return; }
    ultimoPx = [p.x, p.y];
    if (gesto.tipo === 'lapis' || gesto.tipo === 'borracha') {
      var l = [];
      linhaPts(gesto.ult[0], gesto.ult[1], p.x, p.y, function (x, y) { pontoPincel(x, y, l); });
      pintar(l, gesto.tipo === 'borracha');
      gesto.ult = [p.x, p.y];
    } else if (previa) previa.pontos = formaPts(gesto.tipo, gesto.ini, [p.x, p.y]);
    desenhar();
  });
  function soltar(e) {
    delete toques[e.pointerId];
    if (!gesto) return;
    var g = gesto;
    if (Object.keys(toques).length) return;
    gesto = null;
    if (previa && /linha|retangulo|circulo/.test(g.tipo)) { pintar(previa.pontos, false); previa = null; }
    if (g.guardou) topo();
    desenhar();
  }
  cv.addEventListener('pointerup', soltar);
  cv.addEventListener('pointercancel', soltar);
  cv.addEventListener('wheel', function (e) {
    var p = telaPx(e), z0 = vista.zoom, z = Math.max(0.5, Math.min(80, z0 * (e.deltaY < 0 ? 1.15 : 0.87)));
    vista.x = p.sx - (p.sx - vista.x) * z / z0; vista.y = p.sy - (p.sy - vista.y) * z / z0; vista.zoom = z;
    desenhar(); e.preventDefault();
  }, { passive: false });

  Editor.voltar = function () { if (Editor._voltarBase()) return true; sair(); return true; };
  Editor.salvarJa = function () { };
  Editor._estado = function () { return { W: W, H: H, ferramenta: ferramenta, cor: cor, sujo: sujo, arquivo: arquivo, vista: vista }; };
  Editor._api = { pix: pix, salvar: salvar, ferramenta: function (f) { ferramenta = f; ferramentas(); }, cor: usarCor, tamanho: function (t) { tamanho = t; ferramentas(); }, espelho: function (v) { espelho = v; ferramentas(); }, preencher: function (v) { preencher = v; }, novo: aplicarTamanho, girar90: girar90 };

  topo(); ferramentas(); paleta();
  redimensionar();
  window.addEventListener('resize', function () { redimensionar(); });
  abrir();
})();
