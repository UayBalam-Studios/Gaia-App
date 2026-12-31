package com.uaybalam.gaia.core.tour

enum class TourId(val key: String) {
    WINDOW("window"),
    GARDEN("garden"),
}

enum class TourTarget {
    PLAN_NAME,
    PLOT_CHIP,
    UNDO_REDO,
    ADD_ITEMS,
    SHOPPING,
    PLANS,
    SETTINGS,
    GO_TO_GARDEN,
    MAIN_AREA,
    VIEW_TOOLBAR,
    INSPECTOR,
    FOOTER,

    DOCK_PIN,
    DOCK_LEAVE,
    DOCK_ALIGN_CHIP,
    DOCK_UNDO_REDO,
    DOCK_CONTENT,
    DOCK_MAP,
    RAIL_ADD,
    RAIL_SELECT,
    RAIL_MEASURE,
    RAIL_BOUNDARY,
    RAIL_PINS,
    RAIL_SUN,
    RAIL_SITE,
}

enum class ControlKind {
    PINCH,

    TRIGGER,

    DRAG,

    TRIGGER_DRAG,

    FEET,
}

enum class TourSignal {
    PLANS_OPENED,
    PLOT_OPENED,
    ADD_OPENED,
    SHOPPING_OPENED,
    SETTINGS_OPENED,
    ALIGNED,
    TOOL_ADD,
    TOOL_SELECT,
    TOOL_MEASURE,
    TOOL_BOUNDARY,
    TOOL_PINS,
    TOOL_SUN,
    TOOL_SITE,

    PRACTICE_TAP,

    PRACTICE_DRAG,
}

enum class TourPractice(val signal: TourSignal) {
    TAP(TourSignal.PRACTICE_TAP),
    DRAG(TourSignal.PRACTICE_DRAG),
}

enum class TourCondition {
    MAIN_AREA,

    VOLUME,

    NOT_ALIGNED,
}

enum class TourEffect {
    SHOW_SUMMARY,
}

enum class TourLayout {
    CALLOUT,
    CENTER,

    CONTROLS,
}

data class TourStep(
    val id: String,
    val target: TourTarget? = null,
    val controls: List<ControlKind> = emptyList(),
    val await: TourSignal? = null,
    val requires: Set<TourCondition> = emptySet(),
    val effect: TourEffect? = null,
    val layout: TourLayout = if (target == null) TourLayout.CENTER else TourLayout.CALLOUT,
    val practice: TourPractice? = null,
) {
    fun appliesIn(context: Set<TourCondition>): Boolean = context.containsAll(requires)
}

data class TourState(val tour: TourId, val index: Int) {
    val steps: List<TourStep> get() = Tours.steps(tour)

    val step: TourStep get() = steps[index]

    fun position(context: Set<TourCondition>): Pair<Int, Int> {
        val shown = steps.withIndex().filter { (i, s) -> i == index || s.appliesIn(context) }
        return (shown.indexOfFirst { it.index == index } + 1) to shown.size
    }

    val isFirst: Boolean get() = index == 0

    val isLast: Boolean get() = index == steps.lastIndex
}

enum class TourEnd(val key: String) {
    FINISHED("finished"),

    SKIPPED("skipped"),

    REPLACED("replaced"),
}
