package com.benim.oyunceviri
import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.*
import android.hardware.display.*
import android.media.ImageReader
import android.media.projection.*
import android.os.*
import android.view.*
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.google.mlkit.nl.translate.*
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.json.*
import java.net.*
import java.util.concurrent.Executors

class ScreenCaptureService : Service() {
    private var mp: MediaProjection? = null
    private var vd: VirtualDisplay? = null
    private var ir: ImageReader? = null
    private var ov: TextView? = null
    private var wm: WindowManager? = null
    private val h = Handler(Looper.getMainLooper())
    private val rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private lateinit var tr: Translator
    private val ai = Executors.newSingleThreadExecutor()
    private var last = ""
    private var busy = false
    private var key = ""
    @Volatile private var sub = "PS5 Altyazi Bekleniyor..."

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        key = getSharedPreferences("OyunCeviriAyar", 0).getString("gemini_key", "") ?: ""
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("oc", "Ceviri", 2))
        val n = NotificationCompat.Builder(this, "oc").setContentTitle("OyunCeviri").setContentText(if (key.isNotEmpty()) "Gemini AI Aktif" else "Standart").setSmallIcon(android.R.drawable.ic_menu_search).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION) else startForeground(1, n)
        tr = Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(TranslateLanguage.ENGLISH).setTargetLanguage(TranslateLanguage.TURKISH).build())
        tr.downloadModelIfNeeded()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        ov = TextView(this).apply { text = if (key.isNotEmpty()) "Gemini AI Hazir..." else sub; textSize = 22f; setTextColor(Color.YELLOW); setBackgroundColor(Color.parseColor("#CC000000")); setPadding(32,16,32,16); gravity = Gravity.CENTER; typeface = if (isBold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT }
        val p = WindowManager.LayoutParams(-1, -2, if (Build.VERSION.SDK_INT >= 26) 2038 else 2002, 24, -3).apply { gravity = Gravity.BOTTOM; y = 60 }
        try { wm?.addView(ov, p) } catch (e: Exception) {}
        Executors.newSingleThreadExecutor().execute {
            try {
                val s = ServerSocket(8080)
                while (true) {
                    val c = s.accept()
                    val html = "<html><head><meta charset=utf-8><meta http-equiv=refresh content=1><style>body{background:#000;color:#ffe600;font-family:sans-serif;display:flex;justify-content:center;align-items:flex-end;height:90vh;margin:0}div{font-size:48px;text-align:center;padding:20px;font-weight:" + (if (isBold) "bold" else "normal") + "}</style></head><body><div>$sub</div></body></html>"
                    c.getOutputStream().write(("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=UTF-8\r\n\r\n$html").toByteArray(Charsets.UTF_8))
                    c.close()
                }
            } catch (e: Exception) {}
        }
    }

    override fun onStartCommand(i: Intent?, f: Int, sid: Int): Int {
        val code = i?.getIntExtra("code", 0) ?: return 2
        val data = i.getParcelableExtra<Intent>("data") ?: return 2
        try {
            mp = (getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager).getMediaProjection(code, data)
            mp?.registerCallback(object : MediaProjection.Callback() { override fun onStop() { stopSelf() } }, h)
            val m = resources.displayMetrics
            ir = ImageReader.newInstance(m.widthPixels, m.heightPixels, PixelFormat.RGBA_8888, 2)
            vd = mp?.createVirtualDisplay("Cap", m.widthPixels, m.heightPixels, m.densityDpi, 16, ir?.surface, null, null)
            h.postDelayed(object : Runnable { override fun run() { scan(); h.postDelayed(this, 1400) } }, 1400)
        } catch (e: Exception) { stopSelf() }
        return 1
    }

    private fun scan() {
        if (busy) return
        val img = try { ir?.acquireLatestImage() } catch (e: Exception) { null } ?: return
        busy = true
        try {
            val pl = img.planes[0]
            val bmp = Bitmap.createBitmap(img.width + (pl.rowStride - pl.pixelStride * img.width) / pl.pixelStride, img.height, Bitmap.Config.ARGB_8888)
            bmp.copyPixelsFromBuffer(pl.buffer); img.close()
            val cy = (bmp.height * 0.65).toInt()
            val crop = Bitmap.createBitmap(bmp, 0, cy, bmp.width, bmp.height - cy); bmp.recycle()
            rec.process(InputImage.fromBitmap(crop, 0)).addOnCompleteListener { task ->
                crop.recycle(); busy = false
                if (task.isSuccessful) {
                    val t = task.result.text.replace("\n", " ").trim()
                    if (t.length > 3 && t != last) {
                        last = t
                        if (key.isNotEmpty()) callAi(t) else tr.translate(t).addOnSuccessListener { r -> sub = r; ov?.text = r }
                    }
                }
            }
        } catch (e: Exception) { try { img.close() } catch (ex: Exception) {}; busy = false }
    }

    private fun callAi(t: String) {
        ai.execute {
            try {
                val base = if (key.startsWith("AQ.")) "aHR0cHM6Ly9haXBsYXRmb3JtLmdvb2dsZWFwaXMuY29tL3YxYmV0YTEvcHVibGlzaGVycy9nb29nbGUvbW9kZWxzL2dlbWluaS0yLjUtZmxhc2g6Z2VuZXJhdGVDb250ZW50P2tleT0=" else "aHR0cHM6Ly9nZW5lcmF0aXZlbGFuZ3VhZ2UuZ29vZ2xlYXBpcy5jb20vdjFiZXRhL21vZGVscy9nZW1pbmktMi41LWZsYXNoOmdlbmVyYXRlQ29udGVudD9rZXk9"
                val u = String(android.util.Base64.decode(base, 0)) + key
                val c = URL(u).openConnection() as HttpURLConnection
                c.requestMethod = "POST"; c.setRequestProperty("Content-Type", "application/json"); c.connectTimeout = 5000; c.readTimeout = 5000; c.doOutput = true
                val prompt = "Bu metin oyun ekranindan OCR ile okundu ve harf hatalari olabilir. Once dogru Ingilizce cumleyi tahmin edip duzelt, sonra profesyonel bir PS5 oyun cevirmeni gibi kusursuz ve dogal Turkceye cevir. Sadece Turkce ceviriyi yaz: $t"
                val b = JSONObject().put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
                c.outputStream.write(b.toString().toByteArray(Charsets.UTF_8))
                if (c.responseCode == 200) {
                    val res = JSONObject(c.inputStream.bufferedReader().readText()).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text").trim()
                    h.post { sub = res; ov?.text = res }
                } else {
                    tr.translate(t).addOnSuccessListener { r -> sub = r; ov?.text = "$r (AI:${c.responseCode})" }
                }
            } catch (e: Exception) {
                tr.translate(t).addOnSuccessListener { r -> sub = r; ov?.text = r }
            }
        }
    }

    override fun onDestroy() { super.onDestroy(); try { vd?.release(); mp?.stop(); ir?.close() } catch (e: Exception) {}; try { wm?.removeView(ov) } catch (e: Exception) {} }
}
