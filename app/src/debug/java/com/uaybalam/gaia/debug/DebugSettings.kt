package com.uaybalam.gaia.debug

import android.content.Context
import androidx.core.content.edit

class DebugSettings(context: Context) {
    private val prefs = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    var headlessHost: Boolean
        get() = prefs.getString(GARDEN_HOST, null) == HEADLESS
        set(value) = prefs.edit { putString(GARDEN_HOST, if (value) HEADLESS else STAGE) }

    var fakeHmd: Boolean
        get() = prefs.getString(HMD, null) == FAKE
        set(value) = prefs.edit { putString(HMD, if (value) FAKE else PROVIDER) }

    var probeContent: Boolean
        get() = prefs.getBoolean(PROBE_CONTENT, false)
        set(value) = prefs.edit { putBoolean(PROBE_CONTENT, value) }

    var probesTool: Boolean
        get() = prefs.getBoolean(PROBES_TOOL, false)
        set(value) = prefs.edit { putBoolean(PROBES_TOOL, value) }

    var linkOpener: String
        get() = prefs.getString(LINK_OPENER, REAL) ?: REAL
        set(value) = prefs.edit { putString(LINK_OPENER, value) }

    var anchors: String?
        get() = prefs.getString(ANCHORS, null)
        set(value) = prefs.edit { putString(ANCHORS, value) }

    var anchorMode: String
        get() = prefs.getString(ANCHOR_MODE, FakeAnchorStore.MODE_OK) ?: FakeAnchorStore.MODE_OK
        set(value) = prefs.edit { putString(ANCHOR_MODE, value) }

    var sunTz: String?
        get() = prefs.getString(SUN_TZ, null)
        set(value) = prefs.edit { putString(SUN_TZ, value) }

    var groundMode: String?
        get() = prefs.getString(GROUND_MODE, null)
        set(value) = prefs.edit { putString(GROUND_MODE, value) }

    var previewMode: String?
        get() = prefs.getString(PREVIEW_MODE, null)
        set(value) = prefs.edit { putString(PREVIEW_MODE, value) }

    var previewDepth: String?
        get() = prefs.getString(PREVIEW_DEPTH, null)
        set(value) = prefs.edit { putString(PREVIEW_DEPTH, value) }

    var previewClip: String?
        get() = prefs.getString(PREVIEW_CLIP, null)
        set(value) = prefs.edit { putString(PREVIEW_CLIP, value) }

    var exporter: String
        get() = prefs.getString(EXPORTER, REAL) ?: REAL
        set(value) = prefs.edit { putString(EXPORTER, value) }

    var picker: String
        get() = prefs.getString(PICKER, REAL) ?: REAL
        set(value) = prefs.edit { putString(PICKER, value) }

    var probeAnchorId: String?
        get() = prefs.getString(PROBE_ANCHOR, null)
        set(value) = prefs.edit { putString(PROBE_ANCHOR, value) }

    fun putProbeResult(key: String, value: String) = prefs.edit { putString(RESULT_PREFIX + key, value) }

    private companion object {
        const val NAME = "gaia_debug"
        const val GARDEN_HOST = "garden_host"
        const val HEADLESS = "headless"
        const val STAGE = "stage"
        const val HMD = "hmd"
        const val FAKE = "fake"
        const val PROVIDER = "provider"
        const val PROBE_CONTENT = "probe_content"
        const val PROBES_TOOL = "probes_tool"
        const val LINK_OPENER = "link_opener"
        const val ANCHORS = "anchors"
        const val ANCHOR_MODE = "anchor_mode"
        const val REAL = "real"
        const val PROBE_ANCHOR = "probe_anchor"
        const val SUN_TZ = "sun_tz"
        const val GROUND_MODE = "ground_mode"
        const val PREVIEW_MODE = "preview_mode"
        const val PREVIEW_DEPTH = "preview_depth"
        const val PREVIEW_CLIP = "preview_clip"
        const val EXPORTER = "exporter"
        const val PICKER = "picker"
        const val RESULT_PREFIX = "probe_result_"
    }
}
