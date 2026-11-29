package com.brahma.brahmastra

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.WindowManager
import android.widget.ImageView


class ListenService : Service() {

    private var recognizer: SpeechRecognizer? = null
    private var logoView: ImageView? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        startListening()
    }

    private fun startAsForeground() {
        val channelId = "brahmastra_listen"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId, "Brahmastra", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("BRAMHASTRA")
            .setContentText("Sun raha hoon...")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        startForeground(1, notification)
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val list = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = list?.joinToString(" ")?.lowercase() ?: ""
                android.widget.Toast.makeText(this@ListenService, text, android.widget.Toast.LENGTH_SHORT).show()
val hasStart = text.contains("start") || text.contains("स्टार्ट")
val hasName = text.contains("brah") || text.contains("bram") ||
    text.contains("ब्रह्म") || text.contains("ब्रम्ह")
if (hasStart && hasName) {
    showLogo()
}
                restart()
            }
            override fun onError(error: Int) { restart() }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        restart()
    }

    private fun restart() {
        handler.postDelayed({
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            i.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            recognizer?.startListening(i)
        }, 500)
    }

    private fun showLogo() {
        if (logoView != null) return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val view = GlowView(this)
        
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.CENTER
        wm.addView(view, params)
        logoView = view
    }

    override fun onDestroy() {
        recognizer?.destroy()
        logoView?.let {
            (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it)
        }
        super.onDestroy()
    }
}
