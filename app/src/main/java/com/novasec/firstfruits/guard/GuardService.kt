package com.novasec.firstfruits.guard

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.novasec.firstfruits.data.Store
import com.novasec.firstfruits.ui.LockActivity

/**
 * Watches which app comes to the front (package name only, never screen text)
 * and shows the rest screen over locked apps.
 */
class GuardService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var foreground: String? = null
    private var lastShown = 0L
    private var lastShownPkg: String? = null

    private val recheck = object : Runnable {
        override fun run() {
            foreground?.let { check(it) }
            handler.postDelayed(this, 20_000)
        }
    }

    private val followUp = Runnable { foreground?.let { check(it) } }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Store.init(applicationContext)
        running = true
        handler.postDelayed(recheck, 20_000)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) {
            foreground = pkg
            return
        }
        // Keyboards and the system bar fire events too; they don't change the app in front.
        if (pkg == "com.android.systemui" || isKeyboard(pkg)) return
        foreground = pkg
        check(pkg)
    }

    private fun check(pkg: String) {
        if (pkg == packageName) return
        if (!Store.isLocked(pkg)) return
        val now = System.currentTimeMillis()
        if (pkg == lastShownPkg && now - lastShown < 800) {
            // The app opened another screen right after the rest screen (a sign-in or
            // splash screen, say). Look again once the pause is over, so it can't stay on top.
            handler.removeCallbacks(followUp)
            handler.postDelayed(followUp, 800 - (now - lastShown) + 100)
            return
        }
        lastShown = now
        lastShownPkg = pkg
        startActivity(
            Intent(this, LockActivity::class.java)
                .putExtra(LockActivity.EXTRA_PKG, pkg)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
        )
    }

    private fun isKeyboard(pkg: String): Boolean {
        val ime = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: return false
        return ime.startsWith("$pkg/")
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(recheck)
        handler.removeCallbacks(followUp)
        super.onDestroy()
    }

    companion object {
        @Volatile var running = false

        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val me = "${context.packageName}/${GuardService::class.java.name}"
            val short = "${context.packageName}/.guard.GuardService"
            return enabled.split(':').any { it.equals(me, true) || it.equals(short, true) }
        }
    }
}
