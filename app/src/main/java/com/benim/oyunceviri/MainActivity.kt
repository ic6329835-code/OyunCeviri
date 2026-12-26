package com.benim.oyunceviri
import android.app.Activity
import android.content.*
import android.graphics.*
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.*
import android.provider.Settings
import android.text.format.Formatter
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val ip = Formatter.formatIpAddress((applicationContext.getSystemService(WIFI_SERVICE) as WifiManager).connectionInfo.ipAddress)
        val prefs = getSharedPreferences("OyunCeviriAyar", 0)

        val l = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 60, 56, 48)
            setBackgroundColor(Color.parseColor("#1A1A2E"))
        }

        l.addView(TextView(this).apply {
            text = "OyunCeviri v4.5"
            textSize = 24f
            setTextColor(Color.parseColor("#FFE600"))
            typeface = Typeface.DEFAULT_BOLD
        })

        l.addView(TextView(this).apply {
            text = "TV Adresi: http://$ip:8080\n"
            textSize = 15f
            setTextColor(Color.parseColor("#A2B2EE"))
        })

        l.addView(TextView(this).apply {
            text = "Oynadigin Oyunu Sec:"
            textSize = 15f
            setTextColor(Color.parseColor("#A2B2EE"))
        })

        val games = arrayOf("Genel PS5 Oyunu", "God of War Ragnarok", "Red Dead Redemption 2", "Marvel's Spider-Man 2", "The Last of Us Part II", "Ghost of Tsushima", "Cyberpunk 2077", "Elden Ring", "GTA V", "FC 25 / FIFA")
        val spinner = Spinner(this).apply {
            setBackgroundColor(Color.parseColor("#16213E"))
        }
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, games)
        val savedGame = prefs.getString("selected_game", "Genel PS5 Oyunu")
        val idx = games.indexOf(savedGame)
        if (idx >= 0) spinner.setSelection(idx)

        val customGameInput = EditText(this).apply {
            hint = "Veya baska oyun adi yaz"
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            if (idx < 0 && savedGame != null) setText(savedGame)
        }

        val apiInput = EditText(this).apply {
            hint = "Gemini API Anahtari"
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            setText(prefs.getString("gemini_key", ""))
        }

        val boldSwitch = Switch(this).apply {
            text = "Kalin Altyazi Metni (Bold)"
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding(0, 16, 0, 24)
            isChecked = prefs.getBoolean("bold_text", true)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("bold_text", checked).apply() }
        }

        val saveBtn = Button(this).apply {
            text = "Ayarlari ve Oyunu Kaydet"
            setBackgroundColor(Color.parseColor("#0F3460"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val chosen = if (customGameInput.text.toString().trim().isNotEmpty()) customGameInput.text.toString().trim() else spinner.selectedItem.toString()
                prefs.edit().putString("gemini_key", apiInput.text.toString().trim()).putString("selected_game", chosen).apply()
                Toast.makeText(this@MainActivity, "Kaydedildi: $chosen", Toast.LENGTH_SHORT).show()
            }
        }

        val permBtn = Button(this).apply {
            text = "1. Ustte Gosterme Izni"
            setBackgroundColor(Color.parseColor("#0F3460"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                else Toast.makeText(this@MainActivity, "Izin Tamam", Toast.LENGTH_SHORT).show()
            }
        }

        val startBtn = Button(this).apply {
            text = "2. PS5 Altyaziyi Baslat"
            setBackgroundColor(Color.parseColor("#E94560"))
            setTextColor(Color.WHITE)
            setOnClickListener { startActivityForResult(pm.createScreenCaptureIntent(), 1001) }
        }

        val stopBtn = Button(this).apply {
            text = "Durdur"
            setBackgroundColor(Color.parseColor("#16213E"))
            setTextColor(Color.WHITE)
            setOnClickListener { stopService(Intent(this@MainActivity, ScreenCaptureService::class.java)) }
        }

        l.addView(spinner)
        l.addView(customGameInput)
        l.addView(apiInput)
        l.addView(boldSwitch)
        l.addView(saveBtn)
        l.addView(permBtn)
        l.addView(startBtn)
        l.addView(stopBtn)
        setContentView(l)
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == 1001 && res == Activity.RESULT_OK && data != null) {
            val i = Intent(this, ScreenCaptureService::class.java).apply { putExtra("code", res); putExtra("data", data) }
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
            Toast.makeText(this, "Basladi!", Toast.LENGTH_LONG).show()
        }
    }
}
