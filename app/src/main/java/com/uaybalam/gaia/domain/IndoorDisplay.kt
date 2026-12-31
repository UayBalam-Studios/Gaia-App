package com.uaybalam.gaia.domain

import com.uaybalam.gaia.config.PlatformConfig
import com.uaybalam.gaia.config.PreviewClip
import com.uaybalam.gaia.config.PreviewMode
import com.uaybalam.gaia.config.VolumeSide
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class IndoorDisplay {
    private val _mode = MutableStateFlow(PlatformConfig.PREVIEW_MODE)
    val mode: StateFlow<PreviewMode> = _mode.asStateFlow()

    private val _depthM = MutableStateFlow(PlatformConfig.PREVIEW_DEPTH_M)

    val depthM: StateFlow<Double> = _depthM.asStateFlow()

    private val _clip = MutableStateFlow(PlatformConfig.PREVIEW_CLIP)

    val clip: StateFlow<PreviewClip> = _clip.asStateFlow()

    private val _inVolume = MutableStateFlow(false)

    val inVolume: StateFlow<Boolean> = _inVolume.asStateFlow()

    fun setInVolume(on: Boolean) {
        _inVolume.value = on
    }

    private val _volumeSide = MutableStateFlow(PlatformConfig.VOLUME_SIDE)

    val volumeSide: StateFlow<VolumeSide> = _volumeSide.asStateFlow()

    fun overrideVolumeSide(side: VolumeSide?) {
        _volumeSide.value = side ?: PlatformConfig.VOLUME_SIDE
    }

    fun overrideClip(clip: PreviewClip?) {
        _clip.value = clip ?: PlatformConfig.PREVIEW_CLIP
    }

    fun overrideMode(mode: PreviewMode?) {
        _mode.value = mode ?: PlatformConfig.PREVIEW_MODE
    }

    fun overrideDepth(depthM: Double?) {
        _depthM.value = depthM ?: PlatformConfig.PREVIEW_DEPTH_M
    }
}
