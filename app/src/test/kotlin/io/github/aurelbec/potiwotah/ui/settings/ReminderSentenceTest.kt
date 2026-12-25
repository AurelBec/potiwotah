package io.github.aurelbec.potiwotah.ui.settings

import io.github.aurelbec.potiwotah.domain.ReminderMode
import io.github.aurelbec.potiwotah.domain.ReminderSchedule
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSentenceTest {
    @Test
    fun `le sommaire n'annonce que des rappels qui sonneront`() {
        val active = ReminderSchedule(enabled = true)
        assertTrue(reminderSentence(active).startsWith("Un rappel toutes les"))
        assertEquals("Aucun rappel programmé", reminderSentence(active.copy(intervalStart = LocalTime.of(22, 0), intervalEnd = LocalTime.of(8, 0))))
        assertEquals("Aucun rappel programmé", reminderSentence(active.copy(days = emptySet())))
        assertEquals("Aucune heure de rappel choisie", reminderSentence(active.copy(mode = ReminderMode.CUSTOM)))
        assertEquals("Un rappel 2 h après chaque prise, de 10 h à 18 h", reminderSentence(active.copy(mode = ReminderMode.INTAKE)).replace('\u00a0', ' '))
        assertEquals("Rappels coupés", reminderSentence(ReminderSchedule()))
    }
}
