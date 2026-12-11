package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.app.AlertDialog
import android.os.Handler
import android.os.Looper
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import android.widget.EditText
import android.text.InputType
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
    private var torchOn = false
    private var voiceLoopEnabled = true
    private val uiHandler = Handler(Looper.getMainLooper())
    private var startupTone: ToneGenerator? = null
    private var personality = "प्यारी और दोस्ताना"
    private var welcomeSpoken = false
    private val hindiLocale = Locale("hi", "IN")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        textToSpeech = TextToSpeech(this, this)
        showStartupIntro()
        playStartupSound()
        uiHandler.postDelayed({
            buildScreen()
            requestAudioPermission()
            uiHandler.postDelayed({ speakWelcomeIfReady() }, 650L)
        }, 4200L)
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(12), dp(18), dp(18))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF03070D.toInt(), 0xFF071522.toInt(), 0xFF02060C.toInt()))
        }
        val bar = TextView(this).apply {
            text = "✦   J A R V I S                                      ● LIVE"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(0xFFB8EDFF.toInt())
            background = GradientDrawable().apply {
                cornerRadius = dp(32).toFloat()
                setColor(0xCC090E15.toInt())
                setStroke(dp(1), 0x5546DFFF)
            }
            setPadding(dp(12), dp(15), dp(12), dp(15))
        }
        root.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)))
        val avatar = AnimatedGirlView(this)
        root.addView(avatar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f))
        val title = TextView(this).apply {
            text = "J A R V I S"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(0xFFEAF8FF.toInt())
            letterSpacing = 0.22f
        }
        root.addView(title, matchWidth())
        val subtitle = TextView(this).apply {
            text = "आपकी AI साथी"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(0xFF8FAFBE.toInt())
            setPadding(0, dp(3), 0, dp(12))
        }
        root.addView(subtitle, matchWidth())
        statusText = TextView(this).apply {
            text = "●  सुनने के लिए तैयार"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(0xFF7CEBCB.toInt())
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(25).toFloat()
                setColor(0x2228D6C0)
                setStroke(dp(1), 0x5548DCC8)
            }
        }
        root.addView(statusText, matchWidth())
        heardText = TextView(this).apply {
            text = "माइक दबाकर बोलिए"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(0xFFD4E1EA.toInt())
            setPadding(dp(8), dp(15), dp(8), dp(15))
        }
        root.addView(heardText, matchWidth())
        val mic = Button(this).apply {
            text = "🎙  TAP TO TALK"
            textSize = 15f
            setTextColor(0xFF07131C.toInt())
            background = GradientDrawable().apply {
                cornerRadius = dp(30).toFloat()
                setColor(0xFFEAFBFF.toInt())
            }
            setOnClickListener { onTalkButtonPressed() }
        }
        root.addView(mic, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)))
        val features = Button(this).apply {
            text = "✦  सभी फीचर्स"
            textSize = 14f
            isAllCaps = false
            setTextColor(0xFFEAFBFF.toInt())
            background = GradientDrawable().apply {
                cornerRadius = dp(28).toFloat()
                setColor(0xFF102A3B.toInt())
                setStroke(dp(1), 0xFF347D9C.toInt())
            }
            setOnClickListener { openFeatureMenu() }
        }
        root.addView(features, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)))
        val footer = TextView(this).apply {
            text = "VOICE CONTROL ACTIVE  •  HINDI / ENGLISH"
            textSize = 10f
            gravity = Gravity.CENTER
            setTextColor(0xFF607B8C.toInt())
            setPadding(0, dp(12), 0, 0)
        }
        root.addView(footer, matchWidth())
        setContentView(root)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun dp(value: Float): Float = value * resources.displayMetrics.density

    private fun playStartupSound() {
        try {
            startupTone = ToneGenerator(AudioManager.STREAM_MUSIC, 65)
            val tone = startupTone ?: return
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 110)
            uiHandler.postDelayed({ tone.startTone(ToneGenerator.TONE_PROP_BEEP, 150) }, 210)
            uiHandler.postDelayed({ tone.release(); startupTone = null }, 520)
        } catch (_: Exception) { }
    }

    private fun speakWelcomeIfReady() {
        if (welcomeSpoken || !ttsReady || !::statusText.isInitialized) return
        welcomeSpoken = true
        speak("नमस्ते! ❤️ मैं जार्विस हूँ। बताइए, आज मैं आपकी क्या मदद करूँ?")
    }

    private fun openFeatureMenu() {
        val labels = arrayOf(
            "📞 कॉल करें", "💬 SMS मैसेज", "🤳 फ्रंट कैमरा / सेल्फी",
            "📷 कैमरा", "🟢 WhatsApp", "✉️ ईमेल", "🗺 मैप और रास्ता",
            "🔦 टॉर्च", "▶ YouTube", "♫ Spotify", "🔎 Google Search",
            "⚙ फोन सेटिंग", "⏰ अलार्म", "🔋 बैटरी", "🧠 मेरी यादें",
            "💗 मेरा स्वभाव", "🌍 World Monitor", "🤖 Agent Team"
        )
        AlertDialog.Builder(this)
            .setTitle("JARVIS फीचर्स")
            .setItems(labels) { _, which ->
                when (which) {
                    0 -> requestNumberAndDial()
                    1 -> requestMessageDetails()
                    2 -> openFrontCamera()
                    3 -> openCamera()
                    4 -> openWhatsApp()
                    5 -> composeEmail()
                    6 -> openMaps("")
                    7 -> speak(toggleFlashlight())
                    8 -> speak(launchYouTube())
                    9 -> speak(launchSpotify())
                    10 -> webSearch("")
                    11 -> openSettings("")
                    12 -> speak(setAlarm())
                    13 -> speak(batteryStatus())
                    14 -> editMemory()
                    15 -> choosePersonality()
                    16 -> openWorldMonitor()
                    17 -> showAgentTeam()
                }
            }
            .setNegativeButton("बंद करें", null)
            .show()
    }

    private fun editMemory() {
        val prefs = getSharedPreferences("jarvis_memory", MODE_PRIVATE)
        val input = EditText(this).apply {
            hint = "जैसे: मेरा नाम ... है"
            setText(prefs.getString("user_memory", ""))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        AlertDialog.Builder(this).setTitle("JARVIS Memory ❤️")
            .setMessage("अपना नाम या कोई छोटी पसंद लिखें। यह जानकारी इसी फोन में सेव होगी।")
            .setView(input)
            .setPositiveButton("सेव करें") { _, _ ->
                prefs.edit().putString("user_memory", input.text.toString()).apply()
                val value = input.text.toString().trim()
                heardText.text = if (value.isBlank()) "यादें खाली हैं।" else "मैंने यह याद रखा: $value"
                speak(if (value.isBlank()) "ठीक है, यादें साफ़ हैं।" else "ठीक है, मैंने इसे आपके फोन में सेव कर लिया है।")
            }.setNegativeButton("रद्द", null).show()
    }

    private fun choosePersonality() {
        val choices = arrayOf("प्यारी और दोस्ताना", "शांत और समझदार", "प्रोफेशनल और सीधी")
        AlertDialog.Builder(this).setTitle("JARVIS Soul / स्वभाव")
            .setSingleChoiceItems(choices, choices.indexOf(personality).coerceAtLeast(0)) { dialog, which ->
                personality = choices[which]
                getSharedPreferences("jarvis_memory", MODE_PRIVATE).edit().putString("personality", personality).apply()
                statusText.text = "मेरा नया स्वभाव: $personality ❤️"
                dialog.dismiss()
            }.setNegativeButton("बंद करें", null).show()
    }

    private fun openWorldMonitor() {
        startActivitySafely(Intent(Intent.ACTION_VIEW, Uri.parse("https://news.google.com/")))
        heardText.text = "World Monitor: ताज़ा खबरों के लिए Google News खोल दिया है।"
    }

    private fun showAgentTeam() {
        AlertDialog.Builder(this).setTitle("JARVIS AI Agent Team")
            .setMessage("🤖 ALICE — Personal helper\\n🧠 BOB — Research & ideas\\n🛠 CAROL — Phone actions\\n🌍 DAVE — News & world updates\\n\\nयह अभी एजेंट टीम का परिचय है; अलग-अलग autonomous AI agents अभी जुड़े नहीं हैं।")
            .setPositiveButton("ठीक है", null).show()
    }


    // Full-screen animated welcome inspired by the ethereal blue character reference.
    private fun showStartupIntro() {
        setContentView(StartupIntroView(this))
    }

    private inner class StartupIntroView(context: Context) : View(context) {
        private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF5FBFF.toInt()
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        }
        private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9FB7C8.toInt()
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val now = System.currentTimeMillis()
            val phase = now / 850.0
            val breath = kotlin.math.sin(phase).toFloat()
            val cx = w * 0.5f
            val cy = h * 0.36f + breath * dp(5)
            canvas.drawColor(0xFF050A12.toInt())

            // Subtle atmospheric particles.
            for (i in 0..44) {
                val x = ((i * 83 + (now / 38) % maxOf(1, w.toInt())) % maxOf(1, w.toInt())).toFloat()
                val y = ((i * 137) % maxOf(1, h.toInt())).toFloat()
                glow.color = if (i % 4 == 0) 0x8866DFFF.toInt() else 0x4465AFCB
                canvas.drawCircle(x, y, if (i % 4 == 0) dp(1.7f) else dp(1f), glow)
            }

            // Soft luminous aura behind the character.
            glow.shader = android.graphics.RadialGradient(
                cx, cy, dp(178).toFloat(),
                intArrayOf(0x6654DFFF, 0x2250BDEB, 0x00050A12),
                null, android.graphics.Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, dp(178).toFloat(), glow)
            glow.shader = null

            // Flowing hair / mist ribbons.
            line.color = 0xAA63DFFF.toInt()
            line.strokeWidth = dp(5).toFloat()
            line.setShadowLayer(dp(18).toFloat(), 0f, 0f, 0xFF36CFFF.toInt())
            for (i in 0..5) {
                val offset = dp(i * 9 - 22).toFloat()
                val strand = Path().apply {
                    moveTo(cx - dp(18), cy - dp(70) + offset)
                    cubicTo(cx - dp(112), cy - dp(132) + offset, cx - dp(126), cy + dp(6) + offset, cx - dp(72), cy + dp(48) + offset)
                    cubicTo(cx - dp(116), cy + dp(7) + offset, cx - dp(86), cy - dp(91) + offset, cx - dp(16), cy - dp(105) + offset)
                }
                canvas.drawPath(strand, line)
            }

            // Ethereal feminine head and shoulders silhouette.
            fill.color = 0xAA72DDF3.toInt()
            fill.setShadowLayer(dp(28).toFloat(), 0f, 0f, 0xFF38CFFF.toInt())
            val head = RectF(cx - dp(39), cy - dp(91), cx + dp(39), cy + dp(1))
            canvas.drawOval(head, fill)
            val shoulders = Path().apply {
                moveTo(cx - dp(12), cy - dp(4))
                cubicTo(cx - dp(47), cy + dp(2), cx - dp(112), cy + dp(42), cx - dp(142), cy + dp(103))
                cubicTo(cx - dp(83), cy + dp(139), cx + dp(83), cy + dp(139), cx + dp(142), cy + dp(103))
                cubicTo(cx + dp(112), cy + dp(42), cx + dp(47), cy + dp(2), cx + dp(12), cy - dp(4))
                close()
            }
            canvas.drawPath(shoulders, fill)
            fill.clearShadowLayer()

            // A brighter flowing contour makes the character feel alive.
            line.color = 0x887CEBFF.toInt()
            line.strokeWidth = dp(3).toFloat()
            line.setShadowLayer(dp(15).toFloat(), 0f, 0f, 0xFF48DFFF.toInt())
            val contour = Path().apply {
                moveTo(cx - dp(126), cy + dp(89))
                cubicTo(cx - dp(54), cy + dp(43), cx - dp(18), cy + dp(45), cx + dp(9), cy + dp(68))
                cubicTo(cx + dp(48), cy + dp(99), cx + dp(87), cy + dp(111), cx + dp(132), cy + dp(83))
            }
            canvas.drawPath(contour, line)
            line.clearShadowLayer()

            titlePaint.textSize = dp(29).toFloat()
            canvas.drawText("नमस्ते, मैं जार्विस हूँ", cx, h * 0.715f, titlePaint)
            titlePaint.color = 0xFF79E7F6.toInt()
            canvas.drawText("आपकी अपनी AI साथी", cx, h * 0.715f + dp(43), titlePaint)
            subPaint.textSize = dp(16).toFloat()
            canvas.drawText("It talks. It remembers you.", cx, h * 0.715f + dp(132), subPaint)
            canvas.drawText("आपकी अपनी AI सहेली", cx, h * 0.715f + dp(164), subPaint)
            postInvalidateDelayed(40L)
        }
    }

    private inner class AnimatedGirlView(context: Context) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat(); val h = height.toFloat()
            val t = System.currentTimeMillis()
            val bob = kotlin.math.sin(t / 420.0).toFloat() * dp(4)
            val cx = w / 2f; val cy = h * 0.46f + bob
            p.style = Paint.Style.STROKE; p.strokeWidth = dp(2).toFloat(); p.color = 0x6648DFFF
            canvas.drawCircle(cx, cy, dp(78).toFloat(), p)
            p.strokeWidth = dp(1).toFloat(); canvas.drawCircle(cx, cy, dp(91).toFloat(), p)
            p.style = Paint.Style.FILL
            for (i in 0..11) {
                val a = t / 900.0 + i * Math.PI / 6
                val x = cx + kotlin.math.cos(a).toFloat() * dp(91)
                val y = cy + kotlin.math.sin(a).toFloat() * dp(91)
                p.color = if (i % 3 == 0) 0xFFFFB6E1.toInt() else 0xFF55BCEB.toInt()
                canvas.drawCircle(x, y, dp(if (i % 3 == 0) 3 else 2).toFloat(), p)
            }
            // Cartoon girl with long hair, a pink bow and a dress.
            p.color = 0xFFB94F91.toInt()
            canvas.drawRoundRect(RectF(cx-dp(43), cy+dp(43), cx+dp(43), cy+dp(105)), dp(20).toFloat(), dp(20).toFloat(), p)
            p.color = 0xFFFF83C6.toInt()
            canvas.drawRoundRect(RectF(cx-dp(25), cy+dp(50), cx+dp(25), cy+dp(101)), dp(13).toFloat(), dp(13).toFloat(), p)
            p.color = 0xFFFFD7BD.toInt()
            canvas.drawRoundRect(RectF(cx-dp(10), cy+dp(28), cx+dp(10), cy+dp(55)), dp(8).toFloat(), dp(8).toFloat(), p)
            // Long hair behind the face
            p.color = 0xFF542C48.toInt()
            canvas.drawRoundRect(RectF(cx-dp(46), cy-dp(45), cx+dp(46), cy+dp(74)), dp(35).toFloat(), dp(35).toFloat(), p)
            p.color = 0xFFFFD7BD.toInt()
            canvas.drawOval(RectF(cx-dp(36), cy-dp(43), cx+dp(36), cy+dp(44)), p)
            // Fringe
            p.color = 0xFF542C48.toInt()
            val fringe = Path().apply { moveTo(cx-dp(36), cy-dp(12)); quadTo(cx-dp(28), cy-dp(57), cx, cy-dp(43)); quadTo(cx+dp(29), cy-dp(57), cx+dp(37), cy-dp(12)); quadTo(cx+dp(8), cy-dp(29), cx-dp(4), cy-dp(19)); quadTo(cx-dp(20), cy-dp(4), cx-dp(36), cy-dp(12)); close() }
            canvas.drawPath(fringe, p)
            // Bow
            p.color = 0xFFFF70B7.toInt()
            val bowL = Path().apply { moveTo(cx+dp(18), cy-dp(39)); lineTo(cx+dp(42), cy-dp(53)); lineTo(cx+dp(40), cy-dp(27)); close() }
            val bowR = Path().apply { moveTo(cx+dp(21), cy-dp(39)); lineTo(cx+dp(4), cy-dp(57)); lineTo(cx+dp(5), cy-dp(29)); close() }
            canvas.drawPath(bowL, p); canvas.drawPath(bowR, p)
            canvas.drawCircle(cx+dp(21), cy-dp(40), dp(4).toFloat(), p)
            // Eyes blink
            p.color = 0xFF39263A.toInt()
            val blink = (t % 3600) in 1750..1880
            if (blink) {
                p.style = Paint.Style.STROKE; p.strokeWidth = dp(2).toFloat()
                canvas.drawLine(cx-dp(19).toFloat(), cy+dp(2), cx-dp(9).toFloat(), cy+dp(2), p)
                canvas.drawLine(cx+dp(9).toFloat(), cy+dp(2), cx+dp(19).toFloat(), cy+dp(2), p)
                p.style = Paint.Style.FILL
            } else {
                canvas.drawCircle(cx-dp(14), cy+dp(2), dp(3).toFloat(), p)
                canvas.drawCircle(cx+dp(14), cy+dp(2), dp(3).toFloat(), p)
            }
            p.color = 0xFFE77D91.toInt(); p.style = Paint.Style.STROKE; p.strokeWidth = dp(2).toFloat()
            val smile = Path().apply { moveTo(cx-dp(9), cy+dp(17)); quadTo(cx, cy+dp(26), cx+dp(9), cy+dp(17)) }
            canvas.drawPath(smile, p); p.style = Paint.Style.FILL
            p.color = 0xFFFFB6E1.toInt(); p.textSize = dp(11).toFloat(); p.textAlign = Paint.Align.CENTER
            canvas.drawText("JARVIS", cx, h-dp(4).toFloat(), p)
            postInvalidateDelayed(45)
        }
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun requestAudioPermission() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 41)
        } else {
            uiHandler.postDelayed({ startListening() }, 500L)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 41 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            statusText.text = "●  अनुमति मिल गई — बोलिए..."
            uiHandler.postDelayed({ startListening() }, 700L)
        } else if (::statusText.isInitialized) {
            statusText.text = "माइक्रोफ़ोन अनुमति दें, तभी मैं आपकी आवाज़ सुन पाऊँगी।"
        }
    }

    private fun onTalkButtonPressed() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            statusText.text = "माइक्रोफ़ोन अनुमति माँगी जा रही है..."
            requestAudioPermission()
            return
        }
        statusText.text = "●  माइक्रोफ़ोन शुरू हो रहा है..."
        heardText.text = "जी, बोलिए — मैं सुन रही हूँ।"
        try { speechRecognizer?.cancel() } catch (_: Exception) { }
        uiHandler.postDelayed({ startListening() }, 350L)
    }

    private fun startListening() {
        if (!voiceLoopEnabled || isFinishing) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.text = "इस फोन में Speech Recognition उपलब्ध नहीं है।"
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestAudioPermission()
            return
        }
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).also { recognizer ->
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) { statusText.text = "●  सुन रही हूँ... अब बोलिए" }
                    override fun onBeginningOfSpeech() { statusText.text = "●  जी, आपकी बात सुन रही हूँ" }
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { statusText.text = "समझ रही हूँ..." }
                    override fun onError(error: Int) {
                        statusText.text = "आवाज़ का इंतज़ार है... बोलकर देखिए"
                        if (voiceLoopEnabled && error != SpeechRecognizer.ERROR_CLIENT) {
                            uiHandler.postDelayed({ startListening() }, 1800L)
                        }
                    }
                    override fun onResults(results: Bundle?) {
                        val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
                        val scores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                        val confidence = scores?.firstOrNull() ?: -1f
                        if (words.isBlank() || words.length < 2 || (confidence >= 0f && confidence < 0.50f)) {
                            statusText.text = "आवाज़ साफ़ नहीं आई — फिर से बोलिए"
                            if (voiceLoopEnabled) uiHandler.postDelayed({ startListening() }, 1200L)
                            return
                        }
                        // Do not restart the microphone here. speak() restarts it only after
                        // the reply has completely finished, preventing JARVIS from hearing itself.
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
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "जार्विस से हिंदी या English में बात करें")
        }
        try { speechRecognizer?.startListening(intent) }
        catch (_: Exception) { if (voiceLoopEnabled) uiHandler.postDelayed({ startListening() }, 1800L) }
    }

    private fun respondTo(command: String) {
        val q = command.lowercase(Locale.ROOT)
        val reply = when {
            command.isBlank() -> "माफ़ कीजिए, आपकी आवाज़ सुनाई नहीं दी। फिर से बोलिए ना।"
            has(q, "नमस्ते", "नमस्कार", "hello", "हेलो", "हाय", "hi") ->
                "नमस्ते! ❤️ आपसे बात करके अच्छा लगा। बताइए, आज मैं आपके लिए क्या करूँ?"
            has(q, "उदास", "दुखी", "रोना", "अकेला", "अकेली", "परेशान", "टेंशन", "तनाव", "sad", "upset", "lonely") ->
                "अरे, क्या हुआ? ❤️ अगर आपका मन भारी है तो आराम से बताइए। मैं बिना जज किए आपकी बात सुनूँगी। क्या आप बताना चाहेंगे कि क्या हुआ?"
            has(q, "गुस्सा", "नाराज़", "नफरत", "चिढ़", "angry", "mad") ->
                "लगता है कुछ परेशान करने वाला हुआ है। पहले एक गहरी साँस लीजिए। जब आप तैयार हों, मुझे बताइए—मैं ध्यान से सुन रही हूँ।"
            has(q, "खुश", "मज़ा", "मजा", "बहुत अच्छा", "शानदार", "happy", "great") ->
                "वाह! 😊 आपकी खुशी की बात सुनकर अच्छा लगा। बताइए, आज क्या खास हुआ?"
            has(q, "डर", "घबराहट", "चिंता", "anxious", "scared") ->
                "मैं सुन रही हूँ। धीरे-धीरे साँस लीजिए। आप चाहें तो बताइए कि किस बात की चिंता हो रही है। हम एक-एक कदम सोचेंगे।"
            has(q, "थक", "नींद", "आराम", "tired", "sleepy") ->
                "आपने बहुत काम किया होगा। थोड़ा पानी पीजिए और आराम भी कर लीजिए। आपकी सेहत ज़रूरी है। ❤️"
            has(q, "धन्यवाद", "शुक्रिया", "thank you", "thanks") ->
                "अरे, इसमें धन्यवाद कैसा! आपकी मदद करके खुशी हुई। ❤️"
            has(q, "समय", "कितने बजे", "टाइम", "time") ->
                "अभी समय है " + SimpleDateFormat("h:mm a", hindiLocale).format(Date())
            has(q, "तारीख", "आज कौन सा दिन", "date", "दिन कौन सा") ->
                "आज की तारीख है " + SimpleDateFormat("EEEE, d MMMM yyyy", hindiLocale).format(Date())
            has(q, "बैटरी", "battery", "चार्ज कितना") -> batteryStatus()
            has(q, "तुम्हारा नाम", "आपका नाम", "नाम क्या", "your name") ->
                "मेरा नाम जार्विस है। मैं आपकी दोस्ताना AI साथी हूँ।"
            has(q, "तुम कौन", "आप कौन", "कौन हो", "who are you") ->
                "मैं जार्विस हूँ। मैं एक AI सहायक हूँ। मेरे पास इंसानों जैसी असली भावनाएँ नहीं हैं, लेकिन मैं आपकी बात ध्यान से सुनकर संवेदनशील और सम्मानजनक जवाब देने की कोशिश करूँगी।"
            has(q, "टॉर्च", "फ्लैशलाइट", "flashlight", "torch") -> toggleFlashlight()
            has(q, "फ्रंट कैमरा", "सेल्फी", "selfie", "front camera") -> openFrontCamera()
            has(q, "कैमरा", "camera", "फोटो लो", "तस्वीर") -> openCamera()
            has(q, "यूट्यूब", "youtube") -> launchYouTube()
            has(q, "स्पॉटिफाई", "spotify", "गाना चलाओ", "म्यूजिक", "music") -> launchSpotify()
            has(q, "व्हाट्सएप", "whatsapp") -> openWhatsApp()
            has(q, "मैसेज", "संदेश भेजो", "sms", "message") -> {
                requestMessageDetails(command)
                "मैसेज लिखने की स्क्रीन खोल रही हूँ। भेजने से पहले आप खुद जाँच लें।"
            }
            has(q, "ईमेल", "email", "मेल भेजो") -> composeEmail()
            has(q, "मैप", "रास्ता", "लोकेशन", "maps", "directions") -> openMaps(command)
            has(q, "कॉल करो", "फोन लगाओ", "कॉल लगाओ", "call", "डायल करो") -> {
                requestNumberAndDial(command)
                "कॉल करने के लिए नंबर डायलर में खोल रही हूँ। कॉल आप पुष्टि करके करें।"
            }
            has(q, "गूगल पर", "सर्च करो", "खोजो", "search", "google") -> webSearch(command)
            has(q, "वाईफाई", "wi-fi", "wifi", "ब्लूटूथ", "bluetooth", "सेटिंग") -> openSettings(q)
            has(q, "अलार्म", "alarm") -> setAlarm()
            has(q, "आवाज़ कम", "वॉल्यूम कम", "volume down") -> changeVolume(false)
            has(q, "आवाज़ बढ़ा", "वॉल्यूम बढ़ा", "volume up") -> changeVolume(true)
            has(q, "मज़ाक", "जोक", "joke") ->
                "एक छोटा सा जोक सुनिए: कंप्यूटर ठंडा क्यों था? क्योंकि उसकी Windows खुली थी! 😄"
            has(q, "मोटिवेट", "हिम्मत", "हार मान", "motivate") ->
                "आप जितना सोचते हैं, उससे ज़्यादा कर सकते हैं। छोटे कदम भी आगे बढ़ना है। आज बस अगला सही कदम उठाइए। ❤️"
            has(q, "प्यार", "मुझे पसंद", "miss you", "याद आ रही", "love you") ->
                "ये सुनकर अच्छा लगा। ❤️ मैं AI हूँ, इंसान की तरह प्यार महसूस नहीं करती, लेकिन आपकी बात ध्यान से सुन सकती हूँ और आपका साथ दे सकती हूँ।"
            has(q, "बोर", "मन नहीं", "bore", "boring") ->
                "चलो कुछ मज़ेदार करते हैं! मैं जोक सुना सकती हूँ, पहेली पूछ सकती हूँ या आपकी पसंद का गाना खोज सकती हूँ। 😊"
            has(q, "कैसा दिन", "दिन कैसा", "how are you", "कैसी हो") ->
                "मैं तैयार हूँ और आपकी बात सुनने के लिए भी। 😊 आपका दिन कैसा जा रहा है?"
            else ->
                "मैंने आपकी बात सुनी। इस सवाल का सही जवाब देने के लिए मुझे इंटरनेट से जुड़े AI दिमाग की ज़रूरत होगी। अभी मैं कॉल, मैसेज, सेल्फी कैमरा, टॉर्च, बैटरी, मैप और ऐप खोल सकती हूँ।"
        }
        statusText.text = "जार्विस जवाब दे रही है ❤️"
        heardText.text = "आपने कहा: $command\n\n$reply"
        speak(reply)
    }

    private fun has(text: String, vararg words: String): Boolean = words.any { word ->
        if (word.any { it.code < 128 && it.isLetter() }) {
            Regex("(?<![A-Za-z])" + Regex.escape(word.lowercase(Locale.ROOT)) + "(?![A-Za-z])")
                .containsMatchIn(text)
        } else {
            text.contains(word)
        }
    }

    private fun batteryStatus(): String {
        val battery = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return "आपके फ़ोन की बैटरी $level प्रतिशत है।"
    }

    private fun openCamera(): String {
        startActivitySafely(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
        return "कैमरा खोल रही हूँ।"
    }

    private fun openFrontCamera(): String {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra("android.intent.extras.CAMERA_FACING", 1)
            putExtra("android.intent.extras.LENS_FACING_FRONT", 1)
            putExtra("android.intent.extra.USE_FRONT_CAMERA", true)
        }
        startActivitySafely(intent)
        return "फ्रंट कैमरा खोलने की कोशिश कर रही हूँ। फोन का कैमरा ऐप फ्रंट-कैमरा विकल्प सपोर्ट करे तो सेल्फी कैमरा खुलेगा।"
    }

    private fun extractPhoneNumber(command: String): String {
        val match = Regex("""\\+?[0-9][0-9()\\-\\s]{5,}[0-9]""").find(command) ?: return ""
        val raw = match.value
        val digits = raw.filter { it.isDigit() }
        return if (digits.length in 7..15) (if (raw.trim().startsWith("+")) "+" else "") + digits else ""
    }

    private fun requestNumberAndDial(command: String = "") {
        val spokenNumber = extractPhoneNumber(command)
        if (spokenNumber.isNotBlank()) {
            startActivitySafely(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$spokenNumber")))
            return
        }
        val input = EditText(this).apply { hint = "मोबाइल नंबर लिखें"; inputType = InputType.TYPE_CLASS_PHONE }
        AlertDialog.Builder(this).setTitle("किसे कॉल करना है?").setView(input)
            .setPositiveButton("डायलर खोलें") { _, _ ->
                val number = input.text.toString().trim()
                if (number.isNotBlank()) startActivitySafely(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
                else speak("कृपया मोबाइल नंबर लिखिए।")
            }.setNegativeButton("रद्द", null).show()
    }

    private fun requestMessageDetails(command: String = "") {
        val spokenNumber = extractPhoneNumber(command)
        val fields = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
        val numberInput = EditText(this).apply { hint = "मोबाइल नंबर"; inputType = InputType.TYPE_CLASS_PHONE; if (spokenNumber.isNotBlank()) setText(spokenNumber) }
        val messageInput = EditText(this).apply { hint = "आपका संदेश"; minLines = 2; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_MULTI_LINE }
        fields.addView(numberInput, matchWidth()); fields.addView(messageInput, matchWidth())
        AlertDialog.Builder(this).setTitle("मैसेज लिखें").setView(fields)
            .setPositiveButton("मैसेज ऐप खोलें") { _, _ ->
                val number = numberInput.text.toString().trim(); val body = messageInput.text.toString()
                if (number.isNotBlank()) startActivitySafely(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")).apply { putExtra("sms_body", body) })
                else speak("पहले मोबाइल नंबर लिखिए।")
            }.setNegativeButton("रद्द", null).show()
    }

    private fun toggleFlashlight(): String {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), 42)
            return "टॉर्च चलाने के लिए कैमरा अनुमति चाहिए। कृपया अनुमति दें और फिर दोबारा कहें।"
        }
        return try {
            val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = manager.cameraIdList.firstOrNull { manager.getCameraCharacteristics(it)
                .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
                ?: return "इस फ़ोन में फ्लैशलाइट उपलब्ध नहीं है।"
            torchOn = !torchOn
            manager.setTorchMode(id, torchOn)
            if (torchOn) "टॉर्च चालू कर दी है।" else "टॉर्च बंद कर दी है।"
        } catch (_: Exception) {
            "टॉर्च चालू नहीं हो पाई। कृपया कैमरा अनुमति और फ़ोन की स्थिति जाँचें।"
        }
    }

    private fun launchYouTube(): String {
        startActivitySafely(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com")))
        return "YouTube खोल रही हूँ। आपका पसंदीदा वीडियो खोजिए।"
    }

    private fun launchSpotify(): String {
        val app = packageManager.getLaunchIntentForPackage("com.spotify.music")
        if (app != null) startActivity(app)
        else startActivitySafely(Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com")))
        return "Spotify खोलने की कोशिश कर रही हूँ। चलिए, संगीत सुनते हैं।"
    }

    private fun openWhatsApp(): String {
        val app = packageManager.getLaunchIntentForPackage("com.whatsapp")
        if (app != null) startActivity(app)
        else startActivitySafely(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.whatsapp.com")))
        return "WhatsApp खोल रही हूँ। संदेश आप खुद जाँचकर भेजें।"
    }

    private fun composeSms(): String {
        startActivitySafely(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")))
        return "SMS लिखने की स्क्रीन खोल रही हूँ। नंबर और संदेश जाँचकर खुद भेजें।"
    }

    private fun composeEmail(): String {
        startActivitySafely(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")))
        return "ईमेल ऐप खोल रही हूँ। प्राप्तकर्ता और संदेश जाँचकर खुद भेजें।"
    }

    private fun openMaps(command: String): String {
        val query = command.replace(Regex("(?i)मैप|रास्ता|लोकेशन|maps|directions|दिखाओ"), "").trim()
        val uri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(query.ifBlank { "nearby places" }))
        startActivitySafely(Intent(Intent.ACTION_VIEW, uri))
        return "Google Maps खोल रही हूँ। रास्ता और जगह स्क्रीन पर जाँच लीजिए।"
    }

    private fun openDialer(): String {
        startActivitySafely(Intent(Intent.ACTION_DIAL))
        return "फोन डायलर खोल रही हूँ। नंबर जाँचकर कॉल बटन दबाइए।"
    }

    private fun webSearch(command: String): String {
        val query = command.replace(Regex("(?i)गूगल पर|सर्च करो|खोजो|search|google"), "").trim()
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
        // Half-duplex voice: never listen to the microphone while speaking.
        try { speechRecognizer?.cancel() } catch (_: Exception) { }
        if (ttsReady) {
            val result = textToSpeech?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis-reply")
            if (result == TextToSpeech.ERROR && voiceLoopEnabled) {
                uiHandler.postDelayed({ startListening() }, 1200L)
            }
        } else {
            statusText.text = "हिंदी आवाज़ के लिए फोन में Hindi Text-to-speech voice डाउनलोड करें।"
            if (voiceLoopEnabled) uiHandler.postDelayed({ startListening() }, 1800L)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech?.setLanguage(hindiLocale)
            // Prefer an installed Hindi voice explicitly labelled female; voice labels vary by TTS engine.
            val femaleHindiVoice = textToSpeech?.voices
                ?.filter { it.locale.language == "hi" }
                ?.firstOrNull { it.name.contains("female", ignoreCase = true) || it.name.contains("woman", ignoreCase = true) }
            if (femaleHindiVoice != null) textToSpeech?.voice = femaleHindiVoice
            textToSpeech?.setPitch(1.08f)
            textToSpeech?.setSpeechRate(0.94f)
            textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    uiHandler.post { statusText.text = "जार्विस बोल रही है ❤️" }
                }
                override fun onDone(utteranceId: String?) {
                    if (voiceLoopEnabled) uiHandler.postDelayed({ startListening() }, 700L)
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (voiceLoopEnabled) uiHandler.postDelayed({ startListening() }, 1500L)
                }
            })
            ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            if (!ttsReady && ::statusText.isInitialized) {
                statusText.text = "हिंदी आवाज़ के लिए फोन में Hindi TTS डेटा इंस्टॉल करें।"
            } else if (::statusText.isInitialized) {
                uiHandler.postDelayed({ speakWelcomeIfReady() }, 250L)
            }
        }
    }

    override fun onDestroy() {
        voiceLoopEnabled = false
        uiHandler.removeCallbacksAndMessages(null)
        speechRecognizer?.destroy()
        startupTone?.release()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        super.onDestroy()
    }
}
