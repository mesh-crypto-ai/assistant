package com.example.assistant

import android.app.Activity
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply {
            text = "Tap the mic and speak"
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 64)
        }
        val mic = Button(this).apply {
            text = "🎤 Speak"
            textSize = 24f
            setOnClickListener { listen() }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(status)
            addView(mic)
        })
    }

    private fun listen() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
        try {
            startActivityForResult(intent, 1)
        } catch (e: Exception) {
            status.text = "Voice input not found. Install the Google app."
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 1 || resultCode != RESULT_OK) return
        val said = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()?.lowercase() ?: return
        status.text = "$said\n\n${run(said)}"
    }

    private fun run(cmd: String): String {
        val words = cmd.split(" ")
        return when {
            "torch" in cmd || "flashlight" in cmd -> torch("off" !in words)
            "volume" in cmd -> volume(listOf("down", "decrease", "kam", "low").none { it in words })
            cmd.startsWith("open ") -> openApp(cmd.removePrefix("open ").trim())
            else -> "Sorry, I don't know that command yet"
        }
    }

    private fun torch(on: Boolean): String {
        return try {
            val cam = getSystemService(CameraManager::class.java)
            val id = cam.cameraIdList.first {
                cam.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            cam.setTorchMode(id, on)
            if (on) "Torch on" else "Torch off"
        } catch (e: Exception) {
            "Could not use the torch"
        }
    }

    private fun volume(up: Boolean): String {
        val audio = getSystemService(AudioManager::class.java)
        val direction = if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        repeat(2) {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
        }
        return if (up) "Volume up" else "Volume down"
    }

    private fun openApp(name: String): String {
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(main, 0)
        fun label(i: Int) = apps[i].loadLabel(packageManager).toString().lowercase()
        val index = apps.indices.firstOrNull { label(it) == name }
            ?: apps.indices.firstOrNull { name in label(it) }
            ?: return "App not found: $name"
        val launch = packageManager.getLaunchIntentForPackage(apps[index].activityInfo.packageName)
            ?: return "Cannot open $name"
        startActivity(launch)
        return "Opening $name"
    }
}
