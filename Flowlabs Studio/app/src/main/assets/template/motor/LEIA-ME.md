# Projeto FlowLabs Studio

Este projeto roda no motor **Flow** (`js/flow.js`) dentro de um WebView (HTML/CSS/JS + Canvas), offline.
Ele é editado no celular pelo FlowLabs Studio **e** por IA (Claude) via zip.

## Regras para a IA que for editar este projeto

1. Devolva **sempre o projeto inteiro** em um zip, com o `flow.json` na raiz do zip (ou dentro de uma única pasta).
2. **Não renomeie nem remova** o motor `js/flow.js`. (Para atualizar o motor, use o botão do Studio.)
3. Use **só caminhos relativos**. Sem npm, sem CDN, sem passo de build. Bibliotecas vão em `js/lib/`.
4. Para lançar uma atualização do app, **aumente `versaoCodigo`** no `flow.json` (e mude `versao`).
5. Telas de apps são **XML** em `telas/*.xml` (listadas em `flow.json` → `"telas"`). O Designer do Studio
   lê e escreve esses arquivos: o que você mudar no XML aparece no visual e vice-versa. Lógica é **código**:
   `js/app.js` (apps) e `scripts/*.js` (jogos).
6. Mantenha o `flow.json` válido. Campos extras são preservados pelo Studio.

## flow.json

| campo | exemplo | o que é |
|---|---|---|
| nome | "Meu App" | nome que aparece no celular |
| pacote | "com.seunome.meuapp" | id único do app (não pode ser com.flowlabs.studio) |
| versao | "1.0" | versão em texto |
| versaoCodigo | 1 | número inteiro; aumente a cada atualização |
| inicio | "index.html" | página inicial |
| orientacao | "retrato" \| "paisagem" \| "auto" | |
| telaCheia | false | esconde barras do sistema |
| corBarra | "#6C5CE7" | cor da barra de status |
| tipo | "app" \| "jogo" | modelo do projeto |
| telas | ["telas/inicio.xml"] | (apps) arquivos das telas |
| telaInicial | "inicio" | (apps) primeira tela |
| cena | "cenas/principal.json" | (jogos) cena inicial |

## Estrutura

```
flow.json          configuração
icon.png           ícone (512x512)
index.html         página inicial
css/estilo.css     estilos
js/flow.js         MOTOR (não renomear/remover)
js/app.js          seu código
telas/*.xml        (apps) telas (Designer: Design | Dividir | Codigo)
cenas/*.json       (jogos) cenas (editor de cena)
scripts/*.js       (jogos) scripts em JS
img/  sons/        imagens e sons
```

## Motor — funções nativas

```js
Flow.toast('Olá');            Flow.vibrar(40);
Flow.salvar('chave', valor);  Flow.ler('chave', padrao);  Flow.remover('chave');
Flow.compartilhar('texto');   Flow.abrirLink('https://...');
Flow.info();                  // {nome, pacote, versao, android, modelo, preview}
Flow.sair();                  Flow.aoVoltar(function(){ return true; /* tratou */ });
Flow.arquivo('dados.txt');    Flow.json('dados.json');   // lê arquivos do projeto
```

## Telas (apps)

HTML a mão:
```html
<section data-tela="inicio"> ... <button data-ir="config">Config</button> </section>
<section data-tela="config"> ... <button data-voltar>Voltar</button> </section>
```
```js
Flow.tela('config');  Flow.voltarTela();  Flow.telaAtual();
Flow.telas.config = { abrir: function(){}, fechar: function(){} };
```
O botão voltar do Android volta entre as telas.

### telas/*.xml (Designer)

```xml
<Tela nome="inicio" titulo="Início" fundo="#F4F3FB">
  <Barra id="barra" titulo="Meu App"/>
  <Coluna id="conteudo" preenchimento="16" espaco="12">
    <Texto id="titulo" texto="Olá" estilo="titulo"/>
    <Campo id="nome" rotulo="Nome" dica="Digite"/>
    <Botao id="ok" texto="Entrar" aoTocar="ir:sobre"/>
    <Lista id="lista"><Item titulo="A" subtitulo="..."/></Lista>
    <Abas id="abas"><Aba titulo="Um"> ... </Aba><Aba titulo="Dois"> ... </Aba></Abas>
  </Coluna>
  <Menu id="menu"><Item texto="Início" icone="🏠" tela="inicio"/></Menu>
</Tela>
```
Tags: `Coluna, Linha, Cartao, Texto, Botao, Imagem, Campo, Interruptor, Lista(Item), Abas(Aba), Menu(Item), Barra, Espaco, Divisor, Html`.
Atributos comuns: `largura, altura, margem, preenchimento, fundo ("vidro" = glass), cor, tamanhoFonte, negrito,
alinharTexto, raio, borda, sombra, opacidade, peso, espaco, alinhar, distribuir, rolavel, visivel, estiloCss, classe`.
`aoTocar`: `ir:tela | voltar | toast:texto | link:url | vibrar:40 | compartilhar:texto | sair | js:codigo`.
Tema: variáveis `--flow-primaria`, `--flow-fundo`, `--flow-superficie`, `--flow-texto`, `--flow-raio` em `css/estilo.css`.

Código:
```js
Flow.ui.texto('id', 'novo');  Flow.ui.valor('campo');  Flow.ui.mostrar('id', false);
Flow.ui.lista('lista', [{titulo:'A', subtitulo:'...'}]);  Flow.ui.adicionarItem('lista', {titulo:'B'});
Flow.ui.estilo('id', 'fundo', '#f00');  Flow.ui.aba('abas', 1);
Flow.ao('toque:id', fn);  Flow.ao('mudou:id', fn);  Flow.ao('item:lista', function(i, item){});
Flow.ao('tela:nome', fn); Flow.ao('iniciar', fn);
```

## Jogos 2D

```js
Flow.jogo.iniciar();                 // usa flow.json "cena"
Flow.jogo.encontrar('Jogador');      Flow.jogo.todos('tag');
Flow.jogo.criar('Moeda', x, y);      Flow.jogo.destruir(obj);
Flow.jogo.mudarCena('cenas/fase2.json');  Flow.jogo.reiniciar();
Flow.jogo.camera  {x, y, zoom, seguir}    Flow.jogo.var (variáveis globais)
Flow.entrada.eixoX / eixoY (joystick/setas), .botao('A'), .pressionou('A'), .toque {ativo,x,y}, .acel {x,y,z}
Flow.som.tocar('sons/pulo.mp3');     Flow.som.musica('sons/tema.mp3');
```

Script (`scripts/x.js`, componente `{"tipo":"script","arquivo":"scripts/x.js","nome":"x"}`):
```js
Flow.script('x', {
  iniciar: function (obj, jogo) {},
  atualizar: function (obj, jogo, dt) { obj.vx = Flow.entrada.eixoX * 200; },
  aoColidir: function (obj, outro, jogo) {},
  aoSeparar: function (obj, outro, jogo) {},
  aoTocar: function (obj, toque, jogo) {}
});
```
Objeto: `x, y, rotacao (graus), escalaX, escalaY, vx, vy, noChao, visivel, dados, comps.<tipo>`,
`componente(tipo), tocarAnimacao(nome), texto(t), tocarSom(), impulso(x,y), destruir()`.

Componentes: `sprite {imagem, cor, largura, altura, forma, raio, inverterX}`,
`colisor {forma: caixa|circulo, largura, altura, raio, gatilho, plataforma, deslocX, deslocY}`,
`fisica {corpo: dinamico|estatico|cinematico, massa, gravidade, atrito, quique, fixarRotacao}`,
`script {arquivo, nome}`, `animacao {imagem, colunas, linhas, anims:{nome:{quadros:[0,1],fps,loop}}, inicial}`,
`som {arquivo, tocarAoIniciar, loop, volume}`, `texto {texto, tamanho, cor, fixoNaTela}`,
`particulas {taxa, vida, velocidade, espalhamento, direcao, cor, tamanho, gravidade}`,
`tilemap {imagem, tamanho, largura, altura, dados:[...], solido, solidos:[ids], cores:[...]}`,
`malha {forma: cubo|esfera|cilindro|plano, cor, largura, profundidade, altura, imagem}` (3D).

Cena: `{nome, fundo, resolucao:{largura,altura}, gravidade:[x,y], camera:{x,y,zoom,seguir,limites}, controles:{joystick, botoes:["A","B"]}, pixelado, dimensao: "2d"|"3d", objetos:[...]}`.

## Jogos 3D

- `flow.json` com `"dimensao": "3d"` e a cena com `"dimensao": "3d"`. O `index.html` carrega `js/lib/three.min.js` (já vem no modelo Jogo 3D, funciona offline) **antes** de `js/flow.js`.
- Coordenadas em **metros**: `x` = direita, `y` = frente (o "chão" no editor de cena), `z` = altura.
- Objeto: `x, y, z, vx, vy, vz, rotacao (graus, em volta do eixo vertical), escalaX/Y/Z, noChao`.
- Componentes: `malha` (aparência) + `colisor` (usa o tamanho da malha; `gatilho: true` para atravessar) + `fisica` (`corpo: dinamico` cai com a gravidade e colide com caixas).
- Cena: `camera3d {seguir, distancia, altura}`, `luz {intensidade, ambiente, sombras}`, `gravidade3d` (m/s²), `neblina` (distância), `fundo`.
- Textos com `fixoNaTela: true` viram HUD por cima do 3D (coordenadas da `resolucao`).

```js
Flow.script('jogador', {
  atualizar: function (obj, jogo, dt) {
    obj.vx = Flow.entrada.eixoX * 6;
    obj.vy = Flow.entrada.eixoY * 6;
    if (obj.noChao && Flow.entrada.pressionou('A')) obj.vz = 9;
  }
});
```

### Modelos 3D, personagens e animações

- Coloque modelos em `modelos/` (`.glb` recomendado; também `.gltf`, `.obj` + `.mtl`, `.fbx`). O `index.html` precisa de `js/lib/three-extras.min.js` depois do `three.min.js`.
- `modelo {arquivo, ajustarAltura (m), escala, giro (graus), deslocZ, animacao, cor}` — mostra o modelo; a origem do objeto é o centro do colisor e o modelo fica com os pés embaixo.
- `boneco {altura, corPele, corRoupa, corCalca, corCabelo, animacao}` — personagem pronto, com esqueleto (THREE.Bone).
- `personagem {velocidade, corrida, pulo, animParado, animAndar, animCorrer, animPular, botaoPular, botaoCorrer, animAuto}` — controle em 3ª pessoa (joystick relativo à câmera, A pula, B corre). Precisa de `colisor` + `fisica`.
- Animações prontas: `parado, andar, correr, pular, acenar, dancar, atacar, sentar, morrer`. Funcionam no boneco e em modelos com esqueleto humano (nomes estilo Mixamo/Unity: Hips, Spine, LeftArm, LeftUpLeg...). Animações do próprio arquivo (GLB/FBX) têm prioridade pelo nome.
- No script: `obj.tocarAnimacao('acenar', true, 2)` (reinicia e segura 2 s; depois o personagem volta às animações automáticas).
- `camera3d {seguir, distancia, altura, olharAltura, girarComToque}` — arrastar o dedo na tela gira a câmera.
- `modelo.animacoes: ["animacoes/Correr.fbx", ...]` — animações em arquivos separados (ex.: Mixamo "without skin"). O nome do clipe é o nome do arquivo (`obj.tocarAnimacao('Correr')`).

### Câmeras 3D
- `camera3d.modo`: `terceira` (padrão, atrás do personagem), `primeira` (nos olhos; arrastar olha para cima/baixo), `cima` (top-down), `lado` (2.5D), `orbita` (gira sozinha, `velocidadeOrbita`), `fixa` (`x, y, z` da câmera + `alvoX, alvoY`).
- Outros campos: `seguir`, `distancia`, `altura`, `olharAltura`, `suave` (0–1), `girarComToque`, `giro` (graus iniciais).

### Luzes
- Componente `luz {luz: "ponto"|"spot"|"direcional"|"ambiente"|"ceu", cor, intensidade, alcance, angulo, corChao, sombras}` num objeto (a posição do objeto é a posição da luz).
- `luz.padrao: false` na cena desliga o sol e o céu automáticos (para cenas noturnas só com as suas luzes).

### Terreno
- Componente `terreno {tamanho (m), resolucao (4–160), estilo, semente, alturaMax, agua, nivelAgua (0–1), facetado, cores {agua, areia, grama, rocha, neve}, alturas: [...]}`.
- Estilos procedurais: `planicie, colinas, montanhas, ilha, dunas, canion, crateras, vale`. Sem `alturas` (ou com tamanho errado) o terreno é gerado pelo estilo + semente.
- `alturas` tem `(resolucao+1)²` números (metros), linha por linha; o editor de cena escreve isso quando você esculpe (elevar, abaixar, suavizar, achatar).
- A física 3D usa o terreno como chão. No script: `Flow.d3.alturaTerreno(objTerreno, objTerreno.comps.terreno, x, y)`.

## Comportamentos prontos (2D e 3D)
Componente `{"tipo": "comportamento", "preset": "...", ...campos}` — dá para ter vários no mesmo objeto.

| preset | o que faz | campos |
|---|---|---|
| `girar` | gira sem parar | `velocidade` (graus/s) |
| `flutuar` | sobe e desce | `velocidade`, `amplitude` |
| `patrulha` | vai e volta | `eixo` (x/y), `distancia`, `velocidade` |
| `seguir` | anda até o alvo | `alvo` (nome), `velocidade`, `distanciaMin`, `distanciaMax` |
| `projetil` | anda para frente e some | `velocidade`, `vida`, `destruirAoBater`, `tagAlvo` |
| `oitoDirecoes` | anda com o joystick (top-down) | `velocidade`, `girar` |
| `plataforma` | anda e pula (2D) | `velocidade`, `pulo`, `botao` |
| `piscar` | aparece e some | `intervalo`, `duracao` |
| `arrastar` | arrastar com o dedo | — |
| `destruirFora` | some ao sair da tela | `margem` |
| `coletavel` | soma na variável e some | `tagColetor`, `variavel`, `valor`, `som` |
| `perigo` | reinicia a fase (ou destrói) | `tagAlvo`, `acao` |
| `gerador` | cria cópias de um objeto | `objeto`, `intervalo`, `espalhar` |
| `porta` | vai para outra cena | `tagAlvo`, `cena`, `mensagem` |
| `cameraSegue` | a câmera segue este objeto | — |

## Controles na tela (presets)
`controles.preset` na cena: `plataforma` (joystick + A), `acao` (joystick + A, B, C), `fps` (joystick + A, B), `dpad` (cruz + A, B), `corrida` (setas ← → + A, B), `toque` e `nenhum`. Campos escritos na cena (`joystick`, `dpad`, `setas`, `botoes`) valem mais que o preset.

## Animação 2D
Componente `animacao {imagem (folha de sprites), colunas, linhas, largura, altura, anims: {nome: {quadros: [0,1,2], fps, loop}}, inicial}`. No script: `obj.tocarAnimacao('andar')`. O editor de cena tem um editor visual (tocar nos quadros da folha) e o Studio tem um editor de pixel art para desenhar a folha.
