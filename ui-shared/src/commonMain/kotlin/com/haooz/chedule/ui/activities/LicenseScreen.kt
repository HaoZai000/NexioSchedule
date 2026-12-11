/**
 * 应用内开源协议全文页（内容与官网 https://nexioschedule.icu/license.html 保持一致）。
 *
 * AGPL-3.0 全文放在 assets/LICENSE，由本文件运行时解析成块结构渲染，
 * 避免在源码里硬编码三万多字符。
 */
package com.haooz.chedule.ui.activities

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.platform.AppFiles
import com.haooz.chedule.data.platform.DisplayLang
import com.haooz.chedule.data.platform.ioDispatcher
import com.haooz.chedule.i18n.L
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.ui.components.PageRecordOnChange
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.miuix.Text as Text
import com.haooz.chedule.ui.utils.screenWidthDp
import kotlinx.coroutines.withContext
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.scrolledge.scrollEdge

private const val LICENSE_ASSET = "LICENSE"

private val LICENSE_HEADER_TITLE = L("Nexio 课程表 开源协议", "Nexio Schedule Open-Source License", "Nexio 課程表 開源協議", "Nexio 課程表 開源協議", "Nexio 時間割 オープンソースライセンス")
private val LICENSE_HEADER_SUBTITLE = L("GNU Affero General Public License v3.0（AGPL-3.0）\n本项目源代码完全公开，欢迎阅读、学习与二次开发。", "GNU Affero General Public License v3.0 (AGPL-3.0)\nThe source code is fully public — read, study, and build on it.", "GNU Affero General Public License v3.0（AGPL-3.0）\n本專案原始碼完全公開，歡迎閱讀、學習與二次開發。", "GNU Affero General Public License v3.0（AGPL-3.0）\n本項目源代碼完全公開，歡迎閲讀、學習與二次開發。", "GNU Affero General Public License v3.0（AGPL-3.0）\n本プロジェクトのソースコードは完全に公開されています。ご自由に閲覧・学習・二次開発ください。")
private val LICENSE_FOOTER = L("AGPL-3.0 官方原文：gnu.org/licenses/agpl-3.0.html\nNexio 课程表", "AGPL-3.0 official text: gnu.org/licenses/agpl-3.0.html\nNexio Schedule", "AGPL-3.0 官方原文：gnu.org/licenses/agpl-3.0.html\nNexio 課程表", "AGPL-3.0 官方原文：gnu.org/licenses/agpl-3.0.html\nNexio 課程表", "AGPL-3.0 公式本文：gnu.org/licenses/agpl-3.0.html\nNexio 時間割")

/**
 * 条款正文的一个块。与隐私政策页共用这套模型。
 */
sealed interface PolicyBlock {
    data class Para(val text: L10n) : PolicyBlock
    /** 小节标题（加粗） */
    data class Sub(val text: L10n) : PolicyBlock
    data class Bullets(val items: List<L10n>) : PolicyBlock
    data class Note(val text: L10n) : PolicyBlock
    data class Table(val headers: List<L10n>, val rows: List<List<L10n>>) : PolicyBlock

    /** 等宽预格式化文本块（AGPL 官方模板块需保留原始换行与缩进） */
    data class Code(val text: String) : PolicyBlock

    /** 逐字原文块（如 AGPL 协议解析文本），不经 L10n 本地化，按原文输出 */
    data class Raw(val text: String) : PolicyBlock
}

/** 一个可独立成卡片渲染的章节 */
data class PolicySection(val title: L10n, val blocks: List<PolicyBlock>)

// LICENSE 行号分区（0-based）
private const val IDX_PREAMBLE_BODY = 9    // 第 7 行是 "Preamble" 居中标题，第 9 行起为前言正文
private const val IDX_TERMS_HEAD = 58      // TERMS AND CONDITIONS
private const val IDX_S0 = 60              // "  0. Definitions."
private const val IDX_END = 618            // END OF TERMS AND CONDITIONS
private const val IDX_APPLY = 620          // How to Apply These Terms...

/** 开源协议摘要：与官网 license.html 第一节保持一致 */
private val LICENSE_SUMMARY = PolicySection(
    title = L("一、开源协议摘要", "1. License Summary", "一、開源協議摘要", "一、開源協議摘要", "1. オープンソースライセンスの概要"),
    blocks = listOf(
        PolicyBlock.Para(
            L("本应用采用 GNU Affero General Public License v3.0（AGPL-3.0）开源。你可以自由使用、学习、修改，甚至用于商业目的；但如果你把本应用或其修改版通过网络提供给他人使用，就必须同时向这些用户提供完整的对应源代码。", "This app is released under the GNU Affero General Public License v3.0 (AGPL-3.0). You are free to use, study, and modify it, including for commercial purposes; however, if you make the app or a modified version available to others over a network, you must also provide those users with the complete corresponding source code.", "本應用採用 GNU Affero General Public License v3.0（AGPL-3.0）開源。你可以自由使用、學習、修改，甚至用於商業目的；但如果你把本應用或其修改版通過網路提供給他人使用，就必須同時向這些使用者提供完整的對應原始碼。", "本應用採用 GNU Affero General Public License v3.0（AGPL-3.0）開源。你可以自由使用、學習、修改，甚至用於商業目的；但如果你把本應用或其修改版通過網絡提供給他人使用，就必須同時向這些用戶提供完整的對應源代碼。", "本アプリは GNU Affero General Public License v3.0（AGPL-3.0）のもとでオープンソースとして公開されています。自由に使用・学習・改変でき、商用利用も可能です。ただし、本アプリまたはその改変版をネットワークを通じて他者に提供する場合は、そのユーザーに対して完全な対応ソースコードを同時に提供する必要があります。")
        ),
        PolicyBlock.Note(
            L("这是 AGPL 与 MIT 最主要的区别：MIT 只要求「分发二进制时附带许可证」。AGPL 多了一条 —— 只要通过网络向用户提供服务，就必须开放源码。如果你只是个人下载安装自用，AGPL 不会向你提出任何要求。", "This is the key difference between AGPL and MIT: MIT only requires you to include the license when distributing binaries. AGPL adds one more condition — if you provide the software to users over a network, you must make the source code available. If you only download and use the app yourself, AGPL places no obligations on you.", "這是 AGPL 與 MIT 最主要的區別：MIT 只要求「分發二進位制時附帶許可證」。AGPL 多了一條 —— 只要通過網路向用戶提供服務，就必須開放原始碼。如果你只是個人下載安裝自用，AGPL 不會向你提出任何要求。", "這是 AGPL 與 MIT 最主要的區別：MIT 只要求「分發二進制時附帶許可證」。AGPL 多了一條 —— 只要通過網絡向用戶提供服務，就必須開放源碼。如果你只是個人下載安裝自用，AGPL 不會向你提出任何要求。", "これが AGPL と MIT の最大の違いです。MIT は「バイナリを配布する際にライセンスを同梱する」ことだけを求めます。AGPL にはもう1つ条件があります。「ネットワークを通じてユーザーにサービスを提供する場合、ソースコードを公開しなければならない」というものです。個人でダウンロードして自分だけ使う分には、AGPL は何も要求しません。")
        ),
        PolicyBlock.Sub(L("你可以做什么", "What you can do", "你可以做什麼", "你可以做什麼", "あなたができること")),
        PolicyBlock.Bullets(
            listOf(
                L("自由使用：个人学习、备份、多设备安装、非商业目的使用，无需申请。", "Free use: for personal study, backups, multi-device installation, and non-commercial purposes, with no permission required.", "自由使用：個人學習、備份、多裝置安裝、非商業目的使用，無需申請。", "自由使用：個人學習、備份、多設備安裝、非商業目的使用，無需申請。", "自由利用：個人の学習、バックアップ、複数デバイスへのインストール、非商用目的での利用は申請不要です。"),
                L("研究源码：本应用全部代码开源，可自由查看、理解其实现方式。", "Study the source: all code is open, so you can read it and understand how it works.", "研究原始碼：本應用全部程式碼開源，可自由檢視、理解其實現方式。", "研究源碼：本應用全部代碼開源，可自由查看、理解其實現方式。", "ソースを研究：本アプリのコードはすべてオープンソースです。自由に読んで実装を理解できます。"),
                L("二次分发：可以重新发布原版或修改版，但必须保留本协议声明与版权信息。", "Redistribute: you may republish the original or a modified version, provided you keep this license notice and the copyright information.", "二次分發：可以重新發布原版或修改版，但必須保留本協議聲明與版權資訊。", "二次分發：可以重新發布原版或修改版，但必須保留本協議聲明與版權資訊。", "再配布：オリジナルまたは改変版を再公開できますが、本ライセンス声明と著作権情報を保持する必要があります。"),
                L("商用：允许收费销售软件、基于它提供收费服务，AGPL 并不禁止商业使用。", "Commercial use: you may sell the software or offer paid services based on it; AGPL does not prohibit commercial use.", "商用：允許收費銷售軟體、基於它提供收費服務，AGPL 並不禁止商業使用。", "商用：允許收費銷售軟件、基於它提供收費服務，AGPL 並不禁止商業使用。", "商用：ソフトウェアの有料販売や、それを利用した有料サービスの提供は可能です。AGPL は商業利用を禁じていません。"),
                L("修改与再创作：可以 fork 并自由修改，功能、配色、课表逻辑都可以换成你自己的。", "Modify and build on it: you may fork and change it freely — features, colors, and scheduling logic included.", "修改與再創作：可以 fork 並自由修改，功能、配色、課表邏輯都可以換成你自己的。", "修改與再創作：可以 fork 並自由修改，功能、配色、課表邏輯都可以換成你自己的。", "変更と再創作：fork して自由に改変できます。機能、配色、時間割のロジックも自分好みに変えられます。"),
            )
        ),
        PolicyBlock.Sub(L("你需要做什么", "What you need to do", "你需要做什麼", "你需要做什麼", "あなたがすべきこと")),
        PolicyBlock.Bullets(
            listOf(
                L("保留声明：再分发时必须保留原版权声明与本协议副本。", "Keep the notices: when redistributing, retain the original copyright notice and a copy of this license.", "保留聲明：再分發時必須保留原版權聲明與本協議副本。", "保留聲明：再分發時必須保留原版權聲明與本協議副本。", "声明の保持：再配布時は元の著作権表示と本ライセンスの写しを保持してください。"),
                L("标明修改：修改过原版后，需在作品中注明你做过改动及改动内容。", "Mark your changes: if you modify the original, state that you changed it and what you changed.", "標明修改：修改過原版後，需在作品中註明你做過改動及改動內容。", "標明修改：修改過原版後，需在作品中註明你做過改動及改動內容。", "変更の明記：オリジナルを改造した場合、作品内に変更したこととその内容を記載する必要があります。"),
                L("开放源码：把修改版提供给他人（包括通过网络提供服务）时，需同时提供完整对应源码。", "Share the source: when you provide a modified version to others (including over a network), also provide the complete corresponding source code.", "開放原始碼：把修改版提供給他人（包括通過網路提供服務）時，需同時提供完整對應原始碼。", "開放源碼：把修改版提供給他人（包括通過網絡提供服務）時，需同時提供完整對應源碼。", "ソースの公開：改造版を他人に提供する場合（ネットワーク経由でサービスを提供する場合を含む）、完全な対応ソースコードも同時に提供する必要があります。"),
                L("同等协议：衍生作品须以本协议继续授权（第 13 条允许改用 GPL v3）。", "Use the same license: derivative works must remain under this license (Section 13 permits relicensing under GPLv3).", "同等協議：衍生作品須以本協議繼續授權（第 13 條允許改用 GPL v3）。", "同等協議：衍生作品須以本協議繼續授權（第 13 條允許改用 GPL v3）。", "同一ライセンス：派生物も本ライセンスでライセンスしなければなりません（第13条では GPL v3 への変更が認められています）。"),
                L("不作担保：软件按「现状」提供，作者不承担使用后果（第 15、16 条）。", "No warranty: the software is provided “as is,” and the authors are not liable for the consequences of its use (Sections 15 and 16).", "不作擔保：軟體按「現狀」提供，作者不承擔使用後果（第 15、16 條）。", "不作擔保：軟件按「現狀」提供，作者不承擔使用後果（第 15、16 條）。", "無保証：本ソフトウェアは「現状のまま」提供され、作者は使用による結果について責任を負いません（第15条・第16条）。"),
            )
        ),
        PolicyBlock.Sub(L("如果你要二次开发", "If you build on this project", "如果你要二次開發", "如果你要二次開發", "もし二次開発するなら")),
        PolicyBlock.Para(
            L("建议在 fork 仓库的 README 中说明：项目名称、基于 Nexio 课程表修改、源码获取方式。如果你希望用户能直接看到源码链接，可以在应用内放一个指向你 fork 仓库的入口 —— AGPL 第 13 条正是为此设计的。", "In your fork's README, state the project name, that it is based on Nexio Schedule, and how to obtain the source. If you want users to see the source link directly, add an entry in the app pointing to your fork — Section 13 of AGPL is designed for exactly this.", "建議在 fork 倉庫的 README 中說明：專案名稱、基於 Nexio 課程表修改、原始碼獲取方式。如果你希望使用者能直接看到原始碼連結，可以在應用內放一個指向你 fork 倉庫的入口 —— AGPL 第 13 條正是為此設計的。", "建議在 fork 倉庫的 README 中說明：項目名稱、基於 Nexio 課程表修改、源碼獲取方式。如果你希望用戶能直接看到源碼鏈接，可以在應用內放一個指向你 fork 倉庫的入口 —— AGPL 第 13 條正是為此設計的。", "fork リポジトリの README に、プロジェクト名、Nexio 時間割をベースに改造したこと、ソースコードの入手方法を記載することをおすすめします。ユーザーがソースへのリンクを直接見られるようにしたい場合は、アプリ内に fork リポジトリへの導線を置いてください。AGPL 第13条はまさにそのためのものです。")
        ),
        PolicyBlock.Para(
            L("官方在协议第 13 条给出的建议做法是：在应用界面中提供一个「Source」链接，指向一份代码归档；对于桌面应用，通常指向公开的代码仓库即可。", "The official guidance in Section 13 is to provide a “Source” link in the app interface that points to a code archive; for desktop apps, a link to a public repository is usually sufficient.", "官方在協議第 13 條給出的建議做法是：在應用介面中提供一個「Source」連結，指向一份程式碼歸檔；對於桌面應用，通常指向公開的程式碼倉庫即可。", "官方在協議第 13 條給出的建議做法是：在應用介面中提供一個「Source」鏈接，指向一份代碼歸檔；對於桌面應用，通常指向公開的代碼倉庫即可。", "公式はライセンス第 13 条で、アプリ画面に「Source」リンクを設けてコードのアーカイブを指すことを推奨しています。デスクトップアプリの場合、通常は公開リポジトリへのリンクで十分です。")
        ),
        PolicyBlock.Note(
            L("免责声明：本摘要为便于阅读的通俗说明，不构成法律意见，也不能替代协议原文。摘要与英文原文表述不一致时，以「四、条款正文」的英文原文为准。如需确认某项使用方式是否合规，建议咨询专业法律人士。", "Disclaimer: this summary is a plain-language aid for readability. It is not legal advice and does not replace the license text. If the summary and the English text differ, the English text in “4. Terms and Conditions” prevails. Consult a qualified legal professional if you need to confirm whether a particular use is permitted.", "免責聲明：本摘要為便於閱讀的通俗說明，不構成法律意見，也不能替代協議原文。摘要與英文原文表述不一致時，以「四、條款正文」的英文原文為準。如需確認某項使用方式是否合規，建議諮詢專業法律人士。", "免責聲明：本摘要為便於閲讀的通俗說明，不構成法律意見，也不能替代協議原文。摘要與英文原文表述不一致時，以「四、條款正文」的英文原文為準。如需確認某項使用方式是否合規，建議諮詢專業法律人士。", "免責事項：本要約は読みやすさのための平易な説明であり、法的助言ではなく、契約本文に代わるものではありません。要約と英文原文の表現が異なる場合は、「4. 条項本文」の英文原文が優先されます。特定の使用方法が許可されているか確認が必要な場合は、専門の法律専門家にご相談ください。")
        ),
    )
)

/** 读取并解析协议全文（IO 线程） */
private suspend fun loadLicenseSections(): List<PolicySection> =
    withContext(ioDispatcher) {
        // 跨平台资源读取：Android 走 assets（NexioApplication 注入），桌面走 classpath（Main.kt 注入）
        val lines = runCatching {
            AppFiles.readAsset(LICENSE_ASSET).decodeToString()
        }.getOrNull()?.split("\n") ?: return@withContext listOf(LICENSE_SUMMARY)

        val idx = { i: Int -> i.coerceIn(0, lines.size) }
        listOf(
            LICENSE_SUMMARY,
            PolicySection(
                title = L("二、版权声明", "2. Copyright Notice", "二、版權聲明", "二、版權聲明", "2. 著作権に関する声明"),
                blocks = listOf(
                    PolicyBlock.Raw("GNU Affero General Public License — Version 3, 19 November 2007"),
                    PolicyBlock.Raw("Copyright (C) 2007 Free Software Foundation, Inc. Everyone is permitted to copy and distribute verbatim copies of this license document, but changing it is not allowed.")
                )
            ),
            PolicySection(
                title = L("三、前言 Preamble", "3. Preamble", "三、前言 Preamble", "三、前言 Preamble", "3. はじめに Preamble"),
                blocks = renderLicenseBlocks(lines.subList(idx(IDX_PREAMBLE_BODY), idx(IDX_TERMS_HEAD)))
            ),
            PolicySection(
                title = L("四、条款正文 Terms and Conditions", "4. Terms and Conditions", "四、條款正文 Terms and Conditions", "四、條款正文 Terms and Conditions", "4. 条項本文（Terms and Conditions）"),
                blocks = buildList {
                    add(
                        PolicyBlock.Note(
                            L("以下为 AGPL-3.0 完整条款原文（第 0 条至第 17 条），逐字摘自官方文本，未作任何删改。如中文摘要与本节英文原文表述不一致，以英文原文为准。", "The complete AGPL-3.0 text (Sections 0–17) follows, reproduced verbatim from the official license. If the Chinese summary and this English text differ, the English text prevails.", "以下為 AGPL-3.0 完整條款原文（第 0 條至第 17 條），逐字摘自官方文本，未作任何刪改。如中文摘要與本節英文原文表述不一致，以英文原文為準。", "以下為 AGPL-3.0 完整條款原文（第 0 條至第 17 條），逐字摘自官方文本，未作任何刪改。如中文摘要與本節英文原文表述不一致，以英文原文為準。", "以下は AGPL-3.0 の完全な条項原文（第0条から第17条）で、公式テキストから一字一句そのまま抜粋し、一切の改変はありません。中国語の要約と本節の英語原文に食い違いがある場合は、英語原文を優先します。")
                        )
                    )
                    addAll(renderLicenseBlocks(lines.subList(idx(IDX_S0), idx(IDX_END))))
                }
            ),
            PolicySection(
                title = L("五、如何将本协议应用到您的新程序", "5. How to Apply These Terms to Your New Programs", "五、如何將本協議應用到您的新程式", "五、如何將本協議應用到您的新程式", "5. このライセンスを新しいプログラムに適用する方法"),
                blocks = listOf(PolicyBlock.Sub(L("How to Apply These Terms to Your New Programs", "How to Apply These Terms to Your New Programs", "How to Apply These Terms to Your New Programs", "How to Apply These Terms to Your New Programs", "新しいプログラムにこれらの条項を適用する方法"))) +
                        renderLicenseBlocks(lines.subList(idx(IDX_APPLY + 1), lines.size), codeMode = true)
            )
        )
    }

/**
 * 把 AGPL 官方模板块里的尖括号占位符替换为本项目实际信息，
 * 与官网 license.html 的处理保持一致。其余内容逐字保留。
 */
private fun fillLicensePlaceholders(text: String): String {
    // 模板是英文原文；应用名/作者占位符按当前语言填入（中文侧与官网 license.html 一致）
    val zh = DisplayLang.isZh
    return text
        .replace(
            "<one line to give the program's name and a brief idea of what it does.>",
            if (zh) "Nexio 课程表 - 基于 Jetpack Compose 的 Android 课程表应用"
            else "Nexio Schedule - an Android timetable app built with Jetpack Compose"
        )
        .replace("<year>", "2026")
        .replace(
            "<name of author>",
            if (zh) "Nexio 课程表开发团队" else "Nexio Schedule development team"
        )
}

/**
 * 把 AGPL 原文行序列渲染成块。标题判定需同时收紧两处：
 * 1. 条款标题缩进恰为 2 空格（第 5 条有 4 空格缩进的续行），用 `^ {2}(\d+)\.` 锁定；
 * 2. 第 15、16 条免责/责任正文是 2 空格缩进的全大写段落，真实居中标题缩进 >= 20，
 *    仅靠 isUpperCase() 会误判。
 */
private fun renderLicenseBlocks(lines: List<String>, codeMode: Boolean = false): List<PolicyBlock> {
    val out = mutableListOf<PolicyBlock>()
    val para = mutableListOf<String>()
    val bullets = mutableListOf<String>()
    val code = mutableListOf<String>()

    fun flushPara() {
        if (para.isEmpty()) return
        val text = para.joinToString(" ") { it.trim() }
        out.add(PolicyBlock.Para(L(text, text)))
        para.clear()
    }

    fun flushBullets() {
        if (bullets.isEmpty()) return
        out.add(PolicyBlock.Bullets(bullets.map { L(it, it) }))
        bullets.clear()
    }

    fun flushCode() {
        if (code.isEmpty()) return
        // 去掉统一的左侧缩进，保留相对排版
        val indent = code.filter { it.isNotBlank() }
            .minOfOrNull { it.takeWhile { c -> c == ' ' }.length } ?: 0
        val text = code.joinToString("\n") { it.drop(indent).trimEnd() }.trim('\n')
        out.add(PolicyBlock.Code(fillLicensePlaceholders(text)))
        code.clear()
    }

    for (raw in lines) {
        val line = raw.trimEnd()
        val stripped = line.trim()

        if (stripped.isEmpty()) {
            flushPara(); flushBullets(); flushCode()
            continue
        }

        // 官方模板块：保留原始缩进与换行
        if (codeMode && line.startsWith("    ")) {
            flushPara(); flushBullets()
            code.add(line)
            continue
        }

        // 字母列表项 a) b) c) ...，以及其缩进续行
        val bullet = bulletMatch(stripped)
        if (bullet != null) {
            flushPara(); flushCode()
            bullets.add(bullet)
            continue
        }
        if (line.startsWith("      ") && bullets.isNotEmpty()) {
            bullets[bullets.lastIndex] = bullets.last() + " " + stripped
            continue
        }

        // 条款标题
        val head = Regex("^ {2}(\\d+)\\.\\s+(\\S.*)$").find(line)
        if (head != null) {
            flushPara(); flushBullets(); flushCode()
            val heading = "${head.groupValues[1]}. ${head.groupValues[2].trim()}"
            out.add(PolicyBlock.Sub(L(heading, heading)))
            continue
        }

        // 居中全大写小标题
        val isUpper = stripped.all { it.isUpperCase() || it.isDigit() || it == ' ' || it == ',' }
        val indent = line.length - line.trimStart().length
        if (isUpper && indent >= 10 && stripped.length < 70) {
            flushPara(); flushBullets(); flushCode()
            out.add(PolicyBlock.Sub(L(stripped, stripped)))
            continue
        }

        flushBullets(); flushCode()
        para.add(line)
    }

    flushPara(); flushBullets(); flushCode()
    return out
}

/** 匹配 "a) ..." 形式的列表项，返回正文；不匹配返回 null */
private fun bulletMatch(s: String): String? =
    Regex("^([a-f])\\)\\s+(.*)$").find(s)?.groupValues?.get(2)

@Composable
fun LicenseScreen(
    scrollBehavior: SharedScrollBehavior? = null,
) {

    val listState = rememberLazyListState()
    val isTablet = screenWidthDp() >= 600
    // 平板按屏宽在 20~128dp 间线性放大：600dp 屏=20dp，1200dp 及以上封顶 128dp
    val tabletHorizontalPadding = if (isTablet) {
        val widthDp = screenWidthDp()
        ((widthDp - 600).coerceIn(0, 600) / 600f * 108 + 20).dp
    } else 16.dp

    // 协议全文从 assets 读取，避免在 Kotlin 里硬编码 3 万多字符
    val sections by produceState(initialValue = emptyList()) {
        value = loadLicenseSections()
    }
    // 全文读完后正文才出现在采样层里：不声明的话顶栏玻璃会一直折射空页
    PageRecordOnChange(sections)

    Scaffold(
        topBar = {}
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEdge(listState, scrollBehavior)
                    .scrollEndHaptic(
                        hapticFeedbackType = HapticFeedbackType.TextHandleMove
                    )
                    .collapsibleTopInset(scrollBehavior)
                    .then(
                        scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) }
                            ?: Modifier
                    ),
                contentPadding = PaddingValues(
                    start = tabletHorizontalPadding,
                    end = tabletHorizontalPadding,
                    top = paddingValues.calculateTopPadding() +
                        CollapsibleTopAppBarDefaults.CollapsedHeight +
                        pageTopExtra(isTablet, hasSmallTitle = false),
                    bottom = 60.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "licenseHeader") {
                    Column(modifier = Modifier.fillMaxWidth().padding(start = 14.dp, bottom = 8.dp)) {
                        Text(
                            text = LICENSE_HEADER_TITLE(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NexioTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = LICENSE_HEADER_SUBTITLE(),
                            fontSize = 13.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantActions
                        )
                    }
                }

                itemsIndexed(sections, key = { index, _ -> "license_section_$index" }) { _, section ->
                    PolicySectionCard(section)
                }

                item(key = "licenseFooter") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = LICENSE_FOOTER(),
                            fontSize = 12.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantActions,
                        )
                    }
                }
            }
        }
    }
}
