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
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private lateinit var statusText: TextView
    private lateinit var heardText: TextView
    private var ttsReady = false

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
            text = "YOUR PERSONAL AI ASSISTANT"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFFB8D8EA.toInt())
        }

        statusText = TextView(this).apply {
            text = "READY"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(0xFF61E6C2.toInt())
            setPadding(0, 48, 0, 20)
        }

        heardText = TextView(this).apply {
            text = "Tap the microphone and say: Hello Jarvis"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(8, 20, 8, 32)
        }

        val listenButton = Button(this).apply {
            text = "🎙  SPEAK TO JARVIS"
            textSize = 16f
            setOnClickListener { startListening() }
        }

        val note = TextView(this).apply {
            text = "Starter version • Voice input and spoken replies"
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
            statusText.text = "Speech recognition is not available on this phone"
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
                        statusText.text = "LISTENING..."
                    }
                    override fun onBeginningOfSpeech() {
                        statusText.text = "I'M LISTENING"
                    }
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        statusText.text = "THINKING..."
                    }
                    override fun onError(error: Int) {
                        statusText.text = "Didn't catch that. Tap and try again."
                    }
                    override fun onResults(results: Bundle?) {
                        val words = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull().orEmpty()
                        heardText.text = words.ifBlank { "I didn't hear anything." }
                        respondTo(words)
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Jarvis")
        }
        statusText.text = "STARTING..."
        speechRecognizer?.startListening(intent)
    }

    private fun respondTo(command: String) {
        val reply = when {
            command.isBlank() -> "Please say that again."
            command.contains("hello", ignoreCase = true) ||
                command.contains("hi", ignoreCase = true) ->
                "Hello! I am Jarvis. How can I help you?"
            command.contains("your name", ignoreCase = true) ->
                "My name is Jarvis, your personal assistant."
            command.contains("time", ignoreCase = true) ->
                "The time is " + java.text.SimpleDateFormat("h:mm a", Locale.getDefault()).format(java.util.Date())
            command.contains("who are you", ignoreCase = true) ->
                "I am your Android assistant. This is the first starter version."
            else ->
                "I heard you say: $command. More AI features will be added in the next version."
        }
        statusText.text = "JARVIS REPLIED"
        heardText.text = "$command\n\n$reply"
        if (ttsReady) textToSpeech?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "jarvis-reply")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech?.setLanguage(Locale.getDefault())
            ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        super.onDestroy()
    }
}
