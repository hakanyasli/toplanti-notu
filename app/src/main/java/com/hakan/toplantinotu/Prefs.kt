package com.hakan.toplantinotu

import android.content.Context

/** Ayarlar yalnızca bu telefonda durur; APK'nın içinde anahtar yoktur. */
object Prefs {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("ayarlar", Context.MODE_PRIVATE)
    fun key(ctx: Context): String = sp(ctx).getString("deepgram", "").orEmpty()
    fun setKey(ctx: Context, v: String) = sp(ctx).edit().putString("deepgram", v).apply()
    fun ai(ctx: Context): Ai? = Ai.values().firstOrNull { it.name == sp(ctx).getString("yapayzeka", "") }
    fun setAi(ctx: Context, v: Ai) = sp(ctx).edit().putString("yapayzeka", v.name).apply()
    fun step(ctx: Context): Int = sp(ctx).getInt("adim", 0)
    fun setStep(ctx: Context, v: Int) = sp(ctx).edit().putInt("adim", v).apply()
    fun setDone(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("bitti", v).apply()
    fun ready(ctx: Context) = sp(ctx).getBoolean("bitti", false) && key(ctx).isNotBlank() && ai(ctx) != null
}
