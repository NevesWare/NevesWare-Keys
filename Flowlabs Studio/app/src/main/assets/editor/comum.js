/* FlowLabs Studio — utilidades comuns dos editores visuais (designer, blocos, cena, nos) */
(function (G) {
  'use strict';
  var params = {};
  location.search.replace(/^\?/, '').split('&').forEach(function (p) {
    if (!p) return;
    var i = p.indexOf('=');
    params[decodeURIComponent(i < 0 ? p : p.slice(0, i))] = i < 0 ? '' : decodeURIComponent(p.slice(i + 1).replace(/\+/g, ' '));
  });
  document.documentElement.style.setProperty('--topo', (Number(params.topo) || 0) + 'px');
  document.documentElement.setAttribute('data-tema', params.tema || 'preto');

  // ---------- ponte com o Studio (Java) ou simulacao no navegador ----------
  var mem = {};
  var J = G.Studio || null;
  var S = {
    nativo: !!J,
    proj: params.proj || '',
    ler: function (rel) {
      if (J) { var s = J.lerArquivo(rel); return s == null ? null : String(s); }
      if (rel in mem) return mem[rel];
      try { var x = new XMLHttpRequest(); x.open('GET', S.url(rel), false); x.send(); return (x.status === 200 || (x.status === 0 && x.responseText)) ? x.responseText : null; } catch (e) { return null; }
    },
    lerJson: function (rel, padrao) {
      var s = S.ler(rel);
      if (s == null) return padrao;
      try { return JSON.parse(s); } catch (e) { U.aviso('JSON invalido em ' + rel + ': ' + e.message); return padrao; }
    },
    escrever: function (rel, texto) {
      if (J) return J.escreverArquivo(rel, texto);
      mem[rel] = texto; return true;
    },
    escreverJson: function (rel, obj) { return S.escrever(rel, JSON.stringify(obj, null, 1)); },
    existe: function (rel) { return J ? J.existe(rel) : (rel in mem) || S.ler(rel) != null; },
    apagar: function (rel) { if (J) return J.apagar(rel); delete mem[rel]; return true; },
    listar: function (rel) { if (J) return JSON.parse(J.listar(rel || '')); return []; },
    buscar: function (ext) { if (J) return JSON.parse(J.buscar(ext)); return Object.keys(mem).filter(function (k) { return ext.split(',').indexOf(k.split('.').pop()) >= 0; }); },
    modificado: function (rel) { return J ? Number(J.modificado(rel)) : 0; },
    flow: function () { try { return JSON.parse(J ? J.flow() : (S.ler('flow.json') || '{}')); } catch (e) { return {}; } },
    url: function (rel) { var b = S.proj ? 'file://' + S.proj + '/' : ''; return rel == null ? '' : b + rel; },
    preview: function (cena) { if (J) J.preview(cena || ''); else U.aviso('Preview: ' + (cena || 'index.html')); },
    codigo: function (rel, linha) { if (J) J.codigo(rel, linha || 0); else U.aviso('Abrir codigo: ' + rel); },
    editor: function (nome, arquivo) { if (J) J.editor(nome, arquivo || ''); else location.href = nome + '.html' + location.search.replace(/&arquivo=[^&]*/, '') + (arquivo ? '&arquivo=' + encodeURIComponent(arquivo) : ''); },
    estrutura: function () { try { return J && J.estrutura ? JSON.parse(J.estrutura()) : null; } catch (e) { return null; } },
    prepararTres: function () { if (J && J.prepararTres) return J.prepararTres(); return true; },
    importar: function (pasta) { if (J) J.importarMidia(pasta || 'img'); else U.aviso('Importar midia'); },
    vibrar: function (ms) { if (J) J.vibrar(ms || 10); },
    copiar: function (t) { if (J && J.copiar) J.copiar(t); else if (navigator.clipboard) navigator.clipboard.writeText(t); },
    sair: function () { if (J) J.sair(); else history.back(); },
    renomear: function (de, para) { if (J && J.renomear) return J.renomear(de, para); var t = S.ler(de); if (t == null) return false; mem[para] = t; delete mem[de]; return true; },
    criarPasta: function (rel) { if (J && J.criarPasta) return J.criarPasta(rel); return true; },
    escreverBase64: function (rel, b64) { if (J && J.escreverBase64) return J.escreverBase64(rel, b64); mem[rel] = 'data:image/png;base64,' + b64; return true; },
    lerBase64: function (rel) { if (J && J.lerBase64) { var r = J.lerBase64(rel); return r == null ? null : String(r); } return null; },
    girarTela: function () { if (J && J.girarTela) return String(J.girarTela()); var r = screen.orientation; return r ? r.type : ''; },
    orientacao: function () { return innerWidth > innerHeight ? 'paisagem' : 'retrato'; },
    _mem: mem
  };
  G.S = S;
  G.PARAMS = params;

  // ---------- icones SVG ----------
  var P = {
    voltar: 'M15 5l-7 7 7 7', mais: 'M12 5v14M5 12h14', fechar: 'M6 6l12 12M18 6L6 18', menu: 'M12 5.5v.01M12 12v.01M12 18.5v.01',
    play: 'M8 5l11 7-11 7z', desfazer: 'M9 5L4 10l5 5M4 10h10a6 6 0 010 12h-4', refazer: 'M15 5l5 5-5 5M20 10H10a6 6 0 000 12h4',
    camadas: 'M12 3l9 5-9 5-9-5zM3 12.5l9 5 9-5M3 16.5l9 5 9-5', config: 'M4 7h10M18 7h2M4 17h4M12 17h8M14 4v6M8 14v6',
    lixeira: 'M4 7h16M10 4h4M6 7l1 13h10l1-13M10 11v5M14 11v5', copiar: 'M8 8h12v12H8zM16 4H4v12', cima: 'M12 19V5M6 11l6-6 6 6', baixo: 'M12 5v14M6 13l6 6 6-6',
    esq: 'M19 12H5M11 6l-6 6 6 6', dir: 'M5 12h14M13 6l6 6-6 6', codigo: 'M9 8l-4 4 4 4M15 8l4 4-4 4', blocos: 'M3 4h11v6H3zM7 11h14v6H7zM3 18h9v4H3z',
    tela: 'M7 2.5h10a2 2 0 012 2v15a2 2 0 01-2 2H7a2 2 0 01-2-2v-15a2 2 0 012-2zM10 18h4', mover: 'M12 3v18M3 12h18M12 3l-3 3M12 3l3 3M12 21l-3-3M12 21l3-3M3 12l3-3M3 12l3 3M21 12l-3-3M21 12l-3 3',
    girar: 'M20 12a8 8 0 11-3-6.2M20 4v5h-5', escalar: 'M4 14v6h6M20 10V4h-6M4 20L20 4', grade: 'M4 4h16v16H4zM4 10h16M4 15h16M10 4v16M15 4v16',
    ima: 'M6 4v8a6 6 0 0012 0V4M6 8h4M14 8h4', camera: 'M3 7h4l2-3h6l2 3h4v12H3zM12 10a3.5 3.5 0 110 7 3.5 3.5 0 010-7z', pincel: 'M4 20c3 0 4-2 4-4l9-9 3 3-9 9c-2 0-4 1-4 4zM14 6l4 4',
    borracha: 'M7 21h10M5 15l8-10 7 6-8 10H8z', nos: 'M5 6a2.5 2.5 0 100 .01M19 12a2.5 2.5 0 100 .01M5 18a2.5 2.5 0 100 .01M7.5 6c6 0 4 6 9 6M7.5 18c6 0 4-6 9-6',
    imagem: 'M3 5h18v14H3zM3 17l6-5 4 3 3-2 5 4M8.5 9.5v.01', texto: 'M5 6h14M12 6v13', check: 'M5 12.5l5 5L19 7', alvo: 'M12 3v4M12 17v4M3 12h4M17 12h4M12 8a4 4 0 110 8 4 4 0 010-8z',
    olho: 'M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12zM12 9a3 3 0 110 6 3 3 0 010-6z', zoom: 'M10.5 4.5a6 6 0 110 12 6 6 0 010-12zM15 15l5 5M8 10.5h5M10.5 8v5',
    pasta: 'M3 7v11h18V9h-9.5l-2-3H3z', som: 'M4 9.5h4l5-4.5v14l-5-4.5H4zM16 9a4 4 0 010 6', mao: 'M8 13V5a1.5 1.5 0 013 0v6M11 10V4a1.5 1.5 0 013 0v6M14 10V5.5a1.5 1.5 0 013 0V14a7 7 0 01-7 7c-3 0-4-1-6-4l-2.5-4a1.5 1.5 0 012.5-1.6L8 13',
    componente: 'M12 3l8 4.5v9L12 21l-8-4.5v-9zM12 12l8-4.5M12 12v9M12 12L4 7.5', salvar: 'M5 4h11l4 4v12H5zM8 13h9v7H8zM8 4v5h6',
    tilemap: 'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
    cena: 'M12 3l8 4.5v9L12 21l-8-4.5v-9zM4 7.5l8 4.5 8-4.5M12 12v9', usuario: 'M12 4a4 4 0 110 8 4 4 0 010-8zM4.5 21c1-4 4-6 7.5-6s6.5 2 7.5 6',
    jogo: 'M7 8h10a5 5 0 015 5v1a3 3 0 01-5.4 1.8L15 14H9l-1.6 1.8A3 3 0 012 14v-1a5 5 0 015-5zM7.5 10.5v3M6 12h3M16 11.5v.01M18 13v.01',
    importar: 'M12 3v12M7 10l5 5 5-5M4 20h16', exportar: 'M12 15V3M7 8l5-5 5 5M4 20h16', arquivo: 'M6 3h8l5 5v13H6zM14 3v5h5',
    luz: 'M9 18h6M10 21h4M12 3a6 6 0 00-3.6 10.8c.6.5 1.1 1.2 1.1 2.2h5c0-1 .5-1.7 1.1-2.2A6 6 0 0012 3z',
    sol: 'M12 8a4 4 0 110 8 4 4 0 010-8zM12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4',
    holofote: 'M8 3h8l-1 6H9zM9 9l-5 12h16L15 9', montanha: 'M2 20l7-12 4 6 3-4 6 10z', terminal: 'M4 5h16v14H4zM7.5 9.5l3 2.5-3 2.5M12.5 15h4',
    raio: 'M13 2L4 14h7l-1 8 9-12h-7z', filme: 'M4 4h16v16H4zM8 4v16M16 4v16M4 9h4M4 15h4M16 9h4M16 15h4', pixel: 'M4 4h6v6H4zM10 10h4v4h-4zM14 14h6v6h-6zM14 4h6v6h-6zM4 14h6v6H4z',
    girarTela: 'M8 2.5h5a2 2 0 012 2v8a2 2 0 01-2 2H8a2 2 0 01-2-2v-8a2 2 0 012-2zM18 8a5 5 0 013 5M19 15.5l2-2.5 2 2.5M3 17a6 6 0 007 4.5M8 22l2-.5-.5-2',
    elevar: 'M12 4v11M7 9l5-5 5 5M3 20c3-3 6-3 9 0s6 3 9 0', abaixar: 'M12 4v11M7 10l5 5 5-5M3 20c3-3 6-3 9 0s6 3 9 0',
    suavizar: 'M3 12c3-5 6-5 9 0s6 5 9 0M3 18h18', achatar: 'M3 14h18M6 9l6 5 6-5M6 20h12', joystick: 'M12 3a3 3 0 110 6 3 3 0 010-6zM12 9v6M5 15h14v5H5z',
    pastaNova: 'M3 7v11h18V9h-9.5l-2-3H3zM12 11v5M9.5 13.5h5', lupa: 'M10.5 4.5a6 6 0 110 12 6 6 0 010-12zM15 15l5 5', mundo: 'M12 3a9 9 0 110 18 9 9 0 010-18zM3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18',
    estrela: 'M12 3l2.6 5.6 6 .7-4.5 4.1 1.3 6-5.4-3.1-5.4 3.1 1.3-6L3.4 9.3l6-.7z', ia: 'M12 3l1.8 4.7L18.5 9.5l-4.7 1.8L12 16l-1.8-4.7L5.5 9.5l4.7-1.8zM19 15l.8 2.2 2.2.8-2.2.8L19 21l-.8-2.2L16 18l2.2-.8zM5 15l.6 1.4L7 17l-1.4.6L5 19l-.6-1.4L3 17l1.4-.6z',
    balde: 'M5 11l7-7 7 7-7 7zM19 13c1 1.5 2 3 2 4a2 2 0 01-4 0c0-1 1-2.5 2-4z', gotas: 'M14 4l6 6-2 2-6-6zM12 8L4 16v4h4l8-8', linha: 'M5 19L19 5', retangulo: 'M4 6h16v12H4z',
    circulo: 'M12 4a8 8 0 110 16 8 8 0 010-16z', espelho: 'M12 3v18M8 7L3 12l5 5zM16 7l5 5-5 5z', quadrado: 'M5 5h14v14H5zM5 5l14 14',
    porta: 'M6 21V4a1 1 0 011-1h10a1 1 0 011 1v17M3 21h18M14.5 12v.01', moeda: 'M12 3a9 9 0 110 18 9 9 0 010-18zM12 7v10M9.5 9.5h3.5a1.5 1.5 0 010 3h-2a1.5 1.5 0 000 3h3.5',
    colar: 'M6 5h12v16H6zM9 3h6v4H9zM9 12h6M9 16h4', recarregar: 'M19 12a7 7 0 11-2.2-5.1M19 4v5h-5', quebra: 'M4 6h16M4 12h13a3 3 0 010 6h-5M14 16l-2 2 2 2M4 18h4',
    fonte: 'M4 19L9 5l5 14M6 14h6M15 19l3-8 3 8', selecionar: 'M4 4h3M10 4h4M17 4h3v3M20 10v4M20 17v3h-3M14 20h-4M7 20H4v-3M4 14v-4M4 7V4', fisica: 'M12 3v10M7 8l5 5 5-5M5 21h14', sprite: 'M4 4h16v16H4zM9 9h.01M15 9h.01M8 15c2 2 6 2 8 0'
  };
  function icone(nome, cor) {
    var d = P[nome] || P.componente;
    var preenche = nome === 'play';
    return '<svg viewBox="0 0 24 24" fill="' + (preenche ? 'currentColor' : 'none') + '" stroke="' + (cor || 'currentColor') + '" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="' + d + '"/></svg>';
  }

  // ---------- DOM ----------
  function el(tag, attrs, filhos) {
    var e = document.createElement(tag);
    if (attrs) for (var k in attrs) {
      if (!attrs.hasOwnProperty(k)) continue;
      var v = attrs[k];
      if (k === 'html') e.innerHTML = v;
      else if (k === 'texto') e.textContent = v;
      else if (k === 'classe') e.className = v;
      else if (k === 'estilo') e.style.cssText = v;
      else if (k.slice(0, 2) === 'ao') e.addEventListener(k.slice(2).toLowerCase(), v);
      else if (v !== null && v !== undefined && v !== false) e.setAttribute(k, v === true ? '' : v);
    }
    if (filhos) (Array.isArray(filhos) ? filhos : [filhos]).forEach(function (f) {
      if (f == null || f === false) return;
      e.appendChild(typeof f === 'string' ? document.createTextNode(f) : f);
    });
    return e;
  }
  function bt(ic, ao, titulo, classe) {
    return el('button', { classe: 'bt ' + (classe || ''), html: icone(ic), title: titulo || ic, aoclick: function (e) { e.stopPropagation(); ao(e); } });
  }

  // ---------- avisos e folhas ----------
  var avisoEl, avisoT;
  function aviso(msg) {
    if (!avisoEl) { avisoEl = el('div', { classe: 'aviso' }); document.body.appendChild(avisoEl); }
    avisoEl.textContent = msg;
    avisoEl.classList.add('on');
    clearTimeout(avisoT);
    avisoT = setTimeout(function () { avisoEl.classList.remove('on'); }, 1900);
  }

  var folhas = [];
  function folha(titulo, conteudo, opcoes) {
    opcoes = opcoes || {};
    var veu = el('div', { classe: 'veu' });
    var f = el('div', { classe: 'folha' }, [el('div', { classe: 'pega' }), titulo ? el('h3', { texto: titulo }) : null]);
    var c = el('div', { classe: 'conteudo' });
    if (typeof conteudo === 'function') conteudo(c, fechar); else if (conteudo) c.appendChild(conteudo);
    f.appendChild(c);
    document.body.appendChild(veu);
    document.body.appendChild(f);
    requestAnimationFrame(function () { veu.classList.add('on'); f.classList.add('on'); });
    var aberta = true;
    function fechar() {
      if (!aberta) return; aberta = false;
      veu.classList.remove('on'); f.classList.remove('on');
      var i = folhas.indexOf(obj); if (i >= 0) folhas.splice(i, 1);
      setTimeout(function () { veu.remove(); f.remove(); }, 260);
      if (opcoes.aoFechar) opcoes.aoFechar();
    }
    veu.addEventListener('click', fechar);
    var obj = { fechar: fechar, el: f, conteudo: c };
    folhas.push(obj);
    return obj;
  }
  /** Menu: itens = [{icone, texto, detalhe, acao, perigo}] */
  function menu(titulo, itens) {
    return folha(titulo, function (c, fechar) {
      itens.forEach(function (it) {
        if (!it) return;
        if (it === '-') { c.appendChild(el('div', { estilo: 'height:1px;background:rgba(255,255,255,.08);margin:6px 12px' })); return; }
        c.appendChild(el('div', { classe: 'item' + (it.perigo ? ' perigo' : ''), aoclick: function () { fechar(); if (it.acao) it.acao(); } }, [
          it.icone ? el('span', { html: icone(it.icone) }) : null,
          el('div', { classe: 'tx' }, [it.texto, it.detalhe ? el('small', { texto: it.detalhe }) : null])
        ]));
      });
    });
  }
  function pedir(titulo, valor, ok, opcoes) {
    opcoes = opcoes || {};
    var f = folha(titulo, function (c, fechar) {
      var inp = el(opcoes.multilinha ? 'textarea' : 'input', { type: opcoes.numero ? 'number' : 'text', value: valor == null ? '' : valor, placeholder: opcoes.dica || '',
        estilo: 'width:100%;padding:12px 14px;border-radius:14px;border:1px solid var(--borda);background:rgba(0,0,0,.25);outline:none;font-size:15px;' + (opcoes.multilinha ? 'min-height:140px;font-family:monospace;font-size:13px' : '') });
      if (opcoes.multilinha) inp.value = valor == null ? '' : valor;
      var confirmar = function () { var v = inp.value; fechar(); ok(opcoes.numero ? Number(v) : v); };
      inp.addEventListener('keydown', function (e) { if (e.key === 'Enter' && !opcoes.multilinha) confirmar(); });
      c.appendChild(el('div', { estilo: 'padding:0 8px' }, [inp]));
      c.appendChild(el('div', { estilo: 'display:flex;justify-content:flex-end;gap:10px;padding:14px 8px 0' }, [
        el('button', { classe: 'botao vidro', texto: 'Cancelar', aoclick: fechar }),
        el('button', { classe: 'botao', texto: 'OK', aoclick: confirmar })
      ]));
      setTimeout(function () { inp.focus(); if (inp.select) inp.select(); }, 280);
    });
    return f;
  }
  function confirmar(titulo, msg, sim, ok) {
    folha(titulo, function (c, fechar) {
      if (msg) c.appendChild(el('div', { estilo: 'padding:0 10px 14px;color:var(--texto2)', texto: msg }));
      c.appendChild(el('div', { estilo: 'display:flex;justify-content:flex-end;gap:10px;padding:0 8px' }, [
        el('button', { classe: 'botao vidro', texto: 'Cancelar', aoclick: fechar }),
        el('button', { classe: 'botao' + (/apagar|remover/i.test(sim) ? ' perigo' : ''), texto: sim, aoclick: function () { fechar(); ok(); } })
      ]));
    });
  }
  /** Escolher arquivo do projeto (imagens, sons...) */
  function escolherArquivo(titulo, exts, pastaImport, ok) {
    var lista = S.buscar(exts);
    folha(titulo, function (c, fechar) {
      c.appendChild(el('div', { classe: 'item', aoclick: function () { fechar(); ok(''); } }, [el('span', { html: icone('fechar') }), el('div', { classe: 'tx', texto: '(nenhum)' })]));
      if (pastaImport) c.appendChild(el('div', { classe: 'item', aoclick: function () { fechar(); U._aoImportar = ok; S.importar(pastaImport); } }, [el('span', { html: icone('mais') }), el('div', { classe: 'tx' }, ['Importar da galeria', el('small', { texto: 'copia para ' + pastaImport + '/' })])]));
      if (!lista.length) c.appendChild(el('div', { classe: 'vazio', texto: 'Nenhum arquivo (' + exts + ') no projeto' }));
      lista.forEach(function (rel) {
        var eImg = /\.(png|jpe?g|gif|webp|bmp)$/i.test(rel);
        c.appendChild(el('div', { classe: 'item', aoclick: function () { fechar(); ok(rel); } }, [
          eImg ? el('img', { src: S.url(rel), estilo: 'width:40px;height:40px;object-fit:contain;border-radius:8px;background:rgba(255,255,255,.06);image-rendering:pixelated' }) : el('span', { html: icone('som') }),
          el('div', { classe: 'tx', texto: rel })
        ]));
      });
    });
  }

  // ---------- campos do inspetor ----------
  function campo(rotulo, entrada) { return el('div', { classe: 'campo' }, [el('label', { texto: rotulo, title: rotulo }), entrada]); }
  var C = {
    texto: function (rot, valor, ok, dica) {
      var i = el('input', { type: 'text', value: valor == null ? '' : valor, placeholder: dica || '' });
      i.addEventListener('change', function () { ok(i.value); });
      return campo(rot, i);
    },
    numero: function (rot, valor, ok, passo) {
      var i = el('input', { type: 'number', value: valor == null ? '' : valor, step: passo || 'any', inputmode: 'decimal' });
      i.addEventListener('change', function () { ok(i.value === '' ? '' : Number(i.value)); });
      return campo(rot, i);
    },
    /** numero ou texto (ex.: largura 100 ou "cheia" / "50%") */
    medida: function (rot, valor, ok) {
      var i = el('input', { type: 'text', value: valor == null ? '' : valor, placeholder: 'auto', list: 'medidas' });
      i.addEventListener('change', function () { var v = i.value.trim(); ok(v === '' ? '' : (/^-?\d+(\.\d+)?$/.test(v) ? Number(v) : v)); });
      return campo(rot, i);
    },
    xy: function (rot, a, b, ok) {
      var x = el('input', { type: 'number', value: a, step: 'any' }), y = el('input', { type: 'number', value: b, step: 'any' });
      var f = function () { ok(Number(x.value) || 0, Number(y.value) || 0); };
      x.addEventListener('change', f); y.addEventListener('change', f);
      return campo(rot, el('div', { classe: 'xy' }, [x, y]));
    },
    cor: function (rot, valor, ok) {
      var amostra = el('div', { classe: 'cor', estilo: 'background:' + (valor || 'transparent') });
      var nat = el('input', { type: 'color', value: /^#[0-9a-f]{6}$/i.test(valor || '') ? valor : '#8b7cff' });
      amostra.appendChild(nat);
      var t = el('input', { type: 'text', value: valor || '', placeholder: '#RRGGBB' });
      nat.addEventListener('input', function () { t.value = nat.value; amostra.style.background = nat.value; });
      nat.addEventListener('change', function () { ok(nat.value); });
      t.addEventListener('change', function () { amostra.style.background = t.value || 'transparent'; ok(t.value); });
      return campo(rot, el('div', { classe: 'xy' }, [amostra, t]));
    },
    bool: function (rot, valor, ok) {
      var k = el('div', { classe: 'chave' + (valor ? ' on' : '') });
      k.addEventListener('click', function () { k.classList.toggle('on'); ok(k.classList.contains('on')); });
      return campo(rot, k);
    },
    escolha: function (rot, valor, opcoes, ok) {
      var s = el('select');
      opcoes.forEach(function (o) {
        var v = typeof o === 'object' ? o.v : o, t = typeof o === 'object' ? o.t : o;
        var op = el('option', { value: v, texto: t });
        if (String(v) === String(valor == null ? '' : valor)) op.selected = true;
        s.appendChild(op);
      });
      s.addEventListener('change', function () { ok(s.value); });
      return campo(rot, s);
    },
    arquivo: function (rot, valor, exts, pasta, ok) {
      var b = el('button', { classe: 'botao vidro', estilo: 'flex:1;min-width:0;padding:8px 10px;text-align:left;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-size:12px', texto: valor || '(nenhum)' });
      b.addEventListener('click', function () { escolherArquivo(rot, exts, pasta, function (rel) { b.textContent = rel || '(nenhum)'; ok(rel); }); });
      return campo(rot, b);
    },
    json: function (rot, valor, ok) {
      var t = el('textarea', {});
      t.value = JSON.stringify(valor == null ? null : valor, null, 1);
      t.addEventListener('change', function () { try { ok(JSON.parse(t.value)); t.style.borderColor = ''; } catch (e) { t.style.borderColor = 'var(--vermelho)'; aviso('JSON invalido'); } });
      return campo(rot, t);
    },
    area: function (rot, valor, ok) {
      var t = el('textarea', {});
      t.value = valor == null ? '' : valor;
      t.addEventListener('change', function () { ok(t.value); });
      return campo(rot, t);
    }
  };
  function secao(titulo, corpo, opcoes) {
    opcoes = opcoes || {};
    var s = el('div', { classe: 'secao' + (opcoes.fechada ? ' fechada' : '') });
    var cab = el('div', { classe: 'sc' }, [opcoes.icone ? el('span', { html: icone(opcoes.icone), estilo: 'width:16px;height:16px;display:inline-flex;color:' + (opcoes.cor || 'var(--texto2)') }) : null, el('b', { texto: titulo }), opcoes.extra || null]);
    cab.addEventListener('click', function (e) { if (e.target.closest('button')) return; s.classList.toggle('fechada'); });
    var sb = el('div', { classe: 'sb' });
    (Array.isArray(corpo) ? corpo : [corpo]).forEach(function (c) { if (c) sb.appendChild(c); });
    s.appendChild(cab); s.appendChild(sb);
    return s;
  }

  // ---------- historico (desfazer/refazer) ----------
  function Historico(obter, aplicar, aoMudar) {
    this.pilha = []; this.futuro = []; this.obter = obter; this.aplicar = aplicar; this.aoMudar = aoMudar || function () { };
    this.ultimo = JSON.stringify(obter());
  }
  Historico.prototype.marcar = function () {
    var s = JSON.stringify(this.obter());
    if (s === this.ultimo) return false;
    this.pilha.push(this.ultimo); if (this.pilha.length > 80) this.pilha.shift();
    this.futuro = []; this.ultimo = s; this.aoMudar(); return true;
  };
  Historico.prototype.desfazer = function () {
    if (!this.pilha.length) { aviso('Nada para desfazer'); return; }
    this.futuro.push(this.ultimo); this.ultimo = this.pilha.pop();
    this.aplicar(JSON.parse(this.ultimo)); this.aoMudar();
  };
  Historico.prototype.refazer = function () {
    if (!this.futuro.length) return;
    this.pilha.push(this.ultimo); this.ultimo = this.futuro.pop();
    this.aplicar(JSON.parse(this.ultimo)); this.aoMudar();
  };
  Historico.prototype.reiniciar = function () { this.pilha = []; this.futuro = []; this.ultimo = JSON.stringify(this.obter()); };

  function depois(fn, ms) { var t; return function () { clearTimeout(t); t = setTimeout(fn, ms); }; }
  function id(prefixo) { return (prefixo || 'id') + Math.random().toString(36).slice(2, 7); }
  function copiar(o) { return JSON.parse(JSON.stringify(o)); }

  /** Vigia um arquivo: se mudar por fora (zip/IA/editor de codigo), chama aoMudar. */
  function vigiar(rel, aoMudar) {
    var ult = S.modificado(rel);
    var v = { ignorar: function () { ult = S.modificado(rel); }, parado: false };
    v.timer = setInterval(function () {
      if (v.parado) { clearInterval(v.timer); return; }
      var m = S.modificado(rel);
      if (m && m !== ult) { ult = m; aoMudar(); }
    }, 1500);
    return v;
  }

  G.U = {
    params: params, icone: icone, el: el, bt: bt, aviso: aviso, folha: folha, menu: menu, pedir: pedir, confirmar: confirmar,
    escolherArquivo: escolherArquivo, C: C, secao: secao, Historico: Historico, depois: depois, id: id, copiar: copiar, vigiar: vigiar,
    folhas: folhas
  };

  // ganchos chamados pelo Java
  G.Editor = G.Editor || {};
  G.Editor.aoImportar = function (rel) { if (U._aoImportar) { var f = U._aoImportar; U._aoImportar = null; f(rel); } aviso('Importado: ' + rel); };
  /** voltar: fecha folhas e gavetas antes de sair */
  G.Editor._voltarBase = function () {
    if (folhas.length) { folhas[folhas.length - 1].fechar(); return true; }
    if (G.Editor._voltarExtra && G.Editor._voltarExtra()) return true;
    var g = document.querySelector('.gaveta.aberta');
    if (g) { g.classList.remove('aberta'); return true; }
    return false;
  };
})(this);
