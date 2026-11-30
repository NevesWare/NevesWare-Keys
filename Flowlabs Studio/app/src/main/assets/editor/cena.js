/* Editor de cena 2D (estilo Unity): cena, hierarquia, inspetor de componentes, Design | Codigo. */
(function () {
  'use strict';
  var el = U.el, icone = U.icone, C = U.C;
  var RAD = Math.PI / 180;
  Flow._baseImagens = S.url('');

  // ---------- componentes: campos do inspetor ----------
  var IMG = 'png,jpg,jpeg,gif,webp', SOM = 'mp3,ogg,wav,m4a';
  var COMP = {
    sprite: { nome: 'Sprite', ic: 'sprite', cor: 'var(--azul)', padrao: { cor: '#8B7CFF', largura: 32, altura: 32 }, campos: [
      ['imagem', 'arquivo', 'Imagem', IMG, 'img'], ['cor', 'cor', 'Cor'], ['largura', 'num', 'Largura'], ['altura', 'num', 'Altura'],
      ['forma', 'esc', 'Forma', ['retangulo', 'circulo', 'triangulo']], ['raio', 'num', 'Cantos'], ['inverterX', 'bool', 'Virar X'], ['opacidade', 'num', 'Opacidade']] },
    colisor: { nome: 'Colisor', ic: 'tela', cor: 'var(--verde)', padrao: { forma: 'caixa' }, campos: [
      ['forma', 'esc', 'Forma', ['caixa', 'circulo']], ['largura', 'num', 'Largura'], ['altura', 'num', 'Altura'], ['raio', 'num', 'Raio'],
      ['deslocX', 'num', 'Desloc. X'], ['deslocY', 'num', 'Desloc. Y'], ['profundidade', 'num', 'Profundidade (3D)'], ['gatilho', 'bool', 'Gatilho (atravessa)'], ['plataforma', 'bool', 'Plataforma (so por cima)']] },
    fisica: { nome: 'Fisica', ic: 'fisica', cor: 'var(--amarelo)', padrao: { corpo: 'dinamico', massa: 1, gravidade: 1, atrito: 0.2, quique: 0, fixarRotacao: true }, campos: [
      ['corpo', 'esc', 'Corpo', ['dinamico', 'estatico', 'cinematico']], ['massa', 'num', 'Massa'], ['gravidade', 'num', 'Gravidade (x)'], ['atrito', 'num', 'Atrito'],
      ['quique', 'num', 'Quique'], ['arrasto', 'num', 'Arrasto'], ['velocidadeMax', 'num', 'Vel. maxima'], ['fixarRotacao', 'bool', 'Fixar rotacao']] },
    script: { nome: 'Script', ic: 'codigo', cor: 'var(--rosa)', padrao: { arquivo: '', nome: '' }, campos: [['arquivo', 'arquivo', 'Arquivo', 'js', null], ['nome', 'txt', 'Nome (Flow.script)']] },
    animacao: { nome: 'Animacao', ic: 'play', cor: 'var(--roxo)', padrao: { colunas: 4, linhas: 1, largura: 32, altura: 32, anims: { parado: { quadros: [0], fps: 6, loop: true }, andar: { quadros: [0, 1, 2, 3], fps: 8, loop: true } }, inicial: 'parado' }, campos: [
      ['imagem', 'arquivo', 'Folha de sprites', IMG, 'img'], ['colunas', 'num', 'Colunas'], ['linhas', 'num', 'Linhas'], ['largura', 'num', 'Largura'], ['altura', 'num', 'Altura'],
      ['inicial', 'txt', 'Animacao inicial'], ['anims', 'json', 'Animacoes {nome:{quadros,fps,loop}}']] },
    som: { nome: 'Som', ic: 'som', cor: 'var(--azul)', padrao: { arquivo: '', volume: 1 }, campos: [['arquivo', 'arquivo', 'Arquivo', SOM, 'sons'], ['tocarAoIniciar', 'bool', 'Tocar ao iniciar'], ['loop', 'bool', 'Repetir'], ['volume', 'num', 'Volume (0-1)']] },
    texto: { nome: 'Texto', ic: 'texto', cor: 'var(--texto)', padrao: { texto: 'Texto', tamanho: 20, cor: '#FFFFFF' }, campos: [
      ['texto', 'area', 'Texto'], ['tamanho', 'num', 'Tamanho'], ['cor', 'cor', 'Cor'], ['contorno', 'cor', 'Contorno'], ['negrito', 'bool', 'Negrito'],
      ['alinhar', 'esc', 'Alinhar', ['centro', 'esquerda', 'direita']], ['fonte', 'txt', 'Fonte'], ['fixoNaTela', 'bool', 'Fixo na tela (HUD)']] },
    particulas: { nome: 'Particulas', ic: 'mais', cor: 'var(--amarelo)', padrao: { taxa: 20, vida: 1, velocidade: 80, espalhamento: 360, direcao: -90, cor: '#FFCC00', tamanho: 4, gravidade: 0 }, campos: [
      ['taxa', 'num', 'Por segundo'], ['vida', 'num', 'Vida (s)'], ['velocidade', 'num', 'Velocidade'], ['espalhamento', 'num', 'Espalhamento (graus)'], ['direcao', 'num', 'Direcao (graus)'],
      ['cor', 'cor', 'Cor'], ['tamanho', 'num', 'Tamanho'], ['gravidade', 'num', 'Gravidade'], ['explosao', 'num', 'Explosao ao iniciar'], ['ativo', 'bool', 'Emitindo'], ['encolher', 'bool', 'Encolher']] },
    tilemap: { nome: 'Tilemap', ic: 'tilemap', cor: 'var(--verde)', padrao: { tamanho: 32, largura: 20, altura: 12, dados: [], solido: true, cores: ['#5BE3A5', '#3B2F7A', '#8B7CFF', '#FFC857'] }, campos: [
      ['imagem', 'arquivo', 'Tileset', IMG, 'img'], ['tamanho', 'num', 'Tamanho do tile'], ['largura', 'num', 'Colunas'], ['altura', 'num', 'Linhas'],
      ['colunasTileset', 'num', 'Colunas do tileset'], ['solido', 'bool', 'Solido'], ['plataforma', 'bool', 'Plataforma'], ['cores', 'json', 'Cores (sem tileset)']] },
    modelo: { nome: 'Modelo 3D', ic: 'cena', cor: 'var(--azul)', padrao: { arquivo: '', ajustarAltura: 0, escala: 1, giro: 0, deslocZ: 0, animacao: '' }, campos: [
      ['arquivo', 'arquivo', 'Arquivo (glb, gltf, obj, fbx)', 'glb,gltf,obj,fbx', 'modelos'], ['ajustarAltura', 'num', 'Ajustar altura (m, 0 = original)'], ['escala', 'num', 'Escala extra'],
      ['giro', 'num', 'Girar modelo (graus)'], ['deslocZ', 'num', 'Subir/descer (m)'], ['animacao', 'anim', 'Animacao inicial'], ['cor', 'cor', 'Cor (pinta tudo)']] },
    boneco: { nome: 'Boneco (esqueleto pronto)', ic: 'mao', cor: 'var(--rosa)', padrao: { altura: 1.8, corPele: '#f1c27d', corRoupa: '#ffffff', corCalca: '#3b3b46', corCabelo: '#222222', animacao: 'parado' }, campos: [
      ['altura', 'num', 'Altura (m)'], ['corPele', 'cor', 'Pele'], ['corRoupa', 'cor', 'Roupa'], ['corCalca', 'cor', 'Calca'], ['corCabelo', 'cor', 'Cabelo'], ['animacao', 'anim', 'Animacao inicial']] },
    personagem: { nome: 'Personagem (controle 3a pessoa)', ic: 'jogo', cor: 'var(--amarelo)', padrao: { velocidade: 4, corrida: 7.5, pulo: 8.5, animAuto: true, animParado: 'parado', animAndar: 'andar', animCorrer: 'correr', animPular: 'pular' }, campos: [
      ['velocidade', 'num', 'Velocidade andando'], ['corrida', 'num', 'Velocidade correndo'], ['pulo', 'num', 'Forca do pulo'],
      ['animParado', 'anim', 'Anim. parado'], ['animAndar', 'anim', 'Anim. andar'], ['animCorrer', 'anim', 'Anim. correr'], ['animPular', 'anim', 'Anim. pular'],
      ['botaoPular', 'txt', 'Botao de pular (A)'], ['botaoCorrer', 'txt', 'Botao de correr (B)'], ['animAuto', 'bool', 'Animar sozinho']] },
    malha: { nome: 'Malha 3D', ic: 'cena', cor: 'var(--texto2)', padrao: { forma: 'cubo', cor: '#8B7CFF', largura: 1, altura: 1, profundidade: 1 }, campos: [
      ['forma', 'esc', 'Forma', ['cubo', 'esfera', 'cilindro', 'plano']], ['cor', 'cor', 'Cor'], ['largura', 'num', 'Largura (x)'], ['profundidade', 'num', 'Profundidade (y)'], ['altura', 'num', 'Altura (z)'],
      ['imagem', 'arquivo', 'Textura', IMG, 'img'], ['repetir', 'num', 'Repetir textura'], ['aspereza', 'num', 'Aspereza (0-1)'], ['metal', 'num', 'Metal (0-1)']] }
  };
  var PRESETS = [
    { nome: 'Objeto vazio', ic: 'alvo', comps: [] },
    { nome: 'Sprite', ic: 'sprite', comps: [['sprite']] },
    { nome: 'Jogador', ic: 'mao', tag: 'jogador', comps: [['sprite', { cor: '#FFC857', largura: 26, altura: 34, raio: 6 }], ['colisor', { largura: 24, altura: 34 }], ['fisica'], ['script', 'novo']] },
    { nome: 'Plataforma', ic: 'tela', comps: [['sprite', { cor: '#5BE3A5', largura: 160, altura: 24 }], ['colisor', { largura: 160, altura: 24 }]] },
    { nome: 'Item (gatilho)', ic: 'check', comps: [['sprite', { forma: 'circulo', cor: '#FFD84D', largura: 18, altura: 18 }], ['colisor', { forma: 'circulo', raio: 10, gatilho: true }]] },
    { nome: 'Texto / HUD', ic: 'texto', comps: [['texto', { fixoNaTela: true }]] },
    { nome: 'Tilemap', ic: 'tilemap', comps: [['tilemap']] },
    { nome: 'Particulas', ic: 'mais', comps: [['particulas']] },
    { nome: 'Som / musica', ic: 'som', comps: [['som']] }
  ];

  var PRESETS3D = [
    { nome: 'Cubo', ic: 'cena', z: 0.5, comps: [['malha', { forma: 'cubo', cor: '#e8e8e8' }], ['colisor', {}]] },
    { nome: 'Chao', ic: 'tilemap', z: -0.25, comps: [['malha', { forma: 'cubo', cor: '#2b2b33', largura: 20, profundidade: 20, altura: 0.5 }], ['colisor', {}]] },
    { nome: 'Esfera', ic: 'alvo', z: 0.5, comps: [['malha', { forma: 'esfera', cor: '#7fd3ff' }], ['colisor', {}]] },
    { nome: 'Cilindro', ic: 'camadas', z: 0.5, comps: [['malha', { forma: 'cilindro', cor: '#bdbdbd' }], ['colisor', {}]] },
    { nome: 'Boneco jogavel', ic: 'mao', tag: 'jogador', z: 0.9, camera: true, comps: [['boneco', {}], ['colisor', { largura: 0.7, profundidade: 0.7, altura: 1.8 }], ['fisica', { atrito: 0.6 }], ['personagem', { animAuto: true }], ['script', 'novo']] },
    { nome: 'Boneco (NPC)', ic: 'usuario', z: 0.9, comps: [['boneco', { corRoupa: '#7fd3ff', animacao: 'acenar' }], ['colisor', { largura: 0.7, profundidade: 0.7, altura: 1.8 }]] },
    { nome: 'Importar modelo 3D', ic: 'importar', importar: true, comps: [] },
    { nome: 'Assets do projeto', ic: 'pasta', assets: true, comps: [] },
    { nome: 'Jogador 3D', ic: 'mao', tag: 'jogador', z: 1, comps: [['malha', { forma: 'cubo', cor: '#ffffff', largura: 0.9, profundidade: 0.9, altura: 1.6 }], ['colisor', {}], ['fisica', { atrito: 0.6 }], ['script', 'novo']] },
    { nome: 'Moeda 3D', ic: 'check', z: 0.6, comps: [['malha', { forma: 'cilindro', cor: '#ffd84d', largura: 0.7, altura: 0.15 }], ['colisor', { largura: 0.8, profundidade: 0.8, altura: 0.8, gatilho: true }]] },
    { nome: 'Texto / HUD', ic: 'texto', comps: [['texto', { fixoNaTela: true }]] },
    { nome: 'Som / musica', ic: 'som', comps: [['som']] }
  ];
  function eh3d() { return cena && cena.dimensao === '3d'; }

  // ---------- estado ----------
  var arquivo, cena, texto = '', sel = null, vig;
  var ferramenta = 'mover', grade = true, encaixe = true, passoGrade = 16, tileAtual = 1, verColisores = true;
  var vista = { x: 180, y: 320, zoom: 1 };
  var modo = 'design';
  var cv = document.getElementById('cv'), ctx = cv.getContext('2d'), dpr = 1;
  var ec;

  function arquivoInicial() {
    if (PARAMS.arquivo && /\.json$/.test(PARAMS.arquivo)) return PARAMS.arquivo;
    return S.flow().cena || 'cenas/principal.json';
  }
  function cenaPadrao(nome) {
    return { nome: nome, fundo: '#1b1640', resolucao: { largura: 360, altura: 640 }, gravidade: [0, 1400], camera: { x: 180, y: 320, zoom: 1 }, controles: { joystick: true, botoes: ['A'] }, objetos: [] };
  }
  function abrir(a) {
    arquivo = a;
    var t = S.ler(a);
    if (t == null) { cena = cenaPadrao(a.split('/').pop().replace(/\.json$/, '')); texto = JSON.stringify(cena, null, 1); S.escrever(a, texto); }
    else {
      texto = t;
      try { cena = JSON.parse(t); mostrarErro(null); } catch (e) { cena = cenaPadrao('erro'); mostrarErro(e); definirModo('codigo'); }
    }
    normalizar();
    sel = null;
    var r = cena.resolucao || {};
    vista = { x: (cena.camera && cena.camera.x) || (r.largura || 360) / 2, y: (cena.camera && cena.camera.y) || (r.altura || 640) / 2, zoom: 0.9 };
    if (eh3d()) { vista.x = 0; vista.y = 0; }
    if (cv.clientWidth) ajustarZoom();
    ec.definir(texto, false);
    hist.reiniciar();
    if (vig) vig.parado = true;
    var v = vig = U.vigiar(a, function () {
      if (v.parado || ec.focado()) return;
      var n = S.ler(a);
      if (n != null && n !== texto) { aplicarTexto(n, true); U.aviso('Cena mudou por fora: recarregada'); }
    });
    tudo();
  }
  function normalizar() {
    cena.objetos = cena.objetos || [];
    var ids = {};
    cena.objetos.forEach(function (o) {
      if (!o.id || ids[o.id]) o.id = novoId();
      ids[o.id] = 1;
      o.componentes = o.componentes || [];
    });
  }
  function novoId() {
    var ids = {}; (cena.objetos || []).forEach(function (o) { ids[o.id] = 1; });
    var i = 1; while (ids['o' + i]) i++; return 'o' + i;
  }
  function mostrarErro(e) {
    var b = document.getElementById('erroJson');
    if (!e) { b.style.display = 'none'; if (ec) ec.erro(0); return; }
    var m = String(e.message).match(/position (\d+)/), linha = 0;
    if (m) linha = texto.slice(0, Number(m[1])).split('\n').length;
    b.style.display = 'block';
    b.textContent = 'JSON com erro' + (linha ? ' (linha ' + linha + ')' : '') + ': ' + e.message;
    if (ec) ec.erro(linha);
  }
  function aplicarTexto(t, atualizarEditor) {
    texto = t;
    if (atualizarEditor) ec.definir(t, true);
    try {
      var c = JSON.parse(t);
      var idSel = sel && sel.id;
      cena = c; normalizar();
      sel = idSel ? cena.objetos.filter(function (o) { return o.id === idSel; })[0] || null : null;
      mostrarErro(null);
      hier(); insp();
      return true;
    } catch (e) { mostrarErro(e); return false; }
  }

  // ---------- salvar / historico ----------
  function salvarJa() { S.escrever(arquivo, texto); if (vig) vig.ignorar(); }
  var hist = new U.Historico(function () { return texto; }, function (t) { aplicarTexto(t, true); salvarJa(); });
  var marcarDepois = U.depois(function () { hist.marcar(); }, 400);
  /** Depois de mudar no visual: escreve o JSON, salva e atualiza paineis. */
  function mudou(semPaineis) {
    texto = JSON.stringify(cena, null, 1);
    ec.definir(texto, true);
    salvarJa();
    marcarDepois();
    if (!semPaineis) { hier(); insp(); }
  }

  // ---------- topo, ferramentas, base ----------
  function topo() {
    var t = document.getElementById('topo'); t.innerHTML = '';
    t.appendChild(U.bt('voltar', function () { salvarJa(); S.sair(); }));
    t.appendChild(el('div', { classe: 'tit' }, [el('div', { classe: 'seletor', aoclick: menuCenas }, [el('b', { texto: arquivo.split('/').pop() }), el('span', { html: icone('baixo'), estilo: 'width:14px;height:14px;display:inline-flex' })])]));
    var m = el('div', { classe: 'modos' });
    [['design', 'Cena'], ['codigo', 'Codigo']].forEach(function (x) { m.appendChild(el('span', { classe: x[0] === modo ? 'on' : '', texto: x[1], aoclick: function () { definirModo(x[0]); } })); });
    t.appendChild(m);
    t.appendChild(U.bt('play', function () { salvarJa(); S.preview(arquivo); }, 'Play', 'play'));
  }
  function definirModo(m) {
    modo = m;
    if (m === 'codigo') Array.prototype.forEach.call(document.querySelectorAll('.gaveta.aberta'), function (g) { g.classList.remove('aberta'); });
    document.body.className = 'm-' + m;
    topo();
    if (ec) setTimeout(function () { ec.sincronizar(); }, 30);
  }
  function ferramentas() {
    var f = document.getElementById('ferramentas'); f.innerHTML = '';
    if (eh3d() && window.THREE) {
      iniciarVista3D();
      var mapa = { mover: 'translate', girar: 'rotate', escalar: 'scale', mao: 'nenhum' };
      if (!mapa[ferramenta]) ferramenta = 'mover';
      [['mover', 'mover', 'Mover'], ['girar', 'girar', 'Girar'], ['escalar', 'escalar', 'Escalar'], ['mao', 'mao', 'So olhar (sem gizmo)']].forEach(function (x) {
        f.appendChild(U.bt(x[1], function () { ferramenta = x[0]; if (V) V.modo(mapa[x[0]]); ferramentas(); }, x[2], 'peq' + (ferramenta === x[0] ? ' on' : '')));
      });
      if (V) V.modo(mapa[ferramenta]);
      f.appendChild(U.bt('grade', function () { grade = !grade; ferramentas(); }, 'Grade', 'peq' + (grade ? ' on' : '')));
      f.appendChild(U.bt('ima', function () { encaixe = !encaixe; if (V) V.encaixe(encaixe); ferramentas(); U.aviso(encaixe ? 'Encaixe: 0.5 m, 15°' : 'Encaixe desligado'); }, 'Encaixe', 'peq' + (encaixe ? ' on' : '')));
      f.appendChild(U.bt('camera', function () {
        U.menu('Vista', [['perspectiva', 'Perspectiva'], ['topo', 'De cima'], ['frente', 'De frente'], ['lado', 'De lado']].map(function (v) { return { icone: 'camera', texto: v[1], acao: function () { V.vistaPronta(v[0]); } }; }));
      }, 'Vistas', 'peq'));
      f.appendChild(U.bt('alvo', function () { if (V) V.focar(sel); }, 'Focar no selecionado', 'peq'));
      f.appendChild(U.bt('nos', function () { if (V) { V.mostrarEsqueletos(!V.esqueletos); ferramentas(); } }, 'Esqueletos', 'peq' + (V && V.esqueletos ? ' on' : '')));
      f.appendChild(U.bt('play', function () { if (V) { V.animar = !V.animar; ferramentas(); } }, 'Animar previa', 'peq' + (V && V.animar ? ' on' : '')));
      document.getElementById('tiles').style.display = 'none';
      return;
    }
    [['mover', 'mover', 'Mover'], ['girar', 'girar', 'Girar'], ['escalar', 'escalar', 'Escalar'], ['mao', 'mao', 'Arrastar a vista']].forEach(function (x) {
      f.appendChild(U.bt(x[1], function () { ferramenta = x[0]; ferramentas(); }, x[2], 'peq' + (ferramenta === x[0] ? ' on' : '')));
    });
    var tm = sel && comp(sel, 'tilemap');
    if (tm) {
      f.appendChild(U.bt('pincel', function () { ferramenta = 'tile'; ferramentas(); }, 'Pintar tiles', 'peq' + (ferramenta === 'tile' ? ' on' : '')));
      f.appendChild(U.bt('borracha', function () { ferramenta = 'apagarTile'; ferramentas(); }, 'Apagar tiles', 'peq' + (ferramenta === 'apagarTile' ? ' on' : '')));
    } else if (ferramenta === 'tile' || ferramenta === 'apagarTile') ferramenta = 'mover';
    f.appendChild(U.bt('grade', function () { grade = !grade; desenhar(); ferramentas(); }, 'Grade', 'peq' + (grade ? ' on' : '')));
    f.appendChild(U.bt('ima', function () { encaixe = !encaixe; ferramentas(); U.aviso(encaixe ? 'Encaixe na grade: ' + passoGrade + 'px' : 'Encaixe desligado'); }, 'Encaixe', 'peq' + (encaixe ? ' on' : '')));
    f.appendChild(U.bt('camera', function () { if (eh3d()) { vista.x = 0; vista.y = 0; ajustarZoom(); desenhar(); return; } var r = cena.resolucao || {}; var c = cena.camera || {}; vista.x = c.x || (r.largura || 360) / 2; vista.y = c.y || (r.altura || 640) / 2; ajustarZoom(); desenhar(); }, 'Ver a camera', 'peq'));
    paletaTiles();
  }
  function paletaTiles() {
    var p = document.getElementById('tiles');
    var tm = sel && comp(sel, 'tilemap');
    if (!tm || (ferramenta !== 'tile' && ferramenta !== 'apagarTile')) { p.style.display = 'none'; return; }
    p.style.display = 'flex'; p.innerHTML = '';
    var im = tm.imagem ? Flow.imagem(tm.imagem) : null;
    var ts = tm.tamanho || 32, n;
    if (im && im._ok) {
      var cols = tm.colunasTileset || Math.max(1, Math.floor(im.width / ts)), lins = Math.max(1, Math.floor(im.height / ts));
      n = Math.min(cols * lins, 64);
      for (var i = 1; i <= n; i++) (function (k) {
        var cx = ((k - 1) % cols) * ts, cy = Math.floor((k - 1) / cols) * ts;
        var d = el('div', { classe: 't' + (k === tileAtual ? ' on' : ''), estilo: 'background-image:url("' + im.src + '");background-size:' + (im.width / ts * 36) + 'px ' + (im.height / ts * 36) + 'px;background-position:-' + (cx / ts * 36) + 'px -' + (cy / ts * 36) + 'px' });
        d.addEventListener('click', function () { tileAtual = k; ferramenta = 'tile'; ferramentas(); });
        p.appendChild(d);
      })(i);
    } else {
      var cores = tm.cores || [];
      n = Math.max(cores.length, 4);
      for (var j = 1; j <= n; j++) (function (k) {
        var d = el('div', { classe: 't' + (k === tileAtual ? ' on' : ''), texto: String(k), estilo: 'background:' + (cores[k - 1] || '#666') });
        d.addEventListener('click', function () { tileAtual = k; ferramenta = 'tile'; ferramentas(); });
        p.appendChild(d);
      })(j);
    }
  }
  function base() {
    var b = document.getElementById('base'); b.innerHTML = '';
    var f = function (ic, nome, acao, id) { return el('div', { classe: 'ferr', id: id || null, aoclick: acao }, [el('span', { html: icone(ic) }), el('span', { texto: nome })]); };
    b.appendChild(f('mais', 'Objeto', menuNovoObjeto));
    b.appendChild(f('camadas', 'Hierarquia', function () { gaveta('gHier'); }, 'fHier'));
    b.appendChild(f('config', 'Inspetor', function () { gaveta('gInsp'); }, 'fInsp'));
    b.appendChild(f('desfazer', 'Desfazer', function () { hist.desfazer(); }));
    b.appendChild(f('menu', 'Cena', menuCena));
    var s = document.getElementById('simbolos'); s.innerHTML = '';
    ec.barraSimbolos(s, ['{', '}', '[', ']', '"', ':', ',', '"tipo": ', 'true', 'false', '#']);
  }
  function gaveta(id, abrir) {
    var g = document.getElementById(id), outra = document.getElementById(id === 'gHier' ? 'gInsp' : 'gHier');
    var vai = abrir == null ? !g.classList.contains('aberta') : abrir;
    if (vai) outra.classList.remove('aberta');
    g.classList.toggle('aberta', vai);
    document.getElementById('fHier').classList.toggle('on', document.getElementById('gHier').classList.contains('aberta'));
    document.getElementById('fInsp').classList.toggle('on', document.getElementById('gInsp').classList.contains('aberta'));
  }

  // ---------- cenas ----------
  function listaCenas() {
    return (S.listar('cenas') || []).filter(function (f) { return !f.pasta && /\.json$/.test(f.nome); }).map(function (f) { return 'cenas/' + f.nome; });
  }
  function menuCenas() {
    var ini = S.flow().cena;
    var itens = listaCenas().map(function (a) {
      return { icone: a === arquivo ? 'check' : 'cena', texto: a.split('/').pop() + (a === ini ? '  (inicial)' : ''), acao: function () { salvarJa(); abrir(a); } };
    });
    itens.push('-');
    itens.push({ icone: 'mais', texto: 'Nova cena', acao: function () {
      U.pedir('Nome da cena', 'fase' + (listaCenas().length + 1), function (n) {
        n = String(n).trim().replace(/[^\w-]/g, ''); if (!n) return;
        var a = 'cenas/' + n + '.json';
        if (S.existe(a)) { U.aviso('Ja existe'); return; }
        S.escreverJson(a, cenaPadrao(n)); salvarJa(); abrir(a);
      });
    } });
    itens.push({ icone: 'copiar', texto: 'Duplicar esta cena', acao: function () {
      U.pedir('Nome da copia', cena.nome + '2', function (n) {
        n = String(n).trim().replace(/[^\w-]/g, ''); if (!n) return;
        var c = U.copiar(cena); c.nome = n; S.escreverJson('cenas/' + n + '.json', c); abrir('cenas/' + n + '.json');
      });
    } });
    itens.push({ icone: 'check', texto: 'Usar como cena inicial', detalhe: 'flow.json "cena"', acao: function () { var f = S.flow(); f.cena = arquivo; S.escreverJson('flow.json', f); U.aviso('Cena inicial: ' + arquivo); } });
    U.menu('Cenas', itens);
  }
  function menuCena() {
    U.folha('Configuracoes da cena', function (c) {
      var r = cena.resolucao = cena.resolucao || { largura: 360, altura: 640 };
      var cam = cena.camera = cena.camera || {};
      var ctl = cena.controles = cena.controles || {};
      var g = cena.gravidade = cena.gravidade || [0, 980];
      c.appendChild(C.texto('Nome', cena.nome, function (v) { cena.nome = v; mudou(); }));
      c.appendChild(C.cor('Fundo', cena.fundo, function (v) { cena.fundo = v; mudou(); desenhar(); }));
      c.appendChild(C.arquivo('Imagem de fundo', cena.imagemFundo, IMG, 'img', function (v) { if (v) cena.imagemFundo = v; else delete cena.imagemFundo; mudou(); }));
      c.appendChild(C.arquivo('Musica', cena.musica, SOM, 'sons', function (v) { if (v) cena.musica = v; else delete cena.musica; mudou(); }));
      c.appendChild(C.xy('Resolucao (L x A)', r.largura, r.altura, function (a, b) { r.largura = a; r.altura = b; mudou(); desenhar(); }));
      c.appendChild(C.xy('Gravidade (x, y)', g[0], g[1], function (a, b) { cena.gravidade = [a, b]; mudou(); }));
      c.appendChild(C.escolha('Camera segue', cam.seguir || '', [''].concat(cena.objetos.map(function (o) { return o.nome; })), function (v) { if (v) cam.seguir = v; else delete cam.seguir; mudou(); }));
      c.appendChild(C.xy('Camera (x, y)', cam.x == null ? r.largura / 2 : cam.x, cam.y == null ? r.altura / 2 : cam.y, function (a, b) { cam.x = a; cam.y = b; mudou(); desenhar(); }));
      c.appendChild(C.numero('Zoom da camera', cam.zoom == null ? 1 : cam.zoom, function (v) { cam.zoom = v || 1; mudou(); desenhar(); }));
      c.appendChild(C.bool('Joystick na tela', !!ctl.joystick, function (v) { ctl.joystick = v; mudou(); }));
      c.appendChild(C.texto('Botoes (ex.: A,B)', (ctl.botoes || []).join(','), function (v) { ctl.botoes = String(v).split(',').map(function (s) { return s.trim(); }).filter(Boolean); mudou(); }));
      c.appendChild(C.bool('Pixel art (sem suavizar)', !!cena.pixelado, function (v) { cena.pixelado = v; mudou(); desenhar(); }));
      c.appendChild(C.escolha('Dimensao', cena.dimensao || '2d', ['2d', '3d'], function (v) {
        cena.dimensao = v;
        if (v === '3d') { S.prepararTres(); U.aviso('Cena 3D: three.js foi colocado em js/lib e no index.html'); }
        mudou(); ajustarZoom(); ferramentas(); desenhar();
      }));
      if (eh3d()) {
        var c3 = cena.camera3d = cena.camera3d || {};
        var luz = cena.luz = cena.luz || {};
        c.appendChild(C.escolha('Camera 3D segue', c3.seguir || '', [''].concat(cena.objetos.map(function (o) { return o.nome; })), function (v) { if (v) c3.seguir = v; else delete c3.seguir; mudou(); }));
        c.appendChild(C.xy('Camera: distancia, altura', c3.distancia == null ? 9 : c3.distancia, c3.altura == null ? 6 : c3.altura, function (a, b) { c3.distancia = a; c3.altura = b; mudou(); }));
        c.appendChild(C.numero('Gravidade 3D (m/s²)', cena.gravidade3d == null ? 22 : cena.gravidade3d, function (v) { cena.gravidade3d = v; mudou(); }));
        c.appendChild(C.numero('Neblina (distancia, 0 = sem)', cena.neblina || 0, function (v) { if (v) cena.neblina = v; else delete cena.neblina; mudou(); }));
        c.appendChild(C.bool('Sombras', luz.sombras !== false, function (v) { luz.sombras = v; mudou(); }));
        c.appendChild(C.numero('Luz (intensidade)', luz.intensidade == null ? 0.9 : luz.intensidade, function (v) { luz.intensidade = v; mudou(); }));
      }
      c.appendChild(C.numero('Passo da grade', passoGrade, function (v) { passoGrade = Math.max(1, v || 16); desenhar(); }));
      c.appendChild(C.bool('Mostrar colisores', verColisores, function (v) { verColisores = v; desenhar(); }));
    });
  }

  // ---------- objetos ----------
  function comp(o, tipo) { var c = (o.componentes || []).filter(function (k) { return k.tipo === tipo; }); return c[0] || null; }
  function novoComp(tipo, extra) {
    var c = { tipo: tipo };
    var p = U.copiar(COMP[tipo].padrao); for (var k in p) c[k] = p[k];
    if (extra) for (var j in extra) c[j] = extra[j];
    if (tipo === 'tilemap' && !c.dados.length) { c.dados = []; for (var i = 0; i < c.largura * c.altura; i++) c.dados.push(i >= c.largura * (c.altura - 1) ? 1 : 0); }
    return c;
  }
  function menuNovoObjeto() {
    U.folha('Novo objeto', function (c, fechar) {
      var g = el('div', { classe: 'grade' });
      (eh3d() ? PRESETS3D : PRESETS).forEach(function (p) {
        g.appendChild(el('div', { classe: 'peca', aoclick: function () { fechar(); criarObjeto(p); } }, [el('span', { html: icone(p.ic) }), el('span', { texto: p.nome })]));
      });
      c.appendChild(g);
    });
  }
  function criarObjeto(p) {
    if (p.importar) { U._aoImportar = function (rel) { if (rel) usarModelo(rel); }; S.importar('modelos'); return; }
    if (p.assets) { menuAssets(); return; }
    var o = { id: novoId(), nome: p.nome.split(' ')[0], x: Math.round(vista.x), y: Math.round(vista.y), rotacao: 0, escalaX: 1, escalaY: 1, camada: 1, componentes: [] };
    if (p.tag) o.tag = p.tag;
    if (eh3d()) { var al = V && V.ok ? V.orbita.alvo : { x: 0, z: 0 }; o.x = Math.round(al.x * 2) / 2; o.y = Math.round(al.z * 2) / 2; o.z = p.z == null ? 0.5 : p.z; if (comp({ componentes: [] }, 'x') === null && p.comps.some(function (k) { return k[0] === 'texto'; })) { var r3 = cena.resolucao || { largura: 640, altura: 360 }; o.x = r3.largura / 2; o.y = 40; o.z = 0; } }
    var nomes = {}; cena.objetos.forEach(function (x) { nomes[x.nome] = 1; });
    if (nomes[o.nome]) { var n = 2; while (nomes[o.nome + n]) n++; o.nome += n; }
    p.comps.forEach(function (k) {
      if (k[0] === 'script') { var arq = criarScript(o.nome.toLowerCase()); o.componentes.push({ tipo: 'script', arquivo: arq, nome: o.nome.toLowerCase() }); return; }
      o.componentes.push(novoComp(k[0], k[1]));
    });
    if (comp(o, 'tilemap')) { o.x = 0; o.y = 0; o.camada = 0; }
    cena.objetos.push(o);
    if (p.camera && eh3d()) { cena.camera3d = cena.camera3d || {}; if (!cena.camera3d.seguir) cena.camera3d.seguir = o.nome; }
    sel = o; mudou(); ferramentas(); gaveta('gInsp', true);
    if (V && V.ok && eh3d()) { V.sincronizar(); V.selecionar(o); }
  }
  /** Modelos 3D do projeto (modelos/*.glb...). */
  function menuAssets() {
    var l = S.buscar('glb,gltf,obj,fbx');
    U.folha('Assets 3D do projeto', function (c, fechar) {
      c.appendChild(el('div', { classe: 'item', aoclick: function () { fechar(); U._aoImportar = function (rel) { if (rel) usarModelo(rel); }; S.importar('modelos'); } }, [el('span', { html: icone('mais') }), el('div', { classe: 'tx' }, ['Importar modelo do celular', el('small', { texto: 'GLB recomendado (tudo em um arquivo). Tambem GLTF, OBJ (+MTL) e FBX' })])]));
      if (!l.length) c.appendChild(el('div', { classe: 'vazio', texto: 'Nenhum modelo ainda. Importe um .glb (ex.: do Mixamo, Sketchfab, Blender).' }));
      l.forEach(function (rel) {
        c.appendChild(el('div', { classe: 'item', aoclick: function () { fechar(); usarModelo(rel); } }, [el('span', { html: icone('cena') }), el('div', { classe: 'tx' }, [rel.split('/').pop(), el('small', { texto: rel })])]));
      });
    });
  }
  /** Pergunta como usar o modelo: personagem jogavel, objeto com colisao ou decoracao. */
  function usarModelo(rel) {
    var nome = rel.split('/').pop().replace(/\.[^.]+$/, '').replace(/[^\w]/g, '') || 'Modelo';
    U.menu('Usar ' + rel.split('/').pop(), [
      { icone: 'jogo', texto: 'Personagem jogavel', detalhe: 'Anda com o joystick, pula, corre e anima sozinho (parado/andar/correr/pular)', acao: function () {
        criarComModelo(nome, rel, [['modelo', { arquivo: rel, ajustarAltura: 1.8 }], ['colisor', { largura: 0.7, profundidade: 0.7, altura: 1.8 }], ['fisica', { atrito: 0.6 }], ['personagem', {}]], 0.9, true, 'jogador');
      } },
      { icone: 'usuario', texto: 'Personagem (NPC)', detalhe: 'Fica parado tocando uma animacao', acao: function () {
        criarComModelo(nome, rel, [['modelo', { arquivo: rel, ajustarAltura: 1.8 }], ['colisor', { largura: 0.7, profundidade: 0.7, altura: 1.8 }]], 0.9);
      } },
      { icone: 'cena', texto: 'Objeto com colisao', detalhe: 'Bate e da para subir em cima', acao: function () {
        criarComModelo(nome, rel, [['modelo', { arquivo: rel }], ['colisor', { largura: 1, profundidade: 1, altura: 1 }]], 0.5);
      } },
      { icone: 'imagem', texto: 'Decoracao (sem colisao)', acao: function () { criarComModelo(nome, rel, [['modelo', { arquivo: rel }]], 0); } }
    ]);
  }
  function criarComModelo(nome, rel, comps, z, jogavel, tag) {
    if (!eh3d()) { cena.dimensao = '3d'; S.prepararTres(); U.aviso('A cena virou 3D (three.js colocado no projeto)'); }
    var p = { nome: nome, ic: 'cena', z: z, comps: comps.map(function (k) { return k; }), camera: jogavel, tag: tag };
    if (jogavel) p.comps.push(['script', 'novo']);
    criarObjeto(p);
  }

  function criarScript(nome) {
    nome = String(nome).replace(/[^\w]/g, '') || 'script';
    var arq = 'scripts/' + nome + '.js';
    if (!S.existe(arq)) S.escrever(arq, "// Script \"" + nome + "\" (componente Script na cena)\nFlow.script('" + nome + "', {\n  iniciar: function (obj, jogo) {\n  },\n\n  atualizar: function (obj, jogo, dt) {\n    // ex.: obj.vx = Flow.entrada.eixoX * 200;\n  },\n\n  aoColidir: function (obj, outro, jogo) {\n  }\n});\n");
    return arq;
  }

  // ---------- hierarquia ----------
  function hier() {
    var c = document.getElementById('hier'); c.innerHTML = '';
    var acoes = el('div', { classe: 'acoes' });
    var dis = !sel;
    [['cima', 'Subir', function () { mover(-1); }], ['baixo', 'Descer', function () { mover(1); }], ['copiar', 'Duplicar', duplicar], ['olho', 'Ativar/desativar', function () { sel.ativo = sel.ativo === false; mudou(); }], ['lixeira', 'Apagar', apagar]].forEach(function (a) {
      var b = U.bt(a[0], a[2], a[1], 'peq'); if (dis) b.disabled = true; acoes.appendChild(b);
    });
    c.appendChild(acoes);
    if (!cena.objetos.length) c.appendChild(el('div', { classe: 'vazio', texto: 'Cena vazia. Toque em Objeto.' }));
    cena.objetos.forEach(function (o) {
      var tipos = (o.componentes || []).map(function (k) { return k.tipo; }).join(', ');
      c.appendChild(el('div', { classe: 'lista-it' + (o === sel ? ' sel' : ''), estilo: o.ativo === false ? 'opacity:.45' : '', aoclick: function () { selecionar(o); focar(o); } }, [
        el('span', { html: icone(comp(o, 'tilemap') ? 'tilemap' : comp(o, 'texto') ? 'texto' : comp(o, 'script') ? 'codigo' : 'sprite') }),
        el('div', { classe: 'nm' }, [o.nome, ' ', el('small', { texto: (o.tag ? '#' + o.tag + ' · ' : '') + tipos })])
      ]));
    });
  }
  function mover(d) { var l = cena.objetos, i = l.indexOf(sel), j = i + d; if (j < 0 || j >= l.length) return; l.splice(j, 0, l.splice(i, 1)[0]); mudou(); }
  function duplicar() { var c = U.copiar(sel); c.id = novoId(); c.nome = sel.nome + '2'; c.x += passoGrade; c.y += passoGrade; cena.objetos.splice(cena.objetos.indexOf(sel) + 1, 0, c); sel = c; mudou(); }
  function apagar() { cena.objetos.splice(cena.objetos.indexOf(sel), 1); sel = null; mudou(); ferramentas(); }
  function focar(o) { if (eh3d() && V && V.ok) { V.focar(o); return; } vista.x = o.x; vista.y = o.y; desenhar(); }
  function selecionar(o) { sel = o; if (V && V.ok && eh3d()) V.selecionar(o); hier(); insp(); ferramentas(); desenhar(); }

  // ---------- inspetor ----------
  function insp() {
    var c = document.getElementById('insp'); c.innerHTML = '';
    if (!sel) { document.getElementById('inspTit').textContent = 'Inspetor'; c.appendChild(el('div', { classe: 'vazio', texto: 'Toque num objeto da cena (ou na hierarquia).' })); return; }
    var o = sel;
    document.getElementById('inspTit').textContent = o.nome;
    c.appendChild(U.secao('Objeto', [
      C.texto('Nome', o.nome, function (v) {
        var cam = cena.camera || {};
        if (cam.seguir === o.nome) cam.seguir = v;
        o.nome = v; mudou();
      }),
      C.texto('Tag', o.tag, function (v) { if (v) o.tag = v; else delete o.tag; mudou(); }),
      C.bool('Ativo', o.ativo !== false, function (v) { if (v) delete o.ativo; else o.ativo = false; mudou(); }),
      C.numero('Camada (ordem)', o.camada || 0, function (v) { o.camada = v || 0; mudou(); })
    ], { icone: 'alvo' }));
    c.appendChild(U.secao('Transform', [
      C.xy('Posicao (x, y)', o.x || 0, o.y || 0, function (a, b) { o.x = a; o.y = b; mudou(); }),
      eh3d() ? C.numero('Altura z (m)', o.z || 0, function (v) { o.z = v || 0; mudou(); }) : null,
      C.numero('Rotacao (graus)', o.rotacao || 0, function (v) { o.rotacao = v || 0; mudou(); }),
      C.xy('Escala (x, y)', o.escalaX == null ? 1 : o.escalaX, o.escalaY == null ? 1 : o.escalaY, function (a, b) { o.escalaX = a; o.escalaY = b; mudou(); }),
      eh3d() ? C.numero('Escala z', o.escalaZ == null ? 1 : o.escalaZ, function (v) { o.escalaZ = v; mudou(); }) : null
    ].filter(Boolean), { icone: 'mover' }));
    (o.componentes || []).forEach(function (k, i) {
      var d = COMP[k.tipo] || { nome: k.tipo, ic: 'componente', campos: [] };
      var campos = d.campos.map(function (f) { return campo(k, f); });
      if (k.tipo === 'script') {
        campos.push(el('div', { classe: 'acoes' }, [
          el('button', { classe: 'botao vidro', texto: 'Editar script', aoclick: function () { if (!k.arquivo) { k.arquivo = criarScript(o.nome.toLowerCase()); k.nome = o.nome.toLowerCase().replace(/[^\w]/g, ''); mudou(); } salvarJa(); S.codigo(k.arquivo, 1); } }),
          el('button', { classe: 'botao vidro', texto: 'Novo script', aoclick: function () { U.pedir('Nome do script', o.nome.toLowerCase(), function (n) { n = String(n).replace(/[^\w]/g, ''); if (!n) return; k.arquivo = criarScript(n); k.nome = n; mudou(); S.codigo(k.arquivo, 1); }); } })
        ]));
      }
      if (k.tipo === 'tilemap') {
        campos.push(el('div', { classe: 'acoes' }, [
          el('button', { classe: 'botao vidro', texto: 'Pintar tiles', aoclick: function () { ferramenta = 'tile'; ferramentas(); gaveta('gInsp', false); } }),
          el('button', { classe: 'botao vidro', texto: 'Limpar', aoclick: function () { k.dados = k.dados.map(function () { return 0; }); mudou(); desenhar(); } })
        ]));
      }
      var extra = el('div', { classe: 'comp-acoes' }, [
        U.bt('cima', function () { if (i > 0) { o.componentes.splice(i - 1, 0, o.componentes.splice(i, 1)[0]); mudou(); } }, 'Subir', 'peq'),
        U.bt('lixeira', function () { o.componentes.splice(i, 1); mudou(); ferramentas(); }, 'Remover componente', 'peq')
      ]);
      c.appendChild(U.secao(d.nome, campos, { icone: d.ic, cor: d.cor, extra: extra }));
    });
    if (eh3d() && (comp(o, 'modelo') || comp(o, 'boneco'))) c.appendChild(secaoAnimacoes(o));
    c.appendChild(el('button', { classe: 'botao', estilo: 'margin:8px 6px;width:calc(100% - 12px)', texto: '+ Adicionar componente', aoclick: function () {
      U.menu('Componente', Object.keys(COMP).map(function (t) {
        return { icone: COMP[t].ic, texto: COMP[t].nome, acao: function () {
          if (t === 'script') { var n = o.nome.toLowerCase().replace(/[^\w]/g, '') || 'script'; o.componentes.push({ tipo: 'script', arquivo: criarScript(n), nome: n }); }
          else o.componentes.push(novoComp(t));
          mudou(); ferramentas();
        } };
      }));
    } }));
  }
  /** Previa das animacoes do modelo/boneco e informacoes do esqueleto. */
  function secaoAnimacoes(o) {
    var an = V && V.ok ? V.animador(o.id) : null, inf = V && V.ok ? V.info(o.id) : null;
    var corpo = [];
    if (!an) corpo.push(el('div', { classe: 'mini', texto: V && V.ok ? 'Carregando o modelo...' : 'A vista 3D nao esta disponivel neste aparelho.' }));
    else {
      var nOssos = inf && inf.modelo ? Flow.d3.contarOssos(inf.modelo) : 0, mapeados = Object.keys(an.ossos).length;
      corpo.push(el('div', { classe: 'mini', texto: 'Esqueleto: ' + nOssos + ' ossos, ' + mapeados + ' reconhecidos (humano)' + (an.clipes.length ? ' · ' + an.clipes.length + ' animacoes no arquivo' : '') + (an.temEsqueleto ? '' : ' · sem esqueleto humano: so as animacoes do arquivo') }));
      var g = el('div', { estilo: 'display:flex;flex-wrap:wrap;gap:6px;padding:4px 6px 8px' });
      an.nomes().forEach(function (n) {
        var doArquivo = an.clipes.some(function (c) { return c.name === n; });
        g.appendChild(el('button', { classe: 'botao vidro' + (an.nome === n ? ' on' : ''), estilo: 'padding:8px 12px;font-size:12px' + (an.nome === n ? ';border-color:var(--texto)' : ''), texto: (doArquivo ? '🎞 ' : '') + n, aoclick: function () { an.tocar(n, true); insp(); } }));
      });
      corpo.push(g);
      corpo.push(el('div', { classe: 'mini', texto: '🎞 = animacao do arquivo. As outras sao animacoes prontas aplicadas no esqueleto. No codigo: obj.tocarAnimacao("' + (an.nome || 'acenar') + '")' }));
      var k = comp(o, 'modelo') || comp(o, 'boneco');
      corpo.push(el('div', { classe: 'acoes' }, [
        el('button', { classe: 'botao vidro', texto: 'Usar "' + (an.nome || '') + '" como inicial', aoclick: function () { k.animacao = an.nome; mudou(); } }),
        el('button', { classe: 'botao vidro', texto: V.esqueletos ? 'Esconder esqueleto' : 'Mostrar esqueleto', aoclick: function () { V.mostrarEsqueletos(!V.esqueletos); insp(); } })
      ]));
    }
    return U.secao('Animacoes e esqueleto', corpo, { icone: 'play', cor: 'var(--rosa)' });
  }

  function campo(k, f) {
    var chave = f[0], tipo = f[1], rot = f[2];
    var set = function (v) {
      var velhoL = k.largura, velhoA = k.altura;
      if (v === '' || v == null) delete k[chave]; else k[chave] = v;
      if (k.tipo === 'tilemap' && (chave === 'largura' || chave === 'altura')) redimensionarTilemap(k, velhoL, velhoA);
      if (k.tipo === 'script' && chave === 'arquivo' && v && !k.nome) k.nome = v.replace(/^.*\//, '').replace(/\.js$/, '');
      mudou(); desenhar();
    };
    switch (tipo) {
      case 'num': return C.numero(rot, k[chave], set);
      case 'txt': return C.texto(rot, k[chave], set);
      case 'area': return C.area(rot, k[chave], set);
      case 'cor': return C.cor(rot, k[chave], set);
      case 'bool': return C.bool(rot, !!k[chave] || (chave === 'ativo' && k[chave] !== false), set);
      case 'esc': return C.escolha(rot, k[chave] || f[3][0], f[3], set);
      case 'json': return C.json(rot, k[chave], set);
      case 'arquivo': return C.arquivo(rot, k[chave], f[3], f[4], set);
      case 'anim': {
        var an = sel && V && V.ok ? V.animador(sel.id) : null;
        var nomes = an ? an.nomes() : Flow.d3.NOMES_PRESETS.slice();
        if (k[chave] && nomes.indexOf(k[chave]) < 0) nomes.unshift(k[chave]);
        return C.escolha(rot, k[chave] || '', [{ v: '', t: '(automatica)' }].concat(nomes.map(function (n) { return { v: n, t: n }; })), set);
      }
    }
    return C.texto(rot, k[chave], set);
  }
  function redimensionarTilemap(k, velhoL, velhoA) {
    var L = Math.max(1, k.largura | 0), A = Math.max(1, k.altura | 0);
    velhoL = Math.max(1, velhoL | 0); velhoA = Math.max(1, velhoA | 0);
    var antigos = k.dados || [], novos = [];
    for (var r = 0; r < A; r++) for (var c = 0; c < L; c++) novos.push(c < velhoL && r < velhoA ? (antigos[r * velhoL + c] | 0) : 0);
    k.largura = L; k.altura = A; k.dados = novos;
  }

  // ---------- desenho ----------
  function redimensionar() {
    if (V) V.redimensionar();
    dpr = Math.min(window.devicePixelRatio || 1, 2);
    cv.width = Math.round(cv.clientWidth * dpr); cv.height = Math.round(cv.clientHeight * dpr);
    desenhar();
  }
  function ajustarZoom() {
    if (eh3d()) { vista.zoom = Math.min(cv.clientWidth, cv.clientHeight - 140) / 24; passoGrade = 1; return; }
    var r = cena.resolucao || { largura: 360, altura: 640 };
    vista.zoom = Math.min(cv.clientWidth / r.largura, (cv.clientHeight - 140) / r.altura) * 0.92;
  }
  function telaParaMundo(sx, sy) { return { x: (sx - cv.clientWidth / 2) / vista.zoom + vista.x, y: (sy - cv.clientHeight / 2) / vista.zoom + vista.y }; }
  function mundoParaTela(x, y) { return { x: (x - vista.x) * vista.zoom + cv.clientWidth / 2, y: (y - vista.y) * vista.zoom + cv.clientHeight / 2 }; }
  function caixa(o) {
    if (eh3d() && comp(o, 'malha')) {
      var m = comp(o, 'malha'), w = (m.largura || 1) * Math.abs(o.escalaX == null ? 1 : o.escalaX), d = (m.forma === 'plano' ? (m.profundidade || 10) : (m.profundidade || (m.forma === 'esfera' ? m.largura : 1) || 1)) * Math.abs(o.escalaY == null ? 1 : o.escalaY);
      return { l: o.x - w / 2, t: o.y - d / 2, r: o.x + w / 2, b: o.y + d / 2 };
    }
    var tm = comp(o, 'tilemap');
    if (tm) { var ts = tm.tamanho || 32; return { l: o.x, t: o.y, r: o.x + (tm.largura || 1) * ts, b: o.y + (tm.altura || 1) * ts }; }
    var s = comp(o, 'sprite') || comp(o, 'animacao'), col = comp(o, 'colisor'), tx = comp(o, 'texto');
    var w = 32, h = 32;
    if (s) { w = s.largura || 32; h = s.altura || 32; }
    else if (col) { w = col.forma === 'circulo' ? (col.raio || 16) * 2 : col.largura || 32; h = col.forma === 'circulo' ? w : col.altura || 32; }
    else if (tx) { w = Math.max(40, String(tx.texto || '').length * (tx.tamanho || 20) * 0.55); h = (tx.tamanho || 20) * 1.3; }
    w *= Math.abs(o.escalaX == null ? 1 : o.escalaX); h *= Math.abs(o.escalaY == null ? 1 : o.escalaY);
    return { l: o.x - w / 2, t: o.y - h / 2, r: o.x + w / 2, b: o.y + h / 2 };
  }
  var tempo0 = Date.now();
  var V = null;
  function iniciarVista3D() {
    if (V || !window.Vista3D || !window.THREE) return;
    V = new Vista3D({
      pai: document.getElementById('palco'), base: S.url(''),
      cena: function () { return cena; }, sel: function () { return sel; }, grade: function () { return grade; },
      aoTocar: function (id) {
        var o = id ? cena.objetos.filter(function (x) { return x.id === id; })[0] : null;
        if (o && o === sel) gaveta('gInsp', true);
        selecionar(o || null);
      },
      aoMover: function (o, fim) { if (fim) mudou(); else infoVista(); },
      aoCarregar: function (o) { if (o === sel) insp(); },
      erro: function (m) { U.aviso(m); }
    });
    V.encaixe(encaixe);
  }
  function infoVista() {
    document.getElementById('info').textContent = (sel ? sel.nome + '  x ' + r1(sel.x || 0) + '  y ' + r1(sel.y || 0) + '  z ' + r1(sel.z || 0) + (sel.rotacao ? '  ' + Math.round(sel.rotacao) + '°' : '') : cena.objetos.length + ' objetos') + '   3D';
  }
  function desenhar() {
    if (eh3d()) iniciarVista3D();
    if (eh3d() && V && V.ok) {
      cv.style.display = 'none';
      if (!V.visivel) { V.mostrar(true); }
      V.sincronizar();
      var it = sel && V.objs[sel.id];
      if (V.modoAtual !== 'nenhum' && it && V.tc.object !== it.obj) V.selecionar(sel);
      if (!sel && V.tc.object) V.tc.detach();
      V.desenhar();
      if (!V.arrastando) infoVista();
      return;
    }
    if (V) V.mostrar(false);
    cv.style.display = 'block';
    var w = cv.width, h = cv.height, c = ctx;
    c.setTransform(1, 0, 0, 1, 0, 0);
    c.fillStyle = '#07051a'; c.fillRect(0, 0, w, h);
    var z = vista.zoom * dpr;
    c.setTransform(z, 0, 0, z, w / 2 - vista.x * z, h / 2 - vista.y * z);
    // area da camera (resolucao)
    var r = cena.resolucao || { largura: 360, altura: 640 }, cam = cena.camera || {};
    var cx = cam.x == null ? r.largura / 2 : cam.x, cy = cam.y == null ? r.altura / 2 : cam.y, cz = cam.zoom || 1;
    c.fillStyle = cena.fundo || '#101018';
    c.fillRect(cx - r.largura / 2 / cz, cy - r.altura / 2 / cz, r.largura / cz, r.altura / cz);
    // grade
    if (grade) {
      var p0 = telaParaMundo(0, 0), p1 = telaParaMundo(cv.clientWidth, cv.clientHeight);
      var passo = passoGrade; while (passo * vista.zoom < 8) passo *= 2;
      c.lineWidth = 1 / z; c.strokeStyle = 'rgba(255,255,255,.06)';
      c.beginPath();
      for (var gx = Math.floor(p0.x / passo) * passo; gx < p1.x; gx += passo) { c.moveTo(gx, p0.y); c.lineTo(gx, p1.y); }
      for (var gy = Math.floor(p0.y / passo) * passo; gy < p1.y; gy += passo) { c.moveTo(p0.x, gy); c.lineTo(p1.x, gy); }
      c.stroke();
      c.strokeStyle = 'rgba(255,255,255,.18)'; c.beginPath(); c.moveTo(0, p0.y); c.lineTo(0, p1.y); c.moveTo(p0.x, 0); c.lineTo(p1.x, 0); c.stroke();
    }
    c.imageSmoothingEnabled = !cena.pixelado;
    var t = (Date.now() - tempo0) / 1000;
    if (eh3d()) { desenhar3d(c, z); return; }
    var objs = cena.objetos.slice().sort(function (a, b) { return (a.camada || 0) - (b.camada || 0); });
    objs.forEach(function (o) {
      c.save();
      if (o.ativo === false) c.globalAlpha = 0.35;
      try { Flow.jogo.desenharObjeto(c, o, t); } catch (e) { }
      var pt = comp(o, 'particulas');
      if (pt) { c.fillStyle = pt.cor || '#fc0'; for (var i = 0; i < 8; i++) { var a = i / 8 * Math.PI * 2 + t; c.globalAlpha = .5; c.fillRect(o.x + Math.cos(a) * 14 - 2, o.y + Math.sin(a) * 14 - 2, 4, 4); } c.globalAlpha = 1; }
      if (comp(o, 'som') && !comp(o, 'sprite')) { c.fillStyle = 'rgba(79,195,247,.8)'; c.font = (16 / vista.zoom) + 'px sans-serif'; c.fillText('♪', o.x - 5 / vista.zoom, o.y + 5 / vista.zoom); }
      if (!o.componentes.length) { c.strokeStyle = 'rgba(255,255,255,.5)'; c.lineWidth = 1 / z; c.beginPath(); c.arc(o.x, o.y, 6 / vista.zoom, 0, 7); c.stroke(); }
      c.restore();
      if (verColisores) desenharColisor(c, o, z);
    });
    // moldura da camera
    c.lineWidth = 2 / z; c.strokeStyle = 'rgba(139,124,255,.85)'; c.setLineDash([8 / z, 6 / z]);
    c.strokeRect(cx - r.largura / 2 / cz, cy - r.altura / 2 / cz, r.largura / cz, r.altura / cz);
    c.setLineDash([]);
    // selecao e gizmo
    if (sel) {
      var b = caixa(sel);
      c.lineWidth = 2 / z; c.strokeStyle = '#8B7CFF';
      c.save();
      if (!comp(sel, 'tilemap') && sel.rotacao) { c.translate(sel.x, sel.y); c.rotate(sel.rotacao * RAD); c.translate(-sel.x, -sel.y); }
      c.strokeRect(b.l, b.t, b.r - b.l, b.b - b.t);
      c.restore();
      var g = gizmo();
      c.fillStyle = '#fff'; c.strokeStyle = '#8B7CFF';
      if (ferramenta === 'girar') { c.beginPath(); c.moveTo(sel.x, sel.y); c.lineTo(g.rot.x, g.rot.y); c.stroke(); circulo(c, g.rot.x, g.rot.y, 9 / vista.zoom); }
      if (ferramenta === 'escalar') circulo(c, g.esc.x, g.esc.y, 9 / vista.zoom);
      if (ferramenta === 'mover') {
        c.strokeStyle = '#FF5C7A'; seta(c, sel.x, sel.y, sel.x + 40 / vista.zoom, sel.y, z);
        c.strokeStyle = '#5BE3A5'; seta(c, sel.x, sel.y, sel.x, sel.y - 40 / vista.zoom, z);
      }
    }
    var inf = document.getElementById('info');
    inf.textContent = (sel ? sel.nome + '  x ' + Math.round(sel.x) + '  y ' + Math.round(sel.y) + (sel.rotacao ? '  ' + Math.round(sel.rotacao) + '°' : '') : cena.objetos.length + ' objetos') + '   zoom ' + Math.round(vista.zoom * 100) + '%';
  }
  /** Cena 3D vista de cima: x para a direita, y para baixo (frente), cor da malha; mais alto por cima. */
  function desenhar3d(c, z) {
    var objs = cena.objetos.slice().sort(function (a, b) { return (a.z || 0) + alturaDe(a) / 2 - ((b.z || 0) + alturaDe(b) / 2); });
    objs.forEach(function (o) {
      var m = comp(o, 'malha'), b = caixa(o);
      c.save();
      if (o.ativo === false) c.globalAlpha = 0.35;
      if (m) {
        c.translate(o.x, o.y); c.rotate((o.rotacao || 0) * RAD); c.translate(-o.x, -o.y);
        c.fillStyle = m.cor || '#8b7cff';
        var topo = Math.max(0.45, Math.min(1, 0.6 + ((o.z || 0) + alturaDe(o) / 2) * 0.08));
        c.globalAlpha *= topo;
        if (m.forma === 'esfera' || m.forma === 'cilindro') { c.beginPath(); c.ellipse(o.x, o.y, (b.r - b.l) / 2, (b.b - b.t) / 2, 0, 0, Math.PI * 2); c.fill(); }
        else c.fillRect(b.l, b.t, b.r - b.l, b.b - b.t);
        c.globalAlpha = o.ativo === false ? 0.35 : 1;
        c.lineWidth = 1 / z; c.strokeStyle = 'rgba(0,0,0,.5)';
        if (m.forma === 'esfera' || m.forma === 'cilindro') c.stroke(); else c.strokeRect(b.l, b.t, b.r - b.l, b.b - b.t);
      } else if (comp(o, 'texto')) {
        c.restore(); return;
      } else { c.strokeStyle = 'rgba(255,255,255,.6)'; c.lineWidth = 1 / z; c.beginPath(); c.arc(o.x, o.y, 0.3, 0, 7); c.stroke(); }
      c.restore();
      c.fillStyle = 'rgba(255,255,255,.75)'; c.font = (11 / vista.zoom) + 'px sans-serif'; c.textAlign = 'center';
      c.fillText(o.nome + ' · z ' + (Math.round((o.z || 0) * 10) / 10), o.x, b.b + 13 / vista.zoom);
    });
    var c3 = cena.camera3d || {}, alvo = c3.seguir ? cena.objetos.filter(function (o) { return o.nome === c3.seguir; })[0] : null;
    if (alvo) { c.strokeStyle = 'rgba(255,255,255,.7)'; c.lineWidth = 1.5 / z; c.beginPath(); c.moveTo(alvo.x, alvo.y); c.lineTo(alvo.x, alvo.y + (c3.distancia || 9)); c.stroke(); c.fillStyle = '#fff'; c.font = (16 / vista.zoom) + 'px sans-serif'; c.fillText('🎥', alvo.x, alvo.y + (c3.distancia || 9)); }
    if (sel && !comp(sel, 'texto')) {
      var bs = caixa(sel);
      c.lineWidth = 2.5 / z; c.strokeStyle = '#ffffff';
      c.save(); c.translate(sel.x, sel.y); c.rotate((sel.rotacao || 0) * RAD); c.translate(-sel.x, -sel.y);
      c.strokeRect(bs.l, bs.t, bs.r - bs.l, bs.b - bs.t); c.restore();
      var g = gizmo(); c.fillStyle = '#fff'; c.strokeStyle = '#000';
      if (ferramenta === 'girar') circulo(c, g.rot.x, g.rot.y, 9 / vista.zoom);
      if (ferramenta === 'escalar') circulo(c, g.esc.x, g.esc.y, 9 / vista.zoom);
    }
    document.getElementById('info').textContent = (sel ? sel.nome + '  x ' + r1(sel.x) + '  y ' + r1(sel.y) + '  z ' + r1(sel.z || 0) : cena.objetos.length + ' objetos') + '   3D (vista de cima, metros)';
  }
  function r1(v) { return Math.round(v * 100) / 100; }
  function alturaDe(o) { var m = comp(o, 'malha'); return m ? (m.altura || 1) : 0; }

  function circulo(c, x, y, r) { c.beginPath(); c.arc(x, y, r, 0, Math.PI * 2); c.fill(); c.stroke(); }
  function seta(c, x1, y1, x2, y2, z) { c.lineWidth = 3 / z; c.beginPath(); c.moveTo(x1, y1); c.lineTo(x2, y2); c.stroke(); }
  function desenharColisor(c, o, z) {
    var k = comp(o, 'colisor'); if (!k) return;
    var sx = Math.abs(o.escalaX == null ? 1 : o.escalaX), sy = Math.abs(o.escalaY == null ? 1 : o.escalaY);
    var s = comp(o, 'sprite');
    var x = o.x + (k.deslocX || 0) * sx, y = o.y + (k.deslocY || 0) * sy;
    c.lineWidth = 1.5 / z; c.strokeStyle = k.gatilho ? 'rgba(255,200,87,.9)' : 'rgba(91,227,165,.9)';
    if (k.forma === 'circulo') { var r = (k.raio || (s ? Math.min(s.largura || 32, s.altura || 32) / 2 : 16)) * Math.max(sx, sy); c.beginPath(); c.arc(x, y, r, 0, Math.PI * 2); c.stroke(); }
    else { var w = (k.largura || (s ? s.largura : 32) || 32) * sx, h = (k.altura || (s ? s.altura : 32) || 32) * sy; c.strokeRect(x - w / 2, y - h / 2, w, h); }
  }
  function gizmo() {
    var b = caixa(sel);
    var raio = (b.b - b.t) / 2 + 30 / vista.zoom, a = ((sel.rotacao || 0) - 90) * RAD;
    return { rot: { x: sel.x + Math.cos(a) * raio, y: sel.y + Math.sin(a) * raio }, esc: { x: b.r, y: b.b } };
  }
  function lacoDesenho() {
    if (modo === 'design') desenhar();
    if (eh3d() && V && V.ok) requestAnimationFrame(lacoDesenho);
    else setTimeout(function () { requestAnimationFrame(lacoDesenho); }, 120);
  }

  // ---------- toque ----------
  var toques = {}, gesto = null;
  function pos(e) { var r = cv.getBoundingClientRect(); return { x: e.clientX - r.left, y: e.clientY - r.top }; }
  function achar(m) {
    var objs = cena.objetos.slice().sort(eh3d()
      ? function (a, b) { return ((b.z || 0) + alturaDe(b) / 2) - ((a.z || 0) + alturaDe(a) / 2); }
      : function (a, b) { return (b.camada || 0) - (a.camada || 0); });
    for (var i = 0; i < objs.length; i++) {
      var o = objs[i], b = caixa(o);
      var min = 14 / vista.zoom;
      if (b.r - b.l < min) { b.l = o.x - min / 2; b.r = o.x + min / 2; }
      if (b.b - b.t < min) { b.t = o.y - min / 2; b.b = o.y + min / 2; }
      if (comp(o, 'tilemap') && o !== sel) continue; // tilemap so pela hierarquia ou se ja selecionado
      if (eh3d() && comp(o, 'texto') && !comp(o, 'malha')) continue;
      if (m.x >= b.l && m.x <= b.r && m.y >= b.t && m.y <= b.b) return o;
    }
    for (var j = 0; j < objs.length; j++) { var t = objs[j]; if (!comp(t, 'tilemap')) continue; var bb = caixa(t); if (m.x >= bb.l && m.x <= bb.r && m.y >= bb.t && m.y <= bb.b) return t; }
    return null;
  }
  function encaixar(v) { var p = eh3d() ? 0.5 : passoGrade; return encaixe ? Math.round(v / p) * p : Math.round(v * 100) / 100; }
  function pintar(m) {
    var tm = comp(sel, 'tilemap'); if (!tm) return;
    var ts = tm.tamanho || 32, c = Math.floor((m.x - sel.x) / ts), r = Math.floor((m.y - sel.y) / ts);
    if (c < 0 || r < 0 || c >= tm.largura || r >= tm.altura) return;
    var i = r * tm.largura + c;
    var v = ferramenta === 'apagarTile' ? 0 : tileAtual;
    if (!tm.dados) tm.dados = [];
    while (tm.dados.length < tm.largura * tm.altura) tm.dados.push(0);
    if (tm.dados[i] !== v) { tm.dados[i] = v; gesto.pintou = true; desenhar(); }
  }
  cv.addEventListener('pointerdown', function (e) {
    cv.setPointerCapture(e.pointerId);
    var p = pos(e);
    toques[e.pointerId] = p;
    var ids = Object.keys(toques);
    if (ids.length === 2) {
      var a = toques[ids[0]], b = toques[ids[1]];
      gesto = { tipo: 'pinca', d: Math.hypot(a.x - b.x, a.y - b.y), zoom: vista.zoom, meio: { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 }, vx: vista.x, vy: vista.y };
      return;
    }
    var m = telaParaMundo(p.x, p.y);
    if (sel && (ferramenta === 'tile' || ferramenta === 'apagarTile') && comp(sel, 'tilemap')) { gesto = { tipo: 'tile' }; pintar(m); return; }
    if (sel && ferramenta === 'girar') { var g = gizmo(); if (Math.hypot(m.x - g.rot.x, m.y - g.rot.y) < 22 / vista.zoom) { gesto = { tipo: 'girar' }; return; } }
    if (sel && ferramenta === 'escalar') { var g2 = gizmo(); if (Math.hypot(m.x - g2.esc.x, m.y - g2.esc.y) < 22 / vista.zoom) { gesto = { tipo: 'escalar', ex: sel.escalaX == null ? 1 : sel.escalaX, ey: sel.escalaY == null ? 1 : sel.escalaY, b: caixa(sel) }; return; } }
    var o = ferramenta === 'mao' ? null : achar(m);
    if (o) {
      if (o !== sel) selecionar(o);
      gesto = { tipo: 'mover', dx: m.x - o.x, dy: m.y - o.y, ini: p, moveu: false };
    } else gesto = { tipo: 'vista', ini: p, vx: vista.x, vy: vista.y, moveu: false };
  });
  cv.addEventListener('pointermove', function (e) {
    if (!toques[e.pointerId] || !gesto) return;
    var p = pos(e);
    toques[e.pointerId] = p;
    var ids = Object.keys(toques);
    if (gesto.tipo === 'pinca' && ids.length >= 2) {
      var a = toques[ids[0]], b = toques[ids[1]];
      var d = Math.hypot(a.x - b.x, a.y - b.y);
      vista.zoom = Math.max(0.1, Math.min(8, gesto.zoom * d / gesto.d));
      var meio = { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 };
      vista.x = gesto.vx - (meio.x - gesto.meio.x) / vista.zoom;
      vista.y = gesto.vy - (meio.y - gesto.meio.y) / vista.zoom;
      desenhar(); return;
    }
    var m = telaParaMundo(p.x, p.y);
    if (gesto.tipo === 'tile') pintar(m);
    else if (gesto.tipo === 'vista') {
      vista.x = gesto.vx - (p.x - gesto.ini.x) / vista.zoom;
      vista.y = gesto.vy - (p.y - gesto.ini.y) / vista.zoom;
      if (Math.abs(p.x - gesto.ini.x) + Math.abs(p.y - gesto.ini.y) > 6) gesto.moveu = true;
      desenhar();
    } else if (gesto.tipo === 'mover') {
      if (!gesto.moveu && Math.abs(p.x - gesto.ini.x) + Math.abs(p.y - gesto.ini.y) < 6) return;
      gesto.moveu = true;
      sel.x = encaixar(m.x - gesto.dx); sel.y = encaixar(m.y - gesto.dy);
      desenhar();
    } else if (gesto.tipo === 'girar') {
      var ang = Math.atan2(m.y - sel.y, m.x - sel.x) / RAD + 90;
      sel.rotacao = encaixe ? Math.round(ang / 15) * 15 : Math.round(ang);
      desenhar();
    } else if (gesto.tipo === 'escalar') {
      var b0 = gesto.b, w0 = (b0.r - b0.l) / 2 || 1, h0 = (b0.b - b0.t) / 2 || 1;
      var fx = (m.x - sel.x) / w0, fy = (m.y - sel.y) / h0;
      sel.escalaX = Math.round(gesto.ex * fx * 20) / 20 || 0.05;
      sel.escalaY = Math.round(gesto.ey * fy * 20) / 20 || 0.05;
      desenhar();
    }
  });
  function soltar(e) {
    delete toques[e.pointerId];
    if (!gesto) return;
    var g = gesto;
    if (Object.keys(toques).length === 0) gesto = null;
    if (g.tipo === 'vista' && !g.moveu) { sel = null; hier(); insp(); ferramentas(); desenhar(); }
    if ((g.tipo === 'mover' && g.moveu) || g.tipo === 'girar' || g.tipo === 'escalar' || (g.tipo === 'tile' && g.pintou)) mudou();
    if (g.tipo === 'mover' && !g.moveu && sel) { gaveta('gInsp', true); }
  }
  cv.addEventListener('pointerup', soltar);
  cv.addEventListener('pointercancel', soltar);
  cv.addEventListener('wheel', function (e) { vista.zoom = Math.max(0.1, Math.min(8, vista.zoom * (e.deltaY < 0 ? 1.1 : 0.9))); desenhar(); e.preventDefault(); }, { passive: false });

  function tudo() { topo(); ferramentas(); hier(); insp(); desenhar(); }

  // ---------- ganchos ----------
  Editor.voltar = function () { if (Editor._voltarBase()) return true; salvarJa(); return false; };
  Editor.salvarJa = function () { salvarJa(); };
  Editor.aoVoltarAoEditor = function () { var n = S.ler(arquivo); if (n != null && n !== texto) aplicarTexto(n, true); desenhar(); };
  Editor._estado = function () { return { cena: cena, sel: sel, arquivo: arquivo, vista: vista }; };
  Editor._api = { vista: function () { return V; }, criarObjeto: criarObjeto, PRESETS: PRESETS, selecionar: selecionar, mundoParaTela: mundoParaTela, definirFerramenta: function (f) { ferramenta = f; ferramentas(); } };

  ec = new EditorCodigo(document.getElementById('codigoArea'), {
    linguagem: 'json', espera: 600,
    aoMudar: function (t) { if (t === texto) return; if (aplicarTexto(t, false)) { salvarJa(); hist.marcar(); desenhar(); } else { texto = t; salvarJa(); } }
  });
  base();
  abrir(arquivoInicial());
  redimensionar();
  ajustarZoom();
  desenhar();
  window.addEventListener('resize', redimensionar);
  lacoDesenho();
})();
