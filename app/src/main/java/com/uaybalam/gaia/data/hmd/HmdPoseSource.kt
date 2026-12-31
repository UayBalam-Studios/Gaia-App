package com.uaybalam.gaia.data.hmd

import com.pico.spatial.core.ecs.Entity
import com.uaybalam.gaia.core.garden.HmdSample

interface HmdPoseSource {
    val kind: String

    var space: Entity?

    fun start(): Boolean

    fun stop()

    fun sample(into: HmdSample, nowMs: Long)
}
