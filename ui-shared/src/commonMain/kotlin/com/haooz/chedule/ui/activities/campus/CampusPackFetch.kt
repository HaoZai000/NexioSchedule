package com.haooz.chedule.ui.activities.campus

import com.haooz.chedule.data.campus.CampusExamSync
import com.haooz.chedule.data.campus.CampusPack
import com.haooz.chedule.data.campus.CampusPackRepository
import com.haooz.chedule.data.campus.CampusPackRuntime
import com.haooz.chedule.data.campus.CampusPackStore
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.campus.CampusRecordsSpec
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.i18n.CampusStr
import com.haooz.chedule.viewmodel.CourseViewModel
import kotlinx.coroutines.withContext

internal data class ConfiguredRecordsPack(
    val pack: CampusPack,
    val spec: CampusRecordsSpec,
    val credentials: Map<String, String>,
)

/** 找出已安装、已填完必填配置且声明了指定记录能力（exams/grades）的功能包。 */
internal fun configuredRecordsPacks(capabilityId: String): List<ConfiguredRecordsPack> =
    CampusPackRepository.shared.installedPacks()
        .filter { CampusPackStore.isConfigured(it) }
        .mapNotNull { pack ->
            val spec = pack.recordsCapabilities().firstOrNull { it.id == capabilityId }
                ?: return@mapNotNull null
            ConfiguredRecordsPack(pack, spec, CampusPackStore.get(pack.id))
        }
        .sortedBy { it.pack.id }

/** 自动拉取某类记录；未配置对应功能包时抛出可直接展示的中文提示。 */
internal suspend fun fetchRecordsForCapability(capabilityId: String): List<CampusRecord> {
    val packs = configuredRecordsPacks(capabilityId)
    if (packs.isEmpty()) throw IllegalStateException(CampusStr.packMissingForService())
    val runtime = CampusPackRuntime()
    return withContext(ioDispatcher) {
        packs.flatMap { runtime.loadRecords(it.pack, it.spec, it.credentials) }
    }
}

/** 拉取考试并写入本地日程（按功能包前缀整份替换，保留手动添加的考试）。返回写入场次数。 */
internal suspend fun syncExamsFromPacks(viewModel: CourseViewModel): Int {
    val packs = configuredRecordsPacks("exams")
    if (packs.isEmpty()) throw IllegalStateException(CampusStr.packMissingForService())
    val runtime = CampusPackRuntime()
    var total = 0
    for (configured in packs) {
        val records = withContext(ioDispatcher) {
            runtime.loadRecords(configured.pack, configured.spec, configured.credentials)
        }
        val items = CampusExamSync.toAgendaItems(configured.pack.id, records)
        viewModel.replaceAgendaPrefix(CampusExamSync.prefixFor(configured.pack.id), items)
        total += items.size
    }
    return total
}
