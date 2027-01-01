package io.github.aurelbec.potiwotah.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun UpdateBadge(modifier: Modifier = Modifier) {
    Spacer(
        modifier.size(11.dp)
            .background(Color(0xFFD8233E), CircleShape)
            .border(1.dp, Color.White, CircleShape)
            .semantics { contentDescription = "Mise à jour disponible" },
    )
}
