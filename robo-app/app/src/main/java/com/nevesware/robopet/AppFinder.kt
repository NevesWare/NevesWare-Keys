package com.nevesware.robopet

import android.content.Context
import android.content.Intent
import android.os.SystemClock

/** Encontra um app instalado pelo nome falado. */
object AppFinder {
    data class App(val label: String, val norm: String, val pkg: String)

    private var cache: List<App> = emptyList()
    private var cacheAt = 0L

    private val aliases = mapOf(
        "zap" to "whatsapp", "zapzap" to "whatsapp", "zap zap" to "whatsapp", "whats" to "whatsapp",
        "wpp" to "whatsapp", "insta" to "instagram", "face" to "facebook", "yt" to "youtube",
        "tik tok" to "tiktok", "loja" to "play store", "loja de apps" to "play store",
        "mapa" to "maps", "mapas" to "maps", "google maps" to "maps", "relogio" to "relogio",
        "telefone" to "telefone", "discador" to "telefone", "calendario" to "agenda",
        "navegador" to "chrome", "internet" to "chrome", "email" to "gmail", "e mail" to "gmail",
        "musica" to "spotify",
    )

    fun apps(ctx: Context): List<App> {
        val now = SystemClock.elapsedRealtime()
        if (cache.isNotEmpty() && now - cacheAt < 60_000) return cache
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        cache = pm.queryIntentActivities(intent, 0)
            .map {
                val label = it.loadLabel(pm).toString()
                App(label, TextNorm.normalize(label), it.activityInfo.packageName)
            }
            .filter { it.pkg != ctx.packageName }
            .distinctBy { it.pkg }
        cacheAt = now
        return cache
    }

    fun find(ctx: Context, spoken: String): App? {
        val q = aliases[spoken] ?: spoken
        if (q.isBlank()) return null
        val qs = q.replace(" ", "")
        val list = apps(ctx)
        list.firstOrNull { it.norm == q || it.norm.replace(" ", "") == qs }?.let { return it }
        list.filter { it.norm.startsWith(q) }.minByOrNull { it.norm.length }?.let { return it }
        list.filter { it.norm.contains(q) || it.norm.replace(" ", "").contains(qs) }
            .minByOrNull { it.norm.length }?.let { return it }
        val best = list.maxByOrNull { TextNorm.similarity(it.norm, q) } ?: return null
        return if (TextNorm.similarity(best.norm, q) >= 0.6f) best else null
    }

    fun launch(ctx: Context, app: App): Boolean {
        val i = ctx.packageManager.getLaunchIntentForPackage(app.pkg) ?: return false
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        return true
    }
}
