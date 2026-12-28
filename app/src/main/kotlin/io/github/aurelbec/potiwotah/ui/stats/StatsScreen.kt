@file:OptIn(ExperimentalCoroutinesApi::class, ExperimentalLayoutApi::class)

package io.github.aurelbec.potiwotah.ui.stats

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.DayDetail
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.HydrationStats
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.MonthSummary
import io.github.aurelbec.potiwotah.ui.Chevron
import io.github.aurelbec.potiwotah.ui.PotiCard
import io.github.aurelbec.potiwotah.ui.Potichat
import io.github.aurelbec.potiwotah.ui.SectionTitle
import io.github.aurelbec.potiwotah.ui.SingleLineValue
import io.github.aurelbec.potiwotah.ui.art
import io.github.aurelbec.potiwotah.ui.formatHour
import io.github.aurelbec.potiwotah.ui.formatLongDate
import io.github.aurelbec.potiwotah.ui.formatMl
import io.github.aurelbec.potiwotah.ui.formatNumber
import io.github.aurelbec.potiwotah.ui.picture
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class StatsUiState(
    val today: LocalDate,
    val firstDay: LocalDate?,
    val stats: HydrationStats,
    /** Les journées du mois affiché, du 1er à aujourd'hui au plus tard. */
    val monthDays: List<DayProgress>,
    val summary: MonthSummary,
    val detail: DayDetail,
) {
    val month: YearMonth get() = YearMonth.from(monthDays.first().day)
    val canGoBack: Boolean get() = firstDay != null && month > YearMonth.from(firstDay)
    val canGoForward: Boolean get() = month < YearMonth.from(today)
}

class StatsViewModel(private val repository: HydrationRepository, private val clock: Clock) : ViewModel() {
    // null suit le mois courant, y compris si l’appli reste ouverte au changement de mois.
    private val month = MutableStateFlow<YearMonth?>(null)
    private val selected = MutableStateFlow<LocalDate?>(null)

    val state: StateFlow<StatsUiState?> = combine(
        repository.observeHistory(),
        month,
        selected.flatMapLatest { it?.let(repository::observeDay) ?: repository.observeTodayDetail() },
    ) { days, requested, detail ->
        val today = days.last().day
        val firstDay = days.firstOrNull { it.totalMl > 0 }?.day
        val current = YearMonth.from(today)
        val shown = (requested ?: current).coerceIn(YearMonth.from(days.first().day), current)
        val monthDays = days.filter { YearMonth.from(it.day) == shown }
        StatsUiState(
            today, firstDay, HydrationStats.of(days, today), monthDays,
            MonthSummary.of(monthDays, today, firstDay), detail,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun select(day: LocalDate) {
        if (day <= LocalDate.now(clock)) selected.value = day
    }

    fun previousMonth() = moveMonth(-1)

    fun nextMonth() = moveMonth(1)

    /** L'heure actuelle, pour situer « maintenant » sur la courbe d'aujourd'hui. */
    fun now(): LocalTime = LocalTime.now(clock)

    private fun moveMonth(delta: Long) {
        val ui = state.value ?: return
        val target = ui.month.plusMonths(delta)
        val current = YearMonth.from(ui.today)
        if (target > current) return
        month.value = target.takeUnless { it == current }
        selected.value = if (target == current) null else target.atEndOfMonth()
    }
}

/** [bottomInset] laisse la fin de la page défiler au-dessus de la mer et des onglets. */
@Composable
fun StatsScreen(viewModel: StatsViewModel, appearance: Appearance, bottomInset: Dp) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    state?.let { current ->
        var detailDay by remember { mutableStateOf<String?>(null) }
        BackHandler(enabled = detailDay != null) { detailDay = null }
        if (detailDay != null) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).padding(bottom = bottomInset)) {
                TextButton(onClick = { detailDay = null }) {
                    Chevron(back = true)
                    Text("Calendrier")
                }
                if (current.detail.progress.day.toString() == detailDay) {
                    DayCard(current.detail, current.detail.progress.day == current.today, viewModel.now(), appearance)
                }
            }
        } else StatsContent(
            state = current,
            onSelect = { viewModel.select(it); detailDay = it.toString() },
            onPrevious = viewModel::previousMonth,
            onNext = viewModel::nextMonth,
            bottomInset = bottomInset,
        )
    }
}

private val MonthFormat = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.FRENCH)

@Composable
private fun StatsContent(
    state: StatsUiState,
    onSelect: (LocalDate) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    bottomInset: Dp,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        io.github.aurelbec.potiwotah.ui.SceneryTitle("Statistiques")
        KpiRow(state.stats)
        PotiCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonthArrow(true, "Mois précédent", enabled = state.canGoBack, onClick = onPrevious)
                Text(
                    state.month.format(MonthFormat).replaceFirstChar { it.titlecase(Locale.FRENCH) },
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                MonthArrow(false, "Mois suivant", enabled = state.canGoForward, onClick = onNext)
            }
            Spacer(Modifier.height(8.dp))
            Calendar(state, onSelect)
        }

        MonthSummaryCard(state.summary)
    }
}

@Composable
private fun KpiRow(stats: HydrationStats) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Kpi(R.drawable.icon_flame, "${stats.streakDays} j", "Série en cours", colors.tertiaryContainer, Modifier.weight(1f))
        Kpi(R.drawable.icon_target, "${stats.successRatePercent} %", "Réussite, 30 j", colors.secondaryContainer, Modifier.weight(1f))
        Kpi(R.drawable.icon_drop, formatMl(stats.averageMl), "Moyenne, 30 j", colors.primaryContainer, Modifier.weight(1f))
    }
}

@Composable
private fun Kpi(icon: Int, value: String, label: String, color: Color, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(18.dp), color = color, contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val stacked = maxWidth < 90.dp * LocalDensity.current.fontScale
                if (stacked) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(painterResource(icon), null, Modifier.size(24.dp))
                        SingleLineValue(value, MaterialTheme.typography.titleMedium)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Image(painterResource(icon), null, Modifier.size(24.dp))
                        SingleLineValue(value, MaterialTheme.typography.titleMedium)
                    }
                }
            }
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun MonthArrow(back: Boolean, description: String, enabled: Boolean, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Chevron(back)
    }
}

/** Le calendrier du mois : chaque jour suivi montre son potichat dans un anneau de progression. */
@Composable
private fun Calendar(state: StatsUiState, onSelect: (LocalDate) -> Unit) {
    val month = state.month
    val byDay = state.monthDays.associateBy { it.day }
    val lead = month.atDay(1).dayOfWeek.value - 1
    val cells: List<LocalDate?> = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    Row {
        listOf("L", "M", "M", "J", "V", "S", "D").forEach {
            Text(
                it,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    cells.chunked(7).forEach { week ->
        Row(Modifier.padding(top = 2.dp)) {
            week.forEach { day ->
                val tracked = day == state.today || (day != null && !day.isAfter(state.today) &&
                    state.firstDay != null && !day.isBefore(state.firstDay))
                DayCell(
                    day = day,
                    progress = day?.let(byDay::get)?.takeIf { tracked },
                    isToday = day == state.today,
                    isSelected = day == state.detail.progress.day,
                    onClick = { day?.let(onSelect) },
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

private val ProgressBlue = Color(0xFF159FDF)
private val GoalGreen = Color(0xFF04AD85)

private fun ringColor(stage: MascotStage, reached: Boolean): Color = when {
    !reached -> ProgressBlue
    stage == MascotStage.MERMAID -> Color(0xFF9964DF)
    else -> GoalGreen
}

@Composable
private fun DayCell(
    day: LocalDate?,
    progress: DayProgress?,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (day == null) {
        Spacer(modifier)
        return
    }
    val shape = RoundedCornerShape(12.dp)
    val track = MaterialTheme.colorScheme.outlineVariant
    val ring = progress?.let { ringColor(it.stage, it.goalReached) } ?: Color.Transparent
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (isToday) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
            .border(2.dp, if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent, shape)
            .clickable(enabled = progress != null, onClick = onClick)
            .semantics {
                contentDescription = formatLongDate(day) +
                    (progress?.let { if (it.totalMl == 0) ", sans prise enregistrée" else " : ${formatNumber(it.totalMl)} ml, ${it.stage.label}" } ?: "")
                selected = isSelected
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(40.dp)) {
                val width = 4.dp.toPx()
                val inset = Offset(width / 2, width / 2)
                val arcSize = Size(size.width - width, size.height - width)
                drawArc(track, 0f, 360f, useCenter = false, topLeft = inset, size = arcSize, style = Stroke(width))
                if (progress != null) {
                    drawArc(
                        color = ring,
                        startAngle = -90f,
                        sweepAngle = 360f * progress.fraction.coerceIn(0f, 1f),
                        useCenter = false,
                        topLeft = inset,
                        size = arcSize,
                        style = Stroke(width, cap = StrokeCap.Round),
                    )
                }
            }
            if (progress != null && progress.totalMl > 0) Image(painterResource(progress.stage.art.badge), null, Modifier.size(21.dp))
        }
        Text(
            "${day.dayOfMonth}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (progress != null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline,
        )
    }
}

/** La fiche du jour : son évolution, ses contenants, et chaque prise avec son heure. */
@Composable
private fun DayCard(detail: DayDetail, isToday: Boolean, now: LocalTime, appearance: Appearance) {
    val progress = detail.progress
    PotiCard {
        SectionTitle(formatLongDate(progress.day) + if (isToday) " · aujourd’hui" else "")
        Row(
            Modifier.padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (progress.totalMl > 0) Potichat(progress.stage, appearance, Modifier.size(74.dp))
            Column(Modifier.weight(1f)) {
                if (progress.totalMl > 0) Text("${progress.stage.label} · ${progress.percent} %", style = MaterialTheme.typography.titleSmall)
                SingleLineValue(formatMl(progress.totalMl), MaterialTheme.typography.titleLarge)
                Text("sur ${formatMl(progress.goalMl)}", style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (detail.intakes.isEmpty()) {
            Text(
                if (isToday) "Aucune prise pour l'instant." else "Aucune prise ce jour-là.",
                modifier = Modifier.padding(top = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@PotiCard
        }
        SectionTitle("Volume cumulé", Modifier.padding(top = 12.dp))
        DayChart(detail, now = now.takeIf { isToday }, modifier = Modifier.padding(top = 12.dp))
        FlowRow(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            detail.countByVessel.forEach { (vessel, count) ->
                val name = when {
                    vessel == null -> if (count > 1) "autres quantités" else "autre quantité"
                    count > 1 -> vessel.plural
                    else -> vessel.label.lowercase(Locale.FRENCH)
                }
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(
                        Modifier.padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Image(painterResource(vessel?.picture ?: R.drawable.icon_drop), null, Modifier.size(22.dp))
                        Text("$count $name", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            val density = LocalDensity.current
            val stacked = maxWidth < 296.dp * density.fontScale
            val timeStyle = MaterialTheme.typography.bodyLarge
            val measurer = rememberTextMeasurer()
            val rows = detail.chronological.asReversed().map { it to formatHour(it.time) }
            // Une heure ronde et une heure avec minutes partagent la même colonne.
            val timeWidth = if (stacked) 0.dp else with(density) {
                rows.maxOf { (_, time) -> measurer.measure(time, timeStyle).size.width }.toDp()
            }
            Column {
                rows.forEachIndexed { index, (intake, time) ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val label = intake.vessel?.label ?: "Autre quantité"
                        Image(painterResource(intake.vessel?.picture ?: R.drawable.icon_drop), null, Modifier.size(30.dp))
                        if (stacked) {
                            Column(Modifier.weight(1f)) {
                                SingleLineValue(time, MaterialTheme.typography.bodyMedium)
                                Text(label, style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            Text(
                                time, Modifier.width(timeWidth), style = timeStyle, softWrap = false,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(label, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        }
                        SingleLineValue("+${formatMl(intake.amountMl)}", MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End), Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** L'évolution de la journée : le total cumulé de 0 h à 24 h, contre la ligne d'objectif. */
@Composable
private fun DayChart(detail: DayDetail, now: LocalTime?, modifier: Modifier = Modifier) {
    val line = ProgressBlue
    val dot = MaterialTheme.colorScheme.surface
    val axis = MaterialTheme.colorScheme.outlineVariant
    val goalColor = MaterialTheme.colorScheme.secondary
    val nowColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold,
    )
    val goalStyle = labelStyle.copy(color = goalColor, fontWeight = FontWeight.ExtraBold)
    val measurer = rememberTextMeasurer()
    val goalMl = detail.progress.goalMl
    val points = detail.cumulative
    val totalMl = detail.progress.totalMl

    Canvas(
        modifier
            .fillMaxWidth()
            .height(172.dp)
            .semantics { contentDescription = "Évolution de la journée : ${formatNumber(totalMl)} ml sur ${formatNumber(goalMl)}" },
    ) {
        val start = 0f
        val end = 24 * 60f
        val top = 14.dp.toPx()
        val bottom = size.height - 20.dp.toPx()
        val yMax = maxOf(goalMl * 1.18f, totalMl * 1.08f, 1f)
        fun x(minutes: Float) = (minutes.coerceIn(start, end) - start) / (end - start) * size.width
        fun y(ml: Int) = bottom - ml / yMax * (bottom - top)
        fun minutes(time: LocalTime) = time.hour * 60f + time.minute

        drawLine(axis, Offset(0f, bottom), Offset(size.width, bottom), strokeWidth = 1.5.dp.toPx())
        val goalY = y(goalMl)
        drawLine(
            GoalGreen,
            Offset(0f, goalY),
            Offset(size.width, goalY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
        )
        val goalLabel = measurer.measure("Objectif ${formatMl(goalMl)}", goalStyle)
        drawText(goalLabel, topLeft = Offset(0f, goalY - goalLabel.size.height - 2.dp.toPx()))

        val endX = x(now?.let(::minutes) ?: end)
        val step = Path().apply {
            moveTo(x(start), bottom)
            var previousY = bottom
            points.forEach { (time, cumulated) ->
                lineTo(x(minutes(time)), previousY)
                previousY = y(cumulated)
                lineTo(x(minutes(time)), previousY)
            }
            lineTo(endX, previousY)
        }
        val fill = Path().apply {
            addPath(step)
            lineTo(endX, bottom)
            close()
        }
        drawPath(
            fill, Brush.verticalGradient(
                listOf(line.copy(alpha = .30f), line.copy(alpha = .05f)), startY = top, endY = bottom,
            ),
        )
        drawPath(step, line, style = Stroke(width = 2.5.dp.toPx()))
        points.forEach { (time, cumulated) ->
            val center = Offset(x(minutes(time)), y(cumulated))
            drawCircle(dot, radius = 4.dp.toPx(), center = center)
            drawCircle(line, radius = 4.dp.toPx(), center = center, style = Stroke(width = 2.dp.toPx()))
        }
        if (now != null) {
            drawLine(
                nowColor,
                Offset(endX, top),
                Offset(endX, bottom),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx())),
            )
        }
        listOf(0, 6, 12, 18, 24).forEach { hour ->
            val label = measurer.measure("$hour h", labelStyle)
            val left = when (hour) {
                0 -> 0f
                24 -> size.width - label.size.width
                else -> x(hour * 60f) - label.size.width / 2f
            }
            drawText(label, topLeft = Offset(left, size.height - label.size.height))
        }
    }
}

@Composable
private fun MonthSummaryCard(summary: MonthSummary) {
    PotiCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Bilan du mois", Modifier.weight(1f))
            Text(
                "${summary.trackedDays} jour${if (summary.trackedDays > 1) "s" else ""} ${if (summary.trackedDays > 1) "actifs" else "actif"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (summary.trackedDays == 0) {
            Text(
                "Le bilan se met à jour dès la première prise du mois.",
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@PotiCard
        }
        Row(Modifier.padding(top = 8.dp)) {
            BigFigure("${summary.reachedDays} / ${summary.trackedDays}", "jours à l'objectif", Modifier.weight(1f))
            BigFigure("${summary.bestStreak} j", "meilleure série", Modifier.weight(1f))
            BigFigure(formatMl(summary.averageMl), "en moyenne par jour", Modifier.weight(1f))
        }
        val most = summary.daysByStage.values.maxOrNull() ?: 1
        val countWidth = with(LocalDensity.current) { 36.sp.toDp() }
        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MascotStage.entries.forEach { stage ->
                val count = summary.daysByStage[stage] ?: return@forEach
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(painterResource(stage.art.badge), null, Modifier.size(24.dp))
                    Text(stage.label, Modifier.weight(1.3f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Box(
                        Modifier
                            .weight(1f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        // Un même stade peut apparaître des deux côtés de l’objectif.
                        val reached = summary.reachedByStage[stage] ?: 0
                        Row(
                            Modifier.fillMaxHeight().fillMaxWidth(count / most.toFloat())
                                .clip(RoundedCornerShape(6.dp)),
                        ) {
                            if (reached < count) {
                                Spacer(Modifier.weight((count - reached).toFloat()).fillMaxHeight()
                                    .background(ringColor(stage, reached = false)))
                            }
                            if (reached > 0) {
                                Spacer(Modifier.weight(reached.toFloat()).fillMaxHeight()
                                    .background(ringColor(stage, reached = true)))
                            }
                        }
                    }
                    Text(
                        "$count j", modifier = Modifier.width(countWidth), softWrap = false,
                        textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun BigFigure(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        SingleLineValue(value, MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
