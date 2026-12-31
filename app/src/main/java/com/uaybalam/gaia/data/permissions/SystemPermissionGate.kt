package com.uaybalam.gaia.data.permissions

import android.app.Application

class SystemPermissionGate(@Suppress("unused") private val app: Application) : PermissionGate {
    override fun gardenPermissions(): List<GardenPermission> =
        DOCUMENTED.map { GardenPermission(name = it, required = false, granted = true) }

    override suspend fun requestForGarden() = Unit

    private companion object {
        val DOCUMENTED = listOf("world_anchors", "planes", "hmd", "hands")
    }
}
