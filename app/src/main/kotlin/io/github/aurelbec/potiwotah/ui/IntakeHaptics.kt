package io.github.aurelbec.potiwotah.ui

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Même impulsion tactile sur l’accueil, dans le widget et à l’activation du réglage. */
@Suppress("DEPRECATION")
internal fun Context.vibrateForIntake() {
    val motor = if (Build.VERSION.SDK_INT >= 31) {
        getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        getSystemService(Vibrator::class.java)
    } ?: return
    if (!motor.hasVibrator()) return
    val pulse = VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
    if (Build.VERSION.SDK_INT >= 33) {
        motor.vibrate(pulse, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
    } else {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        motor.vibrate(pulse, attributes)
    }
}
