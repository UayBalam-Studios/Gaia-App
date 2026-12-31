package com.uaybalam.gaia.core.volume

enum class VolumeCloseReason(val evt: String) {
    SETTING("setting"),

    PLANNER("planner"),

    GARDEN("garden"),

    USER("user"),

    FAILED("failed"),
}

sealed interface VolumeCommand {
    data object Open : VolumeCommand

    data class Close(val reason: VolumeCloseReason) : VolumeCommand

    data object Minimize : VolumeCommand

    data object Restore : VolumeCommand

    data object SwitchOff : VolumeCommand
}

sealed interface VolumeEvent {
    data class Switch(val on: Boolean) : VolumeEvent

    data object PlannerShown : VolumeEvent

    data object PlannerGone : VolumeEvent

    data object Shown : VolumeEvent

    data object Gone : VolumeEvent

    data object GardenOpened : VolumeEvent

    data object GardenClosing : VolumeEvent

    data object GardenClosed : VolumeEvent

    data class Minimized(val ok: Boolean) : VolumeEvent

    data class Restored(val ok: Boolean) : VolumeEvent

    data object OpenFailed : VolumeEvent
}

data class VolumeState(
    val switchOn: Boolean = false,
    val plannerUp: Boolean = false,
    val inGarden: Boolean = false,
    val shown: Boolean = false,
    val opening: Boolean = false,
    val closing: VolumeCloseReason? = null,
    val minimized: Boolean = false,
    val closedForGarden: Boolean = false,
) {
    val wanted: Boolean get() = switchOn && plannerUp && !inGarden
}

data class VolumeStep(val state: VolumeState, val commands: List<VolumeCommand> = emptyList(), val closed: VolumeCloseReason? = null)

object VolumeRules {
    fun reduce(state: VolumeState, event: VolumeEvent): VolumeStep =
        when (event) {
            is VolumeEvent.Switch -> settle(state.copy(switchOn = event.on))
            VolumeEvent.PlannerShown -> settle(state.copy(plannerUp = true))
            VolumeEvent.PlannerGone -> settle(state.copy(plannerUp = false))
            VolumeEvent.Shown -> shown(state)
            VolumeEvent.Gone -> gone(state)
            VolumeEvent.GardenOpened -> gardenOpened(state)
            is VolumeEvent.Minimized -> minimized(state, event.ok)
            VolumeEvent.GardenClosing ->
                VolumeStep(state, if (state.minimized && state.shown) listOf(VolumeCommand.Restore) else emptyList())
            is VolumeEvent.Restored -> VolumeStep(if (event.ok) state.copy(minimized = false) else state)
            VolumeEvent.GardenClosed -> gardenClosed(state)
            VolumeEvent.OpenFailed ->
                VolumeStep(state.copy(opening = false, switchOn = false), listOf(VolumeCommand.SwitchOff), VolumeCloseReason.FAILED)
        }

    private fun shown(state: VolumeState): VolumeStep {
        val next = state.copy(shown = true, opening = false)
        val pending = next.closing
        return if (pending != null) VolumeStep(next, listOf(VolumeCommand.Close(pending))) else settle(next)
    }

    private fun gone(state: VolumeState): VolumeStep {
        val reason = state.closing ?: if (state.inGarden) VolumeCloseReason.GARDEN else VolumeCloseReason.USER
        val next =
            state.copy(
                shown = false,
                opening = false,
                closing = null,
                minimized = false,
                closedForGarden = state.closedForGarden || (reason == VolumeCloseReason.GARDEN && state.switchOn),
                switchOn = state.switchOn && reason != VolumeCloseReason.USER,
            )
        if (reason == VolumeCloseReason.USER) return VolumeStep(next, listOf(VolumeCommand.SwitchOff), reason)
        val settled = settle(next)
        return settled.copy(closed = reason)
    }

    private fun gardenOpened(state: VolumeState): VolumeStep {
        val next = state.copy(inGarden = true)
        return if (state.shown && state.closing == null) VolumeStep(next, listOf(VolumeCommand.Minimize)) else VolumeStep(next)
    }

    private fun minimized(state: VolumeState, ok: Boolean): VolumeStep =
        if (ok) {
            VolumeStep(state.copy(minimized = true))
        } else {
            val next = state.copy(closing = VolumeCloseReason.GARDEN, closedForGarden = true)
            VolumeStep(next, listOf(VolumeCommand.Close(VolumeCloseReason.GARDEN)))
        }

    private fun gardenClosed(state: VolumeState): VolumeStep {
        val next = state.copy(inGarden = false, closedForGarden = false)
        if (!state.minimized) return settle(next)
        val forward = next.copy(minimized = false)
        return if (forward.wanted) VolumeStep(forward, listOf(VolumeCommand.Open)) else settle(forward)
    }

    private fun settle(state: VolumeState): VolumeStep {
        val present = state.shown || state.opening
        return when {
            state.wanted && !present -> VolumeStep(state.copy(opening = true), listOf(VolumeCommand.Open))
            !state.wanted && !state.inGarden && present && state.closing == null -> {
                val reason = if (!state.switchOn) VolumeCloseReason.SETTING else VolumeCloseReason.PLANNER
                VolumeStep(state.copy(closing = reason), listOf(VolumeCommand.Close(reason)))
            }
            else -> VolumeStep(state)
        }
    }
}
