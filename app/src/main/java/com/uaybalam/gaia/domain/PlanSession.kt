package com.uaybalam.gaia.domain

import com.uaybalam.gaia.core.editor.EditorState
import com.uaybalam.gaia.core.editor.SnapSettings
import com.uaybalam.gaia.core.editor.UndoStack
import com.uaybalam.gaia.core.plan.Plan
import com.uaybalam.gaia.core.plan.PlanTotals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SessionState(
    val plan: Plan,
    val undo: UndoStack = UndoStack(),
    val editor: EditorState = EditorState(),
    val totals: PlanTotals = PlanTotals(plan.region, 0, 0, emptyList()),
    val snap: SnapSettings = SnapSettings.defaultFor(plan.units),
    val ready: Boolean = false,
)

class PlanSession(initial: Plan) {
    private val _state = MutableStateFlow(SessionState(initial))
    val state: StateFlow<SessionState> = _state.asStateFlow()

    val placedAtMs = HashMap<String, Long>()

    fun update(transform: (SessionState) -> SessionState) = _state.update(transform)
}
