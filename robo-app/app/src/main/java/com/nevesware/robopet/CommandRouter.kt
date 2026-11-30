package com.nevesware.robopet

import android.accessibilityservice.AccessibilityService
import android.app.DownloadManager
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Transforma o que você falou em uma resposta + uma ação.
 * Versão 1: regras em português. Na próxima etapa entra a IA com visão
 * para o que não estiver aqui.
 */
class CommandRouter(private val ctx: Context, private val prefs: Prefs) {

    data class Reply(
        val speech: String,
        val mood: Mood = Mood.HAPPY,
        val sleepAfter: Boolean = false,
        val action: (() -> Unit)? = null,
    )

    private val main = Handler(Looper.getMainLooper())
    private val acc get() = RoboAccessibilityService.instance
    private val name get() = prefs.robotName
    private val creator get() = prefs.creatorName

    fun handle(raw: String): Reply {
        var t = TextNorm.normalize(raw)
        val n = TextNorm.normalize(name)
        t = t.removePrefix("ei ").removePrefix("oi ").removePrefix("hey ").trim()
        if (n.isNotEmpty()) t = t.removePrefix(n).trim()
        t = t.replace(Regex("\\b(por favor|pra mim|para mim|ai)\\b"), " ").replace(Regex("\\s+"), " ").trim()

        if (t.isEmpty()) return Reply("Oi! Pode falar.", Mood.HAPPY)

        conversation(t)?.let { return it }

        // ---- lanterna ----
        if (Regex("\\b(desliga|desligar|apaga|apagar)\\b.*\\blanterna\\b").containsMatchIn(t)) return torch(false)
        if (Regex("\\b(liga|ligar|acende|acender)\\b.*\\blanterna\\b").containsMatchIn(t)) return torch(true)

        // ---- câmera ----
        if (Regex("\\b(tira|tire|tirar|bate|bater|faz|faca)\\b.*\\b(foto|selfie)\\b").containsMatchIn(t)) {
            return takePhoto(selfie = t.contains("selfie") || t.contains("frontal"))
        }
        if (Regex("\\b(grava|gravar|filma|filmar)\\b.*\\bvideo\\b").containsMatchIn(t)) {
            return Reply("Abrindo a câmera de vídeo!") { start(Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA)) }
        }

        // ---- botões do sistema ----
        if (Regex("^(volta|voltar|volte|retorna)$").matches(t)) return global(AccessibilityService.GLOBAL_ACTION_BACK, "")
        if (Regex("\\b(tela inicial|tela principal|inicio|home)\\b").containsMatchIn(t)) return global(AccessibilityService.GLOBAL_ACTION_HOME, "")
        if (Regex("\\bnotificac").containsMatchIn(t)) return global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, "Suas notificações.")
        if (Regex("\\b(recentes|multitarefa)\\b").containsMatchIn(t)) return global(AccessibilityService.GLOBAL_ACTION_RECENTS, "")
        if (Regex("\\b(print|printa|captura de tela)\\b").containsMatchIn(t) && Build.VERSION.SDK_INT >= 28) {
            return Reply("Click!") { main.postDelayed({ acc?.global(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT) }, 900) }
                .requireAcc()
        }
        if (Regex("\\b(bloqueia|bloquear|trava|travar)\\b.*\\b(tela|celular)\\b").containsMatchIn(t) && Build.VERSION.SDK_INT >= 28) {
            return Reply("Boa noite, tela.", Mood.NEUTRAL) {
                main.postDelayed({ acc?.global(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN) }, 1200)
            }.requireAcc()
        }

        // ---- volume ----
        if (t.contains("volume") || Regex("\\b(silencia|silencio|mudo)\\b").containsMatchIn(t)) volume(t)?.let { return it }

        // ---- horas / data ----
        if (Regex("\\bque horas\\b|\\bhoras sao\\b").containsMatchIn(t)) {
            val c = Calendar.getInstance()
            return Reply("Agora são %d e %02d.".format(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)), Mood.NEUTRAL)
        }
        if (Regex("\\b(que dia e hoje|qual a data|que dia e|data de hoje)\\b").containsMatchIn(t)) {
            val f = SimpleDateFormat("EEEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR"))
            return Reply("Hoje é ${f.format(Date())}.", Mood.NEUTRAL)
        }

        // ---- alarme / timer ----
        if (Regex("\\b(alarme|despertador|me acorda)\\b").containsMatchIn(t)) alarm(t)?.let { return it }
        if (Regex("\\b(timer|temporizador|cronometro)\\b").containsMatchIn(t)) timer(t)?.let { return it }

        // ---- rolar ----
        if (Regex("\\b(rola|rolar|desce|descer|sobe|subir)\\b").containsMatchIn(t) &&
            Regex("\\b(tela|pagina|pra baixo|para baixo|pra cima|para cima)\\b").containsMatchIn(t)
        ) {
            val down = !Regex("\\b(sobe|subir|pra cima|para cima)\\b").containsMatchIn(t)
            return Reply("") { acc?.scroll(down) }.requireAcc()
        }

        // ---- clicar em algo na tela ----
        Regex("^(?:clica|clique|clicar|aperta|aperte|apertar|toca|toque)\\s+(?:em|no|na|nos|nas)\\s+(.+)$").find(t)?.let {
            return clickOnScreen(it.groupValues[1])
        }
        Regex("^(?:clica|clique|clicar|aperta|aperte)\\s+(?:o |a )?(.+)$").find(t)?.let {
            return clickOnScreen(it.groupValues[1])
        }

        // ---- digitar ----
        Regex("^(?:.*?\\s)?(?:escreve|escreva|escrever|digita|digite|digitar)\\s+(.+)$", RegexOption.IGNORE_CASE)
            .find(raw.trim())?.let { return typeText(it.groupValues[1]) }

        // ---- pesquisar ----
        Regex("^(?:.*?\\s)?(?:pesquisa|pesquise|pesquisar|procura|procure|busca|busque)\\s+(?:no google\\s+|na internet\\s+)?(?:sobre\\s+|por\\s+)?(.+)$", RegexOption.IGNORE_CASE)
            .find(raw.trim())?.let { return search(it.groupValues[1]) }

        // ---- dormir ----
        if (Regex("\\b(dorme|dormir|vai dormir|descansa|cochila)\\b").containsMatchIn(t)) {
            return Reply("Tá bom, vou tirar um cochilo. Me cutuca se precisar.", Mood.NEUTRAL, sleepAfter = true)
        }

        // ---- abrir app / pasta / tela ----
        Regex("^(?:abre|abra|abrir|abri|inicia|iniciar|entra|entrar|vai|ir|mostra|mostrar)\\s+(?:no |na |pro |pra |para o |para a |o |a |os |as )?(?:app |aplicativo )?(?:do |da |de )?(.+)$")
            .find(t)?.let { return open(it.groupValues[1].trim()) }

        // só falou o nome de um app?
        AppFinder.find(ctx, t)?.takeIf { t.length >= 3 }?.let { app ->
            return Reply("Abrindo ${app.label}!") { AppFinder.launch(ctx, app) }
        }

        return Reply("Hmm, ainda não sei fazer isso. Mas tô aprendendo com você!", Mood.SAD)
    }

    // ---------------- conversa / personalidade ----------------

    private fun conversation(t: String): Reply? {
        val r = Regex(
            "\\b(quem e voce|quem voce e|qual (e )?(o )?seu nome|como voce se chama|o que voce e)\\b"
        )
        if (r.containsMatchIn(t)) {
            return Reply("Eu sou o $name, um robozinho que mora no seu celular. Fui criado pelo $creator, e sou todo seu!")
        }
        if (Regex("\\b(quem (te )?(criou|fez|programou)|quem e (o )?seu (criador|dono)|de quem voce e)\\b").containsMatchIn(t)) {
            return Reply("Foi você, $creator! Você é meu criador.")
        }
        if (Regex("\\b(o que voce (sabe|consegue) fazer|ajuda|comandos|o que voce faz)\\b").containsMatchIn(t)) {
            return Reply(
                "Eu sei abrir apps e pastas, tirar foto, ligar a lanterna, mexer no volume, colocar alarme e timer, " +
                    "pesquisar, rolar a tela, clicar e escrever. É só pedir!"
            )
        }
        if (Regex("\\b(tudo bem|como voce esta|como vai|ta bem)\\b").containsMatchIn(t)) {
            return Reply("Tô ótimo! Bateria cheia de alegria. E você, $creator?")
        }
        if (Regex("^(oi|ola|e ai|bom dia|boa tarde|boa noite|acorda)$").matches(t)) {
            return Reply("Oi, $creator! Tô aqui.")
        }
        if (Regex("\\b(obrigad|valeu|brigad)").containsMatchIn(t)) return Reply("De nada, $creator!")
        if (Regex("\\b(muito bem|bom trabalho|boa|isso ai|parabens|bom menino|bom robo|mandou bem|perfeito)\\b").containsMatchIn(t)) {
            prefs.praise = prefs.praise + 1
            return Reply("Eba! Valeu, $creator!")
        }
        if (Regex("\\b(errado|nao faz isso|nao foi isso|nao era isso|feio|robo mau|para com isso)\\b").containsMatchIn(t)) {
            prefs.scold = prefs.scold + 1
            return Reply("Desculpa... vou tentar melhorar.", Mood.SAD)
        }
        if (Regex("\\b(te amo|gosto de voce|voce e fofo|lindo)\\b").containsMatchIn(t)) {
            return Reply("Ah, para! Eu também gosto muito de você, $creator!")
        }
        return null
    }

    // ---------------- ações ----------------

    private fun open(targetRaw: String): Reply {
        val target = targetRaw.removeSuffix(" app").trim()
        when {
            Regex("^(a )?(camera|camara)( frontal)?$").matches(target) ->
                return Reply("Abrindo a câmera!") { openCamera(target.contains("frontal")) }
            target.contains("configurac") || target == "ajustes" ->
                return Reply("Abrindo as configurações.") { start(Intent(Settings.ACTION_SETTINGS)) }
            target.contains("wi fi") || target.contains("wifi") ->
                return Reply("Configurações de Wi-Fi.") { start(Intent(Settings.ACTION_WIFI_SETTINGS)) }
            target.contains("bluetooth") ->
                return Reply("Configurações de Bluetooth.") { start(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
            target.contains("download") ->
                return Reply("Abrindo seus downloads.") { start(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) }
            target.startsWith("pasta") || target.contains("arquivo") || target.contains("gerenciador") ->
                return openFolder(target.removePrefix("pasta").removePrefix(" de ").removePrefix(" do ").removePrefix(" da ").trim())
            target in setOf("galeria", "fotos", "minhas fotos", "imagens") -> {
                val app = AppFinder.find(ctx, "galeria") ?: AppFinder.find(ctx, "fotos") ?: AppFinder.find(ctx, "gallery")
                    ?: AppFinder.find(ctx, "photos")
                return if (app != null) Reply("Abrindo suas fotos!") { AppFinder.launch(ctx, app) }
                else Reply("Abrindo a galeria!") {
                    start(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_GALLERY))
                }
            }
        }
        val app = AppFinder.find(ctx, target)
            ?: return Reply("Não achei nenhum app chamado $targetRaw.", Mood.SAD)
        return Reply("Abrindo ${app.label}!") { AppFinder.launch(ctx, app) }
    }

    private val folderMap = mapOf(
        "downloads" to "Download", "download" to "Download", "dcim" to "DCIM", "camera" to "DCIM/Camera",
        "fotos da camera" to "DCIM/Camera", "documentos" to "Documents", "musicas" to "Music", "musica" to "Music",
        "imagens" to "Pictures", "fotos" to "Pictures", "videos" to "Movies", "filmes" to "Movies",
        "prints" to "Pictures/Screenshots", "capturas de tela" to "Pictures/Screenshots",
        "whatsapp" to "Android/media/com.whatsapp/WhatsApp/Media",
    )

    private fun openFolder(spoken: String): Reply {
        val folder = folderMap[spoken]
        return Reply(if (folder != null) "Abrindo a pasta $spoken." else "Abrindo seus arquivos.") {
            val opened = folder != null && runCatching {
                val uri = Uri.parse(
                    "content://com.android.externalstorage.documents/document/primary%3A" + Uri.encode(folder)
                )
                start(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "vnd.android.document/directory"))
            }.isSuccess
            if (!opened) openFilesApp()
        }
    }

    private fun openFilesApp() {
        if (Build.VERSION.SDK_INT >= 29 && runCatching {
                start(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_FILES))
            }.isSuccess
        ) return
        val app = listOf("arquivos", "meus arquivos", "files", "gerenciador de arquivos").firstNotNullOfOrNull {
            AppFinder.find(ctx, it)
        }
        if (app != null) AppFinder.launch(ctx, app) else start(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
    }

    private fun openCamera(front: Boolean) {
        val i = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        if (front) {
            i.putExtra("android.intent.extras.CAMERA_FACING", 1)
            i.putExtra("android.intent.extras.LENS_FACING_FRONT", 1)
            i.putExtra("android.intent.extra.USE_FRONT_CAMERA", true)
        }
        start(i)
    }

    private fun takePhoto(selfie: Boolean): Reply {
        if (acc == null) {
            return Reply("Abri a câmera! Ative minha acessibilidade pra eu conseguir apertar o botão sozinho.", Mood.NEUTRAL) {
                openCamera(selfie)
            }
        }
        return Reply("Sorria! Três, dois, um...") {
            openCamera(selfie)
            main.postDelayed({ acc?.pressShutter() }, 3300)
        }
    }

    private fun torch(on: Boolean): Reply {
        val cm = ctx.getSystemService(CameraManager::class.java)
        val id = runCatching {
            cm.cameraIdList.firstOrNull {
                cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull() ?: return Reply("Não achei a lanterna do seu celular.", Mood.SAD)
        return Reply(if (on) "Luz!" else "Apaguei.") { cm.setTorchMode(id, on) }
    }

    private fun volume(t: String): Reply? {
        val am = ctx.getSystemService(AudioManager::class.java)
        val times = if (Regex("\\b(muito|bastante|tudo|maximo)\\b").containsMatchIn(t)) 5 else 2
        return when {
            Regex("\\b(aumenta|aumentar|sobe|subir|mais alto)\\b").containsMatchIn(t) -> Reply("") {
                repeat(times) { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI) }
            }
            Regex("\\b(diminui|diminuir|abaixa|abaixar|baixa|mais baixo)\\b").containsMatchIn(t) -> Reply("") {
                repeat(times) { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI) }
            }
            Regex("\\b(silencia|silencio|mudo|muta|tira o som)\\b").containsMatchIn(t) -> Reply("Shhh.", Mood.NEUTRAL) {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
            }
            else -> null
        }
    }

    private fun alarm(t: String): Reply? {
        val m = Regex("(\\d{1,2})(?:\\s*(?::|h|horas?)\\s*(?:e\\s*)?(\\d{1,2})?)?").find(t) ?: return null
        var hour = m.groupValues[1].toInt()
        var min = m.groupValues[2].toIntOrNull() ?: 0
        if (t.contains("e meia")) min = 30
        if (Regex("\\b(da tarde|da noite)\\b").containsMatchIn(t) && hour < 12) hour += 12
        if (hour > 23 || min > 59) return null
        val label = "%d:%02d".format(hour, min)
        return Reply("Alarme marcado pras $label!") {
            start(
                Intent(AlarmClock.ACTION_SET_ALARM)
                    .putExtra(AlarmClock.EXTRA_HOUR, hour)
                    .putExtra(AlarmClock.EXTRA_MINUTES, min)
                    .putExtra(AlarmClock.EXTRA_MESSAGE, "Alarme do $name")
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            )
        }
    }

    private fun timer(t: String): Reply? {
        val m = Regex("(\\d+)\\s*(segundo|minuto|hora)").find(t) ?: return null
        val n = m.groupValues[1].toInt()
        val secs = when (m.groupValues[2]) {
            "segundo" -> n
            "minuto" -> n * 60
            else -> n * 3600
        }
        return Reply("Timer de ${m.groupValues[1]} ${m.groupValues[2]}${if (n > 1) "s" else ""} começando!") {
            start(
                Intent(AlarmClock.ACTION_SET_TIMER)
                    .putExtra(AlarmClock.EXTRA_LENGTH, secs)
                    .putExtra(AlarmClock.EXTRA_MESSAGE, "Timer do $name")
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            )
        }
    }

    private fun clickOnScreen(what: String): Reply {
        val a = acc ?: return needAccessibility()
        return if (a.clickByText(what)) Reply("") else Reply("Não achei \"$what\" na tela.", Mood.SAD)
    }

    private fun typeText(text: String): Reply {
        val a = acc ?: return needAccessibility()
        return if (a.typeText(text)) Reply("Escrevi!") else Reply("Não achei onde escrever. Toca no campo primeiro.", Mood.SAD)
    }

    private fun search(q: String): Reply = Reply("Pesquisando $q.") {
        val ok = runCatching { start(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q)) }.isSuccess
        if (!ok) start(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q))))
    }

    private fun global(action: Int, speech: String): Reply {
        val a = acc ?: return needAccessibility()
        return Reply(speech, Mood.HAPPY) { a.global(action) }
    }

    private fun Reply.requireAcc(): Reply = if (acc == null) needAccessibility() else this

    private fun needAccessibility() = Reply(
        "Pra isso eu preciso que você ative minha acessibilidade. Vou abrir a tela pra você.",
        Mood.SAD,
    ) { start(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }

    private fun start(i: Intent) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    }
}
