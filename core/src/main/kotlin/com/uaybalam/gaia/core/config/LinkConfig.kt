package com.uaybalam.gaia.core.config

import com.uaybalam.gaia.core.money.Region

object LinkConfig {
    val ASSOCIATE_TAG = mapOf(Region.MX to "", Region.US to "", Region.UK to "")
    const val LINKS_ENABLED = true
    const val REPEAT_MS = 1500L
    const val RESTORE_WAIT_MS = 1000L
}
