package com.hakan.toplantinotu

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Kullanıcının seçebildiği yapay zekâ uygulamaları. Kendi hesabı kullanılır. */
enum class Ai(val title: String, val company: String, val pkg: String, val color: String) {
    CHATGPT("ChatGPT", "OpenAI", "com.openai.chatgpt", "#0E8F6E"),
    CLAUDE("Claude", "Anthropic", "com.anthropic.claude", "#B8573A"),
    GEMINI("Gemini", "Google", "com.google.android.apps.bard", "#3367D6");

    fun installed(ctx: Context) = ctx.packageManager.getLaunchIntentForPackage(pkg) != null

    fun open(ctx: Context) {
        val i = ctx.packageManager.getLaunchIntentForPackage(pkg)
        if (i != null) ctx.startActivity(i) else openStore(ctx)
    }

    fun openStore(ctx: Context) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")))
        } catch (e: ActivityNotFoundException) {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")))
        }
    }

    /** Metni doğrudan kabul eden ekranı bulur; yoksa null döner ve panodan yapıştırma yolu kullanılır. */
    fun shareIntent(ctx: Context, text: String): Intent? {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        val all = ctx.packageManager.queryIntentActivities(Intent(send), 0).map { it.activityInfo }
        val hit = all.firstOrNull { it.packageName == pkg }
            ?: if (this == GEMINI) all.firstOrNull {
                it.packageName == "com.google.android.googlequicksearchbox" &&
                    Regex("robin|bard|gemini", RegexOption.IGNORE_CASE).containsMatchIn(it.name)
            } else null
        return hit?.let { send.setComponent(ComponentName(it.packageName, it.name)) }
    }
}
