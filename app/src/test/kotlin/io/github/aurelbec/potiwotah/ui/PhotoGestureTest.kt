package io.github.aurelbec.potiwotah.ui

import io.github.aurelbec.potiwotah.domain.Appearance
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

    @Test fun championWinksOnlyAtThePeak() {
        val champion = MascotStage.CHAMPION.photoGesture()
        assertEquals((235..609).toList(), (0..champion.duration).filter { champion.poseAt(it) == 3 })
    }

    @Test fun mermaidWavesTwice() {
        val wave = MascotStage.MERMAID.photoGesture()
        assertEquals(listOf(315, 630), (1..wave.duration).filter { wave.poseAt(it) == 3 && wave.poseAt(it - 1) != 3 })
    }
}
