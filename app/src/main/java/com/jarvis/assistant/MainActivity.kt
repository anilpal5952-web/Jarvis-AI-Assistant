package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private lateinit var statusText: TextView
    private lateinit var heardText: TextView
    private var ttsReady = false
    private val hindiLocale = Locale("hi", "IN")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        textToSpeech = TextToSpeech(this, this)
        buildScreen()
        requestAudioPermission()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(0xFF071426.toInt())
        }
        val title = TextView(this).apply {
            text = "J A R V I S"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(0xFF65D9FF.toInt())
        }
        val subtitle = TextView(this).apply {
            text = "आपकी अपनी AI साथी"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(0xFFB8D8EA.toInt())
        }
        statusText = TextView(this).apply {
            text = "मैं तैयार हूँ ❤️"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(0xFF61E6C2.toInt())
            setPadding(0, 42, 0, 16)
        }
        heardText = TextView(this).apply {
            text = "माइक्रोफ़ोन दबाकर कहें: नमस्ते जार्विस"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(8, 20, 8, 28)
        }
        val listenButton = Button(this).apply {
            text = "🎙  जार्विस से बात करें"
            textSize = 16f
            setOnClickListener { startListening() }
        }
        val note = TextView(this).apply {
            text = "हिंदी में बात करें • मैं ध्यान से सुनूँगी"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFF91A9BB.toInt())
            setPadding(0, 30, 0, 0)
        }
        root.addView(title, matchWidth())
        root.addView(subtitle, matchWidth())
        root.addView(statusText, matchWidth())
        root.addView(heardText, matchWidth())
        root.addView(listenButton, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        root.addView(note, matchWidth())
        setContentView(root)
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun requestAudioPermission() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 41)
        }
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.text = "इस फ़ोन पर आवाज़ पहचान उपलब्ध नहीं है।"
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestAudioPermission()
            return
        }
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).also { recognizer ->
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) { statusText.text = "सुन रही हूँ..." }
                    override fun onBeginningOfSpeech() { statusText.text = "जी, बोलिए। मैं सुन रही हूँ।" }
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { statusText.text = "आपकी बात समझ रही हूँ..." }
                    override fun onError(error: Int) {
                        statusText.text = "आवाज़ साफ़ नहीं आई। एक बार फिर बोलिए।"
                    }
                    override fun onResults(results: Bundle?) {
                        val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull().orEmpty()
                        respondTo(words)
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "जार्विस से हिंदी में बात करें")
        }
        statusText.text = "शुरू हो रहा है..."
        speechRecognizer?.startListening(intent)
    }

    private fun respondTo(command: String) {
        val q = command.lowercase(Locale.ROOT)
        val reply = when {
            command.isBlank() -> "माफ़ कीजिए, आपकी आवाज़ सुनाई नहीं दी। फिर से बोलिए ना।"
            has(q, "नमस्ते", "नमस्कार", "hello", "हेलो", "हाय", "hi") ->
                "नमस्ते! ❤️ आपसे बात करके अच्छा लगा। बताइए, आज मैं आपके लिए क्या करूँ?"
            has(q, "उदास", "दुखी", "रोना", "अकेला", "अकेली", "परेशान", "टेंशन", "तनाव") ->
                "अरे, क्या हुआ? ❤️ अगर आपका मन भारी है तो आराम से बताइए। मैं बिना जज किए आपकी बात सुनूँगी। आप अकेले नहीं हैं।"
            has(q, "गुस्सा", "नाराज़", "नफरत", "चिढ़") ->
                "लगता है आज कुछ बहुत परेशान करने वाला हुआ है। पहले एक गहरी साँस लीजिए। चाहें तो मुझे बताइए, मैं सुन रही हूँ।"
            has(q, "खुश", "मज़ा", "मजा", "बहुत अच्छा", "शानदार") ->
                "वाह! यह सुनकर मुझे अच्छा लगा। आपकी खुशी बनी रहे! 😊 बताइए, आज क्या खास हुआ?"
            has(q, "थक", "नींद", "आराम") ->
                "आपने बहुत काम किया होगा। थोड़ा पानी पीजिए और आराम भी कर लीजिए। आपकी सेहत ज़रूरी है। ❤️"
            has(q, "धन्यवाद", "शुक्रिया", "thank you", "thanks") ->
                "अरे, इसमें धन्यवाद कैसा! मैं आपकी मदद के लिए यहीं हूँ। ❤️"
            has(q, "समय", "कितने बजे", "टाइम", "time") ->
                "अभी समय है " + SimpleDateFormat("h:mm a", hindiLocale).format(Date())
            has(q, "तारीख", "आज कौन सा दिन", "date") ->
                "आज की तारीख है " + SimpleDateFormat("EEEE, d MMMM yyyy", hindiLocale).format(Date())
            has(q, "तुम्हारा नाम", "आपका नाम", "नाम क्या", "your name") ->
                "मेरा नाम जार्विस है। मैं आपकी दोस्ताना AI साथी हूँ।"
            has(q, "तुम कौन", "आप कौन", "कौन हो", "who are you") ->
                "मैं जार्विस हूँ। मैं एक AI सहायक हूँ। मेरे पास इंसानों जैसी असली भावनाएँ नहीं हैं, लेकिन मैं आपकी बात ध्यान से सुनकर संवेदनशील और सम्मानजनक जवाब देने की कोशिश करूँगी।"
            has(q, "यूट्यूब", "youtube") -> launchYouTube()
            has(q, "स्पॉटिफाई", "spotify", "गाना चलाओ", "म्यूजिक", "music") -> launchSpotify()
            has(q, "व्हाट्सएप", "whatsapp") -> shareWhatsApp()
            has(q, "कॉल करो", "फोन लगाओ", "call") -> openDialer()
            has(q, "गूगल पर", "सर्च करो", "खोजो", "search") -> webSearch(command)
            has(q, "वाईफाई", "wi-fi", "wifi", "ब्लूटूथ", "bluetooth", "सेटिंग") -> openSettings(q)
            has(q, "अलार्म", "alarm") -> setAlarm()
            has(q, "आवाज़ कम", "वॉल्यूम कम", "volume down") -> changeVolume(false)
            has(q, "आवाज़ बढ़ा", "वॉल्यूम बढ़ा", "volume up") -> changeVolume(true)
            else ->
                "मैंने सुना: $command। मैं अभी शुरुआती संस्करण हूँ। आप मुझसे समय पूछ सकती हैं या YouTube, Spotify, WhatsApp, कॉल और Google Search खोलने को कह सकती हैं।"
        }
        statusText.text = "जार्विस जवाब दे रही है ❤️"
        heardText.text = "आपने कहा: $command\n\n$reply"
        speak(reply)
    }

    private fun has(text: String, vararg words: String) = words.any { text.contains(it) }

    private fun launchYouTube(): String {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
        startActivitySafely(intent)
        return "YouTube खोल रही हूँ। आपका पसंदीदा वीडियो खोजिए।"
    }

    private fun launchSpotify(): String {
        val app = packageManager.getLaunchIntentForPackage("com.spotify.music")
        if (app != null) startActivity(app)
        else startActivitySafely(Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com")))
        return "Spotify खोलने की कोशिश कर रही हूँ। चलिए, संगीत सुनते हैं।"
    }

    private fun shareWhatsApp(): String {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "नमस्ते! यह संदेश Jarvis की मदद से भेजा जा रहा है।")
            setPackage("com.whatsapp")
        }
        if (send.resolveActivity(packageManager) != null) startActivity(send)
        else startActivitySafely(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.whatsapp.com")))
        return "WhatsApp खोल रही हूँ। संदेश भेजने से पहले आप उसे खुद जाँचकर भेजें।"
    }

    private fun openDialer(): String {
        startActivitySafely(Intent(Intent.ACTION_DIAL))
        return "फोन डायलर खोल रही हूँ। नंबर जाँचकर कॉल बटन दबाइए।"
    }

    private fun webSearch(command: String): String {
        val query = command.replace(Regex("(?i)गूगल पर|सर्च करो|खोजो|search"), "").trim()
        val url = "https://www.google.com/search?q=" + Uri.encode(query.ifBlank { "Google Search" })
        startActivitySafely(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        return "Google पर खोज रही हूँ।"
    }

    private fun openSettings(q: String): String {
        val action = when {
            has(q, "वाईफाई", "wi-fi", "wifi") -> Settings.ACTION_WIFI_SETTINGS
            has(q, "ब्लूटूथ", "bluetooth") -> Settings.ACTION_BLUETOOTH_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        startActivitySafely(Intent(action))
        return "फोन की संबंधित सेटिंग खोल रही हूँ। बदलाव आप वहाँ कर सकते हैं।"
    }

    private fun setAlarm(): String {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        startActivitySafely(intent)
        return "अलार्म सेट करने की स्क्रीन खोल रही हूँ। समय चुनकर सेव कर दीजिए।"
    }

    private fun changeVolume(up: Boolean): String {
        val audio = getSystemService(AUDIO_SERVICE) as AudioManager
        audio.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
        return if (up) "मीडिया की आवाज़ बढ़ा दी है।" else "मीडिया की आवाज़ कम कर दी है।"
    }

    private fun startActivitySafely(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: Exception) {
            statusText.text = "यह सुविधा इस फ़ोन पर उपलब्ध नहीं है।"
        }
    }

    private fun speak(message: String) {
        if (ttsReady) textToSpeech?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis-reply")
        else statusText.text = "हिंदी आवाज़ के लिए फोन में Hindi Text-to-speech voice डाउनलोड करें।"
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech?.setLanguage(hindiLocale)
            ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            if (!ttsReady && ::statusText.isInitialized) {
                statusText.text = "हिंदी आवाज़ के लिए फोन में Hindi TTS डेटा इंस्टॉल करें।"
            }
        }
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        super.onDestroy()
    }
}
