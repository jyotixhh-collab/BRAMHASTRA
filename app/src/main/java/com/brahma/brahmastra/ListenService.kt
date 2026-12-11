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
    private var miniView: GlowView? = null
    private val handler = Handler(Looper.getMainLooper())

    private val hiMap = mapOf(
        "अ" to "a", "आ" to "a", "इ" to "i", "ई" to "i", "उ" to "u", "ऊ" to "u",
        "ए" to "e", "ऐ" to "ai", "ओ" to "o", "औ" to "au",
        "क" to "k", "ख" to "kh", "ग" to "g", "घ" to "gh", "च" to "ch", "छ" to "chh",
        "ज" to "j", "झ" to "jh", "ट" to "t", "ठ" to "th", "ड" to "d", "ढ" to "dh",
        "त" to "t", "थ" to "th", "द" to "d", "ध" to "dh", "न" to "n",
        "प" to "p", "फ" to "f", "ब" to "b", "भ" to "bh", "म" to "m",
        "य" to "y", "र" to "r", "ल" to "l", "व" to "v", "श" to "sh", "ष" to "sh",
        "स" to "s", "ह" to "h",
        "ा" to "a", "ि" to "i", "ी" to "i", "ु" to "u", "ू" to "u",
        "े" to "e", "ै" to "ai", "ो" to "o", "ौ" to "au",
        "ं" to "n", "ँ" to "n", "्" to "", "़" to ""
    )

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

    private fun isActive(): Boolean {
        return logoView != null || miniView != null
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
                val hasSearch = text.contains("सर्च") || text.contains("search") ||
                    text.contains("खोजो") || text.contains("खोज") ||
                    text.contains("ढूंढो") || text.contains("ढूँढो")
                val hasOpen = text.contains("खोलो") || text.contains("खोल") ||
                    text.contains("ओपन") || text.contains("open") ||
                    text.contains("चालू")

                if (hasName && hasStop) {
                    hideAll()
                } else if (hasName && hasStart) {
                    hideMini()
                    showLogo()
                } else if (hasCall && isActive()) {
                    shrinkToCorner()
                    callByName(text)
                } else if (hasSearch && isActive()) {
                    shrinkToCorner()
                    searchWeb(text)
                } else if (hasOpen && isActive()) {
                    shrinkToCorner()
                    openApp(text)
                }
                restart()
            }

            override fun onError(error: Int) {
                restart()
            }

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

    private fun toEnglish(word: String): String {
        var e = ""
        for (ch in word) {
            e += hiMap[ch.toString()] ?: ch.toString()
        }
        return e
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
            val words = name.trim().split(" ").filter { it.isNotBlank() }
            if (words.isEmpty()) {
                toast("Naam nahi mila")
                return
            }

            val nick = mapOf(
                "माँ" to "maa", "मां" to "maa", "मम्मी" to "mummy",
                "पापा" to "papa", "भाई" to "bhai", "दीदी" to "didi"
            )
            val engWords = ArrayList<String>()
            for (w in words) {
                val hit = nick[w]
                if (hit != null) {
                    engWords.clear()
                    engWords.add(hit)
                    break
                }
                if (w == "सर") {
                    engWords.add("sir")
                } else {
                    engWords.add(toEnglish(w))
                }
            }
            val engFull = engWords.joinToString(" ")

            val names = ArrayList<String>()
            val numbers = ArrayList<String>()
            val cursor = contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                ),
                null, null, null
            )
            cursor?.use {
                while (it.moveToNext()) {
                    numbers.add(it.getString(0) ?: "")
                    names.add(it.getString(1) ?: "")
                }
            }

            var bestIndex = -1
            var bestScore = 0
            for (i in names.indices) {
                val c = names[i].lowercase().trim()
                var s = 0
                if (c == engFull || c == words.joinToString(" ")) {
                    s = 100
                } else {
                    var hit = 0
                    for (ew in engWords) {
                        if (ew.length >= 3) {
                            var k = ew
                            while (k.length >= 3) {
                                if (c.contains(k)) {
                                    hit += k.length
                                    break
                                }
                                k = k.dropLast(1)
                            }
                        }
                    }
                    s = hit
                    val extra = c.split(" ").size - engWords.size
                    if (extra > 0) s -= extra
                }
                if (s > bestScore) {
                    bestScore = s
                    bestIndex = i
                }
            }

            if (bestIndex >= 0) {
                val number = numbers[bestIndex]
                toast("Suna: " + words.joinToString(" ") + " -> " + names[bestIndex] + " " + number)
                val callIntent = Intent(Intent.ACTION_CALL)
                callIntent.data = Uri.parse("tel:" + number)
                callIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(callIntent)
            } else {
                toast("Koi contact nahi mila: " + engFull)
            }
        } catch (e: Throwable) {
            toast("Call error: " + e.message)
        }
    }

    private fun openApp(spoken: String) {
        try {
            var name = spoken
            val junk = listOf(
                "ब्रह्मास्त्र", "ब्रम्हास्त्र", "brahmastra", "bramhastra",
                "खोलो", "खोल", "ओपन", "open", "चालू", "करो", "karo",
                "को", "ko", "दो", "जी", "ऐप", "app", "एप"
            )
            for (j in junk) {
                name = name.replace(j, " ", ignoreCase = true)
            }
            val words = name.trim().split(" ").filter { it.isNotBlank() }
            if (words.isEmpty()) {
                toast("App ka naam nahi mila")
                return
            }

            val aliases = mapOf(
                "कैमरा" to "camera", "कैमरे" to "camera",
                "यूट्यूब" to "youtube", "यूटयूब" to "youtube",
                "व्हाट्सएप" to "whatsapp", "व्हाट्सऐप" to "whatsapp", "वाट्सएप" to "whatsapp",
                "व्हाट्स" to "whatsapp", "वाट्स" to "whatsapp", "वॉट्सएप" to "whatsapp",
                "इंस्टाग्राम" to "instagram", "इंस्टा" to "instagram",
                "गूगल" to "google", "क्रोम" to "chrome",
                "सेटिंग" to "settings", "सेटिंग्स" to "settings",
                "गैलरी" to "gallery", "फोटो" to "photos", "फोटोज" to "photos",
                "मैप्स" to "maps", "मैप" to "maps",
                "जीमेल" to "gmail", "टेलीग्राम" to "telegram",
                "कैलकुलेटर" to "calculator", "घड़ी" to "clock",
                "म्यूजिक" to "music", "स्पॉटिफाई" to "spotify",
                "फेसबुक" to "facebook", "ट्विटर" to "twitter",
                "फ्लिपकार्ट" to "flipkart", "फ्लिपकार्ड" to "flipkart", "फिलिपकार्ट" to "flipkart",
                "अमेज़न" to "amazon", "अमेजन" to "amazon", "अमेज़ॉन" to "amazon",
                "डायलर" to "phone", "कॉन्टैक्ट" to "contacts"
            )

            val target = words.joinToString(" ")
            var eng = ""
            for ((hi, en) in aliases) {
                if (target.contains(hi)) {
                    eng = en
                    break
                }
            }
            if (eng.isEmpty()) {
                eng = toEnglish(target.lowercase()).replace(" ", "")
            }

            val pm = packageManager
            val launchIntent = Intent(Intent.ACTION_MAIN)
            launchIntent.addCategory(Intent.CATEGORY_LAUNCHER)
            val apps = pm.queryIntentActivities(launchIntent, 0)

            var bestPackage: String? = null
            var bestLabel = ""
            var bestScore = 0
            for (info in apps) {
                val label = info.loadLabel(pm).toString().lowercase()
                val flat = label.replace(" ", "")
                var s = 0
                if (flat == eng) {
                    s = 100
                } else if (flat.contains(eng) && eng.length >= 3) {
                    s = 50 + eng.length
                } else if (eng.contains(flat) && flat.length >= 3) {
                    s = 30 + flat.length
                } else {
                    var k = eng
                    while (k.length > 3) {
                        k = k.dropLast(1)
                        if (flat.contains(k)) {
                            s = k.length
                            break
                        }
                    }
                }
                if (s > bestScore) {
                    bestScore = s
                    bestPackage = info.activityInfo.packageName
                    bestLabel = label
                }
            }

            if (bestPackage != null) {
                val open = pm.getLaunchIntentForPackage(bestPackage)
                if (open != null) {
                    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    toast("Khol raha hoon: " + bestLabel)
                    startActivity(open)
                } else {
                    toast("App khul nahi paya: " + bestLabel)
                }
            } else {
                toast("App nahi mila: " + eng)
            }
        } catch (e: Throwable) {
            toast("Open error: " + e.message)
        }
    }

    private fun searchWeb(spoken: String) {
        try {
            var q = spoken
            val junk = listOf(
                "ब्रह्मास्त्र", "ब्रम्हास्त्र", "brahmastra", "bramhastra",
                "यूट्यूब", "यूटयूब", "youtube", "गूगल", "google",
                "पर", "में", "मे", "सर्च", "search", "खोजो", "खोज", "ढूंढो", "ढूँढो",
                "करो", "karo", "दो", "जी", "on"
            )
            val isYoutube = spoken.contains("यूट्यूब") || spoken.contains("यूटयूब") ||
                spoken.contains("youtube")
            for (j in junk) {
                q = q.replace(j, " ", ignoreCase = true)
            }
            q = q.trim().split(" ").filter { it.isNotBlank() }.joinToString(" ")
            if (q.isBlank()) {
                toast("Kya khojna hai, ye nahi suna")
                return
            }
            val encoded = Uri.encode(toEnglish(q))
            val url = if (isYoutube) {
                "https://www.youtube.com/results?search_query=" + encoded
            } else {
                "https://www.google.com/search?q=" + encoded
            }
            toast("Khoj raha hoon: " + q)
            val i = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(i)
        } catch (e: Throwable) {
            toast("Search error: " + e.message)
        }
    }

    private fun showLogo() {
        if (logoView != null) return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val view = GlowView(this)
        view.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                shrinkToCorner()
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

    private fun shrinkToCorner() {
        hideLogo()
        showMini()
    }

    private fun showMini() {
        if (miniView != null) return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val view = GlowView(this)
        view.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                hideMini()
                showLogo()
            }
            true
        }
        val size = (resources.displayMetrics.density * 90).toInt()
        val params = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.END
        params.x = 20
        params.y = 120
        wm.addView(view, params)
        miniView = view
    }

    private fun hideMini() {
        miniView?.let {
            try {
                (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it)
            } catch (e: Exception) {
            }
        }
        miniView = null
    }

    private fun hideAll() {
        hideLogo()
        hideMini()
    }

    override fun onDestroy() {
        recognizer?.destroy()
        hideAll()
        super.onDestroy()
    }
}
    

    
