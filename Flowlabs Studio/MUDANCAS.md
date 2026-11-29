# FlowLabs Studio 2.1 — o que mudou e o que testar

Projeto AIDE (Java puro, sem AndroidX, sem lambdas, minSdk 21 / target 29 / compile 29), pacote `com.flowlabs.studio`.
Interface toda em código, textos em português.

## Mudou

### Interface glass
- Fundo escuro com gradiente roxo/azul e luzes que se movem devagar. O desfoque é real (RenderEffect) no Android 12+, aplicado por reflexão. Nas versões antigas usa camadas translúcidas.
- Painéis de vidro com borda de 1 dp, cantos de 16 a 26 dp, folhas de baixo (bottom sheets) com desfoque atrás e animações curtas.
- Ícones desenhados em código (`Ui.Icone`), sem PNGs.

### Projetos e pastas (igual ao AIDE)
- A lista mostra **Pastas abertas** e **Projetos**.
- **+ > Abrir pasta do celular** abre qualquer pasta: projetos do AIDE (`/sdcard/AppProjects`), projetos FlowLabs ou pastas soltas.
- Projetos Android do AIDE são detectados pelo `AndroidManifest.xml`. Eles ganham atalhos **Layouts** (editor visual) e **Java**, além de cores de sintaxe para Java/XML/Gradle.
- Projetos FlowLabs: criar (APP ou JOGO), importar zip, duplicar, apagar, exportar.
- Explorador de arquivos: abrir, renomear, duplicar, apagar, criar arquivo/pasta, ver imagens, tocar sons e adicionar mídia da galeria.

### Designer estilo Android Studio: Design | Dividir | Código
- As telas dos apps agora são **XML** em `telas/*.xml`, listadas no `flow.json` (`"telas"`, `"telaInicial"`). Os blocos e o `telas.json` saíram.
- **Design**:
  - adicione componentes tocando ou arrastando;
  - segure um componente para movê-lo;
  - use a árvore de componentes e o painel de atributos (campos próprios de cada componente + "Todos os atributos").
- **Dividir**: o preview em cima e o XML embaixo. Ao editar o XML, o preview muda. Ao tocar no visual, a linha do código fica marcada. Ao tocar no código, o componente é selecionado.
- **Código**: o XML puro, com números de linha, cores e barra de símbolos.
- Erros de XML aparecem com a linha. O visual mantém a última versão válida.
- O botão **"Código ao tocar"** cria (ou acha) `Flow.ao('toque:id', ...)` no `js/app.js` e abre o editor nessa linha.
- O **mesmo Designer abre `res/layout/*.xml` de projetos Android**:
  - views suportadas: LinearLayout, FrameLayout, RelativeLayout (aproximado), ScrollView, TextView, Button, EditText, ImageView, CheckBox, Switch e outras;
  - resolve `@string`, `@color` e `@drawable`;
  - salva no formato do Android Studio, com um atributo por linha.

### Lógica = código
- Apps: `js/app.js`. Jogos: `scripts/*.js` (componente Script). O editor de blocos e o de nós foram removidos.

### Editor de cena 2D (jogos, estilo Unity)
- Ferramentas mover, girar e escalar, grade e encaixe, pinça para zoom e moldura da câmera.
- Hierarquia: subir, descer, duplicar, ativar/desativar e apagar.
- Inspetor com Transform e os componentes Sprite, Colisor, Física, Script, Animação, Som, Texto, Partículas, Tilemap e Malha 3D (fase 4).
- Pintar e apagar tiles no Tilemap.
- Objetos prontos (Jogador cria `scripts/jogador.js`), configurações da cena (resolução, gravidade, câmera seguindo, joystick e botões), várias cenas e cena inicial.
- Modo **Código** com o JSON da cena. **PLAY** abre o preview direto na cena que está sendo editada.

### Motor `js/flow.js` (2.0)
- Telas: `data-tela`, `data-ir`, `data-voltar`, `Flow.tela()`, `Flow.voltarTela()`, `Flow.telas.x.abrir`. Telas em XML viram HTML.
- Nativos: toast, vibrar, salvar, ler, remover, compartilhar, abrirLink, info, sair, aoVoltar, arquivo e json.
- Jogo 2D:
  - física por caixa/círculo, gatilhos, plataformas e tilemap sólido;
  - câmera que segue o jogador, com limites;
  - joystick e botões na tela, teclado, toque e acelerômetro;
  - som, partículas, animação por quadros e textos de HUD.
- 3D: uma cena com `"dimensao":"3d"` usa `js/lib/three.min.js` se o arquivo estiver no projeto.
- Erros de script aparecem no console do preview como `arquivo:linha`. Tocar no erro abre o arquivo na linha.

### Fluxo com o Claude (sem API)
- **Claude** (barra do projeto): você escreve o pedido. O Studio gera o zip e copia um texto pronto com as regras, para colar no Claude junto com o zip.
- Quando o Claude devolver o zip, toque nele (no app do Claude ou em Downloads) e escolha **"Abrir com FlowLabs"**. O Studio substitui o projeto de mesmo nome ou deixa você escolher a pasta.
- Antes de substituir, ele sempre salva um **backup** em `/FlowLabs/zips/backup` (guarda os 10 mais novos).
- Importar zip: SUBSTITUI a pasta inteira. Projetos FlowLabs só são aceitos com `flow.json`. Projetos Android precisam de `build.gradle` ou `AndroidManifest.xml`.

### Compilar APK (FlowLabs)
- Sem Gradle: usa o próprio APK do Studio como casca e edita o manifesto binário:
  - troca pacote, nome e versão;
  - remove as permissões de arquivos/instalação, o provider e as telas só do Studio (`PastaActivity`, `ImportarActivity`).
- Troca o ícone, coloca o projeto em `assets/app/`, alinha os arquivos guardados sem compressão e assina em v1 (SHA-256 + RSA 2048, certificado montado à mão).
- A chave fica em `/FlowLabs/.assinatura`. **Faça backup dessa pasta.**
- Depois de compilar: Instalar (PackageInstaller) e Compartilhar.
- Projetos Java do AIDE **não** são compilados aqui: isso precisa do compilador Java do AIDE. Edite no Studio e compile no AIDE (é a mesma pasta).

## Testado no PC (não testado ainda em celular)
- Compila com ECJ em modo Java 7 (regras do AIDE) contra o framework do Android 10, sem lambdas.
- APK gerado a partir de uma casca de teste:
  - o manifesto foi conferido com androguard (pacote, versão, nome, permissões, activities removidas);
  - a assinatura v1 foi verificada com `jarsigner`, inclusive reaproveitando a chave salva.
- Motor: app de exemplo (telas XML, campo, lista, navegação, voltar) e jogo de exemplo (pulo, moedas, espinho → reinicia, joystick) rodaram no Chromium sem erros.
- Designer:
  - Design, Dividir e Código sincronizados;
  - erro de XML mostrado com a linha;
  - arrastar e tocar para adicionar;
  - layout Android com `@string`, `@color` e `@drawable`.
- Editor de cena: arrastar com encaixe, pintar tiles, criar objeto com script e editar o JSON.

## O que testar no celular
1. Abrir o app → permitir armazenamento → criar **Novo aplicativo** → abrir o **Designer**:
   - arrastar um Botão;
   - mudar o texto nos atributos;
   - ir para **Dividir** e editar o XML;
   - tocar no ▶ (preview).
2. No Designer, use **Código ao tocar** num botão, escreva `Flow.toast('oi')` e confira no preview.
3. **Abrir pasta** → `AppProjects` → um projeto do AIDE:
   - **Layouts** abre o XML no visual;
   - mude algo e confira que o AIDE vê a mudança.
4. **Novo jogo 2D** → **Cena**:
   - mova objetos;
   - pinte tiles;
   - aperte PLAY (joystick e botão A).
5. **Claude** → escreva um pedido → envie o zip → quando o Claude devolver, toque no zip → **Abrir com FlowLabs**.
6. **APK** → Compilar → Instalar. Atualize o `versaoCodigo` e instale por cima: a chave tem que ser a mesma.
7. No Android 12+, confira o desfoque das folhas e do fundo.
