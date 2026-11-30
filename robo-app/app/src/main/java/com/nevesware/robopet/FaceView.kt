package com.nevesware.robopet

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Expressões do robô. As transições entre elas são sempre suaves. */
enum class Mood { NEUTRAL, HAPPY, LISTENING, THINKING, SAD, SURPRISED, SLEEPING }

/**
 * Rosto animado desenhado a cada quadro (60/120 fps).
 *
 * O que dá a sensação de "vivo":
 *  - olhar com física de mola (um pouco de "overshoot", como olho de verdade) e sacadas aleatórias
 *  - piscadas em intervalos aleatórios, às vezes duplas, e piscada ao mudar muito o olhar
 *  - respiração (escala e sobe-desce bem sutis)
 *  - paralaxe: os olhos se movem mais que a cabeça, dando profundidade
 *  - expressões interpoladas parâmetro por parâmetro (nunca "pula" de uma pra outra)
 *  - boca que "fala" com sílabas aleatórias enquanto o TTS está falando
 *  - estica/achata quando você arrasta, e "pula" quando você toca
 *  - cochila sozinho se ficar muito tempo parado
 */
class FaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    // ---------------- API pública ----------------

    var mood: Mood = Mood.NEUTRAL
        set(value) {
            if (field != value) {
                field = value
                kick(1.2f)
            }
            flashMood = null
            if (value != Mood.SLEEPING) wakeUp()
        }

    /** Liga a animação da boca falando (sobrepõe qualquer expressão). */
    var talking = false
        set(value) {
            field = value
            if (value) wakeUp()
        }

    /** Volume do microfone 0..1, usado para "pulsar" enquanto escuta. */
    var audioLevel = 0f

    /** Se true, cochila depois de um tempo sem interação. */
    var autoSleep = true

    /** Mostra uma expressão por alguns segundos e volta para [mood]. */
    fun flash(m: Mood, seconds: Float) {
        flashMood = m
        flashUntil = time + seconds
        kick(1.5f)
        lastActivity = time
    }

    /** Toque carinhoso: pulinho + sorriso. */
    fun boop() {
        wakeUp()
        scaleVel += 5f
        flash(Mood.HAPPY, 1.3f)
    }

    fun isAsleep() = dozing || mood == Mood.SLEEPING

    fun wakeUp() {
        if (dozing) {
            dozing = false
            flash(Mood.SURPRISED, 0.6f)
        }
        lastActivity = time
    }

    fun sleep() {
        dozing = true
        flashMood = null
    }

    /** Velocidade do arrasto em px/s, para o rosto olhar e esticar na direção. */
    fun onDrag(vx: Float, vy: Float) {
        dragVX = vx
        dragVY = vy
        lastDragAt = time
        wakeUp()
    }

    // ---------------- Estado interno ----------------

    private var time = 0f
    private var lastNs = 0L
    private var lastActivity = 0f

    private var flashMood: Mood? = null
    private var flashUntil = 0f
    private var dozing = false

    private val currentMood: Mood
        get() {
            val f = flashMood
            return when {
                f != null && time < flashUntil -> f
                dozing -> Mood.SLEEPING
                else -> mood
            }
        }

    private val pose = POSES.getValue(Mood.NEUTRAL).copyOf()

    // olhar (mola)
    private var gx = 0f
    private var gy = 0f
    private var gvx = 0f
    private var gvy = 0f
    private var tgx = 0f
    private var tgy = 0f
    private var nextGazeAt = 0.5f

    // piscar
    private var blink = 0f
    private var blinkT = -1f
    private var nextBlinkAt = 1.5f
    private var doubleBlinkPending = false

    // escala (pulinho)
    private var scale = 1f
    private var scaleVel = 0f

    // arrasto
    private var dragVX = 0f
    private var dragVY = 0f
    private var lastDragAt = -10f

    // fala / microfone
    private var talk = 0f
    private var talkTarget = 0f
    private var nextSyllable = 0f
    private var level = 0f

    // ---------------- Pintura ----------------

    private var headR = 1f
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55000000 }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val shinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }
    private val eyePath = Path()
    private val cutPath = Path()
    private val mouthPath = Path()
    private val eyeRect = RectF()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        headR = min(w, h) * 0.33f
        val r = headR
        headPaint.shader = RadialGradient(
            -0.35f * r, -0.45f * r, 1.7f * r,
            intArrayOf(0xFF2B3550.toInt(), 0xFF141B2B.toInt(), 0xFF080B12.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        lastNs = 0L
    }

    override fun onDraw(canvas: Canvas) {
        val now = System.nanoTime()
        val dt = if (lastNs == 0L) 1f / 60f else ((now - lastNs) / 1e9f).coerceIn(0f, 0.05f)
        lastNs = now
        update(dt)
        renderFace(canvas)
        // Dormindo: 30 fps basta e economiza bateria. Acordado: sincronizado com a tela.
        if (currentMood == Mood.SLEEPING && flashMood == null) postInvalidateDelayed(33) else postInvalidateOnAnimation()
    }

    // ---------------- Simulação ----------------

    private fun update(dt: Float) {
        time += dt
        if (flashMood != null && time >= flashUntil) flashMood = null
        if (autoSleep && !dozing && mood == Mood.NEUTRAL && !talking && time - lastActivity > 120f) dozing = true

        val m = currentMood
        val target = POSES.getValue(m)
        val k = 1f - exp(-dt * 8f)
        for (i in 0 until N) pose[i] += (target[i] - pose[i]) * k

        updateGaze(dt, m)
        updateBlink(dt, m)

        // mola da escala (pulinho)
        val acc = 260f * (1f - scale) - 14f * scaleVel
        scaleVel += acc * dt
        scale += scaleVel * dt

        // o arrasto "solta" devagar
        if (time - lastDragAt > 0.05f) {
            val dk = 1f - exp(-dt * 7f)
            dragVX -= dragVX * dk
            dragVY -= dragVY * dk
        }

        // boca falando: sílabas aleatórias
        if (talking) {
            if (time >= nextSyllable) {
                talkTarget = if (Random.nextFloat() < 0.15f) 0.05f else 0.25f + Random.nextFloat() * 0.75f
                nextSyllable = time + 0.07f + Random.nextFloat() * 0.11f
            }
        } else {
            talkTarget = 0f
        }
        talk += (talkTarget - talk) * (1f - exp(-dt * 28f))
        level += (audioLevel - level) * (1f - exp(-dt * 14f))
    }

    private fun updateGaze(dt: Float, m: Mood) {
        val dragging = time - lastDragAt < 0.25f
        if (dragging) {
            val sp = hypot(dragVX, dragVY)
            if (sp > 50f) {
                val f = min(1f, sp / 1500f)
                tgx = dragVX / sp * f
                tgy = dragVY / sp * f
            }
        } else if (time >= nextGazeAt) {
            val ox = tgx
            val oy = tgy
            when (m) {
                Mood.THINKING -> {
                    tgx = 0.55f + rnd(-0.15f, 0.15f); tgy = -0.6f + rnd(-0.1f, 0.1f)
                    nextGazeAt = time + rnd(0.8f, 2f)
                }
                Mood.LISTENING -> {
                    tgx = rnd(-0.12f, 0.12f); tgy = rnd(-0.08f, 0.08f)
                    nextGazeAt = time + rnd(0.4f, 1.2f)
                }
                Mood.SLEEPING -> {
                    tgx = 0f; tgy = 0.35f
                    nextGazeAt = time + 2f
                }
                Mood.SAD -> {
                    tgx = rnd(-0.3f, 0.3f); tgy = 0.45f + rnd(-0.05f, 0.1f)
                    nextGazeAt = time + rnd(1f, 2.5f)
                }
                else -> {
                    if (Random.nextFloat() < 0.35f) {
                        tgx = rnd(-0.08f, 0.08f); tgy = rnd(-0.06f, 0.06f) // olha pra você
                    } else {
                        val a = rnd(0f, 2f * PI.toFloat())
                        val r = if (talking) rnd(0.15f, 0.45f) else rnd(0.35f, 0.95f)
                        tgx = cos(a) * r; tgy = sin(a) * r * 0.7f
                    }
                    nextGazeAt = time + if (talking) rnd(0.4f, 1.4f) else rnd(0.6f, 3.2f)
                }
            }
            // mudou muito o olhar? às vezes pisca junto (como gente)
            if (hypot(tgx - ox, tgy - oy) > 0.8f && blinkT < 0f && Random.nextFloat() < 0.3f) blinkT = 0f
        }
        val stiff = 170f
        val damp = 2f * sqrt(stiff) * 0.78f // levemente sub-amortecido = olhar com "vida"
        gvx += (stiff * (tgx - gx) - damp * gvx) * dt
        gvy += (stiff * (tgy - gy) - damp * gvy) * dt
        gx += gvx * dt
        gy += gvy * dt
    }

    private fun updateBlink(dt: Float, m: Mood) {
        if (blinkT < 0f && time >= nextBlinkAt && m != Mood.SLEEPING) blinkT = 0f
        if (blinkT < 0f) return
        blinkT += dt
        val p = blinkT / 0.17f
        blink = when {
            p < 0.4f -> easeIn(p / 0.4f)
            p < 0.55f -> 1f
            p < 1f -> 1f - easeOut((p - 0.55f) / 0.45f)
            else -> 0f
        }
        if (p >= 1f) {
            blinkT = -1f
            blink = 0f
            if (!doubleBlinkPending && Random.nextFloat() < 0.18f) {
                doubleBlinkPending = true
                nextBlinkAt = time + 0.08f
            } else {
                doubleBlinkPending = false
                nextBlinkAt = time + rnd(1.8f, 5.5f)
            }
        }
    }

    private fun kick(amount: Float) {
        scaleVel += amount
    }

    // ---------------- Desenho ----------------

    private fun renderFace(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = headR
        val m = currentMood
        val color = rgb(pose[CR], pose[CG], pose[CB])
        val glow = pose[GLOW]
        val sleepy = m == Mood.SLEEPING

        val breathe = sin(time * 2f * PI.toFloat() / (if (sleepy) 5.5f else 3.6f))
        val bob = breathe * r * (if (sleepy) 0.04f else 0.025f)
        val s = scale * (1f + breathe * 0.015f)
        val sx = (dragVX / 5000f).coerceIn(-0.14f, 0.14f)
        val sy = (dragVY / 5000f).coerceIn(-0.14f, 0.14f)
        val stretchX = 1f + abs(sx) - abs(sy) * 0.5f
        val stretchY = 1f + abs(sy) - abs(sx) * 0.5f

        canvas.save()
        canvas.translate(w / 2f, h / 2f + bob)
        canvas.scale(s * stretchX, s * stretchY)

        // sombra suave
        canvas.drawCircle(0f, r * 0.07f, r * 1.02f, shadowPaint)

        // anéis de escuta
        if (m == Mood.LISTENING) {
            ringPaint.strokeWidth = r * 0.035f
            ringPaint.color = withAlpha(color, (110 * (0.4f + level * 0.6f)).toInt())
            canvas.drawCircle(0f, 0f, r * (1.08f + level * 0.12f + 0.02f * sin(time * 7f)), ringPaint)
            val ph = (time * 0.8f) % 1f
            ringPaint.color = withAlpha(color, ((1f - ph) * 90).toInt())
            canvas.drawCircle(0f, 0f, r * (1.0f + ph * 0.3f), ringPaint)
        }

        // cabeça (move um pouco menos que os olhos = profundidade)
        canvas.save()
        canvas.translate(gx * r * 0.05f, gy * r * 0.05f)
        canvas.drawCircle(0f, 0f, r, headPaint)
        rimPaint.strokeWidth = r * 0.035f
        rimPaint.color = withAlpha(color, (40 + 70 * glow).toInt())
        canvas.drawCircle(0f, 0f, r, rimPaint)
        canvas.restore()

        // rosto
        canvas.save()
        canvas.translate(gx * r * 0.24f, gy * r * 0.2f)
        drawEyes(canvas, r, color, glow, m)
        drawMouth(canvas, r, color, glow)
        canvas.restore()

        if (sleepy) drawZzz(canvas, r, color)
        if (m == Mood.THINKING) drawThinkingDots(canvas, r, color)

        canvas.restore()
    }

    private fun drawEyes(canvas: Canvas, r: Float, color: Int, glow: Float, m: Mood) {
        val eyeY = -r * 0.10f
        val spacing = r * 0.40f
        val lvl = if (m == Mood.LISTENING) level else 0f
        val open = (pose[OPEN] * (1f - blink)).coerceIn(0f, 1f)
        val happy = pose[HAPPY]

        for (side in intArrayOf(-1, 1)) {
            val persp = 1f + side * gx * 0.10f // olho do lado pra onde olha fica maior
            val ew = pose[EW] * r * persp * (1f + lvl * 0.10f)
            val ehFull = pose[EH] * r * persp * (1f + lvl * 0.14f)
            val eh = max(ehFull * open, r * 0.045f)

            canvas.save()
            canvas.translate(side * spacing, eyeY + (ehFull - eh) * 0.15f)
            canvas.rotate(side * pose[TILT] * 14f) // triste: cantos internos sobem

            buildEye(ew, eh, happy)
            glowPaint.color = withAlpha(color, (26 * glow).toInt())
            glowPaint.strokeWidth = r * 0.16f
            canvas.drawPath(eyePath, glowPaint)
            glowPaint.color = withAlpha(color, (56 * glow).toInt())
            glowPaint.strokeWidth = r * 0.08f
            canvas.drawPath(eyePath, glowPaint)
            fillPaint.color = color
            canvas.drawPath(eyePath, fillPaint)

            // brilho no olho
            if (open > 0.5f && happy < 0.5f) {
                shinePaint.color = withAlpha(0xFFFFFFFF.toInt(), (110 * (1f - happy * 2f) * open).toInt())
                canvas.drawCircle(-ew * 0.18f, -eh * 0.22f, min(ew, eh) * 0.13f, shinePaint)
            }
            canvas.restore()
        }
    }

    /** Olho = retângulo arredondado; feliz = recortado por baixo virando "^". */
    private fun buildEye(w: Float, h: Float, happy: Float) {
        eyePath.reset()
        val rad = min(w, h) * 0.48f
        eyeRect.set(-w / 2f, -h / 2f, w / 2f, h / 2f)
        eyePath.addRoundRect(eyeRect, rad, rad, Path.Direction.CW)
        if (happy > 0.02f) {
            cutPath.reset()
            val cr = w * 0.78f
            cutPath.addCircle(0f, h / 2f + cr - happy * h * 0.75f, cr, Path.Direction.CW)
            eyePath.op(cutPath, Path.Op.DIFFERENCE)
        }
    }

    private fun drawMouth(canvas: Canvas, r: Float, color: Int, glow: Float) {
        val my = r * 0.40f
        val talkOpen = if (talking) talk else 0f
        val openAmt = max(pose[MO], talkOpen)
        val hw = pose[MW] * r * (1f - talkOpen * 0.25f)
        val curve = pose[MC] * r * 0.14f
        val open = openAmt * r * 0.18f

        mouthPath.reset()
        mouthPath.moveTo(-hw, my)
        mouthPath.quadTo(0f, my + curve * 2f, hw, my)
        val filled = open > r * 0.02f
        if (filled) {
            mouthPath.quadTo(0f, my + (curve + open) * 2f, -hw, my)
            mouthPath.close()
        }
        glowPaint.color = withAlpha(color, (40 * glow).toInt())
        glowPaint.strokeWidth = r * 0.13f
        canvas.drawPath(mouthPath, glowPaint)
        strokePaint.color = color
        strokePaint.strokeWidth = r * 0.055f
        canvas.drawPath(mouthPath, strokePaint)
        if (filled) {
            fillPaint.color = color
            canvas.drawPath(mouthPath, fillPaint)
        }
    }

    private fun drawZzz(canvas: Canvas, r: Float, color: Int) {
        for (i in 0..2) {
            val ph = (time * 0.35f + i / 3f) % 1f
            val a = sin(ph * PI.toFloat())
            textPaint.color = withAlpha(color, (a * 200).toInt())
            textPaint.textSize = r * (0.2f + ph * 0.16f)
            canvas.drawText("z", r * 0.55f + ph * r * 0.3f, -r * 0.55f - ph * r * 0.6f, textPaint)
        }
    }

    private fun drawThinkingDots(canvas: Canvas, r: Float, color: Int) {
        for (i in 0..2) {
            val a = 0.5f + 0.5f * sin(time * 5f - i * 0.9f)
            fillPaint.color = withAlpha(color, (60 + 160 * a).toInt())
            canvas.drawCircle(r * (0.78f + i * 0.2f), -r * (0.78f + i * 0.16f), r * (0.045f + i * 0.03f), fillPaint)
        }
    }

    private companion object {
        // índices dos parâmetros da expressão
        const val EW = 0      // largura do olho (em raios da cabeça)
        const val EH = 1      // altura do olho
        const val OPEN = 2    // abertura 0..1
        const val HAPPY = 3   // olho "^" 0..1
        const val MW = 4      // meia-largura da boca
        const val MC = 5      // curva da boca (+ sorriso, - triste)
        const val MO = 6      // boca aberta 0..1
        const val TILT = 7    // inclinação triste
        const val CR = 8
        const val CG = 9
        const val CB = 10
        const val GLOW = 11
        const val N = 12

        fun pose(
            ew: Float, eh: Float, open: Float, happy: Float,
            mw: Float, mc: Float, mo: Float, tilt: Float,
            color: Long, glow: Float,
        ): FloatArray {
            val c = color.toInt()
            return floatArrayOf(
                ew, eh, open, happy, mw, mc, mo, tilt,
                ((c shr 16) and 0xFF).toFloat(), ((c shr 8) and 0xFF).toFloat(), (c and 0xFF).toFloat(),
                glow,
            )
        }

        val POSES: Map<Mood, FloatArray> = mapOf(
            Mood.NEUTRAL to pose(0.30f, 0.42f, 1f, 0f, 0.20f, 0.35f, 0f, 0f, 0xFF5CE1FF, 0.65f),
            Mood.HAPPY to pose(0.32f, 0.40f, 1f, 1f, 0.30f, 0.90f, 0.18f, 0f, 0xFF6FF5E8, 0.95f),
            Mood.LISTENING to pose(0.34f, 0.48f, 1f, 0f, 0.14f, 0.15f, 0.05f, 0f, 0xFF7FD0FF, 1f),
            Mood.THINKING to pose(0.28f, 0.30f, 0.85f, 0.1f, 0.12f, -0.15f, 0f, 0f, 0xFF9AA8FF, 0.7f),
            Mood.SAD to pose(0.27f, 0.32f, 0.8f, 0f, 0.20f, -0.70f, 0f, 1f, 0xFF5C8DFF, 0.4f),
            Mood.SURPRISED to pose(0.36f, 0.52f, 1f, 0f, 0.12f, 0f, 0.75f, 0f, 0xFFFFE08A, 1f),
            Mood.SLEEPING to pose(0.32f, 0.42f, 0f, 0f, 0.12f, 0.10f, 0f, 0f, 0xFF4F78C8, 0.25f),
        )

        fun rnd(a: Float, b: Float) = a + Random.nextFloat() * (b - a)
        fun easeIn(t: Float) = t * t
        fun easeOut(t: Float) = 1f - (1f - t) * (1f - t)
        fun rgb(r: Float, g: Float, b: Float): Int =
            (0xFF shl 24) or (r.toInt().coerceIn(0, 255) shl 16) or (g.toInt().coerceIn(0, 255) shl 8) or b.toInt().coerceIn(0, 255)
        fun withAlpha(c: Int, a: Int): Int = (c and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)
    }
}
