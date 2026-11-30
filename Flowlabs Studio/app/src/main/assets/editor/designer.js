/*
 * Designer de layouts estilo Android Studio: Design | Dividir | Codigo.
 * Trabalha direto no arquivo XML:
 *  - Flow:    telas/*.xml  (<Tela><Coluna><Botao .../></Coluna></Tela>), listadas no flow.json
 *  - Android: res/layout/*.xml de projetos do AIDE (LinearLayout, TextView, Button...)
 * Mexer no visual reescreve o XML; editar o XML atualiza o visual.
 */
(function () {
  'use strict';
  var el = U.el, icone = U.icone, C = U.C;
  var NS_AND = Android.NS;

  // ===================================================================
  // Dialetos
  // ===================================================================
  var FLOW = {
    nome: 'flow',
    paleta: [
      { tag: 'Coluna', nome: 'Coluna', ic: 'camadas', at: { espaco: '8', preenchimento: '8' } },
      { tag: 'Linha', nome: 'Linha', ic: 'dir', at: { espaco: '8' } },
      { tag: 'Cartao', nome: 'Cartao', ic: 'tela', at: { espaco: '8' } },
      { tag: 'Texto', nome: 'Texto', ic: 'texto', at: { texto: 'Texto' } },
      { tag: 'Botao', nome: 'Botao', ic: 'mao', at: { texto: 'Botao' } },
      { tag: 'Imagem', nome: 'Imagem', ic: 'imagem', at: { largura: 'cheia', altura: '160', raio: '12' } },
      { tag: 'Campo', nome: 'Campo', ic: 'editar', at: { rotulo: 'Campo', dica: 'Digite...' } },
      { tag: 'Interruptor', nome: 'Interruptor', ic: 'check', at: { texto: 'Opcao' } },
      { tag: 'Lista', nome: 'Lista', ic: 'menu', at: {}, filhos: [['Item', { titulo: 'Item 1' }], ['Item', { titulo: 'Item 2' }]] },
      { tag: 'Abas', nome: 'Abas', ic: 'tilemap', at: {}, filhos: [['Aba', { titulo: 'Aba 1', espaco: '8' }], ['Aba', { titulo: 'Aba 2', espaco: '8' }]] },
      { tag: 'Menu', nome: 'Menu inferior', ic: 'baixo', at: { posicao: 'baixo' }, filhos: [['Item', { texto: 'Inicio', icone: '🏠', tela: 'inicio' }], ['Item', { texto: 'Perfil', icone: '👤' }]] },
      { tag: 'Barra', nome: 'Barra de titulo', ic: 'cima', at: { titulo: 'Titulo' } },
      { tag: 'Espaco', nome: 'Espaco', ic: 'escalar', at: { altura: '16' } },
      { tag: 'Divisor', nome: 'Divisor', ic: 'esq', at: {} },
      { tag: 'Html', nome: 'HTML livre', ic: 'codigo', at: {} }
    ],
    conteiner: function (x) { return /^(Tela|Coluna|Linha|Cartao|Aba)$/.test(x.tagName); },
    horizontal: function (x) { return x.tagName === 'Linha'; },
    idDe: function (x) { return x.getAttribute('id') || ''; },
    definirId: function (x, v) { x.setAttribute('id', v); },
    nomeTipo: function (x) { var p = FLOW.paleta.filter(function (q) { return q.tag === x.tagName; })[0]; return p ? p.nome : x.tagName; },
    icone: function (x) { var p = FLOW.paleta.filter(function (q) { return q.tag === x.tagName; })[0]; return p ? p.ic : (x.tagName === 'Tela' ? 'tela' : 'componente'); },
    rotulo: function (x) { return x.getAttribute('texto') || x.getAttribute('titulo') || x.getAttribute('rotulo') || ''; },
    novoId: function (tag) { return tag.charAt(0).toLowerCase() + tag.slice(1); },
    modelo: function (nome) { return '<?xml version="1.0" encoding="utf-8"?>\n<Tela nome="' + nome + '" titulo="' + nome + '">\n  <Barra id="barra_' + nome + '" titulo="' + nome + '"/>\n  <Coluna id="conteudo_' + nome + '" preenchimento="16" espaco="12">\n    <Texto id="texto_' + nome + '" texto="Nova tela"/>\n  </Coluna>\n</Tela>\n'; },
    get: function (x, n) { var v = x.getAttribute(n); return v == null ? '' : v; },
    set: function (x, n, v) { if (v === '' || v == null) x.removeAttribute(n); else x.setAttribute(n, String(v)); }
  };

  var ANDROID = {
    nome: 'android',
    paleta: [
      { tag: 'TextView', nome: 'TextView', ic: 'texto', at: { layout_width: 'wrap_content', layout_height: 'wrap_content', text: 'TextView' } },
      { tag: 'Button', nome: 'Button', ic: 'mao', at: { layout_width: 'wrap_content', layout_height: 'wrap_content', text: 'Button' } },
      { tag: 'EditText', nome: 'EditText', ic: 'editar', at: { layout_width: 'match_parent', layout_height: 'wrap_content', hint: 'Digite' } },
      { tag: 'ImageView', nome: 'ImageView', ic: 'imagem', at: { layout_width: '100dp', layout_height: '100dp', src: '@drawable/ic_launcher' } },
      { tag: 'CheckBox', nome: 'CheckBox', ic: 'check', at: { layout_width: 'wrap_content', layout_height: 'wrap_content', text: 'CheckBox' } },
      { tag: 'Switch', nome: 'Switch', ic: 'check', at: { layout_width: 'match_parent', layout_height: 'wrap_content', text: 'Switch' } },
      { tag: 'RadioButton', nome: 'RadioButton', ic: 'alvo', at: { layout_width: 'wrap_content', layout_height: 'wrap_content', text: 'RadioButton' } },
      { tag: 'ProgressBar', nome: 'ProgressBar', ic: 'girar', at: { layout_width: 'wrap_content', layout_height: 'wrap_content' } },
      { tag: 'SeekBar', nome: 'SeekBar', ic: 'esq', at: { layout_width: 'match_parent', layout_height: 'wrap_content' } },
      { tag: 'Spinner', nome: 'Spinner', ic: 'baixo', at: { layout_width: 'match_parent', layout_height: 'wrap_content' } },
      { tag: 'ListView', nome: 'ListView', ic: 'menu', at: { layout_width: 'match_parent', layout_height: 'wrap_content' } },
      { tag: 'LinearLayout', nome: 'LinearLayout (V)', ic: 'camadas', at: { layout_width: 'match_parent', layout_height: 'wrap_content', orientation: 'vertical' } },
      { tag: 'LinearLayout', nome: 'LinearLayout (H)', ic: 'dir', at: { layout_width: 'match_parent', layout_height: 'wrap_content', orientation: 'horizontal' } },
      { tag: 'FrameLayout', nome: 'FrameLayout', ic: 'tela', at: { layout_width: 'match_parent', layout_height: 'wrap_content' } },
      { tag: 'RelativeLayout', nome: 'RelativeLayout', ic: 'tilemap', at: { layout_width: 'match_parent', layout_height: 'wrap_content' } },
      { tag: 'ScrollView', nome: 'ScrollView', ic: 'baixo', at: { layout_width: 'match_parent', layout_height: 'match_parent' } },
      { tag: 'View', nome: 'View (linha)', ic: 'esq', at: { layout_width: 'match_parent', layout_height: '1dp', background: '#DDDDDD' } },
      { tag: 'Space', nome: 'Space', ic: 'escalar', at: { layout_width: 'match_parent', layout_height: '16dp' } }
    ],
    conteiner: function (x) { return Android.ehConteiner(x); },
    horizontal: function (x) { return Android.horizontal(x); },
    idDe: function (x) { var v = ANDROID.get(x, 'id'); return v.replace(/^@\+?id\//, ''); },
    definirId: function (x, v) { ANDROID.set(x, 'id', '@+id/' + v); },
    nomeTipo: function (x) { return Android.curto(x.tagName); },
    icone: function (x) { var t = Android.curto(x.tagName); var p = ANDROID.paleta.filter(function (q) { return q.tag === t; })[0]; return p ? p.ic : (Android.ehConteiner(x) ? 'camadas' : 'componente'); },
    rotulo: function (x) { return ANDROID.get(x, 'text') || ANDROID.get(x, 'hint') || ''; },
    novoId: function (tag) { return tag.charAt(0).toLowerCase() + tag.slice(1); },
    modelo: function () { return '<?xml version="1.0" encoding="utf-8"?>\n<LinearLayout\n    xmlns:android="http://schemas.android.com/apk/res/android"\n    android:layout_width="match_parent"\n    android:layout_height="match_parent"\n    android:orientation="vertical"\n    android:padding="16dp">\n\n    <TextView\n        android:id="@+id/textView1"\n        android:layout_width="wrap_content"\n        android:layout_height="wrap_content"\n        android:text="Nova tela" />\n\n</LinearLayout>\n'; },
    get: function (x, n) { var v = x.getAttributeNS(NS_AND, n); if (!v) v = x.getAttribute('android:' + n); return v || ''; },
    set: function (x, n, v) {
      if (v === '' || v == null) { x.removeAttributeNS(NS_AND, n); x.removeAttribute('android:' + n); }
      else x.setAttributeNS(NS_AND, 'android:' + n, String(v));
    }
  };

  // ===================================================================
  // Estado
  // ===================================================================
  var D, arquivo, doc = null, texto = '', chaves = [], mapaDom = new Map(), sel = null, recursos = null, vig;
  var ec, escala = 1;
  var modo = localStorage.getItem('designer.modo') || 'design';

  function ehAndroid(a) { return /(^|\/)res\/layout[^\/]*\/[^\/]+\.xml$/.test(a || ''); }

  function arquivosFlow() {
    var f = S.flow();
    var l = (f.telas || []).slice();
    return l;
  }
  function escolherArquivoInicial() {
    var a = PARAMS.arquivo;
    if (a && /\.xml$/.test(a)) return a;
    var l = arquivosFlow();
    if (l.length) return l[0];
    return 'telas/inicio.xml';
  }

  function abrir(a) {
    arquivo = a;
    D = ehAndroid(a) ? ANDROID : FLOW;
    document.body.classList.toggle('d-android', D === ANDROID);
    recursos = D === ANDROID ? new Android.Recursos(a) : null;
    var t = S.ler(a);
    if (t == null) {
      t = D.modelo((a.split('/').pop() || 'tela').replace(/\.xml$/, ''));
      S.escrever(a, t);
      if (D === FLOW) registrarTela(a);
    }
    sel = null;
    definirTexto(t, true);
    hist.reiniciar();
    if (vig) vig.parado = true;
    var v = vig = U.vigiar(a, function () {
      if (v.parado || ec.focado()) return;
      definirTexto(S.ler(a) || '', true);
      U.aviso(a.split('/').pop() + ' mudou por fora: recarregado');
    });
    topo();
    base();
  }

  /** Recebe um texto XML (do disco ou do editor de codigo). */
  function definirTexto(t, atualizarEditor) {
    texto = t;
    if (atualizarEditor) ec.definir(t, true);
    try {
      var d = Xml.ler(t);
      var caminho = sel ? caminhoDe(sel) : null;
      doc = d;
      sel = caminho ? elementoDoCaminho(caminho) : null;
      mostrarErro(null);
    } catch (e) {
      mostrarErro(e);
      return false;
    }
    renderizar(); arvore(); props();
    return true;
  }
  function mostrarErro(e) {
    var b = document.getElementById('erroXml');
    if (!e) { b.style.display = 'none'; ec.erro(0); return; }
    b.style.display = 'block';
    b.textContent = 'Erro no XML' + (e.linha ? ' (linha ' + e.linha + ')' : '') + ': ' + e.message + ' — o visual mostra a ultima versao valida.';
    ec.erro(e.linha || 0);
    if (modo === 'design') U.aviso('XML com erro: abra o modo Codigo');
  }

  /** Depois de mudar o visual: reescreve o XML, salva e atualiza tudo. */
  function mudou() {
    var r = Xml.escrever(doc, { quebrarAtributos: D === ANDROID });
    texto = r.texto;
    ec.definir(texto, true);
    salvarJa();
    hist.marcar();
    renderizar(); arvore(); props();
  }
  function salvarJa() { S.escrever(arquivo, texto); if (vig) vig.ignorar(); }

  var hist = new U.Historico(function () { return texto; }, function (t) { definirTexto(t, true); salvarJa(); });

  function caminhoDe(x) {
    var c = [];
    while (x && x.parentNode && x.nodeType === 1) { c.unshift(Xml.filhos(x.parentNode).indexOf(x)); x = x.parentNode; }
    return c;
  }
  function elementoDoCaminho(c) {
    var x = doc;
    for (var i = 0; i < c.length; i++) { var f = Xml.filhos(x); if (!f[c[i]]) return null; x = f[c[i]]; }
    return x === doc ? null : x;
  }

  // ===================================================================
  // Topo, modos e barra inferior
  // ===================================================================
  function topo() {
    var t = document.getElementById('topo'); t.innerHTML = '';
    t.appendChild(U.bt('voltar', function () { salvarJa(); S.sair(); }));
    var nome = arquivo.split('/').pop();
    t.appendChild(el('div', { classe: 'tit' }, [el('div', { classe: 'seletor', aoclick: menuArquivos }, [el('b', { texto: nome }), el('span', { html: icone('baixo'), estilo: 'width:14px;height:14px;display:inline-flex' })])]));
    var m = el('div', { classe: 'modos' });
    [['design', 'Design'], ['dividir', 'Dividir'], ['codigo', 'Codigo']].forEach(function (x) {
      m.appendChild(el('span', { classe: x[0] === modo ? 'on' : '', texto: x[1], aoclick: function () { definirModo(x[0]); } }));
    });
    t.appendChild(m);
    t.appendChild(U.bt('play', function () { salvarJa(); S.preview(''); }, 'Preview', 'play'));
  }
  function definirModo(m) {
    modo = m;
    if (m === 'codigo') Array.prototype.forEach.call(document.querySelectorAll('.gaveta.aberta'), function (g) { g.classList.remove('aberta'); });
    try { localStorage.setItem('designer.modo', m); } catch (e) { }
    document.body.className = 'm-' + m + (D === ANDROID ? ' d-android' : '');
    document.body.classList.toggle('gav-on', !!document.querySelector('.gaveta.aberta'));
    topo();
    setTimeout(function () { ajustarEscala(); marcarSel(); marcarCodigo(true); ec.sincronizar(); }, 30);
  }
  function base() {
    var b = document.getElementById('base'); b.innerHTML = '';
    var f = function (ic, nome, acao, id) { return el('div', { classe: 'ferr', id: id || null, aoclick: acao }, [el('span', { html: icone(ic) }), el('span', { texto: nome })]); };
    b.appendChild(f('mais', 'Adicionar', paleta));
    b.appendChild(f('camadas', 'Arvore', function () { gaveta('gArvore'); }, 'fArvore'));
    b.appendChild(f('config', 'Atributos', function () { gaveta('gProps'); }, 'fProps'));
    b.appendChild(f('desfazer', 'Desfazer', function () { hist.desfazer(); }));
    b.appendChild(f('menu', 'Mais', menuMais));
    var mf = document.getElementById('maisFlutuante'); mf.innerHTML = '';
    mf.appendChild(U.bt('mais', paleta, 'Adicionar', 'play'));
    var s = document.getElementById('simbolos'); s.innerHTML = '';
    var bar = el('div', { estilo: 'display:flex;align-items:center' });
    bar.appendChild(U.bt('desfazer', function () { if (ec.focado()) document.execCommand('undo'); else hist.desfazer(); }, 'Desfazer', 'peq'));
    var sb = el('div', { estilo: 'flex:1;min-width:0' });
    bar.appendChild(sb);
    s.appendChild(bar);
    ec.barraSimbolos(sb, D === ANDROID ? ['<', '/>', '>', '="', '"', 'android:', '@+id/', 'match_parent', 'wrap_content', 'dp', '/', ':', '#'] : ['<', '/>', '>', '="', '"', '/', ':', '#', 'texto=', 'id=', 'aoTocar="ir:', '!--']);
  }
  function gaveta(id, abrir) {
    var g = document.getElementById(id), outra = document.getElementById(id === 'gArvore' ? 'gProps' : 'gArvore');
    var vai = abrir == null ? !g.classList.contains('aberta') : abrir;
    if (vai) outra.classList.remove('aberta');
    g.classList.toggle('aberta', vai);
    var fa = document.getElementById('fArvore'), fp = document.getElementById('fProps');
    if (fa) fa.classList.toggle('on', document.getElementById('gArvore').classList.contains('aberta'));
    if (fp) fp.classList.toggle('on', document.getElementById('gProps').classList.contains('aberta'));
    ajustarGavetas();
  }
  function ajustarGavetas() {
    document.body.classList.toggle('gav-on', !!document.querySelector('.gaveta.aberta'));
    setTimeout(function () { ajustarEscala(); marcarSel(); }, 270);
  }

  // ---------- arquivos (telas / layouts) ----------
  function registrarTela(a) {
    var f = S.flow();
    f.telas = f.telas || [];
    if (f.telas.indexOf(a) < 0) f.telas.push(a);
    if (!f.telaInicial) f.telaInicial = a.split('/').pop().replace(/\.xml$/, '');
    S.escreverJson('flow.json', f);
  }
  function menuArquivos() {
    var itens = [];
    if (D === FLOW) {
      var f = S.flow();
      arquivosFlow().forEach(function (a) {
        var nome = a.split('/').pop().replace(/\.xml$/, '');
        itens.push({ icone: a === arquivo ? 'check' : 'tela', texto: nome + (f.telaInicial === nome ? '  (inicial)' : ''), detalhe: a, acao: function () { salvarJa(); abrir(a); } });
      });
      itens.push('-');
      itens.push({ icone: 'mais', texto: 'Nova tela', acao: function () {
        U.pedir('Nome da nova tela', 'tela' + (arquivosFlow().length + 1), function (n) {
          n = String(n).trim().replace(/[^\w-]/g, ''); if (!n) return;
          var a = 'telas/' + n + '.xml';
          if (S.existe(a)) { U.aviso('Ja existe'); return; }
          S.escrever(a, FLOW.modelo(n)); registrarTela(a); salvarJa(); abrir(a);
        });
      } });
      itens.push({ icone: 'check', texto: 'Definir como tela inicial', acao: function () {
        var fj = S.flow(); fj.telaInicial = doc.documentElement.getAttribute('nome') || arquivo.split('/').pop().replace(/\.xml$/, ''); S.escreverJson('flow.json', fj); U.aviso('Tela inicial: ' + fj.telaInicial);
      } });
      if (arquivosFlow().length > 1) itens.push({ icone: 'lixeira', texto: 'Apagar esta tela', perigo: true, acao: function () {
        U.confirmar('Apagar ' + arquivo + '?', 'O arquivo e removido do projeto e do flow.json.', 'Apagar', function () {
          var fj = S.flow(); fj.telas = (fj.telas || []).filter(function (x) { return x !== arquivo; });
          var nome = arquivo.split('/').pop().replace(/\.xml$/, '');
          if (fj.telaInicial === nome) fj.telaInicial = (fj.telas[0] || '').split('/').pop().replace(/\.xml$/, '');
          S.escreverJson('flow.json', fj); S.apagar(arquivo); abrir(fj.telas[0]);
        });
      } });
    } else {
      var dir = arquivo.slice(0, arquivo.lastIndexOf('/'));
      var mapa = S.estrutura();
      if (mapa && mapa.layouts && mapa.layouts.length) {
        // todas as telas do app: layout + quem usa (Activity, Fragment, Adapter...)
        var daTela = {};
        (mapa.telas || []).forEach(function (t) { (t.layouts || []).forEach(function (l) { daTela[l] = t; }); });
        mapa.layouts.forEach(function (l) {
          (l.variantes || [l.arquivo]).forEach(function (a) {
            var t = daTela[a], pasta = a.split('/').slice(-2, -1)[0];
            itens.push({ icone: a === arquivo ? 'check' : (t ? 'tela' : 'designer'), texto: l.nome + (pasta !== 'layout' ? '  (' + pasta + ')' : '') + (t && t.inicial ? '  · inicial' : ''),
              detalhe: (l.usadoPor && l.usadoPor.length ? 'usado por ' + l.usadoPor.join(', ') : 'nao usado no codigo'), acao: function () { salvarJa(); abrir(a); } });
          });
        });
      } else (S.listar(dir) || []).forEach(function (x) {
        if (x.pasta || !/\.xml$/.test(x.nome)) return;
        var a = dir + '/' + x.nome;
        itens.push({ icone: a === arquivo ? 'check' : 'tela', texto: x.nome, acao: function () { salvarJa(); abrir(a); } });
      });
      var cl = mapa && (mapa.classes || []).filter(function (c) { return (c.layouts || []).indexOf(arquivo) >= 0; });
      if (cl && cl.length) {
        itens.push('-');
        cl.forEach(function (c) { itens.push({ icone: 'codigo', texto: 'Codigo desta tela: ' + c.nome, detalhe: c.arquivo, acao: function () { salvarJa(); S.codigo(c.arquivo, 1); } }); });
      }
      itens.push('-');
      itens.push({ icone: 'mais', texto: 'Novo layout', acao: function () {
        U.pedir('Nome do layout (ex.: activity_login)', 'layout_novo', function (n) {
          n = String(n).trim().toLowerCase().replace(/[^a-z0-9_]/g, '_'); if (!n) return;
          var a = dir + '/' + n + '.xml';
          if (S.existe(a)) { U.aviso('Ja existe'); return; }
          S.escrever(a, ANDROID.modelo()); salvarJa(); abrir(a);
        });
      } });
    }
    U.menu(D === FLOW ? 'Telas' : 'Layouts', itens);
  }
  function menuMais() {
    var itens = [
      { icone: 'codigo', texto: 'Abrir no editor de codigo completo', detalhe: arquivo, acao: function () { salvarJa(); S.codigo(arquivo, linhaSel()); } },
      { icone: 'camadas', texto: 'Arvore de componentes', acao: function () { gaveta('gArvore', true); } }
    ];
    if (D === FLOW) {
      itens.push({ icone: 'codigo', texto: 'Abrir js/app.js', detalhe: 'codigo do app', acao: function () { S.codigo('js/app.js', 1); } });
      itens.push({ icone: 'config', texto: 'Tema (css/estilo.css)', detalhe: 'cores --flow-primaria, --flow-fundo...', acao: function () { S.codigo('css/estilo.css', 1); } });
    } else {
      itens.push({ icone: 'recarregar', texto: 'Recarregar recursos', detalhe: 'strings, cores e imagens de res/', acao: function () { recursos = new Android.Recursos(arquivo); renderizar(); } });
    }
    U.menu('Designer', itens);
  }

  // ===================================================================
  // Render do celular
  // ===================================================================
  function ajustarEscala() {
    var p = document.getElementById('palco'), m = document.getElementById('moldura');
    if (!p.clientWidth) return;
    var e = Math.min((p.clientWidth - 24) / 376, (p.clientHeight - 16) / 736, 1.2);
    m.style.transform = 'scale(' + e + ')';
    escala = e;
  }
  function temaCss() {
    var css = S.ler('css/estilo.css') || '', r = {};
    css.replace(/--flow-([\w-]+)\s*:\s*([^;}\n]+)/g, function (m, k, v) { r[k] = v.trim(); });
    return r;
  }
  function renderizar() {
    var r = document.getElementById('rolagem');
    var st = r.scrollTop;
    r.innerHTML = '';
    chaves = []; mapaDom = new Map();
    var tl = document.getElementById('tela');
    if (!doc || !doc.documentElement) return;
    try {
      if (D === FLOW) {
        var tema = temaCss();
        ['primaria', 'superficie', 'raio', 'fonte', 'fundo', 'texto'].forEach(function (k) { if (tema[k]) tl.style.setProperty('--flow-' + k, tema[k]); });
        var raizX = doc.documentElement;
        var no = Flow.ui.xmlParaNo(raizX, chaves);
        var tela = { nome: raizX.getAttribute('nome') || 'tela', fundo: raizX.getAttribute('fundo') || '', corTexto: raizX.getAttribute('corTexto') || '' };
        if (raizX.tagName === 'Tela') { no.tipo = 'coluna'; ['nome', 'titulo', 'fundo', 'corTexto'].forEach(function (k) { delete no.props[k]; }); }
        tela.raiz = no;
        tl.style.background = tela.fundo || tema.fundo || '#fff';
        tl.style.color = tela.corTexto || tema.texto || '#111';
        var s = Flow.ui.construirTela(tela, { design: true }, {});
        r.appendChild(s);
        r.querySelectorAll('img').forEach(function (i) { var src = i.getAttribute('src'); if (src && !/^(file|https?|data|blob):/.test(src)) i.src = S.url(src); });
      } else {
        tl.style.background = '#fafafa'; tl.style.color = '#212121';
        r.appendChild(Android.renderizar(doc, recursos, chaves));
      }
    } catch (e) {
      r.appendChild(el('div', { estilo: 'padding:20px;color:#c00;font:13px sans-serif', texto: 'Erro ao desenhar: ' + e.message }));
    }
    r.querySelectorAll('[data-k]').forEach(function (d) {
      var x = chaves[Number(d.getAttribute('data-k'))];
      if (x && !mapaDom.has(x)) mapaDom.set(x, d);
      if (D === FLOW && x && FLOW.conteiner(x) && !Xml.filhos(x).length) { d.style.minHeight = d.style.minHeight || '48px'; d.style.outline = '1px dashed rgba(127,127,127,.5)'; }
    });
    r.scrollTop = st;
    marcarSel();
  }
  function marcarSel() {
    var b = document.getElementById('sel');
    var d = sel && mapaDom.get(sel);
    if (!d || modo === 'codigo') { b.style.display = 'none'; return; }
    var m = document.getElementById('moldura').getBoundingClientRect(), r = d.getBoundingClientRect();
    b.style.display = 'block';
    b.style.left = (r.left - m.left) / escala - 3 + 'px';
    b.style.top = (r.top - m.top) / escala - 3 + 'px';
    b.style.width = r.width / escala + 4 + 'px';
    b.style.height = r.height / escala + 4 + 'px';
    var id = D.idDe(sel);
    b.firstChild.textContent = D.nomeTipo(sel) + (id ? ' · ' + id : '');
  }

  // ---------- ligacao visual <-> linhas do codigo ----------
  /** Linha inicial de cada elemento no texto atual (na ordem do documento). */
  function linhasDosElementos() {
    var t = texto, r = [], i = 0, linha = 1;
    var re = /<!--[\s\S]*?-->|<\?[\s\S]*?\?>|<!\[CDATA\[[\s\S]*?\]\]>|<([A-Za-z_][\w:.-]*)|\n/g, m;
    while ((m = re.exec(t))) {
      if (m[0] === '\n') { linha++; continue; }
      linha += (m[0].match(/\n/g) || []).length * (m[1] ? 0 : 1);
      if (m[1]) r.push(linha);
    }
    return r;
  }
  function todosElementos() { return doc ? Array.prototype.slice.call(doc.getElementsByTagName('*')) : []; }
  function linhaSel() {
    if (!sel) return 1;
    var i = todosElementos().indexOf(sel), l = linhasDosElementos();
    return l[i] || 1;
  }
  function marcarCodigo(rolar) {
    if (!sel || modo === 'design') { ec.marcar(0); return; }
    var els = todosElementos(), l = linhasDosElementos(), i = els.indexOf(sel);
    if (i < 0 || !l[i]) { ec.marcar(0); return; }
    var fim = l[i];
    for (var k = i + 1; k < els.length; k++) { if (!sel.contains(els[k])) { fim = l[k] - 1; break; } fim = l[k]; }
    if (k >= els.length) fim = texto.split('\n').length - 1;
    // tira linhas vazias e o fechamento do pai
    var linhas = texto.split('\n');
    while (fim > l[i] && (!linhas[fim - 1].trim() || (/^\s*<\//.test(linhas[fim - 1]) && !new RegExp('^\\s*</' + sel.tagName.replace(/\./g, '\\.') + '>').test(linhas[fim - 1])))) fim--;
    ec.marcar(l[i], fim, rolar);
  }
  /** Cursor no codigo -> seleciona o elemento daquela linha. */
  function selecionarPeloCursor() {
    if (!doc) return;
    var v = ec.ta.value, p = ec.ta.selectionStart, linha = v.slice(0, p).split('\n').length;
    var els = todosElementos(), l = linhasDosElementos(), melhor = null;
    for (var i = 0; i < els.length; i++) if (l[i] <= linha) melhor = els[i];
    if (melhor && melhor !== sel) { sel = melhor; marcarSel(); arvore(); props(); marcarCodigo(false); }
  }

  function selecionar(x, abrirProps) {
    sel = x;
    marcarSel(); arvore(); props(); marcarCodigo(true);
    if (abrirProps) gaveta('gProps', true);
  }

  // ===================================================================
  // Arvore
  // ===================================================================
  function arvore() {
    var c = document.getElementById('arvore');
    c.innerHTML = '';
    if (!doc) return;
    var raiz = doc.documentElement;
    var acoes = el('div', { classe: 'acoes' });
    var dis = !sel || sel === raiz;
    [['cima', 'Subir', function () { moverIrmao(-1); }], ['baixo', 'Descer', function () { moverIrmao(1); }],
     ['esq', 'Tirar do grupo', recuar], ['dir', 'Por no grupo de cima', avancar],
     ['copiar', 'Duplicar', duplicar], ['lixeira', 'Apagar', apagar]].forEach(function (a) {
      var b = U.bt(a[0], a[2], a[1], 'peq'); if (dis) b.disabled = true; acoes.appendChild(b);
    });
    c.appendChild(acoes);
    var lista = el('div', { classe: 'arv' });
    (function rec(x, nivel) {
      var id = D.idDe(x), rot = D.rotulo(x);
      lista.appendChild(el('div', { classe: 'lista-it' + (x === sel ? ' sel' : ''), estilo: 'padding-left:' + (8 + nivel * 14) + 'px', aoclick: function () { selecionar(x); var d = mapaDom.get(x); if (d) d.scrollIntoView({ block: 'nearest' }); } }, [
        el('span', { html: icone(D.icone(x)) }),
        el('div', { classe: 'nm' }, [D.nomeTipo(x), ' ', el('span', { classe: 'tipo', texto: (id ? id : '') + (rot ? ' · ' + rot.slice(0, 18) : '') })])
      ]));
      Xml.filhos(x).forEach(function (f) { rec(f, nivel + 1); });
    })(raiz, 0);
    c.appendChild(lista);
  }
  function irmaos(x) { return Xml.filhos(x.parentNode); }
  function moverIrmao(d) {
    if (!sel || sel === doc.documentElement) return;
    var l = irmaos(sel), i = l.indexOf(sel), j = i + d;
    if (j < 0 || j >= l.length) return;
    var p = sel.parentNode;
    if (d < 0) p.insertBefore(sel, l[j]); else p.insertBefore(sel, l[j].nextSibling);
    mudou();
  }
  function recuar() {
    if (!sel) return;
    var p = sel.parentNode;
    if (!p || p === doc.documentElement || !p.parentNode || p.parentNode.nodeType !== 1) { U.aviso('Ja esta no grupo de fora'); return; }
    p.parentNode.insertBefore(sel, p.nextSibling);
    mudou();
  }
  function avancar() {
    if (!sel) return;
    var l = irmaos(sel), i = l.indexOf(sel);
    for (var k = i - 1; k >= 0; k--) if (D.conteiner(l[k])) { l[k].appendChild(sel); mudou(); return; }
    U.aviso('Nao ha um grupo (layout) acima');
  }
  function duplicar() {
    if (!sel || sel === doc.documentElement) return;
    var c = sel.cloneNode(true);
    [c].concat(Array.prototype.slice.call(c.getElementsByTagName('*'))).forEach(function (x) { if (D.idDe(x)) D.definirId(x, novoId(D.novoId(Android.curto(x.tagName)))); });
    sel.parentNode.insertBefore(c, sel.nextSibling);
    sel = c; mudou();
  }
  function apagar() {
    if (!sel || sel === doc.documentElement) return;
    var p = sel.parentNode;
    p.removeChild(sel);
    sel = p.nodeType === 1 ? p : null; mudou();
  }
  function novoId(base) {
    var ids = {};
    todosElementos().forEach(function (x) { var i = D.idDe(x); if (i) ids[i] = 1; });
    var n = 1; while (ids[base + n]) n++;
    return base + n;
  }

  // ===================================================================
  // Atributos (inspetor)
  // ===================================================================
  function props() {
    var c = document.getElementById('props');
    c.innerHTML = '';
    if (!sel) { document.getElementById('propsTit').textContent = 'Atributos'; c.appendChild(el('div', { classe: 'vazio', texto: 'Toque num componente da tela (ou na arvore) para editar.' })); return; }
    var x = sel;
    document.getElementById('propsTit').textContent = D.nomeTipo(x);
    var g = function (n) { return D.get(x, n); };
    var s = function (n) { return function (v) { D.set(x, n, v); mudou(); }; };
    var id = D.idDe(x);
    var idCampo = C.texto('id', id, function (v) {
      v = String(v).trim().replace(/[^\w]/g, '');
      if (v === id) return;
      if (v && todosElementos().some(function (o) { return o !== x && D.idDe(o) === v; })) { U.aviso('Ja existe o id ' + v); props(); return; }
      if (v) D.definirId(x, v); else if (D === FLOW) x.removeAttribute('id'); else ANDROID.set(x, 'id', '');
      mudou();
    });
    c.appendChild(U.secao('Identificacao', [idCampo, el('div', { classe: 'mini', texto: D === FLOW ? (id ? 'No codigo: Flow.ui.texto("' + id + '") · evento "toque:' + id + '"' : 'De um id para usar no codigo') : (id ? 'No Java: findViewById(R.id.' + id + ')' : '') })], { icone: 'componente' }));
    if (D === FLOW) propsFlow(c, x, g, s); else propsAndroid(c, x, g, s);
    // todos os atributos (como no Android Studio)
    var lista = [];
    for (var i = 0; i < x.attributes.length; i++) (function (at) {
      var inp = el('input', { type: 'text', value: at.value });
      inp.addEventListener('change', function () { x.setAttribute(at.name, inp.value); mudou(); });
      lista.push(el('div', { classe: 'campo' }, [el('label', { texto: at.name, title: at.name }), inp,
        U.bt('fechar', function () { x.removeAttribute(at.name); mudou(); }, 'Remover', 'peq')]));
    })(x.attributes[i]);
    lista.push(el('button', { classe: 'botao vidro', estilo: 'margin:6px;width:calc(100% - 12px)', texto: '+ Atributo', aoclick: function () {
      U.pedir('Nome do atributo', D === ANDROID ? 'android:' : '', function (n) {
        n = String(n).trim(); if (!n) return;
        U.pedir('Valor de ' + n, '', function (v) {
          if (/^android:/.test(n)) x.setAttributeNS(NS_AND, n, v); else x.setAttribute(n, v);
          mudou();
        });
      });
    } }));
    c.appendChild(U.secao('Todos os atributos (' + x.attributes.length + ')', lista, { icone: 'codigo', fechada: true }));
    c.appendChild(el('button', { classe: 'botao vidro', estilo: 'margin:8px 6px;width:calc(100% - 12px)', texto: 'Ver no codigo (linha ' + linhaSel() + ')', aoclick: function () { if (modo === 'design') definirModo('dividir'); else marcarCodigo(true); } }));
  }

  function propsFlow(c, x, g, s) {
    var t = x.tagName, esp = [];
    var EST = [{ v: '', t: 'Corpo' }, { v: 'titulo', t: 'Titulo' }, { v: 'subtitulo', t: 'Subtitulo' }, { v: 'legenda', t: 'Legenda' }];
    if (t === 'Tela') { esp.push(C.texto('Nome', g('nome'), s('nome'))); esp.push(C.texto('Titulo', g('titulo'), s('titulo'))); esp.push(C.cor('Fundo', g('fundo'), s('fundo'))); esp.push(C.cor('Cor do texto', g('corTexto'), s('corTexto'))); }
    if (t === 'Texto') { esp.push(C.area('Texto', g('texto'), s('texto'))); esp.push(C.escolha('Estilo', g('estilo'), EST, s('estilo'))); }
    if (t === 'Botao') { esp.push(C.texto('Texto', g('texto'), s('texto'))); esp.push(C.escolha('Variante', g('variante'), [{ v: '', t: 'Cheio' }, { v: 'contorno', t: 'Contorno' }, { v: 'texto', t: 'So texto' }], s('variante'))); esp.push(C.texto('Icone (emoji)', g('icone'), s('icone'))); }
    if (t === 'Imagem') { esp.push(C.arquivo('Imagem', g('src'), 'png,jpg,jpeg,gif,webp,svg', 'img', s('src'))); esp.push(C.escolha('Ajuste', g('ajuste'), [{ v: '', t: 'Cobrir' }, { v: 'conter', t: 'Conter' }, { v: 'esticar', t: 'Esticar' }], s('ajuste'))); }
    if (t === 'Campo') {
      esp.push(C.texto('Rotulo', g('rotulo'), s('rotulo'))); esp.push(C.texto('Dica', g('dica'), s('dica'))); esp.push(C.texto('Valor', g('valor'), s('valor')));
      esp.push(C.escolha('Tipo', g('tipoCampo'), [{ v: '', t: 'Texto' }, { v: 'numero', t: 'Numero' }, { v: 'senha', t: 'Senha' }, { v: 'email', t: 'E-mail' }, { v: 'telefone', t: 'Telefone' }, { v: 'data', t: 'Data' }, { v: 'multilinha', t: 'Varias linhas' }], s('tipoCampo')));
    }
    if (t === 'Interruptor') { esp.push(C.texto('Texto', g('texto'), s('texto'))); esp.push(C.bool('Ligado', g('valor') === 'true', function (v) { D.set(x, 'valor', v ? 'true' : ''); mudou(); })); }
    if (t === 'Barra') { esp.push(C.texto('Titulo', g('titulo'), s('titulo'))); esp.push(C.bool('Botao voltar', g('voltar') === 'true', function (v) { D.set(x, 'voltar', v ? 'true' : ''); mudou(); })); }
    if (t === 'Espaco') esp.push(C.numero('Altura', g('altura'), s('altura')));
    if (t === 'Aba') esp.push(C.texto('Titulo da aba', g('titulo'), s('titulo')));
    if (t === 'Menu') esp.push(C.escolha('Posicao', g('posicao') || 'baixo', ['baixo', 'topo'], s('posicao')));
    if (t === 'Item') {
      if (x.parentNode.tagName === 'Menu') { esp.push(C.texto('Texto', g('texto'), s('texto'))); esp.push(C.texto('Icone', g('icone'), s('icone'))); esp.push(C.escolha('Tela', g('tela'), [''].concat(nomesTelas()), s('tela'))); }
      else { esp.push(C.texto('Titulo', g('titulo'), s('titulo'))); esp.push(C.texto('Subtitulo', g('subtitulo'), s('subtitulo'))); esp.push(C.arquivo('Imagem', g('imagem'), 'png,jpg,jpeg,gif,webp', 'img', s('imagem'))); }
    }
    if (t === 'Lista' || t === 'Menu' || t === 'Abas') {
      var filho = t === 'Abas' ? 'Aba' : 'Item';
      esp.push(el('button', { classe: 'botao vidro', estilo: 'margin:6px;width:calc(100% - 12px)', texto: '+ ' + filho, aoclick: function () {
        var n = doc.createElement(filho);
        if (filho === 'Aba') { n.setAttribute('titulo', 'Aba ' + (Xml.filhos(x).length + 1)); n.setAttribute('espaco', '8'); }
        else if (t === 'Menu') { n.setAttribute('texto', 'Item'); n.setAttribute('icone', '•'); }
        else n.setAttribute('titulo', 'Item ' + (Xml.filhos(x).length + 1));
        x.appendChild(n); sel = n; mudou();
      } }));
    }
    if (t === 'Lista') esp.push(acao('Ao tocar num item', 'aoTocarItem', x));
    if (esp.length) c.appendChild(U.secao(FLOW.nomeTipo(x), esp, { icone: FLOW.icone(x), cor: 'var(--azul)' }));
    if (t === 'Item' || t === 'Aba' && false) return;

    var cont = FLOW.conteiner(x);
    var lay = [C.medida('Largura', g('largura'), s('largura')), C.medida('Altura', g('altura'), s('altura')),
      C.texto('Margem', g('margem'), s('margem'), 'ex.: 8 ou 8 16'), C.texto('Preenchimento', g('preenchimento'), s('preenchimento'), 'ex.: 12'), C.numero('Peso', g('peso'), s('peso'))];
    if (cont) {
      lay.push(C.numero('Espaco entre itens', g('espaco'), s('espaco')));
      lay.push(C.escolha('Alinhar', g('alinhar'), [{ v: '', t: '(padrao)' }, { v: 'inicio', t: 'Inicio' }, { v: 'centro', t: 'Centro' }, { v: 'fim', t: 'Fim' }, { v: 'esticar', t: 'Esticar' }], s('alinhar')));
      lay.push(C.escolha('Distribuir', g('distribuir'), [{ v: '', t: '(padrao)' }, { v: 'inicio', t: 'Inicio' }, { v: 'centro', t: 'Centro' }, { v: 'fim', t: 'Fim' }, { v: 'entre', t: 'Espaco entre' }, { v: 'redor', t: 'Ao redor' }], s('distribuir')));
      lay.push(C.bool('Rolavel', g('rolavel') === 'true', function (v) { D.set(x, 'rolavel', v ? 'true' : ''); mudou(); }));
    }
    c.appendChild(U.secao('Layout', lay, { icone: 'escalar' }));
    c.appendChild(U.secao('Aparencia', [
      C.cor('Fundo ("vidro" = glass)', g('fundo'), s('fundo')), C.cor('Cor do texto', g('cor'), s('cor')),
      C.numero('Tamanho da fonte', g('tamanhoFonte'), s('tamanhoFonte')),
      C.bool('Negrito', g('negrito') === 'true', function (v) { D.set(x, 'negrito', v ? 'true' : ''); mudou(); }),
      C.escolha('Alinhar texto', g('alinharTexto'), [{ v: '', t: '(padrao)' }, { v: 'esquerda', t: 'Esquerda' }, { v: 'centro', t: 'Centro' }, { v: 'direita', t: 'Direita' }], s('alinharTexto')),
      C.numero('Raio', g('raio'), s('raio')), C.texto('Borda', g('borda'), s('borda'), '1px solid #ccc'),
      C.bool('Sombra', g('sombra') === 'true', function (v) { D.set(x, 'sombra', v ? 'true' : ''); mudou(); }),
      C.numero('Opacidade', g('opacidade'), s('opacidade'), 0.1),
      C.bool('Visivel', g('visivel') !== 'false', function (v) { D.set(x, 'visivel', v ? '' : 'false'); mudou(); }),
      C.texto('CSS extra', g('estiloCss'), s('estiloCss'))
    ], { icone: 'olho', fechada: true }));
    if (!/^(Lista|Menu|Abas|Campo|Interruptor|Tela|Aba)$/.test(t)) {
      c.appendChild(U.secao('Ao tocar', [acao('Acao', 'aoTocar', x), botaoCodigo('toque', x)], { icone: 'mao', cor: 'var(--amarelo)' }));
    } else if (t === 'Campo' || t === 'Interruptor') c.appendChild(U.secao('Codigo', [botaoCodigo('mudou', x)], { icone: 'codigo' }));
    else if (t === 'Lista') c.appendChild(U.secao('Codigo', [botaoCodigo('item', x)], { icone: 'codigo' }));
    else if (t === 'Tela') c.appendChild(U.secao('Codigo', [botaoCodigo('tela', x)], { icone: 'codigo' }));
  }

  function nomesTelas() { return arquivosFlow().map(function (a) { return a.split('/').pop().replace(/\.xml$/, ''); }); }

  /** Acao ao tocar, gravada como texto: "ir:sobre", "toast:Ola", "voltar"... */
  function acao(rot, attr, x) {
    var box = el('div');
    function desenhar() {
      box.innerHTML = '';
      var v = x.getAttribute(attr) || '';
      var i = v.indexOf(':'), tipo = v ? (i < 0 ? v : v.slice(0, i)) : '', resto = i < 0 ? '' : v.slice(i + 1);
      box.appendChild(C.escolha(rot, tipo, [{ v: '', t: 'Nenhuma (so codigo)' }, { v: 'ir', t: 'Ir para tela' }, { v: 'voltar', t: 'Voltar tela' }, { v: 'toast', t: 'Mostrar aviso' }, { v: 'link', t: 'Abrir link' }, { v: 'vibrar', t: 'Vibrar' }, { v: 'compartilhar', t: 'Compartilhar' }, { v: 'sair', t: 'Fechar app' }, { v: 'js', t: 'JS curto' }], function (t) {
        var padrao = { ir: nomesTelas()[0] || '', toast: 'Ola!', link: 'https://', vibrar: '40', compartilhar: 'Texto', js: 'Flow.toast(1)' }[t];
        D.set(x, attr, t ? t + (padrao != null ? ':' + padrao : '') : ''); mudou();
      }));
      if (tipo === 'ir') box.appendChild(C.escolha('Tela', resto, nomesTelas(), function (n) { D.set(x, attr, 'ir:' + n); mudou(); }));
      else if (/^(toast|link|vibrar|compartilhar|js)$/.test(tipo)) box.appendChild(C.texto(tipo === 'vibrar' ? 'ms' : 'Valor', resto, function (n) { D.set(x, attr, tipo + ':' + n); mudou(); }));
    }
    desenhar();
    return box;
  }

  /** Cria (ou acha) a funcao do evento em js/app.js e abre o codigo nela. */
  function botaoCodigo(evento, x) {
    var rot = { toque: 'Codigo ao tocar', mudou: 'Codigo quando mudar', item: 'Codigo ao tocar num item', tela: 'Codigo ao abrir a tela' }[evento];
    return el('button', { classe: 'botao vidro', estilo: 'margin:6px;width:calc(100% - 12px)', texto: rot + ' (js/app.js)', aoclick: function () {
      var alvo = evento === 'tela' ? (x.getAttribute('nome') || '') : FLOW.idDe(x);
      if (!alvo) {
        if (evento === 'tela') { U.aviso('De um nome para a tela'); return; }
        FLOW.definirId(x, novoId(FLOW.novoId(x.tagName))); mudou(); alvo = FLOW.idDe(x);
      }
      var chave = evento + ':' + alvo;
      var js = S.ler('js/app.js') || '';
      var linhas = js.split('\n'), achou = 0;
      linhas.forEach(function (l, i) { if (!achou && (l.indexOf("'" + chave + "'") >= 0 || l.indexOf('"' + chave + '"') >= 0)) achou = i + 1; });
      if (!achou) {
        var args = evento === 'item' ? 'i, item' : evento === 'mudou' ? 'valor' : '';
        var stub = "\nFlow.ao('" + chave + "', function (" + args + ") {\n  \n});\n";
        if (js && !/\n$/.test(js)) js += '\n';
        achou = js.split('\n').length + 2;
        js += stub;
        S.escrever('js/app.js', js);
      }
      salvarJa();
      S.codigo('js/app.js', achou);
    } });
  }

  function propsAndroid(c, x, g, s) {
    var t = Android.curto(x.tagName), esp = [];
    var med = function (rot, n) {
      var i = el('input', { type: 'text', value: g(n), list: 'medidasAnd' });
      i.addEventListener('change', function () { var v = i.value.trim(); if (/^\d+(\.\d+)?$/.test(v)) v += 'dp'; D.set(x, n, v); mudou(); });
      return el('div', { classe: 'campo' }, [el('label', { texto: rot }), i]);
    };
    esp.push(med('layout_width', 'layout_width'));
    esp.push(med('layout_height', 'layout_height'));
    if (/TextView|Button|EditText|CheckBox|Radio|Switch|Toggle/.test(t)) {
      esp.push(C.texto('text', g('text'), s('text')));
      if (/EditText/.test(t)) { esp.push(C.texto('hint', g('hint'), s('hint'))); esp.push(C.escolha('inputType', g('inputType'), ['', 'text', 'number', 'numberDecimal', 'textPassword', 'textEmailAddress', 'phone', 'textMultiLine'], s('inputType'))); }
      esp.push(med('textSize (ex.: 16sp)', 'textSize'));
      esp.push(C.cor('textColor', g('textColor'), s('textColor')));
      esp.push(C.escolha('textStyle', g('textStyle'), ['', 'bold', 'italic', 'bold|italic'], s('textStyle')));
    }
    if (/ImageView|ImageButton/.test(t)) {
      esp.push(C.texto('src', g('src'), s('src'), '@drawable/nome'));
      esp.push(C.escolha('scaleType', g('scaleType'), ['', 'centerCrop', 'centerInside', 'fitCenter', 'fitXY', 'center'], s('scaleType')));
    }
    if (t === 'LinearLayout' || t === 'RadioGroup') esp.push(C.escolha('orientation', g('orientation'), ['', 'vertical', 'horizontal'], s('orientation')));
    if (Android.ehConteiner(x) || /TextView|Button|EditText/.test(t)) esp.push(C.texto('gravity', g('gravity'), s('gravity'), 'center | center_vertical | end'));
    esp.push(C.texto('layout_gravity', g('layout_gravity'), s('layout_gravity'), 'center | end | bottom'));
    if (x.parentNode && x.parentNode.nodeType === 1 && Android.curto(x.parentNode.tagName) === 'LinearLayout') esp.push(C.numero('layout_weight', g('layout_weight'), s('layout_weight')));
    esp.push(med('padding', 'padding'));
    esp.push(med('layout_margin', 'layout_margin'));
    esp.push(C.cor('background', g('background'), s('background')));
    esp.push(C.escolha('visibility', g('visibility'), ['', 'visible', 'invisible', 'gone'], s('visibility')));
    if (/Button|View|Layout/.test(t)) esp.push(C.texto('onClick (metodo na Activity)', g('onClick'), s('onClick')));
    c.appendChild(U.secao(t, esp, { icone: ANDROID.icone(x), cor: 'var(--verde)' }));
  }

  // ===================================================================
  // Paleta e arrastar/soltar
  // ===================================================================
  function criar(p) {
    var x;
    if (D === ANDROID) {
      x = doc.createElement(p.tag);
      ANDROID.definirId(x, novoId(ANDROID.novoId(p.tag)));
      for (var k in p.at) ANDROID.set(x, k, p.at[k]);
    } else {
      x = doc.createElement(p.tag);
      if (p.tag !== 'Espaco' && p.tag !== 'Divisor') x.setAttribute('id', novoId(FLOW.novoId(p.tag)));
      for (var j in p.at) x.setAttribute(j, p.at[j]);
      (p.filhos || []).forEach(function (f) { var c = doc.createElement(f[0]); for (var q in f[1]) c.setAttribute(q, f[1][q]); x.appendChild(c); });
      if (p.tag === 'Html') x.appendChild(doc.createElement('b')).appendChild(doc.createTextNode('HTML'));
    }
    return x;
  }
  function paleta() {
    U.folha(D === ANDROID ? 'Views' : 'Componentes', function (c, fechar) {
      c.appendChild(el('div', { classe: 'mini', estilo: 'padding:0 8px 10px', texto: 'Toque para adicionar no selecionado, ou arraste para a tela.' }));
      var g = el('div', { classe: 'grade' });
      D.paleta.forEach(function (p) {
        var pc = el('div', { classe: 'peca' }, [el('span', { html: icone(p.ic) }), el('span', { texto: p.nome })]);
        var ini = null;
        pc.addEventListener('pointerdown', function (e) { ini = { x: e.clientX, y: e.clientY, id: e.pointerId }; });
        pc.addEventListener('pointermove', function (e) {
          if (!ini || e.pointerId !== ini.id || modo === 'codigo') return;
          if (Math.abs(e.clientY - ini.y) > 18 || Math.abs(e.clientX - ini.x) > 18) { ini = null; fechar(); iniciarArraste({ novo: p }, e); }
        });
        pc.addEventListener('click', function () { fechar(); inserirNoSelecionado(criar(p)); });
        g.appendChild(pc);
      });
      c.appendChild(g);
    });
  }
  function inserirNoSelecionado(x) {
    var raiz = doc.documentElement;
    if (!sel) raiz.appendChild(x);
    else if (D.conteiner(sel)) sel.appendChild(x);
    else if (sel.parentNode && sel.parentNode.nodeType === 1) sel.parentNode.insertBefore(x, sel.nextSibling);
    else raiz.appendChild(x);
    sel = x; mudou();
    U.aviso(D.nomeTipo(x) + ' adicionado');
  }

  var arraste = null;
  function iniciarArraste(o, e) {
    arraste = o;
    var f = document.getElementById('fantasma');
    f.innerHTML = icone(o.novo ? o.novo.ic : 'mover') + ' ' + (o.novo ? o.novo.nome : D.nomeTipo(o.mover));
    f.style.display = 'flex';
    moverArraste(e);
    S.vibrar(10);
  }
  function moverArraste(e) {
    var f = document.getElementById('fantasma');
    f.style.left = e.clientX + 'px'; f.style.top = e.clientY + 'px';
    arraste.destino = calcularDestino(e.clientX, e.clientY);
    mostrarDestino(arraste.destino);
  }
  function terminarArraste() {
    var d = arraste && arraste.destino, o = arraste;
    document.getElementById('fantasma').style.display = 'none';
    mostrarDestino(null);
    arraste = null;
    if (!d) return;
    var x = o.novo ? criar(o.novo) : o.mover;
    if (!o.novo && (x === d.pai || x.contains(d.pai))) { U.aviso('Nao da para colocar dentro dele mesmo'); return; }
    var ref = d.antes || null;
    if (ref === x) return;
    d.pai.insertBefore(x, ref);
    sel = x; mudou();
  }
  function filhosRenderizados(x) {
    return Xml.filhos(x).map(function (f) { return mapaDom.get(f); }).filter(Boolean);
  }
  function calcularDestino(px, py) {
    var alvo = document.elementFromPoint(px, py);
    if (!alvo || !alvo.closest('#rolagem')) return null;
    var d = alvo.closest('[data-k]');
    var x = d ? chaves[Number(d.getAttribute('data-k'))] : doc.documentElement;
    if (!x) return null;
    while (x && x.parentNode && x.parentNode.nodeType === 1 && (x.tagName === 'Item' || (D === FLOW && x.tagName === 'Abas'))) x = x.parentNode;
    d = mapaDom.get(x);
    if (!d) return null;
    var r = d.getBoundingClientRect();
    if (D.conteiner(x)) {
      var borda = 10 * escala;
      var temPai = x.parentNode && x.parentNode.nodeType === 1;
      if (!temPai || !(py - r.top < borda || r.bottom - py < borda)) {
        var hor = D.horizontal(x), kids = Xml.filhos(x), doms = kids.map(function (k) { return mapaDom.get(k); });
        var idx = kids.length;
        for (var i = 0; i < kids.length; i++) {
          if (!doms[i]) continue;
          var kr = doms[i].getBoundingClientRect();
          if (hor ? px < kr.left + kr.width / 2 : py < kr.top + kr.height / 2) { idx = i; break; }
        }
        return { pai: x, antes: kids[idx] || null, dom: d, hor: hor, idx: idx, kids: doms };
      }
    }
    var pai = x.parentNode;
    if (!pai || pai.nodeType !== 1) return { pai: x, antes: null, dom: d, hor: false, idx: 0, kids: [] };
    var horP = D.horizontal(pai);
    var depois = horP ? px > r.left + r.width / 2 : py > r.top + r.height / 2;
    var irm = Xml.filhos(pai), j = irm.indexOf(x) + (depois ? 1 : 0);
    return { pai: pai, antes: irm[j] || null, dom: mapaDom.get(pai), hor: horP, idx: j, kids: irm.map(function (k) { return mapaDom.get(k); }) };
  }
  function mostrarDestino(d) {
    var a = document.getElementById('alvo'), cx = document.getElementById('alvoCaixa');
    if (!d || !d.dom) { a.style.display = 'none'; cx.style.display = 'none'; return; }
    var m = document.getElementById('moldura').getBoundingClientRect(), r = d.dom.getBoundingClientRect();
    cx.style.display = 'block';
    cx.style.left = (r.left - m.left) / escala + 'px'; cx.style.top = (r.top - m.top) / escala + 'px';
    cx.style.width = r.width / escala + 'px'; cx.style.height = r.height / escala + 'px';
    var kids = d.kids.filter(Boolean), pos;
    var k = d.kids[d.idx];
    if (!kids.length) pos = d.hor ? { x: r.left + 6, y: r.top + 4, w: 4, h: r.height - 8 } : { x: r.left + 6, y: r.top + r.height / 2, w: r.width - 12, h: 4 };
    else if (k) { var kr = k.getBoundingClientRect(); pos = d.hor ? { x: kr.left - 3, y: kr.top, w: 4, h: kr.height } : { x: kr.left, y: kr.top - 3, w: kr.width, h: 4 }; }
    else { var u = kids[kids.length - 1].getBoundingClientRect(); pos = d.hor ? { x: u.right, y: u.top, w: 4, h: u.height } : { x: u.left, y: u.bottom + 1, w: u.width, h: 4 }; }
    a.style.display = 'block';
    a.style.left = (pos.x - m.left) / escala + 'px'; a.style.top = (pos.y - m.top) / escala + 'px';
    a.style.width = pos.w / escala + 'px'; a.style.height = pos.h / escala + 'px';
  }

  function ligarTela() {
    var r = document.getElementById('rolagem');
    var press = null, timer = null;
    r.addEventListener('pointerdown', function (e) {
      var d = e.target.closest('[data-k]');
      if (!d) return;
      press = { x: e.clientX, y: e.clientY, el: chaves[Number(d.getAttribute('data-k'))], pid: e.pointerId };
      clearTimeout(timer);
      timer = setTimeout(function () {
        if (!press || !press.el || press.el === doc.documentElement) return;
        var x = press.el;
        while (x.tagName === 'Item' && x.parentNode) x = x.parentNode;
        selecionar(x);
        iniciarArraste({ mover: x }, { clientX: press.x, clientY: press.y });
        press = null;
      }, 420);
    });
    r.addEventListener('pointermove', function (e) {
      if (press && (Math.abs(e.clientX - press.x) > 10 || Math.abs(e.clientY - press.y) > 10)) { clearTimeout(timer); press = null; }
    });
    r.addEventListener('pointerup', function () {
      clearTimeout(timer);
      if (!press) return;
      var x = press.el; press = null;
      if (!x) return;
      if (x === sel && modo === 'design') gaveta('gProps', true);
      selecionar(x);
    });
    r.addEventListener('click', function (e) { e.preventDefault(); }, true);
    r.addEventListener('scroll', marcarSel);
    document.addEventListener('pointermove', function (e) { if (arraste) { e.preventDefault(); moverArraste(e); } }, { passive: false });
    document.addEventListener('pointerup', function () { if (arraste) terminarArraste(); });
    document.addEventListener('pointercancel', function () { if (arraste) { arraste = null; document.getElementById('fantasma').style.display = 'none'; mostrarDestino(null); } });
  }

  // ===================================================================
  // Ganchos e inicio
  // ===================================================================
  Editor.voltar = function () { if (Editor._voltarBase()) { ajustarGavetas(); return true; } salvarJa(); return false; };
  Editor.salvarJa = function () { salvarJa(); };
  Editor.aoVoltarAoEditor = function () {
    if (D === ANDROID) recursos = new Android.Recursos(arquivo);
    var t = S.ler(arquivo);
    if (t != null && t !== texto) definirTexto(t, true); else renderizar();
  };
  Editor._estado = function () { return { arquivo: arquivo, texto: texto, sel: sel, modo: modo }; };
  Editor._api = { selecionar: selecionar, definirModo: definirModo, inserirNoSelecionado: inserirNoSelecionado, criar: criar, paleta: function () { return D.paleta; }, elementos: todosElementos };

  ec = new EditorCodigo(document.getElementById('codigoArea'), {
    linguagem: 'xml',
    espera: 500,
    aoMudar: function (t) {
      if (t === texto) return;
      if (definirTexto(t, false)) { salvarJa(); hist.marcar(); marcarCodigo(false); }
      else { texto = t; salvarJa(); }
    }
  });
  ec.ta.addEventListener('click', selecionarPeloCursor);
  ec.ta.addEventListener('keyup', function (e) { if (/Arrow|Page|Home|End/.test(e.key)) selecionarPeloCursor(); });

  abrir(escolherArquivoInicial());
  definirModo(modo);
  window.addEventListener('resize', function () { ajustarEscala(); marcarSel(); });
  ligarTela();
})();
