package com.uaybalam.gaia.core.links

import com.uaybalam.gaia.core.config.LinkConfig

class LinkThrottle(private val repeatMs: Long = LinkConfig.REPEAT_MS) {
    private var lastOpenMs: Long? = null

    fun tryOpen(nowMs: Long): Boolean {
        val last = lastOpenMs
        if (last != null && nowMs - last < repeatMs) return false
        lastOpenMs = nowMs
        return true
    }
}
