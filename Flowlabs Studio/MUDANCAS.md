# FlowLabs Studio 2.4 — novidades desta versão

## Editor de cena estilo Unity (2D e 3D)
- Acabou a gaveta por cima das ferramentas: agora tem um **painel encaixado** com 4 abas:
  - **Hierarquia** (objetos da cena), **Inspetor** (componentes), **Projeto** (pastas e assets) e **Console**.
  - Em pé: o painel fica embaixo e a vista em cima. Arraste o cabeçalho para aumentar/diminuir; tocar na aba aberta minimiza.
  - Deitado: o painel fica na direita, com a vista do lado.
- **Girar a tela**: botão na barra da esquerda e no menu ⋯ (dá para editar deitado). Em Configurações > Editor dá para travar em pé ou deitado.
- Barra de cima limpa: voltar, cena, **desfazer**, **refazer**, código (JSON), **play** e ⋯.
- Barra de ferramentas na lateral da vista: **+ objeto**, mover, girar, escalar, olhar, vista (grade, encaixe, ângulos, esqueletos, prévia), focar e girar a tela.
- **Projeto (explorador de assets)**: navega nas pastas do projeto com miniaturas.
  - Criar pasta, script (com modelos), cena, imagem (pixel art) e prefab.
  - Importar imagem, som, modelo 3D e **animação 3D**.
  - Tocar num arquivo mostra o que dá para fazer: usar como sprite/textura/fundo, folha de animação, colocar modelo na cena, abrir cena, colocar script no objeto, editar imagem, renomear (atualiza a cena), apagar.
  - **Organizar pastas**: cria cenas, scripts, img, texturas, modelos, animacoes, sons e prefabs.
- **Console**: mostra avisos e erros do editor, e o botão **Verificar cena** procura arquivos faltando, alvos que não existem, física sem colisor, falta de chão, etc. Tocar na linha leva ao objeto. "Copiar tudo" para colar no Claude.
- **Novo objeto** separado por grupos (Personagens, Formas, Mundo, Luzes, Lógica, Interface e efeitos).

## Mundo 3D
- **Terreno**: 8 estilos procedurais (planície, colinas, montanhas, ilha, dunas, cânion, crateras, vale com rio), semente, altura, tamanho, detalhe, água e visual low-poly.
- **Esculpir o terreno** com o dedo: elevar, abaixar, suavizar e achatar, com raio e força. Dois dedos continuam movendo a vista.
- **Luzes**: lâmpada, holofote, sol, ambiente e céu (aparecem como bolinha da cor da luz no editor).
- **Câmeras do jogo**: terceira pessoa, primeira pessoa, de cima, de lado (2.5D), órbita e fixa.
- Presets: Boneco jogável, NPC parado, **NPC que segue**, **Inimigo 3D**, plataforma móvel, moeda girando, porta e área de perigo.
- **Importar animação** (FBX/GLB, ex.: Mixamo) para um modelo; a lista de animações extras aparece no inspetor.

## Lógica sem programar (comportamentos)
- 15 comportamentos prontos para 2D e 3D: girar, flutuar, patrulha, seguir, projétil, 8 direções, plataforma, piscar, arrastar, destruir fora da tela, coletável, perigo, gerador, porta e câmera segue.
- **Presets de controles**: plataforma, ação, tiro/1ª pessoa, D-pad, corrida, só toque e nenhum.
- **Modelos de script**: vazio, jogador de plataforma, top-down, inimigo, coletável, porta, gerador, temporizador e jogador 3D.

## 2D
- **Editor de animação 2D**: escolhe a folha de sprites, fatia sozinho, toca nos quadros para montar cada animação, fps, loop, inicial e prévia tocando.
- Presets novos: jogador top-down, inimigo patrulha, plataforma móvel, moeda, espinho, porta e gerador.

## Editor de imagem / pixel art (novo)
- Lápis, borracha, balde, conta-gotas, linha, retângulo, círculo (contorno ou cheio), **espelho**, grade, tamanho do pincel 1–8 px, transparência.
- Zoom e mover com dois dedos, desfazer/refazer, virar, girar 90°, trocar uma cor na imagem toda, mudar tamanho (esticar ou recortar).
- Salva PNG no projeto. Abre pelo explorador do editor de cena, pelo editor de animação ou tocando numa imagem do projeto > **Editar (pixel art)**.
- Funciona deitado (ferramentas na esquerda, cores na direita).

## App
- Tudo **centralizado** na abertura (logo, nome, frase, versão e direitos) e o mesmo padrão em mensagens, títulos das folhas e telas de PIN.
- **Início cabe numa tela**: criar (App, Jogo 2D, Jogo 3D, Site) numa linha, abrir (Pasta, Importar zip, Zips) noutra e os 3 projetos recentes. Sem botão flutuante por cima dos cartões (o "+" foi para a aba Projetos).
- **Barra de baixo** nova: pílula fina; só a aba atual mostra o nome.
- Ícones novos e fáceis de reconhecer: brilho = IA/Claude, mapa = estrutura do projeto, robô = APK, controles deslizantes = ajustes, escudo = segurança.
- O designer de layouts também ganhou painéis encaixados (não cobrem mais a tela do celular).
- **Configurações completas**, por categoria:
  - Conta; **Aparência** (tema, vidro, animações, tamanho do texto); **Editor** (fonte, quebra, salvar, orientação dos editores, abrir jogos direto no editor).
  - **Acessibilidade** (texto grande, alto contraste, reduzir movimento, vibrar ao tocar, confirmar antes de apagar).
  - **Notificações** (APK pronto, erro ao compilar, som, lembrete de backup a cada X dias, testar).
  - **Segurança e privacidade** (PIN ao abrir, PIN para apagar projetos, trocar/remover PIN, bloquear prints, manter conectado).
  - **Armazenamento e backup** (pastas, espaço usado, backup de todos os projetos, chave de assinatura, limpar backups/cache).
  - **Projetos** (começo do pacote, orientação padrão), Comunidade e Sobre.

## O que testar
1. Abrir o app: splash centralizado; criar PIN em Configurações > Segurança e fechar/abrir o app.
2. Início: tudo cabe sem rolar; a barra de baixo não cobre nada.
3. Jogo 3D > Cena: painel com as 4 abas; arrastar o cabeçalho; botão girar a tela; + > Mundo > Terreno > um estilo; ferramentas de esculpir; + > Luzes.
4. Aba Projeto: Organizar pastas, importar uma imagem, tocar nela > Editar (pixel art), desenhar e salvar.
5. Jogo 2D: + > Inimigo patrulha / Moeda / Porta; ⋯ > Verificar cena; Play.
6. Compilar um APK com o app em segundo plano: chega a notificação "APK pronto".

# FlowLabs Studio 2.3 — novidades desta versão

## Editor de jogo 3D de verdade
- A cena 3D agora aparece **em 3D** no editor, e não só vista de cima:
  - 1 dedo gira a câmera em volta;
  - 2 dedos dão zoom (pinça) e arrastam a vista;
  - tocar num objeto seleciona.
- **Gizmo** de **mover**, **girar** e **escalar** (setas e anéis coloridos), com encaixe de 0,5 m e 15°.
- Vistas prontas (perspectiva, de cima, de frente, de lado), **focar** no selecionado, grade, **mostrar esqueletos** e ligar/desligar a prévia das animações.
- Objetos prontos 3D: **Boneco jogável**, **Boneco (NPC)**, Cubo, Chão, Esfera, Cilindro, Moeda, Texto/HUD, Som, **Importar modelo 3D** e **Assets do projeto**.

## Modelos 3D, personagens, esqueletos e animações
- **Importar modelos**: `.glb` (recomendado), `.gltf`, `.obj` (+`.mtl`) e `.fbx`. Eles vão para a pasta `modelos/`.
  - Dá para importar no editor de cena ou no explorador ("Importar modelo 3D").
- Ao importar, você escolhe como usar o modelo: **Personagem jogável**, **Personagem (NPC)**, **Objeto com colisão** ou **Decoração**.
- O modelo é ajustado sozinho: altura (ex.: 1,8 m), pés no chão e centralizado.
- **Boneco pronto**: um personagem com **esqueleto de verdade** (17 ossos) e cores editáveis (pele, roupa, calça, cabelo).
- **9 animações prontas**: parado, andar, correr, pular, acenar, dançar, atacar, sentar e morrer.
  - Funcionam no boneco **e em modelos importados com esqueleto humano** (nomes estilo Mixamo/Unity).
  - Modelos em **pose T** têm os braços corrigidos sozinhos.
- Animações que vêm **dentro do arquivo** (ex.: "Walk" de um GLB) também aparecem e têm prioridade.
- No inspetor, a seção **Animações e esqueleto** mostra:
  - quantos ossos o modelo tem e quantos foram reconhecidos;
  - botões para ver cada animação no editor e "usar como inicial";
  - mostrar/esconder o esqueleto.
- **Componente Personagem** (controle em 3ª pessoa):
  - joystick relativo à câmera; **A** pula, **B** corre;
  - troca as animações sozinho (parado, andar, correr, pular);
  - no jogo, arrastar o dedo gira a câmera.
- O modelo **Jogo 3D** agora vem com o Boneco jogável (C = soco).
- Qualquer projeto pode virar 3D: o Studio copia o three.js para `js/lib` e coloca no `index.html`.

## Mapa do projeto (todas as telas)
- Botão **Mapa** na tela do projeto, e "Telas" nos projetos do AIDE.
- **Projetos Android/AIDE**:
  - todas as **Activities** do AndroidManifest, com a tela inicial marcada;
  - o **layout XML** de cada uma (`setContentView` ou ViewBinding) e o **arquivo Java/Kotlin**;
  - **para onde cada tela vai** (`Intent(..., X.class)`);
  - **todos os layouts**, com quem usa cada um (Activity, Fragment, Adapter);
  - todas as classes (Activity, Fragment, Adapter, Service...), recursos (strings, cores, estilos, menus, imagens) e configuração (manifesto, gradle).
  - Tocar abre no Designer ou no editor de código, já na linha certa.
- **Projetos FlowLabs**: telas (componentes, quais têm código no `js/app.js`, para onde vão), cenas (2D/3D, objetos, scripts), scripts, código e assets.
- Busca no mapa.
- No **Designer**, o seletor de telas de um projeto Android lista **todos os layouts do app**, com quem usa cada um, mais o atalho "Código desta tela".

## O que testar no celular (2.3)
1. Novo **Jogo 3D** → **Cena**:
   - girar a câmera com 1 dedo e dar zoom com 2;
   - tocar no Boneco e mover pelo gizmo;
   - Inspetor → Animações → tocar em "dancar".
2. PLAY: andar, correr (B), pular (A), soco (C) e arrastar para girar a câmera.
3. Importar um `.glb` de personagem (ex.: baixado do Mixamo ou do Sketchfab) → "Personagem jogável" → PLAY.
4. Abrir um projeto do AIDE → **Telas** (Mapa): conferir Activities, layouts e Java. Tocar numa tela → abrir o layout no Designer.

---

# FlowLabs Studio 2.2 — novidades desta versão

## Novo nesta versão
- **Abertura (splash)**: a logo se desenha sozinha e aparece "© FlowLabs Studio. Todos os direitos reservados".
- **Login**: usuário **Neves**, senha **Gabrielnv**, com a opção "Manter conectado". "Criar conta" e "Esqueci a senha" estão como **em breve**.
  - É uma conta local: a senha está no código do app. Isso não é segurança de verdade.
- **Logo nova**, minimalista, em preto e branco. Também é o ícone do Studio e dos projetos novos.
- **Temas**: **Preto** (padrão), **Branco** e **Glass roxo**. Eles valem para o app inteiro e também para os editores visuais.
- **Tela de Configurações**:
  - tema e efeitos de vidro;
  - fonte e quebra de linha do editor, e salvamento automático;
  - pastas e backup da chave de assinatura;
  - limpar backups, conta (sair), comunidade e sobre.
- **Comunidade**:
  - Discord: **em breve**;
  - Site: tela que redireciona sozinha em 3 s;
  - Cadastro de contas: **em breve**.
  - Os links ficam em `ComunidadeActivity.SITE` e `DISCORD`.
- **Tela inicial nova**, com abas:
  - **Início**: criar App / Jogo 2D / Jogo 3D / Página web; abrir pasta; importar zip; zips do celular; recentes.
  - **Projetos**: busca, filtros (Apps, Jogos 2D, Jogos 3D, Android, Pastas) e ordem por recentes ou nome.
  - **Comunidade**.
  - **Conta**.
- **Assistente de novo projeto**:
  - 5 modelos: App exemplo, App em branco, Jogo 2D, **Jogo 3D** e Página web;
  - escolhe nome, pacote, orientação e onde salvar (FlowLabs ou **AppProjects do AIDE**).
- **Menu do projeto** na lista: abrir, preview, renomear, duplicar, exportar ou compartilhar zip, copiar para o AppProjects (AIDE), tirar da lista e apagar (com backup antes).
- **Importar QUALQUER zip**, inclusive projetos antigos do AIDE Pro e pastas comuns.
  - O Studio diz o tipo do zip (FlowLabs, Android ou pasta).
  - Você escolhe entre: atualizar a pasta de mesmo nome, criar um projeto novo (dando o nome) no FlowLabs ou no AppProjects, ou substituir outra pasta.
  - Sempre faz backup antes de substituir.
- **Editor de código melhorado**, tanto no editor de arquivos quanto no modo Código do Designer e da Cena:
  - **Copiar tudo**, **Colar**, **Substituir tudo** (troca o arquivo inteiro pelo que está copiado, ideal para colar o que o Claude mandou), **Apagar tudo** e **Selecionar tudo**;
  - Formatar (XML/JSON), Buscar, Substituir texto;
  - Quebrar linha, com os números de linha certos;
  - Fonte A- e A+.
- **Jogo 3D de verdade**:
  - three.js vem dentro do projeto e funciona offline;
  - sombras, neblina e câmera que segue o jogador;
  - física 3D simples: gravidade, caixas, pulo e gatilhos;
  - joystick e botão A, HUD.
  - O editor de cena mostra o 3D visto de cima (em metros), com campo de **altura z**, objetos prontos 3D e ajustes de câmera, luz e gravidade.

## O que testar no celular (2.2)
1. Abrir o app: a logo se desenha. Login com Neves / Gabrielnv. Com "Manter conectado" ligado, na próxima vez ele entra direto.
2. Configurações → trocar entre **Preto**, **Branco** e **Glass roxo**. Abrir o Designer e conferir que o tema acompanha.
3. **+** → **Jogo 3D** → PLAY: andar, pular e pegar as moedas. Depois abrir **Cena** e mover objetos na vista de cima.
4. Num arquivo: **Copiar tudo**, mandar para o Claude, copiar a resposta e usar **Substituir tudo**.
5. **Importar zip** de um projeto antigo do AIDE Pro, salvando no **AppProjects**, e depois abrir no AIDE.
6. Comunidade → Site (redireciona) e Discord (em breve).

---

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
