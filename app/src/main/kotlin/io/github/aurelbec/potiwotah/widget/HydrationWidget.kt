package io.github.aurelbec.potiwotah.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.layout.size
import io.github.aurelbec.potiwotah.ui.picture
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.aurelbec.potiwotah.MainActivity
import io.github.aurelbec.potiwotah.appContainer
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.QuickAdd
import io.github.aurelbec.potiwotah.domain.Vessel
import kotlinx.coroutines.flow.combine

/** Le widget d'écran d'accueil : le potichat, le compteur du jour et l'ajout en un clic. */
class HydrationWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = context.appContainer()
        val content = combine(
            container.hydrationRepository.observeToday(),
            container.preferences.quickAdd,
            container.preferences.appearance,
        ) { today, quickAdd, appearance -> WidgetState(today, quickAdd, appearance) }
        provideContent {
            val flow = remember { content }
            val state by flow.collectAsState(initial = null)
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
        // Le repository rafraîchit lui-même le widget après l'écriture.
        context.appContainer().hydrationRepository.addIntake(amountMl, Vessel.fromName(parameters[VesselKey]))
    }
}

private data class WidgetState(val today: DayProgress, val quickAdd: QuickAdd, val appearance: Appearance)

private val AmountKey = ActionParameters.Key<Int>("amountMl")
private val VesselKey = ActionParameters.Key<String>("vessel")

@Composable
private fun WidgetContent(state: WidgetState?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(24.dp)
            .padding(8.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (state?.appearance?.widgetShowsCat != false) {
            if (state != null) {
                Image(ImageProvider(state.today.stage.picture(state.appearance.catStyle)), state.today.stage.label, GlanceModifier.size(44.dp))
            }
        }
        Text(
            text = state?.today?.let { "${it.totalMl} / ${it.goalMl} ml" } ?: "…",
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontWeight = FontWeight.Bold),
        )
        Spacer(GlanceModifier.height(6.dp))
        val quickAdd = state?.quickAdd ?: QuickAdd()
        Row(verticalAlignment = Alignment.CenterVertically) {
            quickAdd.widgetVessels.forEachIndexed { index, vessel ->
                val amountMl = quickAdd.amountOf(vessel)
                if (index > 0) Spacer(GlanceModifier.width(6.dp))
                Button(
                    text = "+$amountMl",
                    onClick = actionRunCallback<AddIntakeAction>(
                        actionParametersOf(AmountKey to amountMl, VesselKey to vessel.name),
                    ),
                )
            }
        }
    }
}
