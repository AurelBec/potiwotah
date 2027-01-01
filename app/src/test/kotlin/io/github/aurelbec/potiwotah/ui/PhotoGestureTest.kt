package io.github.aurelbec.potiwotah.ui

import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.CatStyle
import io.github.aurelbec.potiwotah.domain.MascotStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoGestureTest {
    @Test fun eachStageHasItsOwnGestureAndReturnsToRest() {
        assertTrue(Appearance().photoGestures)
        val gestures = MascotStage.entries.map { it.photoGesture() }
        assertEquals(gestures.size, gestures.map { it.drawable }.distinct().size)
        for (gesture in gestures) {
            val poses = (0..gesture.duration).map(gesture::poseAt)
            assertEquals(0, poses.first())
            assertEquals(0, poses.last())
            assertEquals(setOf(0, 1, 2, 3), poses.toSet())
            assertTrue(poses.zipWithNext().all { (a, b) -> kotlin.math.abs(a - b) <= 1 })
            assertEquals(gesture.offset(0, 0), gesture.offset(0, gesture.duration), 0f)
        }
    }

    @Test fun shadowTouchesVisibleFeetAcrossAllGestureSheets() {
        // Dernière ligne opaque de chaque pose sur les planches de 627 px, avant recalage.
        val feet = mapOf(
            MascotStage.CACTUS to listOf(585, 585, 585, 585),
            MascotStage.CAMEL to listOf(610, 610, 610, 610),
            MascotStage.PIRATE to listOf(606, 605, 605, 605),
            MascotStage.FISH to listOf(595, 595, 603, 602),
            MascotStage.CHAMPION to listOf(604, 604, 604, 604),
            MascotStage.MERMAID to listOf(601, 601, 602, 602),
        )
        for ((stage, rows) in feet) {
            for ((width, height) in listOf(220f to 300f, 340f to 225f)) {
                val scale = minOf(width / 480f, height / 640f)
                val shadow = stage.groundY(Appearance(), width, height)
                rows.forEachIndexed { pose, row ->
                    // Au sol, sans la composante de saut du pirate et du champion.
                    val y = height / 2 + (row - 627f / 2 + stage.photoGesture().offset(pose, 0)) * scale
                    assertEquals("$stage pose $pose", y, shadow, 4f)
                }
            }
        }
    }

    @Test fun mermaidUsesTheMarginOfTheDisplayedPicture() {
        val stage = MascotStage.MERMAID
        assertEquals(626f, stage.groundY(Appearance(animations = false), 480f, 640f), 1f)
        assertEquals(626f, stage.groundY(Appearance(photoGestures = false), 480f, 640f), 1f)
        assertEquals(519f, stage.groundY(Appearance(catStyle = CatStyle.GINGER), 440f, 560f), 1f)
    }

    @Test fun championWinksOnlyAtThePeak() {
        val champion = MascotStage.CHAMPION.photoGesture()
        assertEquals((235..609).toList(), (0..champion.duration).filter { champion.poseAt(it) == 3 })
    }

    @Test fun mermaidWavesTwice() {
        val wave = MascotStage.MERMAID.photoGesture()
        assertEquals(listOf(315, 630), (1..wave.duration).filter { wave.poseAt(it) == 3 && wave.poseAt(it - 1) != 3 })
    }
}
