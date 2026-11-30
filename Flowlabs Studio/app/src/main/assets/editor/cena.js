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
  // comportamentos prontos (Flow.comportamentos no motor): nome e campos de cada um
  var COMPORT = {
    girar: ['Girar sem parar', [['velocidade', 'num', 'Graus por segundo']]],
    flutuar: ['Flutuar (sobe e desce)', [['velocidade', 'num', 'Velocidade'], ['amplitude', 'num', 'Amplitude']]],
    patrulha: ['Patrulha (vai e volta)', [['eixo', 'esc', 'Eixo', ['x', 'y']], ['distancia', 'num', 'Distancia'], ['velocidade', 'num', 'Velocidade']]],
    seguir: ['Seguir um alvo', [['alvo', 'obj', 'Alvo'], ['velocidade', 'num', 'Velocidade'], ['distanciaMin', 'num', 'Para a esta distancia'], ['distanciaMax', 'num', 'Enxerga ate (distancia)']]],
    projetil: ['Projetil (tiro)', [['velocidade', 'num', 'Velocidade'], ['vida', 'num', 'Vida (s)'], ['destruirAoBater', 'bool', 'Some ao bater'], ['tagAlvo', 'txt', 'Tag do alvo']]],
    oitoDirecoes: ['Andar em 8 direcoes (top-down)', [['velocidade', 'num', 'Velocidade'], ['girar', 'bool', 'Virar para onde anda']]],
    plataforma: ['Controle de plataforma (2D)', [['velocidade', 'num', 'Velocidade'], ['pulo', 'num', 'Forca do pulo'], ['botao', 'txt', 'Botao de pulo']]],
    piscar: ['Piscar (aparece e some)', [['intervalo', 'num', 'Intervalo (s)'], ['duracao', 'num', 'Duracao (s)']]],
    arrastar: ['Arrastar com o dedo', []],
    destruirFora: ['Destruir ao sair da tela', [['margem', 'num', 'Margem']]],
    coletavel: ['Coletavel (moeda, item)', [['tagColetor', 'txt', 'Quem coleta (tag)'], ['variavel', 'txt', 'Variavel (ex.: pontos)'], ['valor', 'num', 'Valor'], ['som', 'arquivo', 'Som', 'mp3,ogg,wav,m4a', 'sons']]],
    perigo: ['Perigo (machuca)', [['tagAlvo', 'txt', 'Tag do alvo'], ['acao', 'esc', 'Ao tocar', ['reiniciar', 'destruir']]]],
    gerador: ['Gerador (cria copias)', [['objeto', 'obj', 'Objeto modelo'], ['intervalo', 'num', 'Intervalo (s)'], ['espalhar', 'num', 'Espalhar']]],
    porta: ['Porta / ir para outra cena', [['tagAlvo', 'txt', 'Tag de quem entra'], ['cena', 'cena', 'Ir para a cena'], ['mensagem', 'txt', 'Ou mostrar mensagem']]],
    cameraSegue: ['Camera segue este objeto', []]
  };
  var ESTILOS = (Flow.d3 && Flow.d3.ESTILOS_TERRENO) || { colinas: 'Colinas' };
  COMP.terreno = { nome: 'Terreno', ic: 'montanha', cor: 'var(--verde)', padrao: { tamanho: 60, resolucao: 48, estilo: 'colinas', semente: 1, alturaMax: 8, agua: true, nivelAgua: 0.18, facetado: true }, campos: [
    ['estilo', 'esc', 'Estilo', Object.keys(ESTILOS).map(function (k) { return { v: k, t: ESTILOS[k] }; })], ['semente', 'num', 'Semente (muda o formato)'], ['alturaMax', 'num', 'Altura maxima (m)'],
    ['tamanho', 'num', 'Tamanho (m)'], ['resolucao', 'num', 'Detalhe (4 a 160)'], ['agua', 'bool', 'Agua'], ['nivelAgua', 'num', 'Nivel da agua (0 a 1)'], ['facetado', 'bool', 'Visual low-poly'], ['cores', 'json', 'Cores {agua, areia, grama, rocha, neve}']] };
  COMP.luz = { nome: 'Luz', ic: 'luz', cor: 'var(--amarelo)', padrao: { luz: 'ponto', cor: '#ffffff', intensidade: 1, alcance: 12 }, campos: [
    ['luz', 'esc', 'Tipo', [{ v: 'ponto', t: 'Lampada (ponto)' }, { v: 'spot', t: 'Holofote (spot)' }, { v: 'direcional', t: 'Sol (direcional)' }, { v: 'ambiente', t: 'Ambiente' }, { v: 'ceu', t: 'Ceu (hemisferio)' }]],
    ['cor', 'cor', 'Cor'], ['intensidade', 'num', 'Intensidade'], ['alcance', 'num', 'Alcance (m)'], ['angulo', 'num', 'Abertura do holofote (graus)'], ['corChao', 'cor', 'Cor do chao (ceu)'], ['sombras', 'bool', 'Faz sombra']] };
  COMP.comportamento = { nome: 'Comportamento', ic: 'raio', cor: 'var(--roxo)', padrao: { preset: 'girar' }, campos: [] };

  // presets do "Novo objeto", separados por grupo (como o menu GameObject da Unity)
  var PRESETS = [
    { g: 'Basico', nome: 'Objeto vazio', ic: 'alvo', comps: [] },
    { g: 'Basico', nome: 'Sprite', ic: 'sprite', comps: [['sprite']] },
    { g: 'Personagens', nome: 'Jogador plataforma', ic: 'jogo', tag: 'jogador', comps: [['sprite', { cor: '#FFC857', largura: 26, altura: 34, raio: 6 }], ['colisor', { largura: 24, altura: 34 }], ['fisica'], ['script', 'plataforma']] },
    { g: 'Personagens', nome: 'Jogador top-down', ic: 'joystick', tag: 'jogador', comps: [['sprite', { cor: '#7fd3ff', largura: 28, altura: 28, raio: 14 }], ['colisor', { forma: 'circulo', raio: 14 }], ['fisica', { gravidade: 0, atrito: 0 }], ['comportamento', { preset: 'oitoDirecoes', velocidade: 180, girar: false }]] },
    { g: 'Personagens', nome: 'Inimigo patrulha', ic: 'usuario', tag: 'inimigo', comps: [['sprite', { cor: '#FF5C7A', largura: 28, altura: 28, raio: 6 }], ['colisor', { largura: 28, altura: 28 }], ['fisica'], ['comportamento', { preset: 'patrulha', eixo: 'x', distancia: 120, velocidade: 60 }], ['comportamento', { preset: 'perigo', tagAlvo: 'jogador' }]] },
    { g: 'Mundo', nome: 'Plataforma', ic: 'tela', comps: [['sprite', { cor: '#5BE3A5', largura: 160, altura: 24 }], ['colisor', { largura: 160, altura: 24 }]] },
    { g: 'Mundo', nome: 'Plataforma movel', ic: 'mover', comps: [['sprite', { cor: '#8B7CFF', largura: 110, altura: 20 }], ['colisor', { largura: 110, altura: 20 }], ['comportamento', { preset: 'patrulha', eixo: 'x', distancia: 100, velocidade: 50 }]] },
    { g: 'Mundo', nome: 'Tilemap', ic: 'tilemap', comps: [['tilemap']] },
    { g: 'Logica', nome: 'Moeda', ic: 'moeda', comps: [['sprite', { forma: 'circulo', cor: '#FFD84D', largura: 18, altura: 18 }], ['colisor', { forma: 'circulo', raio: 10, gatilho: true }], ['comportamento', { preset: 'coletavel', variavel: 'pontos', valor: 1 }], ['comportamento', { preset: 'flutuar' }]] },
    { g: 'Logica', nome: 'Espinho (perigo)', ic: 'raio', tag: 'perigo', comps: [['sprite', { forma: 'triangulo', cor: '#FF5C7A', largura: 30, altura: 22 }], ['colisor', { largura: 26, altura: 18, gatilho: true }], ['comportamento', { preset: 'perigo' }]] },
    { g: 'Logica', nome: 'Porta (outra cena)', ic: 'porta', comps: [['sprite', { cor: '#3B2F7A', largura: 34, altura: 52, raio: 4 }], ['colisor', { largura: 34, altura: 52, gatilho: true }], ['comportamento', { preset: 'porta', mensagem: 'Fase completa!' }]] },
    { g: 'Logica', nome: 'Gatilho', ic: 'check', comps: [['colisor', { largura: 64, altura: 64, gatilho: true }], ['script', 'vazio']] },
    { g: 'Logica', nome: 'Gerador', ic: 'mais', comps: [['comportamento', { preset: 'gerador', intervalo: 2, espalhar: 40 }]] },
    { g: 'Interface e efeitos', nome: 'Texto / HUD', ic: 'texto', comps: [['texto', { fixoNaTela: true }]] },
    { g: 'Interface e efeitos', nome: 'Particulas', ic: 'estrela', comps: [['particulas']] },
    { g: 'Interface e efeitos', nome: 'Som / musica', ic: 'som', comps: [['som']] }
  ];

  var PRESETS3D = [
    { g: 'Personagens', nome: 'Boneco jogavel', ic: 'jogo', tag: 'jogador', z: 0.9, camera: true, comps: [['boneco', {}], ['colisor', { largura: 0.7, profundidade: 0.7, altura: 1.8 }], ['fisica', { atrito: 0.6 }], ['personagem', { animAuto: true }], ['script', 'jogador3d']] },
    { g: 'Personagens', nome: 'NPC parado', ic: 'usuario', z: 0.9, comps: [['boneco', { corRoupa: '#7fd3ff', animacao: 'acenar' }], ['colisor', { largura: 0.7, profundidade: 0.7, altura: 1.8 }]] },
    { g: 'Personagens', nome: 'NPC que segue', ic: 'usuario', z: 0.9, comps: [['boneco', { corRoupa: '#5BE3A5', animacao: 'andar' }], ['colisor', { largura: 0.7, profundidade: 0.7, altura: 1.8 }], ['fisica'], ['comportamento', { preset: 'seguir', alvo: '@jogador', velocidade: 2, distanciaMin: 2 }]] },
    { g: 'Personagens', nome: 'Inimigo 3D', ic: 'raio', tag: 'inimigo', z: 0.9, comps: [['boneco', { corRoupa: '#FF5C7A', corCalca: '#222', animacao: 'andar' }], ['colisor', { largura: 0.7, profundidade: 0.7, altura: 1.8 }], ['fisica'], ['comportamento', { preset: 'seguir', alvo: '@jogador', velocidade: 2.5, distanciaMax: 12 }], ['comportamento', { preset: 'perigo' }]] },
    { g: 'Personagens', nome: 'Importar modelo 3D', ic: 'importar', importar: true, comps: [] },
    { g: 'Personagens', nome: 'Modelos do projeto', ic: 'pasta', assets: true, comps: [] },
    { g: 'Formas', nome: 'Cubo', ic: 'cena', z: 0.5, comps: [['malha', { forma: 'cubo', cor: '#e8e8e8' }], ['colisor', {}]] },
    { g: 'Formas', nome: 'Esfera', ic: 'alvo', z: 0.5, comps: [['malha', { forma: 'esfera', cor: '#7fd3ff' }], ['colisor', {}]] },
    { g: 'Formas', nome: 'Cilindro', ic: 'camadas', z: 0.5, comps: [['malha', { forma: 'cilindro', cor: '#bdbdbd' }], ['colisor', {}]] },
    { g: 'Formas', nome: 'Chao', ic: 'tilemap', z: -0.25, comps: [['malha', { forma: 'cubo', cor: '#2b2b33', largura: 20, profundidade: 20, altura: 0.5 }], ['colisor', {}]] },
    { g: 'Formas', nome: 'Jogador cubo', ic: 'mao', tag: 'jogador', z: 1, comps: [['malha', { forma: 'cubo', cor: '#ffffff', largura: 0.9, profundidade: 0.9, altura: 1.6 }], ['colisor', {}], ['fisica', { atrito: 0.6 }], ['script', 'vazio']] },
    { g: 'Mundo', nome: 'Terreno', ic: 'montanha', terreno: true, z: 0, comps: [['terreno', {}]] },
    { g: 'Mundo', nome: 'Plataforma movel', ic: 'mover', z: 1, comps: [['malha', { forma: 'cubo', cor: '#8B7CFF', largura: 3, profundidade: 3, altura: 0.4 }], ['colisor', {}], ['comportamento', { preset: 'patrulha', eixo: 'x', distancia: 4, velocidade: 1.5 }]] },
    { g: 'Luzes', nome: 'Lampada', ic: 'luz', z: 3, comps: [['luz', { luz: 'ponto', cor: '#ffd9a0', intensidade: 1.5, alcance: 14 }]] },
    { g: 'Luzes', nome: 'Holofote', ic: 'holofote', z: 5, comps: [['luz', { luz: 'spot', cor: '#ffffff', intensidade: 1.5, alcance: 20, angulo: 30, sombras: true }]] },
    { g: 'Luzes', nome: 'Sol', ic: 'sol', z: 12, comps: [['luz', { luz: 'direcional', cor: '#fff4e0', intensidade: 0.9, sombras: true }]] },
    { g: 'Luzes', nome: 'Luz ambiente', ic: 'mundo', z: 2, comps: [['luz', { luz: 'ambiente', cor: '#ffffff', intensidade: 0.5 }]] },
    { g: 'Luzes', nome: 'Ceu', ic: 'mundo', z: 2, comps: [['luz', { luz: 'ceu', cor: '#bfe3ff', corChao: '#4a4035', intensidade: 0.8 }]] },
    { g: 'Logica', nome: 'Moeda 3D', ic: 'moeda', z: 0.8, comps: [['malha', { forma: 'cilindro', cor: '#ffd84d', largura: 0.7, altura: 0.15 }], ['colisor', { largura: 0.8, profundidade: 0.8, altura: 0.8, gatilho: true }], ['comportamento', { preset: 'girar', velocidade: 180 }], ['comportamento', { preset: 'flutuar' }], ['comportamento', { preset: 'coletavel', variavel: 'pontos', valor: 1 }]] },
    { g: 'Logica', nome: 'Porta 3D', ic: 'porta', z: 1.1, comps: [['malha', { forma: 'cubo', cor: '#3B2F7A', largura: 1.2, profundidade: 0.3, altura: 2.2 }], ['colisor', { gatilho: true }], ['comportamento', { preset: 'porta', mensagem: 'Fase completa!' }]] },
    { g: 'Logica', nome: 'Area de perigo', ic: 'raio', tag: 'perigo', z: 0.1, comps: [['malha', { forma: 'cubo', cor: '#ff5c7a', largura: 2, profundidade: 2, altura: 0.2 }], ['colisor', { gatilho: true }], ['comportamento', { preset: 'perigo' }]] },
    { g: 'Interface e efeitos', nome: 'Texto / HUD', ic: 'texto', comps: [['texto', { fixoNaTela: true }]] },
    { g: 'Interface e efeitos', nome: 'Som / musica', ic: 'som', comps: [['som']] }
  ];

  // modelos de script (Novo script)
  var CAB = function (n, d) { return '// Script "' + n + '": ' + d + '\n// Funcoes: iniciar, atualizar(dt), aoColidir(outro), aoSeparar(outro), aoTocar(toque), aoDestruir\n'; };
  var MODELOS_SCRIPT = {
    vazio: ['Vazio', 'iniciar, atualizar e aoColidir', function (n) { return CAB(n, 'componente Script na cena') + "Flow.script('" + n + "', {\n  iniciar: function (obj, jogo) {\n  },\n\n  atualizar: function (obj, jogo, dt) {\n    // ex.: obj.vx = Flow.entrada.eixoX * 200;\n  },\n\n  aoColidir: function (obj, outro, jogo) {\n  }\n});\n"; }],
    plataforma: ['Jogador de plataforma (2D)', 'anda, pula com A, volta ao cair', function (n) { return CAB(n, 'jogador de plataforma') + "Flow.script('" + n + "', {\n  velocidade: 190,\n  pulo: 560,\n\n  iniciar: function (obj, jogo) {\n    this.inicioX = obj.x; this.inicioY = obj.y;\n  },\n\n  atualizar: function (obj, jogo, dt) {\n    var e = Flow.entrada;\n    obj.vx = e.eixoX * this.velocidade;\n    if (obj.comps.sprite && e.eixoX < -0.1) obj.comps.sprite.inverterX = true;\n    if (obj.comps.sprite && e.eixoX > 0.1) obj.comps.sprite.inverterX = false;\n    if (obj.noChao && (e.pressionou('A') || e.tecla('ArrowUp'))) { obj.vy = -this.pulo; Flow.vibrar(15); }\n    if (obj.y > 1400) { obj.x = this.inicioX; obj.y = this.inicioY; obj.vx = obj.vy = 0; }\n  },\n\n  aoColidir: function (obj, outro, jogo) {\n    if (outro.tag === 'perigo') { Flow.vibrar(80); jogo.reiniciar(); }\n  }\n});\n"; }],
    topdown: ['Jogador top-down (2D)', 'anda em 8 direcoes com o joystick', function (n) { return CAB(n, 'jogador visto de cima') + "Flow.script('" + n + "', {\n  velocidade: 180,\n\n  atualizar: function (obj, jogo, dt) {\n    var e = Flow.entrada;\n    obj.vx = e.eixoX * this.velocidade;\n    obj.vy = e.eixoY * this.velocidade;\n    if (Math.abs(e.eixoX) + Math.abs(e.eixoY) > 0.2) obj.rotacao = Math.atan2(e.eixoY, e.eixoX) * 180 / Math.PI + 90;\n  }\n});\n"; }],
    inimigo: ['Inimigo que patrulha', 'vai e volta e reinicia ao tocar no jogador', function (n) { return CAB(n, 'inimigo') + "Flow.script('" + n + "', {\n  velocidade: 70,\n  distancia: 120,\n\n  iniciar: function (obj) { this.x0 = obj.x; this.dir = 1; },\n\n  atualizar: function (obj, jogo, dt) {\n    obj.x += this.dir * this.velocidade * dt;\n    if (Math.abs(obj.x - this.x0) > this.distancia) this.dir *= -1;\n    if (obj.comps.sprite) obj.comps.sprite.inverterX = this.dir < 0;\n  },\n\n  aoColidir: function (obj, outro, jogo) {\n    if (outro.tag === 'jogador') { Flow.vibrar(80); jogo.reiniciar(); }\n  }\n});\n"; }],
    coletavel: ['Item coletavel', 'soma pontos e some', function (n) { return CAB(n, 'item coletavel') + "Flow.script('" + n + "', {\n  aoColidir: function (obj, outro, jogo) {\n    if (outro.tag !== 'jogador') return;\n    jogo.var.pontos = (jogo.var.pontos || 0) + 1;\n    Flow.vibrar(20);\n    jogo.destruir(obj);\n  }\n});\n"; }],
    porta: ['Porta para outra cena', 'troca de cena quando o jogador entra', function (n) { return CAB(n, 'porta') + "Flow.script('" + n + "', {\n  cena: 'cenas/fase2.json',\n\n  aoColidir: function (obj, outro, jogo) {\n    if (outro.tag === 'jogador') jogo.mudarCena(this.cena);\n  }\n});\n"; }],
    gerador: ['Gerador (spawner)', 'cria um objeto a cada X segundos', function (n) { return CAB(n, 'gerador') + "Flow.script('" + n + "', {\n  intervalo: 2,\n  modelo: 'Moeda', // nome de um objeto da cena\n\n  iniciar: function () { this.t = 0; },\n\n  atualizar: function (obj, jogo, dt) {\n    this.t += dt;\n    if (this.t < this.intervalo) return;\n    this.t = 0;\n    jogo.criar(this.modelo, obj.x + (Math.random() - 0.5) * 80, obj.y);\n  }\n});\n"; }],
    temporizador: ['Temporizador', 'contagem regressiva no texto', function (n) { return CAB(n, 'temporizador (coloque num objeto com Texto)') + "Flow.script('" + n + "', {\n  segundos: 60,\n\n  iniciar: function () { this.resta = this.segundos; },\n\n  atualizar: function (obj, jogo, dt) {\n    this.resta -= dt;\n    if (obj.texto) obj.texto('Tempo: ' + Math.max(0, Math.ceil(this.resta)));\n    if (this.resta <= 0) { Flow.toast('Acabou o tempo!'); jogo.reiniciar(); }\n  }\n});\n"; }],
    jogador3d: ['Jogador 3D', 'extra do componente personagem (ataque, respawn, placar)', function (n) { return CAB(n, 'jogador 3D (o componente personagem anda, corre, pula e anima)') + "Flow.script('" + n + "', {\n  iniciar: function (obj, jogo) {\n    this.inicio = { x: obj.x, y: obj.y, z: obj.z };\n  },\n\n  atualizar: function (obj, jogo, dt) {\n    if (Flow.entrada.pressionou('C') && obj.tocarAnimacao) obj.tocarAnimacao('atacar', true, 0.6);\n    if (obj.z < -15) { obj.x = this.inicio.x; obj.y = this.inicio.y; obj.z = this.inicio.z; obj.vx = obj.vy = obj.vz = 0; }\n    var placar = jogo.encontrar('Placar');\n    if (placar) placar.texto('Moedas: ' + (jogo.var.pontos || 0));\n  }\n});\n"; }]
  };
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

  // ---------- topo (barra de cima) ----------
  function topo() {
    var t = document.getElementById('topo'); t.innerHTML = '';
    t.appendChild(U.bt('voltar', function () { salvarJa(); S.sair(); }, 'Voltar'));
    t.appendChild(el('div', { classe: 'tit' }, [el('div', { classe: 'seletor', aoclick: menuCenas }, [el('b', { texto: String(arquivo || '').split('/').pop().replace(/\.json$/, '') }), el('span', { html: icone('baixo'), estilo: 'width:14px;height:14px;display:inline-flex' })])]));
    t.appendChild(U.bt('desfazer', function () { hist.desfazer(); }, 'Desfazer'));
    t.appendChild(U.bt('refazer', function () { hist.refazer(); }, 'Refazer'));
    t.appendChild(U.bt(modo === 'codigo' ? 'cena' : 'codigo', function () { definirModo(modo === 'codigo' ? 'design' : 'codigo'); }, modo === 'codigo' ? 'Voltar para a cena' : 'Codigo da cena (JSON)', modo === 'codigo' ? 'on' : ''));
    t.appendChild(U.bt('play', function () { salvarJa(); S.preview(arquivo); }, 'Testar (play)', 'play'));
    t.appendChild(U.bt('menu', menuMais, 'Mais opcoes'));
  }
  function menuMais() {
    U.menu('Cena', [
      { icone: 'config', texto: 'Configuracoes da cena', detalhe: 'fundo, camera, controles, gravidade, luz', acao: menuCena },
      { icone: 'filme', texto: 'Cenas do projeto', detalhe: 'trocar, criar, duplicar, cena inicial', acao: menuCenas },
      { icone: 'joystick', texto: 'Controles na tela', detalhe: 'joystick, D-pad, botoes (presets)', acao: menuControles },
      eh3d() ? { icone: 'camera', texto: 'Camera do jogo', detalhe: 'terceira pessoa, primeira pessoa, de cima...', acao: menuCamera3d } : null,
      '-',
      { icone: 'check', texto: 'Verificar cena', detalhe: 'procura arquivos faltando e erros comuns', acao: verificarCena },
      { icone: 'girarTela', texto: 'Girar a tela', detalhe: 'editar deitado (paisagem) ou em pe', acao: girarTela },
      { icone: 'copiar', texto: 'Copiar JSON da cena', detalhe: 'para colar no Claude', acao: function () { S.copiar(texto); U.aviso('JSON copiado'); } }
    ]);
  }
  function girarTela() {
    var r = S.girarTela();
    U.aviso(/land|paisagem/i.test(r) ? 'Tela deitada (paisagem)' : /port|retrato/i.test(r) ? 'Tela em pe (retrato)' : 'Girando a tela');
    setTimeout(redimensionar, 400);
  }
  function definirModo(m) {
    modo = m;
    document.body.classList.remove('m-design', 'm-codigo');
    document.body.classList.add('m-' + m);
    topo();
    if (ec) setTimeout(function () { ec.sincronizar(); }, 30);
    if (m === 'design') setTimeout(redimensionar, 40);
  }

  // ---------- barra de ferramentas (lateral da vista) ----------
  var pincel = { raio: 4, forca: 1 };
  function ferramentas() {
    var f = document.getElementById('ferramentas'); f.innerHTML = '';
    var b = function (ic, titulo, on, acao) { f.appendChild(U.bt(ic, acao, titulo, 'peq' + (on ? ' on' : ''))); };
    var sep = function () { f.appendChild(el('div', { classe: 'sep' })); };
    var e3 = eh3d() && !!window.THREE;
    if (e3) iniciarVista3D();
    var tr = sel && comp(sel, 'terreno'), tm = sel && comp(sel, 'tilemap');
    if (!(tr && e3) && /^terr/.test(ferramenta)) ferramenta = 'mover';
    if (!tm && (ferramenta === 'tile' || ferramenta === 'apagarTile')) ferramenta = 'mover';
    b('mais', 'Novo objeto', false, menuNovoObjeto);
    sep();
    [['mover', 'mover', 'Mover'], ['girar', 'girar', 'Girar'], ['escalar', 'escalar', 'Escalar'], ['mao', 'mao', e3 ? 'So olhar (sem gizmo)' : 'Arrastar a vista']].forEach(function (x) {
      b(x[1], x[2], ferramenta === x[0], function () { ferramenta = x[0]; ferramentas(); });
    });
    if (tr && e3) {
      sep();
      [['terrElevar', 'elevar', 'Elevar terreno'], ['terrAbaixar', 'abaixar', 'Abaixar terreno'], ['terrSuavizar', 'suavizar', 'Suavizar terreno'], ['terrAchatar', 'achatar', 'Achatar terreno']].forEach(function (x) {
        b(x[1], x[2], ferramenta === x[0], function () { ferramenta = x[0]; ferramentas(); });
      });
    }
    if (tm && !e3) {
      sep();
      b('pincel', 'Pintar tiles', ferramenta === 'tile', function () { ferramenta = 'tile'; ferramentas(); });
      b('borracha', 'Apagar tiles', ferramenta === 'apagarTile', function () { ferramenta = 'apagarTile'; ferramentas(); });
    }
    sep();
    b('olho', 'Vista: grade, encaixe, angulos', false, menuVista);
    b('alvo', e3 ? 'Focar no selecionado' : 'Ver a camera', false, function () {
      if (e3) { if (V) V.focar(sel); return; }
      if (sel) { focar(sel); return; }
      var r = cena.resolucao || {}, c = cena.camera || {}; vista.x = c.x || (r.largura || 360) / 2; vista.y = c.y || (r.altura || 640) / 2; ajustarZoom(); desenhar();
    });
    b('girarTela', 'Girar a tela', false, girarTela);
    if (V && e3) {
      var mapa = { mover: 'translate', girar: 'rotate', escalar: 'scale', mao: 'nenhum' };
      var esc = /^terr/.test(ferramenta);
      V.modo(esc ? 'nenhum' : (mapa[ferramenta] || 'translate'));
      V.pincel = esc ? { modo: ferramenta.slice(4).toLowerCase(), raio: pincel.raio, forca: pincel.forca, id: sel.id } : null;
    }
    paletaTiles();
    barraPincel();
  }
  function menuVista() {
    var e3 = eh3d() && V && V.ok;
    U.menu('Vista', [
      { icone: 'grade', texto: 'Grade: ' + (grade ? 'ligada' : 'desligada'), acao: function () { grade = !grade; desenhar(); } },
      { icone: 'ima', texto: 'Encaixe: ' + (encaixe ? 'ligado' : 'desligado'), detalhe: e3 ? '0.5 m e 15 graus' : 'grade de ' + passoGrade + ' px', acao: function () { encaixe = !encaixe; if (V) V.encaixe(encaixe); } },
      { icone: 'olho', texto: 'Colisores: ' + (verColisores ? 'visiveis' : 'escondidos'), acao: function () { verColisores = !verColisores; desenhar(); } },
      e3 ? '-' : null,
      e3 ? { icone: 'camera', texto: 'Perspectiva', acao: function () { V.vistaPronta('perspectiva'); } } : null,
      e3 ? { icone: 'camera', texto: 'De cima', acao: function () { V.vistaPronta('topo'); } } : null,
      e3 ? { icone: 'camera', texto: 'De frente', acao: function () { V.vistaPronta('frente'); } } : null,
      e3 ? { icone: 'camera', texto: 'De lado', acao: function () { V.vistaPronta('lado'); } } : null,
      e3 ? '-' : null,
      e3 ? { icone: 'nos', texto: 'Esqueletos: ' + (V.esqueletos ? 'visiveis' : 'escondidos'), acao: function () { V.mostrarEsqueletos(!V.esqueletos); } } : null,
      e3 ? { icone: 'filme', texto: 'Previa das animacoes: ' + (V.animar ? 'tocando' : 'parada'), acao: function () { V.animar = !V.animar; } } : null
    ]);
  }
  /** Pincel do terreno: raio e forca. */
  function barraPincel() {
    var p = document.getElementById('pincelTerreno');
    if (!/^terr/.test(ferramenta)) { p.style.display = 'none'; return; }
    p.style.display = 'flex'; p.innerHTML = '';
    var faixa = function (rot, min, max, passo, chave) {
      var i = el('input', { type: 'range', min: min, max: max, step: passo, value: pincel[chave] });
      var v = el('b', { texto: String(pincel[chave]), estilo: 'font-size:11px;min-width:22px' });
      i.addEventListener('input', function () { pincel[chave] = Number(i.value); v.textContent = i.value; if (V && V.pincel) V.pincel[chave] = pincel[chave]; });
      p.appendChild(el('label', { texto: rot })); p.appendChild(i); p.appendChild(v);
    };
    faixa('Raio', 1, 15, 0.5, 'raio');
    faixa('Forca', 0.1, 3, 0.1, 'forca');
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

  // ---------- dock estilo Unity: Hierarquia | Inspetor | Projeto | Console ----------
  var DOCK = [['hier', 'camadas', 'Hierarquia', 'pHier'], ['insp', 'config', 'Inspetor', 'pInsp'], ['proj', 'pasta', 'Projeto', 'pProj'], ['cons', 'terminal', 'Console', 'pCons']];
  var abaDock = 'hier', dockEstado = 'meio', arrastouDock = false;
  function montarDock() {
    var cab = document.getElementById('dockCab'), dock = document.getElementById('dock');
    DOCK.forEach(function (d) {
      cab.appendChild(el('div', { classe: 'aba-d', id: 'aba-' + d[0], title: d[2], aoclick: function () {
        if (arrastouDock) { arrastouDock = false; return; }
        if (abaDock === d[0] && dockEstado !== 'min') definirDock('min');
        else { abaDock = d[0]; if (dockEstado === 'min') definirDock('meio'); else mostrarAba(); }
      } }, [el('span', { html: icone(d[1]) }), el('span', { texto: d[2] })]));
    });
    // arrastar o cabecalho para cima/baixo muda a altura (em pe)
    var ini = null;
    cab.addEventListener('pointerdown', function (e) {
      if (S.orientacao() === 'paisagem') return;
      ini = { y: e.clientY, h: dock.offsetHeight, mov: false };
    });
    window.addEventListener('pointermove', function (e) {
      if (!ini) return;
      var dy = ini.y - e.clientY;
      if (!ini.mov && Math.abs(dy) < 10) return;
      ini.mov = true;
      var h = Math.max(60, Math.min(innerHeight * 0.85, ini.h + dy));
      document.body.classList.remove('dock-min', 'dock-max');
      dock.style.transition = 'none';
      document.documentElement.style.setProperty('--dockH', Math.round(h) + 'px');
    });
    window.addEventListener('pointerup', function () {
      if (!ini) return;
      var mov = ini.mov; ini = null;
      dock.style.transition = '';
      if (!mov) return;
      arrastouDock = true; setTimeout(function () { arrastouDock = false; }, 60);
      var h = dock.offsetHeight;
      if (h < 110) { document.documentElement.style.setProperty('--dockH', '46vh'); definirDock('min'); }
      else { dockEstado = 'meio'; redimensionarDepois(); }
    });
    mostrarAba();
  }
  function definirDock(e) {
    dockEstado = e;
    document.body.classList.toggle('dock-min', e === 'min');
    document.body.classList.toggle('dock-max', e === 'max');
    mostrarAba();
    redimensionarDepois();
  }
  function mostrarAba() {
    DOCK.forEach(function (d) {
      var on = d[0] === abaDock && dockEstado !== 'min';
      document.getElementById('aba-' + d[0]).classList.toggle('on', on);
      document.getElementById(d[3]).classList.toggle('on', d[0] === abaDock);
    });
    if (abaDock === 'proj') projeto();
    if (abaDock === 'cons') consoleDesenhar();
  }
  function redimensionarDepois() { setTimeout(redimensionar, 230); }
  /** Compatibilidade: gaveta('gInsp', true) abre a aba do inspetor; false minimiza. */
  function gaveta(id, abrir) {
    var a = id === 'gHier' ? 'hier' : id === 'gInsp' ? 'insp' : id;
    if (abrir === false) { if (abaDock === a && dockEstado !== 'min') definirDock('min'); return; }
    if (abrir == null && abaDock === a && dockEstado !== 'min') { definirDock('min'); return; }
    abaDock = a;
    if (dockEstado === 'min') definirDock('meio'); else mostrarAba();
  }
  function simbolos() {
    var s = document.getElementById('simbolos'); s.innerHTML = '';
    ec.barraSimbolos(s, ['{', '}', '[', ']', '"', ':', ',', '"tipo": ', 'true', 'false', '#']);
  }

  // ---------- Projeto: explorador de arquivos/assets do jogo ----------
  var projPasta = '', projBusca = '';
  var PASTAS_PADRAO = [['cenas', 'Cenas'], ['scripts', 'Scripts'], ['img', 'Imagens e sprites'], ['texturas', 'Texturas'], ['modelos', 'Modelos 3D'], ['animacoes', 'Animacoes'], ['sons', 'Sons e musicas'], ['prefabs', 'Prefabs (objetos prontos)']];
  var TODAS_EXT = 'png,jpg,jpeg,gif,webp,bmp,glb,gltf,obj,mtl,fbx,mp3,ogg,wav,m4a,json,js,html,css,xml,md,txt';
  function tipoArq(nome, pasta) {
    if (pasta) return 'pasta';
    var e = String(nome).split('.').pop().toLowerCase();
    if (/^(png|jpe?g|gif|webp|bmp)$/.test(e)) return 'imagem';
    if (/^(glb|gltf|obj|fbx)$/.test(e)) return 'modelo';
    if (/^(mp3|ogg|wav|m4a)$/.test(e)) return 'som';
    if (e === 'json' && /(^|\/)cenas\//.test(nome)) return 'cena';
    if (e === 'json' && /(^|\/)prefabs\//.test(nome)) return 'prefab';
    if (e === 'js') return 'script';
    return 'arquivo';
  }
  var IC_TIPO = { pasta: 'pasta', imagem: 'imagem', modelo: 'cena', som: 'som', cena: 'mundo', prefab: 'componente', script: 'codigo', arquivo: 'arquivo' };
  function projeto() {
    var c = document.getElementById('proj'); c.innerHTML = '';
    var tr = el('div', { classe: 'trilha', estilo: 'flex:1;min-width:0;padding:0' });
    tr.appendChild(el('span', { classe: projPasta || projBusca ? '' : 'on', texto: 'Projeto', aoclick: function () { projPasta = ''; projBusca = ''; projeto(); } }));
    var acum = '';
    if (projBusca) tr.appendChild(el('span', { classe: 'on', texto: 'Busca: ' + projBusca }));
    else projPasta.split('/').filter(Boolean).forEach(function (p, i, arr) {
      acum += (acum ? '/' : '') + p;
      var alvo = acum;
      tr.appendChild(el('span', { classe: i === arr.length - 1 ? 'on' : '', texto: p, aoclick: function () { projPasta = alvo; projeto(); } }));
    });
    c.appendChild(el('div', { classe: 'cab-painel' }, [tr,
      U.bt('mais', menuCriarAsset, 'Criar ou importar', 'peq'),
      U.bt('lupa', function () { U.pedir('Buscar no projeto', projBusca, function (q) { projBusca = String(q || '').trim(); projeto(); }, { dica: 'nome do arquivo' }); }, 'Buscar', 'peq'),
      U.bt('recarregar', projeto, 'Atualizar', 'peq')]));
    var itens;
    if (projBusca) {
      var q = projBusca.toLowerCase();
      itens = S.buscar(TODAS_EXT).filter(function (r) { return r.toLowerCase().indexOf(q) >= 0 && !/^js\/lib\//.test(r); }).slice(0, 120).map(function (r) { return { rel: r, nome: r.split('/').pop(), pasta: false, detalhe: r }; });
    } else {
      itens = (S.listar(projPasta) || []).filter(function (f) { return f.nome.charAt(0) !== '.'; }).map(function (f) { return { rel: (projPasta ? projPasta + '/' : '') + f.nome, nome: f.nome, pasta: f.pasta, tamanho: f.tamanho }; });
      itens.sort(function (a, b) { return (b.pasta - a.pasta) || a.nome.localeCompare(b.nome); });
    }
    if (!projPasta && !projBusca) {
      var faltam = PASTAS_PADRAO.filter(function (p) { return !itens.some(function (i) { return i.pasta && i.nome === p[0]; }); });
      if (faltam.length >= 3) c.appendChild(el('div', { classe: 'barraAcoes' }, [el('button', { classe: 'botao vidro', texto: 'Organizar pastas (cenas, scripts, img, modelos, sons...)', aoclick: organizarPastas })]));
    }
    if (!itens.length) { c.appendChild(el('div', { classe: 'vazio', texto: projBusca ? 'Nada encontrado.' : 'Pasta vazia. Toque em + para criar ou importar.' })); return; }
    var g = el('div', { classe: 'assets' });
    itens.forEach(function (it) {
      var tp = tipoArq(it.rel, it.pasta);
      var mini = el('div', { classe: 'mini-ic' });
      if (tp === 'imagem') mini.appendChild(el('img', { src: S.url(it.rel) + '?t=' + (S.modificado(it.rel) || 0), loading: 'lazy' }));
      else mini.innerHTML = icone(IC_TIPO[tp]);
      if (tp === 'pasta') mini.style.color = 'var(--amarelo)';
      g.appendChild(el('div', { classe: 'asset', title: it.rel, aoclick: function () { if (tp === 'pasta') { projPasta = it.rel; projBusca = ''; projeto(); } else acoesAsset(it.rel, tp); } }, [
        mini, el('div', { classe: 'nm', texto: it.nome }), el('div', { classe: 'tp', texto: tp === 'pasta' ? 'pasta' : tp === 'arquivo' ? String(it.nome).split('.').pop() : tp })
      ]));
    });
    c.appendChild(g);
  }
  function organizarPastas() {
    PASTAS_PADRAO.forEach(function (p) { S.criarPasta(p[0]); });
    U.aviso('Pastas criadas'); projeto();
  }
  function pastaAtualOu(padrao) { return projPasta && !projBusca ? projPasta : padrao; }
  function menuCriarAsset() {
    U.menu('Criar ou importar', [
      { icone: 'pastaNova', texto: 'Nova pasta', acao: function () { U.pedir('Nome da pasta', 'nova', function (n) { n = String(n).trim().replace(/[\\/:*?"<>|]/g, ''); if (!n) return; S.criarPasta((projPasta ? projPasta + '/' : '') + n); projeto(); }); } },
      { icone: 'codigo', texto: 'Novo script', detalhe: 'com modelos prontos (jogador, inimigo, porta...)', acao: function () { escolherModeloScript(function (arq) { projeto(); S.codigo(arq, 1); }); } },
      { icone: 'mundo', texto: 'Nova cena', acao: novaCena },
      { icone: 'pixel', texto: 'Nova imagem (pixel art)', detalhe: 'abre o editor de imagem', acao: function () {
        U.pedir('Nome da imagem', 'sprite' + (S.buscar('png').length + 1), function (n) { n = String(n).trim().replace(/[^\w-]/g, ''); if (!n) return; salvarJa(); S.editor('imagem', pastaAtualOu('img') + '/' + n + '.png'); });
      } },
      '-',
      { icone: 'imagem', texto: 'Importar imagem / sprite', acao: function () { U._aoImportar = function () { projeto(); }; S.importar(pastaAtualOu('img')); } },
      { icone: 'som', texto: 'Importar som ou musica', acao: function () { U._aoImportar = function () { projeto(); }; S.importar(pastaAtualOu('sons')); } },
      { icone: 'cena', texto: 'Importar modelo 3D', detalhe: 'GLB, GLTF, OBJ, FBX', acao: function () { U._aoImportar = function () { projeto(); }; S.importar(pastaAtualOu('modelos')); } },
      { icone: 'filme', texto: 'Importar animacao 3D', detalhe: 'FBX ou GLB (ex.: Mixamo)', acao: function () { U._aoImportar = function () { projeto(); }; S.importar(pastaAtualOu('animacoes')); } },
      { icone: 'componente', texto: 'Salvar selecionado como prefab', detalhe: sel ? sel.nome : 'selecione um objeto antes', acao: function () {
        if (!sel) { U.aviso('Selecione um objeto'); return; }
        var o = U.copiar(sel); delete o.id;
        S.criarPasta('prefabs'); S.escreverJson('prefabs/' + sel.nome.replace(/[^\w-]/g, '') + '.json', o); U.aviso('Prefab salvo'); projeto();
      } },
      { icone: 'pasta', texto: 'Organizar pastas padrao', acao: organizarPastas }
    ]);
  }
  function renomearAsset(rel) {
    var dir = rel.indexOf('/') >= 0 ? rel.slice(0, rel.lastIndexOf('/') + 1) : '';
    U.pedir('Novo nome', rel.split('/').pop(), function (n) {
      n = String(n).trim().replace(/[\\/:*?"<>|]/g, ''); if (!n) return;
      var novo = dir + n;
      if (novo === rel) return;
      if (S.existe(novo)) { U.aviso('Ja existe um arquivo com esse nome'); return; }
      if (!S.renomear(rel, novo)) { U.aviso('Nao deu para renomear'); return; }
      // atualiza as referencias na cena aberta
      if (texto.indexOf('"' + rel + '"') >= 0) { aplicarTexto(texto.split('"' + rel + '"').join('"' + novo + '"'), true); salvarJa(); hist.marcar(); }
      if (rel === arquivo) { arquivo = novo; topo(); }
      U.aviso('Renomeado'); projeto();
    });
  }
  function apagarAsset(rel) {
    if (rel === arquivo) { U.aviso('Esta cena esta aberta'); return; }
    U.confirmar('Apagar?', rel, 'Apagar', function () { if (S.apagar(rel)) { U.aviso('Apagado'); projeto(); } else U.aviso('Nao deu para apagar'); });
  }
  function nomeScript(rel) {
    var t = S.ler(rel) || '', m = t.match(/Flow\.script\(\s*['"]([^'"]+)['"]/);
    return m ? m[1] : rel.split('/').pop().replace(/\.js$/, '');
  }
  function acoesAsset(rel, tp) {
    var nome = rel.split('/').pop(), itens = [], e3 = eh3d();
    if (tp === 'imagem') {
      itens.push({ icone: 'mais', texto: e3 ? 'Criar plano com esta textura' : 'Criar sprite com esta imagem', acao: function () {
        if (e3) criarObjeto({ nome: nome.replace(/\.[^.]+$/, ''), ic: 'imagem', z: 0.01, comps: [['malha', { forma: 'plano', cor: '#ffffff', largura: 4, profundidade: 4, imagem: rel }]] });
        else { var im = new Image(); im.onload = function () { criarObjeto({ nome: nome.replace(/\.[^.]+$/, ''), ic: 'sprite', comps: [['sprite', { imagem: rel, largura: im.width || 32, altura: im.height || 32, cor: '' }]] }); }; im.onerror = function () { criarObjeto({ nome: nome.replace(/\.[^.]+$/, ''), ic: 'sprite', comps: [['sprite', { imagem: rel }]] }); }; im.src = S.url(rel); }
      } });
      if (sel) itens.push({ icone: 'check', texto: e3 ? 'Usar como textura em "' + sel.nome + '"' : 'Usar no sprite de "' + sel.nome + '"', acao: function () {
        var k = comp(sel, e3 ? 'malha' : 'sprite');
        if (!k) { k = novoComp(e3 ? 'malha' : 'sprite'); sel.componentes.push(k); }
        k.imagem = rel; mudou(); desenhar();
      } });
      if (sel && !e3) itens.push({ icone: 'filme', texto: 'Usar como folha de animacao', detalhe: 'sprite sheet em "' + sel.nome + '"', acao: function () {
        var k = comp(sel, 'animacao'); if (!k) { k = novoComp('animacao'); sel.componentes.push(k); }
        k.imagem = rel; mudou(); editarAnimacao2d(sel, k);
      } });
      itens.push({ icone: 'imagem', texto: 'Usar como fundo da cena', acao: function () { cena.imagemFundo = rel; mudou(); desenhar(); } });
      itens.push({ icone: 'pixel', texto: 'Editar (pixel art / imagem)', acao: function () { salvarJa(); S.editor('imagem', rel); } });
    } else if (tp === 'modelo') {
      itens.push({ icone: 'mais', texto: 'Colocar na cena', detalhe: 'personagem, NPC, objeto ou decoracao', acao: function () { usarModelo(rel); } });
      var km = sel && comp(sel, 'modelo');
      if (km) itens.push({ icone: 'filme', texto: 'Adicionar como animacao de "' + sel.nome + '"', detalhe: 'usa as animacoes deste arquivo', acao: function () { adicionarAnimacao(km, rel); } });
    } else if (tp === 'som') {
      itens.push({ icone: 'mais', texto: 'Criar objeto de som', acao: function () { criarObjeto({ nome: nome.replace(/\.[^.]+$/, ''), ic: 'som', comps: [['som', { arquivo: rel, tocarAoIniciar: true }]] }); } });
      itens.push({ icone: 'som', texto: 'Musica de fundo da cena', acao: function () { cena.musica = rel; mudou(); U.aviso('Musica da cena: ' + nome); } });
    } else if (tp === 'cena') {
      itens.push({ icone: 'mundo', texto: rel === arquivo ? 'Cena aberta' : 'Abrir cena', acao: function () { if (rel !== arquivo) { salvarJa(); abrir(rel); } } });
      itens.push({ icone: 'check', texto: 'Usar como cena inicial', acao: function () { var f = S.flow(); f.cena = rel; S.escreverJson('flow.json', f); U.aviso('Cena inicial: ' + rel); } });
    } else if (tp === 'prefab') {
      itens.push({ icone: 'mais', texto: 'Colocar na cena', acao: function () {
        var o = S.lerJson(rel, null); if (!o) return;
        o.id = novoId(); var al = eh3d() && V && V.ok ? { x: V.orbita.alvo.x, y: V.orbita.alvo.z } : vista; o.x = Math.round(al.x * 2) / 2; o.y = Math.round(al.y * 2) / 2;
        cena.objetos.push(o); sel = o; mudou(); ferramentas(); gaveta('insp', true);
      } });
    } else if (tp === 'script') {
      itens.push({ icone: 'codigo', texto: 'Editar codigo', acao: function () { salvarJa(); S.codigo(rel, 1); } });
      if (sel) itens.push({ icone: 'componente', texto: 'Colocar em "' + sel.nome + '"', detalhe: 'componente Script', acao: function () { sel.componentes.push({ tipo: 'script', arquivo: rel, nome: nomeScript(rel) }); mudou(); gaveta('insp', true); } });
    } else {
      itens.push({ icone: 'codigo', texto: 'Abrir no editor de codigo', acao: function () { salvarJa(); S.codigo(rel, 1); } });
    }
    itens.push('-');
    itens.push({ icone: 'copiar', texto: 'Copiar caminho', detalhe: rel, acao: function () { S.copiar(rel); U.aviso('Caminho copiado'); } });
    itens.push({ icone: 'texto', texto: 'Renomear', acao: function () { renomearAsset(rel); } });
    itens.push({ icone: 'lixeira', texto: 'Apagar', perigo: true, acao: function () { apagarAsset(rel); } });
    U.menu(nome, itens);
  }

  // ---------- Console ----------
  var logs = [], logNovo = 0;
  function logar(nivel, msg, obj) {
    logs.push({ n: nivel, m: String(msg), o: obj || null, t: new Date() });
    if (logs.length > 300) logs.shift();
    if (abaDock === 'cons' && dockEstado !== 'min') consoleDesenhar();
    else if (nivel !== 'log') { logNovo++; var a = document.getElementById('aba-cons'); if (a) a.lastChild.textContent = 'Console (' + logNovo + ')'; }
  }
  ['log', 'warn', 'error'].forEach(function (n) {
    var orig = console[n];
    console[n] = function () {
      try { logar(n, Array.prototype.map.call(arguments, function (a) { if (typeof a !== 'object' || a === null) return String(a); try { return JSON.stringify(a); } catch (e) { return String(a); } }).join(' ')); } catch (e) { }
      return orig.apply(console, arguments);
    };
  });
  window.addEventListener('error', function (e) { logar('error', e.message + (e.filename ? ' @ ' + e.filename.split('/').pop() + ':' + e.lineno : '')); });
  function consoleDesenhar() {
    var c = document.getElementById('cons'); if (!c) return;
    logNovo = 0; var a = document.getElementById('aba-cons'); if (a) a.lastChild.textContent = 'Console';
    c.innerHTML = '';
    c.appendChild(el('div', { classe: 'barraAcoes' }, [
      el('button', { classe: 'botao', texto: 'Verificar cena', aoclick: verificarCena }),
      el('button', { classe: 'botao vidro', texto: 'Copiar tudo', aoclick: function () { S.copiar(logs.map(function (l) { return '[' + l.n + '] ' + l.m; }).join('\n')); U.aviso('Console copiado'); } }),
      el('button', { classe: 'botao vidro', texto: 'Limpar', aoclick: function () { logs = []; consoleDesenhar(); } })
    ]));
    if (!logs.length) { c.appendChild(el('div', { classe: 'vazio', texto: 'Sem mensagens. Toque em "Verificar cena" para procurar problemas.' })); return; }
    logs.slice().reverse().forEach(function (l) {
      var hh = ('0' + l.t.getHours()).slice(-2) + ':' + ('0' + l.t.getMinutes()).slice(-2) + ':' + ('0' + l.t.getSeconds()).slice(-2);
      c.appendChild(el('div', { classe: 'console-l' + (l.n === 'error' ? ' erro' : ''), estilo: l.n === 'warn' ? 'color:var(--amarelo)' : l.n === 'ok' ? 'color:var(--verde)' : '', aoclick: l.o ? function () { var o = cena.objetos.filter(function (x) { return x.id === l.o; })[0]; if (o) { selecionar(o); focar(o); gaveta('insp', true); } } : null }, [hh + '  ' + (l.n === 'error' ? '✖ ' : l.n === 'warn' ? '⚠ ' : l.n === 'ok' ? '✔ ' : '') + l.m]));
    });
  }
  /** Procura problemas comuns: arquivos faltando, alvos que nao existem, nomes repetidos. */
  function verificarCena() {
    var nomes = {}, n = 0, e3 = eh3d();
    var avisar = function (nivel, msg, o) { n++; logar(nivel, (o ? o.nome + ': ' : '') + msg, o && o.id); };
    var existe = function (o, rel, oque) { if (rel && !S.existe(rel)) avisar('error', oque + ' nao encontrado: ' + rel, o); };
    var temObj = function (nm) { return cena.objetos.some(function (x) { return x.nome === nm || (nm === '@jogador' && x.tag === 'jogador'); }); };
    logar('log', 'Verificando ' + String(arquivo).split('/').pop() + ' (' + cena.objetos.length + ' objetos)...');
    existe(null, cena.imagemFundo, 'Imagem de fundo'); existe(null, cena.musica, 'Musica');
    cena.objetos.forEach(function (o) {
      nomes[o.nome] = (nomes[o.nome] || 0) + 1;
      if (nomes[o.nome] === 2) logar('log', 'Varios objetos chamados "' + o.nome + '" (jogo.encontrar acha so o primeiro)', o.id);
      (o.componentes || []).forEach(function (k) {
        if (!COMP[k.tipo]) avisar('warn', 'componente desconhecido "' + k.tipo + '"', o);
        if (k.tipo === 'script') { if (!k.arquivo) avisar('warn', 'script sem arquivo', o); else existe(o, k.arquivo, 'Script'); }
        if (k.imagem) existe(o, k.imagem, 'Imagem');
        if (k.tipo === 'som') existe(o, k.arquivo, 'Som');
        if (k.tipo === 'modelo') { if (!k.arquivo) avisar('warn', 'modelo 3D sem arquivo', o); else existe(o, k.arquivo, 'Modelo'); (k.animacoes || []).forEach(function (a) { existe(o, a, 'Animacao'); }); }
        if (k.tipo === 'comportamento') {
          if (!COMPORT[k.preset]) avisar('error', 'comportamento desconhecido "' + k.preset + '"', o);
          if (k.preset === 'seguir' && k.alvo && !temObj(k.alvo)) avisar('warn', 'alvo "' + k.alvo + '" nao existe na cena', o);
          if (k.preset === 'gerador' && (!k.objeto || !temObj(k.objeto))) avisar('warn', 'gerador sem objeto modelo valido', o);
          if (k.preset === 'porta' && k.cena) existe(o, k.cena, 'Cena');
        }
        if ((k.tipo === 'fisica' || k.tipo === 'personagem') && !comp(o, 'colisor')) avisar('warn', 'tem ' + k.tipo + ' mas nao tem colisor (vai atravessar o chao)', o);
        if (k.tipo === 'personagem' && !e3) avisar('warn', 'personagem so funciona em cena 3D', o);
      });
    });
    var cam = cena.camera || {}, c3 = cena.camera3d || {};
    if (cam.seguir && !temObj(cam.seguir)) avisar('warn', 'a camera segue "' + cam.seguir + '", que nao existe');
    if (e3 && c3.seguir && !temObj(c3.seguir)) avisar('warn', 'a camera 3D segue "' + c3.seguir + '", que nao existe');
    var moveis = cena.objetos.filter(function (o) { return comp(o, 'fisica'); }), chao = cena.objetos.some(function (o) { return comp(o, 'terreno') || comp(o, 'tilemap') || (comp(o, 'colisor') && !comp(o, 'fisica')); });
    if (moveis.length && !chao) avisar('warn', 'tem objetos com fisica mas nenhum chao (colisor parado, tilemap ou terreno)');
    if (!cena.objetos.some(function (o) { return o.tag === 'jogador'; })) logar('log', 'Dica: nenhum objeto com tag "jogador" (os comportamentos usam essa tag)');
    logar(n ? 'warn' : 'ok', n ? n + ' problema(s) encontrado(s). Toque numa linha para ir ao objeto.' : 'Tudo certo nesta cena!');
    abaDock = 'cons'; if (dockEstado === 'min') definirDock('meio'); else mostrarAba();
  }

  // ---------- cenas ----------
  function listaCenas() {
    return (S.listar('cenas') || []).filter(function (f) { return !f.pasta && /\.json$/.test(f.nome); }).map(function (f) { return 'cenas/' + f.nome; });
  }
  function novaCena() {
    U.pedir('Nome da cena', 'fase' + (listaCenas().length + 1), function (n) {
      n = String(n).trim().replace(/[^\w-]/g, ''); if (!n) return;
      var a = 'cenas/' + n + '.json';
      if (S.existe(a)) { U.aviso('Ja existe'); return; }
      var c = cenaPadrao(n);
      if (eh3d()) { c.dimensao = '3d'; c.resolucao = U.copiar(cena.resolucao || { largura: 640, altura: 360 }); c.fundo = cena.fundo; c.camera3d = { distancia: 7, altura: 4, olharAltura: 1 }; c.controles = U.copiar(cena.controles || {}); }
      S.escreverJson(a, c); salvarJa(); abrir(a);
    });
  }
  function menuCenas() {
    var ini = S.flow().cena;
    var itens = listaCenas().map(function (a) {
      return { icone: a === arquivo ? 'check' : 'mundo', texto: a.split('/').pop() + (a === ini ? '  (inicial)' : ''), acao: function () { salvarJa(); abrir(a); } };
    });
    itens.push('-');
    itens.push({ icone: 'mais', texto: 'Nova cena', acao: novaCena });
    itens.push({ icone: 'copiar', texto: 'Duplicar esta cena', acao: function () {
      U.pedir('Nome da copia', cena.nome + '2', function (n) {
        n = String(n).trim().replace(/[^\w-]/g, ''); if (!n) return;
        var c = U.copiar(cena); c.nome = n; S.escreverJson('cenas/' + n + '.json', c); abrir('cenas/' + n + '.json');
      });
    } });
    itens.push({ icone: 'check', texto: 'Usar como cena inicial', detalhe: 'flow.json "cena"', acao: function () { var f = S.flow(); f.cena = arquivo; S.escreverJson('flow.json', f); U.aviso('Cena inicial: ' + arquivo); } });
    U.menu('Cenas', itens);
  }
  var CONTROLES = [
    ['plataforma', 'Plataforma', 'joystick + botao A (pular)'], ['acao', 'Acao / aventura', 'joystick + A, B, C'], ['fps', 'Tiro / primeira pessoa', 'joystick + A, B; arrastar gira a camera'],
    ['dpad', 'D-pad classico', 'setas em cruz + A, B'], ['corrida', 'Corrida', 'setas esquerda/direita + A, B'], ['toque', 'So toque', 'tocar na tela, sem controles'], ['nenhum', 'Nenhum', 'teclado / script']
  ];
  function menuControles() {
    var ctl = cena.controles = cena.controles || {};
    U.menu('Controles na tela', CONTROLES.map(function (p) {
      return { icone: ctl.preset === p[0] ? 'check' : p[0] === 'dpad' || p[0] === 'corrida' ? 'mover' : p[0] === 'toque' ? 'mao' : 'joystick', texto: p[1], detalhe: p[2], acao: function () {
        var pc = (Flow.PRESETS_CONTROLES || {})[p[0]] || {};
        cena.controles = { preset: p[0] };
        ['joystick', 'dpad', 'setas'].forEach(function (k) { if (pc[k]) cena.controles[k] = true; });
        if (pc.botoes) cena.controles.botoes = pc.botoes.slice();
        mudou(); U.aviso('Controles: ' + p[1]);
      } };
    }));
  }
  var CAMERAS = [['terceira', 'Terceira pessoa', 'atras do personagem, arrastar gira'], ['primeira', 'Primeira pessoa', 'nos olhos do personagem'], ['cima', 'De cima (top-down)', 'olhando para baixo'], ['lado', 'De lado (2.5D)', 'estilo plataforma'], ['orbita', 'Orbita', 'gira sozinha em volta'], ['fixa', 'Fixa', 'parada num ponto']];
  function menuCamera3d() {
    var c3 = cena.camera3d = cena.camera3d || {};
    U.menu('Camera do jogo', CAMERAS.map(function (p) {
      return { icone: (c3.modo || 'terceira') === p[0] ? 'check' : 'camera', texto: p[1], detalhe: p[2], acao: function () {
        c3.modo = p[0];
        if (!c3.seguir) { var j = cena.objetos.filter(function (o) { return o.tag === 'jogador'; })[0]; if (j) c3.seguir = j.nome; }
        if (p[0] === 'primeira' && cena.controles && !cena.controles.preset) cena.controles.preset = 'fps';
        mudou(); U.aviso('Camera: ' + p[1]);
      } };
    }));
  }
  function menuCena() {
    U.folha('Configuracoes da cena', function (c) {
      var r = cena.resolucao = cena.resolucao || { largura: 360, altura: 640 };
      var cam = cena.camera = cena.camera || {};
      var ctl = cena.controles = cena.controles || {};
      var g = cena.gravidade = cena.gravidade || [0, 980];
      var nomes = [''].concat(cena.objetos.map(function (o) { return o.nome; }));
      c.appendChild(U.secao('Geral', [
        C.texto('Nome', cena.nome, function (v) { cena.nome = v; mudou(); }),
        C.escolha('Dimensao', cena.dimensao || '2d', [{ v: '2d', t: '2D' }, { v: '3d', t: '3D' }], function (v) {
          cena.dimensao = v;
          if (v === '3d') { S.prepararTres(); U.aviso('Cena 3D: three.js foi colocado em js/lib e no index.html'); }
          mudou(); ajustarZoom(); ferramentas(); desenhar();
        }),
        C.cor('Fundo', cena.fundo, function (v) { cena.fundo = v; mudou(); desenhar(); }),
        C.arquivo('Imagem de fundo', cena.imagemFundo, IMG, 'img', function (v) { if (v) cena.imagemFundo = v; else delete cena.imagemFundo; mudou(); }),
        C.arquivo('Musica', cena.musica, SOM, 'sons', function (v) { if (v) cena.musica = v; else delete cena.musica; mudou(); }),
        C.xy('Resolucao (L x A)', r.largura, r.altura, function (a, b) { r.largura = a; r.altura = b; mudou(); desenhar(); }),
        C.bool('Pixel art (sem suavizar)', !!cena.pixelado, function (v) { cena.pixelado = v; mudou(); desenhar(); })
      ], { icone: 'config' }));
      c.appendChild(U.secao('Controles na tela', [
        C.escolha('Preset', ctl.preset || '', [{ v: '', t: '(manual)' }].concat(CONTROLES.map(function (p) { return { v: p[0], t: p[1] }; })), function (v) { if (v) ctl.preset = v; else delete ctl.preset; mudou(); }),
        C.bool('Joystick', !!ctl.joystick, function (v) { ctl.joystick = v; mudou(); }),
        C.bool('D-pad (setas em cruz)', !!ctl.dpad, function (v) { ctl.dpad = v; mudou(); }),
        C.texto('Botoes (ex.: A,B)', (ctl.botoes || []).join(','), function (v) { ctl.botoes = String(v).split(',').map(function (s) { return s.trim(); }).filter(Boolean); mudou(); })
      ], { icone: 'joystick' }));
      if (eh3d()) {
        var c3 = cena.camera3d = cena.camera3d || {};
        var luz = cena.luz = cena.luz || {};
        c.appendChild(U.secao('Camera 3D', [
          C.escolha('Tipo', c3.modo || 'terceira', CAMERAS.map(function (p) { return { v: p[0], t: p[1] }; }), function (v) { c3.modo = v; mudou(); }),
          C.escolha('Segue', c3.seguir || '', nomes, function (v) { if (v) c3.seguir = v; else delete c3.seguir; mudou(); }),
          C.xy('Distancia, altura', c3.distancia == null ? 9 : c3.distancia, c3.altura == null ? 6 : c3.altura, function (a, b) { c3.distancia = a; c3.altura = b; mudou(); }),
          C.numero('Olhar na altura (m)', c3.olharAltura == null ? 0.8 : c3.olharAltura, function (v) { c3.olharAltura = v; mudou(); }),
          C.numero('Suavidade (0-1)', c3.suave == null ? 0.15 : c3.suave, function (v) { c3.suave = v; mudou(); }),
          C.bool('Arrastar gira a camera', c3.girarComToque !== false, function (v) { c3.girarComToque = v; mudou(); })
        ], { icone: 'camera' }));
        c.appendChild(U.secao('Mundo 3D', [
          C.numero('Gravidade (m/s²)', cena.gravidade3d == null ? 22 : cena.gravidade3d, function (v) { cena.gravidade3d = v; mudou(); }),
          C.numero('Neblina (distancia, 0 = sem)', cena.neblina || 0, function (v) { if (v) cena.neblina = v; else delete cena.neblina; mudou(); }),
          C.bool('Luz padrao (sol + ceu)', luz.padrao !== false, function (v) { if (v) delete luz.padrao; else luz.padrao = false; mudou(); }),
          C.numero('Luz padrao (intensidade)', luz.intensidade == null ? 0.9 : luz.intensidade, function (v) { luz.intensidade = v; mudou(); }),
          C.bool('Sombras', luz.sombras !== false, function (v) { luz.sombras = v; mudou(); })
        ], { icone: 'sol' }));
      } else {
        c.appendChild(U.secao('Camera 2D e fisica', [
          C.escolha('Camera segue', cam.seguir || '', nomes, function (v) { if (v) cam.seguir = v; else delete cam.seguir; mudou(); }),
          C.xy('Camera (x, y)', cam.x == null ? r.largura / 2 : cam.x, cam.y == null ? r.altura / 2 : cam.y, function (a, b) { cam.x = a; cam.y = b; mudou(); desenhar(); }),
          C.numero('Zoom da camera', cam.zoom == null ? 1 : cam.zoom, function (v) { cam.zoom = v || 1; mudou(); desenhar(); }),
          C.xy('Gravidade (x, y)', g[0], g[1], function (a, b) { cena.gravidade = [a, b]; mudou(); })
        ], { icone: 'camera' }));
      }
      c.appendChild(U.secao('Editor', [
        C.numero('Passo da grade', passoGrade, function (v) { passoGrade = Math.max(1, v || 16); desenhar(); }),
        C.bool('Mostrar colisores', verColisores, function (v) { verColisores = v; desenhar(); })
      ], { icone: 'grade', fechada: true }));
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
      var grupos = {}, ordem = [];
      (eh3d() ? PRESETS3D : PRESETS).forEach(function (p) { if (!grupos[p.g]) { grupos[p.g] = []; ordem.push(p.g); } grupos[p.g].push(p); });
      ordem.forEach(function (nomeG) {
        c.appendChild(el('div', { classe: 'mini', estilo: 'padding:10px 8px 4px;text-transform:uppercase;letter-spacing:.08em;font-size:10px', texto: nomeG }));
        var g = el('div', { classe: 'grade' });
        grupos[nomeG].forEach(function (p) {
          g.appendChild(el('div', { classe: 'peca', aoclick: function () { fechar(); criarObjeto(p); } }, [el('span', { html: icone(p.ic) }), el('span', { texto: p.nome })]));
        });
        c.appendChild(g);
      });
    });
  }
  function criarObjeto(p) {
    if (p.importar) { U._aoImportar = function (rel) { if (rel) usarModelo(rel); }; S.importar('modelos'); return; }
    if (p.assets) { menuAssets(); return; }
    if (p.terreno && !p.estilo) {
      U.menu('Estilo do terreno', Object.keys(ESTILOS).map(function (k) {
        return { icone: 'montanha', texto: ESTILOS[k], acao: function () { var q = U.copiar(p); q.estilo = k; q.comps = [['terreno', { estilo: k, semente: Math.floor(Math.random() * 999) + 1 }]]; criarObjeto(q); } };
      }));
      return;
    }
    var jog = cena.objetos.filter(function (x) { return x.tag === 'jogador'; })[0];
    var o = { id: novoId(), nome: p.nome.split(' ')[0], x: Math.round(vista.x), y: Math.round(vista.y), rotacao: 0, escalaX: 1, escalaY: 1, camada: 1, componentes: [] };
    if (p.tag) o.tag = p.tag;
    if (eh3d()) { var al = V && V.ok ? V.orbita.alvo : { x: 0, z: 0 }; o.x = Math.round(al.x * 2) / 2; o.y = Math.round(al.z * 2) / 2; o.z = p.z == null ? 0.5 : p.z; if (comp({ componentes: [] }, 'x') === null && p.comps.some(function (k) { return k[0] === 'texto'; })) { var r3 = cena.resolucao || { largura: 640, altura: 360 }; o.x = r3.largura / 2; o.y = 40; o.z = 0; } }
    var nomes = {}; cena.objetos.forEach(function (x) { nomes[x.nome] = 1; });
    if (nomes[o.nome]) { var n = 2; while (nomes[o.nome + n]) n++; o.nome += n; }
    p.comps.forEach(function (k) {
      if (k[0] === 'script') { var nm = o.nome.toLowerCase().replace(/[^\w]/g, '') || 'script'; var arq = criarScript(nm, MODELOS_SCRIPT[k[1]] ? k[1] : 'vazio'); o.componentes.push({ tipo: 'script', arquivo: arq, nome: nm }); return; }
      var nc = novoComp(k[0], k[1]);
      if (nc.alvo === '@jogador') nc.alvo = jog ? jog.nome : 'Jogador';
      o.componentes.push(nc);
    });
    if (comp(o, 'tilemap')) { o.x = 0; o.y = 0; o.camada = 0; }
    if (comp(o, 'terreno')) { o.x = 0; o.y = 0; o.z = 0; o.camada = 0; }
    cena.objetos.push(o);
    if (p.camera && eh3d()) { cena.camera3d = cena.camera3d || {}; if (!cena.camera3d.seguir) cena.camera3d.seguir = o.nome; }
    sel = o; mudou(); ferramentas(); gaveta('insp', true);
    logar('log', 'Criado: ' + o.nome, o.id);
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
    if (jogavel) p.comps.push(['script', 'jogador3d']);
    criarObjeto(p);
  }

  function criarScript(nome, modelo) {
    nome = String(nome).replace(/[^\w]/g, '') || 'script';
    var arq = 'scripts/' + nome + '.js';
    if (!S.existe(arq)) S.escrever(arq, (MODELOS_SCRIPT[modelo] || MODELOS_SCRIPT.vazio)[2](nome));
    return arq;
  }
  /** Pergunta o modelo e o nome; ok(arquivo, nome). */
  function escolherModeloScript(ok) {
    U.menu('Modelo do script', Object.keys(MODELOS_SCRIPT).map(function (k) {
      return { icone: 'codigo', texto: MODELOS_SCRIPT[k][0], detalhe: MODELOS_SCRIPT[k][1], acao: function () {
        U.pedir('Nome do script', k === 'vazio' ? (sel ? sel.nome.toLowerCase() : 'script') : k, function (n) {
          n = String(n).replace(/[^\w]/g, ''); if (!n) return;
          if (S.existe('scripts/' + n + '.js')) { U.aviso('Ja existe: usando o arquivo existente'); }
          ok(criarScript(n, k), n);
        });
      } };
    }));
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
        el('span', { html: icone(iconeObj(o)) }),
        el('div', { classe: 'nm' }, [o.nome, ' ', el('small', { texto: (o.tag ? '#' + o.tag + ' · ' : '') + tipos })])
      ]));
    });
  }
  function iconeObj(o) {
    var ordem = [['terreno', 'montanha'], ['luz', 'luz'], ['personagem', 'jogo'], ['boneco', 'usuario'], ['modelo', 'cena'], ['malha', 'cena'], ['tilemap', 'tilemap'], ['texto', 'texto'], ['som', 'som'], ['particulas', 'estrela'], ['animacao', 'filme'], ['sprite', 'sprite'], ['comportamento', 'raio'], ['script', 'codigo'], ['colisor', 'tela']];
    for (var i = 0; i < ordem.length; i++) if (comp(o, ordem[i][0])) return ordem[i][1];
    return 'alvo';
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
      var titulo = d.nome;
      if (k.tipo === 'comportamento') {
        var cp = COMPORT[k.preset] || [k.preset, []];
        titulo = cp[0];
        campos = [C.escolha('Comportamento', k.preset, Object.keys(COMPORT).map(function (n) { return { v: n, t: COMPORT[n][0] }; }), function (v) {
          var nk = { tipo: 'comportamento', preset: v }; o.componentes[i] = nk; mudou();
        })].concat(cp[1].map(function (f) { return campo(k, f); }));
      }
      if (k.tipo === 'terreno') {
        campos.unshift(el('div', { classe: 'acoes' }, [
          el('button', { classe: 'botao', texto: 'Gerar de novo', aoclick: function () { delete k.alturas; k.semente = Math.floor(Math.random() * 999) + 1; mudou(); } }),
          el('button', { classe: 'botao vidro', texto: 'Esculpir', aoclick: function () { ferramenta = 'terrElevar'; ferramentas(); U.aviso('Arraste no terreno. Dois dedos movem a vista.'); } }),
          el('button', { classe: 'botao vidro', texto: 'Aplainar tudo', aoclick: function () { k.alturas = (k.alturas || []).map(function () { return 0; }); mudou(); } })
        ]));
        campos.unshift(el('div', { classe: 'mini', texto: 'Mudar estilo, semente, detalhe ou altura gera um terreno novo. Esculpir: ferramentas na barra da esquerda.' }));
      }
      if (k.tipo === 'animacao') {
        campos.push(el('div', { classe: 'acoes' }, [el('button', { classe: 'botao', texto: 'Editar animacoes', aoclick: function () { editarAnimacao2d(o, k); } })]));
      }
      if (k.tipo === 'script') {
        campos.push(el('div', { classe: 'acoes' }, [
          el('button', { classe: 'botao vidro', texto: 'Editar script', aoclick: function () { if (!k.arquivo) { k.arquivo = criarScript(o.nome.toLowerCase()); k.nome = o.nome.toLowerCase().replace(/[^\w]/g, ''); mudou(); } salvarJa(); S.codigo(k.arquivo, 1); } }),
          el('button', { classe: 'botao vidro', texto: 'Novo script', aoclick: function () { escolherModeloScript(function (arq, n) { k.arquivo = arq; k.nome = n; mudou(); S.codigo(k.arquivo, 1); }); } })
        ]));
      }
      if (k.tipo === 'tilemap') {
        campos.push(el('div', { classe: 'acoes' }, [
          el('button', { classe: 'botao vidro', texto: 'Pintar tiles', aoclick: function () { ferramenta = 'tile'; ferramentas(); if (S.orientacao() === 'retrato') definirDock('min'); } }),
          el('button', { classe: 'botao vidro', texto: 'Limpar', aoclick: function () { k.dados = k.dados.map(function () { return 0; }); mudou(); desenhar(); } })
        ]));
      }
      var extra = el('div', { classe: 'comp-acoes' }, [
        U.bt('cima', function () { if (i > 0) { o.componentes.splice(i - 1, 0, o.componentes.splice(i, 1)[0]); mudou(); } }, 'Subir', 'peq'),
        U.bt('lixeira', function () { o.componentes.splice(i, 1); mudou(); ferramentas(); }, 'Remover componente', 'peq')
      ]);
      c.appendChild(U.secao(titulo, campos, { icone: d.ic, cor: d.cor, extra: extra }));
    });
    if (eh3d() && (comp(o, 'modelo') || comp(o, 'boneco'))) c.appendChild(secaoAnimacoes(o));
    c.appendChild(el('button', { classe: 'botao', estilo: 'margin:8px 6px;width:calc(100% - 12px)', texto: '+ Adicionar componente', aoclick: function () {
      U.menu('Componente', Object.keys(COMP).map(function (t) {
        return { icone: COMP[t].ic, texto: COMP[t].nome, acao: function () {
          if (t === 'script') { escolherModeloScript(function (arq, n) { o.componentes.push({ tipo: 'script', arquivo: arq, nome: n }); mudou(); }); return; }
          if (t === 'comportamento') {
            U.menu('Comportamento', Object.keys(COMPORT).map(function (n) { return { icone: 'raio', texto: COMPORT[n][0], acao: function () {
              var nc = { tipo: 'comportamento', preset: n };
              if (n === 'seguir') { var j = cena.objetos.filter(function (x) { return x.tag === 'jogador' && x !== o; })[0]; if (j) nc.alvo = j.nome; }
              o.componentes.push(nc); mudou();
            } }; }));
            return;
          }
          o.componentes.push(novoComp(t));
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
      if (comp(o, 'modelo')) {
        var km = comp(o, 'modelo');
        corpo.push(el('div', { classe: 'acoes' }, [
          el('button', { classe: 'botao vidro', texto: 'Importar animacao (FBX/GLB)', aoclick: function () { U._aoImportar = function (rel) { if (rel) adicionarAnimacao(km, rel); }; S.importar('animacoes'); } }),
          el('button', { classe: 'botao vidro', texto: 'Animacoes do projeto', aoclick: function () {
            U.escolherArquivo('Animacao (arquivo)', 'fbx,glb,gltf', 'animacoes', function (rel) { if (rel) adicionarAnimacao(km, rel); });
          } })
        ]));
        (km.animacoes || []).forEach(function (a, ia) {
          corpo.push(el('div', { classe: 'lista-it' }, [el('span', { html: icone('filme') }), el('div', { classe: 'nm', texto: a.split('/').pop() }), U.bt('lixeira', function () { km.animacoes.splice(ia, 1); if (!km.animacoes.length) delete km.animacoes; mudou(); }, 'Tirar', 'peq')]));
        });
      }
    }
    return U.secao('Animacoes e esqueleto', corpo, { icone: 'play', cor: 'var(--rosa)' });
  }

  function adicionarAnimacao(km, rel) {
    if (rel === km.arquivo) { U.aviso('As animacoes deste arquivo ja sao usadas'); return; }
    km.animacoes = km.animacoes || [];
    if (km.animacoes.indexOf(rel) < 0) km.animacoes.push(rel);
    mudou(); U.aviso('Animacao adicionada: ' + rel.split('/').pop());
    logar('log', 'Animacao ' + rel + ' adicionada (o nome do clipe e o nome do arquivo)');
  }

  /** Editor de animacao 2D: folha de sprites, quadros por animacao, fps, loop e previa. */
  function editarAnimacao2d(o, k) {
    k.anims = k.anims || {};
    var nomes = Object.keys(k.anims);
    var atual = k.inicial && k.anims[k.inicial] ? k.inicial : nomes[0];
    U.folha('Animacoes de ' + o.nome, function (c) {
      var im = new Image(), pronto = false;
      var prev = el('canvas', { width: 96, height: 96, estilo: 'width:96px;height:96px;border-radius:14px;background:repeating-conic-gradient(#333 0 25%,#222 0 50%) 0 0/16px 16px;image-rendering:pixelated;flex:none' });
      var folhaCv = el('canvas', { estilo: 'width:100%;border-radius:12px;background:repeating-conic-gradient(#333 0 25%,#222 0 50%) 0 0/16px 16px;image-rendering:pixelated;touch-action:manipulation' });
      var lista = el('div', { estilo: 'display:flex;gap:6px;flex-wrap:wrap;padding:4px 0' });
      var props = el('div');
      var dica = el('div', { classe: 'mini', texto: 'Toque nos quadros da folha para colocar/tirar da animacao escolhida (a ordem e a ordem dos toques).' });
      c.appendChild(el('div', { estilo: 'display:flex;gap:12px;align-items:center;padding:0 6px 8px' }, [prev, el('div', { estilo: 'flex:1;min-width:0' }, [lista])]));
      c.appendChild(props);
      c.appendChild(el('div', { classe: 'acoes' }, [
        el('button', { classe: 'botao vidro', texto: k.imagem ? 'Trocar folha' : 'Escolher folha de sprites', aoclick: function () { U.escolherArquivo('Folha de sprites', IMG, 'img', function (rel) { k.imagem = rel || undefined; mudou(); carregar(); }); } }),
        el('button', { classe: 'botao vidro', texto: 'Fatiar automatico', aoclick: function () {
          if (!pronto) { U.aviso('Escolha a folha primeiro'); return; }
          var t = Math.min(im.width, im.height); var lado = [16, 24, 32, 48, 64, 96, 128].filter(function (x) { return im.width % x === 0 && im.height % x === 0; });
          var l = lado.length ? lado[Math.min(lado.length - 1, 2)] : t;
          k.largura = l; k.altura = l; k.colunas = Math.max(1, Math.round(im.width / l)); k.linhas = Math.max(1, Math.round(im.height / l)); mudou(); redesenhar(); propriedades();
        } }),
        el('button', { classe: 'botao vidro', texto: 'Editar imagem', aoclick: function () { if (k.imagem) { salvarJa(); S.editor('imagem', k.imagem); } else U.aviso('Sem imagem'); } })
      ]));
      c.appendChild(dica);
      c.appendChild(el('div', { estilo: 'padding:0 6px 10px' }, [folhaCv]));
      function carregar() { pronto = false; if (!k.imagem) { redesenhar(); return; } im = new Image(); im.onload = function () { pronto = true; if (!k.colunas) k.colunas = Math.max(1, Math.round(im.width / (k.largura || 32))); if (!k.linhas) k.linhas = Math.max(1, Math.round(im.height / (k.altura || 32))); redesenhar(); }; im.onerror = function () { redesenhar(); }; im.src = S.url(k.imagem) + '?t=' + Date.now(); }
      function qw() { return pronto ? im.width / (k.colunas || 1) : (k.largura || 32); }
      function qh() { return pronto ? im.height / (k.linhas || 1) : (k.altura || 32); }
      function redesenhar() {
        var cols = k.colunas || 1, lins = k.linhas || 1;
        var W = pronto ? im.width : cols * (k.largura || 32), H = pronto ? im.height : lins * (k.altura || 32);
        var esc = Math.max(1, Math.floor(600 / Math.max(W, 1)));
        folhaCv.width = W * esc; folhaCv.height = H * esc;
        var g = folhaCv.getContext('2d'); g.imageSmoothingEnabled = false;
        g.clearRect(0, 0, folhaCv.width, folhaCv.height);
        if (pronto) g.drawImage(im, 0, 0, W * esc, H * esc);
        var an = k.anims[atual] || { quadros: [] };
        for (var q = 0; q < cols * lins; q++) {
          var x = (q % cols) * qw() * esc, y = Math.floor(q / cols) * qh() * esc, ix = an.quadros.indexOf(q);
          g.strokeStyle = ix >= 0 ? '#fff' : 'rgba(255,255,255,.25)'; g.lineWidth = ix >= 0 ? 3 : 1;
          g.strokeRect(x + 1, y + 1, qw() * esc - 2, qh() * esc - 2);
          g.fillStyle = ix >= 0 ? '#fff' : 'rgba(255,255,255,.4)'; g.font = Math.max(10, 11 * esc / 2) + 'px sans-serif';
          g.fillText(ix >= 0 ? '#' + (ix + 1) : String(q), x + 4, y + 13 * Math.max(1, esc / 2));
        }
      }
      folhaCv.addEventListener('click', function (e) {
        var an = k.anims[atual]; if (!an) return;
        var r = folhaCv.getBoundingClientRect(), px = (e.clientX - r.left) / r.width * folhaCv.width, py = (e.clientY - r.top) / r.height * folhaCv.height;
        var esc = folhaCv.width / (pronto ? im.width : (k.colunas || 1) * (k.largura || 32));
        var col = Math.floor(px / (qw() * esc)), lin = Math.floor(py / (qh() * esc)), q = lin * (k.colunas || 1) + col;
        var ix = an.quadros.indexOf(q);
        if (ix >= 0) an.quadros.splice(ix, 1); else an.quadros.push(q);
        mudou(); redesenhar();
      });
      function botoesAnims() {
        lista.innerHTML = '';
        Object.keys(k.anims).forEach(function (n) {
          lista.appendChild(el('button', { classe: 'botao' + (n === atual ? '' : ' vidro'), estilo: 'padding:7px 12px;font-size:12px', texto: n + (n === k.inicial ? ' ★' : ''), aoclick: function () { atual = n; botoesAnims(); propriedades(); redesenhar(); } }));
        });
        lista.appendChild(el('button', { classe: 'botao vidro', estilo: 'padding:7px 12px;font-size:12px', texto: '+ nova', aoclick: function () {
          U.pedir('Nome da animacao', ['parado', 'andar', 'correr', 'pular', 'atacar', 'morrer'].filter(function (x) { return !k.anims[x]; })[0] || 'anim', function (n) {
            n = String(n).trim(); if (!n || k.anims[n]) return;
            k.anims[n] = { quadros: [], fps: 8, loop: true }; atual = n; mudou(); botoesAnims(); propriedades(); redesenhar();
          });
        } }));
      }
      function propriedades() {
        props.innerHTML = '';
        var an = k.anims[atual];
        if (!an) { props.appendChild(el('div', { classe: 'vazio', texto: 'Crie uma animacao (+ nova).' })); return; }
        props.appendChild(C.xy('Colunas x linhas da folha', k.colunas || 1, k.linhas || 1, function (a, b) { k.colunas = Math.max(1, a | 0); k.linhas = Math.max(1, b | 0); mudou(); redesenhar(); }));
        props.appendChild(C.numero('Quadros por segundo', an.fps || 8, function (v) { an.fps = v || 8; mudou(); }));
        props.appendChild(C.bool('Repetir (loop)', an.loop !== false, function (v) { an.loop = v; mudou(); }));
        props.appendChild(C.texto('Quadros (ordem)', an.quadros.join(','), function (v) { an.quadros = String(v).split(/[,\s]+/).filter(function (x) { return x !== ''; }).map(Number).filter(function (x) { return !isNaN(x); }); mudou(); redesenhar(); }));
        props.appendChild(el('div', { classe: 'acoes' }, [
          el('button', { classe: 'botao vidro', texto: 'Usar como inicial', aoclick: function () { k.inicial = atual; mudou(); botoesAnims(); } }),
          el('button', { classe: 'botao vidro', texto: 'Todos os quadros', aoclick: function () { an.quadros = []; for (var q = 0; q < (k.colunas || 1) * (k.linhas || 1); q++) an.quadros.push(q); mudou(); redesenhar(); propriedades(); } }),
          el('button', { classe: 'botao vidro', texto: 'Renomear', aoclick: function () { U.pedir('Novo nome', atual, function (n) { n = String(n).trim(); if (!n || k.anims[n]) return; k.anims[n] = an; delete k.anims[atual]; if (k.inicial === atual) k.inicial = n; atual = n; mudou(); botoesAnims(); } ); } }),
          el('button', { classe: 'botao vidro perigo', texto: 'Apagar', aoclick: function () { delete k.anims[atual]; atual = Object.keys(k.anims)[0]; mudou(); botoesAnims(); propriedades(); redesenhar(); } })
        ]));
      }
      var t0 = Date.now();
      (function laco() {
        if (!document.body.contains(prev)) return;
        var g = prev.getContext('2d'); g.imageSmoothingEnabled = false; g.clearRect(0, 0, 96, 96);
        var an = k.anims[atual];
        if (an && an.quadros.length && pronto) {
          var n = Math.floor((Date.now() - t0) / 1000 * (an.fps || 8));
          var q = an.loop === false ? an.quadros[Math.min(n, an.quadros.length - 1)] : an.quadros[n % an.quadros.length];
          var cols = k.colunas || 1, w = qw(), h = qh(), s2 = Math.min(96 / w, 96 / h);
          g.drawImage(im, (q % cols) * w, Math.floor(q / cols) * h, w, h, (96 - w * s2) / 2, (96 - h * s2) / 2, w * s2, h * s2);
        }
        requestAnimationFrame(laco);
      })();
      botoesAnims(); propriedades(); carregar();
    });
  }

  function campo(k, f) {
    var chave = f[0], tipo = f[1], rot = f[2];
    var set = function (v) {
      var velhoL = k.largura, velhoA = k.altura;
      if (v === '' || v == null) delete k[chave]; else k[chave] = v;
      if (k.tipo === 'tilemap' && (chave === 'largura' || chave === 'altura')) redimensionarTilemap(k, velhoL, velhoA);
      if (k.tipo === 'script' && chave === 'arquivo' && v && !k.nome) k.nome = v.replace(/^.*\//, '').replace(/\.js$/, '');
      if (k.tipo === 'terreno' && /^(estilo|semente|alturaMax|resolucao)$/.test(chave)) delete k.alturas;
      mudou(); desenhar();
    };
    switch (tipo) {
      case 'num': return C.numero(rot, k[chave], set);
      case 'txt': return C.texto(rot, k[chave], set);
      case 'area': return C.area(rot, k[chave], set);
      case 'cor': return C.cor(rot, k[chave], set);
      case 'bool': return C.bool(rot, !!k[chave] || (chave === 'ativo' && k[chave] !== false), set);
      case 'esc': return C.escolha(rot, k[chave] || (typeof f[3][0] === 'object' ? f[3][0].v : f[3][0]), f[3], set);
      case 'obj': return C.escolha(rot, k[chave] || '', [''].concat(cena.objetos.map(function (x) { return x.nome; })).concat(k[chave] && !cena.objetos.some(function (x) { return x.nome === k[chave]; }) ? [k[chave]] : []), set);
      case 'cena': return C.escolha(rot, k[chave] || '', [{ v: '', t: '(nenhuma)' }].concat(listaCenas().map(function (a) { return { v: a, t: a.split('/').pop() }; })), set);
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
    vista.zoom = Math.min((cv.clientWidth - 56) / r.largura, (cv.clientHeight - 16) / r.altura) * 0.94;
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
        selecionar(o || null);
        if (o) gaveta('insp', true);
      },
      aoMover: function (o, fim) { if (fim) mudou(); else infoVista(); },
      aoCarregar: function (o) { if (o === sel) insp(); },
      erro: function (m) { U.aviso(m); logar('error', m); },
      aoEsculpir: function (o) { mudou(true); }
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
    if (g.tipo === 'mover' && !g.moveu && sel) { gaveta('insp', true); }
  }
  cv.addEventListener('pointerup', soltar);
  cv.addEventListener('pointercancel', soltar);
  cv.addEventListener('wheel', function (e) { vista.zoom = Math.max(0.1, Math.min(8, vista.zoom * (e.deltaY < 0 ? 1.1 : 0.9))); desenhar(); e.preventDefault(); }, { passive: false });

  function tudo() { topo(); ferramentas(); hier(); insp(); desenhar(); }

  // ---------- ganchos ----------
  Editor.voltar = function () { if (Editor._voltarBase()) return true; salvarJa(); return false; };
  Editor.salvarJa = function () { salvarJa(); };
  Editor._voltarExtra = function () {
    if (modo === 'codigo') { definirModo('design'); return true; }
    if (dockEstado === 'max') { definirDock('meio'); return true; }
    if (/^terr|tile/i.test(ferramenta)) { ferramenta = 'mover'; ferramentas(); return true; }
    return false;
  };
  Editor.aoVoltarAoEditor = function () { var n = S.ler(arquivo); if (n != null && n !== texto) aplicarTexto(n, true); desenhar(); };
  Editor._estado = function () { return { cena: cena, sel: sel, arquivo: arquivo, vista: vista }; };
  Editor._api = { vista: function () { return V; }, criarObjeto: criarObjeto, PRESETS: PRESETS, selecionar: selecionar, mundoParaTela: mundoParaTela, definirFerramenta: function (f) { ferramenta = f; ferramentas(); },
    PRESETS3D: PRESETS3D, dock: definirDock, aba: gaveta, verificar: verificarCena, projeto: function (p) { projPasta = p || ''; gaveta('proj', true); }, acoesAsset: acoesAsset, logs: function () { return logs; }, anim2d: editarAnimacao2d, comp: comp };

  ec = new EditorCodigo(document.getElementById('codigoArea'), {
    linguagem: 'json', espera: 600,
    aoMudar: function (t) { if (t === texto) return; if (aplicarTexto(t, false)) { salvarJa(); hist.marcar(); desenhar(); } else { texto = t; salvarJa(); } }
  });
  montarDock();
  simbolos();
  abrir(arquivoInicial());
  redimensionar();
  ajustarZoom();
  desenhar();
  window.addEventListener('resize', redimensionar);
  lacoDesenho();
})();
