package com.haooz.chedule.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.haooz.nexioui.card.CardColors
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.overlaydialog.LocalNexioDialogContentBackdrop
import com.haooz.nexioui.theme.NexioTheme

/**
 * 浮层内**大卡**的底色，按宿主区分：
 *
 * - OverlayDialog：浅色 6% 黑，深色 10% 白
 * - BottomSheet：浅色 65% 白，深色 50% 的 #484848。
 *
 * 宿主判定用 NexioUI 的 `LocalNexioDialogContentBackdrop`
 * 底部弹窗（包括弹窗里再开的对话框之外的场景）保持 null。
 */
@Composable
fun overlayCardColor(): Color {
    val inDialog = LocalNexioDialogContentBackdrop.current != null
    return if (inDialog) {
        if (NexioTheme.isDark) {
            Color.White.copy(alpha = 0.1f)
        } else {
            Color.Black.copy(alpha = 0.06f)
        }
    } else {
        if (!NexioTheme.isDark) {
            Color.White.copy(alpha = 0.65f)
        } else {
            Color(0xFF484848).copy(alpha = 0.5f)
        }
    }
}

/** [overlayCardColor] 的 [CardColors] 版本，内容色统一取 onSurface。 */
@Composable
fun overlayCardColors(): CardColors = CardDefaults.defaultColors(
    color = overlayCardColor(),
    contentColor = NexioTheme.colorScheme.onSurface,
)
