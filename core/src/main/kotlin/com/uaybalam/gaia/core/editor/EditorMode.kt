package com.uaybalam.gaia.core.editor

import com.uaybalam.gaia.core.config.EditorConfig
import com.uaybalam.gaia.core.geom.Angles
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.plan.PinKind

sealed interface EditorMode {
    val name: String

    data object Idle : EditorMode {
        override val name get() = "IDLE"
    }

    data class Armed(val typeId: String) : EditorMode {
        override val name get() = "ARMED"
    }

    data class Moving(val uid: String) : EditorMode {
        override val name get() = "MOVING"
    }

    data class Dragging(val uid: String, val startX: Double, val startZ: Double, val dx: Double = 0.0, val dz: Double = 0.0) :
        EditorMode {
        override val name get() = "DRAGGING"

        fun candidate(snap: SnapSettings, psi0Deg: Double = 0.0): Vec2 = Snap.point(live(), snap, psi0Deg)

        fun live(): Vec2 = Vec2(startX + dx, startZ + dz)
    }

    data class Twisting(val uid: String, val startYawDeg: Double, val deltaDeg: Double = 0.0) : EditorMode {
        override val name get() = "TWISTING"

        fun live(): Double = Angles.normalize(startYawDeg + deltaDeg)

        fun candidate(snap: Boolean, psi0Deg: Double): Double =
            if (snap) {
                Angles.normalize(psi0Deg + Snap.snap(Angles.normalize(live() - psi0Deg), EditorConfig.ROTATE_SMALL_DEG))
            } else {
                live()
            }
    }

    data class Walking(val points: List<Vec2> = emptyList(), val cancelArmedAtMs: Long? = null) : EditorMode {
        override val name get() = "WALKING"
    }

    data class Measuring(val pendingA: Vec2? = null) : EditorMode {
        override val name get() = "MEASURING"
    }

    data class Pinning(val kind: PinKind) : EditorMode {
        override val name get() = "PINNING"
    }

    data class MovingCorner(val index: Int) : EditorMode {
        override val name get() = "MOVING_CORNER"
    }
}
