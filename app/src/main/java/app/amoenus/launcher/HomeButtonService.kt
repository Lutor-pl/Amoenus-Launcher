package app.amoenus.launcher

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Bedienungshilfe, die die Home-Taste der Fernbedienung zu Amoenus umleitet.
 *
 * Auf vielen TV-Boxen (z. B. Xiaomi Mi Box) gibt es keinen Menüpunkt, um den Standard-Launcher zu ändern:
 * Die Home-Taste öffnet immer den Original-Launcher. Dieser Dienst löst das auf zwei Wegen:
 *  1. Er fängt die Home-Taste ab, bevor das System sie verarbeitet, und öffnet Amoenus.
 *  2. Erscheint der Original-Launcher trotzdem (z. B. nach dem Einschalten), wird Amoenus sofort nach vorne geholt.
 */
class HomeButtonService : AccessibilityService() {

    private val redirectTimes = ArrayDeque<Long>()
    private var pausedUntil = 0L

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_HOME) return false
        if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) openLauncher()
        return true // Taste verbrauchen, damit der Original-Launcher nicht startet
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in HomeIntegration.STOCK_LAUNCHERS && allowRedirect()) openLauncher()
    }

    /**
     * Schutz gegen Endlosschleifen: Startet Amoenus nicht (z. B. nach einem Absturz), würde der
     * Original-Launcher immer wieder ersetzt. Nach 3 Umleitungen in 10 s pausiert der Dienst 60 s.
     */
    private fun allowRedirect(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now < pausedUntil) return false
        while (redirectTimes.isNotEmpty() && now - redirectTimes.first() > 10_000) redirectTimes.removeFirst()
        if (redirectTimes.size >= 3) {
            pausedUntil = now + 60_000
            redirectTimes.clear()
            return false
        }
        redirectTimes.addLast(now)
        return true
    }

    private fun openLauncher() {
        runCatching { startActivity(HomeIntegration.homeIntent(this)) }
    }

    override fun onInterrupt() = Unit
}
