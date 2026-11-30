package com.nevesware.robopet

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** Ouvido (reconhecimento de fala) e voz (TTS) do robô, em português. */
class VoiceController(
    private val ctx: Context,
    private val listener: Listener,
) : RecognitionListener, TextToSpeech.OnInitListener {

    interface Listener {
        fun onListeningStart()
        fun onAudioLevel(level: Float)
        fun onHeard(text: String)
        fun onHearError(code: Int)
        fun onSpeakStart()
        fun onSpeakDone()
    }

    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private val tts: TextToSpeech = TextToSpeech(ctx, this)
    private var ttsReady = false
    private var pendingSpeech: String? = null
    private var utteranceId = 0

    var isListening = false
        private set
    var isSpeaking = false
        private set

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        tts.language = Locale.forLanguageTag("pt-BR")
        tts.setPitch(1.3f)        // vozinha de robô fofo
        tts.setSpeechRate(1.05f)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {
                main.post { isSpeaking = true; listener.onSpeakStart() }
            }

            override fun onDone(id: String?) {
                main.post { isSpeaking = false; listener.onSpeakDone() }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                main.post { isSpeaking = false; listener.onSpeakDone() }
            }
        })
        ttsReady = true
        pendingSpeech?.let { pendingSpeech = null; speak(it) }
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        if (!ttsReady) {
            pendingSpeech = text
            return
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "robo-${utteranceId++}")
    }

    fun stopSpeaking() {
        if (ttsReady) tts.stop()
        if (isSpeaking) {
            isSpeaking = false
            listener.onSpeakDone()
        }
    }

    fun listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            listener.onHearError(ERROR_UNAVAILABLE)
            return
        }
        stopSpeaking()
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(ctx).also {
            it.setRecognitionListener(this)
            recognizer = it
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.packageName)
        }
        isListening = true
        r.startListening(intent)
        listener.onListeningStart()
    }

    fun stopListening() {
        recognizer?.stopListening()
    }

    fun cancelListening() {
        recognizer?.cancel()
        isListening = false
    }

    fun release() {
        recognizer?.destroy()
        recognizer = null
        tts.stop()
        tts.shutdown()
    }

    // ---- RecognitionListener ----
    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {
        listener.onAudioLevel(((rmsdB + 2f) / 12f).coerceIn(0f, 1f))
    }

    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onError(error: Int) {
        isListening = false
        listener.onHearError(error)
    }

    override fun onResults(results: Bundle?) {
        isListening = false
        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
        if (text.isNullOrBlank()) listener.onHearError(SpeechRecognizer.ERROR_NO_MATCH) else listener.onHeard(text)
    }

    override fun onPartialResults(partialResults: Bundle?) {}
    override fun onEvent(eventType: Int, params: Bundle?) {}

    companion object {
        const val ERROR_UNAVAILABLE = -1
    }
}
