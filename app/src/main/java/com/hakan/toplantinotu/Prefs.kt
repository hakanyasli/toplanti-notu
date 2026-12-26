package com.hakan.toplantinotu

import android.content.Context

/** E-posta ve Deepgram anahtarı yalnızca bu telefonda durur; APK'nın içinde yoktur. */
object Prefs {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("ayarlar", Context.MODE_PRIVATE)
    fun email(ctx: Context): String = sp(ctx).getString("email", "").orEmpty()
    fun key(ctx: Context): String = sp(ctx).getString("deepgram", "").orEmpty()
    fun ready(ctx: Context) = email(ctx).isNotBlank() && key(ctx).isNotBlank()
    fun save(ctx: Context, email: String, key: String) {
        sp(ctx).edit().putString("email", email).putString("deepgram", key).apply()
    }
}
