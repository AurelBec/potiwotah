package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DayDetailTest {
    private val day = LocalDate.of(2026, 12, 7)

    private fun intake(hour: Int, amountMl: Int, vessel: Vessel?) =
        Intake(id = hour.toLong(), day = day, time = LocalTime.of(hour, 0), amountMl = amountMl, vessel = vessel)

    private val detail = DayDetail(
        progress = DayProgress(day, 1100, 1500),
        intakes = listOf(intake(14, 250, Vessel.CUP), intake(8, 250, Vessel.CUP), intake(11, 500, Vessel.FLASK), intake(16, 100, null)),
    )

    @Test
    fun `l'evolution cumule les prises dans l'ordre de la journee`() {
        assertEquals(
            listOf(LocalTime.of(8, 0) to 250, LocalTime.of(11, 0) to 750, LocalTime.of(14, 0) to 1000, LocalTime.of(16, 0) to 1100),
            detail.cumulative,
        )
    }

    @Test
    fun `les contenants du plus grand au plus petit, les inconnus a la fin`() {
        assertEquals(listOf(Vessel.FLASK to 1, Vessel.CUP to 2, null to 1), detail.countByVessel)
    }

    @Test
    fun `l'export donne une ligne par prise, triee`() {
        val csv = HistoryCsv.format(detail.intakes).lines()
        assertEquals(HistoryCsv.HEADER, csv[0])
        assertEquals("2026-12-07,08:00,250,Tasse", csv[1])
        assertEquals("2026-12-07,16:00,100,", csv[4])
    }
}
