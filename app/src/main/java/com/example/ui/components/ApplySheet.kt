package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.WallpaperTarget
import com.example.model.DotStyle
import com.example.ui.theme.DotRadius
import com.example.ui.theme.DotSize
import com.example.ui.theme.DotSpacing
import com.example.ui.theme.DotTextRoles
import com.example.ui.theme.GlassTier
import com.example.ui.theme.LocalDotChrome
import com.example.ui.theme.obsidianGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplyWallpaperSheet(
    currentStyle: DotStyle,
    isExporting: Boolean,
    onApplyStatic: (WallpaperTarget) -> Unit,
    onSetLiveWallpaper: () -> Unit,
    onExportPng: () -> Unit,
    onDismiss: () -> Unit,
) {
    val chrome = LocalDotChrome.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = DotRadius.XL, topEnd = DotRadius.XL),
        containerColor = chrome.glassThickFill,
        contentColor = chrome.onSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = DotSpacing.Space3, bottom = DotSpacing.Space2)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(chrome.glassBorder.copy(alpha = 0.24f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = DotSpacing.ScreenMarginCompact)
                .padding(bottom = DotSpacing.Space6),
            verticalArrangement = Arrangement.spacedBy(DotSpacing.Space3),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Apply wallpaper",
                        style = DotTextRoles.Heading2,
                        color = chrome.onSurface,
                    )
                    Text(
                        text = if (currentStyle == DotStyle.LIVE_INTERACTIVE) {
                            "Interactive live engine or native PNG export"
                        } else {
                            "Crisp native-resolution image or live engine"
                        },
                        style = DotTextRoles.BodyMedium,
                        color = chrome.onSurfaceSecondary,
                    )
                }
                if (isExporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = chrome.accent,
                    )
                }
            }

            Spacer(modifier = Modifier.height(DotSpacing.Space1))

            // Primary action: Live or Home & Lock depending on current style
            if (currentStyle == DotStyle.LIVE_INTERACTIVE) {
                DotPrimaryButton(
                    label = stringResource(R.string.action_set_live),
                    leadingIcon = Icons.Rounded.AutoAwesome,
                    enabled = !isExporting,
                    onClick = onSetLiveWallpaper,
                    testTag = "apply_live_button",
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                DotPrimaryButton(
                    label = "Apply to Home & Lock",
                    leadingIcon = Icons.Rounded.Smartphone,
                    enabled = !isExporting,
                    onClick = { onApplyStatic(WallpaperTarget.BOTH) },
                    testTag = "apply_both_button",
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Secondary list rows separated by subtle hairline dividers (no repetitive bordered cards)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .obsidianGlass(
                        chrome = chrome,
                        tier = GlassTier.REGULAR,
                        shape = RoundedCornerShape(DotRadius.MD),
                        cornerRadiusForHighlight = DotRadius.MD,
                    ),
            ) {
                if (currentStyle == DotStyle.LIVE_INTERACTIVE) {
                    SheetActionItem(
                        icon = Icons.Rounded.Smartphone,
                        title = stringResource(R.string.action_both_screens),
                        subtitle = "Render static AMOLED PNG to Home & Lock",
                        enabled = !isExporting,
                        testTag = "apply_both_button",
                        onClick = { onApplyStatic(WallpaperTarget.BOTH) },
                    )
                } else {
                    SheetActionItem(
                        icon = Icons.Rounded.AutoAwesome,
                        title = stringResource(R.string.action_set_live),
                        subtitle = "Interactive engine · touch, tilt & charging",
                        enabled = !isExporting,
                        testTag = "apply_live_button",
                        onClick = onSetLiveWallpaper,
                    )
                }
                HairlineDivider(modifier = Modifier.padding(horizontal = DotSpacing.Space4))
                SheetActionItem(
                    icon = Icons.Rounded.Home,
                    title = stringResource(R.string.action_home_screen),
                    subtitle = "Set on home screen only",
                    enabled = !isExporting,
                    testTag = "apply_home_button",
                    onClick = { onApplyStatic(WallpaperTarget.HOME) },
                )
                HairlineDivider(modifier = Modifier.padding(horizontal = DotSpacing.Space4))
                SheetActionItem(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.action_lock_screen),
                    subtitle = "Set on lock screen only",
                    enabled = !isExporting,
                    testTag = "apply_lock_button",
                    onClick = { onApplyStatic(WallpaperTarget.LOCK) },
                )
                HairlineDivider(modifier = Modifier.padding(horizontal = DotSpacing.Space4))
                SheetActionItem(
                    icon = Icons.Rounded.Download,
                    title = stringResource(R.string.action_export_png),
                    subtitle = "Save lossless PNG to Pictures/DotMatrix",
                    enabled = !isExporting,
                    testTag = "export_png_button",
                    onClick = onExportPng,
                )
            }
        }
    }
}

@Composable
private fun SheetActionItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val chrome = LocalDotChrome.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = DotSpacing.Space4, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space3),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = chrome.onSurface,
            modifier = Modifier.size(DotSize.IconCompact),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = DotTextRoles.Title.copy(fontSize = DotTextRoles.BodyLarge.fontSize),
                color = chrome.onSurface,
            )
            Text(
                text = subtitle,
                style = DotTextRoles.Supporting.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                color = chrome.onSurfaceSecondary,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = chrome.onSurfaceSecondary.copy(alpha = 0.65f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun SavePresetDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val chrome = LocalDotChrome.current
    var name by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(DotRadius.LG),
        containerColor = chrome.glassThickFill,
        title = {
            Text(
                text = "Save to Vault",
                style = DotTextRoles.Heading3,
                color = chrome.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DotSpacing.Space3)) {
                Text(
                    text = "Store this dot configuration locally on your device.",
                    style = DotTextRoles.BodyMedium,
                    color = chrome.onSurfaceSecondary,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 32) name = it },
                    singleLine = true,
                    shape = RoundedCornerShape(DotRadius.SM),
                    textStyle = DotTextRoles.BodyLarge,
                    label = { Text("Preset name", style = DotTextRoles.Label) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = chrome.accent,
                        unfocusedBorderColor = chrome.divider,
                        focusedLabelColor = chrome.accent,
                        unfocusedLabelColor = chrome.onSurfaceSecondary,
                        cursorColor = chrome.accent,
                        focusedTextColor = chrome.onSurface,
                        unfocusedTextColor = chrome.onSurface,
                        focusedContainerColor = chrome.surfaceSubtle,
                        unfocusedContainerColor = chrome.surfaceSubtle,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = DotSize.TextFieldHeight)
                        .testTag("preset_name_input"),
                )
            }
        },
        confirmButton = {
            DotPrimaryButton(
                label = stringResource(R.string.action_save_preset),
                onClick = { onConfirm(name) },
                testTag = "confirm_save_preset_button",
            )
        },
        dismissButton = {
            DotTertiaryButton(
                label = stringResource(R.string.action_cancel),
                onClick = onDismiss,
            )
        },
    )
}

@Composable
fun ConfirmDeleteDialog(
    presetName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val chrome = LocalDotChrome.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(DotRadius.LG),
        containerColor = chrome.glassThickFill,
        title = {
            Text(
                text = "Delete preset?",
                style = DotTextRoles.Heading3,
                color = chrome.onSurface,
            )
        },
        text = {
            Text(
                text = "Remove \"$presetName\" from your local Vault. This cannot be undone.",
                style = DotTextRoles.BodyMedium,
                color = chrome.onSurfaceSecondary,
            )
        },
        confirmButton = {
            DotDestructiveButton(
                label = stringResource(R.string.action_delete),
                onClick = onConfirm,
                testTag = "confirm_delete_preset_button",
            )
        },
        dismissButton = {
            DotTertiaryButton(
                label = stringResource(R.string.action_cancel),
                onClick = onDismiss,
            )
        },
    )
}
