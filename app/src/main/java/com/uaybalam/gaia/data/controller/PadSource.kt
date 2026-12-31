package com.uaybalam.gaia.data.controller

import com.uaybalam.gaia.core.garden.ControllerMap
import com.uaybalam.gaia.core.garden.PadCommand

interface PadSource {
    fun start(): Boolean

    fun stop()

    fun commands(map: ControllerMap, nowMs: Long): List<PadCommand>

    fun leftTriggerLast(): Boolean
}
