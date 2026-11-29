/* Preview de layouts Android (res/layout/*.xml) em HTML — aproximado, para editar projetos do AIDE. */
(function (G) {
  'use strict';
  var NS = 'http://schemas.android.com/apk/res/android';

  function Recursos(arquivoLayout) {
    // .../res/layout/x.xml -> .../res/
    var i = arquivoLayout.lastIndexOf('/res/');
    this.res = i >= 0 ? arquivoLayout.slice(0, i + 5) : '';
    this.valores = { string: {}, color: {}, dimen: {} };
    this.imagens = {};
    this.carregar();
  }
  Recursos.prototype.carregar = function () {
    var self = this;
    if (!this.res) return;
    var pastas = S.listar(this.res.replace(/\/$/, '')) || [];
    pastas.forEach(function (p) {
      if (!p.pasta) return;
      if (p.nome === 'values' || /^values-v\d+$/.test(p.nome)) {
        (S.listar(self.res + p.nome) || []).forEach(function (f) {
          if (!/\.xml$/.test(f.nome)) return;
          var t = S.ler(self.res + p.nome + '/' + f.nome); if (!t) return;
          try {
            var d = new DOMParser().parseFromString(t, 'application/xml');
            ['string', 'color', 'dimen'].forEach(function (tipo) {
              var l = d.getElementsByTagName(tipo);
              for (var k = 0; k < l.length; k++) if (p.nome === 'values' || self.valores[tipo][l[k].getAttribute('name')] == null) self.valores[tipo][l[k].getAttribute('name')] = l[k].textContent;
            });
          } catch (e) { }
        });
      }
      if (/^(drawable|mipmap)/.test(p.nome)) {
        (S.listar(self.res + p.nome) || []).forEach(function (f) {
          var m = f.nome.match(/^(.+)\.(png|jpg|jpeg|webp|gif)$/i);
          if (m && !self.imagens[m[1]]) self.imagens[m[1]] = self.res + p.nome + '/' + f.nome;
        });
      }
    });
  };
  var CORES_ANDROID = { white: '#FFFFFF', black: '#000000', transparent: 'transparent', holo_blue_light: '#33B5E5', holo_red_light: '#FF4444', holo_green_light: '#99CC00', darker_gray: '#AAAAAA' };
  Recursos.prototype.valor = function (v, n) {
    n = n || 0;
    if (v == null) return null;
    var m = String(v).match(/^@(\+?)(\w+:)?(string|color|dimen)\/(\w+)$/);
    if (m) {
      if (m[2] === 'android:') return m[3] === 'color' ? (CORES_ANDROID[m[4]] || '#888') : v;
      var r = this.valores[m[3]][m[4]];
      if (r == null) return m[3] === 'string' ? '@' + m[3] + '/' + m[4] : null;
      return n < 5 && /^@/.test(r) ? this.valor(r, n + 1) : r;
    }
    if (/^\?/.test(v)) return null;
    return v;
  };
  Recursos.prototype.imagem = function (v) {
    var m = String(v || '').match(/^@(drawable|mipmap)\/(\w+)$/);
    return m && this.imagens[m[2]] ? S.url(this.imagens[m[2]]) : null;
  };

  function a(x, nome) {
    var v = x.getAttributeNS(NS, nome);
    if (v == null || v === '') v = x.getAttribute('android:' + nome);
    if (v == null || v === '') v = x.getAttribute('app:' + nome);
    return v === '' ? null : v;
  }
  function corAndroid(c) {
    if (!c) return null;
    var m = String(c).match(/^#([0-9a-f]{8})$/i);
    if (m) { var h = m[1]; return 'rgba(' + parseInt(h.slice(2, 4), 16) + ',' + parseInt(h.slice(4, 6), 16) + ',' + parseInt(h.slice(6, 8), 16) + ',' + (parseInt(h.slice(0, 2), 16) / 255).toFixed(2) + ')'; }
    m = String(c).match(/^#([0-9a-f]{4})$/i);
    if (m) { var k = m[1]; return 'rgba(' + parseInt(k[1] + k[1], 16) + ',' + parseInt(k[2] + k[2], 16) + ',' + parseInt(k[3] + k[3], 16) + ',' + (parseInt(k[0] + k[0], 16) / 255).toFixed(2) + ')'; }
    return c;
  }
  function curto(tag) { return tag.split('.').pop(); }

  var CONTEINERES = /Layout$|^(ScrollView|HorizontalScrollView|NestedScrollView|CardView|MaterialCardView|RadioGroup|TableRow|Toolbar|AppBarLayout|merge|ViewFlipper|ViewPager)$/;
  function ehConteiner(x) { return CONTEINERES.test(curto(x.tagName)); }
  function horizontal(x) {
    var t = curto(x.tagName);
    if (t === 'HorizontalScrollView' || t === 'TableRow') return true;
    if (t === 'LinearLayout' || t === 'RadioGroup') return (a(x, 'orientation') || (t === 'RadioGroup' ? 'vertical' : 'horizontal')) !== 'vertical';
    return false;
  }

  /** Renderiza o documento. chaves: lista onde o elemento XML de cada data-k e guardado. */
  function renderizar(doc, R, chaves) {
    var raiz = document.createElement('div');
    raiz.className = 'and-raiz';
    var r = doc.documentElement;
    if (r) raiz.appendChild(no(r, R, chaves, null));
    return raiz;
  }

  function dim(v, R) {
    v = R.valor(v);
    if (v == null) return null;
    if (v === 'match_parent' || v === 'fill_parent') return 'match';
    if (v === 'wrap_content') return 'wrap';
    var m = String(v).match(/^(-?[\d.]+)(dp|dip|sp|px|pt)?$/);
    return m ? Number(m[1]) : null;
  }

  function no(x, R, chaves, pai) {
    var t = curto(x.tagName);
    var e;
    var txt = R.valor(a(x, 'text'));
    var paiOrient = pai ? (horizontal(pai) ? 'h' : (curto(pai.tagName) === 'LinearLayout' || curto(pai.tagName) === 'RadioGroup' ? 'v' : 'f')) : 'f';
    switch (t) {
      case 'TextView': case 'MaterialTextView': case 'AppCompatTextView':
        e = div('and-text'); e.textContent = txt || ''; break;
      case 'Button': case 'MaterialButton': case 'AppCompatButton':
        e = div('and-btn'); e.textContent = txt || '';
        if (a(x, 'textAllCaps') !== 'false') e.style.textTransform = 'uppercase';
        break;
      case 'EditText': case 'TextInputEditText': case 'AppCompatEditText': case 'AutoCompleteTextView':
        e = div('and-edit'); e.textContent = txt || R.valor(a(x, 'hint')) || '';
        if (!txt) e.style.color = '#9e9e9e';
        break;
      case 'ImageView': case 'ImageButton': case 'AppCompatImageView': case 'ShapeableImageView': {
        e = div('and-img');
        var src = R.imagem(a(x, 'src') || a(x, 'srcCompat'));
        if (src) { var im = document.createElement('img'); im.src = src; im.style.cssText = 'width:100%;height:100%;object-fit:' + (a(x, 'scaleType') === 'centerCrop' ? 'cover' : 'contain'); e.appendChild(im); }
        else e.textContent = '🖼';
        break;
      }
      case 'CheckBox': case 'RadioButton': case 'Switch': case 'SwitchCompat': case 'SwitchMaterial': case 'ToggleButton': {
        e = div('and-check');
        var marca = div(t === 'RadioButton' ? 'and-radio' : /Switch/.test(t) ? 'and-switch' : 'and-box');
        if (a(x, 'checked') === 'true') marca.classList.add('on');
        e.appendChild(marca);
        var s = document.createElement('span'); s.textContent = txt || ''; e.appendChild(s);
        break;
      }
      case 'ProgressBar':
        e = div(/Horizontal/.test(x.getAttribute('style') || '') ? 'and-barra' : 'and-giro'); break;
      case 'SeekBar': e = div('and-barra'); e.classList.add('seek'); break;
      case 'Spinner': e = div('and-edit'); e.textContent = '▾ Spinner'; break;
      case 'View': e = div('and-view'); break;
      case 'Space': e = div('and-view'); break;
      case 'include': e = div('and-ph'); e.textContent = '<include ' + (x.getAttribute('layout') || '') + '>'; break;
      case 'RecyclerView': case 'ListView': case 'GridView': {
        e = div('and-ph lista');
        for (var i = 0; i < 4; i++) { var it = div('and-it'); it.textContent = t + ' item ' + (i + 1); e.appendChild(it); }
        break;
      }
      case 'FloatingActionButton': e = div('and-fab'); e.textContent = '+'; break;
      case 'WebView': case 'VideoView': case 'SurfaceView': case 'MapView': case 'fragment': case 'FragmentContainerView':
        e = div('and-ph'); e.textContent = t; break;
      case 'Toolbar': case 'MaterialToolbar':
        e = div('and-toolbar'); var tt = R.valor(a(x, 'title')); if (tt) { var h = document.createElement('b'); h.textContent = tt; e.appendChild(h); } break;
      default:
        if (ehConteiner(x)) e = div('and-grupo');
        else { e = div('and-ph'); e.textContent = t + (txt ? ': ' + txt : ''); }
    }
    var st = e.style;
    // layout do container
    if (ehConteiner(x)) {
      if (t === 'LinearLayout' || t === 'RadioGroup' || t === 'TableRow' || t === 'TableLayout' || /ScrollView$/.test(t)) {
        st.display = 'flex';
        st.flexDirection = horizontal(x) ? 'row' : 'column';
        if (/ScrollView$/.test(t)) st.overflow = 'auto';
        var gv = a(x, 'gravity');
        if (gv) aplicarGravidade(st, gv, horizontal(x));
      } else if (t === 'RelativeLayout' || t === 'ConstraintLayout') {
        st.display = 'flex'; st.flexDirection = 'column'; st.position = 'relative';
      } else {
        st.display = 'grid'; st.gridTemplate = '1fr / 1fr';
      }
    }
    // tamanho
    var w = dim(a(x, 'layout_width'), R), hh = dim(a(x, 'layout_height'), R);
    var peso = Number(a(x, 'layout_weight')) || 0;
    if (w === 'match') { if (paiOrient === 'h') st.flex = '1 1 0'; else { st.width = '100%'; st.alignSelf = 'stretch'; } }
    else if (typeof w === 'number' && !(w === 0 && peso)) st.width = w + 'px';
    if (hh === 'match') { if (paiOrient === 'v') st.flex = '1 1 0'; else { st.height = '100%'; st.alignSelf = 'stretch'; } }
    else if (typeof hh === 'number' && !(hh === 0 && peso)) st.height = hh + 'px';
    if (peso) st.flex = peso + ' 1 0';
    if (!pai) { st.minHeight = '100%'; if (!w || w === 'match') st.width = '100%'; }
    var mw = dim(a(x, 'minWidth'), R), mh = dim(a(x, 'minHeight'), R);
    if (typeof mw === 'number') st.minWidth = mw + 'px';
    if (typeof mh === 'number') st.minHeight = mh + 'px';
    // margens e preenchimento
    caixa(x, R, st, 'layout_margin', 'margin');
    caixa(x, R, st, 'padding', 'padding');
    // aparencia
    var bg = a(x, 'background');
    if (bg) {
      var img = R.imagem(bg);
      if (img) { st.backgroundImage = 'url("' + img + '")'; st.backgroundSize = 'cover'; }
      else { var cbg = corAndroid(R.valor(bg)); if (cbg && !/^@/.test(cbg)) st.background = cbg; else if (/^@drawable/.test(bg)) { st.background = 'rgba(0,0,0,.06)'; st.borderRadius = '8px'; } }
    }
    var bgt = a(x, 'backgroundTint'); if (bgt && (t === 'Button' || t === 'MaterialButton' || t === 'FloatingActionButton')) { var cb = corAndroid(R.valor(bgt)); if (cb) st.background = cb; }
    var tc = corAndroid(R.valor(a(x, 'textColor'))); if (tc && !/^@/.test(tc)) st.color = tc;
    var ts = dim(a(x, 'textSize'), R); if (typeof ts === 'number') st.fontSize = ts + 'px';
    var tst = a(x, 'textStyle') || ''; if (/bold/.test(tst)) st.fontWeight = '700'; if (/italic/.test(tst)) st.fontStyle = 'italic';
    if (!ehConteiner(x)) { var g = a(x, 'gravity'); if (g) { if (/center/.test(g) && !/center_vertical/.test(g)) st.textAlign = 'center'; if (/(end|right)/.test(g)) st.textAlign = 'right'; } }
    var lg = a(x, 'layout_gravity');
    if (lg) aplicarAlinhamentoProprio(st, lg, paiOrient);
    if (pai && /^(RelativeLayout|ConstraintLayout)$/.test(curto(pai.tagName))) {
      if (a(x, 'layout_centerInParent') === 'true' || a(x, 'layout_centerHorizontal') === 'true') st.alignSelf = 'center';
      if (a(x, 'layout_alignParentRight') === 'true' || a(x, 'layout_alignParentEnd') === 'true') st.alignSelf = 'flex-end';
      if (a(x, 'layout_alignParentBottom') === 'true') st.marginTop = 'auto';
    }
    if (paiOrient === 'f' && pai) { st.gridArea = '1 / 1'; if (!lg) { st.justifySelf = st.justifySelf || 'start'; st.alignSelf = st.alignSelf || 'start'; } if (w === 'match') st.justifySelf = 'stretch'; if (hh === 'match') st.alignSelf = 'stretch'; }
    var vis = a(x, 'visibility'); if (vis === 'gone') st.display = 'none'; if (vis === 'invisible') st.visibility = 'hidden';
    var al = a(x, 'alpha'); if (al != null) st.opacity = al;
    var el = dim(a(x, 'elevation') || a(x, 'cardElevation'), R); if (typeof el === 'number' && el > 0) st.boxShadow = '0 ' + el / 2 + 'px ' + el * 2 + 'px rgba(0,0,0,.25)';
    var cr = dim(a(x, 'cardCornerRadius'), R); if (typeof cr === 'number') st.borderRadius = cr + 'px';
    if (/CardView/.test(t)) { if (!st.background) st.background = '#fff'; if (!st.borderRadius) st.borderRadius = '4px'; if (!st.boxShadow) st.boxShadow = '0 1px 4px rgba(0,0,0,.25)'; }
    if (chaves) { e.setAttribute('data-k', chaves.length); chaves.push(x); }
    // filhos
    for (var k = 0; k < x.childNodes.length; k++) {
      var c = x.childNodes[k];
      if (c.nodeType === 1) e.appendChild(no(c, R, chaves, x));
    }
    if (ehConteiner(x) && !Xml.filhos(x).length) { st.minHeight = st.minHeight || '40px'; st.outline = '1px dashed rgba(0,0,0,.25)'; }
    return e;
  }

  function aplicarGravidade(st, g, hor) {
    var ver = /center_vertical|center(?!_)/.test(g) ? 'center' : /bottom/.test(g) ? 'flex-end' : null;
    var horz = /center_horizontal|center(?!_)/.test(g) ? 'center' : /(end|right)/.test(g) ? 'flex-end' : null;
    if (hor) { if (horz) st.justifyContent = horz; if (ver) st.alignItems = ver; }
    else { if (ver) st.justifyContent = ver; if (horz) st.alignItems = horz; }
  }
  function aplicarAlinhamentoProprio(st, g, paiOrient) {
    var c = /center/.test(g), fim = /(end|right|bottom)/.test(g);
    if (paiOrient === 'f') {
      if (/center_horizontal|center(?!_)/.test(g)) st.justifySelf = 'center'; else if (/(end|right)/.test(g)) st.justifySelf = 'end'; else st.justifySelf = 'start';
      if (/center_vertical|center(?!_)/.test(g)) st.alignSelf = 'center'; else if (/bottom/.test(g)) st.alignSelf = 'end'; else st.alignSelf = 'start';
    } else st.alignSelf = c ? 'center' : fim ? 'flex-end' : 'flex-start';
  }
  function caixa(x, R, st, base, css) {
    var todos = dim(a(x, base), R);
    var lados = { Top: 'Top', Bottom: 'Bottom', Left: 'Left', Right: 'Right', Start: 'Left', End: 'Right' };
    if (typeof todos === 'number') st[css] = todos + 'px';
    var hz = dim(a(x, base + 'Horizontal'), R), vt = dim(a(x, base + 'Vertical'), R);
    if (typeof hz === 'number') { st[css + 'Left'] = st[css + 'Right'] = hz + 'px'; }
    if (typeof vt === 'number') { st[css + 'Top'] = st[css + 'Bottom'] = vt + 'px'; }
    for (var l in lados) {
      var v = dim(a(x, base + l), R);
      if (typeof v === 'number') st[css + lados[l]] = v + 'px';
    }
  }
  function div(c) { var d = document.createElement('div'); d.className = c; return d; }

  var css = document.createElement('style');
  css.textContent = [
    '.and-raiz{min-height:100%;background:#fafafa;color:#212121;font:14px Roboto,sans-serif;display:flex;flex-direction:column}',
    '.and-raiz *{box-sizing:border-box}',
    '.and-raiz > *{flex:1 0 auto}',
    '.and-grupo{min-width:8px}',
    '.and-text{white-space:pre-wrap;word-break:break-word}',
    '.and-btn{display:flex;align-items:center;justify-content:center;min-height:40px;padding:8px 16px;background:#6200EE;color:#fff;border-radius:4px;font-weight:500;letter-spacing:.04em;box-shadow:0 1px 3px rgba(0,0,0,.3);margin:4px 0}',
    '.and-edit{min-height:42px;padding:10px 4px 6px;border-bottom:1.5px solid #6200EE;color:#212121}',
    '.and-img{display:flex;align-items:center;justify-content:center;min-width:24px;min-height:24px;background:rgba(0,0,0,.05);font-size:22px;overflow:hidden}',
    '.and-check{display:flex;align-items:center;gap:10px;min-height:40px}',
    '.and-box{width:18px;height:18px;border:2px solid #666;border-radius:2px;flex:none}.and-box.on{background:#6200EE;border-color:#6200EE}',
    '.and-radio{width:18px;height:18px;border:2px solid #666;border-radius:50%;flex:none}.and-radio.on{border-color:#6200EE;box-shadow:inset 0 0 0 3px #fff;background:#6200EE}',
    '.and-switch{width:36px;height:14px;border-radius:7px;background:#bbb;position:relative;flex:none;order:2;margin-left:auto}.and-switch:after{content:"";position:absolute;left:-2px;top:-3px;width:20px;height:20px;border-radius:50%;background:#f5f5f5;box-shadow:0 1px 3px rgba(0,0,0,.4)}.and-switch.on{background:#B39DDB}.and-switch.on:after{left:18px;background:#6200EE}',
    '.and-barra{height:4px;background:#E0E0E0;margin:8px 0;position:relative}.and-barra:after{content:"";position:absolute;left:0;top:0;bottom:0;width:40%;background:#6200EE}',
    '.and-giro{width:40px;height:40px;border-radius:50%;border:4px solid #E0E0E0;border-top-color:#6200EE}',
    '.and-view{min-height:1px}',
    '.and-ph{display:flex;align-items:center;justify-content:center;min-height:48px;padding:8px;border:1px dashed #9e9e9e;color:#757575;font-size:12px;background:rgba(0,0,0,.03)}',
    '.and-ph.lista{flex-direction:column;align-items:stretch;padding:0}.and-it{padding:14px 16px;border-bottom:1px solid #e0e0e0;color:#555}',
    '.and-fab{width:56px;height:56px;border-radius:50%;background:#03DAC5;color:#000;display:flex;align-items:center;justify-content:center;font-size:26px;box-shadow:0 3px 8px rgba(0,0,0,.35)}',
    '.and-toolbar{min-height:56px;background:#6200EE;color:#fff;display:flex;align-items:center;padding:0 16px;font-size:19px}'
  ].join('\n');
  document.head.appendChild(css);

  G.Android = { NS: NS, Recursos: Recursos, renderizar: renderizar, ehConteiner: ehConteiner, horizontal: horizontal, curto: curto, a: a };
})(this);
