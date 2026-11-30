package com.nevesware.robopet

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import kotlin.math.hypot

/**
 * Mantém o robô vivo em segundo plano e desenhado por cima de todos os apps.
 *  - toque: ele escuta você
 *  - arrastar: muda de lugar
 *  - segurar: abre as configurações
 */
class RoboService : Service(), VoiceController.Listener {

    companion object {
        private const val CHANNEL = "robo"
        private const val NOTIF_ID = 7
        private const val ACTION_STOP = "com.nevesware.robopet.STOP"

        @Volatile
        var running = false
            private set

        fun start(ctx: Context) {
            ctx.startForegroundService(Intent(ctx, RoboService::class.java))
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, RoboService::class.java))
        }
    }

    private val main = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs
    private lateinit var wm: WindowManager
    private lateinit var face: FaceView
    private lateinit var lp: WindowManager.LayoutParams
    private lateinit var voice: VoiceController
    private lateinit var router: CommandRouter
    private var replyMood = Mood.HAPPY
    private var sleepAfterSpeech = false
    private val backToNeutral = Runnable { face.mood = Mood.NEUTRAL }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        prefs = Prefs(this)
        startAsForeground()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        face = FaceView(this)
        val size = dp(150)
        val dm = resources.displayMetrics
        lp = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = if (prefs.posX >= 0) prefs.posX else dm.widthPixels - size - dp(4)
            y = prefs.posY
        }
        setupTouch()
        wm.addView(face, lp)

        voice = VoiceController(this, this)
        router = CommandRouter(this, prefs)

        face.mood = Mood.HAPPY
        main.postDelayed({ say("Oi, ${prefs.creatorName}! ${prefs.robotName} na área.", Mood.HAPPY) }, 700)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        main.removeCallbacksAndMessages(null)
        runCatching { voice.release() }
        runCatching { wm.removeView(face) }
        super.onDestroy()
    }

    // ---------------- toque ----------------

    private fun setupTouch() {
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var lastX = 0f
        var lastY = 0f
        var lastT = 0L
        var dragging = false
        var longPressed = false
        val longPress = Runnable {
            if (!dragging) {
                longPressed = true
                face.flash(Mood.SURPRISED, 0.6f)
                startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }

        face.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY
                    lastX = e.rawX; lastY = e.rawY; lastT = SystemClock.uptimeMillis()
                    startX = lp.x; startY = lp.y
                    dragging = false; longPressed = false
                    main.postDelayed(longPress, 650)
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (!dragging && hypot(dx, dy) > slop) {
                        dragging = true
                        main.removeCallbacks(longPress)
                    }
                    if (dragging) {
                        val now = SystemClock.uptimeMillis()
                        val dt = ((now - lastT).coerceAtLeast(1)) / 1000f
                        face.onDrag((e.rawX - lastX) / dt, (e.rawY - lastY) / dt)
                        lastX = e.rawX; lastY = e.rawY; lastT = now
                        lp.x = startX + dx.toInt()
                        lp.y = startY + dy.toInt()
                        wm.updateViewLayout(face, lp)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    main.removeCallbacks(longPress)
                    if (dragging) {
                        keepOnScreen()
                        prefs.posX = lp.x
                        prefs.posY = lp.y
                    } else if (!longPressed && e.actionMasked == MotionEvent.ACTION_UP) {
                        onTap()
                    }
                }
            }
            true
        }
    }

    private fun keepOnScreen() {
        val dm = resources.displayMetrics
        val size = lp.width
        lp.x = lp.x.coerceIn(-size / 4, dm.widthPixels - size * 3 / 4)
        lp.y = lp.y.coerceIn(0, dm.heightPixels - size)
        wm.updateViewLayout(face, lp)
    }

    private fun onTap() {
        when {
            voice.isListening -> voice.stopListening()
            voice.isSpeaking -> voice.stopSpeaking()
            face.isAsleep() -> {
                face.mood = Mood.NEUTRAL
                face.wakeUp()
                say("Oi! Tava cochilando.", Mood.HAPPY)
            }
            else -> {
                face.boop()
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    say("Preciso de permissão do microfone pra te ouvir. Me segura pra abrir as configurações.", Mood.SAD)
                } else {
                    main.postDelayed({ voice.listen() }, 150)
                }
            }
        }
    }

    // ---------------- voz ----------------

    override fun onListeningStart() {
        main.removeCallbacks(backToNeutral)
        face.mood = Mood.LISTENING
    }

    override fun onAudioLevel(level: Float) {
        face.audioLevel = level
    }

    override fun onHeard(text: String) {
        face.audioLevel = 0f
        face.mood = Mood.THINKING
        val reply = runCatching { router.handle(text) }
            .getOrElse { CommandRouter.Reply("Ops, deu um erro aqui dentro.", Mood.SAD) }
        main.postDelayed({ respond(reply) }, 350)
    }

    override fun onHearError(code: Int) {
        face.audioLevel = 0f
        face.mood = Mood.NEUTRAL
        when (code) {
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> face.flash(Mood.SAD, 1.2f)
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> say("Preciso de permissão do microfone.", Mood.SAD)
            VoiceController.ERROR_UNAVAILABLE -> say("Seu celular não tem reconhecimento de voz. Instala o app do Google.", Mood.SAD)
            SpeechRecognizer.ERROR_CLIENT -> {}
            else -> face.flash(Mood.SAD, 1f)
        }
    }

    override fun onSpeakStart() {
        main.removeCallbacks(backToNeutral)
        face.mood = replyMood
        face.talking = true
    }

    override fun onSpeakDone() {
        face.talking = false
        if (sleepAfterSpeech) {
            sleepAfterSpeech = false
            face.mood = Mood.NEUTRAL
            main.postDelayed({ face.sleep() }, 600)
        } else {
            main.postDelayed(backToNeutral, 1500)
        }
    }

    private fun respond(reply: CommandRouter.Reply) {
        reply.action?.let { action ->
            runCatching { action() }.onFailure { say("Ops, não consegui fazer isso.", Mood.SAD); return }
        }
        sleepAfterSpeech = reply.sleepAfter
        if (reply.speech.isBlank()) {
            face.mood = Mood.NEUTRAL
            face.flash(reply.mood, 1.2f)
        } else {
            say(reply.speech, reply.mood)
        }
    }

    private fun say(text: String, mood: Mood) {
        replyMood = mood
        face.mood = mood
        voice.speak(text)
    }

    // ---------------- notificação fixa (exigida pelo Android) ----------------

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Robô ativo", NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, RoboService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_robo)
            .setContentTitle("${prefs.robotName} está acordado")
            .setContentText("Toque no robô para falar com ele.")
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_robo), "Desligar", stop).build())
            .build()

        val hasMic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        when {
            Build.VERSION.SDK_INT >= 34 -> startForeground(
                NOTIF_ID, n,
                if (hasMic) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
            Build.VERSION.SDK_INT >= 30 && hasMic ->
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            else -> startForeground(NOTIF_ID, n)
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
