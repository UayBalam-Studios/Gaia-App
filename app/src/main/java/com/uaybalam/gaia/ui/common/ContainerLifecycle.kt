package com.uaybalam.gaia.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.uaybalam.gaia.log.GaiaLog

@Composable
fun ContainerLifecycle(
    container: String,
    onShown: () -> Unit = {},
    onGone: () -> Unit = {},
    onForeground: () -> Unit = {},
    onBackground: () -> Unit = {},
) {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, container) {
        onShown()
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        GaiaLog.evt("lifecycle", "container" to container, "state" to "foreground")
                        onForeground()
                    }
                    Lifecycle.Event.ON_STOP -> {
                        GaiaLog.evt("lifecycle", "container" to container, "state" to "background")
                        onBackground()
                    }
                    else -> Unit
                }
            }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            onGone()
        }
    }
}
