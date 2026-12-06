package id.zayi.reader.reader

/**
 * Read-aloud is V2 (Zen, 2026-12-06). V1 ships no TTS button and no TTS code.
 * This interface is the seam V2 fills, with Readium's TTS navigator or with
 * Android TextToSpeech over chapter text. Nothing in V1 calls it.
 */
interface ReadAloud {
    val isPlaying: Boolean
    fun play(chapterIndex: Long)
    fun pause()
    fun stop()
}

/** TODO(V2): implement read-aloud. See design sections 1 and 3. */
class NoReadAloud : ReadAloud {
    override val isPlaying: Boolean = false
    override fun play(chapterIndex: Long) = Unit
    override fun pause() = Unit
    override fun stop() = Unit
}
