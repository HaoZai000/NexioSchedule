package com.haooz.chedule.viewmodel

import androidx.compose.runtime.Composable

/**
 * iOS：进程级单例。iOS 无 Activity / `LocalViewModelStoreOwner`，`viewModel()` 会抛 `UnsupportedOperationException`
 * （见 `ViewModelFactory` 的 KDoc），故退为进程级单例，实例边界与 Android 单 Activity 架构一致。
 * 副作用：页面退出不清 VM；四个 VM 只是 `:core` 仓储的观察窗口，无页面生命周期资源，长住安全。
 */
@Composable
actual fun courseViewModel(): CourseViewModel = ViewModelSingletonHolder.course

@Composable
actual fun settingsViewModel(): SettingsViewModel = ViewModelSingletonHolder.settings

@Composable
actual fun scheduleViewModel(): ScheduleViewModel = ViewModelSingletonHolder.schedule

@Composable
actual fun shiftViewModel(): ShiftViewModel = ViewModelSingletonHolder.shift
