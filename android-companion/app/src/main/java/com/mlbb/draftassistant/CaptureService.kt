package com.mlbb.draftassistant

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class CaptureService : Service() {
    companion object {
        const val EXTRA_RESULT_CODE = "capture_result_code"
        const val EXTRA_RESULT_DATA = "capture_result_data"
        private const val CHANNEL_ID = "mlbb_capture"
        private const val NOTIFICATION_ID = 702
    }

    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var overlayRoot: LinearLayout? = null
    private var overlayBody: TextView? = null
    private var lastText = ""
    private var lastOcrAt = 0L
    private val mainHandler = Handler(Looper.getMainLooper())
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val notification = buildNotification("Menyiapkan pembacaan layar.")
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        val data = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }
        if (data == null || resultCode == 0) {
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, data)
            projection?.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    stopSelf()
                }
            }, mainHandler)
            createOverlay()
            startCapture()
        } catch (e: Exception) {
            updateNotification("Gagal memulai capture: ${e.javaClass.simpleName}")
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun createOverlay() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            updateNotification("Izin tampil di atas aplikasi lain belum aktif.")
            return
        }
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.argb(238, 12, 22, 38))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.rgb(70, 125, 190))
            }
        }
        val heading = TextView(this).apply {
            text = "MLBB DRAFT INTELLIGENCE"
            setTextColor(Color.rgb(125, 185, 255))
            textSize = 12f
        }
        val body = TextView(this).apply {
            text = "Membaca layar MLBB...\nMenunggu teks game."
            setTextColor(Color.WHITE)
            textSize = 12f
            setPadding(0, dp(7), 0, 0)
        }
        panel.addView(heading)
        panel.addView(body)
        val params = WindowManager.LayoutParams(
            dp(286),
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(8)
            y = dp(95)
        }
        try {
            wm.addView(panel, params)
            overlayRoot = panel
            overlayBody = body
        } catch (e: Exception) {
            updateNotification("Panel overlay gagal tampil: ${e.javaClass.simpleName}")
        }
    }

    private fun setOverlayText(text: String) {
        mainHandler.post { overlayBody?.text = text }
    }

    private fun startCapture() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        val width = metrics.widthPixels.coerceAtLeast(1)
        val height = metrics.heightPixels.coerceAtLeast(1)
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        reader?.setOnImageAvailableListener({ imageReader ->
            var image: Image? = null
            try {
                image = imageReader.acquireLatestImage()
                if (image != null) {
                    val now = System.currentTimeMillis()
                    if (now - lastOcrAt < 1100L) {
                        image.close()
                        image = null
                        return@setOnImageAvailableListener
                    }
                    lastOcrAt = now
                    val capturedImage = image
                    val input = InputImage.fromMediaImage(capturedImage, 0)
                    recognizer.process(input)
                        .addOnSuccessListener { result ->
                            val lines = result.text.lineSequence()
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                                .filterNot { it.contains("MLBB DRAFT INTELLIGENCE", true) || it.contains("Membaca layar MLBB", true) }
                                .take(12)
                                .toList()
                            val text = lines.joinToString(" • ")
                            if (text.isNotBlank() && text != lastText) {
                                lastText = text
                                val phase = when {
                                    text.contains("Fase Ban", true) -> "FASE BAN TERDETEKSI"
                                    text.contains("Tim Lawan Memilih", true) -> "TIM LAWAN SEDANG PICK"
                                    text.contains("Timmu Memilih", true) || text.contains("Timmu Memilih", true) -> "TIM KAMU SEDANG PICK"
                                    text.contains("Memilih Hero", true) -> "FASE PEMILIHAN HERO"
                                    text.contains("Lane Saat Ini", true) -> "LOBBY / PEMILIHAN LANE"
                                    else -> "LAYAR TERBACA"
                                }
                                val preview = text.take(235)
                                setOverlayText(
                                    "$phase\n\nTeks terbaca:\n$preview\n\nAnalisis hero otomatis sedang dikembangkan. Teks ini belum dianggap sebagai daftar pick/ban."
                                )
                                updateNotification("$phase • OCR aktif")
                            }
                        }
                        .addOnFailureListener {
                            setOverlayText("OCR aktif, tetapi frame ini belum terbaca. Pastikan MLBB tidak memblokir capture.")
                        }
                        .addOnCompleteListener { capturedImage.close() }
                    image = null
                }
            } catch (_: Exception) {
                image?.close()
            }
        }, mainHandler)

        virtualDisplay = projection?.createVirtualDisplay(
            "MLBB-Draft-Companion",
            width,
            height,
            metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface,
            null,
            mainHandler
        )
        setOverlayText("Screen capture aktif.\nMenunggu frame MLBB...")
        updateNotification("Screen capture + panel overlay aktif. Buka MLBB.")
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "MLBB Screen Reader", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(message: String): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID) else Notification.Builder(this)
        return builder.setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("MLBB Draft Companion")
            .setContentText(message)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(message: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(message))
    }

    override fun onDestroy() {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        overlayRoot?.let {
            try { wm.removeView(it) } catch (_: Exception) {}
        }
        overlayRoot = null
        overlayBody = null
        virtualDisplay?.release()
        reader?.close()
        projection?.stop()
        recognizer.close()
        super.onDestroy()
    }
}
