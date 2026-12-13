package io.github.aurelbec.potiwotah.preferences

import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.StageThresholds
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThresholdPreferencesTest {
    @Test
    fun `le stockage conserve les cinq seuils et leur date`() {
        val day = LocalDate.of(2026, 12, 13)
        val custom = StageThresholds.DEFAULT.withPosition(MascotStage.FISH, 61)
        assertEquals(day to custom, decodeThresholds(encodeThresholds(day, custom)))
    }

    @Test
    fun `une preference incomplete ou invalide est ignoree`() {
        assertNull(decodeThresholds("2026-12-13:20,40"))
        assertNull(decodeThresholds("2026-12-13:20,40,50,45,100"))
        assertNull(decodeThresholds("2026-12-13:20,40,50,60,x"))
        assertNull(decodeThresholds("invalide:20,40,50,60,100"))
    }
}
