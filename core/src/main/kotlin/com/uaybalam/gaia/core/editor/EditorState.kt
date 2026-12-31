package com.uaybalam.gaia.core.editor

data class EditorState(
    val mode: EditorMode = EditorMode.Idle,
    val selectedUid: String? = null,
    val selectedPinUid: String? = null,
    val selectedCorner: Int? = null,
    val selectedEdge: Int? = null,
    val keepPlacing: Boolean = false,
) {
    val hasSelection: Boolean
        get() = selectedUid != null || selectedPinUid != null || selectedCorner != null || selectedEdge != null

    fun withoutSelection(): EditorState = copy(selectedUid = null, selectedPinUid = null, selectedCorner = null, selectedEdge = null)
}
