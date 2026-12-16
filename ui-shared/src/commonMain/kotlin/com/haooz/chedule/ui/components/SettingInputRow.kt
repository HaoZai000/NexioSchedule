package com.haooz.chedule.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.nexioui.nativetextfield.NativeTextField
import com.haooz.nexioui.theme.NexioTheme

/**
 * 设置页行内输入行：左标签、右输入框同行，17sp/Medium，行高与「添加课程」字段行一致
 * （左右 16dp、上下 14dp）。
 *
 * [masked] 为 true 时聚焦显示明文，失焦恢复掩码。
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
    /** 标签下方的附加操作（如 Cookie 字段的「前往获取」）。 */
    action: (@Composable () -> Unit)? = null,
) {
    val theme = NexioTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(if (action == null) 1f else 0.34f),
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = theme.onSurface,
        )
        if (action == null) {
            NativeTextField(
                value = value,
                onValueChange = {
                    if (it.length <= 4096 && '\n' !in it && '\r' !in it) {
                        onValueChange(it)
                    }
                },
                modifier = Modifier.fillMaxWidth(0.65f),
                hint = hint,
                textStyle = TextStyle(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = theme.onSurface,
                ),
                singleLine = true,
                textAlign = TextAlign.End,
                enabled = enabled,
                password = masked && !focused,
                onFocusChanged = { focused = it },
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    autoCorrectEnabled = false,
                ),
            )
        } else {
            Row(
                modifier = Modifier.weight(0.66f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                NativeTextField(
                    value = value,
                    onValueChange = {
                        if (it.length <= 4096 && '\n' !in it && '\r' !in it) {
                            onValueChange(it)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    hint = hint,
                    textStyle = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = theme.onSurface,
                    ),
                    singleLine = true,
                    textAlign = TextAlign.End,
                    enabled = enabled,
                    password = masked && !focused,
                    onFocusChanged = { focused = it },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        autoCorrectEnabled = false,
                    ),
                )
                Spacer(Modifier.width(8.dp))
                action()
            }
        }
    }
}
