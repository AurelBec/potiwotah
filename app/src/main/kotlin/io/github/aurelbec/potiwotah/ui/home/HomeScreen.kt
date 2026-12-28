package io.github.aurelbec.potiwotah.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.viewModelScope
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.HydrationStats
import io.github.aurelbec.potiwotah.domain.Moment
import io.github.aurelbec.potiwotah.domain.PhraseBook
import io.github.aurelbec.potiwotah.domain.QuickAdd
import io.github.aurelbec.potiwotah.domain.Vessel
import io.github.aurelbec.potiwotah.preferences.UserPreferences
import io.github.aurelbec.potiwotah.ui.AnimatedCat
import io.github.aurelbec.potiwotah.ui.SingleLineValue
import io.github.aurelbec.potiwotah.ui.formatMl
import io.github.aurelbec.potiwotah.ui.formatNumber
import io.github.aurelbec.potiwotah.ui.picture
import io.github.aurelbec.potiwotah.ui.theme.Ink
import io.github.aurelbec.potiwotah.ui.theme.inkOn
import io.github.aurelbec.potiwotah.ui.theme.isDark
import io.github.aurelbec.potiwotah.ui.theme.skyColor
import io.github.aurelbec.potiwotah.ui.LivingSky
import io.github.aurelbec.potiwotah.ui.LocalAmbiences
import io.github.aurelbec.potiwotah.ui.Scenery
import io.github.aurelbec.potiwotah.ui.Sea
import io.github.aurelbec.potiwotah.ui.Tide
import io.github.aurelbec.potiwotah.ui.landscape
import io.github.aurelbec.potiwotah.ui.vibrateForIntake
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val today: DayProgress,
    val streakDays: Int,
    val quickAdd: QuickAdd,
    val appearance: Appearance,
    val phrases: PhraseBook,
)

class HomeViewModel(
    private val repository: HydrationRepository,
    preferences: UserPreferences,
) : ViewModel() {
    val state: StateFlow<HomeUiState?> = combine(
        repository.observeHistory(),
        preferences.quickAdd,
        preferences.appearance,
        preferences.phrases,
    ) { days, quickAdd, appearance, phrases ->
        val today = days.last()
        HomeUiState(today, HydrationStats.of(days, today.day).streakDays, quickAdd, appearance, phrases)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // Une réaction ne vaut que pour la progression qui l'a déclenchée.
    private val reaction = MutableStateFlow<Pair<DayProgress, Moment>?>(null)
    val feedback: StateFlow<Pair<DayProgress, Moment>?> = reaction
    private var timeout: Job? = null

    private fun react(progress: DayProgress, moment: Moment) {
        timeout?.cancel()
        reaction.value = progress to moment
        timeout = viewModelScope.launch {
            delay(if (moment == Moment.UNDO) 3_000L else 4_000L)
            reaction.value = null
        }
    }

    fun dismissFeedback() {
        timeout?.cancel()
        reaction.value = null
    }

    fun add(vessel: Vessel, amountMl: Int) {
        viewModelScope.launch {
            val progress = repository.addIntake(amountMl, vessel)
            react(progress, Moment.INTAKE)
        }
    }

    fun undo() {
        viewModelScope.launch {
            react(repository.undoLastIntake(), Moment.UNDO)
        }
    }
}

/** [bottomInset] est la place des onglets. [tide] porte la mer, derrière les commandes. */
@Composable
internal fun HomeScreen(viewModel: HomeViewModel, bottomInset: Dp, tide: Tide) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val context = LocalContext.current
    val current = state ?: return
    val stage = current.today.stage
    val book = current.phrases
    val themes = LocalAmbiences.current.phraseThemes
    val moment = feedback?.takeIf { it.first == current.today }?.second
    val reply = remember(current.today, book, moment, themes) {
        moment?.let { book.pick(it, stage, themes) }
    }
    var greeting by remember(stage, book, themes) { mutableStateOf(book.nextHome(stage, null, themes)) }
    var taps by remember { mutableIntStateOf(0) }
    val nextGreeting = {
        viewModel.dismissFeedback()
        taps++
        greeting = book.nextHome(stage, greeting, themes)
    }
    LaunchedEffect(lifecycle, taps, current.today, book, moment, themes, current.appearance.encouragements) {
        if (lifecycle != Lifecycle.State.RESUMED || !current.appearance.encouragements) return@LaunchedEffect
        if (reply != null) {
            // Préparer la prochaine phrase pendant que la réaction est visible.
            greeting = book.nextHome(stage, greeting, themes)
        } else if (book.choices(Moment.HOME, stage, themes).size > 1) {
            while (true) {
                delay(30_000L)
                greeting = book.nextHome(stage, greeting, themes)
            }
        }
    }
    val wanted = (reply ?: greeting)?.let(current.appearance::personalize)
    var bubble by remember { mutableStateOf(wanted) }
    // Le total et la réaction arrivent séparément : attendre les deux évite une phrase d'accueil entre eux.
    LaunchedEffect(wanted) {
        delay(100L)
        bubble = wanted
    }
    var reaction by remember { mutableIntStateOf(0) }
    val add: (Vessel) -> Unit = { vessel ->
        if (current.appearance.haptics) context.vibrateForIntake()
        reaction++
        viewModel.add(vessel, current.quickAdd.amountOf(vessel))
    }

    val shore = LocalAmbiences.current.scenery?.landscape()?.shore
    val background = shore?.let { Color(it) } ?: MaterialTheme.colorScheme.background
    Box(Modifier.fillMaxSize().background(background)) {
        Sea(tide, beach = true, Modifier.matchParentSize())
        BoxWithConstraints(Modifier.fillMaxSize().padding(bottom = bottomInset)) {
            // Le décor s’adapte à la place laissée par les commandes et la taille de police.
            val compact = maxHeight < 550.dp || LocalDensity.current.fontScale > 1.3f
            if (maxWidth > maxHeight && maxWidth >= 540.dp) {
                // Le chat est à côté des contenants : la mer reste au niveau des onglets pour ne pas le couvrir.
                val low = with(LocalDensity.current) { bottomInset.toPx() }
                SideEffect { tide.home = low }
                Row(Modifier.fillMaxSize().padding(bottom = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        HomeHeader(current)
                        HomeScene(current, bubble, reaction, Modifier.weight(1f), nextGreeting)
                    }
                    Controls(current, add, viewModel::undo, tide, compact = true, modifier = Modifier.weight(1f))
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    HomeHeader(current)
                    HomeScene(current, bubble, reaction, Modifier.weight(1f), nextGreeting)
                    Controls(
                        current, add, viewModel::undo, tide, compact, Modifier.fillMaxWidth(),
                        onVesselsPlaced = { tide.home = it },
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(state: HomeUiState) {
    val palette = LocalAmbiences.current.scenery?.landscape()
    val sky = palette?.let { Color(it.sky) } ?: skyColor(isDark(state.appearance.theme))
    val titleColor = when (palette?.lightText) {
        true -> Color.White
        false -> Ink
        null -> MaterialTheme.colorScheme.onBackground
    }
    val titleHeight = with(LocalDensity.current) { 36.sp.toDp().coerceAtLeast(34.dp) }
    Row(
        Modifier.fillMaxWidth().background(sky).padding(horizontal = 16.dp, vertical = 10.dp).height(titleHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.icon_drop), null, Modifier.size(32.dp))
        SingleLineValue("Potiwotah", MaterialTheme.typography.headlineMedium.copy(color = titleColor), Modifier.weight(1f))
        if (state.streakDays > 0) {
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.tertiaryContainer) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.icon_flame), "Série en cours", Modifier.size(22.dp))
                    SingleLineValue(" ${state.streakDays} j", MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun HomeScene(state: HomeUiState, bubble: String?, reaction: Int, modifier: Modifier, onTap: () -> Unit) {
    val dark = isDark(state.appearance.theme)
    val today = state.today
    Box(modifier.fillMaxWidth().background(skyColor(dark))) {
        val scene = LocalAmbiences.current.scenery
        if (scene != null) {
            Scenery(scene, state.appearance.ambience.living, Modifier.matchParentSize())
        } else {
            // La mer classique a un ciel transparent : nuages et étoiles passent derrière elle.
            if (state.appearance.ambience.living) LivingSky(dark, Modifier.matchParentSize())
            Image(
                painterResource(if (dark) R.drawable.sea_night else R.drawable.sea),
                null, Modifier.matchParentSize(), contentScale = ContentScale.FillBounds,
            )
        }
        if (scene == null && dark) {
            // Sans bulle, le bouchon remonte dans le ciel.
            val moonArea = if (state.appearance.encouragements) .34f else .19f
            Image(
                painterResource(R.drawable.moon), null,
                Modifier.align(Alignment.TopEnd).padding(end = 6.dp).fillMaxWidth(.15f).fillMaxHeight(moonArea),
            )
        }
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            if (state.appearance.encouragements) {
                // La réplique peut changer à chaque prise. Sa longueur ne doit pas redimensionner le bidon.
                val bubbleHeight = with(LocalDensity.current) { 40.sp.toDp() + 18.dp }
                Surface(
                    modifier = Modifier.fillMaxWidth(0.86f).height(bubbleHeight).rotate(-2f),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White, contentColor = Ink, border = BorderStroke(2.dp, Ink),
                ) {
                    Box(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Crossfade(
                            targetState = bubble ?: "${formatMl(today.totalMl)} / ${formatMl(today.goalMl)}",
                            animationSpec = tween(if (state.appearance.animations) 220 else 0),
                            label = "Bulle du potichat",
                        ) { line ->
                            // Crossfade aligne en haut à gauche : chaque phrase se centre elle-même.
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                BasicText(
                                    text = line,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textAlign = TextAlign.Center, fontWeight = FontWeight.Bold,
                                        lineHeight = 1.22.em, color = Ink,
                                    ),
                                    maxLines = 3,
                                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 15.sp),
                                )
                            }
                        }
                    }
                }
            }
            val cat = painterResource(today.stage.picture(state.appearance)).intrinsicSize
            Row(
                Modifier.fillMaxWidth().weight(1f)
                    .padding(top = 8.dp, bottom = 18.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                AnimatedCat(
                    today.stage, state.appearance,
                    reaction,
                    Modifier.weight(1.7f).fillMaxHeight().drawBehind {
                        if (scene == null) return@drawBehind
                        // L'image est centrée dans sa case : l'ombre suit ses pieds.
                        val scale = minOf(size.width / cat.width, size.height / cat.height)
                        groundShadow((size.height + cat.height * scale) / 2, 66.dp)
                    },
                    onTap,
                )
                Box(
                    Modifier.weight(1f).fillMaxHeight().drawBehind { if (scene != null) groundShadow(size.height, 46.dp) },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Bidon(today.totalMl, today.goalMl, state.appearance.animations,
                        Modifier.fillMaxWidth(0.75f).fillMaxHeight(0.78f).rotate(6f))
                }
            }
        }
    }
}

private fun DrawScope.groundShadow(y: Float, radius: Dp) {
    val rx = radius.toPx()
    val ry = 8.dp.toPx()
    drawOval(Ink, Offset(size.width / 2 - rx, y - ry), Size(rx * 2, ry * 2), alpha = .15f)
}

@Composable
private fun Controls(
    state: HomeUiState,
    onAdd: (Vessel) -> Unit,
    onUndo: () -> Unit,
    tide: Tide,
    compact: Boolean,
    modifier: Modifier,
    onVesselsPlaced: (Float) -> Unit = {},
) {
    val today = state.today
    val palette = LocalAmbiences.current.scenery?.landscape()
    val ink = palette?.let { inkOn(Color(it.shore)) }
    // Le texte du bouton suit ce qu'il a derrière lui, même pendant que la marée monte.
    var undoLevel by remember { mutableFloatStateOf(0f) }
    val undoUnderWater by remember(tide) { derivedStateOf { tide.level.value > undoLevel } }
    val undoInk = if (undoUnderWater) palette?.let { inkOn(Color(it.sea)) } else ink
    val totalHeight = with(LocalDensity.current) { (if (compact) 38.sp else 50.sp).toDp() }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(totalHeight).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
            BasicText(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = if (compact) 1.6.em else 1.95.em, fontWeight = FontWeight.Bold)) {
                        append(formatNumber(today.totalMl))
                    }
                    append(" / ${formatMl(today.goalMl)}")
                },
                style = MaterialTheme.typography.titleLarge.copy(
                    color = ink ?: MaterialTheme.colorScheme.onBackground, lineHeight = if (compact) 1.9.em else 2.2.em,
                ),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = if (compact) 19.sp else 22.sp),
            )
        }
        Box(
            Modifier.height(with(LocalDensity.current) { 22.sp.toDp() }).padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            SingleLineValue(
                if (today.goalReached) "Objectif atteint, mission accomplie !" else "Encore ${formatMl(today.goalMl - today.totalMl)} pour aujourd’hui",
                MaterialTheme.typography.bodyMedium.copy(color = ink ?: MaterialTheme.colorScheme.onSurfaceVariant),
            )
        }
        Row(Modifier.fillMaxWidth().onGloballyPositioned { onVesselsPlaced(it.middleFromBottom()) }
            .padding(horizontal = 14.dp, vertical = if (compact) 3.dp else 10.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Vessel.entries.forEach { vessel ->
                VesselButton(vessel, state.quickAdd.amountOf(vessel), { onAdd(vessel) }, Modifier.weight(1f), compact)
            }
        }
        TextButton(
            onClick = onUndo,
            modifier = Modifier.onGloballyPositioned { undoLevel = it.middleFromBottom() },
            enabled = today.totalMl > 0,
            colors = if (undoInk == null) ButtonDefaults.textButtonColors() else ButtonDefaults.textButtonColors(
                contentColor = undoInk, disabledContentColor = undoInk.copy(alpha = .55f),
            ),
        ) {
            Icon(painterResource(R.drawable.icon_undo), null)
            Text("Annuler la dernière prise", Modifier.padding(start = 6.dp), fontWeight = FontWeight.ExtraBold)
        }
    }
}

/** La distance entre le milieu de l'élément et le bas de l'écran. */
private fun LayoutCoordinates.middleFromBottom() =
    findRootCoordinates().size.height - positionInRoot().y - size.height / 2f

@Composable
private fun VesselButton(vessel: Vessel, amountMl: Int, onClick: () -> Unit, modifier: Modifier, compact: Boolean) {
    val tint = when (vessel) {
        Vessel.SMALL_GLASS -> Color(0xFFAAEDDC)
        Vessel.CUP -> Color(0xFFFFE38D)
        Vessel.FLASK -> Color(0xFFFFB29F)
    }
    Surface(
        onClick = onClick, modifier = modifier, shape = RoundedCornerShape(18.dp),
        border = BorderStroke(2.dp, Ink), color = tint, contentColor = Ink, shadowElevation = 3.dp,
    ) {
        Column(Modifier.padding(vertical = if (compact) 3.dp else 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(vessel.picture), null, Modifier.size(if (compact) 30.dp else 46.dp))
            SingleLineValue(vessel.label, MaterialTheme.typography.labelLarge)
            SingleLineValue("+ ${formatMl(amountMl)}", MaterialTheme.typography.titleMedium)
        }
    }
}
