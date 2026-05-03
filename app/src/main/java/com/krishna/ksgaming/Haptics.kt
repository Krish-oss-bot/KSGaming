package com.krishna.ksgaming

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class Haptics(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    /** Light tap, used for chip selection / button presses. */
    fun tap() {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        v.vibrate(VibrationEffect.createOneShot(20, 80))
    }

    /** Reveal pulse for the prompt card. */
    fun reveal() {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        v.vibrate(VibrationEffect.createOneShot(50, 160))
    }

    /**
     * Spinning bottle pattern: short bursts that get further apart, mirroring
     * the deceleration of the visual animation.
     */
    fun spin() {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        // pairs of (off, on) durations in ms, total ≈ flip animation duration
        val timings = longArrayOf(0, 30, 50, 25, 90, 22, 140, 20, 200, 18, 280, 16, 380, 14)
        val amps = intArrayOf(0, 200, 0, 180, 0, 160, 0, 140, 0, 120, 0, 100, 0, 90)
        v.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
    }

    fun cancel() = vibrator?.cancel()
}
