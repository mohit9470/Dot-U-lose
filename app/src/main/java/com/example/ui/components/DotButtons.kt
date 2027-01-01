package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DotMotion
import com.example.ui.theme.DotRadius
import com.example.ui.theme.DotSize
import com.example.ui.theme.DotSpacing
import com.example.ui.theme.DotTextRoles
import com.example.ui.theme.GlassTier
import com.example.ui.theme.LocalDotChrome
import com.example.ui.theme.obsidianGlass

/**
 * Primary CTA: solid active-theme accent, 52dp height, crisp 14dp geometry, restrained 120ms press response.
 */
@Composable
fun DotPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    testTag: String? = null,
) {
    val chrome = LocalDotChrome.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.985f else 1f,
        animationSpec = tween(DotMotion.PRESS_MS, easing = DotMotion.EaseOut),
        label = "primary_scale",
    )
    val shape = RoundedCornerShape(14.dp)

    val tagged = if (testTag != null) modifier.testTag(testTag) else modifier
    Row(
        modifier = tagged
            .heightIn(min = DotSize.PrimaryButtonHeight)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(chrome.accent)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = chrome.onAccent.copy(alpha = 0.24f)),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = DotSpacing.Space5, vertical = DotSpacing.Space3),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = chrome.onAccent,
                modifier = Modifier.size(DotSize.IconCompact),
            )
            Spacer(modifier = Modifier.width(DotSpacing.Space2))
        }
        Text(
            text = label,
            style = DotTextRoles.Button,
            color = chrome.onAccent,
            maxLines = 1,
        )
    }
}

/**
 * Secondary CTA: tonal frosted surface with subtle 1dp hairline border, 48dp height.
 */
@Composable
fun DotSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    accentTinted: Boolean = false,
    testTag: String? = null,
) {
    val chrome = LocalDotChrome.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.985f else 1f,
        animationSpec = tween(DotMotion.PRESS_MS, easing = DotMotion.EaseOut),
        label = "secondary_scale",
    )
    val shape = RoundedCornerShape(14.dp)
    val fg = if (accentTinted) chrome.onAccentSoftContainer else chrome.onSurface
    val tagged = if (testTag != null) modifier.testTag(testTag) else modifier

    Row(
        modifier = tagged
            .heightIn(min = DotSize.SecondaryButtonHeight)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .alpha(if (enabled) 1f else 0.42f)
            .obsidianGlass(
                chrome = chrome,
                tier = GlassTier.REGULAR,
                shape = shape,
                cornerRadiusForHighlight = 14.dp,
                highlightedBorder = accentTinted,
                accentTint = accentTinted,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = chrome.onSurface.copy(alpha = 0.14f)),
                onClick = onClick,
            )
            .padding(horizontal = DotSpacing.Space4, vertical = DotSpacing.Space3),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (accentTinted) chrome.accent else fg,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(DotSpacing.Space2))
        }
        Text(
            text = label,
            style = DotTextRoles.Button,
            color = fg,
            maxLines = 1,
        )
    }
}

/**
 * Restrained destructive CTA: error-tinted hairline surface, never garish neon red.
 */
@Composable
fun DotDestructiveButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    testTag: String? = null,
) {
    val chrome = LocalDotChrome.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.985f else 1f,
        animationSpec = tween(DotMotion.PRESS_MS, easing = DotMotion.EaseOut),
        label = "destructive_scale",
    )
    val shape = RoundedCornerShape(14.dp)
    val tagged = if (testTag != null) modifier.testTag(testTag) else modifier

    Row(
        modifier = tagged
            .heightIn(min = DotSize.SecondaryButtonHeight)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .alpha(if (enabled) 1f else 0.38f)
            .clip(shape)
            .background(chrome.destructiveContainer.copy(alpha = 0.72f))
            .border(DotSize.Hairline, chrome.destructive.copy(alpha = 0.36f), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = chrome.destructive.copy(alpha = 0.2f)),
                onClick = onClick,
            )
            .padding(horizontal = DotSpacing.Space4, vertical = DotSpacing.Space3),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = chrome.destructive,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(DotSpacing.Space2))
        }
        Text(
            text = label,
            style = DotTextRoles.Button,
            color = chrome.destructive,
            maxLines = 1,
        )
    }
}

/**
 * Tertiary text action button with full 48dp accessible hit area.
 */
@Composable
fun DotTertiaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color? = null,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    val chrome = LocalDotChrome.current
    val fg = color ?: chrome.onSurfaceSecondary
    val tagged = if (testTag != null) modifier.testTag(testTag) else modifier

    Box(
        modifier = tagged
            .minimumInteractiveComponentSize()
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(DotRadius.SM))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = DotSpacing.Space3, vertical = DotSpacing.Space2),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = DotTextRoles.Button,
            color = fg,
            maxLines = 1,
        )
    }
}

/**
 * Consistent 48x48dp accessible icon button with optional frosted backing for overlays over artwork.
 */
@Composable
fun DotIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    iconSize: Dp = DotSize.IconCompact,
    overArtwork: Boolean = false,
    darkArtwork: Boolean = true,
    testTag: String? = null,
) {
    val chrome = LocalDotChrome.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(DotMotion.PRESS_MS, easing = DotMotion.EaseOut),
        label = "icon_btn_scale",
    )

    val resolvedTint = tint ?: when {
        overArtwork && darkArtwork -> Color(0xFFF3F5F7)
        overArtwork && !darkArtwork -> Color(0xFF1B2026)
        else -> chrome.onSurface
    }
    val visualBg = when {
        overArtwork && darkArtwork -> Color(0xFF0A0E14).copy(alpha = 0.62f)
        overArtwork && !darkArtwork -> Color(0xFFF6F2EA).copy(alpha = 0.78f)
        else -> Color.Transparent
    }
    val visualBorder = when {
        overArtwork && darkArtwork -> Color.White.copy(alpha = 0.16f)
        overArtwork && !darkArtwork -> Color.Black.copy(alpha = 0.12f)
        else -> Color.Transparent
    }

    val tagged = if (testTag != null) modifier.testTag(testTag) else modifier
    Box(
        modifier = tagged
            .size(DotSize.MinTouchTarget)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 24.dp),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(if (overArtwork) 36.dp else 40.dp)
                .clip(CircleShape)
                .background(visualBg)
                .then(
                    if (overArtwork) Modifier.border(DotSize.Hairline, visualBorder, CircleShape)
                    else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides resolvedTint) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = resolvedTint,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

/**
 * Compact geometric filter chip (10dp radius, never oversized full pills) with 48dp touch area.
 */
@Composable
fun DotFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    useAccentWhenSelected: Boolean = false,
    testTag: String? = null,
) {
    val chrome = LocalDotChrome.current
    val bg by animateColorAsState(
        targetValue = when {
            selected && useAccentWhenSelected -> chrome.accent
            selected -> chrome.onSurface
            else -> chrome.surface
        },
        animationSpec = DotMotion.stateSpec(),
        label = "chip_bg",
    )
    val fg by animateColorAsState(
        targetValue = when {
            selected && useAccentWhenSelected -> chrome.onAccent
            selected -> chrome.background
            else -> chrome.onSurfaceSecondary
        },
        animationSpec = DotMotion.stateSpec(),
        label = "chip_fg",
    )
    val borderColor = when {
        selected -> Color.Transparent
        else -> chrome.divider
    }
    val shape = RoundedCornerShape(10.dp)
    val tagged = if (testTag != null) modifier.testTag(testTag) else modifier

    Box(
        modifier = tagged
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 26.dp),
                onClick = onClick,
            )
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = DotSize.ChipVisualHeight)
                .clip(shape)
                .background(bg)
                .border(DotSize.Hairline, borderColor, shape)
                .padding(horizontal = DotSpacing.Space3, vertical = DotSpacing.Space2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = DotTextRoles.Label,
                color = fg,
                maxLines = 1,
            )
        }
    }
}
