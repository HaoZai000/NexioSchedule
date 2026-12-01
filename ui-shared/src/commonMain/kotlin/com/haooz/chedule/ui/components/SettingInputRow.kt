package com.haooz.chedule.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.ui.components.text.material.Text
import kotlinx.coroutines.delay
import com.haooz.nexioui.theme.NexioTheme

/**
 * 设置页的行内输入行：左标签、右输入框同一行，两侧同为 17sp/Medium，行高与
 * 「添加课程」弹层的字段行一致（`start/end 16dp`，`top/bottom 14dp`）。
 *
 * [masked] 为 true 时默认掩码，明文只在输入/粘贴过程中出现，停手 [TYPING_REVEAL_MS]
 * 后立刻回掩码；失焦、窗口失焦、控件禁用时同样立即回掩码。
 */
@Composable
fun SettingInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String = "",
    enabled: Boolean = true,
    masked: Boolean = false,
    keyboardType: KeyboardType = if (masked) KeyboardType.Password else KeyboardType.Uri,
) {
    var typingVisible by remember { mutableStateOf(false) }
    var typingTick by remember { mutableIntStateOf(0) }
    var hadFocus by remember { mutableStateOf(false) }
    val theme = NexioTheme.colorScheme
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val visible = !masked || typingVisible

    LaunchedEffect(windowFocused, enabled) {
        if (!windowFocused || !enabled) typingVisible = false
    }
    // 每次按键都重启计时，停手 TYPING_REVEAL_MS 后回到掩码
    LaunchedEffect(typingTick) {
        if (typingVisible) {
            delay(TYPING_REVEAL_MS)
            typingVisible = false
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = theme.onSurface,
        )
        BasicTextField(
            value = value,
            onValueChange = {
                if (it.length <= 4096 && '\n' !in it && '\r' !in it) {
                    onValueChange(it)
                    if (masked) {
                        typingVisible = true
                        typingTick++
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .onFocusChanged {
                    if (hadFocus && !it.isFocused) typingVisible = false
                    hadFocus = it.isFocused
                },
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle(
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = theme.onSurface,
                textAlign = TextAlign.End,
            ),
            cursorBrush = SolidColor(theme.primary),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                autoCorrectEnabled = false,
            ),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterEnd) {
                    if (value.isEmpty()) Text(
                        hint,
                        fontSize = 17.sp,
                        color = theme.onSurfaceVariantSummary,
                        textAlign = TextAlign.End,
                    )
                    inner()
                }
            },
        )
    }
}

/** 输入过程中明文保持时长：够看清刚敲进去的几位，又不至于长时间暴露。 */
private const val TYPING_REVEAL_MS = 2_000L
