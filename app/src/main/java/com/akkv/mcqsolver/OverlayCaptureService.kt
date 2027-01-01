package com.akkv.mcqsolver

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.Toast

class OverlayCaptureService : Service() {

    private var windowManager: WindowManager? = null
    private var bubbleView: Button? = null
    private var mediaProjection: MediaProjection? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(
            101,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        )

        val resultCode = intent?.getIntExtra("RESULT_CODE", Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        val data: Intent? = intent?.getParcelableExtra("DATA", Intent::class.java)

        if (resultCode == Activity.RESULT_OK && data != null) {
            val mpManager = getSystemService(MediaProjectionManager::class.java)
            mediaProjection = mpManager.getMediaProjection(resultCode, data).apply {
                registerCallback(object : MediaProjection.Callback() {
                    override fun onStop() {
                        cleanup()
                    }
                }, Handler(Looper.getMainLooper()))
            }
            showBubble()
        }
        return START_STICKY
    }

    private fun showBubble() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Allow 'Display over other apps' first", Toast.LENGTH_SHORT).show()
            return
        }
        if (bubbleView != null) return

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 32
            y = 260
        }

        val btn = Button(this).apply {
            text = "MCQ"
            setOnClickListener {
                Toast.makeText(
                    this@OverlayCaptureService,
                    "Capture hook ready — connect AI API next",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        bubbleView = btn
        windowManager?.addView(btn, params)
    }

    private fun buildNotification(): Notification {
        val channelId = "mcq_overlay_channel"
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            channelId,
            "MCQ Overlay Service",
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(channel)

        return Notification.Builder(this, channelId)
            .setContentTitle("MCQ Overlay Running")
            .setContentText("Tap floating MCQ button to capture")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()
    }

    private fun cleanup() {
        bubbleView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        bubbleView = null
        mediaProjection?.stop()
        mediaProjection = null
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }
}
