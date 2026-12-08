package com.example.voice

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.model.TeamRole
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

private const val TAG = "VoiceManager"

data class RoleVoiceProfile(
    val pitch: Float,
    val speechRate: Float
)

fun TeamRole.voiceProfile(): RoleVoiceProfile = when (this) {
    TeamRole.BILAL -> RoleVoiceProfile(pitch = 0.94f, speechRate = 1.00f)
    TeamRole.SARA -> RoleVoiceProfile(pitch = 1.18f, speechRate = 1.08f)
    TeamRole.ZARA -> RoleVoiceProfile(pitch = 1.13f, speechRate = 1.05f)
    TeamRole.MUNSHI -> RoleVoiceProfile(pitch = 0.87f, speechRate = 0.96f)
    TeamRole.ALI -> RoleVoiceProfile(pitch = 1.02f, speechRate = 1.09f)
    TeamRole.USTAD -> RoleVoiceProfile(pitch = 0.82f, speechRate = 0.90f)
}

class VoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    fun startRecording(): Boolean {
        stopAndReleaseInternal()
        return try {
            val file = File(context.cacheDir, "voice_input_${System.currentTimeMillis()}.m4a")
            outputFile = file
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(16000)
                setAudioEncodingBitRate(32000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            startTimeMs = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start audio recording", e)
            stopAndReleaseInternal()
            outputFile?.delete()
            outputFile = null
            false
        }
    }

    fun currentAmplitudeNormalized(): Float {
        return try {
            val amp = recorder?.maxAmplitude ?: 0
            (amp / 18_000f).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0f
        }
    }

    data class RecordedAudio(
        val bytes: ByteArray,
        val durationSeconds: Int
    )

    fun stopRecording(): RecordedAudio? {
        val file = outputFile
        val durationSec = (((System.currentTimeMillis() - startTimeMs).coerceAtLeast(500L)) / 1000L).toInt().coerceAtLeast(1)
        return try {
            recorder?.stop()
            stopAndReleaseInternal()
            if (file != null && file.exists() && file.length() > 0L) {
                val bytes = file.readBytes()
                file.delete()
                outputFile = null
                RecordedAudio(bytes = bytes, durationSeconds = durationSec)
            } else {
                file?.delete()
                outputFile = null
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop audio recording", e)
            stopAndReleaseInternal()
            file?.delete()
            outputFile = null
            null
        }
    }

    fun cancelRecording() {
        stopAndReleaseInternal()
        outputFile?.delete()
        outputFile = null
    }

    private fun stopAndReleaseInternal() {
        try {
            recorder?.reset()
        } catch (_: Exception) {
        }
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
    }
}

class VoiceSpeaker(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady = false

    private val _speakingKey = MutableStateFlow<String?>(null)
    val speakingKey: StateFlow<String?> = _speakingKey.asStateFlow()

    @Volatile
    private var pendingContinuation: Pair<String, CancellableContinuation<Unit>>? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts
                if (engine != null) {
                    val preferredLocales = listOf(
                        Locale("ur", "PK"),
                        Locale("en", "IN"),
                        Locale("en", "GB"),
                        Locale.US
                    )
                    for (loc in preferredLocales) {
                        val res = engine.isLanguageAvailable(loc)
                        if (res >= TextToSpeech.LANG_AVAILABLE) {
                            engine.language = loc
                            break
                        }
                    }
                    engine.setSpeechRate(1.02f)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _speakingKey.value = utteranceId
                        }

                        override fun onDone(utteranceId: String?) {
                            if (_speakingKey.value == utteranceId) {
                                _speakingKey.value = null
                            }
                            finishPending(utteranceId)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (_speakingKey.value == utteranceId) {
                                _speakingKey.value = null
                            }
                            finishPending(utteranceId)
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            if (_speakingKey.value == utteranceId) {
                                _speakingKey.value = null
                            }
                            finishPending(utteranceId)
                        }
                    })
                    isReady = true
                }
            } else {
                Log.w(TAG, "TextToSpeech init failed with status $status")
            }
        }
    }

    private fun finishPending(utteranceId: String?) {
        val current = pendingContinuation ?: return
        if (utteranceId == null || current.first == utteranceId) {
            pendingContinuation = null
            if (current.second.isActive) {
                current.second.resume(Unit)
            }
        }
    }

    fun speak(
        key: String,
        rawText: String,
        pitch: Float = 1.0f,
        speechRate: Float = 1.02f
    ) {
        val engine = tts ?: return
        if (!isReady) {
            Log.w(TAG, "TTS not ready yet")
            return
        }
        val cleanText = cleanForSpeech(rawText)
        if (cleanText.isBlank()) return

        engine.setPitch(pitch.coerceIn(0.6f, 1.5f))
        engine.setSpeechRate(speechRate.coerceIn(0.75f, 1.35f))
        _speakingKey.value = key
        val params = Bundle()
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, key)
    }

    suspend fun speakAndAwait(
        key: String,
        rawText: String,
        pitch: Float = 1.0f,
        speechRate: Float = 1.02f
    ) {
        val engine = tts
        val cleanText = cleanForSpeech(rawText)
        if (engine == null || !isReady || cleanText.isBlank()) {
            return
        }

        suspendCancellableCoroutine<Unit> { cont ->
            finishPending(null)
            pendingContinuation = key to cont
            engine.setPitch(pitch.coerceIn(0.6f, 1.5f))
            engine.setSpeechRate(speechRate.coerceIn(0.75f, 1.35f))
            _speakingKey.value = key
            val params = Bundle()
            val result = engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, key)
            if (result != TextToSpeech.SUCCESS) {
                _speakingKey.value = null
                finishPending(key)
            }
            cont.invokeOnCancellation {
                if (pendingContinuation?.first == key) {
                    pendingContinuation = null
                }
                stop()
            }
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _speakingKey.value = null
        finishPending(null)
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    private fun cleanForSpeech(raw: String): String {
        return raw
            .replace(Regex("[*#_`~>|]"), " ")
            .replace("🔥", "")
            .replace("🌱", "")
            .replace("🎉", "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
