package com.hakan.toplantinotu

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Deepgram ile yazıya dökme, Claude ile özetleme. */
object Api {
    private const val DEEPGRAM_URL =
        "https://api.deepgram.com/v1/listen?model=nova-3&language=tr" +
            "&smart_format=true&diarize=true&paragraphs=true"
    private const val CLAUDE_URL = "https://api.anthropic.com/v1/messages"
    private const val CLAUDE_MODEL = "claude-sonnet-5-5"

    private val SYSTEM_PROMPT = """
        Sen bir toplantı notu yazarısın. Sana yazıya dökülmüş bir toplantı metni verilecek.
        Konuşmacılar "Speaker 0", "Speaker 1" diye etiketlenmiştir. İsimler metinden anlaşılıyorsa
        isim kullan, anlaşılmıyorsa "Konuşmacı 1", "Konuşmacı 2" de.
        Notu metnin dilinde yaz ve yalnızca o dili kullan, dilleri karıştırma.
        Düz metin yaz. Markdown işareti (#, **, *) kullanma; not doğrudan e-posta gövdesine konacak.
        Biçim tam olarak şöyle olsun:

        TOPLANTI NOTU — <tarih>

        Konu: <tek satır>
        Katılımcılar: <isimler ya da Konuşmacı 1, 2>

        Özet:
        <3-6 cümle>

        Alınan kararlar:
        - ...

        Yapılacaklar:
        - <Kim>: <ne> (<ne zaman, belliyse>)

        Açık sorular:
        - ...

        Metinde olmayan hiçbir şeyi uydurma. Bir bölüm boşsa "Yok" yaz.
        Küfürleri, dolgu sözlerini ve teknik deneme konuşmalarını nota alma.
    """.trimIndent()

    fun transcribe(audio: File): String {
        val conn = (URL(DEEPGRAM_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 30_000
            readTimeout = 600_000
            setRequestProperty("Authorization", "Token ${BuildConfig.DEEPGRAM_API_KEY}")
            setRequestProperty("Content-Type", "audio/mp4")
            setFixedLengthStreamingMode(audio.length())
        }
        audio.inputStream().use { input -> conn.outputStream.use { input.copyTo(it) } }
        val alt = JSONObject(readBody(conn))
            .getJSONObject("results").getJSONArray("channels").getJSONObject(0)
            .getJSONArray("alternatives").getJSONObject(0)
        val para = alt.optJSONObject("paragraphs")?.optString("transcript").orEmpty()
        return (para.ifBlank { alt.optString("transcript") }).trim()
    }

    fun summarize(transcript: String, dateLabel: String): String {
        val payload = JSONObject()
            .put("model", CLAUDE_MODEL)
            .put("max_tokens", 16000)
            .put("system", SYSTEM_PROMPT)
            .put(
                "messages",
                JSONArray().put(
                    JSONObject().put("role", "user")
                        .put("content", "Toplantı tarihi: $dateLabel\n\nTam metin:\n$transcript")
                )
            )
        val bytes = payload.toString().toByteArray(Charsets.UTF_8)
        val conn = (URL(CLAUDE_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 30_000
            readTimeout = 300_000
            setRequestProperty("x-api-key", BuildConfig.ANTHROPIC_API_KEY)
            setRequestProperty("anthropic-version", "2023-06-01")
            setRequestProperty("content-type", "application/json")
            setFixedLengthStreamingMode(bytes.size)
        }
        conn.outputStream.use { it.write(bytes) }
        val content = JSONObject(readBody(conn)).getJSONArray("content")
        val sb = StringBuilder()
        for (i in 0 until content.length()) {
            val block = content.getJSONObject(i)
            if (block.optString("type") == "text") sb.append(block.getString("text"))
        }
        return sb.toString().trim()
    }

    private fun readBody(conn: HttpURLConnection): String {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        conn.disconnect()
        if (code !in 200..299) throw RuntimeException("HTTP $code: ${text.take(300)}")
        return text
    }
}
