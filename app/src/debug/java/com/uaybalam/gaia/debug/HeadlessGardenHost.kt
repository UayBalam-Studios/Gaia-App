package com.uaybalam.gaia.debug

import android.view.Choreographer
import com.uaybalam.gaia.domain.GardenHost
import com.uaybalam.gaia.domain.GardenSession
import com.uaybalam.gaia.ecs.FrameDriver

class HeadlessGardenHost(private val frameDriver: () -> FrameDriver) : GardenHost {
    override val kind = "headless"

    private var running = false
    private val callback =
        object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!running) return
                frameDriver().tick(frameTimeNanos)
                Choreographer.getInstance().postFrameCallback(this)
            }
        }

    override fun open(session: GardenSession, onFailed: (String) -> Unit) {
        session.onGardenShown()
        running = true
        Choreographer.getInstance().postFrameCallback(callback)
        session.onSceneReady(tris = 0, items = 0)
    }

    override fun close(session: GardenSession) {
        running = false
        session.onGardenGone()
    }

    override fun minimizeWindow(): Boolean = false

    override fun restoreWindow(): Boolean = false

    override fun closeApp() {
        com.uaybalam.gaia.log.GaiaLog.evt("app_closed", "volume" to false, "planner" to false, "host" to kind)
    }
}
