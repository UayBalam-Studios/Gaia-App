package com.uaybalam.gaia.domain

import com.uaybalam.gaia.core.config.ImportConfig
import com.uaybalam.gaia.core.ids.Clock
import com.uaybalam.gaia.core.importing.BoundaryParser
import com.uaybalam.gaia.core.importing.ImportError
import com.uaybalam.gaia.core.importing.ImportResult
import com.uaybalam.gaia.core.plan.ImportInfo
import com.uaybalam.gaia.core.plan.PlanAction
import com.uaybalam.gaia.data.files.DocumentPicker
import com.uaybalam.gaia.data.files.PickResult
import com.uaybalam.gaia.log.GaiaLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BoundaryPreview(val fileName: String, val result: ImportResult.Ok)

class BoundaryImport(
    private val picker: () -> DocumentPicker?,
    private val plans: PlanSession,
    private val coordinator: SessionCoordinator,
    private val clock: Clock,
    private val scope: CoroutineScope,
) {
    private val _preview = MutableStateFlow<BoundaryPreview?>(null)
    private val _failed = MutableStateFlow<ImportError?>(null)
    private var busy = false

    val preview: StateFlow<BoundaryPreview?> = _preview.asStateFlow()

    val failed: StateFlow<ImportError?> = _failed.asStateFlow()

    fun available(): Boolean = picker() != null

    fun start() {
        val source = picker() ?: return
        if (busy) return
        busy = true
        GaiaLog.evt("boundary_import_started")
        scope.launch {
            try {
                when (val picked = source.pick(ImportConfig.BOUNDARY_MIME_TYPES)) {
                    is PickResult.Picked -> parse(picked.file.name, picked.file.bytes)
                    PickResult.Cancelled -> GaiaLog.evt("boundary_import_cancelled")
                    is PickResult.Failed -> fail(ImportError.UNREADABLE)
                }
            } finally {
                busy = false
            }
        }
    }

    private suspend fun parse(fileName: String, bytes: ByteArray) {
        val started = clock.elapsedMs()
        val current = plans.state.value.plan.plot.vertices
        when (val result = withContext(Dispatchers.Default) { BoundaryParser.parse(bytes, fileName, current) }) {
            is ImportResult.Ok -> {
                GaiaLog.evt(
                    "boundary_parsed",
                    "format" to result.format.evt,
                    "points" to result.points,
                    "area" to result.areaM2,
                    "ms" to clock.elapsedMs() - started,
                )
                _preview.value = BoundaryPreview(fileName, result)
            }
            is ImportResult.Failed -> fail(result.error)
        }
    }

    fun apply() {
        val shown = _preview.value ?: return
        val result = shown.result
        val action = PlanAction.ReplaceBoundary(result.vertices, ImportInfo(result.format.evt, shown.fileName, result.points), result.origin)
        val applied = coordinator.applyPlot(action)
        _preview.value = null
        if (applied.rejection == null) {
            GaiaLog.evt("boundary_applied", "format" to result.format.evt, "points" to result.points, "area" to result.areaM2)
        }
    }

    fun cancel() {
        if (_preview.value == null) return
        _preview.value = null
        GaiaLog.evt("boundary_import_cancelled")
    }

    fun onFailureShown() {
        _failed.value = null
    }

    private fun fail(error: ImportError) {
        GaiaLog.evt("boundary_import_failed", "reason" to error.name)
        _failed.value = error
    }
}
