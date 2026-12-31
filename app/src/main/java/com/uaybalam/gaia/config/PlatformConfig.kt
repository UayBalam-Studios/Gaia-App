package com.uaybalam.gaia.config

import com.pico.spatial.ui.foundation.gesture.data.InteractionKind
import com.pico.spatial.ui.platform.ability.UpperLimbRenderMode
import com.uaybalam.gaia.core.garden.PressInput

enum class TapSpace { STAGE, VIEW_LOCAL }

enum class LightMode { LIT_SHADOWS, LIT, UNLIT_BAKED }

enum class FadeMode { OPACITY, OUTLINES, NONE }

enum class AnchorPersist { NONE, SESSION, RESTART, REBOOT }

enum class GroundMode { FLAT, PLANES }

enum class PreviewMode { SPATIAL_VIEW, MAP_2D }

enum class PreviewAttach { ATTACHMENTS, QUADS }

enum class PreviewBg { TRANSPARENT, OPAQUE }

enum class PreviewClip { PORTAL, NONE }

enum class BuyFromStage { DIRECT, LEAVE }

enum class VolumeSide { LEFT, RIGHT, TOP, BOTTOM, SYSTEM }

enum class ExportMode { MEDIASTORE, APP_EXTERNAL, NONE }

object PlatformConfig {
    const val YAW_SIGN = 1.0

    val UPPER_LIMB_MODE = UpperLimbRenderMode.Visible
    const val MINIMIZE_OK = false

    val TAP_SPACE = TapSpace.VIEW_LOCAL

    val RAY_KINDS: Set<InteractionKind> = setOf(InteractionKind.RayBasedPinch, InteractionKind.Pointer)

    val DIRECT_KINDS: Set<InteractionKind> = setOf(InteractionKind.DirectPinch, InteractionKind.Poke)

    fun inputOf(kind: InteractionKind): PressInput =
        when (kind) {
            InteractionKind.GazePinch -> PressInput.GAZE
            in DIRECT_KINDS -> PressInput.DIRECT
            else -> PressInput.RAY
        }

    const val TRIGGER_DOWN = 0.6f

    const val LEFT_TRIGGER_GRACE_MS = 500L

    const val STICK_UP_SIGN = 1.0
    val LIGHT_MODE = LightMode.LIT_SHADOWS

    const val FLIP_V = true
    const val WINDING_CCW = true

    const val KEEP_TEXTURE_BITMAPS = true

    const val ITEM_HOVER = true
    val FADE_MODE = FadeMode.NONE

    val FADES_ON: Boolean get() = FADE_MODE != FadeMode.NONE

    const val PREVIEW_SOLID_LAWN = true
    const val ANCHORS_AVAILABLE = false
    val ANCHOR_PERSIST = AnchorPersist.NONE
    const val ANCHOR_TRANSFORM_LIVE = false
    val GROUND_MODE = GroundMode.FLAT

    const val DOCK_DP_PER_M = 1600.0

    const val TWIST_YAW_SIGN = -1.0

    val PREVIEW_MODE = PreviewMode.SPATIAL_VIEW

    const val WINDOW_DP_PER_M = 1250.0
    const val PREVIEW_DEPTH_M = 0.20

    val PREVIEW_CLIP = PreviewClip.PORTAL

    const val PORTAL_SHADOWS = false
    val PREVIEW_ATTACH = PreviewAttach.QUADS
    val PREVIEW_BG = PreviewBg.OPAQUE
    val BUY_FROM_STAGE = BuyFromStage.LEAVE
    const val STAGE_FADE = false
    const val TRACKING_STATE_AVAILABLE = false
    val INTENT_FLAGS = emptyList<Int>()

    const val PICKER_AVAILABLE = false

    val EXPORT_MODE = ExportMode.MEDIASTORE

    const val KEY_EVENTS = true

    val VOLUME_SIDE = VolumeSide.LEFT

    const val VIEWPOINT_YAW_SIGN = 1.0
}
