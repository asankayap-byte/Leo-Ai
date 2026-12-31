package com.example.ui.components

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Stable
class LeoSpeechController(context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var ready by mutableStateOf(false)
    private var pendingDoneCallback: (() -> Unit)? = null

    var activeMessageId by mutableStateOf<Long?>(null)
        private set
    var isSpeaking by mutableStateOf(false)
        private set

    private val tts = TextToSpeech(context.applicationContext) { status ->
        mainHandler.post { ready = (status == TextToSpeech.SUCCESS) }
    }.apply {
        language = Locale.getDefault()
        setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mainHandler.post { this@LeoSpeechController.isSpeaking = true }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    this@LeoSpeechController.activeMessageId = null
                    this@LeoSpeechController.isSpeaking = false
                    val cb = pendingDoneCallback
                    pendingDoneCallback = null
                    cb?.invoke()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    this@LeoSpeechController.activeMessageId = null
                    this@LeoSpeechController.isSpeaking = false
                    val cb = pendingDoneCallback
                    pendingDoneCallback = null
                    cb?.invoke()
                }
            }
        })
    }

    fun toggleSpeak(messageId: Long, rawText: String) {
        if (activeMessageId == messageId) {
            stop()
            return
        }
        if (!ready) return
        val clean = sanitizeForSpeech(rawText)
        if (clean.isEmpty()) return
        pendingDoneCallback = null
        activeMessageId = messageId
        isSpeaking = true
        tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "leo_$messageId")
    }

    fun speakWithCallback(rawText: String, utteranceTag: String = "leo_live", onDone: () -> Unit) {
        val clean = sanitizeForSpeech(rawText)
        if (!ready || clean.isEmpty()) {
            onDone()
            return
        }
        activeMessageId = null
        pendingDoneCallback = onDone
        isSpeaking = true
        tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceTag)
    }

    fun stop() {
        pendingDoneCallback = null
        tts.stop()
        activeMessageId = null
        isSpeaking = false
    }

    fun release() {
        pendingDoneCallback = null
        tts.stop()
        tts.shutdown()
    }

    private fun sanitizeForSpeech(rawText: String): String = rawText
        .replace(Regex("```[\\s\\S]*?```"), " code block omitted ")
        .replace(Regex("[*_`#>]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
}

@Composable
fun rememberLeoSpeechController(): LeoSpeechController {
    val context = LocalContext.current
    val controller = remember(context) { LeoSpeechController(context) }
    DisposableEffect(controller) {
        onDispose { controller.release() }
    }
    return controller
}
