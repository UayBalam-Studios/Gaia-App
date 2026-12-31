package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.config.DockConfig
import com.uaybalam.gaia.core.config.GardenConfig
import com.uaybalam.gaia.core.geom.Vec3

class DockDrag(private val slopM: Double = GardenConfig.HAND_DRAG_SLOP_M) {
    var active = false
        private set

    var input = PressInput.RAY
        private set

    var byRay = false
        private set

    var toX = 0.0
        private set
    var toY = 0.0
        private set
    var toZ = 0.0
        private set

    private var grabT = 0.0
    private var offX = 0.0
    private var offY = 0.0
    private var offZ = 0.0
    private val slop = DragSlop(slopM)
    private val times = LongArray(REWIND_CAPACITY)
    private val xs = DoubleArray(REWIND_CAPACITY)
    private val ys = DoubleArray(REWIND_CAPACITY)
    private val zs = DoubleArray(REWIND_CAPACITY)
    private var count = 0
    private var next = 0

    fun begin(input: PressInput, dockX: Double, dockY: Double, dockZ: Double, rayFrom: Vec3?, rayDir: Vec3?) {
        active = true
        this.input = input
        byRay = false
        slop.reset()
        count = 0
        next = 0
        toX = dockX
        toY = dockY
        toZ = dockZ
        if (input != PressInput.RAY || rayFrom == null || rayDir == null) return
        val length = rayDir.length()
        if (length <= 0.0) return
        val t = ((dockX - rayFrom.x) * rayDir.x + (dockY - rayFrom.y) * rayDir.y + (dockZ - rayFrom.z) * rayDir.z) / length
        if (t < DockConfig.DRAG_MIN_M) return
        val atX = rayFrom.x + rayDir.x / length * t
        val atY = rayFrom.y + rayDir.y / length * t
        val atZ = rayFrom.z + rayDir.z / length * t
        offX = dockX - atX
        offY = dockY - atY
        offZ = dockZ - atZ
        if (offX * offX + offY * offY + offZ * offZ > DockConfig.DRAG_RAY_MAX_OFF_M * DockConfig.DRAG_RAY_MAX_OFF_M) return
        grabT = t
        byRay = true
    }

    fun move(
        tMs: Long,
        dxM: Double,
        dyM: Double,
        dzM: Double,
        rayFrom: Vec3?,
        rayDir: Vec3?,
        dockX: Double,
        dockY: Double,
        dockZ: Double,
    ): Boolean {
        if (!active) return false
        val length = rayDir?.length() ?: 0.0
        if (byRay && rayFrom != null && rayDir != null && length > 0.0) {
            toX = rayFrom.x + rayDir.x / length * grabT + offX
            toY = rayFrom.y + rayDir.y / length * grabT + offY
            toZ = rayFrom.z + rayDir.z / length * grabT + offZ
            return true
        }
        if (input != PressInput.RAY && !slop.add(dxM, dyM, dzM) && !slop.passed) return false
        toX = dockX + dxM
        toY = dockY + dyM
        toZ = dockZ + dzM
        if (input != PressInput.RAY) record(tMs)
        return true
    }

    fun end(endMs: Long): Boolean {
        if (!active) return false
        active = false
        if (input == PressInput.RAY || count == 0) return false
        val cutoff = endMs - GardenConfig.HAND_RELEASE_REWIND_MS
        val latest = (next - 1 + REWIND_CAPACITY) % REWIND_CAPACITY
        var pick = -1
        for (k in 1..count) {
            val i = (next - k + REWIND_CAPACITY) % REWIND_CAPACITY
            pick = i
            if (times[i] <= cutoff) break
        }
        if (pick == latest) return false
        toX = xs[pick]
        toY = ys[pick]
        toZ = zs[pick]
        return true
    }

    fun cancel() {
        active = false
    }

    private fun record(tMs: Long) {
        times[next] = tMs
        xs[next] = toX
        ys[next] = toY
        zs[next] = toZ
        next = (next + 1) % REWIND_CAPACITY
        if (count < REWIND_CAPACITY) count++
    }

    private companion object {
        const val REWIND_CAPACITY = 16
    }
}
