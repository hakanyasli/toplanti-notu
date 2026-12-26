package com.hakan.toplantinotu

import android.content.Context

/** Deepgram anahtarı yalnızca bu telefonda durur; APK'nın içinde yoktur. */
object Prefs {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("ayarlar", Context.MODE_PRIVATE)
    fun key(ctx: Context): String = sp(ctx).getString("deepgram", "").orEmpty()
    fun ready(ctx: Context) = key(ctx).isNotBlank()
    fun save(ctx: Context, key: String) {
        sp(ctx).edit().putString("deepgram", key).apply()
    }
}
