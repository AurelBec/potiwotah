package io.github.aurelbec.potiwotah.ui

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Même impulsion tactile sur l’accueil, dans le widget et à l’activation du réglage.
 * Android ignore l'usage tactile d'une app en arrière-plan : le widget en demande un autre.
 */
@Suppress("DEPRECATION")
internal fun Context.vibrateForIntake(fromWidget: Boolean = false) {
    val motor = if (Build.VERSION.SDK_INT >= 31) {
        getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        getSystemService(Vibrator::class.java)
    } ?: return
    if (!motor.hasVibrator()) return
    val pulse = VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
    if (Build.VERSION.SDK_INT >= 33) {
        val usage = if (fromWidget) VibrationAttributes.USAGE_HARDWARE_FEEDBACK else VibrationAttributes.USAGE_TOUCH
        motor.vibrate(pulse, VibrationAttributes.createForUsage(usage))
    } else {
        val attributes = AudioAttributes.Builder()
            .setUsage(if (fromWidget) AudioAttributes.USAGE_NOTIFICATION else AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        motor.vibrate(pulse, attributes)
    }
}
