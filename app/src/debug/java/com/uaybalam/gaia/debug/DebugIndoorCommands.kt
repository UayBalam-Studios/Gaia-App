package com.uaybalam.gaia.debug

import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.geom.Vec3
import com.uaybalam.gaia.data.export.ExportKind
import com.uaybalam.gaia.domain.InspectorPane
import com.uaybalam.gaia.platform.AppContainer

class DebugIndoorCommands(private val app: AppContainer) {
    private val indoor get() = app.indoorView
    private val volume get() = app.volumeView

    fun handle(cmd: String, arg: String?): Boolean {
        when (cmd) {
            "view_tap" -> numbers(arg)?.let { (x, z) -> indoor.tapAt(Vec2(x, z)) }
            "view_drag" -> numbers(arg)?.let { (dx, dy) -> drag(dx, dy) }
            "view_zoom" -> zoom(arg)
            "view_turn" -> indoor.turn(if (arg == "left") -1 else 1)
            "view_reset" -> indoor.reset()
            "view_north" -> indoor.north()
            "arm_view" -> arg?.let(::armView)
            "place_center" -> arg?.let(indoor::placeCenter)
            "shopping" -> app.inspectorPanes.show(InspectorPane.SHOPPING)
            "export" -> export(arg)
            "import_apply" -> app.boundaryImport.apply()
            "import_cancel" -> app.boundaryImport.cancel()
            "snap_save" -> app.snapshots.save(arg)
            "snap_restore" -> arg?.toIntOrNull()?.let { n -> app.snapshots.list.value.getOrNull(n - 1)?.let { app.snapshots.restore(it.id) } }
            "snap_delete" -> arg?.toIntOrNull()?.let { n -> app.snapshots.list.value.getOrNull(n - 1)?.let { app.snapshots.delete(it.id) } }
            "volume_tap" -> numbers(arg)?.let { (x, z) -> volume.tapAt(Vec2(x, z)) }
            "volume_drag" -> numbers(arg)?.let { (dx, dz) -> volumeDrag(null, dx, dz) }
            "volume_move" -> numbers(arg)?.let { (dx, dz) -> app.planSession.state.value.editor.selectedUid?.let { volumeDrag(it, dx, dz) } }
            "volume_turn" -> volume.turn(if (arg == "left") -1 else 1)
            "volume_reset" -> volume.reset()
            "volume_north" -> volume.north()
            "volume_viewpoint" -> VIEWPOINTS.indexOf(arg).takeIf { it >= 0 }?.let(volume::onViewpoint)
            else -> return false
        }
        return true
    }

    private fun armView(typeId: String) {
        if (app.inspectorPanes.pane.value != InspectorPane.ADD) app.inspectorPanes.show(InspectorPane.ADD)
        indoor.arm(typeId)
    }

    private fun export(arg: String?) {
        val parts = arg?.trim()?.split(WHITESPACE).orEmpty()
        val kinds =
            when (parts.getOrNull(0)) {
                "png" -> listOf(ExportKind.PNG)
                "json" -> listOf(ExportKind.JSON)
                else -> ExportKind.entries
            }
        app.planExport.export(kinds, includeLocation = parts.getOrNull(1) == "on")
    }

    private fun drag(dx: Double, dy: Double) {
        indoor.dragStart(onItem = null)
        indoor.dragBy(dx, dy)
        indoor.dragEnd()
    }

    private fun volumeDrag(onItem: String?, dx: Double, dz: Double) {
        volume.dragStart(onItem)
        volume.dragBy(Vec3(dx, 0.0, dz))
        volume.dragEnd()
    }

    private fun zoom(arg: String?) {
        when (arg) {
            "in" -> indoor.zoom(1)
            "out" -> indoor.zoom(-1)
            else -> arg?.toIntOrNull()?.let(indoor::zoomTo)
        }
    }

    private fun numbers(arg: String?): List<Double>? =
        arg?.trim()?.split(WHITESPACE)?.mapNotNull(String::toDoubleOrNull)?.takeIf { it.size == PAIR }

    private companion object {
        val WHITESPACE = Regex("\\s+")
        const val PAIR = 2
        val VIEWPOINTS = listOf("front", "right", "back", "left")
    }
}
