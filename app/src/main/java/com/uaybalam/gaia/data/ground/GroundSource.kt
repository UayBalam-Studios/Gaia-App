package com.uaybalam.gaia.data.ground

import com.pico.spatial.core.ecs.Entity
import com.uaybalam.gaia.core.geom.Vec2
import kotlinx.coroutines.flow.StateFlow

class StagePlane(val outline: List<Vec2>, val y: Double, val semanticFloor: Boolean, val facesUp: Boolean)

interface GroundSource {
    val kind: String

    val planes: StateFlow<List<StagePlane>>

    var space: Entity?

    fun start()

    fun stop()
}
