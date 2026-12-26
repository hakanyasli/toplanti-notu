package com.hakan.toplantinotu

import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Deepgram ile yazıya dökme. */
object Api {
    private const val DEEPGRAM_URL =
        "https://api.deepgram.com/v1/listen?model=nova-3&language=tr" +
            "&smart_format=true&diarize=true&paragraphs=true"

    fun transcribe(audio: File, key: String): String {
        val conn = (URL(DEEPGRAM_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 30_000
            readTimeout = 600_000
            setRequestProperty("Authorization", "Token $key")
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

    /** Anahtar geçerli mi? Yalnızca Deepgram "tanımıyorum" derse false; bağlantı hatası istisna fırlatır. */
    fun keyWorks(key: String): Boolean {
        val conn = (URL("https://api.deepgram.com/v1/auth/token").openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Authorization", "Token $key")
        }
        val code = conn.responseCode
        val body = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        if (code >= 500) throw RuntimeException("HTTP $code")
        return !(code == 401 && !body.contains("INSUFFICIENT_PERMISSIONS"))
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
