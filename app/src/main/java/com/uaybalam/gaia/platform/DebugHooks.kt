package com.uaybalam.gaia.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.uaybalam.gaia.data.anchors.AnchorStore
import com.uaybalam.gaia.data.export.Exporter
import com.uaybalam.gaia.data.files.DocumentPicker
import com.uaybalam.gaia.data.ground.GroundSource
import com.uaybalam.gaia.data.hmd.HmdPoseSource
import com.uaybalam.gaia.data.links.LinkOpener
import com.uaybalam.gaia.domain.GardenHost
import com.uaybalam.gaia.ecs.FrameDriver
import com.uaybalam.gaia.ecs.GardenAssembler
import com.uaybalam.gaia.ecs.GestureSink
import java.time.ZoneId

data class DebugCommand(val cmd: String, val arg: String?)

interface DebugHooks {
    fun install(container: AppContainer)

    fun gardenHost(): GardenHost?

    fun hmdPoseSource(): HmdPoseSource?

    fun anchorStore(): AnchorStore?

    fun linkOpener(): LinkOpener?

    fun sunZone(): ZoneId?

    fun groundSource(): GroundSource?

    fun exporter(): Exporter?

    fun documentPicker(): DocumentPicker?

    fun onWindowKey(code: Int, ctrl: Boolean, shift: Boolean)

    fun onMapDrawn(nanos: Long, shapes: Int)

    fun gestureSink(): GestureSink?

    fun frameObserver(): FrameDriver.Observer?

    fun onGardenAssembled(scene: GardenAssembler)

    fun onGardenDisposed()

    val hasProbes: Boolean

    @Composable
    fun DockProbes(modifier: Modifier)

    @Composable
    fun plannerProbeShowing(): Boolean

    @Composable
    fun PlannerProbe(modifier: Modifier)

    @Composable
    fun volumeProbeShowing(): Boolean

    @Composable
    fun VolumeProbe(modifier: Modifier)
}
