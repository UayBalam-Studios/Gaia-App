package com.uaybalam.gaia.core.editor

import com.uaybalam.gaia.core.config.UndoConfig
import com.uaybalam.gaia.core.plan.PlanAction
import com.uaybalam.gaia.core.plan.PlanContent

data class UndoEntry(val content: PlanContent, val action: String)

data class UndoStack(val undo: List<UndoEntry> = emptyList(), val redo: List<UndoEntry> = emptyList()) {
    val canUndo: Boolean get() = undo.isNotEmpty()
    val canRedo: Boolean get() = redo.isNotEmpty()

    fun record(before: PlanContent, action: PlanAction): UndoStack {
        val name = action.undoName ?: return this
        return UndoStack((undo + UndoEntry(before, name)).takeLast(UndoConfig.MAX_STEPS), emptyList())
    }

    fun undone(current: PlanContent): Pair<UndoStack, UndoEntry>? {
        val entry = undo.lastOrNull() ?: return null
        return UndoStack(undo.dropLast(1), redo + UndoEntry(current, entry.action)) to entry
    }

    fun redone(current: PlanContent): Pair<UndoStack, UndoEntry>? {
        val entry = redo.lastOrNull() ?: return null
        return UndoStack(undo + UndoEntry(current, entry.action), redo.dropLast(1)) to entry
    }
}
