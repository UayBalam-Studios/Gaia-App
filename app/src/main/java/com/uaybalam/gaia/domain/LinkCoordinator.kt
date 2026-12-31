package com.uaybalam.gaia.domain

import android.content.Context
import com.uaybalam.gaia.core.catalog.CatalogItem
import com.uaybalam.gaia.core.config.LinkConfig
import com.uaybalam.gaia.core.ids.Clock
import com.uaybalam.gaia.core.links.AmazonLinkBuilder
import com.uaybalam.gaia.core.links.LinkThrottle
import com.uaybalam.gaia.data.links.LinkOpener
import com.uaybalam.gaia.log.GaiaLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LinkCoordinator(
    private val session: PlanSession,
    private val clock: Clock,
    private val opener: () -> LinkOpener,
    private val context: () -> Context,
) {
    private val throttle = LinkThrottle()

    private val _failedUrl = MutableStateFlow<String?>(null)

    val failedUrl: StateFlow<String?> = _failedUrl.asStateFlow()

    fun open(type: CatalogItem, index: Int) {
        val link = type.links.getOrNull(index) ?: return
        if (!throttle.tryOpen(clock.elapsedMs())) {
            GaiaLog.evt("link_ignored", "reason" to "repeat")
            return
        }
        val region = session.state.value.plan.region
        val url = AmazonLinkBuilder.url(link, region)
        val result = opener().open(context(), url)
        GaiaLog.evt(
            "amazon_link_opened",
            "type" to type.id,
            "idx" to index + 1,
            "region" to region,
            "ok" to result.ok,
            "handler" to result.handler,
            "reason" to result.reason,
        )
        if (!result.ok) _failedUrl.value = url
    }

    fun onLinkCopied() {
        GaiaLog.evt("link_copied")
        dismissFailure()
    }

    fun dismissFailure() {
        _failedUrl.value = null
    }

    val enabled: Boolean get() = LinkConfig.LINKS_ENABLED
}
