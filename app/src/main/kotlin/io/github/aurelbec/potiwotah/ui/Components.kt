package io.github.aurelbec.potiwotah.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// Les briques communes aux 3 onglets (docs/ARCHITECTURE.md, « Écrans retenus ») : cartes arrondies,
// titres de section et la mise en forme des quantités, heures et dates.

private val Grouping = NumberFormat.getIntegerInstance(Locale.FRANCE)
private val LongDate = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)

/** 1500 → « 1 500 ». */
fun formatNumber(value: Int): String = synchronized(Grouping) { Grouping.format(value) }

/** 1500 → « 1 500 ml », sans retour à la ligne avant l'unité. */
fun formatMl(value: Int): String = "${formatNumber(value)} ml"

/** 10:30 → « 10 h 30 », 10:00 → « 10 h ». */
fun formatHour(time: LocalTime): String =
    if (time.minute == 0) "${time.hour}\u00a0h" else "${time.hour}\u00a0h\u00a0${time.minute.toString().padStart(2, '0')}"

/** « Lundi 7 décembre ». */
fun formatLongDate(day: LocalDate): String =
    day.format(LongDate).replaceFirstChar { it.titlecase(Locale.FRENCH) }

/** La carte de base des écrans : coins de 20 dp, fond de surface, fin contour. */
@Composable
fun PotiCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = color,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

/** Le titre d'une section ou d'une carte. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
}

/** Les valeurs courtes restent entières même dans les colonnes du bilan. */
@Composable
fun SingleLineValue(value: String, style: TextStyle, modifier: Modifier = Modifier) {
    BasicText(
        text = value,
        modifier = modifier,
        style = style.copy(color = if (style.color == Color.Unspecified) LocalContentColor.current else style.color, fontWeight = FontWeight.ExtraBold),
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = style.fontSize),
    )
}

@Composable
fun Chevron(back: Boolean = false) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(18.dp)) {
        val dx = size.width * if (back) -.16f else .16f
        // Un seul tracé pour appliquer la transparence une seule fois à la pointe.
        val chevron = Path().apply {
            moveTo(center.x - dx, size.height * .2f)
            lineTo(center.x + dx, center.y)
            lineTo(center.x - dx, size.height * .8f)
        }
        drawPath(
            chevron, color,
            style = Stroke(width = size.width * .15f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
