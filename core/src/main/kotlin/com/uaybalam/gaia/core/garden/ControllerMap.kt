package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.config.ControllerConfig
import kotlin.math.abs
import kotlin.math.max

enum class PadCommand(val evt: String) {
    TURN_LEFT("turn_left"),
    TURN_RIGHT("turn_right"),
    TURN_QUARTER("turn_quarter"),
    RAISE("raise"),
    LOWER("lower"),
    NUDGE_FORWARD("nudge_forward"),
    NUDGE_BACK("nudge_back"),
    NUDGE_LEFT("nudge_left"),
    NUDGE_RIGHT("nudge_right"),

    PRIMARY("primary"),

    CANCEL("cancel"),
    DUPLICATE("duplicate"),
    DELETE("delete"),
    BRING_HERE("bring_here"),
    UNDO("undo"),
    REDO("redo"),

    HIDE_PLAN("hide_plan"),

    CALL_DOCK("call_dock"),
}

class ControllerMap {
    private var lastA = false
    private var lastB = false
    private var lastX = false
    private var lastY = false
    private var lastLeftStick = false
    private var lastRightStick = false
    private var stick = NONE
    private var nextRepeatMs = 0L

    fun update(
        a: Boolean,
        b: Boolean,
        x: Boolean,
        y: Boolean,
        leftTrigger: Boolean,
        leftGrip: Boolean,
        stickX: Double,
        stickY: Double,
        nowMs: Long,
        leftStickPress: Boolean = false,
        rightStickPress: Boolean = false,
    ): List<PadCommand> {
        var out: MutableList<PadCommand>? = null
        fun add(command: PadCommand) {
            (out ?: ArrayList<PadCommand>(2).also { out = it }).add(command)
        }
        val modifier = if (leftTrigger) TRIGGER else if (leftGrip) GRIP else PLAIN
        if (a && !lastA) add(pick(modifier, PadCommand.PRIMARY, PadCommand.DUPLICATE, PadCommand.RAISE))
        if (b && !lastB) add(pick(modifier, PadCommand.CANCEL, PadCommand.DELETE, PadCommand.LOWER))
        if (x && !lastX) add(pick(modifier, PadCommand.TURN_LEFT, PadCommand.UNDO, PadCommand.TURN_QUARTER))
        if (y && !lastY) add(pick(modifier, PadCommand.TURN_RIGHT, PadCommand.REDO, PadCommand.BRING_HERE))
        if (leftStickPress && !lastLeftStick) add(PadCommand.HIDE_PLAN)
        if (rightStickPress && !lastRightStick) add(PadCommand.CALL_DOCK)
        lastA = a
        lastB = b
        lastX = x
        lastY = y
        lastLeftStick = leftStickPress
        lastRightStick = rightStickPress
        stickCommand(stickX, stickY, nowMs)?.let(::add)
        return out ?: emptyList()
    }

    private fun pick(modifier: Int, plain: PadCommand, trigger: PadCommand, grip: PadCommand): PadCommand =
        when (modifier) {
            TRIGGER -> trigger
            GRIP -> grip
            else -> plain
        }

    private fun stickCommand(sx: Double, sy: Double, nowMs: Long): PadCommand? {
        val magnitude = max(abs(sx), abs(sy))
        if (stick != NONE && magnitude < ControllerConfig.STICK_OFF) {
            stick = NONE
            return null
        }
        if (magnitude < ControllerConfig.STICK_ON) return if (stick != NONE) repeat(nowMs) else null
        val direction = if (abs(sx) >= abs(sy)) (if (sx < 0) LEFT else RIGHT) else (if (sy > 0) UP else DOWN)
        if (direction != stick) {
            stick = direction
            nextRepeatMs = nowMs + ControllerConfig.REPEAT_DELAY_MS
            return nudge(direction)
        }
        return repeat(nowMs)
    }

    private fun repeat(nowMs: Long): PadCommand? {
        if (nowMs < nextRepeatMs) return null
        nextRepeatMs = nowMs + ControllerConfig.REPEAT_MS
        return nudge(stick)
    }

    private fun nudge(direction: Int): PadCommand =
        when (direction) {
            LEFT -> PadCommand.NUDGE_LEFT
            RIGHT -> PadCommand.NUDGE_RIGHT
            UP -> PadCommand.NUDGE_FORWARD
            else -> PadCommand.NUDGE_BACK
        }

    fun reset(a: Boolean = false, b: Boolean = false, x: Boolean = false, y: Boolean = false) {
        lastA = a
        lastB = b
        lastX = x
        lastY = y
        lastLeftStick = false
        lastRightStick = false
        stick = NONE
    }

    private companion object {
        const val PLAIN = 0
        const val TRIGGER = 1
        const val GRIP = 2
        const val NONE = 0
        const val LEFT = 1
        const val RIGHT = 2
        const val UP = 3
        const val DOWN = 4
    }
}
