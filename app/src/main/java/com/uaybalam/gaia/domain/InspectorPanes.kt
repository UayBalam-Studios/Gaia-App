package com.uaybalam.gaia.domain

import com.uaybalam.gaia.core.editor.DeselectReason
import com.uaybalam.gaia.core.editor.EditorIntent
import com.uaybalam.gaia.core.editor.EditorMode
import com.uaybalam.gaia.log.GaiaLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class InspectorPane {
    SUMMARY,
    PLOT,
    PLANS,
    SETTINGS,
    ADD,
    SHOPPING;

    val overItems: Boolean
        get() = this == PLOT || this == PLANS || this == SETTINGS
}

class InspectorPanes(private val plans: PlanSession, private val coordinator: SessionCoordinator) {
    private val _pane = MutableStateFlow(InspectorPane.SUMMARY)

    val pane: StateFlow<InspectorPane> = _pane.asStateFlow()

    fun shown(itemShown: Boolean): InspectorPane {
        val open = _pane.value
        return if (itemShown && !open.overItems) InspectorPane.SUMMARY else open
    }

    fun show(target: InspectorPane) {
        leave(target)
        _pane.value = target
        coordinator.edit(EditorIntent.Deselect(DeselectReason.CANCEL), canEdit = true, user = null)
        if (target == InspectorPane.SHOPPING) {
            val totals = plans.state.value.totals
            GaiaLog.evt("shopping_opened", "types" to totals.rows.size, "total" to totals.total)
        }
    }

    fun toggle(target: InspectorPane) {
        if (shown(itemShown()) == target) backToSummary() else show(target)
    }

    fun backToSummary() {
        leave(InspectorPane.SUMMARY)
        _pane.value = InspectorPane.SUMMARY
    }

    fun showItem() {
        if (_pane.value.overItems) _pane.value = InspectorPane.SUMMARY
    }

    private fun itemShown(): Boolean {
        val state = plans.state.value
        return state.editor.selectedUid?.let(state.plan::item) != null
    }

    private fun leave(next: InspectorPane) {
        if (_pane.value == InspectorPane.ADD && next != InspectorPane.ADD && plans.state.value.editor.mode is EditorMode.Armed) {
            coordinator.edit(EditorIntent.EndTool, canEdit = true, user = null)
        }
    }
}
