package io.github.aurelbec.potiwotah.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.StageThresholds
import io.github.aurelbec.potiwotah.ui.SingleLineValue
import io.github.aurelbec.potiwotah.ui.formatMl
import io.github.aurelbec.potiwotah.ui.formatNumber
import io.github.aurelbec.potiwotah.ui.home.BottleDrawing
import io.github.aurelbec.potiwotah.ui.picture
import io.github.aurelbec.potiwotah.ui.theme.Ink
import kotlin.math.roundToInt

private val thresholdSaver = listSaver<StageThresholds, Int>(
    save = { it.values() },
    restore = { StageThresholds.from(it) },
)

@Composable
internal fun ThresholdEntry(appearance: Appearance, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(painterResource(MascotStage.MERMAID.picture(appearance)), null, Modifier.size(48.dp))
            Column(Modifier.weight(1f)) {
                Text("Seuils des chats", style = MaterialTheme.typography.titleMedium)
                Text("Place tes chats sur le bidon", style = MaterialTheme.typography.bodySmall)
            }
            Text("›", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
internal fun StageThresholdDialog(
    today: DayProgress,
    appearance: Appearance,
    onDismiss: () -> Unit,
    onSave: (StageThresholds) -> Unit,
) {
    var draft by rememberSaveable(today.day, stateSaver = thresholdSaver) { mutableStateOf(today.thresholds) }
    var selected by rememberSaveable { mutableStateOf(MascotStage.PIRATE) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.widthIn(max = 480.dp).padding(10.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
        ) {
            BoxWithConstraints(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                val height = (maxHeight - 250.dp).coerceIn(300.dp, 460.dp)
                Column {
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        Text("Seuils des chats", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Fais glisser les quatre chats du milieu. Pour ajuster un seuil, touche le chat puis − ou +.",
                            modifier = Modifier.padding(vertical = 6.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        ThresholdBottle(
                            draft, appearance, selected, Modifier.fillMaxWidth().height(height),
                            onSelect = { selected = it },
                            onMove = { stage, value -> draft = draft.withPosition(stage, value) },
                        )
                        StageDetails(selected, today.goalMl, draft) { value ->
                            draft = draft.withPosition(selected, value)
                        }
                        Text(
                            "Ton objectif reste à ${formatMl(today.goalMl)}. Les jours passés gardent leurs seuils.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    HorizontalDivider()
                    Row(
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TextButton(onClick = { draft = StageThresholds.DEFAULT }, modifier = Modifier.weight(1f)) {
                            SingleLineValue("Par défaut", MaterialTheme.typography.labelLarge)
                        }
                        TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                            SingleLineValue("Annuler", MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { onSave(draft) }, modifier = Modifier.weight(1.45f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            SingleLineValue("Enregistrer", MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

private val bottleInset = 30.dp
private val markerHeight = 56.dp

@Composable
private fun ThresholdBottle(
    draft: StageThresholds,
    appearance: Appearance,
    active: MascotStage,
    modifier: Modifier,
    onSelect: (MascotStage) -> Unit,
    onMove: (MascotStage, Int) -> Unit,
) {
    BoxWithConstraints(modifier) {
        val track = maxHeight - bottleInset * 2
        val scale = with(LocalDensity.current) { ThresholdScale(draft, track.toPx(), (markerHeight + 6.dp).toPx()) }
        val link = MaterialTheme.colorScheme.onSurface
        BottleDrawing(
            level = scale.level(active), phase = 0f, bodyTop = bottleInset,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(.24f).height(maxHeight - bottleInset),
        )
        MascotStage.entries.forEach { stage ->
            val left = stage.ordinal % 2 == 1
            val selected = stage == active
            val movable = stage != MascotStage.CACTUS && stage != MascotStage.MERMAID
            val anchor = scale.portraitOffset(stage)
            Canvas(Modifier.fillMaxSize()) {
                val y = bottleInset.toPx()
                val height = track.toPx()
                val start = Offset(size.width * if (left) .34f else .66f, y + anchor)
                val end = Offset(size.width * if (left) .42f else .58f, y + height * (1f - scale.level(stage)))
                drawLine(link, start, end, 2.dp.toPx(), StrokeCap.Round)
                drawCircle(Ink, (if (selected) 7.dp else 5.dp).toPx(), end)
                drawCircle(if (selected) Color(0xFFFFDF72) else Color.White, (if (selected) 5.dp else 3.dp).toPx(), end)
            }

            // Garder les fractions de pourcent entre deux événements du doigt.
            var position by remember { mutableFloatStateOf(0f) }
            val drag = rememberDraggableState { delta ->
                position = scale.drag(position, delta, stage)
                onMove(stage, position.roundToInt())
            }
            val value = draft.percent(stage)?.let { "$it %" } ?: "> 100 %"
            Surface(
                modifier = Modifier.align(if (left) Alignment.TopStart else Alignment.TopEnd)
                    .offset { IntOffset(0, (anchor + (bottleInset - markerHeight / 2).toPx()).roundToInt()) }
                    .fillMaxWidth(.35f).height(markerHeight)
                    .draggable(
                        state = drag, orientation = Orientation.Vertical, enabled = movable,
                        onDragStarted = {
                            position = draft.position(stage).toFloat()
                            onSelect(stage)
                        },
                    )
                    .clickable(interactionSource = null, indication = null, role = Role.Button) { onSelect(stage) }
                    .semantics {
                        contentDescription = stage.label
                        stateDescription = if (selected) "$value, sélectionné" else value
                    },
                color = if (selected) Color(0xFFFFE38D) else MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = if (selected) Ink else link,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(2.dp, if (selected) Ink else MaterialTheme.colorScheme.outline),
            ) {
                val portraitSize = (maxWidth * .15f).coerceAtMost(46.dp)
                Row(
                    Modifier.padding(horizontal = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (left) Image(painterResource(stage.picture(appearance)), null, Modifier.size(portraitSize))
                    SingleLineValue(value, MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center), Modifier.weight(1f))
                    if (!left) Image(painterResource(stage.picture(appearance)), null, Modifier.size(portraitSize))
                }
            }
        }
    }
}

@Composable
private fun StageDetails(stage: MascotStage, goalMl: Int, thresholds: StageThresholds, change: (Int) -> Unit) {
    val value = thresholds.position(stage)
    val range = thresholds.range(stage)
    val first = thresholds.startMl(stage, goalMl)
    val next = MascotStage.entries.getOrNull(stage.ordinal + 1)
    val interval = if (next == null) "Dès ${formatMl(first)}"
        else "${formatNumber(first)} – ${formatMl(thresholds.startMl(next, goalMl) - 1)}"
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                enabled = value > range.first,
                onClick = { change(value - 1) },
                modifier = Modifier.semantics { contentDescription = "Avancer le passage au ${stage.label}" },
            ) { Text("−", style = MaterialTheme.typography.titleLarge) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                SingleLineValue(stage.label, MaterialTheme.typography.titleMedium)
                SingleLineValue(interval, MaterialTheme.typography.bodyMedium)
            }
            FilledTonalIconButton(
                enabled = value < range.last,
                onClick = { change(value + 1) },
                modifier = Modifier.semantics { contentDescription = "Retarder le passage au ${stage.label}" },
            ) { Text("+", style = MaterialTheme.typography.titleLarge) }
        }
    }
}
