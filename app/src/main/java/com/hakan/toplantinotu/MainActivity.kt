package com.hakan.toplantinotu

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

/**
 * Sadeleştirilmiş akış:
 * Uygulamayı aç -> KAYDET -> DURDUR -> Deepgram metni çıkarır
 * -> seçilen yapay zekâ talimat + metinle açılır -> sen sadece gönder'e basarsın.
 * Not o uygulamanın sohbetinde görünür; metin ayrıca panoya kopyalanır.
 */
class MainActivity : Activity() {

    companion object {
        const val EXTRA_FROM_NOTIFICATION = "bildirimden"
        private const val MIN_SECONDS = 10
    }

    private lateinit var recordBtn: Button
    private lateinit var timerTv: TextView
    private lateinit var statusTv: TextView
    private lateinit var aiBtn: Button
    private lateinit var retryBtn: Button

    private val handler = Handler(Looper.getMainLooper())
    private var processing = false
    private var resumed = false
    private var lastAudio: File? = null
    private var lastTranscript = ""

    private val ticker = object : Runnable {
        override fun run() { refreshUi(); handler.postDelayed(this, 1000) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Prefs.ready(this)) {
            startActivity(Intent(this, WizardActivity::class.java))
            finish()
            return
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#101418"))
            isFillViewport = true
            addView(buildUi())
        })
        RecordService.onFinished = { file -> runOnUiThread { onRecordingFinished(file) } }
        loadLatest()
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        handler.post(ticker)
        val f = RecordService.lastFinishedFile
        if (f != null && !RecordService.isRecording && !transcriptFile(f).exists() && !processing) process(f)
    }

    override fun onPause() {
        resumed = false
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    override fun onDestroy() {
        RecordService.onFinished = null
        super.onDestroy()
    }

    // ---------- Kayıt ----------

    private fun startRecording() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            // Bildirim izni yalnızca Android 13+ sürümlerinde var ve kayıt için şart değil.
            val ask = mutableListOf(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33) ask.add(Manifest.permission.POST_NOTIFICATIONS)
            requestPermissions(ask.toTypedArray(), 7)
            return
        }
        startForegroundService(Intent(this, RecordService::class.java).setAction(RecordService.ACTION_START))
        aiBtn.visibility = View.GONE
        retryBtn.visibility = View.GONE
        statusTv.text = "Kayıt sürüyor 🎙️\nEkranı kilitleyebilirsin."
        handler.postDelayed({ refreshUi() }, 300)
    }

    private fun stopRecording() {
        startService(Intent(this, RecordService::class.java).setAction(RecordService.ACTION_STOP))
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, perms, results)
        if (code == 7) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRecording()
            else statusTv.text = "Mikrofon izni olmadan kayıt alınamaz."
        }
    }

    private fun onRecordingFinished(file: File) {
        val seconds = (System.currentTimeMillis() - RecordService.startedAt) / 1000
        if (seconds < MIN_SECONDS) {
            file.delete()
            RecordService.lastFinishedFile = null
            statusTv.text = "Kayıt çok kısaydı, silindi.\nYeni kayıt için düğmeye bas."
            loadLatest(showStatus = false)
            return
        }
        process(file)
    }

    // ---------- İşleme ----------

    private fun transcriptFile(audio: File) = File(audio.parentFile, audio.nameWithoutExtension + "_metin.txt")

    private fun dateLabel(audio: File): String {
        val parts = audio.nameWithoutExtension.removePrefix("toplanti_").split("_")
        return if (parts.size == 2) "${parts[0]} ${parts[1].replace('-', ':')}" else audio.nameWithoutExtension
    }

    private fun process(audio: File) {
        if (processing) return
        processing = true
        lastAudio = audio
        retryBtn.visibility = View.GONE
        aiBtn.visibility = View.GONE
        statusTv.text = "Yazıya dökülüyor… ⏳"
        Thread {
            try {
                val tFile = transcriptFile(audio)
                val transcript = if (tFile.exists()) tFile.readText()
                else Api.transcribe(audio, Prefs.key(this)).also { tFile.writeText(it) }
                if (transcript.isBlank()) throw RuntimeException("Kayıtta konuşma bulunamadı.")
                runOnUiThread {
                    lastTranscript = transcript
                    aiBtn.visibility = View.VISIBLE
                    statusTv.text = "Yazı hazır ✅\n${ai().title} açılıyor. Orada gönder işaretine bas."
                    if (resumed) shareToAi()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    statusTv.text = "${friendly(e)}\n\nMerak etme, kaydın telefonda duruyor."
                    retryBtn.visibility = View.VISIBLE
                }
            } finally {
                processing = false
            }
        }.start()
    }

    /** Metni hazır talimatla seçilen yapay zekâ uygulamasına verir. */
    private fun shareToAi() {
        val audio = lastAudio ?: return
        if (lastTranscript.isBlank()) return
        val date = dateLabel(audio)
        val text = """
            |Aşağıda bir toplantı kaydının yazıya dökülmüş metni var (tarih: $date). Lütfen:
            |1. Türkçe toplantı notuna çevir: Konu, Katılımcılar, Özet, Alınan kararlar, Yapılacaklar (kim / ne / ne zaman), Açık sorular. Metinde olmayanı uydurma, küfür ve dolgu sözlerini alma. "Speaker 0/1" yerine metinden anlaşılan isimleri kullan.
            |2. Notu bu sohbette göster; kopyalayıp paylaşabileceğim düz metin olsun, tam metni ekleme.
            |
            |TAM METİN:
            |$lastTranscript
        """.trimMargin()
        // Yedek: metin her durumda panoya da kopyalanır.
        getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText("Toplantı metni", text))
        val ai = ai()
        if (!ai.installed(this)) {
            AlertDialog.Builder(this).setTitle("${ai.title} telefonunda yok")
                .setMessage("Önce ${ai.title} uygulamasını kur. Sonra buraya dönüp ${ai.title} düğmesine bas.")
                .setPositiveButton("Play Store'u aç") { _, _ -> ai.openStore(this) }
                .setNegativeButton("Vazgeç", null).show()
            return
        }
        try {
            ai.shareIntent(this, text)?.let { startActivity(it); return }
        } catch (_: Exception) { }
        AlertDialog.Builder(this).setTitle("Yazıyı sen yapıştıracaksın")
            .setMessage("1. ${ai.title} açılacak.\n2. Yazı kutusuna parmağını basılı tut.\n3. Yapıştır'a bas.\n4. Gönder işaretine bas.")
            .setPositiveButton("Tamam, aç") { _, _ -> ai.open(this) }.show()
    }

    private fun ai() = Prefs.ai(this) ?: Ai.CHATGPT

    private fun wizard(a: Adim) =
        startActivity(Intent(this, WizardActivity::class.java).putExtra(WizardActivity.EXTRA_ADIM, a.ordinal))

    private fun settings() {
        AlertDialog.Builder(this).setTitle("Ayarlar")
            .setItems(arrayOf("Yapay zekâyı değiştir (şimdi: ${ai().title})", "Deepgram anahtarını yenile")) { _, i ->
                wizard(if (i == 0) Adim.AI_SEC else Adim.DG_MENU)
            }.setNegativeButton("Kapat", null).show()
    }

    private fun friendly(e: Exception): String {
        val m = e.message.orEmpty()
        return when {
            "HTTP 401" in m || "HTTP 403" in m -> "Deepgram anahtarın çalışmıyor.\nAyarlar'a bas, anahtarını yenile."
            "HTTP 402" in m -> "Deepgram'daki ücretsiz hakkın bitmiş."
            e is java.io.IOException -> "İnternete ulaşamadım.\nBağlantını kontrol et, sonra tekrar dene."
            else -> m
        }
    }

    private fun loadLatest(showStatus: Boolean = true) {
        val latest = RecordService.recordingsDir(this)
            .listFiles { f -> f.name.endsWith(".m4a") }
            ?.maxByOrNull { it.lastModified() } ?: return
        lastAudio = latest
        val t = transcriptFile(latest)
        if (t.exists()) {
            lastTranscript = t.readText()
            aiBtn.visibility = View.VISIBLE
            if (showStatus) statusTv.text = "Son toplantı: ${dateLabel(latest)}"
        } else {
            retryBtn.visibility = View.VISIBLE
            if (showStatus) statusTv.text = "Son kayıt yazıya dökülmemiş: ${dateLabel(latest)}"
        }
    }

    // ---------- Arayüz ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun refreshUi() {
        val bg = recordBtn.background as GradientDrawable
        if (RecordService.isRecording) {
            val sec = (System.currentTimeMillis() - RecordService.startedAt) / 1000
            timerTv.text = String.format("%02d:%02d:%02d", sec / 3600, (sec / 60) % 60, sec % 60)
            recordBtn.text = "■\nDURDUR"
            bg.setColor(Color.parseColor("#D32F2F"))
        } else {
            timerTv.text = "00:00:00"
            recordBtn.text = "●\nKAYDET"
            bg.setColor(Color.parseColor("#00897B"))
        }
        recordBtn.isEnabled = !processing
        recordBtn.alpha = if (processing) 0.4f else 1f
    }

    private fun buildUi(): LinearLayout {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(Color.parseColor("#101418"))
        }
        recordBtn = Button(this).apply {
            textSize = 30f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.parseColor("#00897B")) }
            setOnClickListener { if (RecordService.isRecording) stopRecording() else startRecording() }
        }
        timerTv = TextView(this).apply {
            textSize = 34f
            setTextColor(Color.WHITE)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
        }
        statusTv = TextView(this).apply {
            textSize = 18f
            setTextColor(Color.parseColor("#CFD8DC"))
            gravity = Gravity.CENTER
        }
        aiBtn = Button(this).apply {
            text = "💬 Son toplantıyı yapay zekâya gönder"
            visibility = View.GONE
            setOnClickListener { shareToAi() }
        }
        retryBtn = Button(this).apply {
            text = "🔁 Tekrar yazıya dök"
            visibility = View.GONE
            setOnClickListener { lastAudio?.let { transcriptFile(it).delete(); process(it) } }
        }
        root.addView(recordBtn, resources.displayMetrics.let { minOf(dp(260), (it.widthPixels * 0.62f).toInt(), (it.heightPixels * 0.32f).toInt()) }.let { LinearLayout.LayoutParams(it, it) })
        root.addView(timerTv, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(24) })
        root.addView(statusTv, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(12) })
        root.addView(aiBtn, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(32) })
        root.addView(retryBtn, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        root.addView(Button(this).apply {
            text = "⚙️ Ayarlar"
            setOnClickListener { settings() }
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        handler.post { refreshUi() }
        return root
    }
}
