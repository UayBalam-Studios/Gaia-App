package com.uaybalam.gaia.debug

import android.content.Context
import com.uaybalam.gaia.data.links.LinkOpener
import com.uaybalam.gaia.data.links.LinkResult
import com.uaybalam.gaia.log.GaiaLog

class FakeLinkOpener(private val fail: Boolean) : LinkOpener {
    override fun open(context: Context, url: String): LinkResult {
        GaiaLog.evt("link_captured", "url" to url)
        return if (fail) LinkResult(ok = false, handler = null, reason = "no_handler") else LinkResult(ok = true, handler = "fake", reason = null)
    }
}
