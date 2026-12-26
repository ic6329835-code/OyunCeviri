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
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var projectionManager: MediaProjectionManager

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
            text = "OyunCeviri v2.0 (PS5 Canli Altyazi)"
            textSize = 22f
            setPadding(0, 0, 0, 24)
        }

        val infoText = TextView(this).apply {
            text = "TV Tarayici Adresin:\nhttp://$ip:8080\n\nAdimlar:\n1. Ustte Gosterme Izni Ver\n2. PS5 Altyazi Ceviriyi Baslat\n\nSonra PS Remote Play ile oyununa gir!"
            textSize = 16f
            setPadding(0, 0, 0, 32)
        }

        val permBtn = Button(this).apply {
            text = "1. Ustte Gosterme Izni Ver"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                } else {
                    Toast.makeText(this@MainActivity, "Izin zaten verilmis", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val startBtn = Button(this).apply {
            text = "2. PS5 Altyazi Ceviriyi Baslat"
            setOnClickListener {
                startActivityForResult(projectionManager.createScreenCaptureIntent(), 1001)
            }
        }

        val stopBtn = Button(this).apply {
            text = "Ceviriyi Durdur"
            setOnClickListener {
                stopService(Intent(this@MainActivity, ScreenCaptureService::class.java))
                Toast.makeText(this@MainActivity, "Ceviri durduruldu", Toast.LENGTH_SHORT(.show()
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
            Toast.makeText(this, "Basladi! Simdi PS Remote Play ac.", Toast.LENGTH_LONG).show()
        }
    }
}
