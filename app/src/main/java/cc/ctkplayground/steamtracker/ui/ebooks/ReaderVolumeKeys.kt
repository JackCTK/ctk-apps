package cc.ctkplayground.steamtracker.ui.ebooks

import android.view.KeyEvent

/**
 * Lets the ebook reader claim the hardware volume keys for page turning.
 * The reader registers handlers while it is on screen; [MainActivity] forwards
 * key events here and swallows them (no system volume UI) only when registered.
 */
object ReaderVolumeKeys {
    @Volatile
    private var onNext: (() -> Unit)? = null

    @Volatile
    private var onPrev: (() -> Unit)? = null

    fun register(onPrev: () -> Unit, onNext: () -> Unit) {
        this.onPrev = onPrev
        this.onNext = onNext
    }

    fun unregister() {
        onPrev = null
        onNext = null
    }

    /** Returns true when the event was consumed. Volume up = next page, down = previous. */
    fun handle(event: KeyEvent): Boolean {
        val code = event.keyCode
        if (code != KeyEvent.KEYCODE_VOLUME_UP && code != KeyEvent.KEYCODE_VOLUME_DOWN) return false
        val next = onNext
        val prev = onPrev
        if (next == null || prev == null) return false
        // Consume ACTION_UP too so the system does not react; turn the page on the first press only.
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            if (code == KeyEvent.KEYCODE_VOLUME_UP) next() else prev()
        }
        return true
    }
}
