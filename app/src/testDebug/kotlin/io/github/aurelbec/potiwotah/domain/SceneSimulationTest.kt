package io.github.aurelbec.potiwotah.domain

import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test

class SceneSimulationTest {
    private val christmas = LocalDateTime.of(2026, 12, 25, 16, 45)

    @Test fun independentChoices() {
        val current = AmbienceSettings().resolve(christmas).scenery!!
        assertEquals(current, SceneSimulation.Automatic.applyTo(current))
        assertEquals(current.copy(minute = 720), SceneSimulation(SceneTheme.AUTO, SceneTime.NOON).applyTo(current))
        val summer = SceneSimulation(SceneTheme.SUMMER, SceneTime.AUTO).applyTo(current)
        assertEquals(Ambience(Season.SUMMER, 1005, null), summer)
        val dusk = SceneSimulation(SceneTheme.BASTILLE_DAY, SceneTime.DUSK).applyTo(current)
        assertEquals(Ambience(Season.SUMMER, Season.SUMMER.sunset - 20, Celebration.BASTILLE_DAY), dusk)
    }

    @Test fun simulationRespectsDestinationsAndResets() {
        val simulation = SceneSimulation(SceneTheme.HALLOWEEN, SceneTime.NIGHT)
        val settings = AmbienceSettings(cats = false, simulation = simulation)
        val result = settings.resolve(christmas)
        assertNull(result.cats)
        assertEquals(Celebration.HALLOWEEN, result.scenery?.celebration)
        assertTrue(result.scenery!!.night)
        assertEquals(Celebration.CHRISTMAS, settings.copy(simulation = SceneSimulation.Automatic).resolve(christmas).scenery?.celebration)
    }

    @Test fun storedChoices() {
        assertNull(SceneSimulation.Automatic.stored)
        assertEquals(SceneSimulation.Automatic, SceneSimulation.fromStored("invalide"))
        for (theme in SceneTheme.entries) for (time in SceneTime.entries) {
            val value = SceneSimulation(theme, time)
            assertEquals(value, SceneSimulation.fromStored(value.stored))
        }
    }
}
