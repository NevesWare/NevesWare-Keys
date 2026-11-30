package com.nevesware.robopet

import android.content.Context

/** Configurações e memória simples do robô (fica salvo no celular). */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("robo", Context.MODE_PRIVATE)

    var robotName: String
        get() = sp.getString("name", null)?.takeIf { it.isNotBlank() } ?: "Bolt"
        set(v) = sp.edit().putString("name", v.trim()).apply()

    var creatorName: String
        get() = sp.getString("creator", null)?.takeIf { it.isNotBlank() } ?: "criador"
        set(v) = sp.edit().putString("creator", v.trim()).apply()

    var posX: Int
        get() = sp.getInt("posX", -1)
        set(v) = sp.edit().putInt("posX", v).apply()

    var posY: Int
        get() = sp.getInt("posY", 300)
        set(v) = sp.edit().putInt("posY", v).apply()

    /** Quantas vezes foi elogiado / corrigido (começo do aprendizado por reforço). */
    var praise: Int
        get() = sp.getInt("praise", 0)
        set(v) = sp.edit().putInt("praise", v).apply()

    var scold: Int
        get() = sp.getInt("scold", 0)
        set(v) = sp.edit().putInt("scold", v).apply()
}
