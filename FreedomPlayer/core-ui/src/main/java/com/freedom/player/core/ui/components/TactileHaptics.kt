package com.freedom.player.core.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Modern tactile haptic engine supporting multi-tier physical feedback:
 * - tick: feather-light analog micro-tick for 0-15 volume/brightness steps
 * - click: crisp shutter snap for double-tap seek
 * - heavyClick: solid mechanical latch for screen lock/unlock
 */
object TactileHaptics {

    @Volatile
    var isEnabled: Boolean = true

    private fun getVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (e: Exception) {
            android.util.Log.w("TactileHaptics", "Failed to retrieve system vibrator", e)
            null
        }
    }

    /**
     * Ultra-subtle, feather-light ~6ms tick for discrete step transitions (0-15 volume/brightness).
     * Feels like an analog mechanical rotary dial detent.
     */
    fun tick(view: View?, context: Context) {
        if (!isEnabled) return
        try {
            val vibrator = getVibrator(context)
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                    return
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(8, 30))
                    return
                }
            }
            view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        } catch (e: Exception) {
            try { view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } catch (hapticEx: RuntimeException) {}
        }
    }

    /**
     * Sharp, crisp ~12ms click for double-tap seek or button confirmation.
     * Eliminates sluggish motor buzz.
     */
    fun click(view: View?, context: Context) {
        if (!isEnabled) return
        try {
            val vibrator = getVibrator(context)
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                    return
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(14, 70))
                    return
                }
            }
            view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        } catch (e: Exception) {
            try { view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) } catch (hapticEx: RuntimeException) {}
        }
    }

    /**
     * Firm, solid mechanical latch click for screen lock and unlock.
     */
    fun heavyClick(view: View?, context: Context) {
        if (!isEnabled) return
        try {
            val vibrator = getVibrator(context)
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
                    return
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(24, 150))
                    return
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view?.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                view?.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            }
        } catch (e: Exception) {
            try { view?.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) } catch (hapticEx: RuntimeException) {}
        }
    }
}
