# Flowlabs Hub — app do cliente + app admin

Dois projetos Android em **Java 7** (compila no **AIDE**), **sem nenhuma dependência externa**, só o Android SDK:

| Pasta | Pacote | O que é |
|---|---|---|
| `Flowlabs Hub/` | `com.flowlabs.hub` | App do **cliente** |
| `Flowlabs Hub Admin/` | `com.flowlabs.hub.admin` | App **admin** (cópia do cliente com outro pacote + painel) |
| `supabase/schema.sql` | — | Banco pronto para quando for conectar (os dois apps usam o mesmo Supabase) |

## Como abrir e gerar o APK

**No AIDE (celular):**
1. Extraia o zip numa pasta do aparelho (ex.: `AppProjects/`).
2. No AIDE, abra a pasta `Flowlabs Hub` (ou `Flowlabs Hub Admin`) e toque em **Run** (▶).
3. O código é todo em Java 7: sem lambdas (`->`), sem `::` e sem `try (...)`, que o AIDE não aceita.
   Se for mexer no código, continue usando classes anônimas (ex.: `new View.OnClickListener() { ... }`).

**No Android Studio:** *File → Open* na pasta do projeto, depois *Build → Build APK(s)*
(ou `./gradlew assembleDebug`). AGP 7.4.2, Gradle 7.6 (wrapper incluso), JDK 11 ou 17.

- compileSdk/targetSdk 29, minSdk 24 (Android 7.0+). O desfoque do Android 12+ é ativado por reflexão, então compila com o SDK 29.
- Para publicar uma versão nova, aumente `versionCode` / `versionName` em `app/build.gradle`.

## Design (v1.2)

- Visual no estilo do **FlowLabs Studio**: grafite com brilho suave, vidro, cantos bem arredondados,
  botão principal branco em pílula e ícones de contorno. Temas **Escuro**, **Claro** e **AMOLED**.
  A cor de destaque padrão é **Mono** (branco/preto), e as 8 cores antigas continuam disponíveis em Aparência.
- Splash e login **centralizados**, com a logo F· desenhada em código e o ícone do app trocado pelo da FlowLabs.
- **Hotbar** de vidro flutuante, com o item selecionado em destaque. Em paisagem ou área de trabalho vira menu lateral.
- **Sem rolagem nas telas**: listas grandes viram **páginas** (‹ 1/3 ›, ou deslize para o lado),
  e formulários grandes do admin viram **abas** (Info/Conteúdo/Venda, Dados/Saldo/Senha/Histórico,
  Status/Versão/Links/Recursos/Dev). Só as conversas rolam por dentro, como no WhatsApp.
  As páginas são calculadas para celulares a partir de ~360 × 740 dp. Em telas menores ainda existe rolagem de segurança.
- **Suporte estilo WhatsApp**: lista de conversas com horário, prévia, tique e contador de não lidas.
  A conversa tem balões, separador de data e atualização automática a cada 2 s ("tempo real").
  Também dá para abrir uma conversa direto pelo item, com o botão "Falar com o suporte".
- **Loja editável pelo admin**: tipo, nome, textos, script, link, preço, **preço promocional (riscado)**, **selo** (NOVO, PROMO…),
  destaque e visibilidade.

## Novidades visuais (v1.3)

- **Aviso flutuante de vidro** no topo, no lugar do toast, com ícone de ok ou alerta.
- **Animação de sucesso** com check desenhando e confete na compra, no resgate de código, na diária, ao criar código e ao publicar item.
- **Esqueleto animado** enquanto a loja, a biblioteca, o suporte e os detalhes carregam.
- **Saldo contando** até o valor no Início.
- **Carrossel de destaques** no Início: troca sozinho a cada 4 s e aceita deslizar, com pontinhos.
- **Transição deslizante** ao abrir ou voltar de uma página.
- **Bolinha verde de não lidas** na aba Suporte/Tickets da hotbar (atualiza a cada 10 s).
- **Anel colorido no avatar** conforme o cargo (VIP dourado, staff azul, admin vermelho).

> Se o AIDE mostrar "Invalid package declaration" em `R.java`/`BuildConfig.java`, apague a pasta `app/build`
> do projeto. Ela é gerada sozinha e pode vir de uma versão antiga.

## Conta de teste

| Nick | E-mail | Cargo |
|---|---|---|
| `Neves` | `neves@flowlabs.app` | admin |

A senha da conta de teste não fica no repositório: o código guarda só o hash (`LocalBackend.seed`).
Ela é criada na primeira abertura (dados locais) com **500 Flow Coins**.
> ⚠️ Antes de publicar, troque essa senha. No Supabase, as contas ficam no Auth.

## O que tem no app do cliente

- **Splash** com verificação de **manutenção** e de **atualização** (opcional ou obrigatória, com link do APK).
- **Login** glass: nick **ou** e-mail + senha, mostrar senha, lembrar de mim, esqueci a senha (em breve),
  **Google (em breve)**, **Criar conta (em breve**, liberável pelo admin), botões de **Site** e **Discord** (em breve até o admin colocar os links).
- **Início**: saldo, **recompensa diária**, **resgatar código**, avisos, destaques, estatísticas, atividade recente.
- **Códigos de resgate (keys)**: dão Flow Coins e/ou **dias de VIP** (o VIP vence sozinho). Código de exemplo: `FLOWLABS` (+100 FC).
- **Loja** com abas: Scripts, Jogos, APKs, Arquivos, Projetos, Sites, **Favoritos** + busca. Compra com Flow Coins.
- **Biblioteca**: itens comprados. Scripts têm "Copiar" e "Ver código". Os outros tipos têm botão de download.
- **Chat global** com atualização automática.
- **Suporte**: status online/offline, tickets com conversa e perguntas frequentes.
- **Ajustes**: perfil (foto da galeria, nick, bio), conta e segurança (e-mail, senha, sessão), carteira e histórico,
  **aparência** (Escuro / Claro / AMOLED, 8 cores de destaque, intensidade do vidro, desfoque no Android 12+, modo compacto),
  **animações** (liga/desliga, fundo animado, velocidade), **tela** (Automática / Retrato / Paisagem e **modo área de trabalho**),
  **compatibilidade do aparelho** (Android, RAM, armazenamento, blur, 64 bits, tela, Hz, com pontuação e otimização automática),
  limpar cache, restaurar aparência padrão, sobre.
- **Layouts**: retrato com barra flutuante embaixo. Paisagem e tablet com menu lateral. Modo área de trabalho com menu lateral
  com nomes, grade em colunas e tela sempre em paisagem. Ao girar a tela, o app fica na página em que estava.

## O que o admin tem a mais

- **Painel**: contas, itens, vendas, receita, tickets abertos, FC em circulação, manutenção num toque, ações rápidas.
- **Loja**: enviar script ou item novo (tipo, preço, versão, conteúdo do script, link de download), editar, ocultar, destacar, excluir.
- **Contas**: busca e filtro por cargo, editar nick, e-mail e bio, **cargo** (membro, VIP com prazo em dias, staff, admin), **banir**, **adicionar, remover ou definir saldo**
  com motivo, **redefinir senha**, histórico.
- **Códigos**: gerar keys (aleatórias tipo `FL-ABCD-1234` ou personalizadas) com moedas, dias de VIP, limite de usos,
  validade e anotação; copiar, editar, desativar e apagar; ver quantos usos cada uma teve.
- **Avisos**: criar, editar, fixar e apagar (info, aviso ou promoção).
- **Tickets**: todos os tickets, com filtro por status, resposta como equipe, fechar ou reabrir e chave "suporte online".
- **Chat**: moderação (segure uma mensagem para apagar).
- **Sistema**: manutenção e mensagem, **publicar atualização** (versionCode, versionName, link do APK, changelog, obrigatória),
  links do site e do Discord, chat ligado ou desligado, criação de contas, moedas iniciais, **valor da recompensa diária**
  e restauração dos dados de exemplo.
- Só entra quem tem cargo **staff** ou **admin**.

## Importante: hoje os dados são locais

Como o Supabase ainda não foi conectado, cada app salva os dados **no próprio aparelho**
(`LocalBackend`, arquivo `flowlabs_db.json`). Por isso, **por enquanto, o que o admin muda não aparece no app do cliente**.
Isso passa a funcionar quando os dois apps estiverem conectados ao mesmo Supabase.

## Conectar no Supabase (depois)

1. Crie o projeto no Supabase e rode `supabase/schema.sql` no SQL Editor.
2. Crie uma classe `SupabaseBackend implements Backend` (em `core/`) que faz as chamadas REST
   (`/auth/v1/token`, `/rest/v1/...`, `/rest/v1/rpc/buy_item` etc.) com `HttpURLConnection`.
   Todas as telas já chamam o backend fora da thread principal (`Async`), então a rede não trava a UI.
3. Em `core/Hub.java`, troque `new LocalBackend(c)` por `new SupabaseBackend(URL, ANON_KEY)`. Faça isso **nos dois apps**.
4. Login por nick: chame `rpc/email_for_nick` e depois faça o login com o e-mail retornado.
5. Compras: use **sempre** `rpc/buy_item`. A conferência de saldo fica no servidor, não no app.
6. Saldo pelo admin: `rpc/admin_adjust_balance`. Códigos: `rpc/redeem_code`. Diária: `rpc/claim_daily`.
   Agende `expire_vips()` (Database → Cron) para tirar o VIP de quem venceu.
7. Fotos de perfil: bucket `avatars`, caminho `<id do usuário>/foto.jpg`.

O esquema já foi testado num Postgres local. Ele cobre compra atômica, conteúdo pago visível só para quem comprou,
bloqueio do cliente alterando o próprio saldo, cargo, prazo de VIP ou diária, nick e cargo do chat vindos do servidor,
status dos tickets, resgate de códigos (uso único por conta, limite, validade) e recompensa diária.

## Estrutura do código

```
core/   Models, Backend (interface), LocalBackend, Async, Prefs, Hub
ui/     Theme, UI (kit glass), Icon (ícones desenhados em código), GlassBackground, Avatar, Toggle
pages/  Início, Loja, Item, Biblioteca, Chat, Suporte, Ticket, Ajustes (+ subpáginas)
panel/  (só no admin) Painel, Loja, Editor de item, Contas, Editor de conta, Avisos, Tickets, Sistema
Flavor.java  diferença cliente/admin (abas e nome do app)
```
