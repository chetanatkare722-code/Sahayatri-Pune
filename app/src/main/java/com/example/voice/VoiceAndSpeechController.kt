package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceController"

sealed interface VoiceListenState {
    data object Idle : VoiceListenState
    data class ListeningSpeech(val partialText: String = "") : VoiceListenState
    data object RecordingAudioFallback : VoiceListenState
}

class VoiceAndSpeechController(context: Context) {
    private val appContext = context.applicationContext

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var mediaRecorder: MediaRecorder? = null
    private var activeAudioFile: File? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _listenState = MutableStateFlow<VoiceListenState>(VoiceListenState.Idle)
    val listenState: StateFlow<VoiceListenState> = _listenState.asStateFlow()

    private var activeSpeechCallback: ((String) -> Unit)? = null
    private var activeAudioFallbackCallback: ((ByteArray, String) -> Unit)? = null
    private var activeErrorCallback: ((String) -> Unit)? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
            if (ttsReady) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _isSpeaking.value = false
                    }
                })
            }
        }
    }

    fun speak(text: String, language: AppLanguage) {
        if (text.isBlank() || !ttsReady) return
        val engine = tts ?: return
        val locale = Locale.forLanguageTag(language.localeTag)
        val res = engine.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            // Fallback gracefully to Indian English or device default so speech still plays
            val fallbackRes = engine.setLanguage(Locale.forLanguageTag("en-IN"))
            if (fallbackRes == TextToSpeech.LANG_MISSING_DATA || fallbackRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.getDefault())
            }
        }
        engine.setSpeechRate(0.95f)
        _isSpeaking.value = true
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun startHandsFreeListening(
        language: AppLanguage,
        preferAudioRecording: Boolean = false,
        onRecognizedText: (String) -> Unit,
        onAudioRecorded: (ByteArray, String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeaking()
        activeSpeechCallback = onRecognizedText
        activeAudioFallbackCallback = onAudioRecorded
        activeErrorCallback = onError

        val canUseSpeechRecognizer = !preferAudioRecording &&
            SpeechRecognizer.isRecognitionAvailable(appContext)

        if (canUseSpeechRecognizer) {
            startSpeechRecognizer(language)
        } else {
            startAudioRecordingFallback()
        }
    }

    private fun startSpeechRecognizer(language: AppLanguage) {
        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer
            _listenState.value = VoiceListenState.ListeningSpeech()

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _listenState.value = VoiceListenState.ListeningSpeech()
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    Log.w(TAG, "SpeechRecognizer error code=$error; switching or reporting")
                    _listenState.value = VoiceListenState.Idle
                    if (error == SpeechRecognizer.ERROR_CLIENT ||
                        error == SpeechRecognizer.ERROR_SERVER ||
                        error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                        error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE
                    ) {
                        // Seamless fallback to direct Gemini multimodal audio capture
                        startAudioRecordingFallback()
                    } else if (error != SpeechRecognizer.ERROR_NO_MATCH &&
                        error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                    ) {
                        activeErrorCallback?.invoke("Voice recognition unavailable (code $error). Tap mic to record audio directly.")
                    } else {
                        activeErrorCallback?.invoke("Didn't catch that. Please tap the mic and speak clearly.")
                    }
                }

                override fun onResults(results: Bundle?) {
                    _listenState.value = VoiceListenState.Idle
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim().orEmpty()
                    if (best.isNotEmpty()) {
                        activeSpeechCallback?.invoke(best)
                    } else {
                        activeErrorCallback?.invoke("No speech detected. Try again.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        _listenState.value = VoiceListenState.ListeningSpeech(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start SpeechRecognizer, falling back to MediaRecorder", e)
            startAudioRecordingFallback()
        }
    }

    private fun startAudioRecordingFallback() {
        try {
            releaseRecorder()
            val dir = File(appContext.cacheDir, "voice_audio").apply { mkdirs() }
            val file = File(dir, "query_${System.currentTimeMillis()}.m4a")
            activeAudioFile = file

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(64000)
                setAudioSamplingRate(16000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            _listenState.value = VoiceListenState.RecordingAudioFallback
        } catch (e: Exception) {
            Log.e(TAG, "Audio recording fallback failed", e)
            _listenState.value = VoiceListenState.Idle
            activeErrorCallback?.invoke("Microphone unavailable: ${e.localizedMessage ?: "Permission or hardware error"}")
        }
    }

    fun stopListeningOrRecording() {
        when (_listenState.value) {
            is VoiceListenState.ListeningSpeech -> {
                speechRecognizer?.stopListening()
                _listenState.value = VoiceListenState.Idle
            }
            is VoiceListenState.RecordingAudioFallback -> {
                try {
                    mediaRecorder?.stop()
                } catch (e: Exception) {
                    Log.w(TAG, "Error stopping MediaRecorder", e)
                } finally {
                    releaseRecorder()
                    _listenState.value = VoiceListenState.Idle
                }
                val file = activeAudioFile
                if (file != null && file.exists() && file.length() > 512) {
                    val bytes = file.readBytes()
                    file.delete()
                    activeAudioFallbackCallback?.invoke(bytes, "audio/mp4")
                } else {
                    file?.delete()
                    activeErrorCallback?.invoke("Recording was too short. Please speak for 1–2 seconds.")
                }
            }
            VoiceListenState.Idle -> Unit
        }
    }

    private fun releaseRecorder() {
        try {
            mediaRecorder?.release()
        } catch (_: Exception) {
        }
        mediaRecorder = null
    }

    fun release() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        releaseRecorder()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
