package com.rickperuse.reader.viewmodel

import android.app.Application
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rickperuse.reader.service.PdfTextExtractor
import com.rickperuse.reader.service.PositionedTextExtractor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class TtsState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val currentPage: Int = 0,
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val currentWordStart: Int = -1,
    val currentWordEnd: Int = -1,
    val currentText: String = ""
)

class TtsViewModel(app: Application) : AndroidViewModel(app) {
    private val extractor = PdfTextExtractor(app)
    private var tts: TextToSpeech? = null
    private var isInitialized = false

    private val _state = MutableStateFlow(TtsState())
    val state = _state.asStateFlow()

    init {
        tts = TextToSpeech(app) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isInitialized = true
                tts?.language = Locale.US
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}

                    override fun onDone(utteranceId: String?) {
                        _state.update {
                            it.copy(isPlaying = false, isPaused = false, currentWordStart = -1, currentWordEnd = -1)
                        }
                    }

                    override fun onError(utteranceId: String?) {
                        _state.update { it.copy(isPlaying = false, isPaused = false) }
                    }

                    override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                        _state.update { it.copy(currentWordStart = start, currentWordEnd = end) }
                    }
                })
            }
        }
    }

    fun playPage(uri: Uri, pageIndex: Int) {
        if (!isInitialized) return
        viewModelScope.launch {
            val text = extractor.extractPage(uri, pageIndex)
            if (text.isBlank()) return@launch
            speakText(text, pageIndex)
        }
    }

    fun playPageFromFile(filePath: String, pageIndex: Int) {
        if (!isInitialized) return
        viewModelScope.launch {
            val text = PositionedTextExtractor.extractPageText(filePath, pageIndex)
            if (text.isBlank()) return@launch
            speakText(text, pageIndex)
        }
    }

    fun playFromWord(filePath: String, pageIndex: Int, wordIndex: Int) {
        if (!isInitialized) return
        viewModelScope.launch {
            val words = PositionedTextExtractor.extractWords(filePath, pageIndex)
            val text = words.filter { it.index >= wordIndex }
                .sortedBy { it.index }
                .joinToString(" ") { it.text }
            if (text.isBlank()) return@launch
            speakText(text, pageIndex)
        }
    }

    private fun speakText(text: String, pageIndex: Int) {
        _state.update {
            it.copy(
                isPlaying = true,
                isPaused = false,
                currentPage = pageIndex,
                currentText = text,
                currentWordStart = -1,
                currentWordEnd = -1
            )
        }
        tts?.setSpeechRate(_state.value.speed)
        tts?.setPitch(_state.value.pitch)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "page_$pageIndex")
    }

    fun pause() {
        tts?.stop()
        _state.update { it.copy(isPaused = true, isPlaying = false) }
    }

    fun resume() {
        val s = _state.value
        if (s.isPaused && s.currentText.isNotBlank()) {
            _state.update { it.copy(isPlaying = true, isPaused = false) }
            tts?.speak(s.currentText, TextToSpeech.QUEUE_FLUSH, null, "page_${s.currentPage}")
        }
    }

    fun stop() {
        tts?.stop()
        _state.update { TtsState() }
    }

    fun setSpeed(speed: Float) {
        _state.update { it.copy(speed = speed) }
        tts?.setSpeechRate(speed)
    }

    fun setPitch(pitch: Float) {
        _state.update { it.copy(pitch = pitch) }
        tts?.setPitch(pitch)
    }

    override fun onCleared() {
        tts?.stop()
        tts?.shutdown()
    }
}
