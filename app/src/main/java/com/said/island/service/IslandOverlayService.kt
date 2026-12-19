package com.said.island.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat

/**
 * Galaxy S25 Ultra kamera deliğinin (punch-hole) üstünde
 * gerçek Dynamic Island hapını çizen Foreground Service.
 */
class IslandOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var islandContainer: LinearLayout
    private lateinit var titleText: TextView
    private lateinit var subText: TextView
    private lateinit var params: WindowManager.LayoutParams

    private val handler = Handler(Looper.getMainLooper())
    private var isExpanded = false
    private var baseOffsetX = 0
    private var baseOffsetY = 14

    // Şarj tak/çıkar ve bildirim yayınlarını dinleyen alıcı
    private val islandReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_POWER_CONNECTED -> {
                    showExpanded("⚡ Süper Hızlı Şarj", "Şarj kablosu bağlandı", "#10B981")
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    showExpanded("🔌 Bağlantı Kesildi", "Şarj kablosu çıkarıldı", "#F43F5E")
                }
                ACTION_ISLAND_NOTIF -> {
                    val app = intent.getStringExtra("app") ?: "Bildirim"
                    val sender = intent.getStringExtra("sender") ?: ""
                    val text = intent.getStringExtra("text") ?: ""
                    val header = if (sender.isNotEmpty()) "$app • $sender" else app
                    showExpanded(header, text, "#38BDF8")
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        setupIslandView()
        registerReceivers()
    }

    private fun setupIslandView() {
        val density = resources.displayMetrics.density

        islandContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = createPillBackground("#0F172A", "#38BDF8", 999f)
            setPadding((14 * density).toInt(), (6 * density).toInt(), (14 * density).toInt(), (6 * density).toInt())
            setOnClickListener {
                if (isExpanded) collapseToPill()
                else showExpanded("Said Island v1", "S25 Ultra Kamera Adası Aktif", "#38BDF8")
            }
        }

        titleText = TextView(this).apply {
            text = "SI •"
            setTextColor(Color.WHITE)
            textSize = 11f
            maxLines = 1
        }

        subText = TextView(this).apply {
            text = ""
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 11f
            maxLines = 2
            visibility = TextView.GONE
        }

        islandContainer.addView(titleText)
        islandContainer.addView(subText)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            (112 * density).toInt(),
            (34 * density).toInt(),
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = (baseOffsetX * density).toInt()
            y = (baseOffsetY * density).toInt()
        }

        try {
            windowManager.addView(islandContainer, params)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun showExpanded(title: String, body: String, borderHex: String) {
        val density = resources.displayMetrics.density
        isExpanded = true
        handler.removeCallbacksAndMessages(null)

        titleText.text = title
        titleText.textSize = 12f
        subText.text = body
        subText.visibility = TextView.VISIBLE
        islandContainer.background = createPillBackground("#0F172A", borderHex, 24f * density)

        params.width = (360 * density).toInt()
        params.height = WindowManager.LayoutParams.WRAP_CONTENT
        try {
            windowManager.updateViewLayout(islandContainer, params)
        } catch (_: Exception) {}

        // 4 saniye sonra yumuşakça kompakt hapa dön
        handler.postDelayed({ collapseToPill() }, 4000)
    }

    private fun collapseToPill() {
        val density = resources.displayMetrics.density
        isExpanded = false

        titleText.text = "SI •"
        titleText.textSize = 11f
        subText.visibility = TextView.GONE
        islandContainer.background = createPillBackground("#0F172A", "#475569", 999f)

        params.width = (112 * density).toInt()
        params.height = (34 * density).toInt()
        try {
            windowManager.updateViewLayout(islandContainer, params)
        } catch (_: Exception) {}
    }

    private fun createPillBackground(fillHex: String, strokeHex: String, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(3, Color.parseColor(strokeHex))
        }
    }

    private fun registerReceivers() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(ACTION_ISLAND_NOTIF)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(islandReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(islandReceiver, filter)
        }
    }

    private fun startForegroundNotification() {
        val channelId = "said_island_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Said Island Servisi",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Said Island v1 Aktif")
            .setContentText("Kamera adası çalışıyor")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
        startForeground(1001, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.let {
            val density = resources.displayMetrics.density
            baseOffsetX = it.getIntExtra("offsetX", baseOffsetX)
            baseOffsetY = it.getIntExtra("offsetY", baseOffsetY)
            params.x = (baseOffsetX * density).toInt()
            params.y = (baseOffsetY * density).toInt()
            try {
                windowManager.updateViewLayout(islandContainer, params)
            } catch (_: Exception) {}
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        try { unregisterReceiver(islandReceiver) } catch (_: Exception) {}
        try { windowManager.removeView(islandContainer) } catch (_: Exception) {}
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_ISLAND_NOTIF = "com.said.island.ACTION_NOTIF"
    }
}
