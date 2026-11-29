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
    '.ec{position:relative;display:flex;overflow:hidden;background:rgba(6,4,20,.55);border:1px solid var(--borda);border-radius:18px;font:13px/20px "Roboto Mono","DejaVu Sans Mono",monospace}',
    '.ec .gut{flex:none;width:44px;text-align:right;color:#5E5888;background:rgba(255,255,255,.04);overflow:hidden;user-select:none;position:relative}',
    '.ec .gut .gi{position:absolute;left:0;right:6px;top:0;padding:10px 0;white-space:pre}',
    '.ec .gut b{color:#B9B2FF;font-weight:400}',
    '.ec .cx{position:relative;flex:1;min-width:0;overflow:hidden}',
    '.ec pre,.ec textarea{position:absolute;left:0;top:0;margin:0;padding:10px 12px 200px;width:100%;height:100%;font:inherit;white-space:pre;tab-size:2;border:0;box-sizing:border-box;overflow:auto}',
    '.ec pre{pointer-events:none;color:#E6E3FF;overflow:visible;height:auto;min-height:100%;width:auto;min-width:100%;right:auto}',
    '.ec textarea{background:transparent;color:transparent;caret-color:#fff;outline:none;resize:none;-webkit-user-select:text;user-select:text}',
    '.ec textarea::selection{background:rgba(139,124,255,.45);color:transparent}',
    '.ec .faixa{position:absolute;left:0;right:0;background:rgba(139,124,255,.16);border-left:3px solid var(--roxo);pointer-events:none;display:none}',
    '.ec .erro{position:absolute;left:0;right:0;background:rgba(255,92,122,.18);border-left:3px solid var(--vermelho);pointer-events:none;display:none}',
    '.ht{color:#FF5370}.ha{color:#FFCB6B}.hs{color:#C3E88D}.hc{color:#676E95;font-style:italic}.hk{color:#C792EA}.hn{color:#F78C6C}.hf{color:#82AAFF}',
    '.ec i{font-style:normal}',
    '.simbolos{display:flex;gap:5px;overflow-x:auto;padding:6px}',
    '.simbolos button{flex:none;min-width:40px;height:38px;border-radius:12px;border:1px solid var(--borda);background:var(--vidro);font:15px monospace}',
    '.simbolos button:active{background:var(--vidro2)}'
  ].join('\n');
  document.head.appendChild(css);

  /** EditorCodigo(alvo, {linguagem, aoMudar(texto)}) */
  function EditorCodigo(alvo, op) {
    op = op || {};
    var self = this;
    this.ling = op.linguagem || 'xml';
    var box = el('div', { classe: 'ec' });
    var gut = el('div', { classe: 'gut' }), gi = el('div', { classe: 'gi' });
    gut.appendChild(gi);
    var cx = el('div', { classe: 'cx' });
    var faixa = el('div', { classe: 'faixa' }), erro = el('div', { classe: 'erro' });
    var pre = el('pre'), ta = el('textarea', { spellcheck: 'false', autocapitalize: 'off', autocomplete: 'off', autocorrect: 'off', wrap: 'off' });
    cx.appendChild(faixa); cx.appendChild(erro); cx.appendChild(pre); cx.appendChild(ta);
    box.appendChild(gut); box.appendChild(cx);
    alvo.appendChild(box);
    this.box = box; this.ta = ta;
    var nLinhas = 0;
    function pintar() {
      pre.innerHTML = realcar(ta.value, self.ling) + '\n';
      var n = ta.value.split('\n').length;
      if (n !== nLinhas) {
        nLinhas = n;
        var s = ''; for (var i = 1; i <= n; i++) s += i + '\n';
        gi.textContent = s;
      }
      rolar();
    }
    function rolar() {
      pre.style.transform = 'translate(' + (-ta.scrollLeft) + 'px,' + (-ta.scrollTop) + 'px)';
      gi.style.transform = 'translateY(' + (-ta.scrollTop) + 'px)';
      faixa.style.transform = erro.style.transform = 'translateY(' + (-ta.scrollTop) + 'px)';
    }
    var aviso = U.depois(function () { if (op.aoMudar) op.aoMudar(ta.value); }, op.espera || 450);
    var pintarDepois = U.depois(pintar, 60);
    ta.addEventListener('input', function () { pintarDepois(); aviso(); });
    ta.addEventListener('scroll', rolar);
    ta.addEventListener('keydown', function (e) {
      if (e.key === 'Tab') { e.preventDefault(); self.inserir('  '); }
    });
    ta.addEventListener('beforeinput', function (e) {
      if (e.inputType === 'insertLineBreak' || (e.inputType === 'insertText' && e.data === '\n')) {
        e.preventDefault();
        var v = ta.value, p = ta.selectionStart, ini = v.lastIndexOf('\n', p - 1) + 1;
        var ind = (v.slice(ini, p).match(/^[ \t]*/) || [''])[0];
        var ant = v.slice(0, p).trimEnd().slice(-1);
        if (ant === '{' || ant === '[' || (ant === '>' && !/\/>\s*$|<\/[^>]*>\s*$/.test(v.slice(ini, p)) && !/^\s*<\?/.test(v.slice(ini, p)))) ind += '  ';
        self.inserir('\n' + ind);
      }
    });
    this.definir = function (t, manterRolagem) {
      var st = ta.scrollTop, sl = ta.scrollLeft;
      ta.value = t;
      pintar();
      if (manterRolagem) { ta.scrollTop = st; ta.scrollLeft = sl; rolar(); }
    };
    this.texto = function () { return ta.value; };
    this.sincronizar = function () { rolar(); };
    this.inserir = function (s) {
      var a = ta.selectionStart, b = ta.selectionEnd;
      ta.setRangeText(s, a, b, 'end');
      ta.focus();
      pintarDepois(); aviso();
    };
    this.marcar = function (ini, fim, rolarAte) {
      if (!ini) { faixa.style.display = 'none'; return; }
      faixa.style.display = 'block';
      faixa.style.top = (10 + (ini - 1) * 20) + 'px';
      faixa.style.height = ((fim - ini + 1) * 20) + 'px';
      if (rolarAte) {
        var y = (ini - 1) * 20, h = ta.clientHeight;
        if (y < ta.scrollTop || y > ta.scrollTop + h - 60) { ta.scrollTop = Math.max(0, y - 60); rolar(); }
      }
    };
    this.erro = function (linha) {
      if (!linha) { erro.style.display = 'none'; return; }
      erro.style.display = 'block'; erro.style.top = (10 + (linha - 1) * 20) + 'px'; erro.style.height = '20px';
    };
    this.irLinha = function (n) {
      var v = ta.value, p = 0;
      for (var i = 1; i < n && p >= 0; i++) p = v.indexOf('\n', p) + 1;
      ta.focus(); ta.setSelectionRange(p, p);
      ta.scrollTop = Math.max(0, (n - 4) * 20); rolar();
    };
    this.focado = function () { return document.activeElement === ta; };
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
