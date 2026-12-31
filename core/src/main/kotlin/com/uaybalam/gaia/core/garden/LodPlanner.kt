package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.config.GardenConfig
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.plan.PlacedItem

enum class LodState { NEAR, PH, HIDDEN }

class LodResult(val states: Map<String, LodState>, val near: Int, val ph: Int, val hidden: Int, val changed: Boolean, val countsChanged: Boolean)

class LodPlanner {
    private var states: Map<String, LodState> = emptyMap()
    private var near = 0
    private var ph = 0
    private var hidden = 0

    fun evaluate(items: List<PlacedItem>, user: Vec2): LodResult {
        val next = HashMap<String, LodState>(items.size)
        val counts = IntArray(LodState.entries.size)
        for (item in items) {
            val state = next(states[item.uid] ?: LodState.NEAR, item.position.distanceTo(user))
            next[item.uid] = state
            counts[state.ordinal]++
        }
        val changed = next != states
        val countsChanged =
            counts[LodState.NEAR.ordinal] != near || counts[LodState.PH.ordinal] != ph || counts[LodState.HIDDEN.ordinal] != hidden
        if (changed) states = next
        near = counts[LodState.NEAR.ordinal]
        ph = counts[LodState.PH.ordinal]
        hidden = counts[LodState.HIDDEN.ordinal]
        return LodResult(states, near, ph, hidden, changed, countsChanged)
    }

    fun reset() {
        states = emptyMap()
        near = 0
        ph = 0
        hidden = 0
    }

    companion object {
        private const val HALF_HYST_M = GardenConfig.LOD_HYST_M / 2

        fun next(current: LodState, distanceM: Double): LodState =
            when {
                distanceM > GardenConfig.RENDER_RADIUS_M + HALF_HYST_M -> LodState.HIDDEN
                current == LodState.HIDDEN && distanceM >= GardenConfig.RENDER_RADIUS_M - HALF_HYST_M -> LodState.HIDDEN
                distanceM > GardenConfig.LOD_DIST_M + HALF_HYST_M -> LodState.PH
                current != LodState.NEAR && distanceM >= GardenConfig.LOD_DIST_M - HALF_HYST_M -> LodState.PH
                else -> LodState.NEAR
            }
    }
}
