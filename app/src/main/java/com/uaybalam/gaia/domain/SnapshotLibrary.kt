package com.uaybalam.gaia.domain

import com.uaybalam.gaia.core.config.SaveConfig
import com.uaybalam.gaia.core.ids.Clock
import com.uaybalam.gaia.core.ids.IdGen
import com.uaybalam.gaia.core.plan.Snapshot
import com.uaybalam.gaia.data.plans.FilePlanStore
import com.uaybalam.gaia.log.GaiaLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class SnapshotLibrary(
    private val store: FilePlanStore,
    private val plans: PlanSession,
    private val coordinator: SessionCoordinator,
    private val ids: IdGen,
    private val clock: Clock,
    private val defaultName: (Long) -> String,
    private val scope: CoroutineScope,
) {
    private val files = Mutex()
    private val _list = MutableStateFlow<List<Snapshot>>(emptyList())

    val list: StateFlow<List<Snapshot>> = _list.asStateFlow()

    init {
        scope.launch {
            plans.state.map { it.plan.id to it.ready }.distinctUntilChanged().collect { (id, ready) ->
                _list.value = emptyList()
                if (ready && id.isNotEmpty()) _list.value = onFiles { store.readSnapshots(id, clock.epochMs()) }
            }
        }
    }

    fun save(name: String? = null) {
        val plan = plans.state.value.plan
        if (_list.value.size >= SaveConfig.MAX_SNAPSHOTS) {
            GaiaLog.evt("intent_ignored", "reason" to "max_snapshots")
            return
        }
        val now = clock.epochMs()
        val snapshot = Snapshot(ids.snapshotId(), name?.trim()?.takeIf { it.isNotEmpty() } ?: defaultName(now), now, plan.content)
        _list.value = listOf(snapshot) + _list.value
        scope.launch {
            onFiles { store.writeSnapshot(plan, snapshot) }
            GaiaLog.evt("snapshot_saved", "plan" to plan.id, "snap" to snapshot.id)
        }
    }

    fun restore(snapId: String) {
        val snapshot = _list.value.firstOrNull { it.id == snapId } ?: return
        if (coordinator.restoreContent(snapshot.content).rejection == null) {
            GaiaLog.evt("snapshot_restored", "plan" to plans.state.value.plan.id, "snap" to snapId)
        }
    }

    fun delete(snapId: String) {
        val planId = plans.state.value.plan.id
        if (_list.value.none { it.id == snapId }) return
        _list.value = _list.value.filterNot { it.id == snapId }
        scope.launch {
            onFiles { store.deleteSnapshot(planId, snapId) }
            GaiaLog.evt("snapshot_deleted", "plan" to planId, "snap" to snapId)
        }
    }

    fun hasDefaultName(snapshot: Snapshot): Boolean = snapshot.name == defaultName(snapshot.createdAtMs)

    private suspend fun <T> onFiles(block: () -> T): T = files.withLock { withContext(NonCancellable + Dispatchers.IO) { block() } }
}
