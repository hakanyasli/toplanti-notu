package com.hakan.toplantinotu

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** İlk açılışta bir kez doldurulan ekran. */
class SetupActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad * 2, pad, pad)
        }
        fun label(t: String, size: Float) = TextView(this).apply {
            text = t; textSize = size; setTextColor(Color.WHITE); setPadding(0, pad / 2, 0, 0)
        }
        fun field(value: String, type: Int) = EditText(this).apply {
            setText(value)
            inputType = InputType.TYPE_CLASS_TEXT or type
            setTextColor(Color.WHITE)
        }
        val emailEt = field(Prefs.email(this), InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val keyEt = field(Prefs.key(this), InputType.TYPE_TEXT_VARIATION_PASSWORD)
        val error = label("", 16f).apply { setTextColor(Color.parseColor("#FF8A80")) }
        val save = Button(this).apply {
            text = "Kaydet"
            setOnClickListener {
                val email = emailEt.text.toString().trim()
                val key = keyEt.text.toString().filterNot { it.isWhitespace() }
                if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    error.text = "E-posta adresini kontrol et."
                } else if (key.length < 20 || !key.all { it.code in 33..126 }) {
                    error.text = "Anahtarı eksiksiz yapıştır."
                } else {
                    Prefs.save(this@SetupActivity, email, key)
                    startActivity(
                        Intent(this@SetupActivity, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            .putExtra(MainActivity.EXTRA_FROM_NOTIFICATION, true)
                    )
                    finish()
                }
            }
        }
        listOf(
            label("Tek seferlik kurulum", 26f),
            label("Notların gideceği e-posta", 16f), emailEt,
            label("Deepgram anahtarı", 16f), keyEt, error, save
        ).forEach { root.addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#101418"))
            isFillViewport = true
            addView(root)
        })
    }
}
