package com.uaybalam.gaia.domain

import com.uaybalam.gaia.core.catalog.CatalogState
import com.uaybalam.gaia.core.ids.Clock
import com.uaybalam.gaia.core.plan.ExportFields
import com.uaybalam.gaia.core.sheet.PlanSheetLayout
import com.uaybalam.gaia.core.sheet.SheetTexts
import com.uaybalam.gaia.core.sheet.Slug
import com.uaybalam.gaia.data.catalog.CatalogSource
import com.uaybalam.gaia.data.export.ExportKind
import com.uaybalam.gaia.data.export.ExportResult
import com.uaybalam.gaia.data.export.Exporter
import com.uaybalam.gaia.data.export.PlanSheetRenderer
import com.uaybalam.gaia.log.GaiaLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ExportOutcome {
    data class Saved(val folders: List<String>) : ExportOutcome

    data object Failed : ExportOutcome
}

class PlanExport(
    private val plans: PlanSession,
    private val catalogs: CatalogSource,
    private val clock: Clock,
    private val exporter: () -> Exporter?,
    private val sheetTexts: () -> SheetTexts,
    private val stamp: (Long) -> String,
    private val scope: CoroutineScope,
) {
    private val _includeLocation = MutableStateFlow(false)
    private val _running = MutableStateFlow(false)
    private val _outcome = MutableStateFlow<ExportOutcome?>(null)

    val includeLocation: StateFlow<Boolean> = _includeLocation.asStateFlow()

    val running: StateFlow<Boolean> = _running.asStateFlow()

    val outcome: StateFlow<ExportOutcome?> = _outcome.asStateFlow()

    fun available(): Boolean = exporter() != null

    fun setIncludeLocation(on: Boolean) {
        _includeLocation.value = on
    }

    fun onOutcomeShown() {
        _outcome.value = null
    }

    fun export(kinds: List<ExportKind> = ExportKind.entries, includeLocation: Boolean = _includeLocation.value) {
        val writer = exporter() ?: return
        val catalog = (catalogs.state.value as? CatalogState.Ready)?.catalog ?: return
        if (_running.value) return
        val plan = plans.state.value.plan
        val texts = sheetTexts()
        val stamp = stamp(clock.epochMs())
        _running.value = true
        scope.launch {
            val folders = ArrayList<String>()
            var failed = false
            try {
                for (kind in kinds) {
                    val started = clock.elapsedMs()
                    val bytes =
                        withContext(Dispatchers.Default) {
                            when (kind) {
                                ExportKind.PNG -> PlanSheetRenderer.render(PlanSheetLayout.layout(plan, catalog, texts))
                                ExportKind.JSON -> ExportFields.encode(plan, includeLocation).toByteArray(Charsets.UTF_8)
                            }
                        }
                    when (val result = writer.write(kind, Slug.fileName(plan.name, stamp, kind.extension), bytes)) {
                        is ExportResult.Done -> {
                            folders += result.folder
                            GaiaLog.evt("export_done", "kind" to kind.evt, "uri" to result.uri, "bytes" to result.bytes, "ms" to clock.elapsedMs() - started)
                        }
                        is ExportResult.Failed -> {
                            failed = true
                            GaiaLog.evt("export_failed", "kind" to kind.evt, "reason" to result.reason)
                        }
                    }
                }
            } finally {
                _running.value = false
            }
            _outcome.value = if (failed) ExportOutcome.Failed else ExportOutcome.Saved(folders.distinct())
        }
    }
}
