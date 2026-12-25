package io.github.aurelbec.potiwotah.ui.settings

import androidx.compose.runtime.Composable
import io.github.aurelbec.potiwotah.domain.Ambience

@Composable
internal fun ScenePreview(current: Ambience, animate: Boolean) {
    SceneBanner(current, animate)
}
