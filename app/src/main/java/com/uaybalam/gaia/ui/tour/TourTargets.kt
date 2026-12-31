package com.uaybalam.gaia.ui.tour

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.uaybalam.gaia.core.tour.TourTarget

class TourTargets {
    val bounds = mutableStateMapOf<TourTarget, Rect>()
}

val LocalTourTargets = staticCompositionLocalOf<TourTargets?> { null }

fun Modifier.tourTarget(target: TourTarget): Modifier =
    composed {
        val targets = LocalTourTargets.current
        if (targets == null) {
            Modifier
        } else {
            DisposableEffect(targets, target) { onDispose { targets.bounds.remove(target) } }
            Modifier.onGloballyPositioned { coordinates ->
                val rect = coordinates.boundsInRoot()
                if (targets.bounds[target] != rect) targets.bounds[target] = rect
            }
        }
    }
