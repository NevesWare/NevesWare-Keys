/* Editor de codigo leve (para o modo Codigo/Dividir dos editores visuais) + utilidades de XML. */
(function (G) {
  'use strict';
  var el = U.el;

  // ===================================================================
  // XML: ler e escrever bonito (preserva comentarios), com mapa de linhas
  // ===================================================================
  var Xml = {
    ler: function (texto) {
      var d = new DOMParser().parseFromString(texto, 'application/xml');
      var e = d.getElementsByTagName('parsererror')[0];
      if (e) {
        var msg = (e.textContent || 'XML invalido').replace(/This page contains the following errors:|Below is a rendering of the page up to the first error\.?/g, '').replace(/\s+/g, ' ').trim();
        var m = msg.match(/line (\d+)/i) || msg.match(/linha (\d+)/i);
        var err = new Error(msg.slice(0, 160));
        err.linha = m ? Number(m[1]) : 0;
        throw err;
      }
      return d;
    },
    esc: function (s) { return String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;'); },
    escTexto: function (s) { return String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;'); },
    filhos: function (x) { var r = []; for (var i = 0; i < x.childNodes.length; i++) if (x.childNodes[i].nodeType === 1) r.push(x.childNodes[i]); return r; },
    /** Devolve {texto, linhas: Map(elemento -> [inicio, fim])}. opcoes.quebrarAtributos: um atributo por linha (Android) */
    escrever: function (doc, opcoes) {
      opcoes = opcoes || {};
      var L = [], mapa = new Map();
      if (opcoes.declaracao !== false) L.push('<?xml version="1.0" encoding="utf-8"?>');
      function attrs(x) {
        var a = [];
        for (var i = 0; i < x.attributes.length; i++) a.push(x.attributes[i]);
        // xmlns primeiro, depois id
        a.sort(function (p, q) { return peso(p.name) - peso(q.name); });
        return a.map(function (t) { return t.name + '="' + Xml.esc(t.value) + '"'; });
        function peso(n) { return /^xmlns/.test(n) ? 0 : /(^|:)id$/.test(n) ? 1 : 2; }
      }
      function rec(n, ind) {
        if (n.nodeType === 8) { L.push(ind + '<!--' + n.nodeValue + '-->'); return; }
        if (n.nodeType === 3 || n.nodeType === 4) return;
        if (n.nodeType !== 1) return;
        var ini = L.length + 1;
        var at = attrs(n);
        var kids = [], txt = '';
        for (var i = 0; i < n.childNodes.length; i++) {
          var c = n.childNodes[i];
          if (c.nodeType === 1 || c.nodeType === 8) kids.push(c);
          else if ((c.nodeType === 3 || c.nodeType === 4) && c.nodeValue.trim()) txt += c.nodeValue;
        }
        var abre;
        var linhaUnica = ind + '<' + n.tagName + (at.length ? ' ' + at.join(' ') : '');
        var quebrar = at.length > 1 && (opcoes.quebrarAtributos || linhaUnica.length > 110);
        if (quebrar) abre = [ind + '<' + n.tagName].concat(at.map(function (a) { return ind + '    ' + a; }));
        else abre = [linhaUnica];
        var ultima = abre.length - 1;
        if (!kids.length && !txt.trim()) {
          abre[ultima] += quebrar ? ' />' : '/>';
          L.push.apply(L, abre);
        } else if (!kids.length) {
          abre[ultima] += '>' + Xml.escTexto(txt.trim()) + '</' + n.tagName + '>';
          L.push.apply(L, abre);
        } else if (n.tagName === 'Html') {
          abre[ultima] += '>';
          L.push.apply(L, abre);
          var inner = '';
          for (var k = 0; k < n.childNodes.length; k++) inner += new XMLSerializer().serializeToString(n.childNodes[k]);
          inner.trim().split('\n').forEach(function (l) { L.push(ind + '  ' + l.trim()); });
          L.push(ind + '</' + n.tagName + '>');
        } else {
          abre[ultima] += '>';
          L.push.apply(L, abre);
          kids.forEach(function (c, j) {
            if (opcoes.quebrarAtributos && j > 0 && c.nodeType === 1 && kids[j - 1].nodeType === 1) L.push('');
            rec(c, ind + (opcoes.quebrarAtributos ? '    ' : '  '));
          });
          L.push(ind + '</' + n.tagName + '>');
        }
        mapa.set(n, [ini, L.length]);
      }
      for (var i = 0; i < doc.childNodes.length; i++) rec(doc.childNodes[i], '');
      return { texto: L.join('\n') + '\n', linhas: mapa };
    }
  };
  G.Xml = Xml;

  // ===================================================================
  // Realce de sintaxe
  // ===================================================================
  function esc(s) { return s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;'); }
  var REGRAS = {
    xml: [
      [/<!--[\s\S]*?(-->|$)/y, 'c'], [/<\?[\s\S]*?(\?>|$)/y, 'c'],
      [/<\/?[\w:.-]+/y, 't'], [/\/?>/y, 't'], [/[\w:.-]+(?==)/y, 'a'], [/"[^"]*"?|'[^']*'?/y, 's']
    ],
    json: [[/"(?:[^"\\\n]|\\.)*"(?=\s*:)/y, 'a'], [/"(?:[^"\\\n]|\\.)*"?/y, 's'], [/\b(true|false|null)\b/y, 'k'], [/-?\d+(\.\d+)?([eE][-+]?\d+)?/y, 'n']],
    js: [[/\/\/[^\n]*/y, 'c'], [/\/\*[\s\S]*?(\*\/|$)/y, 'c'], [/"(?:[^"\\\n]|\\.)*"?|'(?:[^'\\\n]|\\.)*'?|`(?:[^`\\]|\\.)*`?/y, 's'],
      [/\b(var|let|const|function|return|if|else|for|while|new|this|true|false|null|undefined|typeof|switch|case|break|continue|try|catch|throw|class)\b/y, 'k'],
      [/\b\d+(\.\d+)?\b/y, 'n'], [/\b[A-Za-z_$][\w$]*(?=\()/y, 'f']]
  };
  function realcar(texto, ling) {
    var regras = REGRAS[ling];
    if (!regras || texto.length > 200000) return esc(texto);
    var out = '', i = 0, buf = '';
    while (i < texto.length) {
      var achou = false;
      for (var r = 0; r < regras.length; r++) {
        var re = regras[r][0];
        re.lastIndex = i;
        var m = re.exec(texto);
        if (m && m.index === i && m[0].length) {
          if (buf) { out += esc(buf); buf = ''; }
          out += '<i class="h' + regras[r][1] + '">' + esc(m[0]) + '</i>';
          i += m[0].length; achou = true; break;
        }
      }
      if (!achou) { buf += texto[i]; i++; }
    }
    if (buf) out += esc(buf);
    return out;
  }

  var css = document.createElement('style');
  css.textContent = [
    '.ecw{display:flex;flex-direction:column;flex:1;min-height:0;gap:6px}',
    '.ecb{display:flex;gap:6px;overflow-x:auto;flex:none;padding:1px}',
    '.ecb::-webkit-scrollbar{display:none}',
    '.ecb button{flex:none;display:inline-flex;align-items:center;gap:6px;height:36px;padding:0 12px;border-radius:14px;border:1px solid var(--borda);background:var(--vidro);font:500 12.5px sans-serif;color:var(--texto);white-space:nowrap}',
    '.ecb button svg{width:16px;height:16px}',
    '.ecb button:active{background:var(--vidro2)}',
    '.ecb button.on{background:rgba(255,255,255,.22);border-color:rgba(255,255,255,.5)}',
    '.ec{position:relative;display:flex;flex:1;min-height:0;overflow:hidden;background:#0c0c11;border:1px solid rgba(255,255,255,.12);border-radius:18px;font-family:"Roboto Mono","DejaVu Sans Mono",monospace;color:#E6E3FF}',
    '.ec .gut{flex:none;width:46px;text-align:right;color:#5E5E6E;background:rgba(255,255,255,.035);overflow:hidden;user-select:none;position:relative}',
    '.ec .gut .gi{position:absolute;left:0;right:7px;top:0;padding:10px 0;white-space:pre}',
    '.ec .cx{position:relative;flex:1;min-width:0;overflow:hidden}',
    '.ec pre,.ec textarea{position:absolute;left:0;top:0;margin:0;padding:10px 12px 220px;font:inherit;line-height:inherit;tab-size:2;border:0;box-sizing:border-box}',
    '.ec pre{pointer-events:none;color:#E6E3FF;overflow:visible;height:auto;min-height:100%;white-space:pre;min-width:100%}',
    '.ec textarea{width:100%;height:100%;overflow:auto;white-space:pre;background:transparent;color:transparent;caret-color:#fff;outline:none;resize:none;-webkit-user-select:text;user-select:text}',
    '.ec.quebra pre,.ec.quebra textarea{white-space:pre-wrap;word-break:break-all;overflow-wrap:anywhere}',
    '.ec.quebra pre{width:100%}',
    '.ec textarea::selection{background:rgba(160,160,255,.45);color:transparent}',
    '.ec .faixa{position:absolute;left:0;right:0;background:rgba(255,255,255,.08);border-left:3px solid #fff;pointer-events:none;display:none}',
    '.ec .erro{position:absolute;left:0;right:0;background:rgba(255,92,122,.18);border-left:3px solid #ff5c7a;pointer-events:none;display:none}',
    '.ht{color:#FF6B85}.ha{color:#FFCB6B}.hs{color:#C3E88D}.hc{color:#6A6F8E;font-style:italic}.hk{color:#C792EA}.hn{color:#F78C6C}.hf{color:#82AAFF}',
    '.ec i{font-style:normal}',
    '.simbolos{display:flex;gap:5px;overflow-x:auto;padding:6px}',
    '.simbolos::-webkit-scrollbar{display:none}',
    '.simbolos button{flex:none;min-width:40px;height:38px;padding:0 10px;border-radius:12px;border:1px solid var(--borda);background:var(--vidro);font:15px monospace;color:var(--texto)}',
    '.simbolos button:active{background:var(--vidro2)}'
  ].join('\n');
  document.head.appendChild(css);

  function guardar(k, v) { try { localStorage.setItem(k, v); } catch (e) { } }
  function lerGuardado(k, p) { try { var v = localStorage.getItem(k); return v == null ? p : v; } catch (e) { return p; } }

  /** EditorCodigo(alvo, {linguagem, aoMudar(texto), espera}) com barra de acoes. */
  function EditorCodigo(alvo, op) {
    op = op || {};
    var self = this;
    this.ling = op.linguagem || 'xml';
    var wrap = el('div', { classe: 'ecw' });
    var barra = el('div', { classe: 'ecb' });
    var box = el('div', { classe: 'ec' });
    var gut = el('div', { classe: 'gut' }), gi = el('div', { classe: 'gi' });
    gut.appendChild(gi);
    var cx = el('div', { classe: 'cx' });
    var faixa = el('div', { classe: 'faixa' }), erro = el('div', { classe: 'erro' });
    var pre = el('pre'), ta = el('textarea', { spellcheck: 'false', autocapitalize: 'off', autocomplete: 'off', autocorrect: 'off', wrap: 'off' });
    cx.appendChild(faixa); cx.appendChild(erro); cx.appendChild(pre); cx.appendChild(ta);
    box.appendChild(gut); box.appendChild(cx);
    wrap.appendChild(barra); wrap.appendChild(box);
    alvo.appendChild(wrap);
    this.box = box; this.ta = ta; this.barra = barra;

    var fs = Number(lerGuardado('ec.fonte', 13)) || 13, lh = 20;
    var quebra = lerGuardado('ec.quebra', '0') === '1';
    var larguraChar = 8, linhasVisuais = [1];
    function aplicarFonte() {
      lh = Math.round(fs * 1.55);
      box.style.fontSize = fs + 'px';
      box.style.lineHeight = lh + 'px';
      box.classList.toggle('quebra', quebra);
      ta.setAttribute('wrap', quebra ? 'soft' : 'off');
      var c = document.createElement('canvas').getContext('2d');
      c.font = fs + 'px "Roboto Mono","DejaVu Sans Mono",monospace';
      larguraChar = c.measureText('MMMMMMMMMM').width / 10 || fs * 0.6;
      nLinhas = -1;
      pintar();
    }
    var nLinhas = 0, ultimaLarg = 0;
    function numeros() {
      var linhas = ta.value.split('\n'), n = linhas.length;
      var larg = ta.clientWidth - 24;
      if (!quebra && n === nLinhas) return;
      if (quebra && n === nLinhas && larg === ultimaLarg && !numeros.mudou) return;
      nLinhas = n; ultimaLarg = larg;
      var s = '', cols = Math.max(8, Math.floor(larg / larguraChar));
      linhasVisuais = [];
      for (var i = 0; i < n; i++) {
        var rows = quebra ? Math.max(1, Math.ceil(linhas[i].length / cols)) : 1;
        linhasVisuais.push(rows);
        s += (i + 1) + '\n';
        for (var k = 1; k < rows; k++) s += '\n';
      }
      gi.textContent = s;
    }
    /** Posicao vertical (px) da linha n (1 = primeira), contando as linhas quebradas. */
    function yDaLinha(n) {
      var y = 0;
      for (var i = 0; i < n - 1 && i < linhasVisuais.length; i++) y += linhasVisuais[i] || 1;
      return 10 + y * lh;
    }
    function pintar() {
      pre.innerHTML = realcar(ta.value, self.ling) + '\n';
      numeros.mudou = true;
      numeros();
      numeros.mudou = false;
      rolar();
    }
    function rolar() {
      pre.style.transform = 'translate(' + (-ta.scrollLeft) + 'px,' + (-ta.scrollTop) + 'px)';
      gi.style.transform = 'translateY(' + (-ta.scrollTop) + 'px)';
      faixa.style.transform = erro.style.transform = 'translateY(' + (-ta.scrollTop) + 'px)';
    }
    function mudou() { pintarDepois(); aviso(); }
    var aviso = U.depois(function () { if (op.aoMudar) op.aoMudar(ta.value); }, op.espera || 450);
    var pintarDepois = U.depois(pintar, 60);
    ta.addEventListener('input', mudou);
    ta.addEventListener('scroll', rolar);
    window.addEventListener('resize', function () { nLinhas = -1; pintar(); });
    ta.addEventListener('keydown', function (e) {
      if (e.key === 'Tab') { e.preventDefault(); self.inserir('  '); }
    });
    ta.addEventListener('beforeinput', function (e) {
      if (e.inputType === 'insertLineBreak' || (e.inputType === 'insertText' && e.data === '\n')) {
        e.preventDefault();
        var v = ta.value, p = ta.selectionStart, ini = v.lastIndexOf('\n', p - 1) + 1;
        var ind = (v.slice(ini, p).match(/^[ \t]*/) || [''])[0];
        var ant = v.slice(0, p).replace(/\s+$/, '').slice(-1);
        if (ant === '{' || ant === '[' || (ant === '>' && !/\/>\s*$|<\/[^>]*>\s*$/.test(v.slice(ini, p)) && !/^\s*<\?|^\s*<!--/.test(v.slice(ini, p)))) ind += '  ';
        self.inserir('\n' + ind);
      }
    });

    // ---------- barra de acoes ----------
    function botao(ic, t, f, classe) {
      var b = el('button', { classe: classe || '', html: U.icone(ic) + '<span>' + t + '</span>', aopointerdown: function (e) { e.preventDefault(); }, aoclick: f });
      barra.appendChild(b);
      return b;
    }
    function copiarTexto(t) {
      if (S.nativo && window.Studio && Studio.copiar) Studio.copiar(t);
      else if (navigator.clipboard) navigator.clipboard.writeText(t);
    }
    function lerCopiado(ok) {
      if (S.nativo && window.Studio && Studio.colar) { ok(Studio.colar()); return; }
      if (navigator.clipboard && navigator.clipboard.readText) navigator.clipboard.readText().then(ok, function () { ok(null); });
      else ok(null);
    }
    botao('copiar', 'Copiar tudo', function () {
      copiarTexto(ta.value);
      U.aviso('Codigo copiado (' + ta.value.split('\n').length + ' linhas). Cole no Claude.');
    });
    botao('colar', 'Colar', function () {
      lerCopiado(function (t) {
        if (!t) { U.aviso('Nada copiado'); return; }
        self.inserir(t);
      });
    });
    botao('recarregar', 'Substituir tudo', function () {
      lerCopiado(function (t) {
        if (!t) { U.aviso('Copie o codigo novo primeiro (ex.: do Claude)'); return; }
        U.confirmar('Substituir o codigo inteiro?', 'Troca tudo pelo que esta copiado (' + t.split('\n').length + ' linhas). Da para desfazer.', 'Substituir', function () {
          ta.focus(); ta.select();
          if (!document.execCommand('insertText', false, t)) ta.value = t;
          mudou();
          U.aviso('Codigo substituido');
        });
      });
    });
    botao('lixeira', 'Apagar tudo', function () {
      U.confirmar('Apagar todo o codigo?', 'Da para desfazer com o botao de voltar.', 'Apagar', function () {
        ta.focus(); ta.select();
        if (!document.execCommand('delete')) ta.value = '';
        mudou();
      });
    });
    botao('selecionar', 'Selecionar tudo', function () { ta.focus(); ta.select(); });
    if (this.ling === 'xml' || this.ling === 'json') botao('camadas', 'Formatar', function () {
      try {
        var novo = self.ling === 'json' ? JSON.stringify(JSON.parse(ta.value), null, 1) + '\n'
          : Xml.escrever(Xml.ler(ta.value), { quebrarAtributos: /xmlns:android/.test(ta.value) }).texto;
        ta.focus(); ta.select();
        if (!document.execCommand('insertText', false, novo)) ta.value = novo;
        mudou();
        U.aviso('Codigo formatado');
      } catch (e) { U.aviso('Nao da para formatar: ' + e.message); }
    });
    var ultimaBusca = '';
    botao('buscar', 'Buscar', function () {
      U.pedir('Buscar', ultimaBusca, function (q) {
        q = String(q); if (!q) return;
        ultimaBusca = q;
        var v = ta.value, i = v.indexOf(q, ta.selectionEnd);
        if (i < 0) i = v.indexOf(q);
        if (i < 0) { U.aviso('Nao encontrado'); return; }
        ta.focus(); ta.setSelectionRange(i, i + q.length);
        var linha = v.slice(0, i).split('\n').length;
        ta.scrollTop = Math.max(0, yDaLinha(linha) - 80); rolar();
      });
    });
    var bq = botao('quebra', 'Quebrar linha', function () {
      quebra = !quebra; guardar('ec.quebra', quebra ? '1' : '0'); bq.classList.toggle('on', quebra); aplicarFonte();
    }, quebra ? 'on' : '');
    botao('fonte', 'A-', function () { fs = Math.max(9, fs - 1); guardar('ec.fonte', fs); aplicarFonte(); });
    botao('fonte', 'A+', function () { fs = Math.min(24, fs + 1); guardar('ec.fonte', fs); aplicarFonte(); });

    // ---------- API ----------
    this.definir = function (t, manterRolagem) {
      var st = ta.scrollTop, sl = ta.scrollLeft;
      ta.value = t;
      pintar();
      if (manterRolagem) { ta.scrollTop = st; ta.scrollLeft = sl; rolar(); }
    };
    this.texto = function () { return ta.value; };
    this.sincronizar = function () { nLinhas = -1; pintar(); };
    this.inserir = function (s) {
      ta.focus();
      if (!document.execCommand('insertText', false, s)) {
        var a = ta.selectionStart, b = ta.selectionEnd;
        ta.setRangeText(s, a, b, 'end');
      }
      mudou();
    };
    this.marcar = function (ini, fim, rolarAte) {
      if (!ini) { faixa.style.display = 'none'; return; }
      var y0 = yDaLinha(ini), y1 = yDaLinha(fim + 1);
      faixa.style.display = 'block';
      faixa.style.top = y0 + 'px';
      faixa.style.height = (y1 - y0) + 'px';
      if (rolarAte) {
        var h = ta.clientHeight;
        if (y0 < ta.scrollTop || y0 > ta.scrollTop + h - 60) { ta.scrollTop = Math.max(0, y0 - 60); rolar(); }
      }
    };
    this.erro = function (linha) {
      if (!linha) { erro.style.display = 'none'; return; }
      erro.style.display = 'block'; erro.style.top = yDaLinha(linha) + 'px'; erro.style.height = lh + 'px';
    };
    this.irLinha = function (n) {
      var v = ta.value, p = 0;
      for (var i = 1; i < n && p >= 0; i++) p = v.indexOf('\n', p) + 1;
      ta.focus(); ta.setSelectionRange(p, p);
      ta.scrollTop = Math.max(0, yDaLinha(n) - 80); rolar();
    };
    this.focado = function () { return document.activeElement === ta; };
    aplicarFonte();
  }
  /** Barra de simbolos para o teclado do celular. */
  EditorCodigo.prototype.barraSimbolos = function (alvo, lista) {
    var self = this;
    var b = el('div', { classe: 'simbolos' });
    (lista || ['<', '/>', '>', '=', '"', '/', ':', '#', '{', '}', '(', ')', ';', '.', ',', '-', '_', '@', '!']).forEach(function (s) {
      b.appendChild(el('button', { texto: s, aopointerdown: function (e) { e.preventDefault(); }, aoclick: function () { self.inserir(s); } }));
    });
    alvo.appendChild(b);
    return b;
  };
  G.EditorCodigo = EditorCodigo;
})(this);
