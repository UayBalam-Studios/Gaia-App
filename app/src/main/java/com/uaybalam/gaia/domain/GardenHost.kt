package com.uaybalam.gaia.domain

interface GardenHost {
    val kind: String

    fun open(session: GardenSession, onFailed: (String) -> Unit)

    fun close(session: GardenSession)

    fun minimizeWindow(): Boolean

    fun restoreWindow(): Boolean

    fun closeApp()
}
