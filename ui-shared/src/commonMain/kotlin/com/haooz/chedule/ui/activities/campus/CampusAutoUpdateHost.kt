package com.haooz.chedule.ui.activities.campus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.campus.CampusUpdateStore
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.viewmodel.CourseViewModel
import com.haooz.chedule.viewmodel.scheduleViewModel
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

private data class HiddenUpdateRun(
    val source: CampusUpdateSource,
    val targetScheduleId: String,
    val id: Int,
)

private const val RETRY_INTERVAL_MS = 30L * 60L * 1000L

/**
 * 根布局常驻的校园课表后台更新器：不打开「课表更新」页也会按频率自动执行。
 * 脚本库来源走隐藏 WebView；声明式功能包来源直接走包运行时，不依赖 WebView。
 */
@Composable
internal fun CampusAutoUpdateHost(courseViewModel: CourseViewModel, resumeCount: Int) {
    val scheduleVm = scheduleViewModel()
    val scheduleNames by scheduleVm.scheduleNames.collectAsState()
    val currentScheduleName by scheduleVm.currentScheduleName.collectAsState()
    var request by remember { mutableStateOf<HiddenUpdateRun?>(null) }
    var lastAttemptAt by remember { mutableLongStateOf(0L) }
    var tick by remember { mutableLongStateOf(0L) }
    var nextRunId by remember { mutableIntStateOf(0) }

    LaunchedEffect(resumeCount) {
        while (isActive) {
            tick = Clock.System.now().toEpochMilliseconds()
            delay(30_000L)
        }
    }

    LaunchedEffect(tick, resumeCount, scheduleNames, currentScheduleName, CampusUpdateRuntime.screenVisible) {
        if (CampusUpdateRuntime.screenVisible || request != null) return@LaunchedEffect
        val now = Clock.System.now().toEpochMilliseconds()
        if (lastAttemptAt > 0L && now - lastAttemptAt < RETRY_INTERVAL_MS) return@LaunchedEffect
        val state = CampusUpdateStore.load()
        if (!CampusUpdateStore.needsUpdate(state, now)) return@LaunchedEffect
        // 先记尝试时间再解析来源：没有可用来源时也不要每 30 秒重复联网刷新
        lastAttemptAt = now
        val source = withContext(ioDispatcher) { runCatching { resolveUpdateSource() }.getOrNull() }
            ?: return@LaunchedEffect
        val target = state.targetScheduleId.takeIf { it in scheduleNames }
            ?: currentScheduleName.takeIf { it in scheduleNames }
            ?: scheduleNames.firstOrNull().orEmpty()
        request = HiddenUpdateRun(source, target, nextRunId++)
    }

    val run = request
    if (run != null) {
        LaunchedEffect(run.id) {
            delay(180_000L)
            if (request?.id == run.id) request = null
        }
        Box(Modifier.size(1.dp).alpha(0f)) {
            key(run.id) {
                val clear = { if (request?.id == run.id) request = null }
                when (val source = run.source) {
                    is CampusUpdateSource.Script -> AutoUpdateRunner(
                        source = source.source,
                        targetScheduleId = run.targetScheduleId,
                        courseViewModel = courseViewModel,
                        hidden = true,
                        onWaiting = clear,
                        onDone = clear,
                    )
                    is CampusUpdateSource.Pack -> PackAutoUpdateRunner(
                        source = source.configured,
                        targetScheduleId = run.targetScheduleId,
                        courseViewModel = courseViewModel,
                        hidden = true,
                        onDone = clear,
                    )
                }
            }
        }
    }
}