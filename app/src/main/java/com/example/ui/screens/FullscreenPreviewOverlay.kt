package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.model.TelemetryCalculator
import com.example.ui.components.DotCanvasPreview
import com.example.ui.components.DotIconButton
import com.example.ui.components.DotPrimaryButton
import com.example.ui.state.StudioUiState
import com.example.ui.theme.DotSpacing

@Composable
fun FullscreenPreviewOverlay(
    state: StudioUiState,
    onToggleOverlay: () -> Unit,
    onMemoryTap: (Float, Float) -> Unit,
    onApply: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val isDarkBg = TelemetryCalculator.isDarkColor(state.config.backgroundColor)

    Box(modifier = Modifier.fillMaxSize()) {
        DotCanvasPreview(
            config = state.config,
            atmosphereBitmap = state.atmosphereBitmap,
            tilt = state.tilt,
            battery = state.battery,
            interactive = true,
            animateLive = true,
            showHomeOverlay = state.showHomeOverlay,
            onMemoryTap = onMemoryTap,
            modifier = Modifier.fillMaxSize(),
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = DotSpacing.Space4, vertical = DotSpacing.Space3),
            horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
        ) {
            DotIconButton(
                icon = if (state.showHomeOverlay) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = stringResource(R.string.cd_preview_overlay),
                onClick = onToggleOverlay,
                overArtwork = true,
                darkArtwork = isDarkBg,
                testTag = "fullscreen_toggle_overlay",
            )
            DotIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onClose,
                overArtwork = true,
                darkArtwork = isDarkBg,
                testTag = "fullscreen_close_button",
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = DotSpacing.Space6, vertical = DotSpacing.Space4),
            contentAlignment = Alignment.Center,
        ) {
            DotPrimaryButton(
                label = "Apply wallpaper",
                leadingIcon = Icons.Rounded.GridView,
                onClick = onApply,
                testTag = "fullscreen_apply_button",
            )
        }
    }
}
