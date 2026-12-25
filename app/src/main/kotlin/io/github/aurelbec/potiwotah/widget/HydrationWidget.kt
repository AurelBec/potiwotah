package io.github.aurelbec.potiwotah.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import io.github.aurelbec.potiwotah.MainActivity
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.appContainer
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.QuickAdd
import io.github.aurelbec.potiwotah.domain.Vessel
import io.github.aurelbec.potiwotah.ui.vibrateForIntake
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** Le widget d'écran d'accueil : le potichat, le compteur du jour et l'ajout en un clic. */
class HydrationWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = context.appContainer()
        val content = combine(
            container.hydrationRepository.observeToday(),
            container.preferences.quickAdd,
            container.preferences.appearance,
        ) { today, quickAdd, appearance -> WidgetState(today, quickAdd, appearance) }
        val initial = content.first()
        provideContent {
            val flow = remember { content }
            val state by flow.collectAsState(initial = initial)
            GlanceTheme { WidgetContent(state) }
        }
    }
}

class HydrationWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HydrationWidget()
}

/** Ajoute une prise depuis le widget, sans ouvrir l'app. */
class AddIntakeAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val amountMl = parameters[AmountKey] ?: return
        val container = context.appContainer()
        container.hydrationRepository.addIntake(amountMl, Vessel.fromName(parameters[VesselKey]))
        // Le repository n'attend pas le widget. Ici, l'app peut être figée dès la fin de l'action.
        HydrationWidget().update(context, glanceId)
        if (container.preferences.currentAppearance().haptics) context.vibrateForIntake(fromWidget = true)
    }
}

private data class WidgetState(val today: DayProgress, val quickAdd: QuickAdd, val appearance: Appearance)

private val AmountKey = ActionParameters.Key<Int>("amountMl")
private val VesselKey = ActionParameters.Key<String>("vessel")

@Composable
private fun WidgetContent(state: WidgetState) {
    val context = LocalContext.current
    val size = LocalSize.current
    val layout = remember(size, state.appearance.widgetButtons) {
        WidgetLayout(size.width.value.coerceAtLeast(40f), size.height.value.coerceAtLeast(40f), state.appearance.widgetButtons)
    }
    val art = remember(layout, state.today, state.appearance) {
        widgetArt(context, state.today, state.appearance, layout)
    }
    val background = GlanceModifier.fillMaxSize().background(ImageProvider(art), ContentScale.FillBounds)
    val day = state.today
    val open = GlanceModifier.semantics {
        contentDescription = "Ouvrir Potiwotah, ${day.percent} %, ${day.totalMl} ml sur ${day.goalMl} ml"
    }.clickable(actionStartActivity<MainActivity>(), rippleOverride = R.drawable.widget_no_ripple)

    when (layout.mode) {
        WidgetMode.ROW -> Row(background) {
            Box(open.width(layout.infoWidth.dp).fillMaxHeight()) {}
            layout.vessels.forEach { vessel ->
                AddButton(vessel, state.quickAdd, GlanceModifier.defaultWeight().fillMaxHeight())
            }
        }
        WidgetMode.COLUMN -> Column(background) {
            Box(open.height(layout.infoHeight.dp).fillMaxWidth()) {}
            layout.vessels.forEach { vessel ->
                AddButton(vessel, state.quickAdd, GlanceModifier.defaultWeight().fillMaxWidth())
            }
        }
        WidgetMode.STANDARD -> Column(background) {
            Box(open.fillMaxWidth().defaultWeight()) {}
            Row(GlanceModifier.fillMaxWidth().height((layout.height - layout.infoHeight).dp)) {
                layout.vessels.forEach { vessel ->
                    AddButton(vessel, state.quickAdd, GlanceModifier.defaultWeight().fillMaxHeight())
                }
            }
        }
        WidgetMode.SUMMARY -> Box(background.then(open)) {}
    }
}

@Composable
private fun AddButton(vessel: Vessel, quickAdd: QuickAdd, modifier: GlanceModifier) {
    val amountMl = quickAdd.amountOf(vessel)
    Box(
        modifier.semantics { contentDescription = "Ajouter ${vessel.label}, $amountMl ml" }
            .clickable(
                actionRunCallback<AddIntakeAction>(
                    actionParametersOf(AmountKey to amountMl, VesselKey to vessel.name),
                ),
                rippleOverride = R.drawable.widget_no_ripple,
            ),
    ) {}
}
