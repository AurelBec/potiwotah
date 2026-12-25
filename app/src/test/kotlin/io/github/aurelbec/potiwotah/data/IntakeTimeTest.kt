package io.github.aurelbec.potiwotah.data

import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class IntakeTimeTest {
    @Test
    fun `une prise garde son heure locale apres un voyage`() {
        for ((id, month) in listOf("Asia/Tokyo" to 12, "Europe/Paris" to 12, "Europe/Paris" to 7)) {
            val taken = ZonedDateTime.of(2026, month, 7, 7, 15, 0, 0, ZoneId.of(id))
            val timestamp = taken.toInstant().toEpochMilli()
            val row = IntakeEntity(
                timestamp = timestamp, day = "2026-12-07", amountMl = 250,
                offsetSeconds = taken.zone.offsetSecondsAt(timestamp),
            )
            assertEquals(LocalTime.of(7, 15), row.toDomain().time)
        }
    }
}
