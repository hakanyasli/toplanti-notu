package com.hakan.toplantinotu

import android.Manifest
import android.app.Activity
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView

/** Kurulum sihirbazı: her ekranda tek iş. */
class WizardActivity : Activity() {
    companion object { const val EXTRA_ADIM = "adim" }

    private var mesaj: Pair<String, Boolean>? = null
    private var bekliyor = false
    private var izinReddedildi = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) adimOku(intent)
        Rehber.hazirla(this)
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); adimOku(intent) }

    private fun adimOku(i: Intent?) {
        val n = i?.getIntExtra(EXTRA_ADIM, -1) ?: -1
        if (n >= 0) Prefs.setStep(this, n)
        mesaj = null
    }

    override fun onResume() { super.onResume(); goster() }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val now = Prefs.step(this)
        if (Prefs.ready(this)) { finish(); return }
        if (now == 0) { @Suppress("DEPRECATION") super.onBackPressed() } else git(now - 1)
    }

    private fun git(n: Int) { mesaj = null; Prefs.setStep(this, n); goster() }

    private fun ileri() {
        val now = Adim.of(Prefs.step(this))
        // Ayarlardan yalnızca yapay zekâ ya da anahtar değiştirildiyse baştan sona gezdirme.
        if (Prefs.ready(this) && (now == Adim.AI_KUR || now == Adim.YAPISTIR)) anaEkran() else git(now.ordinal + 1)
    }

    private fun anaEkran() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }

    // ---------- Ekran ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private lateinit var root: LinearLayout
    private lateinit var alt: LinearLayout

    /** Düğmeler ekranın altında sabit durur, kaydırmak gerekmez. */
    private fun altaEkle(v: android.view.View) =
        alt.addView(v, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(10) })

    private fun ekle(v: android.view.View, ust: Int = 0) =
        root.addView(v, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(ust) })

    private fun yazi(t: String, size: Float, kalin: Boolean = false, renk: String = "#FFFFFF") = TextView(this).apply {
        text = t; textSize = size; setTextColor(Color.parseColor(renk))
        if (kalin) typeface = Typeface.DEFAULT_BOLD
        setLineSpacing(0f, 1.15f)
    }

    private fun dugme(t: String, renk: String, buyuk: Boolean = true, is_: () -> Unit) = Button(this).apply {
        text = t; isAllCaps = false
        textSize = if (buyuk) 20f else 16f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        background = GradientDrawable().apply { cornerRadius = dp(16).toFloat(); setColor(Color.parseColor(renk)) }
        minHeight = dp(if (buyuk) 58 else 48)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        isEnabled = !bekliyor
        setOnClickListener { is_() }
    }

    private val yesil = "#00897B"
    private val mavi = "#2F6FED"
    private val gri = "#33404D"

    private fun goster() {
        val a = Adim.of(Prefs.step(this))
        val ai = Prefs.ai(this)
        if (a.ordinal >= Adim.AI_KUR.ordinal && ai == null) { git(Adim.AI_SEC.ordinal); return }

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(12))
        }
        alt = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(2), dp(20), dp(16))
        }
        ekle(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(yazi("Adım ${a.ordinal + 1} / ${Adim.values().size}", 15f, renk = "#9FB0C0"), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            if (a != Adim.HOSGELDIN && !bekliyor) addView(yazi("‹ Geri", 17f, true, "#C8D4E0").apply {
                minHeight = dp(48); gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), 0, dp(4), 0)
                setOnClickListener { @Suppress("DEPRECATION") onBackPressed() }
            })
        })
        ekle(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = Adim.values().size; progress = a.ordinal + 1
        }, 4)

        val baslik = if (a == Adim.AI_KUR) (if (ai!!.installed(this)) "${ai.title} telefonunda var ✅" else "${ai.title} uygulamasını kur") else a.baslik
        ekle(yazi(baslik, 25f, true), 8)

        if (a != Adim.AI_SEC && a != Adim.AI_KUR) {
            ekle(Cizim(this, a, ai), 10)
            if (a.sitede) ekle(yazi("Örnek çizim. Sitede renkler farklı olabilir.", 13f, renk = "#9FB0C0"), 4)
        }

        val metin = when (a) {
            Adim.AI_KUR -> if (ai!!.installed(this))
                "Şimdi içinde hesabın açık mı, bakalım.\n\n1. ${ai.title.uppercase()} AÇ düğmesine bas.\n2. Giriş isterse Google hesabınla gir.\n3. Geri tuşuyla buraya dön.\n4. TAMAM'a bas."
            else "1. PLAY STORE'U AÇ düğmesine bas.\n2. Orada Yükle'ye bas, bitmesini bekle.\n3. Geri tuşuyla buraya dön."
            Adim.HAZIR -> "1. KAYDET'e bas, toplantını yap.\n2. DURDUR'a bas, biraz bekle.\n3. ${ai!!.title} açılınca gönder işaretine bas.\n\nNotun hazır!\n\n🙋 Kayda başlamadan önce odadaki herkese söyle ve izinlerini al."
            else -> a.yazi
        }
        ekle(yazi(metin, 18f), 12)

        mesaj?.let { (t, iyi) ->
            ekle(yazi(t, 18f, true, if (iyi) "#7CE0B8" else "#FFB4AB").apply {
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setColor(Color.parseColor(if (iyi) "#12352B" else "#3B1E1E")) }
            }, 14)
        }

        when (a) {
            Adim.HOSGELDIN -> altaEkle(dugme("BAŞLA", yesil) { ileri() })
            Adim.AI_SEC -> Ai.values().forEach { x ->
                altaEkle(dugme("${x.title}\n${x.company}${if (x.installed(this)) " · telefonunda var ✅" else ""}", x.color) {
                    Prefs.setAi(this, x); ileri()
                })
            }
            Adim.AI_KUR -> if (ai!!.installed(this)) {
                altaEkle(dugme("${ai.title.uppercase()} AÇ", mavi) { ai.open(this) })
                altaEkle(dugme("TAMAM, HESABIM AÇIK", yesil) { ileri() })
            } else altaEkle(dugme("PLAY STORE'U AÇ", mavi) { ai.openStore(this) })
            Adim.YAPISTIR -> {
                altaEkle(dugme(if (bekliyor) "Bakıyorum…" else "📋 YAPIŞTIR", yesil) { yapistir() })
                altaEkle(dugme("Kodu kopyalamadım, siteye dön", gri, false) { git(Adim.DG_MENU.ordinal) })
            }
            Adim.MIKROFON -> altaEkle(dugme(if (izinReddedildi) "AYARLARI AÇ" else "İZİN VER", yesil) { izin() })
            Adim.HAZIR -> altaEkle(dugme("BAŞLAYALIM", yesil) { Prefs.setDone(this, true); anaEkran() })
            else -> {
                altaEkle(dugme("🌐 SİTEYİ AÇ", mavi) { Rehber.ac(this, a) })
                altaEkle(dugme("YAPTIM, SONRAKİ", yesil) { ileri() })
            }
        }

        val kaydir = ScrollView(this).apply {
            isScrollbarFadingEnabled = false
            isVerticalFadingEdgeEnabled = true
            setFadingEdgeLength(dp(24))
            addView(root)
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#101418"))
            addView(kaydir, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            addView(alt, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        })
        if (mesaj != null) kaydir.post { kaydir.fullScroll(android.view.View.FOCUS_DOWN) }
    }

    // ---------- Anahtar ----------

    private fun hata(t: String) { mesaj = t to false; goster() }

    private fun yapistir() {
        val clip = getSystemService(ClipboardManager::class.java)
        val kod = clip.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)
            ?.toString().orEmpty().filterNot { it.isWhitespace() }
        when {
            kod.isEmpty() -> return hata("Kopyalanmış bir şey yok. Siteye dön ve uzun kodun yanındaki kopyala işaretine bas.")
            Regex("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}").matches(kod) ->
                return hata("Bu yanlış kod. İçinde çizgi ( - ) var. Doğru kodda çizgi olmaz. Siteye dön, yeni bir anahtar oluştur.")
            !Regex("[A-Za-z0-9_.-]{20,200}").matches(kod) ->
                return hata("Bu, anahtara benzemiyor. Başka bir yazı kopyalanmış. Siteye dön ve uzun kodu kopyala.")
        }
        bekliyor = true; mesaj = null; goster()
        Thread {
            val sonuc = try { if (Api.keyWorks(kod)) null else "Deepgram bu kodu tanımadı. Siteye dön, yeni bir anahtar oluştur ve onu kopyala." }
            catch (e: Exception) { "İnternete ulaşamadım. Bağlantını kontrol et, sonra YAPIŞTIR'a tekrar bas." }
            runOnUiThread {
                bekliyor = false
                if (isDestroyed) return@runOnUiThread
                if (sonuc != null) hata(sonuc) else {
                    Prefs.setKey(this, kod)
                    try { clip.clearPrimaryClip() } catch (_: Exception) { }
                    ileri()
                    if (!isFinishing) { mesaj = "Harika! Anahtarın çalışıyor ✅" to true; goster() }
                }
            }
        }.start()
    }

    // ---------- İzin ----------

    private fun izin() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) { ileri(); return }
        if (izinReddedildi) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            izinReddedildi = false
            return
        }
        val ask = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) ask.add(Manifest.permission.POST_NOTIFICATIONS)
        requestPermissions(ask.toTypedArray(), 5)
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, perms, results)
        if (code != 5 || results.isEmpty()) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) ileri()
        else if (shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO))
            hata("İzin vermeden seni duyamam. İZİN VER'e tekrar bas.")
        else {
            izinReddedildi = true
            hata("Telefon izni engelledi. AYARLARI AÇ'a bas, İzinler, Mikrofon, İzin ver. Sonra buraya dön.")
        }
    }
}
