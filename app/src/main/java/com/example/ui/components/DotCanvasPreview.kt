package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AtmosphereSourceBitmap
import com.example.engine.BatteryReading
import com.example.engine.DotRenderer
import com.example.engine.LiveFrameState
import com.example.engine.TiltReading
import com.example.engine.TouchRipple
import com.example.model.DotConfig
import com.example.model.DotStyle
import com.example.model.TelemetryCalculator

/**
 * Interactive Dot-Matrix wallpaper viewport using the exact shared [DotRenderer] engine.
 */
@Composable
fun DotCanvasPreview(
    config: DotConfig,
    atmosphereBitmap: AtmosphereSourceBitmap?,
    modifier: Modifier = Modifier,
    tilt: TiltReading = TiltReading(),
    battery: BatteryReading = BatteryReading(),
    interactive: Boolean = true,
    animateLive: Boolean = true,
    spacingScale: Float = 1f,
    showHomeOverlay: Boolean = false,
    onMemoryTap: ((Float, Float) -> Unit)? = null,
) {
    val renderer = remember { DotRenderer() }
    val density = LocalDensity.current.density
    val ripples = remember { mutableStateListOf<TouchRipple>() }
    var timeSec by remember { mutableFloatStateOf(0.8f) }

    val shouldRunClock = animateLive && config.style == DotStyle.LIVE_INTERACTIVE &&
        (config.ambientPulse || config.tiltReactive || (config.chargingPulse && battery.isCharging) || ripples.isNotEmpty())

    LaunchedEffect(shouldRunClock) {
        if (!shouldRunClock) return@LaunchedEffect
        val originNanos = System.nanoTime() - (timeSec * 1_000_000_000L).toLong()
        while (true) {
            withFrameNanos { frameTime ->
                timeSec = ((frameTime - originNanos) / 1_000_000_000.0).toFloat()
                ripples.removeAll { timeSec - it.startTimeSec > 1.9f }
            }
        }
    }

    val captureRipples = interactive && config.style == DotStyle.LIVE_INTERACTIVE && config.touchRipple
    val captureMemory = interactive && config.memoryTrailConfig.enabled && onMemoryTap != null

    val gestureModifier = if (captureRipples || captureMemory) {
        Modifier.pointerInput(captureRipples, captureMemory) {
            detectTapGestures { offset ->
                if (size.width > 0 && size.height > 0) {
                    val xFrac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val yFrac = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                    if (captureRipples) {
                        ripples.add(
                            TouchRipple(
                                xFraction = xFrac,
                                yFraction = yFrac,
                                startTimeSec = timeSec,
                            ),
                        )
                        if (ripples.size > 6) ripples.removeAt(0)
                    }
                    if (captureMemory) {
                        onMemoryTap(xFrac, yFrac)
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Box(modifier = modifier.then(gestureModifier)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val frame = LiveFrameState(
                timeSec = timeSec,
                tiltX = tilt.x,
                tiltY = tilt.y,
                isCharging = battery.isCharging,
                batteryLevel = battery.level,
                ripples = ripples.toList(),
            )
            drawIntoCanvas { composeCanvas ->
                renderer.draw(
                    canvas = composeCanvas.nativeCanvas,
                    width = size.width,
                    height = size.height,
                    density = density,
                    config = config,
                    atmosphereBitmap = atmosphereBitmap,
                    liveState = frame,
                    spacingScale = spacingScale,
                )
            }
        }

        AnimatedVisibility(
            visible = showHomeOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            HomeScreenLegibilityOverlay(
                config = config,
                battery = battery,
            )
        }
    }
}

/**
 * Simulated Android Material You clock, status pill, and icon dock to verify dot-grid legibility.
 */
@Composable
private fun HomeScreenLegibilityOverlay(
    config: DotConfig,
    battery: BatteryReading,
) {
    val isDark = TelemetryCalculator.isDarkColor(config.backgroundColor)
    val fg = if (isDark) Color(0xFFF5F5F5) else Color(0xFF17191C)
    val subtleFg = fg.copy(alpha = 0.72f)
    val chipBg = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
    val chipBorder = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.12f)
    val accent = Color(config.accentColor)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 18.dp),
        ) {
            Text(
                text = "THU · DEC 31",
                style = MaterialTheme.typography.labelLarge,
                color = subtleFg,
                letterSpacing = 2.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "09:41",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 64.sp,
                    lineHeight = 66.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-2).sp,
                ),
                color = fg,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(chipBg)
                    .border(1.dp, chipBorder, RoundedCornerShape(100.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "${(battery.level * 100).toInt()}% · Focus Mode",
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(chipBg)
                .border(1.dp, chipBorder, RoundedCornerShape(26.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OverlayAppIcon(Icons.Rounded.Call, "Phone", fg, chipBg)
            OverlayAppIcon(Icons.Rounded.ChatBubbleOutline, "Msgs", fg, chipBg)
            OverlayAppIcon(Icons.Rounded.Explore, "Web", fg, chipBg)
            OverlayAppIcon(Icons.Rounded.GraphicEq, "Audio", accent, chipBg)
            OverlayAppIcon(Icons.Rounded.CameraAlt, "Lens", fg, chipBg)
        }
    }
}

@Composable
private fun OverlayAppIcon(
    icon: ImageVector,
    label: String,
    tint: Color,
    circleBg: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(circleBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint.copy(alpha = 0.85f),
            maxLines = 1,
        )
    }
}

@Composable
fun MiniDotThumbnail(
    config: DotConfig,
    atmosphereBitmap: AtmosphereSourceBitmap?,
    modifier: Modifier = Modifier,
) {
    DotCanvasPreview(
        config = config,
        atmosphereBitmap = atmosphereBitmap,
        modifier = modifier,
        interactive = false,
        animateLive = false,
        spacingScale = 0.56f,
        showHomeOverlay = false,
    )
}
