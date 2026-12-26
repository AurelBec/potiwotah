package io.github.aurelbec.potiwotah.ui

import io.github.aurelbec.potiwotah.domain.MascotStage
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoFaceTest {
    @Test fun layersStayWithinEachPortrait() {
        for (stage in MascotStage.entries) {
            val face = stage.photoFace()
            for (area in listOf(face.eyes, face.mouth)) {
                assertTrue(stage.name, area.width > 0 && area.height > 0)
                assertTrue(stage.name, area.x >= 0 && area.x + area.width <= 480)
                assertTrue(stage.name, area.y >= 0 && area.y + area.height <= 640)
            }
            assertTrue(stage.name, face.eyes.y < face.mouth.y)
        }
    }
}
