package com.uaybalam.gaia.ui.windows.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.uaybalam.gaia.config.UiConfig
import com.uaybalam.gaia.core.tour.TourTarget
import com.uaybalam.gaia.domain.InspectorPane
import com.uaybalam.gaia.domain.OpenSource
import com.uaybalam.gaia.ui.tour.tourTarget

@Composable
fun CompactHeader(
    planName: String,
    plotChip: String,
    canUndo: Boolean,
    canRedo: Boolean,
    pane: InspectorPane,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onOpenPlans: () -> Unit,
    onOpenPlot: () -> Unit,
    onToggleAdd: () -> Unit,
    onToggleShopping: () -> Unit,
    onTogglePlans: () -> Unit,
    onToggleSettings: () -> Unit,
    onGoToGarden: (OpenSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(UiConfig.SECTION_GAP)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(UiConfig.BUTTON_DP),
            horizontalArrangement = Arrangement.spacedBy(UiConfig.HEADER_GAP),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppMark()
            NameButton(planName, onOpenPlans, Modifier.tourTarget(TourTarget.PLAN_NAME))
            Spacer(Modifier.weight(1f))
            UndoRedo(canUndo, canRedo, onUndo, onRedo, UiConfig.HEADER_GAP)
            GoToGardenButton(onGoToGarden, Modifier.tourTarget(TourTarget.GO_TO_GARDEN))
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(UiConfig.BUTTON_DP),
            horizontalArrangement = Arrangement.spacedBy(UiConfig.HEADER_ICON_GAP),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) { PlotChip(plotChip, onOpenPlot, Modifier.tourTarget(TourTarget.PLOT_CHIP)) }
            PaneButtons(pane, onToggleAdd, onToggleShopping, onTogglePlans, onToggleSettings)
        }
    }
}
