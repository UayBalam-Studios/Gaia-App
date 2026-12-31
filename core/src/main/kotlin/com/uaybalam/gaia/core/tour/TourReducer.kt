package com.uaybalam.gaia.core.tour

import com.uaybalam.gaia.core.log.Evt

data class TourResult(
    val state: TourState?,
    val ended: TourEnd? = null,
    val entered: TourStep? = null,
    val events: List<Evt> = emptyList(),
)

object TourReducer {
    fun start(tour: TourId, context: Set<TourCondition>, auto: Boolean): TourResult {
        val first = nextIndex(tour, -1, context) ?: return TourResult(null)
        val state = TourState(tour, first)
        val started = Evt("tour_started", "tour" to tour.key, "auto" to auto)
        return TourResult(state, entered = state.step, events = listOf(started, stepEvt(state, context, "start")))
    }

    fun next(state: TourState, context: Set<TourCondition>): TourResult = forward(state, context, "next")

    fun back(state: TourState, context: Set<TourCondition>): TourResult {
        val previous = (state.index - 1 downTo 0).firstOrNull { state.steps[it].appliesIn(context) } ?: return TourResult(state)
        val moved = state.copy(index = previous)
        return TourResult(moved, entered = moved.step, events = listOf(stepEvt(moved, context, "back")))
    }

    fun skip(state: TourState): TourResult = end(state, TourEnd.SKIPPED)

    fun replace(state: TourState): TourResult = end(state, TourEnd.REPLACED)

    fun signal(state: TourState, signal: TourSignal, context: Set<TourCondition>): TourResult =
        if (state.step.await == signal) forward(state, context, "done") else TourResult(state)

    fun recheck(state: TourState, context: Set<TourCondition>): TourResult =
        if (state.step.appliesIn(context)) TourResult(state) else forward(state, context, "auto")

    private fun forward(state: TourState, context: Set<TourCondition>, how: String): TourResult {
        val following = nextIndex(state.tour, state.index, context) ?: return end(state, TourEnd.FINISHED)
        val moved = state.copy(index = following)
        return TourResult(moved, entered = moved.step, events = listOf(stepEvt(moved, context, how)))
    }

    private fun end(state: TourState, how: TourEnd): TourResult =
        TourResult(null, ended = how, events = listOf(Evt("tour_ended", "tour" to state.tour.key, "how" to how.key, "step" to state.step.id)))

    private fun nextIndex(tour: TourId, after: Int, context: Set<TourCondition>): Int? {
        val steps = Tours.steps(tour)
        return (after + 1 until steps.size).firstOrNull { steps[it].appliesIn(context) }
    }

    private fun stepEvt(state: TourState, context: Set<TourCondition>, how: String): Evt {
        val (n, of) = state.position(context)
        return Evt("tour_step", "tour" to state.tour.key, "step" to state.step.id, "n" to n, "of" to of, "how" to how)
    }
}
