package com.brahma.brahmastra

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.ContactsContract
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Toast

class ListenService : Service() {

    private var recognizer: SpeechRecognizer? = null
    private var logoView: GlowView? = null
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

    private fun toast(msg: String) {
        handler.post {
            Toast.makeText(applicationContext, msg, Toast.LENGTH_LONG).show()
        }
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val list = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = list?.joinToString(" ")?.lowercase() ?: ""

                if (text.isNotBlank()) {
                    toast("Suna: " + text)
                }

                val hasName = text.contains("brah") || text.contains("bram") ||
                    text.contains("ब्रह्म") || text.contains("ब्रम्ह")
                val hasStart = text.contains("start") || text.contains("स्टार्ट")
                val hasStop = text.contains("stop") || text.contains("end") ||
                    text.contains("स्टॉप") || text.contains("एंड") ||
                    text.contains("बंद")
                val hasCall = text.contains("कॉल") || text.contains("call") ||
                    text.contains("काल") || text.contains("कोल") ||
                    text.contains("लगाओ") || text.contains("मिलाओ") ||
                    text.contains("लगा दो") || text.contains("फोन")

                if (hasCall) {
                    callByName(text)
                } else if (hasName && hasStop) {
                    hideLogo()
                } else if (hasName && hasStart) {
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
            try {
                val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                i.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                recognizer?.startListening(i)
            } catch (e: Throwable) {
            }
        }, 500)
    }

    private fun callByName(spoken: String) {
        try {
            var name = spoken
            val junk = listOf(
                "ब्रह्मास्त्र", "ब्रम्हास्त्र", "brahmastra", "bramhastra",
                "कॉल", "call", "काल", "कोल", "लगाओ", "मिलाओ", "लगा दो",
                "फोन", "करो", "karo", "को", "ko", "दो", "जी"
            )
            for (j in junk) {
                name = name.replace(j, " ", ignoreCase = true)
            }
            name = name.trim().split(" ").firstOrNull { it.isNotBlank() } ?: ""

            if (name.isBlank()) {
                toast("Naam nahi mila")
                return
            }

            var number: String? = null
            val cursor = contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                ),
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
                arrayOf("%" + name + "%"),
                null
            )
            cursor?.use {
                if (it.moveToFirst()) number = it.getString(0)
            }

            toast("Naam: " + name + "  Number: " + number)

            if (number != null) {
                val callIntent = Intent(Intent.ACTION_CALL)
                callIntent.data = Uri.parse("tel:" + number)
                callIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(callIntent)
            }
        } catch (e: Throwable) {
            toast("Call error: " + e.message)
        }
    }

    private fun showLogo() {
        if (logoView != null) return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val view = GlowView(this)
        view.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                hideLogo()
            }
            true
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.CENTER
        wm.addView(view, params)
        logoView = view
    }

    private fun hideLogo() {
        logoView?.let {
            try {
                (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it)
            } catch (e: Exception) {
            }
        }
        logoView = null
    }

    override fun onDestroy() {
        recognizer?.destroy()
        hideLogo()
        super.onDestroy()
    }
}
