package com.nevesware.robopet

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * As "mãos" do robô: toca, rola, digita e aperta os botões do sistema.
 * Só age quando o RoboService manda (ou seja, quando você pede).
 */
class RoboAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: RoboAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun global(action: Int): Boolean = performGlobalAction(action)

    fun tap(x: Float, y: Float): Boolean {
        val p = Path().apply { moveTo(x, y) }
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p, 0, 60))
            .build()
        return dispatchGesture(g, null, null)
    }

    fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long = 320): Boolean {
        val p = Path().apply { moveTo(x1, y1); lineTo(x2, y2) }
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p, 0, durationMs))
            .build()
        return dispatchGesture(g, null, null)
    }

    /** down = ver o conteúdo de baixo (o dedo sobe). */
    fun scroll(down: Boolean): Boolean {
        val dm = resources.displayMetrics
        val x = dm.widthPixels / 2f
        val top = dm.heightPixels * 0.28f
        val bottom = dm.heightPixels * 0.72f
        return if (down) swipe(x, bottom, x, top) else swipe(x, top, x, bottom)
    }

    /** Procura na tela um texto/descrição parecido e clica nele. */
    fun clickByText(query: String): Boolean {
        val q = TextNorm.normalize(query)
        if (q.isEmpty()) return false
        val root = rootInActiveWindow ?: return false
        val candidates = mutableListOf<Pair<AccessibilityNodeInfo, Int>>()
        walk(root) { node ->
            val label = TextNorm.normalize("${node.text ?: ""} ${node.contentDescription ?: ""}")
            if (label.isNotEmpty() && node.isVisibleToUser) {
                val score = when {
                    label == q -> 0
                    label.startsWith(q) -> 1
                    label.contains(q) -> 2
                    TextNorm.similarity(label, q) > 0.75f -> 3
                    else -> -1
                }
                if (score >= 0) candidates += node to score
            }
        }
        val target = candidates.minByOrNull { it.second }?.first ?: return false
        return clickNode(target)
    }

    /** Escreve no campo de texto em foco (ou no primeiro campo editável da tela). */
    fun typeText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        var field: AccessibilityNodeInfo? = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (field?.isEditable != true) {
            field = null
            walk(root) { if (field == null && it.isEditable && it.isVisibleToUser) field = it }
        }
        val f = field ?: return false
        f.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    /** Tenta achar o botão de tirar foto do app de câmera; se não achar, toca no lugar típico dele. */
    fun pressShutter(): Boolean {
        val root = rootInActiveWindow
        if (root != null) {
            val keys = listOf("obturador", "shutter", "tirar foto", "take photo", "capturar", "capture", "botao da camera", "foto")
            var found: AccessibilityNodeInfo? = null
            walk(root) { node ->
                if (found != null) return@walk
                val label = TextNorm.normalize("${node.contentDescription ?: ""} ${node.text ?: ""} ${node.viewIdResourceName ?: ""}")
                if (keys.any { label.contains(it) } && (node.isClickable || node.parent?.isClickable == true)) found = node
            }
            found?.let { if (clickNode(it)) return true }
        }
        val dm = resources.displayMetrics
        return tap(dm.widthPixels / 2f, dm.heightPixels * 0.86f)
    }

    private fun clickNode(node: AccessibilityNodeInfo): Boolean {
        var n: AccessibilityNodeInfo? = node
        while (n != null && !n.isClickable) n = n.parent
        if (n != null && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        val r = Rect()
        node.getBoundsInScreen(r)
        return !r.isEmpty && tap(r.exactCenterX(), r.exactCenterY())
    }

    private fun walk(root: AccessibilityNodeInfo, visit: (AccessibilityNodeInfo) -> Unit) {
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.addLast(root)
        var count = 0
        while (stack.isNotEmpty() && count < 3000) {
            val n = stack.removeLast()
            count++
            visit(n)
            for (i in n.childCount - 1 downTo 0) n.getChild(i)?.let { stack.addLast(it) }
        }
    }
}
