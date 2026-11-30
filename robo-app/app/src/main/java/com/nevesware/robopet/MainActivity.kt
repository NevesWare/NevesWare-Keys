package com.nevesware.robopet

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Tela de configuração: nome, permissões e liga/desliga. */
class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var preview: FaceView
    private lateinit var nameField: EditText
    private lateinit var creatorField: EditText
    private lateinit var btnOverlay: Button
    private lateinit var btnMic: Button
    private lateinit var btnAcc: Button
    private lateinit var btnBattery: Button
    private lateinit var btnStart: Button
    private val main = Handler(Looper.getMainLooper())
    private var demoIndex = 0

    private val demo = listOf(
        "feliz" to Mood.HAPPY, "escutando" to Mood.LISTENING, "pensando" to Mood.THINKING,
        "falando" to Mood.NEUTRAL, "triste" to Mood.SAD, "surpreso" to Mood.SURPRISED,
        "dormindo" to Mood.SLEEPING, "normal" to Mood.NEUTRAL,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        window.statusBarColor = BG
        window.navigationBarColor = BG

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(32))
        }

        col.addView(text("Seu robozinho", 26f, bold = true))
        col.addView(text("Toque no rosto para ver as expressões", 13f, color = MUTED).apply {
            setPadding(0, dp(4), 0, 0)
        })

        val demoLabel = text("", 13f, color = ACCENT).apply { gravity = Gravity.CENTER }
        preview = FaceView(this).apply {
            autoSleep = false
            setOnClickListener {
                val (label, m) = demo[demoIndex % demo.size]
                demoIndex++
                talking = false
                mood = m
                if (label == "falando") {
                    talking = true
                    main.postDelayed({ talking = false }, 2500)
                }
                if (m == Mood.HAPPY) boop()
                demoLabel.text = label
            }
        }
        col.addView(preview, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(240)))
        col.addView(demoLabel)

        col.addView(section("Identidade"))
        nameField = field("Nome do robô", prefs.robotName)
        creatorField = field("Seu nome (o criador)", prefs.creatorName)
        col.addView(nameField)
        col.addView(creatorField)

        col.addView(section("Permissões"))
        btnOverlay = button { openOverlaySettings() }
        btnMic = button { requestMic() }
        btnAcc = button { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        btnBattery = button { requestBattery() }
        listOf(btnOverlay, btnMic, btnAcc, btnBattery).forEach { col.addView(it) }

        col.addView(text(
            "Se a opção de acessibilidade aparecer bloqueada (Android 13+): vá em Configurações > Apps > RoboPet > " +
                "menu ⋮ > \"Permitir configurações restritas\", e tente de novo.",
            12f, color = MUTED,
        ).apply { setPadding(0, dp(6), 0, 0) })

        btnStart = Button(this).apply {
            textSize = 17f
            setTypeface(typeface, Typeface.BOLD)
            setOnClickListener { toggleRobot() }
        }
        col.addView(btnStart, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(60)).apply {
            topMargin = dp(20)
        })

        col.addView(section("Como usar"))
        col.addView(text(
            "• Toque no robô e fale: \"abre o WhatsApp\", \"tira uma foto\", \"liga a lanterna\", " +
                "\"abre a pasta downloads\", \"coloca um alarme pras 7\", \"pesquisa receita de bolo\", " +
                "\"clica em configurações\", \"rola pra baixo\", \"volta\", \"quem te criou?\"\n" +
                "• Arraste para mudar de lugar.\n" +
                "• Segure para abrir esta tela.\n" +
                "• Diga \"vai dormir\" para ele cochilar. Toque para acordar.",
            14f,
        ))

        val scroll = ScrollView(this).apply {
            setBackgroundColor(BG)
            addView(col)
        }
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onPause() {
        super.onPause()
        saveNames()
    }

    private fun refresh() {
        btnOverlay.text = mark(Settings.canDrawOverlays(this)) + "  Aparecer sobre outros apps"
        btnMic.text = mark(hasMic()) + "  Microfone (para te ouvir)"
        btnAcc.text = mark(accessibilityOn()) + "  Acessibilidade (para clicar e controlar)"
        btnBattery.text = mark(ignoringBattery()) + "  Rodar sempre em segundo plano"
        btnStart.text = if (RoboService.running) "Desligar robô" else "Ligar robô"
    }

    private fun toggleRobot() {
        saveNames()
        if (RoboService.running) {
            RoboService.stop(this)
            main.postDelayed({ refresh() }, 300)
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Primeiro permita aparecer sobre outros apps.", Toast.LENGTH_LONG).show()
            openOverlaySettings()
            return
        }
        if (!hasMic()) {
            requestMic()
            return
        }
        RoboService.start(this)
        main.postDelayed({ refresh() }, 300)
        moveTaskToBack(true)
    }

    private fun saveNames() {
        prefs.robotName = nameField.text.toString()
        prefs.creatorName = creatorField.text.toString()
    }

    private fun openOverlaySettings() {
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
    }

    private fun requestMic() {
        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) perms += Manifest.permission.POST_NOTIFICATIONS
        requestPermissions(perms.toTypedArray(), 1)
    }

    @Suppress("BatteryLife")
    private fun requestBattery() {
        runCatching {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }.onFailure { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refresh()
    }

    private fun hasMic() = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun ignoringBattery() = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)

    private fun accessibilityOn(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val cn = ComponentName(this, RoboAccessibilityService::class.java)
        return enabled.split(':').any {
            it.equals(cn.flattenToString(), ignoreCase = true) || it.equals(cn.flattenToShortString(), ignoreCase = true)
        }
    }

    // ---------------- helpers de UI ----------------

    private fun mark(ok: Boolean) = if (ok) "✅" else "⬜"

    private fun text(s: String, size: Float, bold: Boolean = false, color: Int = Color.WHITE) = TextView(this).apply {
        text = s
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun section(title: String) = text(title, 16f, bold = true, color = ACCENT).apply {
        setPadding(0, dp(22), 0, dp(6))
    }

    private fun field(hint: String, value: String) = EditText(this).apply {
        this.hint = hint
        setText(value)
        setTextColor(Color.WHITE)
        setHintTextColor(MUTED)
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        isSingleLine = true
    }

    private fun button(onClick: (View) -> Unit) = Button(this).apply {
        isAllCaps = false
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        textSize = 15f
        setOnClickListener { onClick(it) }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private companion object {
        const val BG = 0xFF0B0F18.toInt()
        const val ACCENT = 0xFF5CE1FF.toInt()
        const val MUTED = 0xFF8A93A6.toInt()
    }
}
