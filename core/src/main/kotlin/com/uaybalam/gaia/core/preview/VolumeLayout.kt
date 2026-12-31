package com.uaybalam.gaia.core.preview

import com.uaybalam.gaia.core.catalog.Catalog
import com.uaybalam.gaia.core.config.PreviewConfig
import com.uaybalam.gaia.core.config.VolumeConfig
import com.uaybalam.gaia.core.geom.Angles
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.geom.Vec3
import com.uaybalam.gaia.core.plan.Plan
import com.uaybalam.gaia.core.plan.SiteFrame
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class VolumeSize(val width: Double, val height: Double, val depth: Double) {
    companion object {
        val DEFAULT = VolumeSize(VolumeConfig.WIDTH_M, VolumeConfig.HEIGHT_M, VolumeConfig.DEPTH_M)
    }
}

data class VolumePose(val position: Vec3, val yawDeg: Double)

data class Slab(val box: FitBox, val depthM: Double) : PreviewGround

class VolumeDiorama(val transform: DioramaTransform, val slab: Slab) {
    val scale: Double get() = transform.scale
}

object VolumeLayout {
    fun slabBox(box: FitBox): FitBox {
        val margin = max(VolumeConfig.SLAB_MARGIN_MIN_M, VolumeConfig.SLAB_MARGIN_FACTOR * max(box.width, box.depth))
        return FitBox(box.minX - margin, box.maxX + margin, box.minZ - margin, box.maxZ + margin)
    }

    fun tallestM(plan: Plan, catalog: Catalog?): Double {
        val tallest = plan.items.maxOfOrNull { item -> catalog?.get(item.typeId)?.heightM?.plus(item.dy) ?: 0.0 } ?: 0.0
        return max(tallest + PreviewConfig.SOIL_TOP_M, VolumeConfig.MIN_TALL_M)
    }

    fun scale(slab: FitBox, tallestM: Double, volume: VolumeSize = VolumeSize.DEFAULT): Double {
        val floor = min(volume.width, volume.depth) * VolumeConfig.FILL / hypot(slab.width, slab.depth)
        val room = volume.height - VolumeConfig.FLOOR_GAP_M - VolumeConfig.SLAB_THICK_M - VolumeConfig.TOP_BAND_M
        return min(floor, room / tallestM)
    }

    fun view(plan: Plan, catalog: Catalog?, azimuthDeg: Double, volume: VolumeSize = VolumeSize.DEFAULT): VolumeDiorama {
        val psi0 = SiteFrame.psi0(plan.plot)
        val slab = slabBox(PreviewFit.box(plan, catalog, psi0))
        val scale = scale(slab, tallestM(plan, catalog), volume)
        val transform =
            DioramaTransform(
                basis = PreviewCamera.basis(azimuthDeg, 0.0),
                target = Vec3(slab.center.x, 0.0, slab.center.z),
                scale = scale,
                rootOffset = Vec3(0.0, slabTopY(volume), 0.0),
                psi0Deg = psi0,
            )
        return VolumeDiorama(transform, Slab(slab, VolumeConfig.SLAB_THICK_M / scale))
    }

    fun slabTopY(volume: VolumeSize = VolumeSize.DEFAULT): Double = -volume.height / 2 + VolumeConfig.FLOOR_GAP_M + VolumeConfig.SLAB_THICK_M

    fun viewerDirection(viewerYawDeg: Double): Vec3 {
        val yaw = Math.toRadians(viewerYawDeg)
        return Vec3(sin(yaw), 0.0, cos(yaw))
    }

    fun viewerRight(viewerYawDeg: Double): Vec3 {
        val yaw = Math.toRadians(viewerYawDeg)
        return Vec3(cos(yaw), 0.0, -sin(yaw))
    }

    fun northAheadAzimuth(north: Vec2, viewerYawDeg: Double): Double = Angles.normalize(PreviewCamera.northUpAzimuth(north) - viewerYawDeg)

    fun forwardSite(transform: DioramaTransform, viewerYawDeg: Double): Vec2 {
        val forward = transform.basis.fromView(viewerDirection(viewerYawDeg) * -1.0)
        return Vec2(forward.x, forward.z) * (1.0 / hypot(forward.x, forward.z))
    }

    fun forwardHeadingDeg(transform: DioramaTransform, viewerYawDeg: Double): Double {
        val plan = SiteFrame.toPlan(forwardSite(transform, viewerYawDeg), transform.psi0Deg)
        return Math.toDegrees(atan2(plan.z, plan.x))
    }

    fun compassDeg(north: Vec2, transform: DioramaTransform, viewerYawDeg: Double): Double {
        val forward = forwardSite(transform, viewerYawDeg)
        val right = Vec2(-forward.z, forward.x)
        val n = north * (1.0 / north.length())
        return Math.toDegrees(atan2(n.x * right.x + n.z * right.z, n.x * forward.x + n.z * forward.z))
    }

    fun toolbarPose(viewerYawDeg: Double, volume: VolumeSize = VolumeSize.DEFAULT): VolumePose {
        val toward = viewerDirection(viewerYawDeg)
        val reach = min(volume.width, volume.depth) / 2 - VolumeConfig.TOOLBAR_INSET_M
        return VolumePose(Vec3(toward.x * reach, -volume.height / 2 + VolumeConfig.TOOLBAR_Y_M, toward.z * reach), Angles.normalize(viewerYawDeg))
    }

    fun dragToPlan(dragM: Vec3, transform: DioramaTransform, viewerYawDeg: Double): Vec2 {
        val toward = viewerDirection(viewerYawDeg)
        val ground = Vec3(dragM.x, 0.0, dragM.z) + toward * (dragM.y * VolumeConfig.DRAG_Y_TO_DEPTH)
        val site = transform.basis.fromView(ground) * (1.0 / transform.scale)
        return SiteFrame.toPlan(Vec2(site.x, site.z), transform.psi0Deg)
    }
}
