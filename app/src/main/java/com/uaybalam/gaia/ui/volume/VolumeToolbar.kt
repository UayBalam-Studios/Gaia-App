package com.uaybalam.gaia.ui.volume

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.uaybalam.gaia.R
import com.uaybalam.gaia.config.UiConfig
import com.uaybalam.gaia.ui.windows.planner.MainToolbar
import com.uaybalam.gaia.ui.windows.planner.ToolbarButton
import com.uaybalam.gaia.ui.windows.planner.preview.PreviewCompass

class VolumeActions(
    val onTurnLeft: () -> Unit,
    val onTurnRight: () -> Unit,
    val onReset: () -> Unit,
    val onNorth: () -> Unit,
)

@Composable
fun VolumeToolbar(actions: VolumeActions, compassDeg: Double?, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(UiConfig.VOLUME_TOOLBAR_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MainToolbar(
            name = R.string.volume_toolbar,
            groups =
                listOf(
                    listOf(
                        ToolbarButton(R.drawable.ic_gaia_rotate_left, R.string.turn_left, actions.onTurnLeft),
                        ToolbarButton(R.drawable.ic_gaia_rotate_right, R.string.turn_right, actions.onTurnRight),
                    ),
                    listOf(ToolbarButton(R.drawable.ic_gaia_fit, R.string.reset_view, actions.onReset)),
                ),
        )
        if (compassDeg != null) PreviewCompass(compassDeg, actions.onNorth)
    }
}
