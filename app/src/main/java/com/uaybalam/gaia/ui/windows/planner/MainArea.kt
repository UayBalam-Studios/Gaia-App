package com.uaybalam.gaia.ui.windows.planner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uaybalam.gaia.config.PreviewMode
import com.uaybalam.gaia.config.UiConfig
import com.uaybalam.gaia.core.editor.EditorMode
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.map.MapSceneBuilder
import com.uaybalam.gaia.core.map.MapSceneInput
import com.uaybalam.gaia.core.plan.MapView
import com.uaybalam.gaia.core.plan.Plan
import com.uaybalam.gaia.ui.windows.planner.preview.PlanPreview

@Composable
fun MainArea(state: PlannerUiState, viewModel: PlannerViewModel, modifier: Modifier = Modifier) {
    val mode by viewModel.previewMode.collectAsStateWithLifecycle()
    val view by viewModel.view.collectAsStateWithLifecycle()
    val importing by viewModel.boundaryPreview.collectAsStateWithLifecycle()
    val candidate = importing?.result?.vertices
    val card: (@Composable BoxScope.() -> Unit)? =
        importing?.let { preview ->
            {
                ImportCard(
                    preview = preview,
                    units = state.plan.units,
                    onApply = viewModel::onApplyImport,
                    onCancel = viewModel::onCancelImport,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = UiConfig.MAIN_INSET),
                )
            }
        }
    when (mode) {
        PreviewMode.SPATIAL_VIEW -> PlanPreview(state, view, viewModel, modifier, candidate, card)
        PreviewMode.MAP_2D -> MapArea(state, view, viewModel, candidate, card, modifier)
    }
}

@Composable
private fun MapArea(
    state: PlannerUiState,
    view: MapView,
    viewModel: PlannerViewModel,
    candidate: List<Vec2>?,
    card: (@Composable BoxScope.() -> Unit)?,
    modifier: Modifier,
) {
    val plan = shownPlan(state)
    val transform = remember(plan, state.catalog, view) { viewModel.mapTransform(view) }
    val scene =
        remember(transform, plan, state.catalog, state.rules, state.editor.selectedUid, candidate) {
            MapSceneBuilder.build(MapSceneInput(plan, state.catalog, state.rules.result, state.editor.selectedUid, candidate, transform))
        }
    Box(modifier) {
        PlanMapView(scene, plan.units, plan.plot.northBearingDeg, view.northUp, viewModel.mapActions, Modifier.fillMaxSize())
        card?.invoke(this)
    }
}

fun shownPlan(state: PlannerUiState): Plan {
    val drag = state.editor.mode as? EditorMode.Dragging ?: return state.plan
    return state.plan.copy(items = state.plan.items.map { if (it.uid == drag.uid) it.copy(x = drag.startX + drag.dx, z = drag.startZ + drag.dz) else it })
}
