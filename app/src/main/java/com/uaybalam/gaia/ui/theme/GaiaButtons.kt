package com.uaybalam.gaia.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import com.pico.spatial.ui.design.ButtonColors
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.SwitchColors
import com.pico.spatial.ui.design.SwitchDefaults
import com.uaybalam.gaia.config.VisualConfig

object GaiaButtons {
    val pill: Shape = CircleShape

    @Composable
    fun primary(): ButtonColors =
        ButtonDefaults.buttonColors(
            containerColor = VisualConfig.primaryFill,
            contentColor = VisualConfig.onPrimaryFill,
        )

    @Composable
    fun secondary(): ButtonColors =
        ButtonDefaults.buttonColors(
            containerColor = PicoTheme.colorScheme.fillSecondary,
            contentColor = PicoTheme.colorScheme.labelPrimary,
        )

    @Composable
    fun row(): ButtonColors =
        ButtonDefaults.buttonColors(
            containerColor = VisualConfig.buyRowFill,
            contentColor = PicoTheme.colorScheme.labelPrimary,
        )

    @Composable
    fun dangerIcon(): ButtonColors =
        IconButtonDefaults.iconButtonColors(containerColor = VisualConfig.deleteFill, contentColor = VisualConfig.deleteIcon)

    @Composable
    fun dangerIconSolid(): ButtonColors =
        IconButtonDefaults.iconButtonColors(containerColor = VisualConfig.dangerFill, contentColor = VisualConfig.onDangerFill)

    @Composable
    fun nudgeIcon(): ButtonColors =
        IconButtonDefaults.iconButtonColors(
            containerColor = VisualConfig.nudgeFill,
            contentColor = PicoTheme.colorScheme.labelPrimary,
        )

    @Composable
    fun danger(): ButtonColors =
        ButtonDefaults.buttonColors(containerColor = VisualConfig.dangerFill, contentColor = VisualConfig.onDangerFill)

    @Composable
    fun dangerRow(): ButtonColors =
        ButtonDefaults.buttonColors(containerColor = VisualConfig.paneDangerFill, contentColor = VisualConfig.deleteIcon)

    @Composable
    fun headerIcon(selected: Boolean): ButtonColors =
        IconButtonDefaults.iconButtonColors(
            containerColor = if (selected) VisualConfig.headerSelected else VisualConfig.secondaryButton,
            contentColor = PicoTheme.colorScheme.labelPrimary,
        )

    @Composable
    fun barIcon(selected: Boolean): ButtonColors =
        IconButtonDefaults.iconButtonColors(
            containerColor = if (selected) VisualConfig.headerSelected else VisualConfig.previewBarButton,
            contentColor = VisualConfig.white,
        )

    @Composable
    fun onPlate(): ButtonColors =
        ButtonDefaults.buttonColors(containerColor = VisualConfig.previewBarButton, contentColor = VisualConfig.white)

    @Composable
    fun switchColors(): SwitchColors = SwitchDefaults.switchColors(checkedTrackColor = VisualConfig.switchOn)

    @Composable
    fun roundIcon(selected: Boolean = false): ButtonColors =
        IconButtonDefaults.iconButtonColors(
            containerColor = if (selected) VisualConfig.selectedButton else VisualConfig.secondaryButton,
            contentColor = PicoTheme.colorScheme.labelPrimary,
        )
}
