package com.uaybalam.gaia.data.permissions

data class GardenPermission(val name: String, val required: Boolean, val granted: Boolean)

interface PermissionGate {
    fun gardenPermissions(): List<GardenPermission>

    suspend fun requestForGarden()
}
