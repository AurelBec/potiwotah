package io.github.aurelbec.potiwotah

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneClockTest {
    @Test
    fun `l'horloge suit un changement de fuseau sans redemarrer l'app`() {
        val before = TimeZone.getDefault()
        try {
            for (id in listOf("Europe/Paris", "America/New_York")) {
                TimeZone.setDefault(TimeZone.getTimeZone(id))
                assertEquals(ZoneId.of(id), PhoneClock.zone)
                val gap = ChronoUnit.SECONDS.between(LocalDateTime.now(ZoneId.of(id)), LocalDateTime.now(PhoneClock))
                assertEquals(0, gap)
            }
        } finally {
            TimeZone.setDefault(before)
        }
    }
}
