package com.benim.oyunceviri

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.mlkit.nl.translate.*

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 80, 48, 48)
        }

        val title = TextView(this).apply {
            text = "OyunCeviri (v1.0 - Çeviri Motoru Testi)"
            textSize = 20f
            setPadding(0, 0, 0, 32)
        }

        val input = EditText(this).apply {
            hint = "Örnek: Press X to jump over the wall"
            setText("Press X to jump over the wall")
        }

        val btn = Button(this).apply {
            text = "Türkçeye Çevir"
        }

        val output = TextView(this).apply {
            text = "Durum: Çeviri modeli hazırlanıyor (ilk açılışta internet gerekir)..."
            textSize = 18f
            setPadding(0, 32, 0, 0)
        }

        layout.addView(title)
        layout.addView(input)
        layout.addView(btn)
        layout.addView(output)
        setContentView(layout)

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.ENGLISH)
            .setTargetLanguage(TranslateLanguage.TURKISH)
            .build()
        val translator = Translation.getClient(options)

        translator.downloadModelIfNeeded()
            .addOnSuccessListener {
                output.text = "Hazır! Bir cümle yazıp butona bas."
            }
            .addOnFailureListener {
                output.text = "Model indirilemedi: ${it.message}"
            }

        btn.setOnClickListener {
            val textToTranslate = input.text.toString()
            output.text = "Çevriliyor..."
            translator.translate(textToTranslate)
                .addOnSuccessListener { translated ->
                    output.text = "Türkçe: $translated"
                }
                .addOnFailureListener {
                    output.text = "Hata: ${it.message}"
                }
        }
    }
}
