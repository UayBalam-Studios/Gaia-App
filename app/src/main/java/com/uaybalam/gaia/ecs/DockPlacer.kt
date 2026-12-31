package com.uaybalam.gaia.ecs

import com.pico.spatial.core.ecs.Entity
import com.uaybalam.gaia.core.config.DockConfig
import com.uaybalam.gaia.core.config.GardenMenuConfig
import com.uaybalam.gaia.core.config.QuickMenuConfig
import com.uaybalam.gaia.core.config.StepCardConfig
import com.uaybalam.gaia.core.garden.DockFollow
import com.uaybalam.gaia.core.garden.MenuPose
import com.uaybalam.gaia.domain.GardenSession
import kotlin.math.cos
import kotlin.math.sin

class DockPlacer(private val entity: Entity, private val dock: DockFollow) : FrameDriver.Ticker {
    private var lastX = Double.NaN
    private var lastY = Double.NaN
    private var lastZ = Double.NaN
    private var lastYaw = Double.NaN

    override fun tick(nowMs: Long) {
        if (dock.x == lastX && dock.y == lastY && dock.z == lastZ && dock.yawDeg == lastYaw) return
        lastX = dock.x
        lastY = dock.y
        lastZ = dock.z
        lastYaw = dock.yawDeg
        entity.setPosition(dock.x, dock.y, dock.z)
        entity.setYaw(dock.yawDeg, DockConfig.TILT_DEG)
    }
}

class NoticePlacer(private val entity: Entity, private val session: GardenSession) : FrameDriver.Ticker {
    override fun tick(nowMs: Long) {
        val showing = session.state.value.notice != null
        if (entity.enabled != showing) entity.enabled = showing
        val head = session.hmd
        if (!showing || !head.valid) return
        val heading = Math.toRadians(head.headingDeg)
        val dirX = cos(heading)
        val dirZ = sin(heading)
        entity.setPosition(
            head.x + DockConfig.NOTICE_DIST_M * dirX,
            head.y - DockConfig.NOTICE_DROP_M,
            head.z + DockConfig.NOTICE_DIST_M * dirZ,
        )
        entity.setYaw(Math.toDegrees(Math.atan2(dirX, -dirZ)))
    }
}

class QuickMenuPlacer(private val entity: Entity, private val session: GardenSession) : FrameDriver.Ticker {
    private var placed: MenuPose? = null

    override fun tick(nowMs: Long) {
        val menu = session.shownQuickMenu
        val showing = menu != null
        if (entity.enabled != showing) entity.enabled = showing
        if (menu == null) {
            if (placed != null) {
                placed = null
                entity.setPosition(0.0, QuickMenuConfig.HIDDEN_Y_M, 0.0)
            }
            return
        }
        if (menu.pose == placed) return
        placed = menu.pose
        entity.setPosition(menu.pose.x, menu.pose.y, menu.pose.z)
        entity.setYaw(menu.pose.yawDeg)
    }
}

class ItemPickerPlacer(private val entity: Entity, private val session: GardenSession) : FrameDriver.Ticker {
    private var placed: MenuPose? = null

    override fun tick(nowMs: Long) {
        val picker = session.shownItemPicker
        val showing = picker != null
        if (entity.enabled != showing) entity.enabled = showing
        if (picker == null) {
            if (placed != null) {
                placed = null
                entity.setPosition(0.0, QuickMenuConfig.HIDDEN_Y_M, 0.0)
            }
            return
        }
        if (picker.pose == placed) return
        placed = picker.pose
        entity.setPosition(picker.pose.x, picker.pose.y, picker.pose.z)
        entity.setYaw(picker.pose.yawDeg)
    }
}

class StepCardPlacer(private val entity: Entity, private val session: GardenSession) : FrameDriver.Ticker {
    private var hidden = true
    private var lastX = Double.NaN
    private var lastY = Double.NaN
    private var lastZ = Double.NaN
    private var lastYaw = Double.NaN

    override fun tick(nowMs: Long) {
        val card = session.stepCard
        val showing = session.settingUp && card.placed
        if (entity.enabled != showing) entity.enabled = showing
        if (!showing) {
            if (!hidden) {
                hidden = true
                lastX = Double.NaN
                entity.setPosition(0.0, StepCardConfig.HIDDEN_Y_M, 0.0)
            }
            return
        }
        hidden = false
        if (card.x == lastX && card.y == lastY && card.z == lastZ && card.yawDeg == lastYaw) return
        lastX = card.x
        lastY = card.y
        lastZ = card.z
        lastYaw = card.yawDeg
        entity.setPosition(card.x, card.y, card.z)
        entity.setYaw(card.yawDeg)
    }
}

class GardenMenuPlacer(private val entity: Entity, private val session: GardenSession) : FrameDriver.Ticker {
    private var placed: MenuPose? = null

    override fun tick(nowMs: Long) {
        val pose = session.state.value.gardenMenu?.takeIf { session.state.value.stageOpen }
        val showing = pose != null
        if (entity.enabled != showing) entity.enabled = showing
        if (pose == null) {
            if (placed != null) {
                placed = null
                entity.setPosition(0.0, GardenMenuConfig.HIDDEN_Y_M, 0.0)
            }
            return
        }
        if (pose == placed) return
        placed = pose
        entity.setPosition(pose.x, pose.y, pose.z)
        entity.setYaw(pose.yawDeg)
    }
}
