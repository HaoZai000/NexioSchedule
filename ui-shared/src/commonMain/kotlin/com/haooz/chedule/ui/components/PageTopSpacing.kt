package com.haooz.chedule.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 文档页（二级及以下）顶栏下方到第一块内容的额外留白，唯一来源。
 *
 * 口径：`top = 状态栏 + CollapsedHeight + pageTopExtra(...)`；
 * SmallTitle：平板 12 / 手机 0；无小标题：平板 24 / 手机 12。
 */
fun pageTopExtra(isTablet: Boolean, hasSmallTitle: Boolean): Dp =
    if (hasSmallTitle) {
        if (isTablet) 12.dp else 0.dp
    } else {
        if (isTablet) 24.dp else 12.dp
    }
