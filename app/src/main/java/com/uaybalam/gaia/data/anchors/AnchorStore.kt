package com.uaybalam.gaia.data.anchors

import com.pico.spatial.core.ecs.Entity
import com.uaybalam.gaia.core.garden.AnchorPose
import com.uaybalam.gaia.core.geom.Vec3

sealed interface AnchorCreate {
    data class Created(val id: String) : AnchorCreate

    data class Failed(val reason: String) : AnchorCreate
}

class AnchorLoad(val poses: Map<String, AnchorPose>, val reason: String? = null)

interface AnchorStore {
    val available: Boolean

    var space: Entity?

    fun start()

    fun stop()

    suspend fun create(name: String, position: Vec3, yawDeg: Double): AnchorCreate

    suspend fun load(ids: Collection<String>, timeoutMs: Long): AnchorLoad

    suspend fun remove(id: String): Boolean

    fun poses(ids: Collection<String>): Map<String, AnchorPose>
}
