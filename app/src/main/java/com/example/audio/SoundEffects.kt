package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.ArrowRarity

class ArcadeFeedback(context: Context) {
    private val appContext = context.applicationContext
    private val toneGen: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    fun playSwipeSuccess(rarity: ArrowRarity, soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) {
            val tone = when (rarity) {
                ArrowRarity.STANDARD -> ToneGenerator.TONE_PROP_ACK
                ArrowRarity.GOLD -> ToneGenerator.TONE_PROP_BEEP
                ArrowRarity.DIAMOND -> ToneGenerator.TONE_PROP_BEEP2
                ArrowRarity.RAINBOW -> ToneGenerator.TONE_SUP_PIP
                ArrowRarity.VOID -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD
                ArrowRarity.AMETHYST -> ToneGenerator.TONE_CDMA_PIP
                ArrowRarity.CELESTIAL -> ToneGenerator.TONE_SUP_CONFIRM
            }
            try { toneGen?.startTone(tone, 65) } catch (_: Exception) {}
        }
        if (hapticsEnabled) {
            vibrate(if (rarity == ArrowRarity.STANDARD) 18L else 35L)
        }
    }

    fun playMiss(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) {
            try { toneGen?.startTone(ToneGenerator.TONE_PROP_NACK, 140) } catch (_: Exception) {}
        }
        if (hapticsEnabled) {
            vibrate(70L)
        }
    }

    fun playLevelUp(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) {
            try { toneGen?.startTone(ToneGenerator.TONE_CDMA_CONFIRM, 180) } catch (_: Exception) {}
        }
        if (hapticsEnabled) {
            vibrate(55L)
        }
    }

    private fun vibrate(ms: Long) {
        try {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (_: Exception) {}
    }

    fun release() {
        try { toneGen?.release() } catch (_: Exception) {}
    }
}
