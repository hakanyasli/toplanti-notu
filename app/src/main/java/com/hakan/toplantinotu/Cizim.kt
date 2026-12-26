package com.hakan.toplantinotu

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View

/** Adım resimleri. Sitenin temsili çizimi: basılacak yer kırmızı çerçeve ve parmakla gösterilir. */
class Cizim(ctx: Context, private val adim: Adim, private val ai: Ai?) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply { hinting = Paint.HINTING_OFF }
    private val ink = Color.parseColor("#1C2430")
    private val soft = Color.parseColor("#D5DBE3")
    private val mid = Color.parseColor("#5B6675")
    private val red = Color.parseColor("#E53935")

    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

    override fun onMeasure(w: Int, h: Int) {
        val ww = MeasureSpec.getSize(w)
        setMeasuredDimension(ww, (ww * 0.6f).toInt())
    }

    // Çizim alanı 100 x 60 birimdir.
    private fun box(c: Canvas, l: Float, t: Float, r: Float, b: Float, col: Int, rad: Float = 2f, line: Float = 0f) {
        p.color = col
        p.style = if (line > 0) Paint.Style.STROKE else Paint.Style.FILL
        p.strokeWidth = line
        c.drawRoundRect(RectF(l, t, r, b), rad, rad, p)
        p.style = Paint.Style.FILL
    }

    private fun txt(c: Canvas, s: String, x: Float, y: Float, size: Float, col: Int = ink, bold: Boolean = false, center: Boolean = false) {
        p.color = col
        p.textSize = size
        p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        p.textAlign = if (center) Paint.Align.CENTER else Paint.Align.LEFT
        c.drawText(s, x, y, p)
    }

    private fun point(c: Canvas, l: Float, t: Float, r: Float, b: Float) {
        box(c, l - 1.2f, t - 1.2f, r + 1.2f, b + 1.2f, red, 2.5f, 1f)
        txt(c, "👆", (l + r) / 2, b + 9.5f, 9f, center = true)
    }

    private fun copyIcon(c: Canvas, x: Float, y: Float) {
        box(c, x, y, x + 4.5f, y + 5.5f, ink, .8f, .7f)
        box(c, x + 1.8f, y + 1.8f, x + 6.3f, y + 7.3f, Color.WHITE, .8f)
        box(c, x + 1.8f, y + 1.8f, x + 6.3f, y + 7.3f, ink, .8f, .7f)
    }

    private fun page(c: Canvas) {
        box(c, 0f, 0f, 100f, 60f, Color.WHITE, 3f)
        box(c, 0f, 0f, 100f, 8f, Color.parseColor("#E9EDF2"), 3f)
        txt(c, "console.deepgram.com", 50f, 5.4f, 3.6f, mid, center = true)
    }

    override fun onDraw(c: Canvas) {
        c.save()
        c.scale(width / 100f, width / 100f)
        when (adim) {
            Adim.HOSGELDIN -> {
                val y = 30f
                listOf("🎙️" to "Dinler", "📝" to "Yazar", "📋" to "Not çıkarır").forEachIndexed { i, (e, t) ->
                    val x = 17f + i * 33f
                    box(c, x - 14f, y - 18f, x + 14f, y + 18f, Color.parseColor("#1E2A36"), 4f)
                    txt(c, e, x, y + 3f, 14f, Color.WHITE, center = true)
                    txt(c, t, x, y + 13f, 4.6f, Color.WHITE, true, true)
                    if (i < 2) txt(c, "›", x + 16.5f, y + 2f, 8f, Color.WHITE, true, true)
                }
            }
            Adim.DG_HESAP -> {
                page(c)
                listOf("Google", "GitHub", "Azure").forEachIndexed { i, t ->
                    val l = 6f + i * 30f
                    box(c, l, 16f, l + 27f, 38f, soft, 3f, .6f)
                    if (i == 0) {
                        txt(c, "G", l + 13.5f, 27f, 9f, Color.parseColor("#3367D6"), true, true)
                        txt(c, t, l + 13.5f, 34.5f, 4.6f, ink, true, true)
                    } else {
                        p.color = soft; c.drawCircle(l + 13.5f, 24f, 3.6f, p)
                        txt(c, t, l + 13.5f, 34.5f, 4.2f, mid, center = true)
                    }
                }
                point(c, 6f, 16f, 33f, 38f)
                txt(c, "or", 60f, 50f, 4f, mid, center = true)
            }
            Adim.DG_SORU -> {
                page(c)
                txt(c, "? ? ?", 8f, 17f, 5f, ink, true)
                for (i in 0..1) { p.color = soft; box(c, 8f, 21f + i * 9f, 60f, 28f + i * 9f, soft, 3f, .7f); box(c, 12f, 24f + i * 9f, 40f, 25.4f + i * 9f, soft, .7f) }
                txt(c, "Fark etmez", 64f, 30f, 5f, Color.parseColor("#0E7C5A"), true)
                box(c, 8f, 42f, 40f, 52f, soft, 1.5f)
                box(c, 8f, 44.5f, 40f, 46.5f, mid, 0f)
                p.strokeWidth = 1.6f; p.color = red
                c.drawLine(6f, 40f, 42f, 54f, p); c.drawLine(42f, 40f, 6f, 54f, p)
                txt(c, "Kart girme", 47f, 49f, 5f, red, true)
            }
            Adim.DG_MENU -> {
                page(c)
                box(c, 0f, 8f, 48f, 60f, Color.parseColor("#F3F5F8"), 0f)
                txt(c, "☰", 5f, 16f, 6f)
                box(c, 6f, 21f, 30f, 23f, soft, 1f)
                box(c, 6f, 28f, 36f, 30f, soft, 1f)
                box(c, 5f, 34f, 42f, 42f, Color.WHITE, 1.5f)
                txt(c, "API Keys", 8f, 39.8f, 5.4f, ink, true)
                point(c, 5f, 34f, 42f, 42f)
                box(c, 55f, 16f, 90f, 19f, soft, 1f); box(c, 55f, 24f, 82f, 26f, soft, 1f); box(c, 55f, 31f, 86f, 33f, soft, 1f)
            }
            Adim.DG_YENI -> {
                page(c)
                txt(c, "API Keys", 8f, 19f, 6f, ink, true)
                box(c, 8f, 27f, 78f, 39f, ink, 6f)
                txt(c, "Create a New API Key", 43f, 34.8f, 5.6f, Color.WHITE, true, true)
                point(c, 8f, 27f, 78f, 39f)
            }
            Adim.DG_ISIM -> {
                page(c)
                p.color = red; c.drawCircle(8f, 19f, 3.6f, p); txt(c, "1", 8f, 20.7f, 5f, Color.WHITE, true, true)
                box(c, 15f, 13f, 90f, 25f, red, 2f, 1f)
                txt(c, "toplanti", 19f, 21f, 6f)
                p.color = red; c.drawCircle(8f, 40f, 3.6f, p); txt(c, "2", 8f, 41.7f, 5f, Color.WHITE, true, true)
                box(c, 16f, 34.5f, 60f, 45.5f, ink, 5.5f)
                txt(c, "Create Key", 38f, 41.8f, 5.6f, Color.WHITE, true, true)
                point(c, 16f, 34.5f, 60f, 45.5f)
            }
            Adim.DG_KOPYALA -> {
                page(c)
                box(c, 5f, 18f, 95f, 34f, soft, 2f, .8f)
                txt(c, "a1b2c3d4e5f6a7b8c9d0…", 9f, 27.6f, 5.8f, ink, true)
                copyIcon(c, 84f, 22f)
                point(c, 81.5f, 20f, 92.8f, 32f)
                txt(c, "Uzun kod", 9f, 42f, 4.6f, mid)
            }
            Adim.YAPISTIR -> {
                box(c, 0f, 0f, 100f, 60f, Color.parseColor("#1E2A36"), 4f)
                txt(c, "🔑", 22f, 36f, 18f, center = true)
                txt(c, "›", 48f, 36f, 16f, Color.WHITE, true, true)
                txt(c, "📱", 76f, 36f, 18f, center = true)
                txt(c, "Kopyaladığın kod", 22f, 48f, 4.4f, Color.WHITE, center = true)
                txt(c, "Bu uygulama", 76f, 48f, 4.4f, Color.WHITE, center = true)
            }
            Adim.MIKROFON -> {
                box(c, 8f, 4f, 92f, 56f, Color.WHITE, 5f)
                txt(c, "🎙️", 50f, 18f, 9f, center = true)
                box(c, 14f, 23f, 86f, 33f, Color.parseColor("#DCE8FF"), 5f)
                txt(c, "Uygulamayı kullanırken", 50f, 29.8f, 5f, ink, true, true)
                point(c, 14f, 23f, 86f, 33f)
                txt(c, "İzin verme", 50f, 51f, 4.2f, mid, center = true)
            }
            Adim.HAZIR -> {
                val name = ai?.title ?: "Yapay zekâ"
                listOf(Triple("●", "KAYDET", "#00897B"), Triple("■", "DURDUR", "#D32F2F"), Triple("➤", name, ai?.color ?: "#3367D6"))
                    .forEachIndexed { i, (e, t, col) ->
                        val x = 17f + i * 33f
                        p.color = Color.parseColor(col); c.drawCircle(x, 28f, 13f, p)
                        txt(c, e, x, 27f, 8f, Color.WHITE, center = true)
                        txt(c, t, x, 34f, 4.2f, Color.WHITE, true, true)
                        txt(c, "${i + 1}", x, 51f, 6f, Color.WHITE, true, true)
                        if (i < 2) txt(c, "›", x + 16.5f, 31f, 9f, Color.WHITE, true, true)
                    }
            }
            else -> {}
        }
        c.restore()
    }
}
