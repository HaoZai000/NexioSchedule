package com.haooz.chedule.viewmodel

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel

/**
 * ViewModel 工厂 —— 跨平台。
 *
 * 这一层不可省：`viewModel()` 在 iOS 上抛未实现异常，也不能换成每页自建的 `remember`，否则破坏 Activity 级实例共享。
 *
 * Android 原样走 `viewModel()`；iOS / 桌面拿进程级单例（等价「整个 App 一个 Activity」）。这四个 VM 都无参构造、只依赖 `:core` 的 `CourseRepository`，单例是安全的。
 */
@Composable
expect fun courseViewModel(): CourseViewModel

@Composable
expect fun settingsViewModel(): SettingsViewModel

@Composable
expect fun scheduleViewModel(): ScheduleViewModel

@Composable
expect fun shiftViewModel(): ShiftViewModel

/** 进程级 ViewModel 容器（desktop / ios 用；Android 由 `LocalViewModelStoreOwner` 管着）。 */
internal object ViewModelSingletonHolder {
    val course: CourseViewModel by lazy { CourseViewModel() }
    val settings: SettingsViewModel by lazy { SettingsViewModel() }
    val schedule: ScheduleViewModel by lazy { ScheduleViewModel() }
    val shift: ShiftViewModel by lazy { ShiftViewModel() }
}
