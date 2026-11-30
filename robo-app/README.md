# RoboPet 🤖

Um robozinho que vive na tela do seu Android. É um rosto animado que flutua por cima dos apps,
ouve sua voz e controla o celular.

## Como instalar

**Opção 1: baixar o APK pronto (mais fácil)**
1. No GitHub, abra a aba **Actions** → **RoboPet APK** → a execução mais recente.
2. Em **Artifacts**, baixe `RoboPet-apk` (é um .zip com o `app-debug.apk`).
3. Mande o APK pro celular, abra e permita "instalar apps desconhecidos".

**Opção 2: Android Studio**
Abra a pasta `robo-app` no Android Studio e aperte ▶ com o celular conectado no USB.

## Primeiro uso
1. Abra o app, coloque o nome do robô e o seu nome.
2. Ative as 4 permissões (sobrepor apps, microfone, acessibilidade, bateria).
   - Android 13+: se a acessibilidade aparecer bloqueada, vá em Configurações → Apps → RoboPet →
     menu ⋮ → "Permitir configurações restritas".
3. Toque em **Ligar robô**.

## Usando
- **Tocar** no robô: ele escuta. Exemplos:
  "abre o WhatsApp", "abre a câmera", "tira uma foto", "tira uma selfie", "liga a lanterna",
  "abre a pasta downloads", "abre a galeria", "aumenta o volume", "que horas são",
  "coloca um alarme pras 7 e meia", "timer de 5 minutos", "pesquisa receita de bolo",
  "clica em configurações", "escreve oi tudo bem", "rola pra baixo", "volta", "tela inicial",
  "tira um print", "quem é você?", "quem te criou?", "vai dormir"
- **Arrastar**: muda de lugar.
- **Segurar**: abre a tela de configuração.
- Elogie ("muito bem!") ou corrija ("errado!"): ele reage, e isso fica guardado.

## Estrutura
| Arquivo | O que faz |
|---|---|
| `FaceView.kt` | O rosto: física de mola no olhar, piscadas, respiração, expressões interpoladas |
| `RoboService.kt` | Mantém o robô na tela em segundo plano; toque, arrasto e voz |
| `VoiceController.kt` | Reconhecimento de fala e voz (pt-BR) |
| `CommandRouter.kt` | Entende o pedido e decide a ação |
| `RoboAccessibilityService.kt` | As "mãos": clicar, rolar, digitar, botões do sistema |
| `AppFinder.kt` | Acha o app pelo nome falado |

## Próximas etapas
- IA com visão (ver a tela e fazer qualquer tarefa passo a passo)
- Memória e aprendizado por reforço com o que você ensina
- Palavra de ativação ("Ei, Bolt") sem precisar tocar
