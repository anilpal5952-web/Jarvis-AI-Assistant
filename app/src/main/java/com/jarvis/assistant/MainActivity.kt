package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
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
            text = "आपका अपना AI असिस्टेंट"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(0xFFB8D8EA.toInt())
        }

        statusText = TextView(this).apply {
            text = "तैयार हूँ"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(0xFF61E6C2.toInt())
            setPadding(0, 48, 0, 20)
        }

        heardText = TextView(this).apply {
            text = "माइक्रोफ़ोन दबाएँ और कहें: नमस्ते जार्विस"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(8, 20, 8, 32)
        }

        val listenButton = Button(this).apply {
            text = "🎙  जार्विस से बात करें"
            textSize = 16f
            setOnClickListener { startListening() }
        }

        val note = TextView(this).apply {
            text = "हिंदी वॉइस इनपुट और बोलकर जवाब"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFF91A9BB.toInt())
            setPadding(0, 36, 0, 0)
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
            statusText.text = "इस फ़ोन पर आवाज़ पहचान उपलब्ध नहीं है"
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestAudioPermission()
            return
        }

        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).also { recognizer ->
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        statusText.text = "सुन रहा हूँ..."
                    }
                    override fun onBeginningOfSpeech() {
                        statusText.text = "बोलिए, मैं सुन रहा हूँ"
                    }
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        statusText.text = "समझ रहा हूँ..."
                    }
                    override fun onError(error: Int) {
                        statusText.text = "आवाज़ समझ नहीं आई। फिर से कोशिश करें।"
                    }
                    override fun onResults(results: Bundle?) {
                        val words = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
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
        val normalized = command.lowercase(Locale.ROOT)
        val reply = when {
            command.isBlank() -> "कृपया एक बार फिर बोलिए।"
            listOf("नमस्ते", "नमस्कार", "hello", "हेलो", "हाय", "hi").any { normalized.contains(it) } ->
                "नमस्ते! मैं जार्विस हूँ। बताइए, मैं आपकी क्या मदद करूँ?"
            listOf("तुम्हारा नाम", "आपका नाम", "नाम क्या").any { normalized.contains(it) } ||
                normalized.contains("your name") ->
                "मेरा नाम जार्विस है। मैं आपका निजी सहायक हूँ।"
            listOf("समय", "कितने बजे", "टाइम").any { normalized.contains(it) } ||
                normalized.contains("time") ->
                "अभी समय है " + SimpleDateFormat("h:mm a", hindiLocale).format(Date())
            listOf("तुम कौन", "आप कौन", "कौन हो").any { normalized.contains(it) } ||
                normalized.contains("who are you") ->
                "मैं जार्विस हूँ, आपका एंड्रॉयड सहायक।"
            else ->
                "मैंने सुना: $command। अभी मैं शुरुआती संस्करण हूँ। जल्द ही और सुविधाएँ जोड़ेंगे।"
        }
        statusText.text = "जार्विस ने जवाब दिया"
        heardText.text = "आपने कहा: $command\n\n$reply"
        if (ttsReady) {
            textToSpeech?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "jarvis-reply")
        } else {
            statusText.text = "हिंदी आवाज़ उपलब्ध नहीं है। फ़ोन की Text-to-speech सेटिंग में हिंदी आवाज़ डाउनलोड करें।"
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech?.setLanguage(hindiLocale)
            ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            if (!ttsReady && ::statusText.isInitialized) {
                statusText.text = "हिंदी आवाज़ के लिए फ़ोन में हिंदी TTS डेटा इंस्टॉल करें"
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
