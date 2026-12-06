package id.zayi.reader.ui.reader

import android.view.KeyEvent

/** Volume-key page turns. MainActivity forwards keys here while reading. */
object VolumeKeyBus {
    @Volatile var handler: ((forward: Boolean) -> Boolean)? = null

    fun onKey(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return false
        val current = handler ?: return false
        return when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_DOWN -> current(true)
            KeyEvent.KEYCODE_VOLUME_UP -> current(false)
            else -> false
        }
    }
}
