package com.uaybalam.gaia.data.plans

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.uaybalam.gaia.config.PreviewMode
import com.uaybalam.gaia.core.catalog.CatalogState
import com.uaybalam.gaia.core.config.SaveConfig
import com.uaybalam.gaia.core.ids.Clock
import com.uaybalam.gaia.core.map.MapLayout
import com.uaybalam.gaia.core.map.MapSceneBuilder
import com.uaybalam.gaia.core.map.MapSceneInput
import com.uaybalam.gaia.core.plan.MapView
import com.uaybalam.gaia.core.plan.Plan
import com.uaybalam.gaia.core.plan.PlanIndex
import com.uaybalam.gaia.core.preview.ThumbLayout
import com.uaybalam.gaia.core.rules.RulesResult
import com.uaybalam.gaia.data.catalog.CatalogSource
import com.uaybalam.gaia.log.GaiaLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlanThumbnails(
    private val store: FilePlanStore,
    private val catalogs: CatalogSource,
    private val mode: () -> PreviewMode,
    private val clock: Clock,
    private val scope: CoroutineScope,
) {
    private val lastMs = HashMap<String, Long>()
    private val pending = HashMap<String, Plan>()
    private val waiting = HashMap<String, Job>()
    private val tried = HashSet<String>()
    private val _images = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())

    val images: StateFlow<Map<String, ImageBitmap>> = _images.asStateFlow()

    fun onSaved(plan: Plan) {
        val id = plan.id
        if (id.isEmpty()) return
        pending[id] = plan
        if (waiting[id]?.isActive == true) return
        val wait = (lastMs[id] ?: Long.MIN_VALUE / 2) + SaveConfig.THUMB_MIN_INTERVAL_MS - clock.elapsedMs()
        waiting[id] =
            scope.launch {
                if (wait > 0) delay(wait)
                val latest = pending.remove(id) ?: return@launch
                lastMs[id] = clock.elapsedMs()
                draw(latest)
            }
    }

    fun load(index: PlanIndex) {
        val ids = index.plans.map { it.id }.filter { it !in tried }
        if (ids.isEmpty()) return
        tried += ids
        scope.launch {
            val read = withContext(Dispatchers.IO) { ids.mapNotNull { id -> decode(store.readThumb(id))?.let { id to it } } }
            if (read.isNotEmpty()) _images.value = _images.value + read
        }
    }

    private suspend fun draw(plan: Plan) {
        val catalog = (catalogs.state.value as? CatalogState.Ready)?.catalog
        val started = clock.elapsedMs()
        val size = SaveConfig.THUMB_PX
        val png =
            withContext(Dispatchers.Default) {
                if (mode() == PreviewMode.MAP_2D) {
                    val transform = MapLayout.plan(plan, catalog, size.toDouble(), size.toDouble(), MapView())
                    PlanThumbRenderer.map(MapSceneBuilder.build(MapSceneInput(plan, catalog, RulesResult.EMPTY, null, null, transform)), size)
                } else {
                    PlanThumbRenderer.preview(ThumbLayout.layout(plan, catalog, size))
                }
            }
        withContext(Dispatchers.IO) { store.writeThumb(plan.id, png) }
        GaiaLog.evt("thumb_saved", "id" to plan.id, "ms" to clock.elapsedMs() - started, "bytes" to png.size)
        decode(png)?.let { _images.value = _images.value + (plan.id to it) }
    }

    private fun decode(png: ByteArray?): ImageBitmap? {
        png ?: return null
        val options = BitmapFactory.Options().apply { inSampleSize = SaveConfig.THUMB_TILE_SAMPLE }
        return BitmapFactory.decodeByteArray(png, 0, png.size, options)?.asImageBitmap()
    }
}
