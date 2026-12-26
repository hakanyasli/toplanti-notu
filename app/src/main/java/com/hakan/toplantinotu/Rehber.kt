package com.hakan.toplantinotu

import android.app.Activity
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsServiceConnection
import androidx.browser.customtabs.CustomTabsSession

/** Siteyi açar ve sitenin altında o anki adımı yazan bir çubuk gösterir. */
object Rehber {
    private var session: CustomTabsSession? = null
    private var bound = false

    private val conn = object : CustomTabsServiceConnection() {
        override fun onCustomTabsServiceConnected(name: ComponentName, client: CustomTabsClient) {
            client.warmup(0)
            session = client.newSession(null)
        }
        override fun onServiceDisconnected(name: ComponentName) { session = null; bound = false }
    }

    private fun provider(ctx: Context): String? =
        CustomTabsClient.getPackageName(ctx, listOf("com.android.chrome"), true)
            ?: CustomTabsClient.getPackageName(ctx, null)

    fun hazirla(ctx: Context) {
        if (bound) return
        val pkg = provider(ctx) ?: return
        bound = CustomTabsClient.bindCustomTabsService(ctx.applicationContext, pkg, conn)
    }

    private fun views(ctx: Context, a: Adim) = RemoteViews(ctx.packageName, R.layout.rehber).apply {
        setTextViewText(R.id.rehber_yazi, a.bar)
        setTextViewText(R.id.rehber_dugme, if (a == Adim.DG_KOPYALA) "KOPYALADIM" else "YAPTIM")
    }

    private fun tap(ctx: Context, a: Adim): PendingIntent {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (android.os.Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        return if (a == Adim.DG_KOPYALA) {
            PendingIntent.getActivity(
                ctx, 90,
                Intent(ctx, WizardActivity::class.java)
                    .putExtra(WizardActivity.EXTRA_ADIM, Adim.YAPISTIR.ordinal)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP), flags
            )
        } else PendingIntent.getBroadcast(ctx, 91, Intent(ctx, RehberReceiver::class.java), flags)
    }

    fun ac(act: Activity, a: Adim) {
        val url = if (a == Adim.DG_HESAP) "https://console.deepgram.com/signup" else "https://console.deepgram.com/"
        val s = session
        val b = CustomTabsIntent.Builder(s)
        if (s != null) b.setSecondaryToolbarViews(views(act, a), intArrayOf(R.id.rehber_dugme), tap(act, a))
        val i = b.setShowTitle(false).build()
        provider(act)?.let { i.intent.setPackage(it) }
        try {
            i.launchUrl(act, Uri.parse(url))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(act, "Telefonunda internet tarayıcısı yok. Play Store'dan Chrome'u kur.", Toast.LENGTH_LONG).show()
        }
    }

    fun ilerle(ctx: Context) {
        val now = Adim.of(Prefs.step(ctx))
        if (!now.sitede || now == Adim.DG_KOPYALA) return
        val next = Adim.of(now.ordinal + 1)
        Prefs.setStep(ctx, next.ordinal)
        session?.setSecondaryToolbarViews(views(ctx, next), intArrayOf(R.id.rehber_dugme), tap(ctx, next))
    }
}

class RehberReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) = Rehber.ilerle(ctx.applicationContext)
}
