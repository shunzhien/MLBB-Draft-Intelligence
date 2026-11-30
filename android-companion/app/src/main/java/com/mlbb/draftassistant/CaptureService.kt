package com.mlbb.draftassistant

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.math.abs

class CaptureService : Service() {
    companion object {
        const val EXTRA_RESULT_CODE = "capture_result_code"
        const val EXTRA_RESULT_DATA = "capture_result_data"
        const val ACTION_SHOW_PANEL = "com.mlbb.draftassistant.SHOW_PANEL"
        private const val CHANNEL_ID = "mlbb_capture"
        private const val NOTIFICATION_ID = 702
    }

    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var overlayRoot: LinearLayout? = null
    private var overlayHeader: TextView? = null
    private var overlayBody: TextView? = null
    private var overlayScroll: ScrollView? = null
    private var overlayCards: LinearLayout? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var collapsed = false
    private var lastText = ""
    private var lastOcrAt = 0L
    @Volatile private var analysisInFlight = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_SHOW_PANEL) {
            if (projection != null && overlayRoot == null) createOverlay()
            updateNotification(if (overlayRoot != null) "Panel ditampilkan kembali." else "Capture belum aktif. Buka aplikasi dan mulai capture.")
            return START_NOT_STICKY
        }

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
        if (overlayRoot != null) return
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            updateNotification("Izin tampil di atas aplikasi lain belum aktif.")
            return
        }
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.argb(242, 10, 19, 35))
                cornerRadius = dp(15).toFloat()
                setStroke(dp(1), Color.rgb(72, 145, 220))
            }
        }
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val heading = TextView(this).apply {
            text = "MLBB DRAFT • ORIGINAL"
            setTextColor(Color.rgb(135, 194, 255))
            textSize = 10f
            setPadding(dp(3), dp(6), dp(4), dp(6))
            isSingleLine = true
        }
        val spacer = View(this)
        val minimize = TextView(this).apply {
            text = "—"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(10), dp(3), dp(10), dp(3))
            setOnClickListener { toggleCollapsed() }
        }
        val close = TextView(this).apply {
            text = "×"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(255, 155, 155))
            setPadding(dp(10), dp(2), dp(4), dp(2))
            setOnClickListener { removeOverlay() }
        }
        headerRow.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        headerRow.addView(minimize)
        headerRow.addView(close)
        val body = TextView(this).apply {
            text = "Screen capture aktif.\nMenunggu frame MLBB..."
            setTextColor(Color.WHITE)
            textSize = 9.5f
            maxLines = 2
            setLineSpacing(dp(1).toFloat(), 1f)
            setPadding(dp(3), dp(4), dp(3), dp(4))
        }
        val cards = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(2), 0, dp(2))
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(body)
            addView(cards)
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            addView(content)
        }
        panel.addView(headerRow)
        panel.addView(scroll, LinearLayout.LayoutParams(-1, dp(145)))

        val overlayType = if (Build.VERSION.SDK_INT >= 26) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            dp(185),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(8)
            y = dp(92)
        }

        // Drag the title area. A tap on the title expands a minimized panel.
        heading.setOnTouchListener(object : View.OnTouchListener {
            private var downRawX = 0f
            private var downRawY = 0f
            private var startX = 0
            private var startY = 0
            private var moved = false

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                val p = overlayParams ?: return false
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = event.rawX
                        downRawY = event.rawY
                        startX = p.x
                        startY = p.y
                        moved = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - downRawX
                        val dy = event.rawY - downRawY
                        if (abs(dx) > dp(5) || abs(dy) > dp(5)) moved = true
                        if (moved) {
                            // With END gravity, moving right decreases the x offset.
                            p.x = (startX - dx.toInt()).coerceAtLeast(0)
                            p.y = (startY + dy.toInt()).coerceAtLeast(0)
                            try { wm.updateViewLayout(panel, p) } catch (_: Exception) {}
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved && collapsed) toggleCollapsed()
                        return true
                    }
                }
                return true
            }
        })

        try {
            wm.addView(panel, params)
            overlayRoot = panel
            overlayHeader = heading
            overlayBody = body
            overlayScroll = scroll
            overlayCards = cards
            overlayParams = params
            collapsed = false
        } catch (e: Exception) {
            updateNotification("Panel overlay gagal tampil: ${e.javaClass.simpleName}")
        }
    }

    private fun toggleCollapsed() {
        val panel = overlayRoot ?: return
        val body = overlayBody ?: return
        val scroll = overlayScroll ?: return
        val header = overlayHeader ?: return
        val params = overlayParams ?: return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        collapsed = !collapsed
        body.visibility = if (collapsed) View.GONE else View.VISIBLE
        scroll.visibility = if (collapsed) View.GONE else View.VISIBLE
        header.text = if (collapsed) "MLBB • TAP UNTUK BUKA" else "MLBB DRAFT • ORIGINAL"
        params.width = dp(if (collapsed) 120 else 185)
        try { wm.updateViewLayout(panel, params) } catch (_: Exception) {}
    }

    private fun removeOverlay() {
        val panel = overlayRoot ?: return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        try { wm.removeView(panel) } catch (_: Exception) {}
        overlayRoot = null
        overlayHeader = null
        overlayBody = null
        overlayScroll = null
        overlayCards = null
        overlayParams = null
        updateNotification("Panel ditutup. Capture tetap berjalan; buka aplikasi untuk menampilkan lagi.")
    }

    private fun maskOverlayRegion(bitmap: Bitmap) {
        val panel = overlayRoot ?: return
        try {
            val location = IntArray(2)
            panel.getLocationOnScreen(location)
            val left = location[0].coerceAtLeast(0)
            val top = location[1].coerceAtLeast(0)
            val right = (left + panel.width).coerceAtMost(bitmap.width)
            val bottom = (top + panel.height).coerceAtMost(bitmap.height)
            if (right > left && bottom > top) {
                val canvas = Canvas(bitmap)
                val paint = Paint().apply { color = Color.BLACK }
                canvas.drawRect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), paint)
            }
        } catch (_: Exception) {
        }
    }

    private fun renderDraftAdvice(advice: DraftAdvice) {
        mainHandler.post {
            val body = overlayBody ?: return@post
            val cards = overlayCards ?: return@post
            val order = advice.firstPickSide?.let { " • ${if (it == "TIM") "KITA" else "LAWAN"} PICK PERTAMA" }.orEmpty()
            body.text = "${advice.phase} • ${advice.status}$order"
            cards.removeAllViews()
            when (advice.phase) {
                "FASE BAN" -> {
                    addIconRow(cards, "PRIORITAS BAN", advice.recommendedBans, false)
                    addRosterIconRow(cards, "RIWAYAT BAN • KITA / LAWAN", advice.ownBans, advice.enemyBans)
                    addIconRow(cards, "CALON PICK", advice.nextPicks, false)
                    addRosterIconRow(cards, "PICK TERSIMPAN • KITA / LAWAN", advice.ownPicks, advice.enemyPicks)
                }
                "LAWAN SEDANG PICK", "TIM KAMU SEDANG PICK", "FASE PICK" -> {
                    addIconRow(cards, "COUNTER PICK", advice.counterPicks, false)
                    addIconRow(cards, "REKOMENDASI PICK", advice.nextPicks, false)
                    addRosterIconRow(cards, "PICK TERSIMPAN • KITA / LAWAN", advice.ownPicks, advice.enemyPicks)
                    addRosterIconRow(cards, "RIWAYAT BAN • KITA / LAWAN", advice.ownBans, advice.enemyBans)
                    addIconRow(cards, "ITEM SITUASIONAL", advice.itemSuggestions, true)
                }
                else -> {
                    addIconRow(cards, "SARAN ITEM / BUILD", advice.itemSuggestions, true)
                    addRosterIconRow(cards, "PICK TERSIMPAN • KITA / LAWAN", advice.ownPicks, advice.enemyPicks)
                    addRosterIconRow(cards, "RIWAYAT BAN • KITA / LAWAN", advice.ownBans, advice.enemyBans)
                }
            }
        }
    }

    private fun addRosterIconRow(parent: LinearLayout, title: String, own: List<String>, enemy: List<String>) {
        parent.addView(TextView(this).apply {
            text = title
            textSize = 8.5f
            setTextColor(Color.rgb(128, 190, 255))
            setPadding(dp(2), dp(4), dp(2), dp(2))
        })
        val horizontal = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
        }
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val entries = own.map { it to "K" } + enemy.map { it to "L" }
        if (entries.isEmpty()) {
            strip.addView(TextView(this).apply {
                text = "Belum ada hero tersimpan"
                textSize = 8.5f
                setTextColor(Color.LTGRAY)
                setPadding(dp(3), dp(2), dp(3), dp(3))
            })
        } else {
            entries.take(10).forEach { (name, side) ->
                val chip = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(2), dp(1), dp(2), dp(2))
                }
                val icon = ImageView(this)
                val resourceId = HeroIconAssets.heroDrawable(this, name)
                if (resourceId != 0) {
                    icon.setImageResource(resourceId)
                    icon.scaleType = ImageView.ScaleType.CENTER_CROP
                }
                icon.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(5).toFloat()
                    setStroke(dp(2), if (side == "K") Color.rgb(55, 160, 255) else Color.rgb(245, 90, 105))
                }
                chip.addView(icon, LinearLayout.LayoutParams(dp(32), dp(32)))
                chip.addView(TextView(this).apply {
                    text = "$side ${if (name.length > 7) name.take(6) + "…" else name}"
                    textSize = 7f
                    maxLines = 1
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                }, LinearLayout.LayoutParams(dp(44), -2))
                strip.addView(chip, LinearLayout.LayoutParams(dp(46), -2))
            }
        }
        horizontal.addView(strip)
        parent.addView(horizontal, LinearLayout.LayoutParams(-1, -2))
    }

    private fun addIconRow(parent: LinearLayout, title: String, names: List<String>, isItem: Boolean) {
        val heading = TextView(this).apply {
            text = title
            textSize = 8.5f
            setTextColor(Color.rgb(128, 190, 255))
            setPadding(dp(2), dp(4), dp(2), dp(2))
        }
        parent.addView(heading)
        val horizontal = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
        }
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        if (names.isEmpty()) {
            strip.addView(TextView(this).apply {
                text = if (title == "COUNTER" || title == "PICK • LAWAN") "Menunggu deteksi"
                    else if (title == "ITEM") "Muncul saat komposisi terbaca" else "—"
                textSize = 8.5f
                setTextColor(Color.LTGRAY)
                setPadding(dp(3), dp(2), dp(3), dp(3))
            })
        } else {
            names.take(4).forEach { name ->
                val chip = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(2), dp(1), dp(2), dp(2))
                }
                val icon = ImageView(this)
                val resourceId = if (isItem) HeroIconAssets.itemDrawable(this, name)
                    else HeroIconAssets.heroDrawable(this, name)
                if (resourceId != 0) {
                    icon.setImageResource(resourceId)
                    icon.scaleType = ImageView.ScaleType.CENTER_CROP
                } else {
                    icon.background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.rgb(35, 75, 115))
                        setStroke(dp(1), Color.rgb(95, 165, 235))
                    }
                }
                chip.addView(icon, LinearLayout.LayoutParams(dp(34), dp(34)))
                chip.addView(TextView(this).apply {
                    text = if (name.length > 10) name.take(9) + "…" else name
                    textSize = 7.5f
                    maxLines = 1
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                }, LinearLayout.LayoutParams(dp(44), -2))
                strip.addView(chip, LinearLayout.LayoutParams(dp(46), -2))
            }
        }
        horizontal.addView(strip)
        parent.addView(horizontal, LinearLayout.LayoutParams(-1, -2))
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
                    if (analysisInFlight || now - lastOcrAt < 450L) {
                        image.close()
                        image = null
                        return@setOnImageAvailableListener
                    }
                    lastOcrAt = now
                    val capturedImage = image
                    val bitmap = imageToBitmap(capturedImage)
                    capturedImage.close()
                    image = null
                    if (bitmap == null) {
                        setOverlayText("Frame capture terbaca, tetapi bitmap tidak dapat diproses.")
                        return@setOnImageAvailableListener
                    }
                    maskOverlayRegion(bitmap)
                    val input = InputImage.fromBitmap(bitmap, 0)
                    analysisInFlight = true
                    recognizer.process(input)
                        .addOnSuccessListener(analysisExecutor) { result ->
                            try {
                                val rawText = result.text
                                val textLines = result.textBlocks.flatMap { block ->
                                    block.lines.mapNotNull { line ->
                                        line.boundingBox?.let { bounds -> line.text to android.graphics.Rect(bounds) }
                                    }
                                }
                                val phase = DraftAdvisor.detectPhase(rawText)
                                val vision = DraftVision.analyze(applicationContext, bitmap, rawText, textLines)
                                val roster = DraftSessionTracker.update(
                                    rawText, phase, vision, textLines, bitmap.width, bitmap.height, DraftAdvisor.heroNames
                                )
                                val advice = DraftAdvisor.buildAdvice(phase, roster)
                                val fingerprint = roster.fingerprint() + "|" + phase
                                if (fingerprint != lastText) {
                                    lastText = fingerprint
                                    renderDraftAdvice(advice)
                                    updateNotification("$phase • roster ${roster.picksOwn.size + roster.picksEnemy.size}/10")
                                }
                            } catch (e: Exception) {
                                setOverlayText("Analisis frame gagal: ${e.javaClass.simpleName}")
                            } finally {
                                if (!bitmap.isRecycled) bitmap.recycle()
                                analysisInFlight = false
                            }
                        }
                        .addOnFailureListener {
                            setOverlayText("OCR aktif, tetapi frame ini belum terbaca. Coba pastikan MLBB tidak sedang menampilkan transisi.")
                            if (!bitmap.isRecycled) bitmap.recycle()
                            analysisInFlight = false
                        }
                }
            } catch (_: Exception) {
                image?.close()
                analysisInFlight = false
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
        setOverlayText("Screen capture aktif.\nPanel bisa digeser dari judul, diminimalkan dengan —, atau ditutup dengan ×.")
        updateNotification("Screen capture + panel overlay aktif. Buka MLBB.")
    }

    private fun imageToBitmap(image: Image): Bitmap? {
        return try {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * image.width
            val paddedWidth = image.width + rowPadding / pixelStride
            val full = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
            full.copyPixelsFromBuffer(buffer)
            if (paddedWidth == image.width) {
                full
            } else {
                val cropped = Bitmap.createBitmap(full, 0, 0, image.width, image.height)
                full.recycle()
                cropped
            }
        } catch (_: Exception) {
            null
        }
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
        removeOverlay()
        virtualDisplay?.release()
        reader?.close()
        projection?.stop()
        recognizer.close()
        analysisExecutor.shutdownNow()
        super.onDestroy()
    }
}
