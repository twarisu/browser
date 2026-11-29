package com.tw.browser.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Small, deliberate haptics. Only on actions that change something. */
object TwHaptics {

    /** Light tick: long-press, selection, delete. */
    fun tap(context: Context) = buzz(context, 10L, 70)

    /** Slightly stronger: closing a tab, confirming an action. */
    fun confirm(context: Context) = buzz(context, 18L, 140)

    private fun buzz(context: Context, ms: Long, amplitude: Int) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator == null || !vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(ms, amplitude.coerceIn(1, 255)),
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        }
    }
}
