package id.zayi.reader.reader

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Read-aloud with Android TextToSpeech over chapter paragraphs.
 * Paragraphs queue one by one, so pause, speed, pitch, and the
 * sleep timer stay simple and honest. No network, no account.
 * The voice is the device voice; language follows the device.
 */
class TtsController(
    context: Context,
    private val onParagraph: (Int) -> Unit,
    private val onChapterDone: () -> Unit,
    private val onError: (String) -> Unit,
) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: List<String> = emptyList()
    private var pendingFrom = 0

    var isPlaying: Boolean = false
        private set
    var paragraphIndex: Int = 0
        private set
    private var paragraphs: List<String> = emptyList()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts
                val result = engine?.setLanguage(Locale.getDefault())
                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    engine?.setLanguage(Locale.US)
                }
                engine?.setOnUtteranceProgressListener(
                    object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            val index = utteranceId?.toIntOrNull() ?: return
                            paragraphIndex = index
                            onParagraph(index)
                        }

                        override fun onDone(utteranceId: String?) {
                            val index = utteranceId?.toIntOrNull() ?: return
                            if (index >= paragraphs.lastIndex && isPlaying) {
                                isPlaying = false
                                onChapterDone()
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            isPlaying = false
                            onError("Read-aloud stopped. Try again.")
                        }
                    })
                ready = true
                if (pending.isNotEmpty()) {
                    speakFrom(pending, pendingFrom)
                    pending = emptyList()
                }
            } else {
                onError("No speech voice on this device.")
            }
        }
    }

    fun setRate(rate: Float) {
        tts?.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
    }

    fun setPitch(pitch: Float) {
        tts?.setPitch(pitch.coerceIn(0.5f, 2.0f))
    }

    /** Speak [list] from paragraph [from]. Queues until the engine is ready. */
    fun speakFrom(list: List<String>, from: Int = 0) {
        if (list.isEmpty()) {
            onError("No chapter text to read aloud.")
            return
        }
        if (!ready) {
            pending = list
            pendingFrom = from
            isPlaying = true
            return
        }
        paragraphs = list
        paragraphIndex = from.coerceIn(0, list.lastIndex)
        isPlaying = true
        val engine = tts ?: return
        engine.stop()
        for (i in paragraphIndex..list.lastIndex) {
            // Long paragraphs split at sentence ends. Some engines
            // cut very long utterances without telling anyone.
            val chunks = splitForSpeech(list[i])
            chunks.forEachIndexed { chunkIndex, chunk ->
                val mode = if (i == paragraphIndex && chunkIndex == 0) {
                    TextToSpeech.QUEUE_FLUSH
                } else {
                    TextToSpeech.QUEUE_ADD
                }
                engine.speak(chunk, mode, null, i.toString())
            }
        }
    }

    /** Pause keeps the paragraph. Resume speaks it again from its start. */
    fun pause() {
        isPlaying = false
        tts?.stop()
    }

    fun resume() {
        if (paragraphs.isNotEmpty()) speakFrom(paragraphs, paragraphIndex)
    }

    fun stop() {
        isPlaying = false
        pending = emptyList()
        tts?.stop()
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
        ready = false
    }

    companion object {
        /** Split into chunks of at most about 500 characters. */
        fun splitForSpeech(text: String, maxChars: Int = 500): List<String> {
            if (text.length <= maxChars) return listOf(text)
            val out = mutableListOf<String>()
            var rest = text
            while (rest.length > maxChars) {
                val window = rest.substring(0, maxChars)
                val cut = maxOf(
                    window.lastIndexOf(". "),
                    window.lastIndexOf("! "),
                    window.lastIndexOf("? "),
                    window.lastIndexOf(' '),
                ).takeIf { it > maxChars / 3 } ?: maxChars - 1
                out += rest.substring(0, cut + 1).trim()
                rest = rest.substring(cut + 1).trim()
            }
            if (rest.isNotEmpty()) out += rest
            return out.filter { it.isNotBlank() }
        }
    }
}
