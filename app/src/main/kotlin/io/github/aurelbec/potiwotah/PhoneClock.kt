package io.github.aurelbec.potiwotah

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** L'horloge du téléphone. `Clock.systemDefaultZone()` garderait le fuseau du lancement de l'app. */
object PhoneClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()
    override fun withZone(zone: ZoneId): Clock = system(zone)
    override fun instant(): Instant = Instant.now()
}
