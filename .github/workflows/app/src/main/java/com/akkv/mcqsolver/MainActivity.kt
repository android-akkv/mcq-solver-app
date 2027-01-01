package com.akkv.mcqsolver

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView

    private val projectionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                val serviceIntent = Intent(this, OverlayCaptureService::class.java).apply {
                    putExtra("RESULT_CODE", result.resultCode)
                    putExtra("DATA", result.data)
                }
                startForegroundService(serviceIntent)
                statusText.text = "Overlay started. Grant overlay permission if prompted."
            } else {
                statusText.text = "Screen capture permission cancelled."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        statusText = TextView(this).apply {
            text = "MCQ Overlay Starter Ready"
            textSize = 18f
        }

        val overlayBtn = Button(this).apply {
            text = "1. Allow Overlay Permission"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    statusText.text = "Overlay already allowed."
                }
            }
        }

        val startBtn = Button(this).apply {
            text = "2. Start Screen Capture Overlay"
            setOnClickListener {
                val mpManager = getSystemService(MediaProjectionManager::class.java)
                projectionLauncher.launch(mpManager.createScreenCaptureIntent())
            }
        }

        layout.addView(statusText)
        layout.addView(overlayBtn)
        layout.addView(startBtn)
        setContentView(layout)
    }
}
