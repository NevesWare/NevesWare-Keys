/*!
 * FlowLabs — motor "Flow" (js/flow.js)
 * NAO renomeie nem remova este arquivo. Ele e o motor dos apps e jogos do FlowLabs Studio.
 *
 *  - Nucleo: eventos, funcoes nativas (FlowNative), arquivos do projeto
 *  - Telas: <section data-tela="x">, data-ir="x", data-voltar, Flow.tela(), Flow.voltarTela()
 *  - UI declarativa: telas.json (feito no Designer) vira HTML de verdade
 *  - Jogo 2D: cenas/*.json, objetos, componentes, fisica, scripts, nos, controles na tela
 *  - 3D (fase 4): cena com "dimensao": "3d" usa js/lib/three.min.js se existir
 *
 * Escrito em ES5 para rodar ate em WebViews antigos.
 */
(function (G) {
  'use strict';

  var Flow = G.Flow = G.Flow || {};
  Flow.versaoMotor = '2.0.0';
  var N = G.FlowNative || null;
  var doc = G.document;

  // ===================================================================
  // Utilidades
  // ===================================================================
  function cada(l, fn) { for (var i = 0; i < l.length; i++) fn(l[i], i); }
  function copiar(o) { return o == null ? o : JSON.parse(JSON.stringify(o)); }
  function num(v, p) { v = parseFloat(v); return isNaN(v) ? (p || 0) : v; }
  function ehNum(v) { return typeof v === 'number' || (typeof v === 'string' && v !== '' && !isNaN(v)); }
  function limitar(v, a, b) { return v < a ? a : v > b ? b : v; }
  Flow.util = { cada: cada, copiar: copiar, num: num, limitar: limitar };

  // ===================================================================
  // Eventos
  // ===================================================================
  var eventos = {};
  Flow.ao = function (ev, fn) { (eventos[ev] = eventos[ev] || []).push(fn); return Flow; };
  Flow.tirar = function (ev, fn) {
    var l = eventos[ev]; if (!l) return Flow;
    if (!fn) { delete eventos[ev]; return Flow; }
    var i = l.indexOf(fn); if (i >= 0) l.splice(i, 1); return Flow;
  };
  Flow.emitir = function (ev) {
    var l = eventos[ev]; if (!l || !l.length) return false;
    var args = Array.prototype.slice.call(arguments, 1);
    cada(l.slice(), function (fn) {
      try { fn.apply(null, args); } catch (e) { Flow._erro(e, 'evento "' + ev + '"'); }
    });
    return true;
  };
  Flow._evento = function (ev) { Flow.emitir(ev); };

  /** Loga um erro com "@ arquivo:linha" (o console do Studio abre o arquivo certo). */
  Flow._erro = function (e, onde) {
    var msg = (e && e.message) || String(e), pos = '';
    var st = e && e.stack ? String(e.stack) : '';
    var linhas = st.split('\n');
    for (var i = 0; i < linhas.length; i++) {
      var m = linhas[i].match(/(?:file:\/\/|android_asset\/)[^\s)]*?\/((?:js|scripts|nos|cenas)\/[^\s):]+|[^\/\s):]+\.js):(\d+)(?::\d+)?/);
      if (m && !/\/flow\.js$/.test(m[1]) && m[1] !== 'flow.js') { pos = ' @ ' + m[1] + ':' + m[2]; break; }
    }
    console.error('[' + onde + '] ' + msg + pos);
  };

  // ===================================================================
  // Funcoes nativas (com alternativa no navegador)
  // ===================================================================
  Flow.nativo = !!N;
  Flow.toast = function (msg) {
    msg = String(msg);
    if (N) return N.toast(msg);
    var t = doc.createElement('div');
    t.className = 'flow-toast'; t.textContent = msg;
    doc.body.appendChild(t);
    setTimeout(function () { t.className += ' sai'; }, 1800);
    setTimeout(function () { if (t.parentNode) t.parentNode.removeChild(t); }, 2300);
  };
  Flow.vibrar = function (ms) {
    ms = ms || 40;
    if (N) return N.vibrar(ms | 0);
    if (navigator.vibrate) navigator.vibrate(ms);
  };
  Flow.salvar = function (chave, valor) {
    var s = JSON.stringify(valor === undefined ? null : valor);
    if (N) N.salvar(String(chave), s); else try { localStorage.setItem('flow:' + chave, s); } catch (e) { }
  };
  Flow.ler = function (chave, padrao) {
    var s = N ? N.ler(String(chave)) : (function () { try { return localStorage.getItem('flow:' + chave); } catch (e) { return null; } })();
    if (s == null) return padrao === undefined ? null : padrao;
    try { return JSON.parse(s); } catch (e) { return s; }
  };
  Flow.remover = function (chave) {
    if (N) N.remover(String(chave)); else try { localStorage.removeItem('flow:' + chave); } catch (e) { }
  };
  Flow.compartilhar = function (texto) {
    texto = String(texto);
    if (N) return N.compartilhar(texto);
    if (navigator.share) navigator.share({ text: texto }); else Flow.toast('Compartilhar: ' + texto);
  };
  Flow.abrirLink = function (url) { if (N) N.abrirLink(String(url)); else G.open(url, '_blank'); };
  Flow.info = function () {
    if (N) try { return JSON.parse(N.info()); } catch (e) { }
    return { nome: doc.title, preview: true, navegador: true, android: 0 };
  };
  Flow.sair = function () { if (N) N.sair(); else Flow.toast('sair()'); };
  Flow.telaLigada = function (sim) { if (N && N.telaLigada) N.telaLigada(!!sim); };

  var tratadoresVoltar = [];
  /** fn() deve devolver true se tratou o voltar. */
  Flow.aoVoltar = function (fn) { tratadoresVoltar.push(fn); return Flow; };

  // ---------- arquivos do projeto ----------
  Flow.arquivo = function (rel) {
    rel = String(rel).replace(/^\.\//, '');
    if (N && N.lerArquivo) { var s = N.lerArquivo(rel); return s == null ? null : String(s); }
    try {
      var x = new XMLHttpRequest();
      x.open('GET', rel, false);
      x.send(null);
      return (x.status === 200 || (x.status === 0 && x.responseText)) ? x.responseText : null;
    } catch (e) { return null; }
  };
  Flow.json = function (rel, padrao) {
    var s = Flow.arquivo(rel);
    if (s == null) return padrao === undefined ? null : padrao;
    try { return JSON.parse(s); }
    catch (e) { console.error('JSON invalido em ' + rel + ': ' + e.message + ' @ ' + rel + ':1'); return padrao === undefined ? null : padrao; }
  };
  Flow.projeto = function () { return Flow._projeto || (Flow._projeto = Flow.json('flow.json', {})); };

  // ===================================================================
  // CSS base do motor
  // ===================================================================
  var CSS = [
    '.flow-telas{position:relative;width:100%;min-height:100%}',
    'section[data-tela]{display:none}',
    'section[data-tela].ativa{display:block;animation:flowEntra .22s ease-out}',
    'section.flow-tela.ativa{display:flex;flex-direction:column;min-height:100vh;box-sizing:border-box}',
    '@keyframes flowEntra{from{opacity:0;transform:translateY(8px)}to{opacity:1;transform:none}}',
    '.flow-toast{position:fixed;left:50%;bottom:48px;transform:translateX(-50%);background:rgba(20,16,40,.92);color:#fff;padding:10px 18px;border-radius:20px;font:14px sans-serif;z-index:99999;transition:opacity .4s}',
    '.flow-toast.sai{opacity:0}',
    '.fw{box-sizing:border-box;font-family:var(--flow-fonte,sans-serif)}',
    '.fw-coluna,.fw-cartao{display:flex;flex-direction:column}',
    '.fw-linha{display:flex;flex-direction:row;align-items:center}',
    '.fw-cartao{background:var(--flow-superficie,#fff);border-radius:var(--flow-raio,16px);padding:16px;box-shadow:0 4px 18px rgba(0,0,0,.12)}',
    '.fw-texto{margin:0;color:inherit;white-space:pre-wrap;word-wrap:break-word}',
    '.fw-texto.titulo{font-size:26px;font-weight:700}',
    '.fw-texto.subtitulo{font-size:18px;font-weight:600}',
    '.fw-texto.legenda{font-size:12px;opacity:.7}',
    '.fw-botao{border:0;border-radius:var(--flow-raio,14px);padding:13px 20px;font-size:15px;font-weight:600;background:var(--flow-primaria,#7c6cff);color:#fff;cursor:pointer;transition:transform .08s,filter .15s;-webkit-tap-highlight-color:transparent;font-family:inherit}',
    '.fw-botao:active{transform:scale(.97);filter:brightness(1.1)}',
    '.fw-botao.contorno{background:transparent;color:var(--flow-primaria,#7c6cff);box-shadow:inset 0 0 0 1.5px var(--flow-primaria,#7c6cff)}',
    '.fw-botao.texto{background:transparent;color:var(--flow-primaria,#7c6cff);padding:10px 12px}',
    '.fw-imagem{display:block;max-width:100%;object-fit:cover}',
    '.fw-campo{display:flex;flex-direction:column;gap:6px}',
    '.fw-campo label{font-size:13px;opacity:.75}',
    '.fw-campo input,.fw-campo textarea{font:inherit;font-size:15px;padding:12px 14px;border-radius:12px;border:1px solid rgba(127,127,127,.35);background:rgba(127,127,127,.08);color:inherit;outline:none}',
    '.fw-campo input:focus,.fw-campo textarea:focus{border-color:var(--flow-primaria,#7c6cff)}',
    '.fw-interruptor{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:6px 0}',
    '.fw-interruptor .tr{width:46px;height:28px;border-radius:14px;background:rgba(127,127,127,.4);position:relative;transition:background .2s;flex:none}',
    '.fw-interruptor .tr:after{content:"";position:absolute;left:3px;top:3px;width:22px;height:22px;border-radius:50%;background:#fff;transition:left .2s}',
    '.fw-interruptor.on .tr{background:var(--flow-primaria,#7c6cff)}.fw-interruptor.on .tr:after{left:21px}',
    '.fw-lista{display:flex;flex-direction:column}',
    '.fw-lista .it{display:flex;align-items:center;gap:12px;padding:12px 4px;border-bottom:1px solid rgba(127,127,127,.18);cursor:pointer}',
    '.fw-lista .it:active{background:rgba(127,127,127,.12)}',
    '.fw-lista .it img{width:44px;height:44px;border-radius:10px;object-fit:cover}',
    '.fw-lista .it .t{font-size:15px}.fw-lista .it .s{font-size:12px;opacity:.65}',
    '.fw-abas{display:flex;flex-direction:column}',
    '.fw-abas .cab{display:flex;gap:4px;border-bottom:1px solid rgba(127,127,127,.2);overflow-x:auto}',
    '.fw-abas .cab button{flex:1;background:none;border:0;padding:12px 10px;font:inherit;font-size:14px;color:inherit;opacity:.6;border-bottom:2px solid transparent;white-space:nowrap}',
    '.fw-abas .cab button.on{opacity:1;border-color:var(--flow-primaria,#7c6cff);color:var(--flow-primaria,#7c6cff)}',
    '.fw-abas .pg{display:none;flex-direction:column;padding-top:12px}.fw-abas .pg.on{display:flex}',
    '.fw-menu{display:flex;justify-content:space-around;background:var(--flow-superficie,#fff);box-shadow:0 -2px 14px rgba(0,0,0,.1);padding:6px 4px;flex:none}',
    '.fw-menu.baixo{position:sticky;bottom:0;margin-top:auto;z-index:5}',
    '.fw-menu.topo{position:sticky;top:0;z-index:5}',
    '.fw-menu button{flex:1;background:none;border:0;display:flex;flex-direction:column;align-items:center;gap:2px;padding:6px 2px;font:inherit;font-size:11px;color:inherit;opacity:.6}',
    '.fw-menu button .ic{font-size:20px;line-height:1.1}',
    '.fw-menu button.on{opacity:1;color:var(--flow-primaria,#7c6cff)}',
    '.fw-barra{display:flex;align-items:center;gap:8px;padding:14px 16px;background:var(--flow-primaria,#7c6cff);color:#fff;position:sticky;top:0;z-index:6;flex:none}',
    '.fw-barra h1{font-size:19px;margin:0;font-weight:600;flex:1}',
    '.fw-barra button{background:rgba(255,255,255,.18);border:0;color:inherit;width:34px;height:34px;border-radius:50%;font-size:18px}',
    '.fw-divisor{height:1px;background:rgba(127,127,127,.25);width:100%;flex:none}',
    '.fw-escondido{display:none!important}',
    '.flow-jogo{position:fixed;inset:0;left:0;top:0;right:0;bottom:0;overflow:hidden;background:#000;touch-action:none;-webkit-user-select:none;user-select:none}',
    '.flow-jogo canvas{position:absolute;left:0;top:0;width:100%;height:100%;display:block}',
    '.flow-ctl{position:absolute;bottom:0;left:0;right:0;height:0;z-index:3}',
    '.flow-joy{position:absolute;left:28px;bottom:28px;width:130px;height:130px;border-radius:50%;background:rgba(255,255,255,.08);border:1px solid rgba(255,255,255,.22);-webkit-backdrop-filter:blur(6px);backdrop-filter:blur(6px)}',
    '.flow-joy i{position:absolute;left:50%;top:50%;width:56px;height:56px;margin:-28px 0 0 -28px;border-radius:50%;background:rgba(255,255,255,.35);border:1px solid rgba(255,255,255,.5)}',
    '.flow-bts{position:absolute;right:24px;bottom:30px;display:flex;flex-direction:row-reverse;gap:16px;align-items:flex-end}',
    '.flow-bt{width:70px;height:70px;border-radius:50%;background:rgba(255,255,255,.1);border:1px solid rgba(255,255,255,.3);color:#fff;font:600 20px sans-serif;display:flex;align-items:center;justify-content:center;-webkit-backdrop-filter:blur(6px);backdrop-filter:blur(6px)}',
    '.flow-bt.on{background:rgba(255,255,255,.35)}',
    '.flow-bt:nth-child(2){margin-bottom:46px}',
    '.flow-dpad{position:absolute;left:24px;bottom:24px;width:150px;height:150px}',
    '.flow-dpad.setas{width:170px;height:70px}',
    '.flow-dp{position:absolute;width:50px;height:50px;border-radius:14px;background:rgba(255,255,255,.12);border:1px solid rgba(255,255,255,.3);color:#fff;display:flex;align-items:center;justify-content:center;font:18px sans-serif;-webkit-backdrop-filter:blur(6px);backdrop-filter:blur(6px)}',
    '.flow-dp.on{background:rgba(255,255,255,.4)}',
    '.flow-dp.cima{left:50px;top:0}.flow-dp.baixo{left:50px;bottom:0}.flow-dp.esq{left:0;top:50px}.flow-dp.dir{right:0;top:50px}',
    '.flow-dpad.setas .flow-dp{width:70px;height:70px;top:0}.flow-dpad.setas .esq{left:0}.flow-dpad.setas .dir{right:0;left:auto}'
  ].join('\n');

  function injetarCss() {
    if (doc.getElementById('flow-css')) return;
    var s = doc.createElement('style');
    s.id = 'flow-css';
    s.textContent = CSS;
    (doc.head || doc.documentElement).insertBefore(s, (doc.head || doc.documentElement).firstChild);
  }

  // ===================================================================
  // Telas
  // ===================================================================
  Flow.telas = Flow.telas || {};
  var pilha = [];

  function secoes() { return doc.querySelectorAll('section[data-tela]'); }
  function secao(nome) { return doc.querySelector('section[data-tela="' + nome + '"]'); }

  Flow.telaAtual = function () { return pilha.length ? pilha[pilha.length - 1] : null; };

  function mostrar(nome, anterior) {
    var s = secao(nome);
    if (!s) { console.error('Tela nao existe: "' + nome + '"'); return false; }
    if (anterior && Flow.telas[anterior] && Flow.telas[anterior].fechar) {
      try { Flow.telas[anterior].fechar(); } catch (e) { Flow._erro(e, 'tela ' + anterior + '.fechar'); }
    }
    cada(secoes(), function (x) { x.classList.remove('ativa'); });
    s.classList.add('ativa');
    try { G.scrollTo(0, 0); } catch (e) { }
    if (s.getAttribute('data-titulo')) doc.title = s.getAttribute('data-titulo');
    atualizarMenus(nome);
    if (Flow.telas[nome] && Flow.telas[nome].abrir) {
      try { Flow.telas[nome].abrir(); } catch (e) { Flow._erro(e, 'tela ' + nome + '.abrir'); }
    }
    Flow.emitir('tela:' + nome);
    Flow.emitir('tela', nome);
    return true;
  }

  /** Abre a tela (empilha). opcoes.substituir troca a atual sem empilhar. */
  Flow.tela = function (nome, opcoes) {
    if (nome == null) return Flow.telaAtual();
    var ant = Flow.telaAtual();
    if (ant === nome) return true;
    if (!secao(nome)) { console.error('Tela nao existe: "' + nome + '"'); return false; }
    if (opcoes && opcoes.substituir && pilha.length) pilha[pilha.length - 1] = nome;
    else if (opcoes && opcoes.raiz) pilha = [nome];
    else pilha.push(nome);
    return mostrar(nome, ant);
  };

  Flow.voltarTela = function () {
    if (pilha.length <= 1) return false;
    var ant = pilha.pop();
    mostrar(pilha[pilha.length - 1], ant);
    return true;
  };

  /** Chamado pelo Android no botao voltar: true = tratado. */
  Flow._voltar = function () {
    for (var i = tratadoresVoltar.length - 1; i >= 0; i--) {
      try { if (tratadoresVoltar[i]() === true) return true; } catch (e) { Flow._erro(e, 'aoVoltar'); }
    }
    if (Flow.jogo && Flow.jogo._voltar && Flow.jogo._voltar()) return true;
    return Flow.voltarTela();
  };

  function atualizarMenus(tela) {
    cada(doc.querySelectorAll('.fw-menu button[data-tela]'), function (b) {
      b.classList.toggle('on', b.getAttribute('data-tela') === tela);
    });
  }

  // cliques em data-ir / data-voltar (para HTML escrito a mao)
  function cliques(e) {
    var el = e.target;
    while (el && el !== doc) {
      if (el.getAttribute) {
        if (el.hasAttribute('data-ir')) { e.preventDefault(); Flow.tela(el.getAttribute('data-ir')); return; }
        if (el.hasAttribute('data-voltar')) { e.preventDefault(); Flow.voltarTela(); return; }
      }
      el = el.parentNode;
    }
  }

  // ===================================================================
  // UI declarativa (telas.json feito no Designer)
  // ===================================================================
  var ui = Flow.ui = {};
  var porId = {};
  ui.porId = porId;

  function px(v) {
    if (v == null || v === '') return '';
    if (typeof v === 'number') return v + 'px';
    if (v === 'cheia' || v === 'cheio') return '100%';
    if (v === 'auto') return 'auto';
    if (/^-?\d+(\.\d+)?$/.test(v)) return v + 'px';
    return v;
  }
  function caixa(v) {
    if (v == null || v === '') return '';
    if (typeof v === 'number') return v + 'px';
    return String(v).split(/[\s,]+/).map(px).join(' ');
  }
  var ALINHAR = { inicio: 'flex-start', centro: 'center', fim: 'flex-end', esticar: 'stretch' };
  var DISTRIBUIR = { inicio: 'flex-start', centro: 'center', fim: 'flex-end', entre: 'space-between', redor: 'space-around', igual: 'space-evenly' };
  var TXT_ALINHAR = { esquerda: 'left', centro: 'center', direita: 'right', justificar: 'justify' };

  /** Aplica as propriedades visuais comuns. */
  ui.estilizar = function (el, p) {
    var s = el.style;
    if (p.largura != null && p.largura !== '') s.width = px(p.largura);
    if (p.altura != null && p.altura !== '') s.height = px(p.altura);
    if (p.minAltura) s.minHeight = px(p.minAltura);
    if (p.margem != null && p.margem !== '') s.margin = caixa(p.margem);
    if (p.preenchimento != null && p.preenchimento !== '') s.padding = caixa(p.preenchimento);
    if (p.fundo) {
      if (p.fundo === 'vidro') { s.background = 'rgba(255,255,255,.12)'; s.backdropFilter = s.webkitBackdropFilter = 'blur(14px)'; s.border = '1px solid rgba(255,255,255,.18)'; }
      else if (/gradient|url\(/.test(p.fundo)) s.background = p.fundo;
      else s.backgroundColor = p.fundo;
    }
    if (p.imagemFundo) { s.backgroundImage = 'url("' + p.imagemFundo + '")'; s.backgroundSize = 'cover'; s.backgroundPosition = 'center'; }
    if (p.cor) s.color = p.cor;
    if (p.tamanhoFonte) s.fontSize = px(p.tamanhoFonte);
    if (p.negrito) s.fontWeight = '700';
    if (p.italico) s.fontStyle = 'italic';
    if (p.fonte) s.fontFamily = p.fonte;
    if (p.alinharTexto) s.textAlign = TXT_ALINHAR[p.alinharTexto] || p.alinharTexto;
    if (p.raio != null && p.raio !== '') s.borderRadius = px(p.raio);
    if (p.borda) s.border = /\s/.test(p.borda) ? p.borda : '1px solid ' + p.borda;
    if (p.sombra) s.boxShadow = p.sombra === true ? '0 6px 20px rgba(0,0,0,.18)' : (ehNum(p.sombra) ? '0 ' + p.sombra / 2 + 'px ' + p.sombra * 2 + 'px rgba(0,0,0,.2)' : p.sombra);
    if (p.opacidade != null && p.opacidade !== '') s.opacity = p.opacidade;
    if (p.peso) { s.flex = p.peso + ' 1 0'; if (!p.altura) s.minHeight = '0'; }
    if (p.espaco != null && p.espaco !== '') s.gap = px(p.espaco);
    if (p.alinhar) s.alignItems = ALINHAR[p.alinhar] || p.alinhar;
    if (p.distribuir) s.justifyContent = DISTRIBUIR[p.distribuir] || p.distribuir;
    if (p.alinharSe) s.alignSelf = ALINHAR[p.alinharSe] || p.alinharSe;
    if (p.rolavel) { s.overflowY = 'auto'; s.webkitOverflowScrolling = 'touch'; }
    if (p.quebrar) s.flexWrap = 'wrap';
    if (p.estiloCss) s.cssText += ';' + p.estiloCss;
    if (p.classe) el.className += ' ' + p.classe;
    if (p.visivel === false) el.classList.add('fw-escondido');
  };

  function filhos(el, node, ctx) {
    cada(node.filhos || [], function (f) { var c = ui.construir(f, ctx); if (c) el.appendChild(c); });
  }

  function tag(nome, classe) { var e = doc.createElement(nome); e.className = 'fw ' + classe; return e; }

  /** Construtores por tipo de componente. Para criar um tipo novo: Flow.ui.tipos.meu = function(node, ctx){ return elemento; } */
  ui.tipos = {
    coluna: function (n, ctx) { var e = tag('div', 'fw-coluna'); filhos(e, n, ctx); return e; },
    linha: function (n, ctx) { var e = tag('div', 'fw-linha'); filhos(e, n, ctx); return e; },
    cartao: function (n, ctx) { var e = tag('div', 'fw-cartao'); filhos(e, n, ctx); return e; },
    texto: function (n) {
      var p = n.props || {};
      var e = tag(p.estilo === 'titulo' ? 'h1' : p.estilo === 'subtitulo' ? 'h2' : 'p', 'fw-texto ' + (p.estilo || ''));
      e.textContent = p.texto == null ? '' : p.texto;
      return e;
    },
    botao: function (n) {
      var p = n.props || {};
      var e = tag('button', 'fw-botao ' + (p.variante || ''));
      e.type = 'button';
      e.textContent = (p.icone ? p.icone + '  ' : '') + (p.texto == null ? 'Botao' : p.texto);
      return e;
    },
    imagem: function (n) {
      var p = n.props || {};
      var e = tag('img', 'fw-imagem');
      if (p.src) e.src = p.src;
      e.alt = p.descricao || '';
      e.style.objectFit = p.ajuste === 'conter' ? 'contain' : p.ajuste === 'esticar' ? 'fill' : 'cover';
      if (!p.src) { e.style.background = 'rgba(127,127,127,.2)'; e.style.minHeight = '80px'; }
      return e;
    },
    campo: function (n, ctx) {
      var p = n.props || {};
      var e = tag('div', 'fw-campo');
      if (p.rotulo) { var l = doc.createElement('label'); l.textContent = p.rotulo; e.appendChild(l); }
      var i = doc.createElement(p.tipoCampo === 'multilinha' ? 'textarea' : 'input');
      if (p.tipoCampo !== 'multilinha') i.type = { numero: 'number', senha: 'password', email: 'email', telefone: 'tel', data: 'date' }[p.tipoCampo] || 'text';
      else i.rows = p.linhas || 4;
      i.placeholder = p.dica || '';
      i.value = p.valor == null ? '' : p.valor;
      if (ctx && ctx.design) i.readOnly = true;
      e.appendChild(i);
      e._entrada = i;
      return e;
    },
    interruptor: function (n, ctx) {
      var p = n.props || {};
      var e = tag('div', 'fw-interruptor' + (p.valor ? ' on' : ''));
      var t = doc.createElement('span'); t.textContent = p.texto || '';
      var tr = doc.createElement('span'); tr.className = 'tr';
      e.appendChild(t); e.appendChild(tr);
      return e;
    },
    lista: function (n, ctx) {
      var e = tag('div', 'fw-lista');
      preencherLista(e, n, (n.props || {}).itens || [], ctx);
      return e;
    },
    abas: function (n, ctx) {
      var p = n.props || {};
      var e = tag('div', 'fw-abas');
      var cab = doc.createElement('div'); cab.className = 'cab';
      e.appendChild(cab);
      var nomes = p.abas || [];
      var pgs = [];
      cada(nomes, function (nome, i) {
        var b = doc.createElement('button'); b.type = 'button'; b.textContent = nome;
        cab.appendChild(b);
        var pg = doc.createElement('div'); pg.className = 'pg';
        var f = (n.filhos || [])[i];
        if (f) { var c = ui.construir(f, ctx); if (c) pg.appendChild(c); }
        e.appendChild(pg);
        pgs.push(pg);
        b.addEventListener('click', function (ev) {
          if (ctx && ctx.design) return;
          ui.aba(n.id, i);
        });
      });
      e._abas = { cab: cab, pgs: pgs };
      selecionarAba(e, p.inicial || 0);
      return e;
    },
    menu: function (n, ctx) {
      var p = n.props || {};
      var e = tag('nav', 'fw-menu ' + (p.posicao || 'baixo'));
      cada(p.itens || [], function (it, i) {
        if (typeof it === 'string') it = { texto: it };
        var b = doc.createElement('button'); b.type = 'button';
        if (it.tela) b.setAttribute('data-tela', it.tela);
        b.innerHTML = '<span class="ic"></span><span class="tx"></span>';
        b.firstChild.textContent = it.icone || '•';
        b.lastChild.textContent = it.texto || '';
        b.addEventListener('click', function () {
          if (ctx && ctx.design) return;
          if (it.tela) Flow.tela(it.tela, { raiz: p.raiz !== false });
          if (it.acao) Flow.executarAcao(it.acao, { id: n.id });
          Flow.emitir('menu:' + n.id, i, it);
        });
        e.appendChild(b);
      });
      return e;
    },
    barra: function (n, ctx) {
      var p = n.props || {};
      var e = tag('header', 'fw-barra');
      if (p.voltar) {
        var b = doc.createElement('button'); b.type = 'button'; b.textContent = '‹';
        b.addEventListener('click', function () { if (!(ctx && ctx.design)) Flow.voltarTela(); });
        e.appendChild(b);
      }
      var h = doc.createElement('h1'); h.textContent = p.titulo || '';
      e.appendChild(h);
      return e;
    },
    espaco: function (n) {
      var e = tag('div', 'fw-espaco');
      var p = n.props || {};
      e.style.flex = 'none';
      e.style.height = px(p.altura == null ? 16 : p.altura);
      if (p.largura) e.style.width = px(p.largura);
      return e;
    },
    divisor: function () { return tag('div', 'fw-divisor'); },
    html: function (n) { var e = tag('div', 'fw-html'); e.innerHTML = (n.props || {}).html || ''; return e; }
  };
  ui.CONTEINERES = { coluna: 1, linha: 1, cartao: 1, abas: 1 };

  function preencherLista(e, n, itens, ctx) {
    e.innerHTML = '';
    cada(itens, function (it, i) {
      if (typeof it !== 'object' || it === null) it = { titulo: String(it) };
      var d = doc.createElement('div'); d.className = 'it';
      if (it.imagem) { var im = doc.createElement('img'); im.src = it.imagem; d.appendChild(im); }
      var tx = doc.createElement('div');
      var t = doc.createElement('div'); t.className = 't'; t.textContent = it.titulo == null ? '' : it.titulo; tx.appendChild(t);
      if (it.subtitulo) { var s = doc.createElement('div'); s.className = 's'; s.textContent = it.subtitulo; tx.appendChild(s); }
      d.appendChild(tx);
      d.addEventListener('click', function () {
        if (ctx && ctx.design) return;
        var p = n.props || {};
        if (p.aoTocarItem) Flow.executarAcao(p.aoTocarItem, { id: n.id, indice: i, item: it });
        Flow.emitir('item:' + n.id, i, it);
      });
      e.appendChild(d);
    });
    if (!itens.length && ctx && ctx.design) {
      var v = doc.createElement('div'); v.className = 'it'; v.style.opacity = '.5'; v.textContent = '(lista vazia)'; e.appendChild(v);
    }
  }

  function selecionarAba(e, i) {
    if (!e._abas) return;
    cada(e._abas.cab.children, function (b, k) { b.classList.toggle('on', k === i); });
    cada(e._abas.pgs, function (pg, k) { pg.classList.toggle('on', k === i); });
  }

  /** Monta o elemento HTML de um no da arvore. ctx.design = modo editor (sem acoes). */
  ui.construir = function (node, ctx) {
    if (!node || !node.tipo) return null;
    var f = ui.tipos[node.tipo];
    if (!f) { console.warn('Componente desconhecido: ' + node.tipo); f = ui.tipos.coluna; }
    var el = f(node, ctx || {});
    var p = node.props || {};
    ui.estilizar(el, p);
    if (node.id) {
      el.setAttribute('data-flow-id', node.id);
      if (!(ctx && ctx.design)) { el.id = node.id; porId[node.id] = el; }
    }
    el._flow = node;
    if (ctx && ctx.design) { if (node._k != null) el.setAttribute('data-k', node._k); return el; }
    ligarEventos(el, node);
    return el;
  };

  function ligarEventos(el, node) {
    var p = node.props || {};
    var t = node.tipo;
    if (t === 'campo') {
      var i = el._entrada;
      i.addEventListener('input', function () { Flow.emitir('mudou:' + node.id, i.value); });
      i.addEventListener('keydown', function (ev) { if (ev.keyCode === 13 && t !== 'multilinha') Flow.emitir('enviar:' + node.id, i.value); });
      return;
    }
    if (t === 'interruptor') {
      el.addEventListener('click', function () {
        el.classList.toggle('on');
        Flow.emitir('mudou:' + node.id, el.classList.contains('on'));
      });
      return;
    }
    if (t === 'lista' || t === 'abas' || t === 'menu') return;
    if (p.aoTocar || t === 'botao' || t === 'imagem' || t === 'cartao' || t === 'texto' || t === 'linha' || t === 'coluna') {
      el.addEventListener('click', function (ev) {
        if (ev.target !== el && el.tagName !== 'BUTTON' && t !== 'imagem') {
          // o toque foi num filho que tem acao propria
          var x = ev.target;
          while (x && x !== el) { if (x._flow && (x._flow.props || {}).aoTocar) return; x = x.parentNode; }
        }
        if (p.aoTocar) Flow.executarAcao(p.aoTocar, { id: node.id });
        if (node.id) Flow.emitir('toque:' + node.id);
      });
      if (p.aoTocar && p.aoTocar.tipo !== 'nada') el.style.cursor = 'pointer';
    }
  }

  /** Executa uma acao do Designer: {tipo:'ir',tela} | voltar | toast | link | js | evento | vibrar */
  Flow.executarAcao = function (a, ctx) {
    if (!a) return;
    if (typeof a === 'string') a = { tipo: 'js', codigo: a };
    try {
      switch (a.tipo) {
        case 'ir': Flow.tela(a.tela); break;
        case 'voltar': Flow.voltarTela(); break;
        case 'toast': Flow.toast(a.texto || ''); break;
        case 'link': Flow.abrirLink(a.url || ''); break;
        case 'vibrar': Flow.vibrar(a.ms || 40); break;
        case 'compartilhar': Flow.compartilhar(a.texto || ''); break;
        case 'evento': Flow.emitir(a.nome || '', ctx); break;
        case 'sair': Flow.sair(); break;
        case 'js': (new Function('Flow', 'ctx', a.codigo || ''))(Flow, ctx || {}); break;
      }
    } catch (e) { Flow._erro(e, 'acao ' + (a.tipo || '') + (ctx && ctx.id ? ' de ' + ctx.id : '')); }
  };

  // ---------- API para o codigo (app.js / blocos) ----------
  ui.el = function (id) { return porId[id] || doc.getElementById(id); };
  ui.texto = function (id, v) {
    var e = ui.el(id); if (!e) { console.warn('Componente nao existe: ' + id); return ''; }
    if (e._entrada) { if (v === undefined) return e._entrada.value; e._entrada.value = v; return v; }
    if (e._flow && e._flow.tipo === 'botao') { if (v === undefined) return e.textContent; e.textContent = v; return v; }
    if (e._flow && e._flow.tipo === 'barra') { var h = e.querySelector('h1'); if (v === undefined) return h.textContent; h.textContent = v; return v; }
    if (e._flow && e._flow.tipo === 'interruptor') { var s = e.firstChild; if (v === undefined) return s.textContent; s.textContent = v; return v; }
    if (v === undefined) return e.textContent;
    e.textContent = v; return v;
  };
  ui.valor = function (id, v) {
    var e = ui.el(id); if (!e) return null;
    if (e._flow && e._flow.tipo === 'interruptor') {
      if (v === undefined) return e.classList.contains('on');
      e.classList.toggle('on', !!v); return !!v;
    }
    if (e._entrada) {
      if (v === undefined) return e._entrada.type === 'number' ? num(e._entrada.value) : e._entrada.value;
      e._entrada.value = v; return v;
    }
    return ui.texto(id, v);
  };
  ui.mostrar = function (id, sim) { var e = ui.el(id); if (e) e.classList.toggle('fw-escondido', sim === false); };
  ui.esconder = function (id) { ui.mostrar(id, false); };
  ui.imagem = function (id, src) { var e = ui.el(id); if (e) e.src = src; };
  ui.estilo = function (id, prop, valor) { var e = ui.el(id); if (e) { var o = {}; o[prop] = valor; ui.estilizar(e, o); } };
  ui.lista = function (id, itens) {
    var e = ui.el(id); if (!e || !e._flow) return;
    e._flow.props = e._flow.props || {};
    e._flow.props.itens = itens || [];
    preencherLista(e, e._flow, e._flow.props.itens, {});
  };
  ui.itens = function (id) { var e = ui.el(id); return e && e._flow ? ((e._flow.props || {}).itens || []) : []; };
  ui.adicionarItem = function (id, item) { var l = ui.itens(id).slice(); l.push(item); ui.lista(id, l); };
  ui.removerItem = function (id, i) { var l = ui.itens(id).slice(); l.splice(i, 1); ui.lista(id, l); };
  ui.aba = function (id, i) {
    var e = ui.el(id); if (!e) return;
    selecionarAba(e, i);
    Flow.emitir('aba:' + id, i);
  };

  /** Aplica o tema (cores) do telas.json em variaveis CSS. */
  ui.tema = function (t, alvo) {
    t = t || {};
    var s = (alvo || doc.documentElement).style;
    if (t.primaria) s.setProperty('--flow-primaria', t.primaria);
    if (t.superficie) s.setProperty('--flow-superficie', t.superficie);
    if (t.raio != null) s.setProperty('--flow-raio', px(t.raio));
    if (t.fonte) s.setProperty('--flow-fonte', t.fonte);
    if (t.fundo) s.setProperty('--flow-fundo', t.fundo);
    if (t.texto) s.setProperty('--flow-texto', t.texto);
  };

  /** Cria a <section> de uma tela do telas.json. */
  ui.construirTela = function (tela, ctx, tema) {
    var s = doc.createElement('section');
    s.setAttribute('data-tela', tela.nome);
    s.className = 'flow-tela fw';
    if (tela.titulo) s.setAttribute('data-titulo', tela.titulo);
    tema = tema || {};
    s.style.background = tela.fundo || tema.fundo || '';
    s.style.color = tela.corTexto || tema.texto || '';
    var raiz = tela.raiz || { tipo: 'coluna', filhos: [] };
    var el = ui.construir(raiz, ctx);
    if (el) {
      el.style.flex = el.style.flex || '1 0 auto';
      s.appendChild(el);
    }
    return s;
  };

  // ---------- layouts em XML (telas/*.xml), estilo Android ----------
  // <Tela nome="inicio"> <Coluna preenchimento="16"> <Botao id="b1" texto="OK" aoTocar="ir:sobre"/> </Coluna> </Tela>
  function valorAttr(v) {
    if (v === 'true') return true;
    if (v === 'false') return false;
    if (/^-?\d+(\.\d+)?$/.test(v)) return Number(v);
    return v;
  }
  /** "ir:sobre" | "voltar" | "toast:Ola" | "link:url" | "vibrar:40" | "compartilhar:t" | "sair" | "js:codigo" | "evento:nome" */
  ui.acaoDeTexto = function (s) {
    if (s == null || s === '') return null;
    s = String(s);
    var i = s.indexOf(':'), t = i < 0 ? s : s.slice(0, i), r = i < 0 ? '' : s.slice(i + 1);
    switch (t) {
      case 'ir': return { tipo: 'ir', tela: r };
      case 'voltar': return { tipo: 'voltar' };
      case 'toast': return { tipo: 'toast', texto: r };
      case 'link': return { tipo: 'link', url: r };
      case 'vibrar': return { tipo: 'vibrar', ms: Number(r) || 40 };
      case 'compartilhar': return { tipo: 'compartilhar', texto: r };
      case 'sair': return { tipo: 'sair' };
      case 'evento': return { tipo: 'evento', nome: r };
      case 'js': return { tipo: 'js', codigo: r };
    }
    return { tipo: 'js', codigo: s };
  };
  var ACOES = { aoTocar: 1, aoTocarItem: 1 };
  /** Converte um elemento XML num no da arvore (o mesmo formato do construtor). */
  ui.xmlParaNo = function (x, chaves) {
    var tag = x.tagName;
    var tipo = tag.charAt(0).toLowerCase() + tag.slice(1);
    var n = { tipo: tipo, props: {}, filhos: [] };
    if (chaves) { n._k = chaves.length; chaves.push(x); }
    for (var i = 0; i < x.attributes.length; i++) {
      var a = x.attributes[i];
      if (a.name === 'id') n.id = a.value;
      else if (ACOES[a.name]) n.props[a.name] = ui.acaoDeTexto(a.value);
      else if (a.name === 'abas' || a.name === 'itens') continue;
      else n.props[a.name] = valorAttr(a.value);
    }
    var kids = [];
    for (var k = 0; k < x.childNodes.length; k++) if (x.childNodes[k].nodeType === 1) kids.push(x.childNodes[k]);
    if (tipo === 'texto' && n.props.texto == null) n.props.texto = (x.textContent || '').trim();
    if (tipo === 'html') { n.props.html = x.innerHTML || ''; return n; }
    if (tipo === 'lista' || tipo === 'menu') {
      n.props.itens = kids.filter(function (c) { return c.tagName === 'Item'; }).map(function (c) {
        var o = {}; for (var j = 0; j < c.attributes.length; j++) o[c.attributes[j].name] = c.attributes[j].name === 'acao' ? ui.acaoDeTexto(c.attributes[j].value) : c.attributes[j].value;
        return o;
      });
      return n;
    }
    if (tipo === 'abas') {
      n.props.abas = [];
      kids.forEach(function (c) {
        if (c.tagName !== 'Aba') return;
        n.props.abas.push(c.getAttribute('titulo') || '');
        var col = ui.xmlParaNo(c, chaves);
        col.tipo = 'coluna';
        n.filhos.push(col);
      });
      return n;
    }
    kids.forEach(function (c) { n.filhos.push(ui.xmlParaNo(c, chaves)); });
    return n;
  };
  /** Le o texto XML de uma tela: {nome, titulo, fundo, corTexto, raiz} */
  ui.telaDeXml = function (texto, chaves, arquivo) {
    var d = new DOMParser().parseFromString(texto, 'application/xml');
    var erro = d.getElementsByTagName('parsererror')[0];
    if (erro) throw new Error('XML invalido' + (arquivo ? ' em ' + arquivo : '') + ': ' + (erro.textContent || '').split('\n')[0]);
    var r = d.documentElement;
    var t = { nome: r.getAttribute('nome') || (arquivo || 'tela').replace(/^.*\//, '').replace(/\.xml$/, ''), titulo: r.getAttribute('titulo') || '', fundo: r.getAttribute('fundo') || '', corTexto: r.getAttribute('corTexto') || '' };
    if (r.tagName === 'Tela') {
      var raiz = ui.xmlParaNo(r, chaves);
      raiz.tipo = 'coluna';
      delete raiz.props.nome; delete raiz.props.titulo; delete raiz.props.fundo; delete raiz.props.corTexto;
      t.raiz = raiz;
    } else t.raiz = ui.xmlParaNo(r, chaves);
    return t;
  };

  /** Le as telas (flow.json "telas": ["telas/inicio.xml", ...] ou o antigo telas.json) e cria as secoes. */
  ui.carregar = function () {
    var proj = Flow.projeto() || {};
    var dados = null;
    if (proj.telas && proj.telas.length) {
      dados = { inicial: proj.telaInicial, telas: [] };
      cada(proj.telas, function (arq) {
        var tx = Flow.arquivo(arq);
        if (tx == null) { console.error('Tela nao encontrada: ' + arq + ' @ flow.json:1'); return; }
        try { dados.telas.push(ui.telaDeXml(tx, null, arq)); }
        catch (e) { console.error(e.message + ' @ ' + arq + ':1'); }
      });
    } else dados = Flow.json('telas.json');
    if (!dados || !dados.telas || !dados.telas.length) return null;
    ui.dados = dados;
    ui.tema(dados.tema);
    var alvo = doc.getElementById('flow-telas');
    if (!alvo) { alvo = doc.createElement('div'); alvo.id = 'flow-telas'; doc.body.insertBefore(alvo, doc.body.firstChild); }
    alvo.className = 'flow-telas';
    cada(dados.telas, function (t) {
      if (secao(t.nome)) return; // HTML escrito a mao tem prioridade
      alvo.appendChild(ui.construirTela(t, {}, dados.tema));
    });
    return dados;
  };

  // ===================================================================
  // Inicio
  // ===================================================================
  function iniciar() {
    injetarCss();
    doc.addEventListener('click', cliques, false);
    var dados = null;
    try { dados = ui.carregar(); } catch (e) { Flow._erro(e, 'telas.json'); }
    var inicial = null;
    var hash = (G.location.hash || '').replace(/^#/, '');
    var mh = hash.match(/(?:^|&)tela=([^&]+)/);
    if (mh && secao(decodeURIComponent(mh[1]))) inicial = decodeURIComponent(mh[1]);
    if (!inicial && dados && dados.inicial && secao(dados.inicial)) inicial = dados.inicial;
    if (!inicial) { var at = doc.querySelector('section[data-tela].ativa'); if (at) inicial = at.getAttribute('data-tela'); }
    if (!inicial) { var pr = doc.querySelector('section[data-tela]'); if (pr) inicial = pr.getAttribute('data-tela'); }
    if (inicial) { pilha = [inicial]; mostrar(inicial, null); }
    Flow.emitir('iniciar');
    Flow._iniciado = true;
  }

  Flow.pronto = function (fn) { if (Flow._iniciado) fn(); else Flow.ao('iniciar', fn); };

  if (doc) {
    injetarCss();
    if (doc.readyState === 'loading') doc.addEventListener('DOMContentLoaded', iniciar);
    else setTimeout(iniciar, 0);
  }
})(this);

/* ======================================================================
 * Flow.jogo — motor de jogo 2D (Canvas)
 *
 * Cena (cenas/x.json):
 *  { "nome", "fundo", "resolucao":{"largura","altura"}, "gravidade":[0,980],
 *    "camera":{"x","y","zoom","seguir":"Jogador"}, "pixelado":false,
 *    "controles":{"joystick":true,"botoes":["A","B"]}, "dimensao":"2d"|"3d",
 *    "objetos":[ { "id","nome","tag","x","y","rotacao","escalaX","escalaY","camada","ativo",
 *                  "componentes":[ {"tipo":"sprite"|"colisor"|"fisica"|"script"|"nos"|"animacao"|
 *                                    "som"|"texto"|"particulas"|"tilemap"|"malha", ...} ] } ] }
 *
 * Script (scripts/x.js):
 *  Flow.script('x', { iniciar:function(obj,jogo){}, atualizar:function(obj,jogo,dt){},
 *                     aoColidir:function(obj,outro,jogo){}, aoSeparar:..., aoTocar:function(obj,toque,jogo){} });
 * ==================================================================== */
(function (G) {
  'use strict';
  var Flow = G.Flow, doc = G.document;
  var cada = Flow.util.cada, num = Flow.util.num, copiar = Flow.util.copiar, limitar = Flow.util.limitar;
  var RAD = Math.PI / 180;

  // ---------------- scripts ----------------
  var scripts = {};
  Flow.scripts = scripts;
  Flow.script = function (nome, def) { scripts[nome] = def || {}; return def; };

  // ---------------- imagens ----------------
  var imagens = {};
  function imagem(src) {
    if (!src) return null;
    var im = imagens[src];
    if (!im) {
      im = new Image();
      im._ok = false;
      im.onload = function () { im._ok = true; };
      im.onerror = function () { im._erro = true; console.warn('Imagem nao encontrada: ' + src); };
      im.src = (Flow._baseImagens || '') + src;
      imagens[src] = im;
    }
    return im;
  }
  Flow.imagem = imagem;

  // ---------------- som ----------------
  var sons = {};
  var som = Flow.som = {
    mudo: false,
    tocar: function (arq, op) {
      if (!arq) return null;
      op = op || {};
      try {
        var a = sons[arq];
        if (!a || op.novo || (!a.paused && !op.loop)) { a = new Audio(arq); if (!sons[arq] || !op.novo) sons[arq] = a; }
        a.loop = !!op.loop;
        a.volume = limitar(op.volume == null ? 1 : num(op.volume, 1), 0, 1);
        a.muted = som.mudo;
        a.currentTime = 0;
        var pr = a.play();
        if (pr && pr.catch) pr.catch(function () { });
        return a;
      } catch (e) { return null; }
    },
    parar: function (arq) {
      if (arq) { if (sons[arq]) sons[arq].pause(); return; }
      for (var k in sons) if (sons.hasOwnProperty(k)) sons[k].pause();
    },
    musica: function (arq, volume) { return som.tocar(arq, { loop: true, volume: volume == null ? 0.6 : volume }); },
    silenciar: function (sim) {
      som.mudo = sim !== false;
      for (var k in sons) if (sons.hasOwnProperty(k)) sons[k].muted = som.mudo;
    }
  };

  // ---------------- entrada ----------------
  var entrada = Flow.entrada = {
    eixoX: 0, eixoY: 0,
    toque: { ativo: false, comecou: false, terminou: false, x: 0, y: 0, telaX: 0, telaY: 0 },
    acel: { x: 0, y: 0, z: 0 },
    _bt: {}, _btAnt: {}, _teclas: {},
    botao: function (n) { return !!entrada._bt[n]; },
    pressionou: function (n) { return !!entrada._bt[n] && !entrada._btAnt[n]; },
    soltou: function (n) { return !entrada._bt[n] && !!entrada._btAnt[n]; },
    tecla: function (k) { return !!entrada._teclas[k]; },
    _joyX: 0, _joyY: 0, _trava: {}
  };
  var MAPA_TECLAS = { ' ': 'A', z: 'A', j: 'A', Enter: 'A', x: 'B', k: 'B', c: 'C', l: 'C', v: 'D' };
  function teclado(e, baixo) {
    entrada._teclas[e.key] = baixo;
    var b = MAPA_TECLAS[e.key] || MAPA_TECLAS[(e.key || '').toLowerCase()];
    if (b) { entrada._btK = entrada._btK || {}; entrada._btK[b] = baixo; if (baixo) entrada._trava[b] = true; }
  }
  if (doc) {
    G.addEventListener('keydown', function (e) { teclado(e, true); });
    G.addEventListener('keyup', function (e) { teclado(e, false); });
    G.addEventListener('devicemotion', function (e) {
      var a = e.accelerationIncludingGravity;
      if (a) { entrada.acel.x = -(a.x || 0); entrada.acel.y = a.y || 0; entrada.acel.z = a.z || 0; }
    });
  }
  function atualizarEntrada() {
    var t = entrada._teclas, kx = 0, ky = 0;
    if (t.ArrowLeft || t.a || t.A) kx -= 1;
    if (t.ArrowRight || t.d || t.D) kx += 1;
    if (t.ArrowUp || t.w || t.W) ky -= 1;
    if (t.ArrowDown || t.s || t.S) ky += 1;
    entrada.eixoX = limitar(kx + entrada._joyX, -1, 1);
    entrada.eixoY = limitar(ky + entrada._joyY, -1, 1);
    entrada._btAnt = entrada._btNow || {};
    var bt = {}, k;
    var tela = entrada._btTela || {}, tec = entrada._btK || {};
    for (k in tela) if (tela[k]) bt[k] = true;
    for (k in tec) if (tec[k]) bt[k] = true;
    // toques rapidos (aperta e solta no mesmo quadro) tambem contam
    for (k in entrada._trava) if (entrada._trava[k]) bt[k] = true;
    entrada._trava = {};
    entrada._bt = bt;
    entrada._btNow = bt;
  }

  // ---------------- objetos ----------------
  var proxId = 1;
  function Obj(def, jogo) {
    this.def = def;
    this.id = def.id || ('o' + (proxId++));
    this.nome = def.nome || this.id;
    this.tag = def.tag || '';
    this.x = num(def.x); this.y = num(def.y); this.z = num(def.z); this.vz = 0;
    this.escalaZ = def.escalaZ == null ? 1 : num(def.escalaZ, 1);
    this.rotacao = num(def.rotacao);
    this.escalaX = def.escalaX == null ? 1 : num(def.escalaX, 1);
    this.escalaY = def.escalaY == null ? 1 : num(def.escalaY, 1);
    this.camada = num(def.camada);
    this.ativo = def.ativo !== false;
    this.visivel = def.visivel !== false;
    this.vx = 0; this.vy = 0; this.va = 0;
    this.noChao = false;
    this.dados = copiar(def.dados || {});
    this.jogo = jogo;
    this.comps = {};
    this.lista = [];
    this.scripts = [];
    this._tocando = {};
    var self = this;
    cada(def.componentes || [], function (c) {
      var k = copiar(c);
      k.obj = self;
      self.lista.push(k);
      if (!self.comps[k.tipo]) self.comps[k.tipo] = k;
    });
    var f = this.comps.fisica;
    if (f) { this.vx = num(f.vx); this.vy = num(f.vy); }
    var a = this.comps.animacao;
    if (a) { a._anim = a.inicial || primeiraChave(a.anims); a._t = 0; a._q = 0; }
  }
  function primeiraChave(o) { for (var k in o) if (o.hasOwnProperty(k)) return k; return null; }
  Flow.Objeto = Obj;

  Obj.prototype.componente = function (tipo) { return this.comps[tipo] || null; };
  Obj.prototype.destruir = function () { this._destruir = true; };
  Obj.prototype.mover = function (dx, dy) { this.x += dx; this.y += dy; };
  Obj.prototype.impulso = function (ix, iy) { this.vx += ix; this.vy += iy; };
  Obj.prototype.velocidade = function (vx, vy) { if (vx != null) this.vx = vx; if (vy != null) this.vy = vy; };
  Obj.prototype.tocarAnimacao = function (nome, reiniciar, segundos) {
    if (this._anim3d) {
      this._anim3d.tocar(nome, reiniciar);
      // o personagem volta para a animacao automatica depois de 'segundos' (padrao: 1 s)
      this._animForcada = (Flow.jogo.tempo || 0) + (segundos == null ? 1 : segundos);
      return;
    }
    var a = this.comps.animacao; if (!a || !a.anims || !a.anims[nome]) return;
    if (a._anim !== nome || reiniciar) { a._anim = nome; a._t = 0; a._q = 0; a._fim = false; }
  };
  Obj.prototype.texto = function (t) {
    var c = this.comps.texto; if (!c) return '';
    if (t !== undefined) c.texto = String(t);
    return c.texto;
  };
  Obj.prototype.tocarSom = function (arq) {
    var c = this.comps.som;
    return som.tocar(arq || (c && c.arquivo), c ? { volume: c.volume, loop: c.loop } : {});
  };
  Obj.prototype.olharPara = function (x, y) { this.rotacao = Math.atan2(y - this.y, x - this.x) / RAD; };
  Obj.prototype.distancia = function (o) { var dx = o.x - this.x, dy = o.y - this.y; return Math.sqrt(dx * dx + dy * dy); };
  Obj.prototype.emitir = function (n) {
    var args = Array.prototype.slice.call(arguments, 1);
    var self = this;
    cada(this.scripts, function (s) { if (s.def[n]) chamar(s, n, [self].concat(args)); });
  };

  // ---------------- colisores ----------------
  /** Caixa (AABB) do colisor no mundo: {l,t,r,b,cx,cy,circulo,raio} */
  function caixa(o) {
    var c = o.comps.colisor; if (!c) return null;
    var sx = Math.abs(o.escalaX), sy = Math.abs(o.escalaY);
    var spr = o.comps.sprite;
    var cx = o.x + num(c.deslocX) * sx, cy = o.y + num(c.deslocY) * sy;
    if (c.forma === 'circulo') {
      var r = num(c.raio, spr ? Math.min(num(spr.largura, 32), num(spr.altura, 32)) / 2 : 16) * Math.max(sx, sy);
      return { l: cx - r, t: cy - r, r: cx + r, b: cy + r, cx: cx, cy: cy, circulo: true, raio: r };
    }
    var w = num(c.largura, spr ? num(spr.largura, 32) : 32) * sx / 2;
    var h = num(c.altura, spr ? num(spr.altura, 32) : 32) * sy / 2;
    return { l: cx - w, t: cy - h, r: cx + w, b: cy + h, cx: cx, cy: cy };
  }
  Flow.caixaColisor = caixa;
  function sobrepoe(a, b) {
    if (a.r <= b.l || a.l >= b.r || a.b <= b.t || a.t >= b.b) return false;
    if (a.circulo && b.circulo) {
      var dx = a.cx - b.cx, dy = a.cy - b.cy, rr = a.raio + b.raio;
      return dx * dx + dy * dy < rr * rr;
    }
    if (a.circulo || b.circulo) {
      var c = a.circulo ? a : b, q = a.circulo ? b : a;
      var px = limitar(c.cx, q.l, q.r), py = limitar(c.cy, q.t, q.b);
      var ex = c.cx - px, ey = c.cy - py;
      return ex * ex + ey * ey < c.raio * c.raio;
    }
    return true;
  }

  // ---------------- tilemap ----------------
  function tileEm(tm, o, wx, wy) {
    var ts = num(tm.tamanho, 32);
    var cx = Math.floor((wx - o.x) / ts), cy = Math.floor((wy - o.y) / ts);
    var L = num(tm.largura, 0) | 0, A = num(tm.altura, 0) | 0;
    if (cx < 0 || cy < 0 || cx >= L || cy >= A) return 0;
    return (tm.dados || [])[cy * L + cx] | 0;
  }
  Flow.tileEm = tileEm;
  function tileSolido(tm, t) {
    if (!t) return false;
    if (tm.solidos && tm.solidos.length) return tm.solidos.indexOf(t) >= 0;
    return tm.solido !== false;
  }

  // ===================================================================
  // O jogo
  // ===================================================================
  var jogo = Flow.jogo = {
    objetos: [], cena: null, camera: { x: 0, y: 0, zoom: 1 }, tempo: 0, quadro: 0,
    pausado: false, depurar: false, var: {}, largura: 360, altura: 640,
    _rodando: false
  };

  function chamar(inst, metodo, args) {
    if (inst._quebrado && inst._quebrado[metodo]) return;
    try { return inst[metodo].apply(inst, args); }
    catch (e) {
      inst._quebrado = inst._quebrado || {};
      inst._quebrado[metodo] = true; // nao repete o mesmo erro a cada quadro
      Flow._erro(e, 'script ' + inst.nome + '.' + metodo);
    }
  }

  function nomeScript(c) {
    if (c.tipo === 'nos') return String(c.grafo || '').replace(/\.json$/, '');
    if (c.nome) return c.nome;
    return String(c.arquivo || '').replace(/^.*\//, '').replace(/\.js$/, '');
  }
  function arquivoScript(c) {
    if (c.tipo === 'nos') return String(c.grafo || '').replace(/\.json$/, '.js');
    return c.arquivo || '';
  }

  function carregarScripts(arquivos, pronto) {
    var falta = 0, feitos = {};
    cada(arquivos, function (a) {
      if (!a || feitos[a] || doc.querySelector('script[data-flow-script="' + a + '"]')) return;
      feitos[a] = 1;
      falta++;
      var s = doc.createElement('script');
      s.src = a + '?v=' + Date.now();
      s.setAttribute('data-flow-script', a);
      s.onload = s.onerror = function (ev) {
        if (ev && ev.type === 'error') console.error('Script nao encontrado: ' + a + ' @ ' + a + ':1');
        if (--falta === 0) pronto();
      };
      doc.body.appendChild(s);
    });
    if (falta === 0) pronto();
  }

  // ---------------- comportamentos prontos (como "behaviors" do Construct/GDevelop) ----------------
  // {"tipo":"comportamento","preset":"girar","velocidade":90}  — funcionam em 2D (pixels) e 3D (metros)
  function eh3() { return jogo.cena && jogo.cena.dimensao === '3d'; }
  var COMPORTAMENTOS = Flow.comportamentos = {
    girar: { atualizar: function (o, j, dt) { o.rotacao += num(this.comp.velocidade, 90) * dt; } },
    flutuar: {
      iniciar: function (o) { this.base = eh3() ? o.z : o.y; this.t = Math.random() * 6; },
      atualizar: function (o, j, dt) {
        this.t += dt * num(this.comp.velocidade, 2);
        var a = num(this.comp.amplitude, eh3() ? 0.25 : 8) * Math.sin(this.t);
        if (eh3()) o.z = this.base + a; else o.y = this.base + a;
      }
    },
    patrulha: {
      iniciar: function (o) { this.x0 = o.x; this.y0 = o.y; this.dir = 1; },
      atualizar: function (o, j, dt) {
        var eixo = this.comp.eixo === 'y' ? 'y' : 'x', base = eixo === 'x' ? this.x0 : this.y0;
        var d = num(this.comp.distancia, eh3() ? 3 : 100), v = num(this.comp.velocidade, eh3() ? 2 : 80);
        var fis = o.comps.fisica && (o.comps.fisica.corpo || 'dinamico') === 'dinamico';
        if (fis) o['v' + eixo] = v * this.dir; else o[eixo] += v * this.dir * dt;
        if (o[eixo] > base + d) this.dir = -1; else if (o[eixo] < base - d) this.dir = 1;
        if (o.comps.sprite && eixo === 'x') o.comps.sprite.inverterX = this.dir < 0;
        if (eh3()) o.rotacao = eixo === 'x' ? (this.dir > 0 ? -90 : 90) : (this.dir > 0 ? 180 : 0);
      }
    },
    seguir: {
      atualizar: function (o, j, dt) {
        var alvo = j.encontrar(this.comp.alvo || 'Jogador'); if (!alvo) return;
        var dx = alvo.x - o.x, dy = alvo.y - o.y, d = Math.sqrt(dx * dx + dy * dy);
        var min = num(this.comp.distanciaMin, eh3() ? 1.2 : 40), max = num(this.comp.distanciaMax, 1e9), v = num(this.comp.velocidade, eh3() ? 2.5 : 90);
        var fis = o.comps.fisica && (o.comps.fisica.corpo || 'dinamico') === 'dinamico';
        if (d > min && d < max) {
          var vx = dx / d * v, vy = dy / d * v;
          if (fis) { o.vx = vx; if (eh3()) o.vy = vy; } else { o.x += vx * dt; o.y += vy * dt; }
          if (eh3()) o.rotacao = -Math.atan2(dx, dy) * 180 / Math.PI;
          else if (o.comps.sprite) o.comps.sprite.inverterX = dx < 0;
        } else if (fis) { o.vx = 0; if (eh3()) o.vy = 0; }
      }
    },
    projetil: {
      iniciar: function () { this.t = 0; },
      atualizar: function (o, j, dt) {
        var v = num(this.comp.velocidade, eh3() ? 12 : 400), a = (o.rotacao || 0) * Math.PI / 180;
        if (eh3()) { o.x += -Math.sin(-a) * v * dt; o.y += Math.cos(-a) * v * dt; } else { o.x += Math.cos(a) * v * dt; o.y += Math.sin(a) * v * dt; }
        this.t += dt;
        if (this.t > num(this.comp.vida, 3)) j.destruir(o);
      },
      aoColidir: function (o, outro, j) { if (this.comp.destruirAoBater !== false && (!this.comp.tagAlvo || outro.tag === this.comp.tagAlvo)) j.destruir(o); }
    },
    oitoDirecoes: {
      atualizar: function (o, j, dt) {
        var v = num(this.comp.velocidade, eh3() ? 4 : 160), e = Flow.entrada;
        var fis = o.comps.fisica && (o.comps.fisica.corpo || 'dinamico') === 'dinamico';
        if (fis) { o.vx = e.eixoX * v; o.vy = e.eixoY * v; } else { o.x += e.eixoX * v * dt; o.y += e.eixoY * v * dt; }
        if (this.comp.girar !== false && (e.eixoX || e.eixoY)) o.rotacao = eh3() ? -Math.atan2(e.eixoX, e.eixoY) * 180 / Math.PI : Math.atan2(e.eixoY, e.eixoX) * 180 / Math.PI;
      }
    },
    plataforma: {
      atualizar: function (o, j, dt) {
        var e = Flow.entrada;
        o.vx = e.eixoX * num(this.comp.velocidade, 190);
        if (o.comps.sprite && e.eixoX) o.comps.sprite.inverterX = e.eixoX < 0;
        if (o.noChao && e.pressionou(this.comp.botao || 'A')) { o.vy = -num(this.comp.pulo, 560); Flow.vibrar(12); }
        if (o.comps.animacao) o.tocarAnimacao(!o.noChao ? 'pular' : Math.abs(o.vx) > 5 ? 'andar' : 'parado');
      }
    },
    piscar: {
      iniciar: function () { this.t = 0; },
      atualizar: function (o, j, dt) { if (this.comp.ativo === false) return; this.t += dt; var i = num(this.comp.intervalo, 0.4); o.visivel = Math.floor(this.t / i) % 2 === 0; if (this.comp.duracao && this.t > num(this.comp.duracao)) { o.visivel = true; this.comp.ativo = false; } }
    },
    arrastar: {
      atualizar: function (o, j) {
        var t = Flow.entrada.toque;
        if (t.comecou) {
          var b = Flow.caixaColisor(o);
          var w = b ? (b.r - b.l) / 2 : 30, h = b ? (b.b - b.t) / 2 : 30;
          this.pego = Math.abs(t.x - o.x) < w + 10 && Math.abs(t.y - o.y) < h + 10;
          this.dx = o.x - t.x; this.dy = o.y - t.y;
        }
        if (!t.ativo) this.pego = false;
        if (this.pego) { o.x = t.x + this.dx; o.y = t.y + this.dy; o.vx = o.vy = 0; }
      }
    },
    destruirFora: {
      atualizar: function (o, j) {
        var m = num(this.comp.margem, eh3() ? 40 : 600), c = j.camera;
        if (eh3()) { if (o.z < -m || Math.abs(o.x) > m * 5 || Math.abs(o.y) > m * 5) j.destruir(o); }
        else if (Math.abs(o.x - c.x) > j.largura / 2 + m || Math.abs(o.y - c.y) > j.altura / 2 + m) j.destruir(o);
      }
    },
    coletavel: {
      aoColidir: function (o, outro, j) {
        if (outro.tag !== (this.comp.tagColetor || 'jogador')) return;
        var v = this.comp.variavel || 'pontos';
        j.var[v] = (Number(j.var[v]) || 0) + num(this.comp.valor, 1);
        if (this.comp.som) Flow.som.tocar(this.comp.som);
        Flow.vibrar(15);
        if (o.comps.particulas && o.comps.particulas.explodir) o.comps.particulas.explodir(16);
        j.destruir(o);
      }
    },
    perigo: {
      aoColidir: function (o, outro, j) {
        if (outro.tag !== (this.comp.tagAlvo || 'jogador')) return;
        Flow.vibrar(80);
        if (this.comp.acao === 'destruir') j.destruir(outro); else j.reiniciar();
      }
    },
    gerador: {
      iniciar: function () { this.t = 0; },
      atualizar: function (o, j, dt) {
        this.t += dt;
        if (this.t >= num(this.comp.intervalo, 2)) {
          this.t = 0;
          var esp = num(this.comp.espalhar, 0), n = j.criar(this.comp.objeto || '', o.x + (Math.random() - 0.5) * esp, o.y + (Math.random() - 0.5) * esp);
          if (n && eh3()) n.z = o.z;
        }
      }
    },
    porta: {
      aoColidir: function (o, outro, j) {
        if (outro.tag !== (this.comp.tagAlvo || 'jogador')) return;
        if (this.comp.cena) j.mudarCena(this.comp.cena);
        else if (this.comp.mensagem) Flow.toast(this.comp.mensagem);
      }
    },
    cameraSegue: { iniciar: function (o, j) { if (eh3()) { j.cena.camera3d = j.cena.camera3d || {}; j.cena.camera3d.seguir = o.nome; } else j.camera.seguir = o.nome; } }
  };
  Flow.NOMES_COMPORTAMENTOS = Object.keys(COMPORTAMENTOS);

  function criarObjeto(def) {
    var o = new Obj(def, jogo);
    cada(o.lista, function (c) {
      if (c.tipo === 'comportamento') {
        var dc = COMPORTAMENTOS[c.preset];
        if (!dc) { console.warn('Comportamento desconhecido: ' + c.preset); return; }
        if (c.ativo === false) return;
        var ic = Object.create(dc);
        ic.def = dc; ic.nome = 'comportamento ' + c.preset; ic.obj = o; ic.comp = c;
        o.scripts.push(ic);
        return;
      }
      if (c.tipo === 'script' || c.tipo === 'nos') {
        var nome = nomeScript(c), d = scripts[nome];
        if (!d) { if (c.tipo === 'script' && !c.arquivo) return; console.warn('Script "' + nome + '" nao registrado (use Flow.script(\'' + nome + '\', {...}))'); return; }
        // cada objeto tem sua instancia: "this" herda os campos do script (ex.: this.velocidade)
        var inst = Object.create(d);
        inst.def = d; inst.nome = nome; inst.obj = o; inst.comp = c;
        o.scripts.push(inst);
      }
      if (c.tipo === 'som' && c.tocarAoIniciar) o.tocarSom();
      if (c.tipo === 'particulas') { c._p = []; c._acc = 0; if (c.explosao) emitir(o, c, num(c.explosao)); c.explodir = (function (oo, cc) { return function (n) { emitir(oo, cc, n || 20); }; })(o, c); }
      if (c.tipo === 'sprite' && c.imagem) imagem(c.imagem);
      if (c.tipo === 'animacao' && c.imagem) imagem(c.imagem);
      if (c.tipo === 'tilemap' && c.imagem) imagem(c.imagem);
    });
    return o;
  }

  /** Inicia o jogo. opcoes: {cena:'cenas/principal.json', pai: elemento} */
  jogo.iniciar = function (opcoes) {
    opcoes = opcoes || {};
    var hash = (G.location.hash || '').replace(/^#/, '');
    var mh = hash.match(/(?:^|&)cena=([^&]+)/);
    var caminho = mh ? decodeURIComponent(mh[1]) : (opcoes.cena || (Flow.projeto().cena) || 'cenas/principal.json');
    montarTela(opcoes.pai);
    jogo.mudarCena(caminho);
    if (!jogo._rodando) { jogo._rodando = true; jogo._ultimo = 0; G.requestAnimationFrame(laco); }
  };

  jogo.mudarCena = function (caminho, dados) {
    var cena = typeof caminho === 'object' ? caminho : (dados || Flow.json(caminho));
    if (!cena) { console.error('Cena nao encontrada: ' + caminho + ' @ ' + caminho + ':1'); return false; }
    jogo._caminho = typeof caminho === 'string' ? caminho : null;
    jogo.carregando = true;
    var arquivos = [];
    cada(cena.objetos || [], function (d) {
      cada(d.componentes || [], function (c) { if (c.tipo === 'script' || c.tipo === 'nos') arquivos.push(arquivoScript(c)); });
    });
    cada(cena.scripts || [], function (a) { arquivos.push(a); });
    carregarScripts(arquivos, function () { montarCena(cena); });
    return true;
  };

  jogo.reiniciar = function () { if (jogo._caminho) jogo.mudarCena(jogo._caminho); else if (jogo.cena) montarCena(jogo._cenaOriginal); };

  function montarCena(cena) {
    if (jogo.cena && jogo._aoSair) try { jogo._aoSair(); } catch (e) { }
    jogo._cenaOriginal = copiar(cena);
    jogo.cena = cena;
    jogo.objetos = [];
    jogo.tempo = 0;
    jogo.quadro = 0;
    jogo._pares = {};
    var r = cena.resolucao || {};
    jogo.largura = num(r.largura, 360);
    jogo.altura = num(r.altura, 640);
    var cam = cena.camera || {};
    jogo.camera = { x: num(cam.x, jogo.largura / 2), y: num(cam.y, jogo.altura / 2), zoom: num(cam.zoom, 1), seguir: cam.seguir || null, suave: cam.suave == null ? 0.15 : num(cam.suave), limites: cam.limites || null };
    var g = cena.gravidade || [0, 980];
    jogo.gravidade = { x: num(g[0]), y: num(g[1]) };
    if (cena.musica) som.musica(cena.musica);
    controles(cena.controles || {});
    cada(cena.objetos || [], function (d) { if (d.ativo !== false) jogo.objetos.push(criarObjeto(d)); });
    ordenar();
    jogo.carregando = false;
    if (Flow.jogo3d.cv) Flow.jogo3d.cv.style.display = cena.dimensao === '3d' ? 'block' : 'none';
    if (cena.dimensao === '3d') { Flow.jogo3d._camIni = false; Flow.jogo3d.montar(cena, jogo); }
    cada(jogo.objetos.slice(), function (o) { cada(o.scripts, function (s) { if (s.def.iniciar) chamar(s, 'iniciar', [o, jogo]); }); });
    Flow.emitir('cena', cena.nome || jogo._caminho);
  }

  function ordenar() { jogo.objetos.sort(function (a, b) { return a.camada - b.camada; }); }

  jogo.encontrar = function (nome) {
    for (var i = 0; i < jogo.objetos.length; i++) { var o = jogo.objetos[i]; if (o.nome === nome || o.id === nome) return o; }
    return null;
  };
  jogo.todos = function (tag) {
    if (!tag) return jogo.objetos.slice();
    return jogo.objetos.filter(function (o) { return o.tag === tag || o.nome === tag; });
  };
  /** Cria um objeto: def (objeto) ou nome de um objeto da cena (mesmo inativo) para clonar. */
  jogo.criar = function (def, x, y, extra) {
    if (typeof def === 'string') {
      var base = null;
      cada(jogo._cenaOriginal ? jogo._cenaOriginal.objetos || [] : [], function (d) { if (d.nome === def || d.id === def) base = d; });
      if (!base) { var vivo = jogo.encontrar(def); base = vivo && vivo.def; }
      if (!base) { console.warn('jogo.criar: nao achei "' + def + '"'); return null; }
      def = copiar(base);
      def.id = null;
    } else def = copiar(def);
    def.ativo = true;
    if (x != null) def.x = x;
    if (y != null) def.y = y;
    if (extra) for (var k in extra) if (extra.hasOwnProperty(k)) def[k] = extra[k];
    var o = criarObjeto(def);
    jogo.objetos.push(o);
    ordenar();
    cada(o.scripts, function (s) { if (s.def.iniciar) chamar(s, 'iniciar', [o, jogo]); });
    return o;
  };
  jogo.destruir = function (o) { if (o) o._destruir = true; };
  jogo.pausar = function (sim) { jogo.pausado = sim !== false; };
  jogo.aleatorio = function (a, b) { return a + Math.random() * (b - a); };

  // ---------------- tela, canvas e controles ----------------
  var raiz, canvas, ctx, dpr = 1, ctlEl;
  function montarTela(pai) {
    if (raiz) return;
    raiz = doc.createElement('div');
    raiz.className = 'flow-jogo';
    canvas = doc.createElement('canvas');
    raiz.appendChild(canvas);
    (pai || doc.body).appendChild(raiz);
    ctx = canvas.getContext('2d');
    jogo.canvas = canvas;
    jogo.ctx = ctx;
    redimensionar();
    G.addEventListener('resize', redimensionar);
    canvas.addEventListener('pointerdown', toqueCanvas);
    canvas.addEventListener('pointermove', toqueCanvas);
    canvas.addEventListener('pointerup', toqueCanvas);
    canvas.addEventListener('pointercancel', toqueCanvas);
    Flow.telaLigada(true);
  }
  function redimensionar() {
    dpr = Math.min(G.devicePixelRatio || 1, 2.5);
    var w = raiz.clientWidth || G.innerWidth, h = raiz.clientHeight || G.innerHeight;
    canvas.width = Math.round(w * dpr);
    canvas.height = Math.round(h * dpr);
  }
  /** Escala da resolucao da cena para a tela (mantem tudo visivel). */
  function escalaTela() {
    var w = canvas.width / dpr, h = canvas.height / dpr;
    return Math.min(w / jogo.largura, h / jogo.altura);
  }
  jogo.telaParaMundo = function (sx, sy) {
    var w = canvas.width / dpr, h = canvas.height / dpr, e = escalaTela() * jogo.camera.zoom;
    return { x: (sx - w / 2) / e + jogo.camera.x, y: (sy - h / 2) / e + jogo.camera.y };
  };
  function toqueCanvas(ev) {
    var r = canvas.getBoundingClientRect();
    var sx = ev.clientX - r.left, sy = ev.clientY - r.top;
    var m = jogo.telaParaMundo(sx, sy), t = entrada.toque;
    t.telaX = sx; t.telaY = sy; t.x = m.x; t.y = m.y;
    if (ev.type === 'pointerdown') {
      t.ativo = true; t.comecou = true;
      try { canvas.setPointerCapture(ev.pointerId); } catch (e) { }
      for (var i = jogo.objetos.length - 1; i >= 0; i--) {
        var o = jogo.objetos[i];
        if (!o.scripts.length) continue;
        var cx = caixa(o) || caixaSprite(o);
        if (cx && m.x >= cx.l && m.x <= cx.r && m.y >= cx.t && m.y <= cx.b) {
          cada(o.scripts, function (s) { if (s.def.aoTocar) chamar(s, 'aoTocar', [o, t, jogo]); });
        }
      }
      Flow.emitir('toque', t);
    } else if (ev.type === 'pointerup' || ev.type === 'pointercancel') { t.ativo = false; t.terminou = true; }
  }
  function caixaSprite(o) {
    var s = o.comps.sprite || o.comps.animacao; if (!s) return null;
    var w = num(s.largura, 32) * Math.abs(o.escalaX) / 2, h = num(s.altura, 32) * Math.abs(o.escalaY) / 2;
    return { l: o.x - w, t: o.y - h, r: o.x + w, b: o.y + h };
  }

  /** Controles prontos: plataforma, acao, fps, dpad, corrida, toque, nenhum. Campos escritos na cena valem mais. */
  var PRESETS_CONTROLES = {
    plataforma: { joystick: true, botoes: ['A'] },
    acao: { joystick: true, botoes: ['A', 'B', 'C'] },
    fps: { joystick: true, botoes: ['A', 'B'] },
    dpad: { dpad: true, botoes: ['A', 'B'] },
    corrida: { setas: true, botoes: ['A', 'B'] },
    toque: {},
    nenhum: {}
  };
  Flow.PRESETS_CONTROLES = PRESETS_CONTROLES;
  function controles(c) {
    if (ctlEl && ctlEl.parentNode) ctlEl.parentNode.removeChild(ctlEl);
    ctlEl = null;
    entrada._joyX = entrada._joyY = 0;
    entrada._btTela = {};
    if (c.preset && PRESETS_CONTROLES[c.preset]) {
      var pc = PRESETS_CONTROLES[c.preset], cc = {};
      for (var k0 in pc) cc[k0] = pc[k0];
      for (var k1 in c) if (k1 !== 'preset') cc[k1] = c[k1];
      c = cc;
    }
    if (!c.joystick && !c.dpad && !c.setas && !(c.botoes && c.botoes.length)) return;
    ctlEl = doc.createElement('div');
    ctlEl.className = 'flow-ctl';
    raiz.appendChild(ctlEl);
    if (c.joystick) {
      var j = doc.createElement('div'); j.className = 'flow-joy';
      var k = doc.createElement('i'); j.appendChild(k);
      ctlEl.appendChild(j);
      var ativo = null;
      var mover = function (ev) {
        var r = j.getBoundingClientRect(), R = r.width / 2;
        var dx = ev.clientX - (r.left + R), dy = ev.clientY - (r.top + R);
        var d = Math.sqrt(dx * dx + dy * dy), max = R * 0.8;
        if (d > max) { dx = dx / d * max; dy = dy / d * max; }
        k.style.transform = 'translate(' + dx + 'px,' + dy + 'px)';
        var nx = dx / max, ny = dy / max;
        entrada._joyX = Math.abs(nx) < 0.15 ? 0 : nx;
        entrada._joyY = Math.abs(ny) < 0.15 ? 0 : ny;
      };
      j.addEventListener('pointerdown', function (ev) { ativo = ev.pointerId; try { j.setPointerCapture(ev.pointerId); } catch (e) { } mover(ev); ev.preventDefault(); });
      j.addEventListener('pointermove', function (ev) { if (ativo === ev.pointerId) mover(ev); });
      var soltar = function (ev) { if (ativo !== ev.pointerId) return; ativo = null; k.style.transform = ''; entrada._joyX = entrada._joyY = 0; };
      j.addEventListener('pointerup', soltar);
      j.addEventListener('pointercancel', soltar);
    }
    if (c.dpad || c.setas) {
      var dp = doc.createElement('div'); dp.className = 'flow-dpad' + (c.setas ? ' setas' : '');
      var dirs = c.setas ? [['esq', -1, 0, '◀'], ['dir', 1, 0, '▶']] : [['cima', 0, -1, '▲'], ['esq', -1, 0, '◀'], ['dir', 1, 0, '▶'], ['baixo', 0, 1, '▼']];
      var apertados = {};
      var calc = function () {
        var x = 0, y = 0;
        for (var n in apertados) if (apertados[n]) { x += apertados[n][0]; y += apertados[n][1]; }
        entrada._joyX = limitar(x, -1, 1); entrada._joyY = limitar(y, -1, 1);
      };
      cada(dirs, function (d) {
        var b = doc.createElement('div'); b.className = 'flow-dp ' + d[0]; b.textContent = d[3];
        b.addEventListener('pointerdown', function (ev) { apertados[d[0]] = [d[1], d[2]]; b.classList.add('on'); calc(); try { b.setPointerCapture(ev.pointerId); } catch (e) { } ev.preventDefault(); Flow.vibrar(6); });
        var up = function () { apertados[d[0]] = null; b.classList.remove('on'); calc(); };
        b.addEventListener('pointerup', up); b.addEventListener('pointercancel', up);
        dp.appendChild(b);
      });
      ctlEl.appendChild(dp);
    }
    if (c.botoes && c.botoes.length) {
      var bts = doc.createElement('div'); bts.className = 'flow-bts';
      cada(c.botoes, function (nome) {
        var b = doc.createElement('div'); b.className = 'flow-bt'; b.textContent = nome;
        b.addEventListener('pointerdown', function (ev) { entrada._btTela[nome] = true; entrada._trava[nome] = true; b.classList.add('on'); try { b.setPointerCapture(ev.pointerId); } catch (e) { } ev.preventDefault(); Flow.vibrar(8); });
        var up = function () { entrada._btTela[nome] = false; b.classList.remove('on'); };
        b.addEventListener('pointerup', up);
        b.addEventListener('pointercancel', up);
        bts.appendChild(b);
      });
      ctlEl.appendChild(bts);
    }
  }

  jogo._voltar = function () {
    if (!jogo.cena) return false;
    var r = false;
    cada(jogo.objetos, function (o) { cada(o.scripts, function (s) { if (s.def.aoVoltar && chamar(s, 'aoVoltar', [o, jogo]) === true) r = true; }); });
    return r;
  };

  // ---------------- laco principal ----------------
  var PASSO = 1 / 60, acumulado = 0;
  function laco(t) {
    G.requestAnimationFrame(laco);
    if (!jogo.cena || jogo.carregando) return;
    var dt = jogo._ultimo ? (t - jogo._ultimo) / 1000 : PASSO;
    jogo._ultimo = t;
    if (dt > 0.1) dt = 0.1;
    if (!jogo.pausado) {
      acumulado += dt;
      var passos = 0;
      while (acumulado >= PASSO && passos < 5) { passo(PASSO); acumulado -= PASSO; passos++; }
      if (passos === 5) acumulado = 0;
    }
    if (jogo.cena.dimensao === '3d' && Flow.jogo3d && Flow.jogo3d.ativo) Flow.jogo3d.desenhar(jogo);
    else desenhar();
    entrada.toque.comecou = false;
    entrada.toque.terminou = false;
  }

  function passo(dt) {
    atualizarEntrada();
    jogo.tempo += dt;
    jogo.quadro++;
    var objs = jogo.objetos;
    var i, o;
    for (i = 0; i < objs.length; i++) {
      o = objs[i];
      if (!o.ativo) continue;
      for (var s = 0; s < o.scripts.length; s++) if (o.scripts[s].def.atualizar) chamar(o.scripts[s], 'atualizar', [o, jogo, dt]);
    }
    if (jogo.cena.dimensao === '3d') fisica3d(dt); else fisica(dt);
    for (i = 0; i < objs.length; i++) {
      o = objs[i];
      animar(o, dt);
      particulas(o, dt);
    }
    // remove destruidos
    var vivos = [];
    for (i = 0; i < objs.length; i++) {
      o = objs[i];
      if (o._destruir) cada(o.scripts, function (s) { if (s.def.aoDestruir) chamar(s, 'aoDestruir', [o, jogo]); });
      else vivos.push(o);
    }
    if (vivos.length !== objs.length) jogo.objetos = vivos;
    seguirCamera(dt);
    Flow.emitir('quadro', dt);
  }

  // ---------------- fisica simples (caixas/circulos, eixos separados) ----------------
  function fisica(dt) {
    var objs = jogo.objetos, i, j, o;
    var solidos = [], tilemaps = [], dinamicos = [], todos = [];
    for (i = 0; i < objs.length; i++) {
      o = objs[i];
      if (!o.ativo) continue;
      if (o.comps.tilemap && tileSolidoAlgum(o.comps.tilemap)) tilemaps.push(o);
      var f = o.comps.fisica;
      if (f && (f.corpo || 'dinamico') === 'dinamico') dinamicos.push(o);
      else if (f && f.corpo === 'cinematico') { o.x += o.vx * dt; o.y += o.vy * dt; o.rotacao += o.va * dt; }
      else if (!f) { if (o.vx || o.vy) { o.x += o.vx * dt; o.y += o.vy * dt; } }
      if (o.comps.colisor) {
        todos.push(o);
        if (!o.comps.colisor.gatilho && !(f && (f.corpo || 'dinamico') === 'dinamico')) solidos.push(o);
      }
    }
    var g = jogo.gravidade;
    for (i = 0; i < dinamicos.length; i++) {
      o = dinamicos[i];
      var fi = o.comps.fisica, esc = fi.gravidade == null ? 1 : num(fi.gravidade, 1);
      o.vx += g.x * esc * dt; o.vy += g.y * esc * dt;
      var arrasto = num(fi.arrasto, 0);
      if (arrasto) { o.vx *= Math.max(0, 1 - arrasto * dt); o.vy *= Math.max(0, 1 - arrasto * dt); }
      var vmax = num(fi.velocidadeMax, 2000);
      o.vx = limitar(o.vx, -vmax, vmax); o.vy = limitar(o.vy, -vmax, vmax);
      if (!fi.fixarRotacao && o.va) o.rotacao += o.va * dt;
      var estavaNoChao = o.noChao;
      o.noChao = false;
      var col = o.comps.colisor;
      var solido = col && !col.gatilho;
      o.x += o.vx * dt;
      if (solido) resolver(o, solidos, tilemaps, 'x');
      o.y += o.vy * dt;
      if (solido) resolver(o, solidos, tilemaps, 'y');
      if (o.noChao) {
        var atr = fi.atrito == null ? 0.2 : num(fi.atrito);
        if (atr > 0 && Math.abs(jogo.entradaHorizontal || 0) < 0.01) o.vx *= Math.max(0, 1 - atr * 12 * dt);
      }
    }
    // dinamico x dinamico (separa pela menor sobreposicao)
    for (i = 0; i < dinamicos.length; i++) for (j = i + 1; j < dinamicos.length; j++) {
      var a = dinamicos[i], b = dinamicos[j];
      if (!a.comps.colisor || !b.comps.colisor || a.comps.colisor.gatilho || b.comps.colisor.gatilho) continue;
      var A = caixa(a), B = caixa(b);
      if (!sobrepoe(A, B)) continue;
      var ox = Math.min(A.r, B.r) - Math.max(A.l, B.l), oy = Math.min(A.b, B.b) - Math.max(A.t, B.t);
      var ma = num(a.comps.fisica.massa, 1), mb = num(b.comps.fisica.massa, 1), ta = mb / (ma + mb), tb = ma / (ma + mb);
      if (ox < oy) {
        var sx = A.cx < B.cx ? -1 : 1;
        a.x += sx * ox * ta; b.x -= sx * ox * tb;
        var vx = (a.vx * ma + b.vx * mb) / (ma + mb); a.vx = b.vx = vx;
      } else {
        var sy = A.cy < B.cy ? -1 : 1;
        a.y += sy * oy * ta; b.y -= sy * oy * tb;
        if (sy < 0) a.noChao = true; else b.noChao = true;
        var vy = (a.vy * ma + b.vy * mb) / (ma + mb); a.vy = b.vy = vy;
      }
    }
    // eventos de colisao / gatilho (entrar e sair)
    var pares = {}, ant = jogo._pares || {};
    for (i = 0; i < todos.length; i++) {
      var p = todos[i], P = caixa(p);
      for (j = i + 1; j < todos.length; j++) {
        var q = todos[j];
        if (!p.scripts.length && !q.scripts.length) continue;
        var Q = caixa(q);
        var enc = sobrepoe(P, Q) || tocando(P, Q);
        if (!enc) continue;
        var k = p.id < q.id ? p.id + '|' + q.id : q.id + '|' + p.id;
        pares[k] = [p, q];
        if (!ant[k]) { contato(p, q, 'aoColidir'); contato(q, p, 'aoColidir'); }
      }
    }
    for (var kk in ant) if (ant.hasOwnProperty(kk) && !pares[kk]) { contato(ant[kk][0], ant[kk][1], 'aoSeparar'); contato(ant[kk][1], ant[kk][0], 'aoSeparar'); }
    jogo._pares = pares;
  }
  function tocando(A, B) {
    if (A.circulo || B.circulo) return false;
    var e = 0.6;
    return !(A.r < B.l - e || A.l > B.r + e || A.b < B.t - e || A.t > B.b + e) &&
      ((Math.abs(A.b - B.t) <= e || Math.abs(A.t - B.b) <= e) && A.r > B.l && A.l < B.r ||
       (Math.abs(A.r - B.l) <= e || Math.abs(A.l - B.r) <= e) && A.b > B.t && A.t < B.b);
  }
  function contato(o, outro, ev) {
    if (o._destruir) return;
    for (var s = 0; s < o.scripts.length; s++) if (o.scripts[s].def[ev]) chamar(o.scripts[s], ev, [o, outro, jogo]);
  }
  function tileSolidoAlgum(tm) { return tm.solido !== false || (tm.solidos && tm.solidos.length); }

  function resolver(o, solidos, tilemaps, eixo) {
    var fi = o.comps.fisica, quique = num(fi.quique, 0);
    for (var n = 0; n < 4; n++) {
      var A = caixa(o), mexeu = false;
      for (var i = 0; i < solidos.length; i++) {
        var s = solidos[i]; if (s === o) continue;
        var B = caixa(s);
        if (!sobrepoe(A, B)) continue;
        if (empurrar(o, A, B, eixo, quique, s)) { mexeu = true; A = caixa(o); }
      }
      for (var t = 0; t < tilemaps.length; t++) {
        var tmO = tilemaps[t], tm = tmO.comps.tilemap, ts = num(tm.tamanho, 32);
        var L = num(tm.largura) | 0, H = num(tm.altura) | 0;
        var c0 = Math.max(0, Math.floor((A.l - tmO.x) / ts)), c1 = Math.min(L - 1, Math.floor((A.r - 0.001 - tmO.x) / ts));
        var r0 = Math.max(0, Math.floor((A.t - tmO.y) / ts)), r1 = Math.min(H - 1, Math.floor((A.b - 0.001 - tmO.y) / ts));
        for (var r = r0; r <= r1; r++) for (var c = c0; c <= c1; c++) {
          var id = (tm.dados || [])[r * L + c] | 0;
          if (!tileSolido(tm, id)) continue;
          var T = { l: tmO.x + c * ts, t: tmO.y + r * ts, r: tmO.x + (c + 1) * ts, b: tmO.y + (r + 1) * ts, cx: tmO.x + (c + 0.5) * ts, cy: tmO.y + (r + 0.5) * ts };
          if (!sobrepoe(A, T)) continue;
          if (tm.plataforma && eixo === 'y' && (o.vy < 0 || A.b - o.vy / 60 > T.t + 2)) continue;
          if (empurrar(o, A, T, eixo, quique, tmO)) { mexeu = true; A = caixa(o); }
        }
      }
      if (!mexeu) break;
    }
  }
  function empurrar(o, A, B, eixo, quique, outro) {
    var col = outro.comps && outro.comps.colisor;
    if (col && col.plataforma && (eixo !== 'y' || o.vy < 0 || A.b - o.vy / 60 > B.t + 2)) return false;
    if (eixo === 'x') {
      var dx = A.cx < B.cx ? B.l - A.r : B.r - A.l;
      if (Math.abs(dx) > (A.r - A.l)) return false;
      o.x += dx;
      if ((dx < 0 && o.vx > 0) || (dx > 0 && o.vx < 0)) o.vx = -o.vx * quique;
    } else {
      var dy = A.cy < B.cy ? B.t - A.b : B.b - A.t;
      if (Math.abs(dy) > (A.b - A.t)) return false;
      o.y += dy;
      if (dy < 0) { o.noChao = true; if (outro.vx && outro.comps && outro.comps.fisica && outro.comps.fisica.corpo === 'cinematico') o.x += outro.vx / 60; }
      if ((dy < 0 && o.vy > 0) || (dy > 0 && o.vy < 0)) o.vy = Math.abs(o.vy) < 40 ? 0 : -o.vy * quique;
    }
    return true;
  }

  // ---------------- animacao e particulas ----------------
  function animar(o, dt) {
    var a = o.comps.animacao; if (!a || !a.anims) return;
    var an = a.anims[a._anim]; if (!an || !an.quadros || !an.quadros.length) return;
    a._t += dt;
    var fps = num(an.fps, 8), dur = 1 / Math.max(0.01, fps);
    while (a._t >= dur) {
      a._t -= dur;
      a._q++;
      if (a._q >= an.quadros.length) {
        if (an.loop === false) { a._q = an.quadros.length - 1; if (!a._fim) { a._fim = true; o.emitir('aoTerminarAnimacao', a._anim, jogo); } }
        else a._q = 0;
      }
    }
  }
  function emitir(o, c, n) {
    var vel = num(c.velocidade, 80), esp = num(c.espalhamento, 360) * RAD, dir = num(c.direcao, -90) * RAD, vida = num(c.vida, 1);
    for (var i = 0; i < n; i++) {
      var ang = dir + (Math.random() - 0.5) * esp, v = vel * (0.5 + Math.random() * 0.5);
      c._p.push({ x: o.x + num(c.deslocX), y: o.y + num(c.deslocY), vx: Math.cos(ang) * v, vy: Math.sin(ang) * v, t: 0, vida: vida * (0.6 + Math.random() * 0.4) });
    }
    if (c._p.length > 600) c._p.splice(0, c._p.length - 600);
  }
  function particulas(o, dt) {
    var c = o.comps.particulas; if (!c || !c._p) return;
    if (c.ativo !== false && o.ativo) {
      c._acc += num(c.taxa, 20) * dt;
      var n = Math.floor(c._acc);
      if (n > 0) { c._acc -= n; emitir(o, c, n); }
    }
    var g = num(c.gravidade, 0);
    for (var i = c._p.length - 1; i >= 0; i--) {
      var p = c._p[i];
      p.t += dt;
      if (p.t >= p.vida) { c._p.splice(i, 1); continue; }
      p.vy += g * dt; p.x += p.vx * dt; p.y += p.vy * dt;
    }
  }

  function seguirCamera(dt) {
    var cam = jogo.camera;
    if (cam.seguir) {
      var alvo = typeof cam.seguir === 'object' ? cam.seguir : jogo.encontrar(cam.seguir);
      if (alvo) {
        var k = cam.suave > 0 ? Math.min(1, dt * 60 * cam.suave) : 1;
        cam.x += (alvo.x - cam.x) * k;
        cam.y += (alvo.y - cam.y) * k;
      }
    }
    if (cam.limites) {
      var l = cam.limites, e = escalaTela() * cam.zoom;
      var hw = canvas.width / dpr / e / 2, hh = canvas.height / dpr / e / 2;
      if (l.largura != null) cam.x = l.largura <= hw * 2 ? num(l.x) + l.largura / 2 : limitar(cam.x, num(l.x) + hw, num(l.x) + l.largura - hw);
      if (l.altura != null) cam.y = l.altura <= hh * 2 ? num(l.y) + l.altura / 2 : limitar(cam.y, num(l.y) + hh, num(l.y) + l.altura - hh);
    }
  }

  // ---------------- desenho ----------------
  function desenhar() {
    var w = canvas.width, h = canvas.height, c = ctx, cena = jogo.cena;
    c.setTransform(1, 0, 0, 1, 0, 0);
    c.fillStyle = cena.fundo || '#101018';
    c.fillRect(0, 0, w, h);
    c.imageSmoothingEnabled = !cena.pixelado;
    if (cena.imagemFundo) {
      var bg = imagem(cena.imagemFundo);
      if (bg && bg._ok) {
        var s = Math.max(w / bg.width, h / bg.height);
        c.drawImage(bg, (w - bg.width * s) / 2, (h - bg.height * s) / 2, bg.width * s, bg.height * s);
      }
    }
    var e = escalaTela() * jogo.camera.zoom * dpr;
    c.setTransform(e, 0, 0, e, w / 2 - jogo.camera.x * e, h / 2 - jogo.camera.y * e);
    var fixos = [];
    for (var i = 0; i < jogo.objetos.length; i++) {
      var o = jogo.objetos[i];
      if (!o.ativo || !o.visivel) continue;
      var tx = o.comps.texto;
      if (tx && tx.fixoNaTela) { fixos.push(o); continue; }
      jogo.desenharObjeto(c, o, jogo.tempo);
      var pt = o.comps.particulas;
      if (pt && pt._p && pt._p.length) desenharParticulas(c, pt);
    }
    if (jogo.depurar) depurar(c);
    // textos fixos na tela (coordenadas da resolucao da cena)
    if (fixos.length) {
      var et = escalaTela() * dpr;
      var ox = (w - jogo.largura * et) / 2, oy = (h - jogo.altura * et) / 2;
      c.setTransform(et, 0, 0, et, ox, oy);
      for (var k = 0; k < fixos.length; k++) desenharTexto(c, fixos[k], fixos[k].comps.texto);
    }
    Flow.emitir('desenhar', c);
  }

  /** Desenha um objeto (Obj ou definicao crua da cena). Usado tambem pelo editor de cena. */
  jogo.desenharObjeto = function (c, o, tempo) {
    var comps = o.comps || porTipo(o.componentes || []);
    var tm = comps.tilemap;
    if (tm) desenharTilemap(c, o, tm);
    var spr = comps.sprite, an = comps.animacao, tx = comps.texto;
    if (!spr && !an && !tx) return;
    c.save();
    c.translate(num(o.x), num(o.y));
    if (o.rotacao) c.rotate(num(o.rotacao) * RAD);
    var sx = o.escalaX == null ? 1 : num(o.escalaX, 1), sy = o.escalaY == null ? 1 : num(o.escalaY, 1);
    if (spr && spr.inverterX) sx = -sx;
    if (spr && spr.inverterY) sy = -sy;
    c.scale(sx, sy);
    if (spr && spr.opacidade != null && spr.opacidade !== '') c.globalAlpha = limitar(num(spr.opacidade, 1), 0, 1);
    var W = num(spr ? spr.largura : (an ? an.largura : 32), 32), H = num(spr ? spr.altura : (an ? an.altura : 32), 32);
    if (an && an.imagem) {
      var im = imagem(an.imagem);
      if (im && im._ok) {
        var cols = Math.max(1, num(an.colunas, 1) | 0), lins = Math.max(1, num(an.linhas, 1) | 0);
        var fw = im.width / cols, fh = im.height / lins;
        var anim = an.anims && an.anims[an._anim || an.inicial || primeiraChave(an.anims)];
        var q = anim && anim.quadros && anim.quadros.length ? anim.quadros[Math.min(an._q || 0, anim.quadros.length - 1)] : 0;
        if (!o.comps && anim && anim.quadros && anim.quadros.length && tempo != null) q = anim.quadros[Math.floor(tempo * num(anim.fps, 8)) % anim.quadros.length];
        c.drawImage(im, (q % cols) * fw, Math.floor(q / cols) * fh, fw, fh, -W / 2, -H / 2, W, H);
      } else caixaVazia(c, W, H, '#8b7cff');
    } else if (spr) {
      if (spr.imagem) {
        var img = imagem(spr.imagem);
        if (img && img._ok) c.drawImage(img, -W / 2, -H / 2, W, H);
        else caixaVazia(c, W, H, spr.cor || '#8b7cff');
      } else {
        c.fillStyle = spr.cor || '#8b7cff';
        if (spr.forma === 'circulo') { c.beginPath(); c.ellipse(0, 0, W / 2, H / 2, 0, 0, Math.PI * 2); c.fill(); }
        else if (spr.forma === 'triangulo') { c.beginPath(); c.moveTo(0, -H / 2); c.lineTo(W / 2, H / 2); c.lineTo(-W / 2, H / 2); c.closePath(); c.fill(); }
        else if (spr.raio) { arredondado(c, -W / 2, -H / 2, W, H, num(spr.raio)); c.fill(); }
        else c.fillRect(-W / 2, -H / 2, W, H);
      }
    }
    c.restore();
    if (tx && !tx.fixoNaTela) desenharTexto(c, o, tx);
  };
  function porTipo(l) { var r = {}; cada(l, function (k) { if (!r[k.tipo]) r[k.tipo] = k; }); return r; }
  function caixaVazia(c, W, H, cor) {
    c.fillStyle = cor; c.globalAlpha *= 0.35; c.fillRect(-W / 2, -H / 2, W, H); c.globalAlpha /= 0.35;
  }
  function arredondado(c, x, y, w, h, r) {
    r = Math.min(r, w / 2, h / 2);
    c.beginPath(); c.moveTo(x + r, y); c.arcTo(x + w, y, x + w, y + h, r); c.arcTo(x + w, y + h, x, y + h, r);
    c.arcTo(x, y + h, x, y, r); c.arcTo(x, y, x + w, y, r); c.closePath();
  }
  function desenharTexto(c, o, tx) {
    c.save();
    c.translate(num(o.x), num(o.y));
    if (o.rotacao && !tx.fixoNaTela) c.rotate(num(o.rotacao) * RAD);
    c.font = (tx.negrito ? 'bold ' : '') + num(tx.tamanho, 20) + 'px ' + (tx.fonte || 'sans-serif');
    c.fillStyle = tx.cor || '#ffffff';
    c.textAlign = { esquerda: 'left', direita: 'right' }[tx.alinhar] || 'center';
    c.textBaseline = 'middle';
    if (tx.contorno) { c.lineWidth = 3; c.strokeStyle = tx.contorno; c.strokeText(String(tx.texto == null ? '' : tx.texto), 0, 0); }
    c.fillText(String(tx.texto == null ? '' : tx.texto), 0, 0);
    c.restore();
  }
  var PALETA = ['#6c5ce7', '#00b894', '#fdcb6e', '#e17055', '#0984e3', '#d63031', '#a29bfe', '#55efc4', '#ffeaa7', '#fab1a0', '#74b9ff', '#636e72'];
  function desenharTilemap(c, o, tm) {
    var ts = num(tm.tamanho, 32), L = num(tm.largura) | 0, A = num(tm.altura) | 0, d = tm.dados || [];
    var im = tm.imagem ? imagem(tm.imagem) : null, ok = im && im._ok;
    var cols = Math.max(1, num(tm.colunasTileset, ok ? Math.floor(im.width / ts) : 8) | 0);
    var x0 = num(o.x), y0 = num(o.y);
    for (var r = 0; r < A; r++) for (var k = 0; k < L; k++) {
      var t = d[r * L + k] | 0; if (!t) continue;
      var x = x0 + k * ts, y = y0 + r * ts;
      if (ok) c.drawImage(im, ((t - 1) % cols) * ts, Math.floor((t - 1) / cols) * ts, ts, ts, x, y, ts + 0.5, ts + 0.5);
      else { c.fillStyle = (tm.cores && tm.cores[t - 1]) || PALETA[(t - 1) % PALETA.length]; c.fillRect(x, y, ts + 0.5, ts + 0.5); }
    }
  }
  function desenharParticulas(c, pt) {
    var tam = num(pt.tamanho, 4);
    c.fillStyle = pt.cor || '#ffcc00';
    for (var i = 0; i < pt._p.length; i++) {
      var p = pt._p[i], k = 1 - p.t / p.vida;
      c.globalAlpha = k;
      var s = tam * (pt.encolher === false ? 1 : (0.4 + 0.6 * k));
      c.fillRect(p.x - s / 2, p.y - s / 2, s, s);
    }
    c.globalAlpha = 1;
  }
  function depurar(c) {
    c.lineWidth = 1 / (escalaTela() * jogo.camera.zoom);
    for (var i = 0; i < jogo.objetos.length; i++) {
      var o = jogo.objetos[i], b = caixa(o); if (!b) continue;
      c.strokeStyle = o.comps.colisor.gatilho ? '#ffcc00' : '#00ff88';
      if (b.circulo) { c.beginPath(); c.arc(b.cx, b.cy, b.raio, 0, Math.PI * 2); c.stroke(); }
      else c.strokeRect(b.l, b.t, b.r - b.l, b.b - b.t);
    }
  }

  // ===================================================================
  // 3D: usa THREE (js/lib/three.min.js). Cena com "dimensao": "3d".
  // Coordenadas em metros: x (direita), y (frente, o "chao" do editor), z (altura).
  // Componente {"tipo":"malha","forma":"cubo|esfera|cilindro|plano","cor","largura","profundidade","altura","imagem"}
  // camera3d: {"seguir":"Jogador","distancia":9,"altura":6,"x","y","z"}   luz: {"cor","intensidade","sombras":true}
  // Fisica 3D simples: gravidade em z, caixas, pulo (obj.noChao), gatilhos -> aoColidir/aoSeparar.
  // ===================================================================
  function dims3(o) {
    var m = o.comps.malha || {}, c = o.comps.colisor || {};
    if (!o.comps.malha && (o.comps.modelo || o.comps.boneco)) {
      var hm = num((o.comps.modelo || {}).ajustarAltura, 0) || num((o.comps.boneco || {}).altura, 1.8);
      m = { largura: 0.8, profundidade: 0.8, altura: hm };
    }
    var sx = Math.abs(o.escalaX == null ? 1 : o.escalaX), sy = Math.abs(o.escalaY == null ? 1 : o.escalaY), sz = Math.abs(o.escalaZ == null ? 1 : o.escalaZ);
    var w = num(c.largura, num(m.largura, 1)) * sx, d = num(c.profundidade, num(m.profundidade, m.forma === 'plano' ? 10 : 1)) * sy;
    var h = m.forma === 'plano' && c.altura == null ? 0.1 : num(c.altura, num(m.altura, 1)) * sz;
    if (m.forma === 'esfera' && c.largura == null) { d = w; h = w; }
    return { x0: o.x - w / 2, x1: o.x + w / 2, y0: o.y - d / 2, y1: o.y + d / 2, z0: o.z - h / 2, z1: o.z + h / 2 };
  }
  var EPS3 = 1e-4;
  function sobre3(a, b) { return a.x0 < b.x1 - EPS3 && a.x1 > b.x0 + EPS3 && a.y0 < b.y1 - EPS3 && a.y1 > b.y0 + EPS3 && a.z0 < b.z1 - EPS3 && a.z1 > b.z0 + EPS3; }
  /** Controle em 3a pessoa: joystick relativo a camera, corrida, pulo e animacao automatica. */
  function personagens3d(dt) {
    var e = Flow.entrada, yaw = Flow.jogo3d.yaw || 0;
    cada(jogo.objetos, function (o) {
      var pc = o.comps.personagem;
      if (!pc || !o.ativo || pc.controle === false) return;
      var vel = num(pc.velocidade, 4), corre = num(pc.corrida, 7);
      var ex = e.eixoX, ey = e.eixoY, forca = Math.min(1, Math.sqrt(ex * ex + ey * ey));
      var v = forca > 0.85 && (e.botao(pc.botaoCorrer || 'B') || pc.correrSempre) ? corre : vel;
      // direita = (cos yaw, -sin yaw); frente = (-sin yaw, -cos yaw)
      var modo = (jogo.cena.camera3d || {}).modo;
      if (modo === 'lado') { yaw = 0; ey = 0; }
      if (modo === 'cima' || modo === 'fixa') yaw = 0;
      var mx = ex * Math.cos(yaw) + ey * Math.sin(yaw), my = -ex * Math.sin(yaw) + ey * Math.cos(yaw);
      o.vx = mx * v; o.vy = my * v;
      if (forca > 0.1) o.rotacao = -Math.atan2(mx, my) / RAD;
      if (o.noChao && e.pressionou(pc.botaoPular || 'A')) { o.vz = num(pc.pulo, 8); Flow.vibrar(12); }
      if (Flow.d3) Flow.d3.animarPersonagem(o, pc);
    });
  }

  function fisica3d(dt) {
    personagens3d(dt);
    var objs = jogo.objetos, solidos = [], dinam = [], todos = [], terrenos = [];
    cada(objs, function (o) {
      if (!o.ativo) return;
      if (o.comps.terreno) { terrenos.push(o); return; }
      if (o.z == null) o.z = num(o.def.z);
      if (o.vz == null) o.vz = 0;
      var f = o.comps.fisica, col = o.comps.colisor;
      if (f && (f.corpo || 'dinamico') === 'dinamico') dinam.push(o);
      else if (o.vx || o.vy || o.vz) { o.x += o.vx * dt; o.y += o.vy * dt; o.z += o.vz * dt; }
      if (col) { todos.push(o); if (!col.gatilho && !(f && (f.corpo || 'dinamico') === 'dinamico')) solidos.push(o); }
    });
    var g = jogo.cena.gravidade3d == null ? 22 : num(jogo.cena.gravidade3d);
    cada(dinam, function (o) {
      var f = o.comps.fisica, solido = o.comps.colisor && !o.comps.colisor.gatilho;
      o.vz -= g * (f.gravidade == null ? 1 : num(f.gravidade, 1)) * dt;
      o.noChao = false;
      var eixos = [['x', 'vx'], ['y', 'vy'], ['z', 'vz']];
      for (var e = 0; e < 3; e++) {
        var k = eixos[e][0], vk = eixos[e][1];
        var antes = solido ? solidos.map(function (sd) { return sobre3(dims3(o), dims3(sd)); }) : null;
        o[k] += o[vk] * dt;
        if (!solido) continue;
        for (var i = 0; i < solidos.length; i++) {
          var A = dims3(o), B = dims3(solidos[i]);
          if (antes[i] || !sobre3(A, B)) continue; // so resolve o que este eixo causou
          var a0 = A[k + '0'], a1 = A[k + '1'], b0 = B[k + '0'], b1 = B[k + '1'];
          var desl = (a0 + a1) / 2 < (b0 + b1) / 2 ? b0 - a1 : b1 - a0;
          o[k] += desl;
          if (k === 'z' && desl > 0) o.noChao = true;
          if ((desl > 0 && o[vk] < 0) || (desl < 0 && o[vk] > 0)) o[vk] = -o[vk] * num(f.quique, 0);
        }
      }
      // chao do terreno (relevo esculpido / gerado)
      if (terrenos.length && Flow.d3) {
        var meia = (dims3(o).z1 - dims3(o).z0) / 2;
        for (var tt = 0; tt < terrenos.length; tt++) {
          var hT = Flow.d3.alturaTerreno(terrenos[tt], terrenos[tt].comps.terreno, o.x, o.y);
          if (hT != null && o.z - meia < hT) { o.z = hT + meia; if (o.vz < 0) o.vz = 0; o.noChao = true; }
        }
      }
      if (o.noChao) { var atr = f.atrito == null ? 0.2 : num(f.atrito); o.vx *= Math.max(0, 1 - atr * 6 * dt); o.vy *= Math.max(0, 1 - atr * 6 * dt); }
    });
    var pares = {}, ant = jogo._pares || {};
    for (var i = 0; i < todos.length; i++) for (var j = i + 1; j < todos.length; j++) {
      var p = todos[i], q = todos[j];
      if (!p.scripts.length && !q.scripts.length) continue;
      if (!sobre3(dims3(p), dims3(q))) {
        var P = dims3(p), Q = dims3(q);
        var enc = P.x0 <= Q.x1 && P.x1 >= Q.x0 && P.y0 <= Q.y1 && P.y1 >= Q.y0 && (Math.abs(P.z0 - Q.z1) < 0.02 || Math.abs(P.z1 - Q.z0) < 0.02);
        if (!enc) continue;
      }
      var k2 = p.id < q.id ? p.id + '|' + q.id : q.id + '|' + p.id;
      pares[k2] = [p, q];
      if (!ant[k2]) { contato(p, q, 'aoColidir'); contato(q, p, 'aoColidir'); }
    }
    for (var kk in ant) if (ant.hasOwnProperty(kk) && !pares[kk]) { contato(ant[kk][0], ant[kk][1], 'aoSeparar'); contato(ant[kk][1], ant[kk][0], 'aoSeparar'); }
    jogo._pares = pares;
  }
  jogo._fisica3d = fisica3d;

  Flow.jogo3d = {
    ativo: false,
    montar: function (cena, j) {
      var T = G.THREE;
      if (!T) { console.error('Cena 3D: falta js/lib/three.min.js no index.html @ index.html:1'); this.ativo = false; return; }
      this.ativo = true;
      this.yaw = num((cena.camera3d || {}).giro, 0) * RAD;
      if (!this.cv) {
        this.cv = doc.createElement('canvas');
        this.cv.style.cssText = 'position:absolute;left:0;top:0;width:100%;height:100%;display:block';
        raiz.insertBefore(this.cv, canvas);
        this.r = new T.WebGLRenderer({ canvas: this.cv, antialias: true });
        this.r.shadowMap.enabled = true;
        this.r.shadowMap.type = T.PCFSoftShadowMap;
      }
      this.r.setPixelRatio(dpr);
      var s = this.s = new T.Scene();
      s.background = new T.Color(cena.fundo || '#101018');
      if (cena.neblina) s.fog = new T.Fog(cena.fundo || '#101018', num(cena.neblina, 30) * 0.4, num(cena.neblina, 30));
      this.cam = new T.PerspectiveCamera(num((cena.camera3d || {}).campo, 60), 1, 0.1, 2000);
      var luz = cena.luz || {};
      if (luz.padrao !== false) s.add(new T.HemisphereLight(0xffffff, 0x444466, num(luz.ambiente, 0.55)));
      var sol = new T.DirectionalLight(luz.cor || 0xffffff, luz.padrao === false ? 0 : num(luz.intensidade, 0.9));
      sol.position.set(8, 20, 10);
      if (luz.sombras !== false) {
        sol.castShadow = true;
        sol.shadow.mapSize.set(1024, 1024);
        var sc = sol.shadow.camera; sc.left = -30; sc.right = 30; sc.top = 30; sc.bottom = -30; sc.near = 1; sc.far = 80;
      }
      s.add(sol); s.add(sol.target);
      this.sol = sol;
      var self = this;
      cada(j.objetos, function (o) { self.criarMalha(o); });
    },
    criarMalha: function (o) {
      var T = G.THREE;
      if (o.z == null) o.z = num(o.def.z);
      if (o.vz == null) o.vz = 0;
      if (!T || (!o.comps.malha && !o.comps.modelo && !o.comps.boneco && !o.comps.terreno && !o.comps.luz)) return;
      var r = Flow.d3.construir(o.comps, Flow._baseImagens || '', function (msg) { console.error(msg + ' @ ' + ((o.comps.modelo || {}).arquivo || 'cena') + ':1'); });
      o._mesh = r.obj;
      o._3d = r;
      r.aoPronto(function () { o._anim3d = r.animador; });
      this.s.add(r.obj);
    },
    /** Arrastar o dedo na tela gira a camera em volta do personagem. */
    ligarToque: function () {
      var self = this;
      if (this._toqueOk) return;
      this._toqueOk = true;
      var ult = null;
      var ultY = null;
      canvas.addEventListener('pointerdown', function (ev) { ult = ev.clientX; ultY = ev.clientY; });
      canvas.addEventListener('pointermove', function (ev) {
        if (ult == null || !jogo.cena || jogo.cena.dimensao !== '3d' || (jogo.cena.camera3d || {}).girarComToque === false) return;
        self.yaw = (self.yaw || 0) - (ev.clientX - ult) * 0.008;
        if ((jogo.cena.camera3d || {}).modo === 'primeira') self.pitch = limitar((self.pitch || 0) - (ev.clientY - ultY) * 0.006, -1.2, 1.2);
        ult = ev.clientX; ultY = ev.clientY;
      });
      var fim = function () { ult = null; };
      canvas.addEventListener('pointerup', fim);
      canvas.addEventListener('pointercancel', fim);
    },
    desenhar: function (j) {
      var self = this, w = canvas.width / dpr, h = canvas.height / dpr;
      var agora = Date.now(), dt = this._ult ? Math.min(0.1, (agora - this._ult) / 1000) : 0;
      this._ult = agora;
      this.r.setSize(w, h, false);
      this.cam.aspect = w / h; this.cam.updateProjectionMatrix();
      this.ligarToque();
      cada(j.objetos, function (o) {
        if (!o._mesh && (o.comps.malha || o.comps.modelo || o.comps.boneco || o.comps.terreno || o.comps.luz)) self.criarMalha(o);
        if (!o._mesh) return;
        var m = o.comps.malha || {};
        o._mesh.visible = o.ativo && o.visivel;
        o._mesh.position.set(o.x, o.z, o.y);
        if (m.forma !== 'plano') o._mesh.rotation.y = -(o.rotacao || 0) * RAD;
        o._mesh.scale.set(o.escalaX == null ? 1 : o.escalaX, o.escalaZ == null ? 1 : o.escalaZ, o.escalaY == null ? 1 : o.escalaY);
        if (o._anim3d && !jogo.pausado) o._anim3d.atualizar(dt);
      });
      // objetos destruidos saem da cena 3D
      this.s.children.slice().forEach(function (c) { if ((c.isMesh || c.isGroup) && !j.objetos.some(function (o) { return o._mesh === c; })) self.s.remove(c); });
      var c3 = j.cena.camera3d || {}, alvo = c3.seguir ? j.encontrar(c3.seguir) : null;
      var ax = alvo ? alvo.x : num(c3.alvoX), ay = alvo ? alvo.y : num(c3.alvoY), az = alvo ? alvo.z : 0;
      var dist = num(c3.distancia, 9), alt = num(c3.altura, 6), yaw = this.yaw || 0, modo = c3.modo || 'terceira';
      var cam = this.cam, suave = num(c3.suave, 0.15);
      var cx, cy, cz, lx = ax, ly = ay, lz = az + num(c3.olharAltura, 0.8);
      if (alvo && alvo._mesh) alvo._mesh.visible = modo !== 'primeira' && alvo.ativo && alvo.visivel;
      if (modo === 'primeira') {
        // olhos na cabeca, olhando para onde o personagem vira
        var olho = az + (dims3(alvo || { comps: {}, x: 0, y: 0, z: 0 }).z1 - az) * 0.85, pt = this.pitch || 0;
        cx = ax; cy = ay; cz = olho;
        lx = ax - Math.sin(yaw) * Math.cos(pt) * 5; ly = ay - Math.cos(yaw) * Math.cos(pt) * 5; lz = olho + Math.sin(pt) * 5;
        suave = 1;
      } else if (modo === 'cima') { cx = ax; cy = ay + 0.01 + dist * 0.25; cz = az + Math.max(dist, alt) * 1.6; }
      else if (modo === 'lado') { cx = ax; cy = ay + dist; cz = az + alt * 0.35; lz = az + 0.6; }
      else if (modo === 'fixa') { cx = num(c3.x, 0); cy = num(c3.y, 10); cz = num(c3.z, 8); if (!alvo) { lx = num(c3.alvoX); ly = num(c3.alvoY); lz = 0; } }
      else {
        if (modo === 'orbita') this.yaw = yaw = yaw + dt * num(c3.velocidadeOrbita, 0.3);
        cx = ax + Math.sin(yaw) * dist; cy = ay + Math.cos(yaw) * dist; cz = az + alt;
      }
      cam.position.x += (cx - cam.position.x) * suave; cam.position.y += (cz - cam.position.y) * suave; cam.position.z += (cy - cam.position.z) * suave;
      if (!this._camIni) { cam.position.set(cx, cz, cy); this._camIni = true; }
      cam.lookAt(lx, lz, ly);
      this.sol.position.set(ax + 8, 20, ay + 10); this.sol.target.position.set(ax, 0, ay);
      this.r.render(this.s, cam);
      // HUD (textos fixos) no canvas 2D por cima
      var c = ctx;
      c.setTransform(1, 0, 0, 1, 0, 0);
      c.clearRect(0, 0, canvas.width, canvas.height);
      var et = escalaTela() * dpr, ox = (canvas.width - jogo.largura * et) / 2, oy = (canvas.height - jogo.altura * et) / 2;
      c.setTransform(et, 0, 0, et, ox, oy);
      cada(j.objetos, function (o) { var t = o.comps.texto; if (t && o.ativo && o.visivel) desenharTexto(c, o, t); });
      Flow.emitir('desenhar', c);
    }
  };
})(this);

/* ======================================================================
 * Flow.d3 — modelos 3D, esqueletos e animacoes (usado pelo jogo e pelo editor de cena)
 *
 *  Componentes:
 *   modelo    {"arquivo":"modelos/heroi.glb", "ajustarAltura":1.8, "escala":1, "giro":0, "deslocZ":0, "animacao":"parado", "cor":""}
 *   boneco    {"altura":1.8, "corPele","corRoupa","corCalca","corCabelo", "animacao":"parado"}   (personagem pronto com esqueleto)
 *   personagem{"velocidade":4, "corrida":7, "pulo":8, "animParado":"parado", "animAndar":"andar", "animCorrer":"correr", "animPular":"pular"}
 *  Animacoes prontas (presets): parado, andar, correr, pular, acenar, dancar, atacar, sentar, morrer
 *  Funcionam no boneco e em modelos com esqueleto humano (nomes estilo Mixamo/Unity: Hips, Spine, LeftArm, LeftUpLeg...).
 *  Se o modelo tiver animacoes proprias (GLB), elas sao usadas primeiro (por nome).
 * ==================================================================== */
(function (G) {
  'use strict';
  var Flow = G.Flow;
  var d3 = Flow.d3 = {};

  // ---------- carregar arquivos por XHR (fetch nao funciona em file:// no WebView) ----------
  function corrigirFileLoader(T) {
    if (!T || !T.FileLoader || T.FileLoader._flow) return;
    T.FileLoader._flow = true;
    T.FileLoader.prototype.load = function (url, onLoad, onProgress, onError) {
      var self = this;
      if (this.path !== undefined && this.path) url = this.path + url;
      url = this.manager.resolveURL(url);
      var x = new XMLHttpRequest();
      x.open('GET', url, true);
      var tipo = this.responseType || '';
      x.responseType = tipo === 'arraybuffer' || tipo === 'blob' || tipo === 'document' ? tipo : (tipo === 'json' ? 'text' : 'text');
      self.manager.itemStart(url);
      x.onload = function () {
        if (x.status === 200 || x.status === 0) {
          var r = x.response;
          if (tipo === 'json') { try { r = JSON.parse(r); } catch (e) { if (onError) onError(e); self.manager.itemError(url); self.manager.itemEnd(url); return; } }
          if (r == null || (r.byteLength === 0 && x.status === 0)) { if (onError) onError(new Error('arquivo vazio ou nao encontrado: ' + url)); self.manager.itemError(url); }
          else if (onLoad) onLoad(r);
        } else { if (onError) onError(new Error('HTTP ' + x.status + ': ' + url)); self.manager.itemError(url); }
        self.manager.itemEnd(url);
      };
      x.onerror = function () { if (onError) onError(new Error('Nao consegui ler ' + url)); self.manager.itemError(url); self.manager.itemEnd(url); };
      x.send(null);
    };
  }

  var cache = {};
  /** Carrega um modelo (glb, gltf, obj, fbx). cb({cena, clipes}) ou cb(null, erro). Cache por arquivo. */
  d3.carregar = function (arquivo, base, cb) {
    var T = G.THREE;
    corrigirFileLoader(T);
    var url = (base || '') + arquivo;
    var c = cache[url];
    if (c) { if (c.pronto) cb(c.pronto, c.erro); else c.espera.push(cb); return; }
    c = cache[url] = { espera: [cb] };
    function fim(r, e) { c.pronto = r; c.erro = e; var l = c.espera; c.espera = []; l.forEach(function (f) { f(r, e); }); }
    var ext = arquivo.split('.').pop().toLowerCase();
    try {
      if (ext === 'glb' || ext === 'gltf') {
        if (!T.GLTFLoader) return fim(null, 'falta js/lib/three-extras.min.js');
        new T.GLTFLoader().load(url, function (g) { fim({ cena: g.scene, clipes: g.animations || [] }); }, null, function (e) { fim(null, e && e.message || String(e)); });
      } else if (ext === 'fbx') {
        if (!T.FBXLoader) return fim(null, 'falta js/lib/three-extras.min.js');
        new T.FBXLoader().load(url, function (o) { fim({ cena: o, clipes: o.animations || [] }); }, null, function (e) { fim(null, e && e.message || String(e)); });
      } else if (ext === 'obj') {
        if (!T.OBJLoader) return fim(null, 'falta js/lib/three-extras.min.js');
        var mtl = url.replace(/\.obj$/i, '.mtl');
        var carregarObj = function (mats) {
          var l = new T.OBJLoader(); if (mats) l.setMaterials(mats);
          l.load(url, function (o) { fim({ cena: o, clipes: [] }); }, null, function (e) { fim(null, e && e.message || String(e)); });
        };
        new T.MTLLoader().load(mtl, function (m) { m.preload(); carregarObj(m); }, null, function () { carregarObj(null); });
      } else fim(null, 'formato nao suportado: .' + ext + ' (use glb, gltf, obj ou fbx)');
    } catch (e) { fim(null, e.message); }
  };

  // ---------- boneco pronto (esqueleto de THREE.Bone) ----------
  d3.boneco = function (op) {
    var T = G.THREE;
    op = op || {};
    var alt = Number(op.altura) || 1.8, k = alt / 1.8;
    var pele = new T.MeshStandardMaterial({ color: op.corPele || '#f1c27d', roughness: 0.7 });
    var roupa = new T.MeshStandardMaterial({ color: op.corRoupa || '#ffffff', roughness: 0.6 });
    var calca = new T.MeshStandardMaterial({ color: op.corCalca || '#3b3b46', roughness: 0.8 });
    var cabelo = new T.MeshStandardMaterial({ color: op.corCabelo || '#222222', roughness: 0.9 });
    var escuro = new T.MeshStandardMaterial({ color: '#111111' });
    var raiz = new T.Group(); raiz.name = 'Boneco';
    function osso(nome, pai, x, y, z) { var b = new T.Bone(); b.name = nome; b.position.set(x * k, y * k, z * k); pai.add(b); return b; }
    function peca(pai, geo, mat, x, y, z) { var m = new T.Mesh(geo, mat); m.position.set(x * k, y * k, z * k); m.castShadow = true; m.receiveShadow = true; pai.add(m); return m; }
    function membro(r, l) { return new T.CylinderGeometry(r * k, r * 0.85 * k, l * k, 10); }
    var quadril = osso('quadril', raiz, 0, 0.95, 0);
    peca(quadril, new T.BoxGeometry(0.34 * k, 0.16 * k, 0.2 * k), calca, 0, 0, 0);
    var coluna = osso('coluna', quadril, 0, 0.08, 0);
    var peito = osso('peito', coluna, 0, 0.2, 0);
    peca(coluna, new T.BoxGeometry(0.36 * k, 0.24 * k, 0.21 * k), roupa, 0, 0.1, 0);
    peca(peito, new T.BoxGeometry(0.42 * k, 0.28 * k, 0.23 * k), roupa, 0, 0.12, 0);
    var pescoco = osso('pescoco', peito, 0, 0.29, 0);
    peca(pescoco, membro(0.05, 0.08), pele, 0, 0.03, 0);
    var cabeca = osso('cabeca', pescoco, 0, 0.08, 0);
    peca(cabeca, new T.SphereGeometry(0.13 * k, 18, 14), pele, 0, 0.12, 0);
    var cab = peca(cabeca, new T.SphereGeometry(0.135 * k, 18, 10, 0, Math.PI * 2, 0, Math.PI * 0.52), cabelo, 0, 0.13, -0.005);
    cab.rotation.x = -0.25;
    peca(cabeca, new T.SphereGeometry(0.018 * k, 8, 6), escuro, 0.045, 0.13, 0.12);
    peca(cabeca, new T.SphereGeometry(0.018 * k, 8, 6), escuro, -0.045, 0.13, 0.12);
    ['E', 'D'].forEach(function (lado) {
      var s = lado === 'E' ? 1 : -1;
      var braco = osso('braco' + lado, peito, 0.25 * s, 0.24, 0);
      peca(braco, membro(0.055, 0.3), roupa, 0, -0.15, 0);
      var ante = osso('antebraco' + lado, braco, 0, -0.3, 0);
      peca(ante, membro(0.045, 0.27), pele, 0, -0.135, 0);
      var mao = osso('mao' + lado, ante, 0, -0.27, 0);
      peca(mao, new T.SphereGeometry(0.05 * k, 10, 8), pele, 0, -0.04, 0);
      var coxa = osso('coxa' + lado, quadril, 0.1 * s, -0.06, 0);
      peca(coxa, membro(0.075, 0.42), calca, 0, -0.21, 0);
      var canela = osso('canela' + lado, coxa, 0, -0.42, 0);
      peca(canela, membro(0.06, 0.4), calca, 0, -0.2, 0);
      var pe = osso('pe' + lado, canela, 0, -0.4, 0);
      peca(pe, new T.BoxGeometry(0.1 * k, 0.07 * k, 0.22 * k), escuro, 0, -0.035, 0.05);
    });
    return raiz;
  };

  // ---------- mapa de ossos (nomes de varios programas -> nomes logicos) ----------
  var NOMES = {
    quadril: ['hips', 'pelvis', 'hip', 'quadril', 'bip01pelvis', 'jbipchips'],
    coluna: ['spine', 'coluna', 'spine01', 'bip01spine', 'jbipcspine'],
    peito: ['spine2', 'chest', 'upperchest', 'spine1', 'peito', 'spine02', 'bip01spine1', 'jbipcchest'],
    pescoco: ['neck', 'pescoco', 'neck01', 'bip01neck', 'jbipcneck'],
    cabeca: ['head', 'cabeca', 'bip01head', 'jbipchead'],
    bracoE: ['leftarm', 'upperarml', 'leftupperarm', 'larm', 'arml', 'lupperarm', 'bracoe', 'bip01lupperarm', 'jbiplupperarm'],
    antebracoE: ['leftforearm', 'lowerarml', 'leftlowerarm', 'forearml', 'lforearm', 'antebracoe', 'bip01lforearm', 'jbipllowerarm'],
    maoE: ['lefthand', 'handl', 'lhand', 'maoe', 'bip01lhand', 'jbiplhand'],
    bracoD: ['rightarm', 'upperarmr', 'rightupperarm', 'rarm', 'armr', 'rupperarm', 'bracod', 'bip01rupperarm', 'jbiprupperarm'],
    antebracoD: ['rightforearm', 'lowerarmr', 'rightlowerarm', 'forearmr', 'rforearm', 'antebracod', 'bip01rforearm', 'jbiprlowerarm'],
    maoD: ['righthand', 'handr', 'rhand', 'maod', 'bip01rhand', 'jbiprhand'],
    coxaE: ['leftupleg', 'thighl', 'leftupperleg', 'upperlegl', 'lthigh', 'coxae', 'bip01lthigh', 'jbiplupperleg'],
    canelaE: ['leftleg', 'calfl', 'shinl', 'leftlowerleg', 'lowerlegl', 'lcalf', 'canelae', 'bip01lcalf', 'jbipllowerleg'],
    peE: ['leftfoot', 'footl', 'lfoot', 'pee', 'bip01lfoot', 'jbiplfoot'],
    coxaD: ['rightupleg', 'thighr', 'rightupperleg', 'upperlegr', 'rthigh', 'coxad', 'bip01rthigh', 'jbiprupperleg'],
    canelaD: ['rightleg', 'calfr', 'shinr', 'rightlowerleg', 'lowerlegr', 'rcalf', 'canelad', 'bip01rcalf', 'jbiprlowerleg'],
    peD: ['rightfoot', 'footr', 'rfoot', 'ped', 'bip01rfoot', 'jbiprfoot']
  };
  function normal(n) { return String(n || '').toLowerCase().replace(/mixamorig\d*/g, '').replace(/^(def|org|mch|armature|rig)[^a-z0-9]+/, '').replace(/[^a-z0-9]/g, ''); }
  d3.mapearOssos = function (raiz) {
    var porNome = {}, mapa = {};
    raiz.traverse(function (o) { if (o.isBone || /bone|joint|osso/i.test(o.type)) { var n = normal(o.name); if (!porNome[n]) porNome[n] = o; } });
    for (var log in NOMES) {
      var cs = NOMES[log];
      for (var i = 0; i < cs.length && !mapa[log]; i++) if (porNome[cs[i]]) mapa[log] = porNome[cs[i]];
    }
    return mapa;
  };
  d3.contarOssos = function (raiz) { var n = 0; raiz.traverse(function (o) { if (o.isBone) n++; }); return n; };

  // ---------- animacoes prontas (deltas em radianos no espaco do personagem; frente = +Z) ----------
  // braco/perna para frente = rx negativo; tronco para frente = rx positivo; lado esquerdo do personagem = +X
  var S = Math.sin, C = Math.cos, PI = Math.PI;
  function pos(v) { return v > 0 ? v : 0; }
  d3.PRESETS = {
    parado: { loop: true, f: function (t) { var r = S(t * 1.6);
      return { coluna: [0.02 * r, 0, 0], cabeca: [0, 0.06 * S(t * 0.4), 0], bracoE: [0, 0, 0.07 + 0.02 * r], bracoD: [0, 0, -0.07 - 0.02 * r], antebracoE: [-0.08, 0, 0], antebracoD: [-0.08, 0, 0], raizY: 0.005 * r }; } },
    andar: { loop: true, f: function (t) { var w = t * PI * 2 * 1.1, s = S(w);
      return { coxaE: [-0.55 * s, 0, 0], coxaD: [0.55 * s, 0, 0], canelaE: [0.8 * pos(-S(w - 0.6)), 0, 0], canelaD: [0.8 * pos(S(w - 0.6)), 0, 0],
        peE: [0.2 * s, 0, 0], peD: [-0.2 * s, 0, 0], bracoE: [0.45 * s, 0, 0.06], bracoD: [-0.45 * s, 0, -0.06], antebracoE: [-0.25 - 0.15 * pos(-s), 0, 0], antebracoD: [-0.25 - 0.15 * pos(s), 0, 0],
        coluna: [0.04, 0.08 * s, 0], cabeca: [0, -0.06 * s, 0], raizY: 0.025 * Math.abs(C(w)) }; } },
    correr: { loop: true, f: function (t) { var w = t * PI * 2 * 1.6, s = S(w);
      return { coxaE: [-0.95 * s, 0, 0], coxaD: [0.95 * s, 0, 0], canelaE: [1.3 * pos(-S(w - 0.8)) + 0.2, 0, 0], canelaD: [1.3 * pos(S(w - 0.8)) + 0.2, 0, 0],
        bracoE: [0.85 * s, 0, 0.1], bracoD: [-0.85 * s, 0, -0.1], antebracoE: [-1.3, 0, 0], antebracoD: [-1.3, 0, 0],
        coluna: [0.22, 0.12 * s, 0], cabeca: [-0.15, -0.08 * s, 0], raizY: 0.06 * Math.abs(C(w)) }; } },
    pular: { loop: false, dur: 0.9, f: function (t) { var a = Math.min(1, t / 0.25);
      return { coxaE: [-0.9 * a, 0, 0], coxaD: [-0.5 * a, 0, 0], canelaE: [1.2 * a, 0, 0], canelaD: [0.9 * a, 0, 0], bracoE: [-2.5 * a, 0, 0.3 * a], bracoD: [-2.5 * a, 0, -0.3 * a],
        antebracoE: [-0.3 * a, 0, 0], antebracoD: [-0.3 * a, 0, 0], coluna: [0.1 * a, 0, 0] }; } },
    acenar: { loop: true, f: function (t) {
      return { bracoD: [-0.2, 0, -2.6], antebracoD: [0, 0, -0.35 + 0.45 * S(t * 9)], bracoE: [0, 0, 0.08], antebracoE: [-0.1, 0, 0], cabeca: [0, -0.15, 0.08], coluna: [0, -0.06, 0.03 * S(t * 2)] }; } },
    dancar: { loop: true, f: function (t) { var w = t * PI * 2 * 1.2, s = S(w), c = C(w);
      return { quadril: [0, 0.25 * s, 0.08 * c], coluna: [0, -0.2 * s, -0.12 * c], cabeca: [0.1 * Math.abs(s), 0.2 * s, 0], bracoE: [-1.2 - 0.8 * pos(s), 0, 0.6], bracoD: [-1.2 - 0.8 * pos(-s), 0, -0.6],
        antebracoE: [-0.8, 0, 0], antebracoD: [-0.8, 0, 0], coxaE: [-0.3 * pos(s), 0, 0], coxaD: [-0.3 * pos(-s), 0, 0], canelaE: [0.6 * pos(s), 0, 0], canelaD: [0.6 * pos(-s), 0, 0], raizY: 0.05 * Math.abs(s) }; } },
    atacar: { loop: true, f: function (t) { var p = (t * 1.6) % 1, g = p < 0.25 ? p / 0.25 : Math.max(0, 1 - (p - 0.25) / 0.5);
      return { bracoD: [-1.55 * g, 0, -0.1], antebracoD: [-1.4 * (1 - g), 0, 0], bracoE: [-0.6, 0, 0.2], antebracoE: [-1.6, 0, 0], coluna: [0.08, -0.45 * g, 0], coxaE: [-0.3, 0, 0], canelaE: [0.3, 0, 0], coxaD: [0.25, 0, 0] }; } },
    sentar: { loop: true, f: function (t) {
      return { coxaE: [-1.55, 0, 0.05], coxaD: [-1.55, 0, -0.05], canelaE: [1.55, 0, 0], canelaD: [1.55, 0, 0], bracoE: [-0.5, 0, 0.1], bracoD: [-0.5, 0, -0.1], antebracoE: [-0.6, 0, 0], antebracoD: [-0.6, 0, 0], coluna: [0.03 * S(t * 1.5), 0, 0], raizY: -0.42 }; } },
    morrer: { loop: false, dur: 1.2, f: function (t) { var a = Math.min(1, t / 0.9), e = a * a;
      return { raizRx: -1.5 * e, bracoE: [-0.4 * e, 0, 1.0 * e], bracoD: [-0.4 * e, 0, -1.0 * e], cabeca: [-0.3 * e, 0.2 * e, 0], coxaE: [-0.2 * e, 0, 0], canelaE: [0.3 * e, 0, 0], raizY: 0.1 * e }; } }
  };
  d3.NOMES_PRESETS = Object.keys(d3.PRESETS);
  var APELIDOS = { parado: ['idle', 'parado', 'stand', 'breath'], andar: ['walk', 'andar', 'walking'], correr: ['run', 'correr', 'running', 'sprint'], pular: ['jump', 'pular', 'pulo'],
    acenar: ['wave', 'acenar', 'hello'], dancar: ['dance', 'dancar', 'samba'], atacar: ['attack', 'punch', 'atacar', 'slash', 'hit'], sentar: ['sit', 'sentar'], morrer: ['death', 'die', 'dead', 'morrer'] };

  // ---------- Animador ----------
  function Animador(raiz, clipes, pivo) {
    var T = G.THREE;
    this.raiz = raiz; this.pivo = pivo || raiz;
    this.clipes = clipes || [];
    this.mixer = this.clipes.length ? new T.AnimationMixer(raiz) : null;
    this.ossos = d3.mapearOssos(raiz);
    this.temEsqueleto = !!(this.ossos.quadril || this.ossos.coxaE || this.ossos.bracoE);
    this.t = 0; this.preset = null; this.anterior = null; this.mistura = 1; this.acao = null; this.nome = '';
    this.prepararRepouso();
  }
  d3.Animador = Animador;
  Animador.prototype.prepararRepouso = function () {
    var T = G.THREE;
    this.raiz.updateMatrixWorld(true);
    var qRaizInv = new T.Quaternion(); this.raiz.getWorldQuaternion(qRaizInv); qRaizInv.invert();
    this.rep = {};
    var abaixo = new T.Vector3(0, -1, 0);
    for (var k in this.ossos) {
      var b = this.ossos[k];
      var P = new T.Quaternion();
      if (b.parent) { b.parent.getWorldQuaternion(P); P.premultiply(qRaizInv); }
      var r = { R: b.quaternion.clone(), P: P, Pi: P.clone().invert() };
      // braco em pose T (horizontal): corrige para os bracos ficarem para baixo
      if ((k === 'bracoE' || k === 'bracoD') && b.children.length) {
        var w0 = new T.Vector3(), w1 = new T.Vector3(); b.getWorldPosition(w0);
        var filho = b.children.filter(function (c) { return c.isBone; })[0] || b.children[0];
        filho.getWorldPosition(w1);
        var dir = w1.sub(w0).applyQuaternion(qRaizInv).normalize();
        if (Math.abs(dir.y) < 0.6) {
          var alvo = abaixo.clone(); alvo.x = k === 'bracoE' ? 0.12 : -0.12; alvo.normalize();
          var Dc = new T.Quaternion().setFromUnitVectors(dir, alvo);
          r.R = r.Pi.clone().multiply(Dc).multiply(r.P).multiply(b.quaternion);
        }
      }
      this.rep[k] = r;
    }
    this.raizY0 = this.pivo.position.y;
  };
  Animador.prototype.nomes = function () {
    var l = this.clipes.map(function (c) { return c.name; });
    if (this.temEsqueleto) d3.NOMES_PRESETS.forEach(function (n) { if (l.indexOf(n) < 0) l.push(n); });
    return l;
  };
  Animador.prototype.acharClipe = function (nome) {
    if (!nome) return null;
    var n = String(nome).toLowerCase(), l = this.clipes, i;
    for (i = 0; i < l.length; i++) if (l[i].name.toLowerCase() === n) return l[i];
    var ap = APELIDOS[n] || [n];
    for (var a = 0; a < ap.length; a++) for (i = 0; i < l.length; i++) if (l[i].name.toLowerCase().replace(/^.*\|/, '').indexOf(ap[a]) >= 0) return l[i];
    return null;
  };
  /** Toca uma animacao: clipe do modelo (pelo nome) ou animacao pronta (preset). */
  Animador.prototype.tocar = function (nome, reiniciar) {
    if (!nome || (nome === this.nome && !reiniciar)) return;
    var T = G.THREE;
    var clipe = this.acharClipe(nome);
    this.nome = nome;
    if (clipe && this.mixer) {
      var nova = this.mixer.clipAction(clipe);
      var pre = d3.PRESETS[String(nome).toLowerCase()];
      nova.setLoop(pre && !pre.loop ? T.LoopOnce : T.LoopRepeat);
      nova.clampWhenFinished = true;
      nova.reset().setEffectiveWeight(1).fadeIn(0.2).play();
      if (this.acao && this.acao !== nova) this.acao.fadeOut(0.2);
      this.acao = nova;
      if (this.preset) { this.anterior = null; this.preset = null; this.restaurar(); }
      return;
    }
    var p = d3.PRESETS[String(nome).toLowerCase()];
    if (!p || !this.temEsqueleto) return;
    if (this.acao) { this.acao.fadeOut(0.2); this.acao = null; }
    this.anterior = this.preset ? { p: this.preset, t: this.t } : null;
    this.preset = p; this.t = 0; this.mistura = this.anterior ? 0 : 1;
  };
  Animador.prototype.restaurar = function () {
    for (var k in this.rep) this.ossos[k].quaternion.copy(this.rep[k].R);
    this.pivo.position.y = this.raizY0; this.pivo.rotation.x = 0;
  };
  Animador.prototype.atualizar = function (dt) {
    if (this.mixer) this.mixer.update(dt);
    if (!this.preset) return;
    var T = G.THREE;
    this.t += dt;
    if (this.anterior) { this.anterior.t += dt; this.mistura = Math.min(1, this.mistura + dt / 0.25); if (this.mistura >= 1) this.anterior = null; }
    var tp = this.preset.loop ? this.t : Math.min(this.t, this.preset.dur || 1);
    var a = this.preset.f(tp), b = null, m = this.mistura;
    if (this.anterior) { var p0 = this.anterior.p; b = p0.f(p0.loop ? this.anterior.t : Math.min(this.anterior.t, p0.dur || 1)); }
    var e = this._e || (this._e = new T.Euler()), q = this._q || (this._q = new T.Quaternion());
    for (var k in this.rep) {
      var v = a[k] || [0, 0, 0];
      if (b) { var u = b[k] || [0, 0, 0]; v = [u[0] + (v[0] - u[0]) * m, u[1] + (v[1] - u[1]) * m, u[2] + (v[2] - u[2]) * m]; }
      var r = this.rep[k];
      e.set(v[0], v[1], v[2], 'XYZ');
      q.setFromEuler(e);
      // local = P^-1 * D * P * R  (rotacao no espaco do personagem, em volta da junta)
      this.ossos[k].quaternion.copy(r.Pi).multiply(q).multiply(r.P).multiply(r.R);
    }
    var y = a.raizY || 0, rx = a.raizRx || 0;
    if (b) { y = (b.raizY || 0) + (y - (b.raizY || 0)) * m; rx = (b.raizRx || 0) + (rx - (b.raizRx || 0)) * m; }
    this.pivo.position.y = this.raizY0 + y;
    this.pivo.rotation.x = rx;
  };

  /**
   * Monta o objeto 3D de uma definicao (malha, modelo ou boneco).
   * Devolve {obj: THREE.Group, altura, animador (pode chegar depois), aoPronto(fn)}.
   * O grupo tem a origem no CENTRO do colisor (como o motor); o modelo fica com os pes embaixo.
   */
  d3.construir = function (comps, base, aoErro) {
    var T = G.THREE;
    var grupo = new T.Group();
    var r = { obj: grupo, animador: null, prontos: [] };
    r.aoPronto = function (f) { if (r.animador || r.pronto) f(r); else r.prontos.push(f); };
    function pronto() { r.pronto = true; r.prontos.forEach(function (f) { f(r); }); r.prontos = []; }
    var m = comps.malha, mo = comps.modelo, bo = comps.boneco;
    if (comps.luz) { r.luz = construirLuz(comps.luz, grupo); if (!m && !mo && !bo && !comps.terreno) { r.altura = 0; pronto(); return r; } }
    if (comps.terreno) { r.terreno = construirTerreno(comps.terreno, grupo); r.altura = 0; pronto(); return r; }
    if (m) {
      var w = Number(m.largura) || 1, d = Number(m.profundidade) || (m.forma === 'plano' ? 10 : 1), h = Number(m.altura) || 1;
      var geo = m.forma === 'esfera' ? new T.SphereGeometry(w / 2, 28, 18)
        : m.forma === 'cilindro' ? new T.CylinderGeometry(w / 2, w / 2, h, 24)
        : m.forma === 'plano' ? new T.PlaneGeometry(w, d)
        : new T.BoxGeometry(w, h, d);
      var mat = new T.MeshStandardMaterial({ color: m.cor || '#8b7cff', roughness: m.aspereza == null ? 0.6 : Number(m.aspereza), metalness: m.metal == null ? 0.05 : Number(m.metal) });
      if (m.imagem) { var tx = new T.TextureLoader().load((base || '') + m.imagem); tx.wrapS = tx.wrapT = T.RepeatWrapping; tx.repeat.set(Number(m.repetir) || 1, Number(m.repetir) || 1); mat.map = tx; }
      var mesh = new T.Mesh(geo, mat);
      mesh.castShadow = m.forma !== 'plano'; mesh.receiveShadow = true;
      if (m.forma === 'plano') mesh.rotation.x = -Math.PI / 2;
      grupo.add(mesh);
      r.altura = m.forma === 'plano' ? 0.1 : h;
      pronto();
      return r;
    }
    var col = comps.colisor || {};
    var alturaCol = Number(col.altura) || (mo && Number(mo.ajustarAltura)) || (bo && Number(bo.altura)) || 1.8;
    r.altura = alturaCol;
    var pivo = new T.Group();               // recebe o balanco das animacoes
    pivo.position.y = -alturaCol / 2;       // pes na base do colisor
    grupo.add(pivo);
    if (bo) {
      var b = d3.boneco(bo);
      pivo.add(b);
      r.modelo = b;
      r.animador = new Animador(b, [], b);
      r.animador.tocar(bo.animacao || 'parado');
      pronto();
      return r;
    }
    if (mo && mo.arquivo) {
      d3.carregar(mo.arquivo, base, function (res, erro) {
        if (!res) { if (aoErro) aoErro('Modelo ' + mo.arquivo + ': ' + erro); pronto(); return; }
        var cena = T.SkeletonUtils ? T.SkeletonUtils.clone(res.cena) : res.cena.clone(true);
        cena.traverse(function (o) {
          if (o.isMesh) {
            o.castShadow = true; o.receiveShadow = true;
            if (mo.cor && o.material) { o.material = o.material.clone(); o.material.color && o.material.color.set(mo.cor); }
          }
        });
        var aj = new T.Group(); aj.add(cena);
        // escala para a altura pedida e pes no chao
        cena.updateMatrixWorld(true);
        var caixa = new T.Box3().setFromObject(cena), tam = new T.Vector3(); caixa.getSize(tam);
        var esc = Number(mo.escala) || 1;
        if (Number(mo.ajustarAltura) > 0 && tam.y > 0) esc *= Number(mo.ajustarAltura) / tam.y;
        aj.scale.setScalar(esc);
        var centro = new T.Vector3(); caixa.getCenter(centro);
        cena.position.x -= centro.x; cena.position.z -= centro.z; cena.position.y -= caixa.min.y;
        aj.position.y = Number(mo.deslocZ) || 0;
        aj.rotation.y = (Number(mo.giro) || 0) * Math.PI / 180;
        pivo.add(aj);
        r.modelo = cena;
        var clipes = res.clipes.slice();
        var extras = (mo.animacoes || []).filter(function (x) { return x; });
        var falta = extras.length;
        function fimExtras() {
          r.clipes = clipes;
          r.animador = new Animador(cena, clipes, aj);
          r.animador.tocar(mo.animacao || (clipes[0] ? clipes[0].name : 'parado'));
          pronto();
        }
        if (!falta) { fimExtras(); return; }
        // animacoes em arquivos separados (ex.: Mixamo "sem pele": Correr.fbx, Pular.fbx)
        extras.forEach(function (arq) {
          d3.carregar(arq, base, function (ex, erro2) {
            if (ex && ex.clipes) ex.clipes.forEach(function (c, i) {
              var cc = c.clone();
              if (!cc.name || /^(mixamo\.com|take ?\d*|animation|anim|default)$/i.test(cc.name) || ex.clipes.length === 1) cc.name = arq.split('/').pop().replace(/\.[^.]+$/, '') + (ex.clipes.length > 1 && i ? '_' + i : '');
              // tira o prefixo "mixamorig:" das trilhas para casar com o modelo
              cc.tracks.forEach(function (tk) { tk.name = tk.name.replace(/mixamorig\d*:/g, 'mixamorig'); });
              clipes.push(cc);
            });
            else if (aoErro) aoErro('Animacao ' + arq + ': ' + erro2);
            if (--falta === 0) fimExtras();
          });
        });
      });
      return r;
    }
    pronto();
    return r;
  };

  // ================= TERRENO =================
  // {"tipo":"terreno","tamanho":60,"resolucao":48,"alturas":[...(res+1)^2],"estilo":"colinas","semente":1,"alturaMax":8,"agua":true,"nivelAgua":0.18,
  //  "cores":{"agua":"#2b6cb0","areia":"#d9c38f","grama":"#4f9d4f","rocha":"#7d7a74","neve":"#f5f5f5"}}
  function aleatorio(semente) { var a = (semente | 0) || 1; return function () { a = (a * 1664525 + 1013904223) | 0; return ((a >>> 0) % 100000) / 100000; }; }
  function ruido(semente) {
    var r = aleatorio(semente), p = [];
    for (var i = 0; i < 256; i++) p.push(r());
    function v(x, y) { var h = (Math.imul((x | 0) * 374761393 + (y | 0) * 668265263, 1274126177) >>> 0) & 255; return p[h]; }
    function suave(t) { return t * t * (3 - 2 * t); }
    return function (x, y) {
      var x0 = Math.floor(x), y0 = Math.floor(y), fx = suave(x - x0), fy = suave(y - y0);
      var a = v(x0, y0), b = v(x0 + 1, y0), c = v(x0, y0 + 1), d = v(x0 + 1, y0 + 1);
      return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fy;
    };
  }
  function fbm(n, x, y, oit) { var t = 0, amp = 0.5, f = 1, s = 0; for (var i = 0; i < oit; i++) { t += n(x * f, y * f) * amp; s += amp; amp *= 0.5; f *= 2; } return t / s; }
  d3.ESTILOS_TERRENO = { planicie: 'Planicie', colinas: 'Colinas', montanhas: 'Montanhas', ilha: 'Ilha', dunas: 'Dunas (deserto)', canion: 'Canion (degraus)', crateras: 'Crateras', vale: 'Vale com rio' };
  /** Gera alturas (0..alturaMax) para (res+1)x(res+1) pontos. */
  d3.gerarTerreno = function (res, estilo, semente, alturaMax) {
    res = res | 0 || 48; alturaMax = Number(alturaMax) || 8;
    var n = ruido(semente || 1), n2 = ruido((semente || 1) * 7 + 3), out = [];
    var crat = [];
    if (estilo === 'crateras') { var r = aleatorio(semente || 1); for (var k = 0; k < 7; k++) crat.push([r(), r(), 0.06 + r() * 0.12]); }
    for (var iy = 0; iy <= res; iy++) for (var ix = 0; ix <= res; ix++) {
      var u = ix / res, w = iy / res, x = u * 4, y = w * 4, h;
      switch (estilo) {
        case 'planicie': h = fbm(n, x, y, 3) * 0.18; break;
        case 'montanhas': { var m = 0, amp = 0.5, f = 1, sum = 0; for (var o = 0; o < 6; o++) { var q = 1 - Math.abs(n(x * f, y * f) * 2 - 1); m += q * q * amp; sum += amp; amp *= 0.5; f *= 2; } h = Math.pow(m / sum, 1.6); break; }
        case 'ilha': { var dx = u - 0.5, dy = w - 0.5, dist = Math.sqrt(dx * dx + dy * dy) * 2; h = Math.max(0, fbm(n, x, y, 5) * 1.1 - dist * dist * 0.95); break; }
        case 'dunas': { var war = fbm(n2, x, y, 3) * 2; h = 0.25 + 0.22 * Math.sin((x * 2.2 + war) * 2.2) * (0.6 + 0.4 * fbm(n, x, y, 2)) + fbm(n, x * 2, y * 2, 2) * 0.1; break; }
        case 'canion': { var b = fbm(n, x, y, 4); h = Math.floor(b * 7) / 7 + (b * 7 % 1) * 0.04; break; }
        case 'crateras': { h = 0.35 + fbm(n, x, y, 4) * 0.25; for (var c = 0; c < crat.length; c++) { var ex = u - crat[c][0], ey = w - crat[c][1], d = Math.sqrt(ex * ex + ey * ey) / crat[c][2]; if (d < 1.3) h += d < 1 ? -0.3 * (1 - d * d) : 0.12 * (1.3 - d) / 0.3; } break; }
        case 'vale': { var rio = Math.abs(w - 0.5 - Math.sin(u * 6.28 + fbm(n2, x, y, 2)) * 0.12) * 2; h = Math.min(1, rio * 1.4) * (0.5 + fbm(n, x, y, 5) * 0.6); break; }
        default: h = fbm(n, x, y, 4) * 0.55; // colinas
      }
      out.push(Math.round(Math.max(0, Math.min(1, h)) * alturaMax * 100) / 100);
    }
    return out;
  };
  /** Altura do terreno (m, no mundo) no ponto (x, y) do mundo, ou null se fora. o = definicao/objeto do terreno. */
  d3.alturaTerreno = function (o, tr, wx, wy) {
    var S2 = Number(tr.tamanho) || 60, res = Number(tr.resolucao) || 48, a = tr.alturas || [];
    var u = (wx - (o.x || 0) + S2 / 2) / S2 * res, v = (wy - (o.y || 0) + S2 / 2) / S2 * res;
    if (u < 0 || v < 0 || u > res || v > res) return null;
    var x0 = Math.min(res - 1, Math.floor(u)), y0 = Math.min(res - 1, Math.floor(v)), fx = u - x0, fy = v - y0, L = res + 1;
    var h00 = a[y0 * L + x0] || 0, h10 = a[y0 * L + x0 + 1] || 0, h01 = a[(y0 + 1) * L + x0] || 0, h11 = a[(y0 + 1) * L + x0 + 1] || 0;
    return (o.z || 0) + (h00 + (h10 - h00) * fx) + ((h01 + (h11 - h01) * fx) - (h00 + (h10 - h00) * fx)) * fy;
  };
  var CORES_TERRENO = { agua: '#2b6cb0', areia: '#d9c38f', grama: '#4f9d4f', rocha: '#7d7a74', neve: '#f5f5f5' };
  /** Atualiza alturas e cores da malha do terreno (usado ao esculpir). */
  d3.atualizarMalhaTerreno = function (mesh, tr) {
    var T = G.THREE, geo = mesh.geometry, pos = geo.attributes.position, res = Number(tr.resolucao) || 48, a = tr.alturas || [];
    var max = Number(tr.alturaMax) || 8, cs = tr.cores || {}, col = geo.attributes.color;
    var cAgua = new T.Color(cs.agua || CORES_TERRENO.agua), cAreia = new T.Color(cs.areia || CORES_TERRENO.areia), cGrama = new T.Color(cs.grama || CORES_TERRENO.grama),
      cRocha = new T.Color(cs.rocha || CORES_TERRENO.rocha), cNeve = new T.Color(cs.neve || CORES_TERRENO.neve), cor = new T.Color();
    var nivel = tr.agua ? (Number(tr.nivelAgua) || 0.18) * max : -1;
    for (var i = 0; i < pos.count; i++) {
      var h = a[i] || 0;
      pos.setY(i, h);
      var t = h / max;
      if (h <= nivel + 0.15) cor.copy(cAreia);
      else if (t < 0.55) cor.copy(cGrama).lerp(cRocha, Math.max(0, (t - 0.4) / 0.15));
      else if (t < 0.8) cor.copy(cRocha);
      else cor.copy(cRocha).lerp(cNeve, Math.min(1, (t - 0.8) / 0.08));
      col.setXYZ(i, cor.r, cor.g, cor.b);
    }
    pos.needsUpdate = true; col.needsUpdate = true;
    geo.computeVertexNormals();
    geo.computeBoundingSphere(); geo.computeBoundingBox();
  };
  function construirTerreno(tr, grupo) {
    var T = G.THREE;
    var S2 = Number(tr.tamanho) || 60, res = Math.max(4, Math.min(160, Number(tr.resolucao) || 48));
    tr.resolucao = res;
    if (!tr.alturas || tr.alturas.length !== (res + 1) * (res + 1)) tr.alturas = d3.gerarTerreno(res, tr.estilo || 'colinas', tr.semente || 1, tr.alturaMax || 8);
    var geo = new T.PlaneGeometry(S2, S2, res, res);
    geo.rotateX(-Math.PI / 2);
    geo.setAttribute('color', new T.Float32BufferAttribute(new Float32Array(geo.attributes.position.count * 3), 3));
    var mesh = new T.Mesh(geo, new T.MeshStandardMaterial({ vertexColors: true, roughness: 0.95, flatShading: tr.facetado !== false }));
    mesh.receiveShadow = true; mesh.castShadow = true;
    mesh.userData.terreno = true;
    d3.atualizarMalhaTerreno(mesh, tr);
    grupo.add(mesh);
    if (tr.agua) {
      var agua = new T.Mesh(new T.PlaneGeometry(S2, S2), new T.MeshStandardMaterial({ color: (tr.cores || {}).agua || CORES_TERRENO.agua, transparent: true, opacity: 0.72, roughness: 0.2, metalness: 0.1 }));
      agua.rotation.x = -Math.PI / 2;
      agua.position.y = (Number(tr.nivelAgua) || 0.18) * (Number(tr.alturaMax) || 8);
      agua.userData.agua = true;
      grupo.add(agua);
    }
    return mesh;
  }

  // ================= LUZES =================
  // {"tipo":"luz","luz":"ponto|spot|direcional|ambiente|ceu","cor":"#fff","intensidade":1,"alcance":12,"angulo":35,"sombras":true}
  function construirLuz(l, grupo) {
    var T = G.THREE, cor = l.cor || '#ffffff', it = l.intensidade == null ? 1 : Number(l.intensidade), luz;
    switch (l.luz) {
      case 'spot': luz = new T.SpotLight(cor, it * 2, Number(l.alcance) || 20, (Number(l.angulo) || 35) * Math.PI / 180, 0.35, 1.5); luz.target.position.set(0, -1, 0); grupo.add(luz.target); break;
      case 'direcional': luz = new T.DirectionalLight(cor, it); luz.target.position.set(-0.3, -1, -0.2); grupo.add(luz.target); break;
      case 'ambiente': luz = new T.AmbientLight(cor, it * 0.6); break;
      case 'ceu': luz = new T.HemisphereLight(cor, l.corChao || '#444455', it * 0.7); break;
      default: luz = new T.PointLight(cor, it * 1.5, Number(l.alcance) || 12, 1.6);
    }
    if (l.sombras && luz.shadow) { luz.castShadow = true; luz.shadow.mapSize.set(512, 512); }
    luz.userData.luz = true;
    grupo.add(luz);
    return luz;
  }

  /** Escolhe a animacao do personagem pelo movimento (parado/andar/correr/pular). */
  d3.animarPersonagem = function (o, pc) {
    if (!o._anim3d || pc.animAuto === false || o._animForcada > (Flow.jogo.tempo || 0)) return;
    var v = Math.sqrt(o.vx * o.vx + o.vy * o.vy);
    var nome = !o.noChao && Math.abs(o.vz) > 0.5 ? (pc.animPular || 'pular')
      : v > (Number(pc.velocidade) || 4) * 1.15 ? (pc.animCorrer || 'correr')
      : v > 0.4 ? (pc.animAndar || 'andar') : (pc.animParado || 'parado');
    o._anim3d.tocar(nome);
  };
})(this);
