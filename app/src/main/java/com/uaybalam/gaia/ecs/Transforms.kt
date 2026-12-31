package com.uaybalam.gaia.ecs

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Quat as SdkQuat
import com.pico.spatial.core.math.Vector3
import com.uaybalam.gaia.config.PlatformConfig
import com.uaybalam.gaia.core.geom.Quat

val Entity.transform: TransformComponent
    get() = components[TransformComponent::class.java] ?: TransformComponent().also { components.set(it) }

fun Quat.toSdk() = SdkQuat(x.toFloat(), y.toFloat(), z.toFloat(), w.toFloat())

fun Entity.setPosition(x: Double, y: Double, z: Double) {
    transform.setPosition(Vector3(x.toFloat(), y.toFloat(), z.toFloat()))
}

fun Entity.setYaw(yawDeg: Double, tiltDeg: Double = 0.0) {
    var rotation = Quat.fromYawClockwise(yawDeg * PlatformConfig.YAW_SIGN)
    if (tiltDeg != 0.0) rotation *= Quat.aboutX(-Math.toRadians(tiltDeg))
    transform.setQuaternion(rotation.toSdk())
}
