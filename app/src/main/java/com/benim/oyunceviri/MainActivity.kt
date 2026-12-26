package com.benim.oyunceviri
import android.app.Activity
import android.content.*
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.*
import android.provider.Settings
import android.text.format.Formatter
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val wm = applicationContext.getSystemService(WIFI_SERVICE) as WifiManager
        val ip = Formatter.formatIpAddress(wm.connectionInfo.ipAddress)
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 80, 48, 48) }
        l.addView(TextView(this).apply { text = "OyunCeviri v2.0 (PS5)"; textSize = 22f })
        l.addView(TextView(this).apply { text = "\nTV Adresi: http://$ip:8080\n"; textSize = 18f })
        l.addView(Button(this).apply { text = "1. Ustte Gosterme Izni"; setOnClickListener { if (!Settings.canDrawOverlays(this@MainActivity)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) else Toast.makeText(this@MainActivity, "Izin Tamam", Toast.LENGTH_SHORT).show() } })
        l.addView(Button(this).apply { text = "2. PS5 Altyaziyi Baslat"; setOnClickListener { startActivityForResult(pm.createScreenCaptureIntent(), 1001) } })
        l.addView(Button(this).apply { text = "Durdur"; setOnClickListener { stopService(Intent(this@MainActivity, ScreenCaptureService::class.java)) } })
        setContentView(l)
    }
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == 1001 && res == Activity.RESULT_OK && data != null) {
            val i = Intent(this, ScreenCaptureService::class.java).apply { putExtra("code", res); putExtra("data", data) }
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
            Toast.makeText(this, "Basladi! PS Remote Play ac.", Toast.LENGTH_LONG).show()
        }
    }
}