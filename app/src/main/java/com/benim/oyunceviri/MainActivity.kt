package com.benim.oyunceviri

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.Formatter
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var projectionManager: MediaProjectionManager

    private val screenCaptureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra("code", result.resultCode)
                putExtra("data", result.data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(serviceIntent) else startService(serviceIntent)
            Toast.makeText(this, "Canlı Çeviri Başladı! Şimdi PS Remote Play'i aç.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager

        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val ip = Formatter.formatIpAddress(wifiManager.connectionInfo.ipAddress)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 80, 48, 48)
        }

        val title = TextView(this).apply {
            text = "OyunCeviri v2.0 (PS5 Canlı Altyazı)"
            textSize = 22f
            setPadding(0, 0, 0, 24)
        }

        val infoText = TextView(this).apply {
            text = "TV Tarayıcı Adresin:\nhttp://$ip:8080\n\nAdımlar:\n1. Önce 'Üstte Gösterme İzni Ver' butonuna bas.\n2. Sonra 'PS5 Altyazı Çeviriyi Başlat' butonuna bas.\n3. PS Remote Play'i aç ve oyununa gir!"
            textSize = 16f
            setPadding(0, 0, 0, 32)
        }

        val permBtn = Button(this).apply {
            text = "1. Üstte Gösterme İzni Ver"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                } else {
                    Toast.makeText(this@MainActivity, "İzin zaten verilmiş!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val startBtn = Button(this).apply {
            text = "2. PS5 Altyazı Çeviriyi Başlat"
            setOnClickListener {
                startActivityForResult(projectionManager.createScreenCaptureIntent(), 1001)
            }
        }

        val stopBtn = Button(this).apply {
            text = "Çeviriyi Durdur"
            setOnClickListener {
                stopService(Intent(this, ScreenCaptureService::class.java))
                Toast.makeText(this, "Çeviri durduruldu.", Toast.LENGTH_SHORT).show()
            }
        }

        layout.addView(title)
        layout.addView(infoText)
        layout.addView(permBtn)
        layout.addView(startBtn)
        layout.addView(stopBtn)
        setContentView(layout)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001 && resultCode == Activity.RESULT_OK && data != null) {
            val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra("code", resultCode)
                putExtra("data", data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(serviceIntent) else startService(serviceIntent)
            Toast.makeText(this, "Başladı! Şimdi PS Remote Play'i aç.", Toast.LENGTH_LONG).show()
        }
    }
}
