package com.mlbb.draftassistant

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val requestCapture = 4102
    private val requestNotifications = 4103
    private val requestOverlay = 4104

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), requestNotifications)
        }
    }

    private fun buildUi() {
        val pad = (20 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(pad, pad * 2, pad, pad)
        }
        root.addView(TextView(this).apply {
            text = "MLBB DRAFT COMPANION"
            textSize = 23f
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "ORIGINAL SERVER ONLY\n\nVersi uji 0.5.0: roster draft persisten, deteksi portrait lebih luas, rekomendasi counter dan panel ikon hero/item. Panel ringkas bisa digeser, diminimalkan, dan ditutup."
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, pad, 0, pad)
        })
        status = TextView(this).apply {
            text = "Status: belum aktif"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, pad, 0, pad)
        }
        root.addView(status)
        root.addView(Button(this).apply {
            text = "MULAI MEMBACA LAYAR"
            setOnClickListener { ensureOverlayPermissionThenCapture() }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "TAMPILKAN PANEL LAGI"
            setOnClickListener {
                val show = Intent(this@MainActivity, CaptureService::class.java).apply {
                    action = CaptureService.ACTION_SHOW_PANEL
                }
                startService(show)
                status.text = "Meminta panel ditampilkan kembali jika sesi capture masih aktif."
            }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "HENTIKAN"
            setOnClickListener {
                stopService(Intent(this@MainActivity, CaptureService::class.java))
                status.text = "Status: dihentikan"
            }
        }, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }

    private fun ensureOverlayPermissionThenCapture() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            status.text = "Izinkan 'Tampil di atas aplikasi lain', lalu kembali ke sini."
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivityForResult(intent, requestOverlay)
            return
        }
        requestScreenCapture()
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        @Suppress("DEPRECATION")
        startActivityForResult(manager.createScreenCaptureIntent(), requestCapture)
    }

    @Deprecated("Deprecated API retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestOverlay) {
            if (Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this)) {
                status.text = "Izin overlay aktif. Meminta izin screen capture..."
                requestScreenCapture()
            } else {
                status.text = "Izin overlay belum diberikan."
            }
            return
        }
        if (requestCode != requestCapture) return
        if (resultCode == RESULT_OK && data != null) {
            val service = Intent(this, CaptureService::class.java).apply {
                putExtra(CaptureService.EXTRA_RESULT_CODE, resultCode)
                putExtra(CaptureService.EXTRA_RESULT_DATA, data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(service) else startService(service)
            status.text = "Status: capture + overlay aktif. Buka MLBB."
        } else {
            status.text = "Status: izin screen capture tidak diberikan."
        }
    }
}
