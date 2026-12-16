package com.haooz.chedule.ui.web

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

typealias WebHostFactory = @Composable (WebHostConfig, WebHostEvents) -> WebHost

val LocalWebHostFactory = staticCompositionLocalOf<WebHostFactory?> { null }
