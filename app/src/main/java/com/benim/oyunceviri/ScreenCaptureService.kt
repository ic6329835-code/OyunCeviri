package com.benim.oyunceviri
import android.app.*
import android.content.*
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
import java.net.ServerSocket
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
    private var last = ""
    @Volatile private var sub = "PS5 Altyazi Bekleniyor..."

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val cid = "oyun_ceviri"
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(cid, "Ceviri", NotificationManager.IMPORTANCE_LOW))
        }
        startForeground(1, NotificationCompat.Builder(this, cid).setContentTitle("OyunCeviri").setContentText("Aktif").setSmallIcon(android.R.drawable.ic_menu_search).build())
        tr = Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(TranslateLanguage.ENGLISH).setTargetLanguage(TranslateLanguage.TURKISH).build())
        tr.downloadModelIfNeeded()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        ov = TextView(this).apply { text = sub; textSize = 22f; setTextColor(Color.YELLOW); setBackgroundColor(Color.parseColor("#CC000000")); setPadding(32,16,32,16); gravity = Gravity.CENTER }
        val p = WindowManager.LayoutParams(-1, -2, if (Build.VERSION.SDK_INT >= 26) 2038 else 2002, 24, -3).apply { gravity = Gravity.BOTTOM; y = 60 }
        try { wm?.addView(ov, p) } catch (e: Exception) {}
        Executors.newSingleThreadExecutor().execute {
            try {
                val srv = ServerSocket(8080)
                while (true) {
                    val c = srv.accept()
                    val html = "<html><head><meta charset=utf-8><meta http-equiv=refresh content=1><style>body{background:#000;color:#ffe600;font-family:sans-serif;display:flex;justify-content:center;align-items:flex-end;height:90vh;margin:0}div{font-size:48px;text-align:center;padding:20px}</style></head><body><div>" + sub + "</div></body></html>"
                    val header = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=UTF-8\r\n\r\n"
                    c.getOutputStream().write((header + html).toByteArray(Charsets.UTF_8))
                    c.close()
                }
            } catch (e: Exception) {}
        }
    }

    override fun onStartCommand(i: Intent?, f: Int, sid: Int): Int {
        val code = i?.getIntExtra("code", 0) ?: return 2
        val data = i.getParcelableExtra<Intent>("data") ?: return 2
        mp = (getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager).getMediaProjection(code, data)
        val m = resources.displayMetrics
        ir = ImageReader.newInstance(m.widthPixels, m.heightPixels, PixelFormat.RGBA_8888, 2)
        vd = mp?.createVirtualDisplay("Cap", m.widthPixels, m.heightPixels, m.densityDpi, 16, ir?.surface, null, null)
        h.postDelayed(object : Runnable { override fun run() { scan(); h.postDelayed(this, 1200) } }, 1200)
        return 1
    }

    private fun scan() {
        val img = ir?.acquireLatestImage() ?: return
        val pl = img.planes[0]
        val pad = pl.rowStride - pl.pixelStride * img.width
        val bmp = Bitmap.createBitmap(img.width + pad / pl.pixelStride, img.height, Bitmap.Config.ARGB_8888)
        bmp.copyPixelsFromBuffer(pl.buffer)
        img.close()
        val cy = (bmp.height * 0.65).toInt()
        val crop = Bitmap.createBitmap(bmp, 0, cy, bmp.width, bmp.height - cy)
        rec.process(InputImage.fromBitmap(crop, 0)).addOnSuccessListener { vt ->
            val t = vt.text.trim()
            if (t.length > 3 && t != last) {
                last = t
                tr.translate(t).addOnSuccessListener { res -> sub = res; ov?.text = res }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        vd?.release(); mp?.stop()
        try { wm?.removeView(ov) } catch (e: Exception) {}
    }
}