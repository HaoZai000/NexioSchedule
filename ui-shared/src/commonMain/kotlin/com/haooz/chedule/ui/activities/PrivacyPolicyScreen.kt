/** 应用内隐私政策全文页（内容与官网 https://nexioschedule.icu/privacy.html 保持一致） */
package com.haooz.chedule.ui.activities

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.i18n.L
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.ui.components.pageTopExtra
import com.haooz.chedule.ui.components.text.miuix.Text as Text
import com.haooz.chedule.ui.utils.screenWidthDp
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.collapsibleTopInset
import com.haooz.nexioui.divider.HorizontalDivider
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.scrolledge.scrollEdge

// 权限表第三列的「必需 / 可选」标签：数据与 PolicyTable 的着色判断复用同一实例
private val TAG_REQUIRED = L("必需", "Required", "必需", "必需", "必須")
private val TAG_OPTIONAL = L("可选", "Optional", "可選", "可選", "任意")

private val POLICY_SECTIONS: List<PolicySection> = listOf(
    PolicySection(
        title = L("一、引言与适用范围", "1. Introduction and Scope of Application", "一、引言與適用範圍", "一、引言與適用範圍", "1. はじめに・適用範囲"),
        blocks = listOf(
            PolicyBlock.Para(
                L("感谢您使用 Nexio 课程表（以下简称「本应用」）。我们深知个人信息对您的重要性，并按照《中华人民共和国个人信息保护法》《中华人民共和国网络安全法》《移动互联网应用程序信息服务管理规定》等法律法规的要求，遵循合法、正当、必要和诚信原则处理您的信息。", "Thank you for using Nexio Schedule (hereinafter referred to as “the App”). We fully recognize the importance of your personal information. In accordance with laws and regulations such as the Personal Information Protection Law of the People's Republic of China (PIPL), the Cybersecurity Law of the PRC, and the Provisions on the Administration of Mobile Internet Application Information Services, we process your information under the principles of legality, legitimacy, necessity, and good faith.", "感謝您使用 Nexio 課程表（以下簡稱「本應用」）。我們深知個人資訊對您的重要性，並按照《中華人民共和國個人資訊保護法》《中華人民共和國網路安全法》《移動網際網路應用程式資訊服務管理規定》等法律法規的要求，遵循合法、正當、必要和誠信原則處理您的資訊。", "感謝您使用 Nexio 課程表（以下簡稱「本應用」）。我們深知個人資訊對您的重要性，並按照《中華人民共和國個人資訊保護法》《中華人民共和國網絡安全法》《移動互聯網應用程式資訊服務管理規定》等法律法規的要求，遵循合法、正當、必要和誠信原則處理您的資訊。", "Nexio 時間割（以下「本アプリ」）をご利用いただきありがとうございます。個人情報の重要性を十分に認識し、《中華人民共和国個人情報保護法》《中華人民共和国サイバーセキュリティ法》《移動インターネットアプリケーション情報サービス管理規定》などの法令に基づき、合法・正当・必要・誠実の原則に従って情報を取り扱います。")
            ),
            PolicyBlock.Para(
                L("本政策适用于您通过 Android 设备下载、安装、使用本应用及相关网站（nexioschedule.icu）的全部场景，用以说明我们收集哪些信息、为何收集、如何使用与保护，以及您对信息享有的权利。", "This policy applies to all scenarios in which you download, install, and use the App on Android devices, as well as the related website (nexioschedule.icu). It explains what information we collect and why, how we use and protect it, and what rights you have over your information.", "本政策適用於您通過 Android 裝置下載、安裝、使用本應用及相關網站（nexioschedule.icu）的全部場景，用以說明我們收集哪些資訊、為何收集、如何使用與保護，以及您對資訊享有的權利。", "本政策適用於您通過 Android 設備下載、安裝、使用本應用及相關網站（nexioschedule.icu）的全部場景，用以說明我們收集哪些資訊、為何收集、如何使用與保護，以及您對資訊享有的權利。", "本ポリシーは、Android 端末での本アプリのダウンロード・インストール・利用、および関連ウェブサイト（nexioschedule.icu）のご利用を含むすべての場面に適用されます。収集する情報の内容と目的、利用および保護の方法、ならびにお客様が情報について有する権利を説明するものです。")
            ),
            PolicyBlock.Note(
                L("特别说明：本应用是本地优先的课程表工具。您的课程表、节次时间、外观设置等核心数据默认仅保存在设备本地；本应用没有账号体系，不要求注册或登录，也不会收集可单独识别您个人身份的信息（如姓名、手机号、身份证号）。", "Special note: the App is a local-first timetable tool. By default, your core data — such as your timetable, class-period times, and appearance settings — is saved only on your device. The App has no account system, requires no registration or login, and does not collect any information that can identify your personal identity on its own (such as your name, phone number, or ID card number).", "特別說明：本應用是本地優先的課程表工具。您的課程表、節次時間、外觀設定等核心資料預設僅儲存在裝置本地；本應用沒有賬號體系，不要求註冊或登入，也不會收集可單獨識別您個人身份的資訊（如姓名、手機號、身份證號）。", "特別說明：本應用是本地優先的課程表工具。您的課程表、節次時間、外觀設定等核心數據預設僅保存在設備本地；本應用沒有賬號體系，不要求註冊或登錄，也不會收集可單獨識別您個人身份的資訊（如姓名、手機號、身份證號）。", "特別なお知らせ：本アプリはローカルファーストの時間割ツールです。時間割、時限の時刻、外観設定などの主要データは、既定ではデバイス内にのみ保存されます。本アプリにはアカウント制度がなく、登録やログインは不要で、氏名・電話番号・身分証番号など、単独で個人を特定できる情報も収集しません。")
            ),
        )
    ),
    PolicySection(
        title = L("二、开发者信息与联系方式", "2. Developer Information and Contact Details", "二、開發者資訊與聯絡方式", "二、開發者資訊與聯繫方式", "2. 開発者情報と連絡先"),
        blocks = listOf(
            PolicyBlock.Bullets(
                listOf(
                    L("应用名称：Nexio 课程表", "App name: Nexio Schedule", "應用名稱：Nexio 課程表", "應用名稱：Nexio 課程表", "アプリ名：Nexio 時間割"),
                    L("应用包名：com.haooz.chedule", "App package name: com.haooz.chedule", "應用包名：com.haooz.chedule", "應用包名：com.haooz.chedule", "アプリのパッケージ名：com.haooz.chedule"),
                    L("开发者：Nexio 课程表开发团队（王凯哲）", "Developer: Nexio Schedule development team (Wang Kaizhe)", "開發者：Nexio 課程表開發團隊（王凱哲）", "開發者：Nexio 課程表開發團隊（王凱哲）", "開発者：Nexio 時間割開発チーム（王凱哲）"),
                    L("联系邮箱：439089703@qq.com", "Contact email: 439089703@qq.com", "聯絡郵箱：439089703@qq.com", "聯繫郵箱：439089703@qq.com", "連絡先メール：439089703@qq.com"),
                    L("官方网站：nexioschedule.icu（闽ICP备2026037367号-1）", "Official website: nexioschedule.icu (闽ICP备2026037367号-1)", "官方網站：nexioschedule.icu（閩ICP備2026037367號-1）", "官方網站：nexioschedule.icu（閩ICP備2026037367號-1）", "公式サイト：nexioschedule.icu（闽ICP备2026037367号-1）"),
                )
            ),
            PolicyBlock.Para(
                L("如您对本政策或个人信息处理有任何疑问、意见或投诉，可通过上述邮箱与我们联系，我们将在收到后及时处理并回复。", "If you have any questions, comments, or complaints about this policy or the processing of personal information, please contact us via the email address above. We will handle your message and respond in a timely manner.", "如您對本政策或個人資訊處理有任何疑問、意見或投訴，可通過上述郵箱與我們聯絡，我們將在收到後及時處理並回復。", "如您對本政策或個人資訊處理有任何疑問、意見或投訴，可通過上述郵箱與我們聯繫，我們將在收到後及時處理並回復。", "本ポリシーまたは個人情報の取り扱いについてご質問・ご意見・ご苦情がある場合は、上記のメールアドレスまでご連絡ください。受け次第、速やかに対応し返信いたします。")
            ),
        )
    ),
    PolicySection(
        title = L("三、我们如何收集和使用信息", "3. How We Collect and Use Information", "三、我們如何收集和使用資訊", "三、我們如何收集和使用資訊", "3. 情報の収集と使用方法"),
        blocks = listOf(
            PolicyBlock.Sub(L("1. 设备与运行信息（自动收集）", "1. Device and runtime information (collected automatically)", "1. 裝置與執行資訊（自動收集）", "1. 設備與運行資訊（自動收集）", "1. デバイスと実行環境の情報（自動収集）")),
            PolicyBlock.Para(
                L("为了统计安装量与活跃情况、向您下发应用公告、排查兼容性问题并改进产品体验，本应用会在您启动时向开发者自建服务器发送以下信息：", "To measure installations and active usage, deliver in-app announcements, troubleshoot compatibility issues, and improve the product experience, the App sends the following information to the developer's self-hosted server when you launch it:", "為了統計安裝量與活躍情況、向您下發應用公告、排查相容性問題並改進產品體驗，本應用會在您啟動時向開發者自建伺服器傳送以下資訊：", "為了統計安裝量與活躍情況、向您下發應用公告、排查兼容性問題並改進產品體驗，本應用會在您啟動時向開發者自建伺服器發送以下資訊：", "インストール数や利用状況の把握、アプリ内のお知らせの配信、互換性問題の調査、製品体験の改善のため、本アプリは起動時に開発者が運用するサーバーへ以下の情報を送信します：")
            ),
            PolicyBlock.Bullets(
                listOf(
                    L("稳定设备标识：为在卸载重装后保持统计与 AI 调用额度的连续性，我们会读取系统提供的设备标识（Android 为 ANDROID_ID，iOS 为保存在系统钥匙串中的随机 UUID），经不可逆哈希后作为设备标识；我们不会获取 IMEI、MAC 地址、手机号等信息。恢复出厂设置、更换应用签名或清除系统钥匙串后，该标识会发生变化；", "Stable device identifier: to keep statistics and AI usage quotas continuous across reinstallations, we read a system-provided device identifier (ANDROID_ID on Android; a random UUID stored in the system Keychain on iOS) and use its irreversible hash as the device identifier; we do not obtain your IMEI, MAC address, phone number, or similar information. The identifier changes after a factory reset, an app-signing key change, or clearing the system Keychain;", "穩定裝置標識：為在解除安裝重灌後保持統計與 AI 呼叫額度的連續性，我們會讀取系統提供的裝置標識（Android 為 ANDROID_ID，iOS 為儲存在系統鑰匙串中的隨機 UUID），經不可逆雜湊後作為裝置標識；我們不會獲取 IMEI、MAC 地址、手機號等資訊。恢復出廠設定、更換應用簽名或清除系統鑰匙串後，該標識會發生變化；", "穩定設備標識：為在卸載重裝後保持統計與 AI 調用額度的連續性，我們會讀取系統提供的設備標識（Android 為 ANDROID_ID，iOS 為保存在系統鑰匙串中的隨機 UUID），經不可逆哈希後作為設備標識；我們不會獲取 IMEI、MAC 地址、手機號等資訊。恢復出廠設定、更換應用簽名或清除系統鑰匙串後，該標識會發生變化；", "安定した端末識別子：アンインストールと再インストールをまたいで統計と AI 利用枠の連続性を保つため、システムが提供する端末識別子（Android では ANDROID_ID、iOS ではシステムのキーチェーンに保存されたランダム UUID）を読み取り、不可逆ハッシュをかけたものを端末識別子として使用します。IMEI、MAC アドレス、電話番号などは取得しません。工場出荷時のリセット、アプリ署名の変更、システムキーチェーンの消去後は、この識別子が変化します；"),
                    L("设备与系统信息：设备型号、品牌、厂商、Android 系统版本、系统 API 等级；", "Device and system information: device model, brand, manufacturer, Android version, and system API level;", "裝置與系統資訊：裝置型號、品牌、廠商、Android 系統版本、系統 API 等級；", "設備與系統資訊：設備型號、品牌、廠商、Android 系統版本、系統 API 等級；", "デバイスおよびシステム情報：端末モデル、ブランド、メーカー、Android バージョン、システム API レベル；"),
                    L("应用信息：本应用版本号；", "App information: the version number of the App;", "應用資訊：本應用版本號；", "應用資訊：本應用版本號；", "アプリ情報：本アプリのバージョン番号；"),
                    L("事件信息：安装事件、启动（活跃）事件及对应时间。", "Event information: installation and launch (activity) events, along with their timestamps.", "事件資訊：安裝事件、啟動（活躍）事件及對應時間。", "事件資訊：安裝事件、啟動（活躍）事件及對應時間。", "イベント情報：インストールイベント、起動（アクティブ）イベントとその時刻。"),
                )
            ),
            PolicyBlock.Para(
                L("上述信息仅用于去标识化统计与运营，不用于广告推送，也不会与您的课程数据关联。我们未接入任何第三方商业统计、广告或崩溃采集 SDK。", "The above information is used only for de-identified statistics and operations, not for advertising, and is never associated with your course data. The App integrates no third-party commercial analytics, advertising, or crash-collection SDK.", "上述資訊僅用於去標識化統計與運營，不用於廣告推送，也不會與您的課程資料關聯。我們未接入任何第三方商業統計、廣告或崩潰採集 SDK。", "上述資訊僅用於去標識化統計與運營，不用於廣告推送，也不會與您的課程數據關聯。我們未接入任何第三方商業統計、廣告或崩潰採集 SDK。", "上記の情報は匿名化された統計および運営のみに使用され、広告配信には使用せず、お客様の授業データとも関連付けられません。第三者による商業的な統計・広告・クラッシュ収集 SDK は一切導入していません。")
            ),
            PolicyBlock.Sub(L("2. 位置信息（可选，用于天气）", "2. Location information (optional, for weather)", "2. 位置資訊（可選，用於天氣）", "2. 位置資訊（可選，用於天氣）", "2. 位置情報（任意、天気用）")),
            PolicyBlock.Para(
                L("本应用的「今日」页面提供天气展示。仅当您主动授权定位权限并使用天气功能时，我们才会获取您设备的大致/精确位置坐标，用于向天气服务商查询所在地天气；坐标仅用于该次天气查询，不会上传至开发者服务器用于其他用途。若您拒绝授权，天气卡片会提示需要定位，但不影响课程表等核心功能。您可随时在系统设置中关闭该权限。", "The “Today” page of the App offers a weather display. Only when you proactively grant the location permission and use the weather feature do we obtain your device's approximate/precise location coordinates, and only to query the weather at your location from the weather service provider. The coordinates are used solely for that weather query and are never uploaded to the developer's server for any other purpose. If you deny the permission, the weather card will indicate that location access is needed, but core features such as the timetable remain unaffected. You can turn this permission off in the system settings at any time.", "本應用的「今日」頁面提供天氣展示。僅當您主動授權定位權限並使用天氣功能時，我們才會獲取您裝置的大致/精確位置座標，用於向天氣服務商查詢所在地天氣；座標僅用於該次天氣查詢，不會上傳至開發者伺服器用於其他用途。若您拒絕授權，天氣卡片會提示需要定位，但不影響課程表等核心功能。您可隨時在系統設定中關閉該權限。", "本應用的「今日」頁面提供天氣展示。僅當您主動授權定位權限並使用天氣功能時，我們才會獲取您設備的大致/精確位置座標，用於向天氣服務商查詢所在地天氣；座標僅用於該次天氣查詢，不會上傳至開發者伺服器用於其他用途。若您拒絕授權，天氣卡片會提示需要定位，但不影響課程表等核心功能。您可隨時在系統設定中關閉該權限。", "本アプリの「今日」ページは天気表示を提供します。お客様が自ら位置情報の権限を付与し、天気機能を使用した場合にのみ、端末のおおよそ／正確な位置座標を取得し、気象サービス事業者へ現在地の天気を照会します。座標はその一回の天気照会にのみ使用され、開発者のサーバーへアップロードして他の目的に利用することはありません。権限を拒否された場合、天気カードは位置情報が必要であることを表示しますが、時間割などの主要機能には影響しません。権限はシステム設定からいつでもオフにできます。")
            ),
            PolicyBlock.Sub(L("3. 课表与课程数据（本地存储）", "3. Timetable and course data (stored locally)", "3. 課表與課程資料（本地儲存）", "3. 課表與課程數據（本地存儲）", "3. 時間割と授業データ（ローカル保存）")),
            PolicyBlock.Para(
                L("您创建、导入或编辑的课程、节次时间、周次、外观配色等数据，默认全部存储在您的设备本地。我们不会主动上传或读取您的课表内容。", "The courses you create, import, or edit, together with class-period times, week numbers, appearance colors, and similar data, are all stored locally on your device by default. We never proactively upload or read your timetable content.", "您建立、匯入或編輯的課程、節次時間、週次、外觀配色等資料，預設全部儲存在您的裝置本地。我們不會主動上傳或讀取您的課表內容。", "您創建、導入或編輯的課程、節次時間、週次、外觀配色等數據，預設全部存儲在您的設備本地。我們不會主動上傳或讀取您的課表內容。", "あなたが作成・インポート・編集した授業、時限の時刻、週、外観の配色などのデータは、既定ではすべてお使いのデバイス内に保存されます。時間割の内容をこちらから積極的にアップロードしたり読み取ったりすることはありません。")
            ),
            PolicyBlock.Sub(L("4. 教务系统导入信息", "4. Academic system import information", "4. 教務系統匯入資訊", "4. 教務系統導入資訊", "4. 教務システムのインポート情報")),
            PolicyBlock.Para(
                L("当您使用「教务系统导入」时，本应用会在应用内浏览器中打开对应学校的教务系统页面，您输入的账号、密码等登录凭据仅用于当次登录与课程抓取，相关凭据由您所访问的学校教务系统处理，本应用不会将其上传至开发者服务器，也不作长期存储。", "When you use “Academic system import”, the App opens the corresponding school's academic system page in an in-app browser. The login credentials you enter, such as your account and password, are used only for that sign-in and the course extraction that follows; they are processed by the academic system of the school you access. The App neither uploads these credentials to the developer's server nor stores them long-term.", "當您使用「教務系統匯入」時，本應用會在應用內瀏覽器中開啟對應學校的教務系統頁面，您輸入的賬號、密碼等登入憑據僅用於當次登入與課程抓取，相關憑據由您所訪問的學校教務系統處理，本應用不會將其上傳至開發者伺服器，也不作長期儲存。", "當您使用「教務系統導入」時，本應用會在應用內瀏覽器中打開對應學校的教務系統頁面，您輸入的賬號、密碼等登錄憑據僅用於當次登錄與課程抓取，相關憑據由您所訪問的學校教務系統處理，本應用不會將其上傳至開發者伺服器，也不作長期存儲。", "「学務システムからの読み込み」を使用すると、本アプリはアプリ内ブラウザーで対象の学校の学務システムページを開きます。入力されたアカウントやパスワードなどのログイン情報は、その一度のログインと授業情報の取得にのみ使用され、アクセス先の学校の学務システムによって処理されます。本アプリはこれらの情報を開発者のサーバーへアップロードすることも、長期保存することもありません。")
            ),
            PolicyBlock.Sub(L("5. 云同步（WebDAV，可选）", "5. Cloud sync (WebDAV, optional)", "5. 雲同步（WebDAV，可選）", "5. 雲同步（WebDAV，可選）", "5. クラウド同期（WebDAV、任意）")),
            PolicyBlock.Para(
                L("当您主动开启 WebDAV 云同步时，您的课表数据会被上传至您自行填写的 WebDAV 服务器（例如坚果云等第三方网盘）。该服务器地址与账号由您自行配置与控制，数据的存储与安全取决于您所选的第三方服务，我们无法访问您在该服务中的数据。", "When you proactively enable WebDAV cloud sync, your timetable data is uploaded to the WebDAV server you configure yourself (for example, a third-party cloud drive such as Jianguoyun). The server address and account are configured and controlled by you; the storage and security of your data depend on the third-party service you choose, and we cannot access your data within that service.", "當您主動開啟 WebDAV 雲同步時，您的課表資料會被上傳至您自行填寫的 WebDAV 伺服器（例如堅果雲等第三方網盤）。該伺服器地址與賬號由您自行配置與控制，資料的儲存與安全取決於您所選的第三方服務，我們無法訪問您在該服務中的資料。", "當您主動開啟 WebDAV 雲同步時，您的課表數據會被上傳至您自行填寫的 WebDAV 伺服器（例如堅果雲等第三方網盤）。該伺服器地址與賬號由您自行配置與控制，數據的存儲與安全取決於您所選的第三方服務，我們無法訪問您在該服務中的數據。", "WebDAV クラウド同期をあなたが有効にすると、時間割データはご自身で設定した WebDAV サーバー（例：坚果云などのサードパーティ製クラウドストレージ）にアップロードされます。サーバーアドレスとアカウントはあなた自身が設定・管理し、データの保存と安全性は選択したサードパーティサービスに依存します。当方はそのサービス上のデータにアクセスできません。")
            ),
            PolicyBlock.Sub(L("6. CalDAV 日历导入（可选）", "6. CalDAV calendar import (optional)", "6. CalDAV 日曆匯入（可選）", "6. CalDAV 日曆導入（可選）", "6. CalDAV カレンダーのインポート（任意）")),
            PolicyBlock.Para(
                L("当您使用「CalDAV 导入」时，您填写的服务器地址、账号、密码（或应用专用密码）会保存在本机，仅用于向您所填写的 CalDAV 服务器发起连接请求以读取日历中的日程事件并写入课表，不会上传至开发者服务器；启用定时导入后，应用仅在您打开应用时使用同一凭据向该服务器读取日程。您可以随时关闭定时导入或清除所填信息。", "When you use “CalDAV Import”, the server address, username and password (or app password) you enter are stored only on this device, and are used solely to connect to the CalDAV server you entered to read calendar events and write them into your timetable; they are never uploaded to the developer's server. When scheduled import is enabled, the App uses the same credentials to read events from that server only when you open the App. You can turn off scheduled import or clear the entered information at any time.", "當您使用「CalDAV 匯入」時，您填寫的伺服器地址、賬號、密碼（或應用專用密碼）會儲存在本機，僅用於向您所填寫的 CalDAV 伺服器發起連線請求以讀取日曆中的日程事件並寫入課表，不會上傳至開發者伺服器；啟用定時匯入後，應用僅在您開啟應用時使用同一憑據向該伺服器讀取日程。您可以隨時關閉定時匯入或清除所填資訊。", "當您使用「CalDAV 導入」時，您填寫的服務器地址、賬號、密碼（或應用專用密碼）會保存在本機，僅用於向您所填寫的 CalDAV 服務器發起連接請求以讀取日曆中的日程事件並寫入課表，不會上傳至開發者服務器；啟用定時導入後，應用僅在您打開應用時使用同一憑據向該服務器讀取日程。您可以隨時關閉定時導入或清除所填信息。", "「CalDAV インポート」を使用すると、入力されたサーバーアドレス、ユーザー名、パスワード（またはアプリ用パスワード）は端末内にのみ保存され、入力した CalDAV サーバーに接続してカレンダーの予定を読み取り時間割に書き込むためだけに使用されます。開発者のサーバーへアップロードされることはありません。定期インポートを有効にした場合も、アプリを開いたときにのみ同じ認証情報でサーバーから予定を読み取ります。定期インポートはいつでも無効にでき、入力した情報もいつでも消去できます。")
            ),
            PolicyBlock.Sub(L("7. 课表分享（可选）", "7. Timetable sharing (optional)", "7. 課表分享（可選）", "7. 課表分享（可選）", "7. 時間割の共有（任意）")),
            PolicyBlock.Para(
                L("当您使用「分享课表」生成分享口令时，被分享的课表数据会经开发者自建服务器临时中转，口令有效期为 30 分钟，到期后自动失效删除。该功能仅在您主动发起分享时使用，且仅包含课表课程与时间设置，不含设备标识等个人信息。", "When you use “Share timetable” to generate a share code, the shared timetable data is relayed temporarily through the developer's self-hosted server; the code is valid for 30 minutes and is automatically invalidated and deleted upon expiry. This feature is used only when you initiate a share, and it contains only the timetable's courses and time settings — no personal information such as device identifiers.", "當您使用「分享課表」生成分享口令時，被分享的課表資料會經開發者自建伺服器臨時中轉，口令有效期為 30 分鐘，到期後自動失效刪除。該功能僅在您主動發起分享時使用，且僅包含課表課程與時間設定，不含裝置標識等個人資訊。", "當您使用「分享課表」生成分享口令時，被分享的課表數據會經開發者自建伺服器臨時中轉，口令有效期為 30 分鐘，到期後自動失效刪除。該功能僅在您主動發起分享時使用，且僅包含課表課程與時間設定，不含設備標識等個人資訊。", "「時間割を共有」で共有コードを生成すると、共有される時間割データは開発者が自前で運用するサーバーを一時的に経由します。コードの有効期限は30分で、期限切れ後は自動的に無効化・削除されます。この機能はあなたが自ら共有を開始したときにのみ使用され、時間割の授業と時刻設定のみを含み、端末識別子などの個人情報は含まれません。")
            ),
            PolicyBlock.Sub(L("8. 备份、导入与导出文件", "8. Backup, import, and export files", "8. 備份、匯入與匯出檔案", "8. 備份、導入與導出檔案", "8. バックアップ、ファイルの読み込みと書き出し")),
            PolicyBlock.Para(
                L("当您使用本地备份、课表导出或导入功能时，相关文件会保存至您所选择的位置（如设备存储或系统分享目标）。这些文件由您自行保管，我们不会读取或上传。", "When you use local backup or the timetable export or import features, the relevant files are saved to the location you choose (such as device storage or a system share target). These files are kept under your own care, and we do not read or upload them.", "當您使用本地備份、課表匯出或匯入功能時，相關檔案會儲存至您所選擇的位置（如裝置儲存或系統分享目標）。這些檔案由您自行保管，我們不會讀取或上傳。", "當您使用本地備份、課表導出或導入功能時，相關檔案會保存至您所選擇的位置（如設備存儲或系統分享目標）。這些檔案由您自行保管，我們不會讀取或上傳。", "ローカルバックアップ、時間割の書き出し・読み込み機能を使用すると、関連ファイルはご自身が選択した場所（デバイスのストレージやシステムの共有先など）に保存されます。これらのファイルはご自身で管理され、当アプリが読み取ったりアップロードしたりすることはありません。")
            ),
            PolicyBlock.Sub(L("9. 我们不会收集的信息", "9. Information we do not collect", "9. 我們不會收集的資訊", "9. 我們不會收集的資訊", "9. 収集しない情報")),
            PolicyBlock.Bullets(
                listOf(
                    L("姓名、手机号、身份证号等身份信息；", "Identity information such as your name, phone number, and ID card number;", "姓名、手機號、身份證號等身份資訊；", "姓名、手機號、身份證號等身份資訊；", "氏名、電話番号、身分証番号などの身分情報；"),
                    L("通讯录、短信、通话记录、相册照片与视频；", "Contacts, SMS messages, call logs, and photos or videos in your gallery;", "通訊錄、簡訊、通話記錄、相簿照片與影片；", "通訊錄、短信、通話記錄、相冊照片與視頻；", "連絡先、SMS、通話履歴、写真や動画；"),
                    L("原始硬件唯一标识（IMEI、MAC 地址、设备序列号等）；Android ID 仅在本地用于生成不可逆哈希，服务端不会收到原始值；", "Raw hardware-unique identifiers (IMEI, MAC address, device serial number, etc.); ANDROID_ID is used only locally to derive an irreversible hash, and the server never receives the raw value;", "原始硬體唯一標識（IMEI、MAC 地址、裝置序列號等）；Android ID 僅在本地用於生成不可逆雜湊，服務端不會收到原始值；", "原始硬件唯一標識（IMEI、MAC 地址、設備序列號等）；Android ID 僅在本地用於生成不可逆哈希，服務端不會收到原始值；", "ハードウェア固有の識別子（IMEI、MAC アドレス、デバイスシリアル番号など）の生データ。Android ID はローカルでのみ不可逆ハッシュの生成に使用し、サーバーには元の値を送信しません；"),
                    L("您在其他应用中的使用行为。", "Your usage behavior in other apps.", "您在其他應用中的使用行為。", "您在其他應用中的使用行為。", "他のアプリでの利用状況。"),
                )
            ),
        )
    ),
    PolicySection(
        title = L("四、应用权限清单及使用目的", "4. App Permissions and Their Purposes", "四、應用權限清單及使用目的", "四、應用權限清單及使用目的", "4. アプリの権限一覧と使用目的"),
        blocks = listOf(
            PolicyBlock.Para(
                L("本应用仅在实现具体功能所必需的范围内申请系统权限。所有权限均在您同意本隐私政策之后、于您使用对应功能时按需申请；您可以随时在系统「设置 - 应用 - Nexio 课程表 - 权限」中查看、授权或撤销。", "The App requests system permissions only within the scope necessary to implement specific features. All permissions are requested on demand, after you agree to this privacy policy and when you use the corresponding feature. You can view, grant, or revoke them at any time under the system's “Settings - Apps - Nexio Schedule - Permissions”.", "本應用僅在實現具體功能所必需的範圍內申請系統權限。所有權限均在您同意本隱私政策之後、於您使用對應功能時按需申請；您可以隨時在系統「設定 - 應用 - Nexio 課程表 - 權限」中檢視、授權或撤銷。", "本應用僅在實現具體功能所必需的範圍內申請系統權限。所有權限均在您同意本隱私政策之後、於您使用對應功能時按需申請；您可以隨時在系統「設定 - 應用 - Nexio 課程表 - 權限」中查看、授權或撤銷。", "本アプリは、各機能の実現に必要な範囲でのみシステム権限を要求します。すべての権限は、本プライバシーポリシーに同意いただいた後、該当機能をご利用になる際に必要に応じて要求します。システムの「設定 - アプリ - Nexio 時間割 - 権限」からいつでも確認・許可・取り消しができます。")
            ),
            PolicyBlock.Table(
                headers = listOf(
                    L("权限", "Permission", "權限", "權限", "権限"),
                    L("使用目的", "Purpose", "使用目的", "使用目的", "利用目的"),
                    L("是否必需", "Required", "是否必需", "是否必需", "必須かどうか"),
                ),
                rows = listOf(
                    listOf(
                        L("INTERNET", "INTERNET", "INTERNET", "INTERNET", "INTERNET"),
                        L("访问网络。用于教务导入、CalDAV 日历导入、天气查询、检查更新、WebDAV 云同步、课表分享及统计上报。", "Network access. Used for academic system import, CalDAV calendar import, weather queries, checking for updates, WebDAV cloud sync, timetable sharing, and statistics reporting.", "訪問網路。用於教務匯入、CalDAV 日曆匯入、天氣查詢、檢查更新、WebDAV 雲同步、課表分享及統計上報。", "訪問網絡。用於教務導入、CalDAV 日曆導入、天氣查詢、檢查更新、WebDAV 雲同步、課表分享及統計上報。", "ネットワークへのアクセス。学務システムからの読み込み、CalDAV カレンダーのインポート、天気の取得、更新の確認、WebDAV クラウド同期、時間割の共有、統計情報の送信に使用します。"),
                        TAG_REQUIRED,
                    ),
                    listOf(
                        L("ACCESS_NETWORK_STATE", "ACCESS_NETWORK_STATE", "ACCESS_NETWORK_STATE", "ACCESS_NETWORK_STATE", "ACCESS_NETWORK_STATE"),
                        L("读取网络连接状态，无网络时避免无效请求并给出提示。", "Reads the network connection state to avoid ineffective requests and show a notice when there is no network.", "讀取網路連線狀態，無網路時避免無效請求並給出提示。", "讀取網絡連接狀態，無網絡時避免無效請求並給出提示。", "ネットワーク接続状態を読み取り、オフライン時は無駄なリクエストを避けて通知します。"),
                        TAG_REQUIRED,
                    ),
                    listOf(
                        L("POST_NOTIFICATIONS", "POST_NOTIFICATIONS", "POST_NOTIFICATIONS", "POST_NOTIFICATIONS", "POST_NOTIFICATIONS"),
                        L("发送课前提醒、次日课程提醒、上课中等通知。", "Sends notifications such as pre-class reminders, next-day course reminders, and in-class alerts.", "傳送課前提醒、次日課程提醒、上課中等通知。", "發送課前提醒、次日課程提醒、上課中等通知。", "授業前のリマインダー、翌日の授業通知、授業中などの通知を送信します。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("VIBRATE", "VIBRATE", "VIBRATE", "VIBRATE", "VIBRATE"),
                        L("课程提醒通知的振动提示。", "Vibration feedback for course reminder notifications.", "課程提醒通知的振動提示。", "課程提醒通知的振動提示。", "授業リマインダー通知のバイブレーション設定です。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("POST_PROMOTED_NOTIFICATIONS", "POST_PROMOTED_NOTIFICATIONS", "POST_PROMOTED_NOTIFICATIONS", "POST_PROMOTED_NOTIFICATIONS", "POST_PROMOTED_NOTIFICATIONS"),
                        L("Android 16 及以上将「上课中」常驻提醒提升为实时更新通知展示；系统自动授予的普通权限，不涉及个人信息。", "On Android 16 and above, promotes the persistent “in class” reminder to a real-time updating notification. A normal permission granted automatically by the system; involves no personal information.", "Android 16 及以上將「上課中」常駐提醒提升為即時更新通知展示；系統自動授予的普通權限，不涉及個人資訊。", "Android 16 及以上將「上課中」常駐提醒提升為實時更新通知展示；系統自動授予的普通權限，不涉及個人資訊。", "Android 16 以降では、「授業中」の常駐リマインダーをリアルタイム更新通知として表示します。システムにより自動付与される通常の権限で、個人情報は扱いません。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("SCHEDULE_EXACT_ALARM", "SCHEDULE_EXACT_ALARM", "SCHEDULE_EXACT_ALARM", "SCHEDULE_EXACT_ALARM", "SCHEDULE_EXACT_ALARM"),
                        L("按课程开始时间准时触发课前提醒；需在系统「闹钟和提醒」手动授权，未授权时自动降级为非精确提醒。", "Triggers pre-class reminders exactly at each course's scheduled start time. Requires manual authorization under the system's “Alarms & reminders” setting; without it, reminders automatically fall back to inexact alarms.", "按課程開始時間準時觸發課前提醒；需在系統「鬧鐘和提醒」手動授權，未授權時自動降級為非精確提醒。", "按課程開始時間準時觸發課前提醒；需在系統「鬧鐘和提醒」手動授權，未授權時自動降級為非精確提醒。", "各授業の開始時刻に正確に授業前リマインダーを発行します。システムの「アラームと通知」設定での手動許可が必要で、未許可の場合は精度の低いリマインダーに自動的に切り替わります。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("RECEIVE_BOOT_COMPLETED", "RECEIVE_BOOT_COMPLETED", "RECEIVE_BOOT_COMPLETED", "RECEIVE_BOOT_COMPLETED", "RECEIVE_BOOT_COMPLETED"),
                        L("设备重启后重新注册已设置的课程提醒，避免重启后提醒失效。", "Re-registers the configured course reminders after the device restarts, so that reminders do not stop working after a reboot.", "裝置重啟後重新註冊已設定的課程提醒，避免重啟後提醒失效。", "設備重啟後重新註冊已設定的課程提醒，避免重啟後提醒失效。", "端末再起動後に設定済みの授業リマインダーを再登録し、再起動で通知が効かなくなるのを防ぎます。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("ACCESS_NOTIFICATION_POLICY", "ACCESS_NOTIFICATION_POLICY", "ACCESS_NOTIFICATION_POLICY", "ACCESS_NOTIFICATION_POLICY", "ACCESS_NOTIFICATION_POLICY"),
                        L("实现「上课勿扰」，上课期间自动开启系统勿扰；需在系统「免打扰访问权限」单独授权。", "Enables “Do not disturb during class”, which automatically turns on the system Do Not Disturb mode during class. Requires separate authorization under the system's “Do Not Disturb access” setting.", "實現「上課勿擾」，上課期間自動開啟系統勿擾；需在系統「免打擾訪問權限」單獨授權。", "實現「上課勿擾」，上課期間自動開啟系統勿擾；需在系統「免打擾訪問權限」單獨授權。", "「授業中のおやすみモード」を実現します。授業中にシステムのおやすみモードを自動で有効にします。システムの「おやすみモードへのアクセス許可」で個別に許可が必要です。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("MODIFY_AUDIO_SETTINGS", "MODIFY_AUDIO_SETTINGS", "MODIFY_AUDIO_SETTINGS", "MODIFY_AUDIO_SETTINGS", "MODIFY_AUDIO_SETTINGS"),
                        L("配合课程提醒通知的声音与静音相关设置。", "Works with the sound and mute related settings of course reminder notifications.", "配合課程提醒通知的聲音與靜音相關設定。", "配合課程提醒通知的聲音與靜音相關設定。", "授業リマインダー通知の音量・ミュート関連の設定と連動します。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION", "ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION", "ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION", "ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION", "ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION"),
                        L("仅在开启天气功能并授权后获取当前位置查询天气；不使用天气功能则不申请、不获取。", "Obtains the current location to query the weather only after the weather feature is enabled and the permission is granted. Not requested or obtained if the weather feature is not used.", "僅在開啟天氣功能並授權後獲取當前位置查詢天氣；不使用天氣功能則不申請、不獲取。", "僅在開啟天氣功能並授權後獲取當前位置查詢天氣；不使用天氣功能則不申請、不獲取。", "天気機能を有効にして許可した場合にのみ、現在地を取得して天気を検索します。天気機能を使用しない場合は、許可を求めず位置情報も取得しません。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("BLUETOOTH_SCAN / BLUETOOTH_CONNECT（Android 11 及以下为 BLUETOOTH / BLUETOOTH_ADMIN）", "BLUETOOTH_SCAN / BLUETOOTH_CONNECT (BLUETOOTH / BLUETOOTH_ADMIN on Android 11 and below)", "BLUETOOTH_SCAN / BLUETOOTH_CONNECT（Android 11 及以下為 BLUETOOTH / BLUETOOTH_ADMIN）", "BLUETOOTH_SCAN / BLUETOOTH_CONNECT（Android 11 及以下為 BLUETOOTH / BLUETOOTH_ADMIN）", "BLUETOOTH_SCAN / BLUETOOTH_CONNECT（Android 11 以下では BLUETOOTH / BLUETOOTH_ADMIN）"),
                        L("将课表导出到你的蓝牙设备（如手表、手环）时扫描并连接该设备；扫描已声明不用于推断位置，不导出则不申请。", "Scans for and connects to your Bluetooth device (such as a watch or band) when exporting the timetable to it. The scan is declared not to be used for inferring location, and the permission is not requested unless you export.", "將課表匯出到你的藍牙裝置（如手錶、手環）時掃描並連線該裝置；掃描已聲明不用於推斷位置，不匯出則不申請。", "將課表導出到你的藍牙設備（如手錶、手環）時掃描並連接該設備；掃描已聲明不用於推斷位置，不導出則不申請。", "時間割を Bluetooth 対応端末（スマートウォッチやバンドなど）に書き出す際、その端末をスキャンして接続します。スキャンは位置情報の推定に使用しないと宣言されており、書き出さない場合は権限を要求しません。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("READ_CALENDAR / WRITE_CALENDAR", "READ_CALENDAR / WRITE_CALENDAR", "READ_CALENDAR / WRITE_CALENDAR", "READ_CALENDAR / WRITE_CALENDAR", "READ_CALENDAR / WRITE_CALENDAR"),
                        L("将课程同步到系统日历、并避免重复写入；仅在你主动使用「同步到日历」时申请，可随时在系统设置中撤销。", "Syncs courses into the system calendar and avoids duplicate entries. Requested only when you actively use “Sync to calendar”, and can be revoked in the system settings at any time.", "將課程同步到系統日曆、並避免重複寫入；僅在你主動使用「同步到日曆」時申請，可隨時在系統設定中撤銷。", "將課程同步到系統日曆、並避免重複寫入；僅在你主動使用「同步到日曆」時申請，可隨時在系統設定中撤銷。", "授業をシステムカレンダーに同期し、重複登録を防ぎます。権限は「カレンダーに同期」をあなたが使用したときにのみ要求し、システム設定からいつでも取り消せます。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("FOREGROUND_SERVICE / FOREGROUND_SERVICE_SPECIAL_USE / WAKE_LOCK", "FOREGROUND_SERVICE / FOREGROUND_SERVICE_SPECIAL_USE / WAKE_LOCK", "FOREGROUND_SERVICE / FOREGROUND_SERVICE_SPECIAL_USE / WAKE_LOCK", "FOREGROUND_SERVICE / FOREGROUND_SERVICE_SPECIAL_USE / WAKE_LOCK", "FOREGROUND_SERVICE / FOREGROUND_SERVICE_SPECIAL_USE / WAKE_LOCK"),
                        L("保障课程提醒触发与桌面小组件刷新在后台可靠运行。", "Keeps course reminder triggering and home-screen widget refreshes running reliably in the background.", "保障課程提醒觸發與桌面小工具重新整理在後臺可靠執行。", "保障課程提醒觸發與桌面小工具刷新在後台可靠運行。", "授業リマインダーの発動とホーム画面ウィジェットの更新をバックグラウンドで確実に動作させます。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"),
                        L("引导你在系统设置中允许本应用后台运行，避免省电策略导致提醒被延迟或拦截；需你手动确认。", "Guides you to allow the App to run in the background in the system settings, so that battery-saving policies do not delay or block reminders. Requires your manual confirmation.", "引導你在系統設定中允許本應用後臺執行，避免省電策略導致提醒被延遲或攔截；需你手動確認。", "引導你在系統設定中允許本應用後台運行，避免省電策略導致提醒被延遲或攔截；需你手動確認。", "システム設定で本アプリのバックグラウンド動作を許可するよう案内します。省電力設定によるリマインダーの遅延・ブロックを防ぐためです。手動での確認が必要です。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("WRITE_EXTERNAL_STORAGE（仅 Android 9 及以下）", "WRITE_EXTERNAL_STORAGE (Android 9 and below only)", "WRITE_EXTERNAL_STORAGE（僅 Android 9 及以下）", "WRITE_EXTERNAL_STORAGE（僅 Android 9 及以下）", "WRITE_EXTERNAL_STORAGE（Android 9 以下のみ）"),
                        L("将课表备份与导出文件写入设备存储；Android 10 及以上无需该权限。", "Writes timetable backups and exported files to device storage. Not needed on Android 10 and above.", "將課表備份與匯出檔案寫入裝置儲存；Android 10 及以上無需該權限。", "將課表備份與導出檔案寫入設備存儲；Android 10 及以上無需該權限。", "時間割のバックアップや書き出しファイルをデバイスのストレージに保存します。Android 10 以降ではこの権限は不要です。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("REQUEST_INSTALL_PACKAGES", "REQUEST_INSTALL_PACKAGES", "REQUEST_INSTALL_PACKAGES", "REQUEST_INSTALL_PACKAGES", "REQUEST_INSTALL_PACKAGES"),
                        L("仅当你主动检查并选择更新时，用于下载并安装新版本安装包。", "Used to download and install the new version package only when you actively check for updates and choose to install one.", "僅當你主動檢查並選擇更新時，用於下載並安裝新版本安裝包。", "僅當你主動檢查並選擇更新時，用於下載並安裝新版本安裝包。", "あなたが自ら更新を確認し、インストールを選んだ場合にのみ、新しいバージョンのインストールパッケージをダウンロード・インストールするために使用します。"),
                        TAG_OPTIONAL,
                    ),
                    listOf(
                        L("Shizuku 授权（非系统权限）", "Shizuku authorization (not a system permission)", "Shizuku 授權（非系統權限）", "Shizuku 授權（非系統權限）", "Shizuku の許可（システム権限ではありません）"),
                        L("需你自行安装 Shizuku 并在其中授权，用于超级岛 / 灵动岛通知的进阶展示。", "Requires you to install Shizuku yourself and grant authorization within it; used for the advanced display of Super Island / Dynamic Island notifications.", "需你自行安裝 Shizuku 並在其中授權，用於超級島 / 靈動島通知的進階展示。", "需你自行安裝 Shizuku 並在其中授權，用於超級島 / 靈動島通知的進階展示。", "Shizuku を自分でインストールし、アプリ内で許可する必要があります。スーパーアイランド／ダイナミックアイランド通知の高度な表示に使用します。"),
                        TAG_OPTIONAL,
                    ),
                )
            ),
            PolicyBlock.Para(
                L("标注为「可选」的权限，拒绝授权不影响课程表查看、课程管理等核心功能，仅会导致对应的附加功能不可用。", "For permissions marked “Optional”, declining authorization does not affect core features such as viewing your timetable or managing courses; it only makes the corresponding extra features unavailable.", "標註為「可選」的權限，拒絕授權不影響課程表檢視、課程管理等核心功能，僅會導致對應的附加功能不可用。", "標註為「可選」的權限，拒絕授權不影響課程表查看、課程管理等核心功能，僅會導致對應的附加功能不可用。", "「任意」と表示された権限は、許可しなくても時間割の閲覧や授業管理などの主要機能には影響せず、該当する追加機能のみが利用できなくなります。")
            ),
        )
    ),
    PolicySection(
        title = L("五、第三方服务清单", "5. Third-Party Services", "五、第三方服務清單", "五、第三方服務清單", "5. サードパーティサービス一覧"),
        blocks = listOf(
            PolicyBlock.Para(
                L("为实现特定功能，本应用在您使用相关功能时会与以下第三方服务通信。这些服务仅接收完成功能所必需的信息，各服务方对其信息处理行为负责，请同时参阅其各自的隐私政策。", "To deliver specific features, the App communicates with the following third-party services when you use the corresponding features. Each service receives only the information necessary to complete the function in question; each provider is responsible for its own information processing, and we encourage you to also review their respective privacy policies.", "為實現特定功能，本應用在您使用相關功能時會與以下第三方服務通訊。這些服務僅接收完成功能所必需的資訊，各服務方對其資訊處理行為負責，請同時參閱其各自的隱私政策。", "為實現特定功能，本應用在您使用相關功能時會與以下第三方服務通信。這些服務僅接收完成功能所必需的資訊，各服務方對其資訊處理行為負責，請同時參閲其各自的隱私政策。", "特定の機能を実現するため、本アプリは該当機能をご利用の際に以下の第三者サービスと通信します。これらのサービスには機能の実行に必要な情報のみが送信され、各サービス提供者が情報の取り扱いに責任を負います。各サービスのプライバシーポリシーも併せてご確認ください。")
            ),
            PolicyBlock.Table(
                headers = listOf(
                    L("服务 / 提供方", "Service / Provider", "服務 / 提供方", "服務 / 提供方", "サービス / 提供元"),
                    L("用途", "Purpose", "用途", "用途", "用途"),
                    L("涉及的信息", "Information involved", "涉及的資訊", "涉及的資訊", "扱う情報"),
                ),
                rows = listOf(
                    listOf(
                        L("Nexio 服务端（开发者自建，nexioschedule.icu）", "Nexio server (self-hosted by the developer, nexioschedule.icu)", "Nexio 服務端（開發者自建，nexioschedule.icu）", "Nexio 服務端（開發者自建，nexioschedule.icu）", "Nexio サーバー（開発者が自前で運用、nexioschedule.icu）"),
                        L("安装/活跃统计、应用公告下发、课表分享口令中转、赞赏榜展示", "Install/activity statistics, in-app announcement delivery, timetable share-code relaying, and the supporters leaderboard", "安裝/活躍統計、應用公告下發、課表分享口令中轉、讚賞榜展示", "安裝/活躍統計、應用公告下發、課表分享口令中轉、讚賞榜展示", "インストール数・アクティブユーザー統計、アプリ内のお知らせ配信、時間割共有コードの中継、応援ランキングの表示"),
                        L("稳定设备标识（不可逆哈希）、设备型号、品牌/厂商、系统版本、应用版本、事件时间", "Stable device identifier (irreversible hash), device model, brand/manufacturer, system version, app version, and event timestamps", "穩定裝置標識（不可逆雜湊）、裝置型號、品牌/廠商、系統版本、應用版本、事件時間", "穩定設備標識（不可逆哈希）、設備型號、品牌/廠商、系統版本、應用版本、事件時間", "安定した端末識別子（不可逆ハッシュ）、端末モデル、ブランド／メーカー、OS バージョン、アプリバージョン、イベント発生日時"),
                    ),
                    listOf(
                        L("天气服务（小米天气，weatherapi.market.xiaomi.com）", "Weather service (Mi Weather, weatherapi.market.xiaomi.com)", "天氣服務（小米天氣，weatherapi.market.xiaomi.com）", "天氣服務（小米天氣，weatherapi.market.xiaomi.com）", "天気サービス（Xiaomi 天気、weatherapi.market.xiaomi.com）"),
                        L("展示所在地天气", "Displays the weather at your location", "展示所在地天氣", "展示所在地天氣", "現在地の天気を表示します"),
                        L("经纬度坐标", "Latitude and longitude coordinates", "經緯度座標", "經緯度座標", "緯度・経度の座標"),
                    ),
                    listOf(
                        L("天气服务（中国天气网，d1.weather.com.cn）", "Weather service (China Weather Network, d1.weather.com.cn)", "天氣服務（中國天氣網，d1.weather.com.cn）", "天氣服務（中國天氣網，d1.weather.com.cn）", "天気サービス（中国天気網、d1.weather.com.cn）"),
                        L("展示所在地天气（可切换数据源）", "Displays the weather at your location (data source switchable)", "展示所在地天氣（可切換資料來源）", "展示所在地天氣（可切換數據源）", "現在地の天気を表示（データソースは切り替え可能）"),
                        L("定位解析得到的城市编码", "The city code resolved from your location", "定位解析得到的城市編碼", "定位解析得到的城市編碼", "位置情報から解決された都市コード"),
                    ),
                    listOf(
                        L("天气服务（Open-Meteo，api.open-meteo.com / air-quality-api.open-meteo.com）", "Weather service (Open-Meteo, api.open-meteo.com / air-quality-api.open-meteo.com)", "天氣服務（Open-Meteo，api.open-meteo.com / air-quality-api.open-meteo.com）", "天氣服務（Open-Meteo，api.open-meteo.com / air-quality-api.open-meteo.com）", "天気サービス（Open-Meteo、api.open-meteo.com / air-quality-api.open-meteo.com）"),
                        L("备用天气数据源与空气质量", "Fallback weather source and air quality", "備用天氣資料來源與空氣質量", "備用天氣數據源與空氣質素", "予備の天気データソースと大気品質"),
                        L("经纬度坐标", "Latitude and longitude coordinates", "經緯度座標", "經緯度座標", "緯度・経度の座標"),
                    ),
                    listOf(
                        L("节假日数据接口（api.apihubs.cn）", "Holiday data API (api.apihubs.cn)", "節假日資料介面（api.apihubs.cn）", "節假日數據接口（api.apihubs.cn）", "祝日データ API（api.apihubs.cn）"),
                        L("获取法定节假日与调休安排", "Fetches public holidays and adjusted working days", "獲取法定節假日與調休安排", "獲取法定節假日與調休安排", "法定祝日と振替日程を取得します"),
                        L("无个人标识，仅请求年份", "No personal identifiers; only the year is requested", "無個人標識，僅請求年份", "無個人標識，僅請求年份", "個人識別情報はなく、年のみを要求します"),
                    ),
                    listOf(
                        L("GitHub / Gitee Releases 接口", "GitHub / Gitee Releases APIs", "GitHub / Gitee Releases 介面", "GitHub / Gitee Releases 接口", "GitHub / Gitee Releases API"),
                        L("检查应用新版本", "Checks for new versions of the App", "檢查應用新版本", "檢查應用新版本", "アプリの新しいバージョンを確認します"),
                        L("无个人标识，仅请求版本信息", "No personal identifiers; only version information is requested", "無個人標識，僅請求版本資訊", "無個人標識，僅請求版本資訊", "個人を特定する情報はなく、バージョン情報のみを要求します"),
                    ),
                    listOf(
                        L("unpkg CDN（holiday-calendar 数据）", "unpkg CDN (holiday-calendar data)", "unpkg CDN（holiday-calendar 資料）", "unpkg CDN（holiday-calendar 數據）", "unpkg CDN（holiday-calendar のデータ）"),
                        L("获取节假日与调休数据", "Fetches holiday and adjusted-working-day data", "獲取節假日與調休資料", "獲取節假日與調休數據", "祝日と振替休日のデータを取得します"),
                        L("无个人标识", "No personal identifiers", "無個人標識", "無個人標識", "個人を特定する情報はありません"),
                    ),
                    listOf(
                        L("星链课表（api.starlinkkb.cn）", "Starlink Timetable (api.starlinkkb.cn)", "星鏈課表（api.starlinkkb.cn）", "星鏈課表（api.starlinkkb.cn）", "星链時間割（api.starlinkkb.cn）"),
                        L("导入第三方课表分享", "Imports timetable shares from third-party apps", "匯入第三方課表分享", "導入第三方課表分享", "サードパーティ製アプリの時間割共有を読み込みます"),
                        L("您输入的分享码", "The share code you enter", "您輸入的分享碼", "您輸入的分享碼", "入力した共有コード"),
                    ),
                    listOf(
                        L("WakeUp 课表（api.wakeup.fun）", "WakeUp Schedule (api.wakeup.fun)", "WakeUp 課表（api.wakeup.fun）", "WakeUp 課表（api.wakeup.fun）", "WakeUp 時間割（api.wakeup.fun）"),
                        L("导入第三方课表分享", "Imports timetable shares from third-party apps", "匯入第三方課表分享", "導入第三方課表分享", "サードパーティ製アプリの時間割共有を読み込みます"),
                        L("您输入的分享码", "The share code you enter", "您輸入的分享碼", "您輸入的分享碼", "入力した共有コード"),
                    ),
                    listOf(
                        L("拾光课表脚本仓库（Gitee）", "Shiguang Timetable script repository (Gitee)", "拾光課表腳本倉庫（Gitee）", "拾光課表腳本倉庫（Gitee）", "拾光時間割スクリプトリポジトリ（Gitee）"),
                        L("获取教务系统导入脚本", "Fetches academic system import scripts", "獲取教務系統匯入腳本", "獲取教務系統導入腳本", "学務システムの読み込みスクリプトを取得します"),
                        L("无个人标识", "No personal identifiers", "無個人標識", "無個人標識", "個人を特定する情報はありません"),
                    ),
                    listOf(
                        L("系统定位与地理编码服务（操作系统）", "System location and geocoding services (operating system)", "系統定位與地理編碼服務（作業系統）", "系統定位與地理編碼服務（作業系統）", "システムの位置情報・ジオコーディングサービス（OS）"),
                        L("将定位坐标解析为城市名称", "Resolves location coordinates into a city name", "將定位座標解析為城市名稱", "將定位座標解析為城市名稱", "位置座標を都市名に変換します"),
                        L("经纬度坐标", "Latitude and longitude coordinates", "經緯度座標", "經緯度座標", "緯度・経度の座標"),
                    ),
                )
            ),
            PolicyBlock.Note(
                L("本应用未接入任何广告 SDK、第三方商业数据统计 SDK 或用户画像服务。发送至境外服务（如 GitHub、unpkg）的请求仅包含公开的版本或数据信息，不含您的个人信息或课表内容。", "The App integrates no advertising SDK, third-party commercial analytics SDK, or user-profiling service. Requests sent to services outside mainland China (such as GitHub and unpkg) contain only public version or data information, never your personal information or timetable content.", "本應用未接入任何廣告 SDK、第三方商業資料統計 SDK 或使用者畫像服務。傳送至境外服務（如 GitHub、unpkg）的請求僅包含公開的版本或資料資訊，不含您的個人資訊或課表內容。", "本應用未接入任何廣告 SDK、第三方商業數據統計 SDK 或用戶畫像服務。發送至境外服務（如 GitHub、unpkg）的請求僅包含公開的版本或數據資訊，不含您的個人資訊或課表內容。", "本アプリは広告 SDK、第三者による商業的な統計 SDK、ユーザープロファイリングサービスを一切利用していません。国外のサービス（GitHub、unpkg など）へのリクエストには公開されているバージョン情報やデータ情報のみが含まれ、お客様の個人情報や時間割の内容は含まれません。")
            ),
        )
    ),
    PolicySection(
        title = L("六、信息的存储与保护", "6. Storage and Protection of Information", "六、資訊的儲存與保護", "六、資訊的存儲與保護", "6. 情報の保存と保護"),
        blocks = listOf(
            PolicyBlock.Bullets(
                listOf(
                    L("存储地点：本应用收集的去标识化统计信息存储于中华人民共和国境内的服务器（阿里云 ECS）中，不涉及个人信息出境。", "Storage location: the de-identified statistics collected by the App are stored on servers within the People's Republic of China (Alibaba Cloud ECS); no personal information is transferred out of the country.", "儲存地點：本應用收集的去標識化統計資訊儲存於中華人民共和國境內的伺服器（阿里雲 ECS）中，不涉及個人資訊出境。", "存儲地點：本應用收集的去標識化統計資訊存儲於中華人民共和國境內的伺服器（阿里雲 ECS）中，不涉及個人資訊出境。", "保存場所：本アプリが収集する非識別化統計情報は、中華人民共和国国内のサーバー（Alibaba Cloud ECS）に保存され、個人情報の海外送信は行われません。"),
                    L("存储期限：课表等核心数据存储于您的设备本地，由您自行控制；去标识化统计信息在实现统计目的所必需的期限内保存，超出期限后将予以删除或匿名化处理；分享口令数据在 30 分钟有效期届满后自动删除。", "Retention period: core data such as your timetable is stored locally on your device and remains under your control; de-identified statistics are kept only for the period necessary to fulfill the statistical purposes and are deleted or anonymized once that period expires; share-code data is deleted automatically when its 30-minute validity period ends.", "儲存期限：課表等核心資料儲存於您的裝置本地，由您自行控制；去標識化統計資訊在實現統計目的所必需的期限內儲存，超出期限後將予以刪除或匿名化處理；分享口令資料在 30 分鐘有效期屆滿後自動刪除。", "存儲期限：課表等核心數據存儲於您的設備本地，由您自行控制；去標識化統計資訊在實現統計目的所必需的期限內保存，超出期限後將予以刪除或匿名化處理；分享口令數據在 30 分鐘有效期屆滿後自動刪除。", "保存期間：時間割などのコアデータはお使いの端末内に保存され、お客様自身が管理します。匿名化された統計情報は統計目的に必要な期間のみ保存され、期間経過後は削除または匿名化されます。共有コードのデータは30分の有効期限が切れると自動的に削除されます。"),
                    L("安全措施：我们采用访问控制、传输与存储加密（在支持的链路上）等合理可行的安全措施保护信息安全，并限制内部人员对数据的访问。但请您理解，任何技术手段都无法保证绝对安全，请妥善保管您的设备与账户信息。", "Security measures: we adopt reasonably practicable security measures — such as access control and encryption of transmission and storage (on supported links) — to protect information security, and we restrict internal personnel's access to data. Please understand, however, that no technical measure can guarantee absolute security, so please keep your device and account information safe.", "安全措施：我們採用訪問控制、傳輸與儲存加密（在支援的鏈路上）等合理可行的安全措施保護資訊安全，並限制內部人員對資料的訪問。但請您理解，任何技術手段都無法保證絕對安全，請妥善保管您的裝置與賬戶資訊。", "安全措施：我們採用訪問控制、傳輸與存儲加密（在支持的鏈路上）等合理可行的安全措施保護資訊安全，並限制內部人員對數據的訪問。但請您理解，任何技術手段都無法保證絕對安全，請妥善保管您的設備與賬户資訊。", "セキュリティ対策：アクセス制御、通信・保存時の暗号化（対応している経路に限る）など、合理的に実行可能な対策を講じて情報の安全性を守り、社内担当者のデータアクセスを制限しています。ただし、いかなる技術的手段でも絶対的な安全を保証することはできませんので、デバイスとアカウント情報は大切に管理してください。"),
                )
            ),
        )
    ),
    PolicySection(
        title = L("七、信息的共享、转让与公开披露", "7. Sharing, Transfer, and Public Disclosure of Information", "七、資訊的共享、轉讓與公開披露", "七、資訊的共享、轉讓與公開披露", "7. 情報の共有・譲渡・公表"),
        blocks = listOf(
            PolicyBlock.Bullets(
                listOf(
                    L("共享：除为实现本政策所述功能所必需（如天气查询向天气服务商发送坐标、云同步向您指定的 WebDAV 服务上传数据）外，我们不会向任何第三方共享您的信息。", "Sharing: except where necessary to deliver the features described in this policy (for example, sending coordinates to the weather service provider for weather queries, or uploading data to the WebDAV service you designate for cloud sync), we do not share your information with any third party.", "共享：除為實現本政策所述功能所必需（如天氣查詢向天氣服務商傳送座標、雲同步向您指定的 WebDAV 服務上傳資料）外，我們不會向任何第三方共享您的資訊。", "共享：除為實現本政策所述功能所必需（如天氣查詢向天氣服務商發送座標、雲同步向您指定的 WebDAV 服務上傳數據）外，我們不會向任何第三方共享您的資訊。", "共有：本ポリシーに記載された機能を実現するために必要な場合（例：天気検索のために気象サービス事業者へ座標を送信する、クラウド同期のためにご指定の WebDAV サービスへデータをアップロードする）を除き、お客様の情報を第三者と共有することはありません。"),
                    L("转让：我们不会将您的信息转让给任何公司、组织或个人。", "Transfer: we do not transfer your information to any company, organization, or individual.", "轉讓：我們不會將您的資訊轉讓給任何公司、組織或個人。", "轉讓：我們不會將您的資訊轉讓給任何公司、組織或個人。", "譲渡：お客様の情報をいかなる企業、組織、個人にも譲渡しません。"),
                    L("公开披露：我们不会公开披露您的信息。仅在法律法规要求、司法机关或行政机关依法提出要求时，我们才可能依法提供必要的信息。", "Public disclosure: we do not publicly disclose your information. Only where laws and regulations so require, or where judicial or administrative authorities make a lawful request, may we provide the necessary information in accordance with the law.", "公開披露：我們不會公開披露您的資訊。僅在法律法規要求、司法機關或行政機關依法提出要求時，我們才可能依法提供必要的資訊。", "公開披露：我們不會公開披露您的資訊。僅在法律法規要求、司法機關或行政機關依法提出要求時，我們才可能依法提供必要的資訊。", "公表：当社はお客様の情報を公表しません。法令の定めがある場合、または司法機関・行政機関から法に基づく要請があった場合に限り、必要な情報を法に従って提供することがあります。"),
                )
            ),
        )
    ),
    PolicySection(
        title = L("八、您的权利", "8. Your Rights", "八、您的權利", "八、您的權利", "8. あなたの権利"),
        blocks = listOf(
            PolicyBlock.Para(
                L("在个人信息处理活动中，您依法享有以下权利，我们为您提供了实现途径：", "In personal information processing activities, you enjoy the following rights under the law, and we provide the means for you to exercise them:", "在個人資訊處理活動中，您依法享有以下權利，我們為您提供了實現途徑：", "在個人資訊處理活動中，您依法享有以下權利，我們為您提供了實現途徑：", "個人情報の取り扱いにおいて、法令に基づき以下の権利を有しており、その行使方法をご用意しています：")
            ),
            PolicyBlock.Bullets(
                listOf(
                    L("查阅与更正：您的课程表等数据均可在本应用内直接查看、编辑和修改。", "Access and correction: your timetable and other data can be viewed, edited, and modified directly within the App.", "查閱與更正：您的課程表等資料均可在本應用內直接檢視、編輯和修改。", "查閲與更正：您的課程表等數據均可在本應用內直接查看、編輯和修改。", "閲覧と訂正：お客様の時間割などのデータは、本アプリ内で直接閲覧・編集・修正できます。"),
                    L("删除：您可在应用内删除课程、课表及本地备份数据；卸载本应用将删除设备本地存储的全部数据，但 iOS 系统钥匙串中的设备标识可能保留。", "Deletion: you can delete courses, timetables, and local backup data within the App; uninstalling the App deletes all data stored locally on the device, but the device identifier in the iOS system Keychain may remain.", "刪除：您可在應用內刪除課程、課表及本地備份資料；解除安裝本應用將刪除裝置本地儲存的全部資料，但 iOS 系統鑰匙串中的裝置標識可能保留。", "刪除：您可在應用內刪除課程、課表及本地備份數據；卸載本應用將刪除設備本地存儲的全部數據，但 iOS 系統鑰匙串中的設備標識可能保留。", "削除について：アプリ内で授業、時間割、ローカルバックアップデータを削除できます。アプリをアンインストールすると、端末内のローカルストレージに保存されたすべてのデータが削除されますが、iOS システムのキーチェーンに保存された端末識別子は残る場合があります。"),
                    L("撤回授权：您可随时在系统「设置 - 应用 - Nexio 课程表 - 权限」中关闭定位、通知等权限，或在应用内关闭天气、云同步等功能；也可在「关于」页点击「撤回同意」。", "Withdrawal of consent: you can turn off permissions such as location and notifications at any time under the system's “Settings - Apps - Nexio Schedule - Permissions”, or disable features such as weather and cloud sync within the App; you can also tap “Withdraw consent” on the “About” page.", "撤回授權：您可隨時在系統「設定 - 應用 - Nexio 課程表 - 權限」中關閉定位、通知等權限，或在應用內關閉天氣、雲同步等功能；也可在「關於」頁點選「撤回同意」。", "撤回授權：您可隨時在系統「設定 - 應用 - Nexio 課程表 - 權限」中關閉定位、通知等權限，或在應用內關閉天氣、雲同步等功能；也可在「關於」頁點擊「撤回同意」。", "同意の撤回：位置情報や通知などの権限は、システムの「設定 - アプリ - Nexio 時間割 - 権限」でいつでもオフにできます。アプリ内で天気やクラウド同期などの機能をオフにすることもできます。「概要」ページの「同意を撤回する」をタップしても構いません。"),
                    L("注销与删除服务器数据：本应用无账号体系，无需注销账户。若您希望删除与您设备标识关联的去标识化统计数据，或对信息处理有任何诉求，请发送邮件至 439089703@qq.com。", "Account cancellation and server data deletion: the App has no account system, so there is no account to cancel. If you wish to delete the de-identified statistics associated with your device identifier, or have any other request regarding the processing of your information, please email 439089703@qq.com.", "登出與刪除伺服器資料：本應用無賬號體系，無需登出賬戶。若您希望刪除與您裝置標識關聯的去標識化統計資料，或對資訊處理有任何訴求，請傳送郵件至 439089703@qq.com。", "註銷與刪除伺服器數據：本應用無賬號體系，無需註銷賬户。若您希望刪除與您設備標識關聯的去標識化統計數據，或對資訊處理有任何訴求，請發送郵件至 439089703@qq.com。", "退会およびサーバーデータの削除について：本アプリにはアカウント制度がないため、退会するアカウントはありません。端末識別子に関連付けられた匿名化統計データを削除したい場合、または情報の取り扱いについてご要望がある場合は、439089703@qq.com までメールをお送りください。"),
                )
            ),
        )
    ),
    PolicySection(
        title = L("九、未成年人保护", "9. Protection of Minors", "九、未成年人保護", "九、未成年人保護", "9. 未成年者の保護"),
        blocks = listOf(
            PolicyBlock.Para(
                L("本应用主要面向高校学生等用户群体。若您是未满 14 周岁的未成年人，请务必在您的父母或其他监护人的指导下阅读本政策并决定是否使用本应用；若您是未成年人的监护人，请在未成年人使用本应用前向其说明本政策内容。我们不会主动收集未成年人的个人信息，如发现相关情况，我们将及时删除。", "The App is primarily intended for users such as college and university students. If you are a minor under the age of 14, please be sure to read this policy and decide whether to use the App under the guidance of your parents or other guardian; if you are the guardian of a minor, please explain this policy to them before they use the App. We do not proactively collect personal information from minors, and if we become aware of any such case, we will delete it promptly.", "本應用主要面向高校學生等使用者群體。若您是未滿 14 週歲的未成年人，請務必在您的父母或其他監護人的指導下閱讀本政策並決定是否使用本應用；若您是未成年人的監護人，請在未成年人使用本應用前向其說明本政策內容。我們不會主動收集未成年人的個人資訊，如發現相關情況，我們將及時刪除。", "本應用主要面向高校學生等用戶群體。若您是未滿 14 週歲的未成年人，請務必在您的父母或其他監護人的指導下閲讀本政策並決定是否使用本應用；若您是未成年人的監護人，請在未成年人使用本應用前向其說明本政策內容。我們不會主動收集未成年人的個人資訊，如發現相關情況，我們將及時刪除。", "本アプリは主に大学生などのユーザーを対象としています。14 歳未満の未成年の方は、必ず保護者または他の後見人の指導のもとで本ポリシーを読み、本アプリの利用可否を判断してください。未成年の保護者の方は、未成年の方が本アプリを使用する前に、本ポリシーの内容を説明してください。私たちは未成年の個人情報を積極的に収集することはありません。該当情報を発見した場合は、速やかに削除します。")
            ),
        )
    ),
    PolicySection(
        title = L("十、本政策的更新", "10. Updates to This Policy", "十、本政策的更新", "十、本政策的更新", "10. 本ポリシーの更新"),
        blocks = listOf(
            PolicyBlock.Para(
                L("我们可能会根据法律法规变化或业务调整适时更新本政策。更新后，我们会在本页面发布最新版本并更新「更新日期」。发生重大变更（收集范围、权限、第三方服务等实质变化）时，我们会在您下次启动时重新展示隐私政策同意页面，需您明确同意后方可继续使用；若您不同意，请停止使用并卸载本应用。", "We may update this policy from time to time in response to changes in laws and regulations or adjustments to our operations. After each update, we will publish the latest version on this page and refresh the “Last updated” date. In the event of material changes (substantive changes to what we collect, the permissions we request, or the third-party services we use), we will present the privacy consent screen again the next time you launch the App, and you must give explicit consent before continuing to use it; if you do not agree, please stop using and uninstall the App.", "我們可能會根據法律法規變化或業務調整適時更新本政策。更新後，我們會在本頁面釋出最新版本並更新「更新日期」。發生重大變更（收集範圍、權限、第三方服務等實質變化）時，我們會在您下次啟動時重新展示隱私政策同意頁面，需您明確同意後方可繼續使用；若您不同意，請停止使用並解除安裝本應用。", "我們可能會根據法律法規變化或業務調整適時更新本政策。更新後，我們會在本頁面發佈最新版本並更新「更新日期」。發生重大變更（收集範圍、權限、第三方服務等實質變化）時，我們會在您下次啟動時重新展示隱私政策同意頁面，需您明確同意後方可繼續使用；若您不同意，請停止使用並卸載本應用。", "法令や運用方針の変更などに伴い、本ポリシーを随時更新する場合があります。更新後は最新版を本ページに掲載し、「更新日」を改定します。重大な変更（収集範囲、権限、第三者サービスなどの実質的な変更）があった場合、次回起動時にプライバシー政策への同意画面を再表示し、明示的な同意をいただいたうえでご利用継続となります。同意いただけない場合は、ご利用を中止しアプリをアンインストールしてください。")
            ),
            PolicyBlock.Sub(L("本次更新（2026 年 11 月 15 日）", "Changes in this update (November 15, 2026)", "本次更新（2026 年 11 月 15 日）", "本次更新（2026 年 11 月 15 日）", "今回の更新（2026 年 11 月 15 日）")),
            PolicyBlock.Bullets(
                listOf(
                    L("更新天气服务商清单：小米天气、中国天气网、Open-Meteo（含空气质量），并移除已下线的旧数据源；", "Updated the weather provider list: Mi Weather, China Weather Network, and Open-Meteo (including air quality), and removed the retired data sources;", "更新天氣服務商清單：小米天氣、中國天氣網、Open-Meteo（含空氣品質），並移除已下線的舊資料來源；", "更新天氣服務商清單：小米天氣、中國天氣網、Open-Meteo（含空氣質素），並移除已下線的舊資料來源；", "天気情報プロバイダーの一覧を更新しました：小米天気、中国天気網、Open-Meteo（大気質を含む）。また、提供を終了した旧データソースを削除しました；"),
                    L("补充节假日与调休数据接口（api.apihubs.cn）的说明；", "Added a description of the holiday and adjusted-working-day data API (api.apihubs.cn);", "補充例假日與調休資料介面（api.apihubs.cn）的說明；", "補充節假日與調休資料介面（api.apihubs.cn）的說明；", "祝日および振替休日のデータ API（api.apihubs.cn）の説明を追加しました。"),
                    L("权限清单补充蓝牙（课表导出到手表/手环）与日历读写（同步到系统日历）两项；", "Added two entries to the permission list: Bluetooth (exporting the timetable to a watch or band) and calendar read/write (syncing to the system calendar);", "權限清單補充藍牙（課程表匯出到手錶/手環）與日曆讀寫（同步到系統日曆）兩項；", "權限清單補充藍牙（課程表導出到手錶/手環）與日曆讀寫（同步到系統日曆）兩項；", "権限一覧に Bluetooth（時間割の時計/ウェアラブルへのエクスポート）とカレンダーの読み書き（システムカレンダーへの同期）の2項目を追加しました；"),
                    L("因上述变更属实质性变更，隐私政策版本号递增，所有用户需重新阅读并同意后方可继续使用。", "Because these changes are material, the policy version has been incremented, and all users must review and agree again before continuing to use the App.", "由於上述變更屬實質性變更，隱私權政策版本號遞增，所有使用者需重新閱讀並同意後方可繼續使用。", "由於上述變更屬實質性變更，私隱政策版本號遞增，所有用戶需重新閱讀並同意後方可繼續使用。", "上記の変更は実質的な変更に該当するため、プライバシーポリシーのバージョンを上げました。すべてのユーザーは再読のうえ同意しないと、引き続き利用できません。"),
                )
            ),
        )
    ),
    PolicySection(
        title = L("十一、联系我们", "11. Contact Us", "十一、聯絡我們", "十一、聯繫我們", "11. お問い合わせ"),
        blocks = listOf(
            PolicyBlock.Para(
                L("如您对本政策有任何疑问、意见、建议或投诉，可通过以下方式与我们联系，我们将在收到后尽快处理：", "If you have any questions, comments, suggestions, or complaints about this policy, please contact us through the channels below, and we will handle your message as soon as possible after receiving it:", "如您對本政策有任何疑問、意見、建議或投訴，可通過以下方式與我們聯絡，我們將在收到後儘快處理：", "如您對本政策有任何疑問、意見、建議或投訴，可通過以下方式與我們聯繫，我們將在收到後儘快處理：", "本ポリシーについてご質問、ご意見、ご提案、ご苦情がある場合は、以下の方法でお問い合わせください。受け取り次第、できるだけ早く対応いたします。")
            ),
            PolicyBlock.Bullets(
                listOf(
                    L("联系邮箱：439089703@qq.com", "Contact email: 439089703@qq.com", "聯絡郵箱：439089703@qq.com", "聯繫郵箱：439089703@qq.com", "連絡先メール：439089703@qq.com"),
                    L("官方网站：nexioschedule.icu", "Official website: nexioschedule.icu", "官方網站：nexioschedule.icu", "官方網站：nexioschedule.icu", "公式サイト：nexioschedule.icu"),
                    L("开源仓库：github.com/HaoZai000/NexioSchedule", "Open-source repository: github.com/HaoZai000/NexioSchedule", "開源倉庫：github.com/HaoZai000/NexioSchedule", "開源倉庫：github.com/HaoZai000/NexioSchedule", "オープンソースリポジトリ：github.com/HaoZai000/NexioSchedule"),
                )
            ),
        )
    ),
)

@Composable
fun PrivacyPolicyScreen(
    scrollBehavior: SharedScrollBehavior? = null,
) {

    val listState = rememberLazyListState()
    val isTablet = screenWidthDp() >= 600
    // 平板按屏宽在 20~128dp 间线性放大：600dp 屏=20dp，1200dp 及以上封顶 128dp
    val tabletHorizontalPadding = if (isTablet) {
        val widthDp = screenWidthDp()
        ((widthDp - 600).coerceIn(0, 600) / 600f * 108 + 20).dp
    } else 16.dp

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
                item {
                    Column(modifier = Modifier.fillMaxWidth().padding(start = 14.dp, bottom = 8.dp)) {
                        Text(
                            text = L("Nexio 课程表 隐私政策", "Nexio Schedule Privacy Policy", "Nexio 課程表 隱私政策", "Nexio 課程表 隱私政策", "Nexio 時間割 プライバシーポリシー")(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NexioTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = L("生效日期：2026 年 10 月 2 日\n更新日期：2026 年 11 月 16 日", "Effective date: October 2, 2026\nLast updated: November 16, 2026", "生效日期：2026 年 10 月 2 日\n更新日期：2026 年 11 月 16 日", "生效日期：2026 年 10 月 2 日\n更新日期：2026 年 11 月 16 日", "施行日：2026 年 10 月 2 日\n更新日：2026 年 11 月 16 日")(),
                            fontSize = 13.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantActions
                        )
                    }
                }

                itemsIndexed(POLICY_SECTIONS, key = { index, _ -> "policy_section_$index" }) { _, section ->
                    PolicySectionCard(section)
                }

                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = L("本政策自 2026 年 10 月 2 日起生效，最近更新于 2026 年 11 月 15 日 · Nexio 课程表", "This policy is effective as of October 2, 2026 and was last updated on November 15, 2026 · Nexio Schedule", "本政策自 2026 年 10 月 2 日起生效，最近更新於 2026 年 11 月 15 日 · Nexio 課程表", "本政策自 2026 年 10 月 2 日起生效，最近更新於 2026 年 11 月 15 日 · Nexio 課程表", "本ポリシーは2026年10月2日から施行され、最終更新日は2026年11月15日です · Nexio 時間割")(),
                            fontSize = 12.sp,
                            color = NexioTheme.colorScheme.onSurfaceVariantActions,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PolicySectionCard(section: PolicySection) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp)) {
            Text(
                text = section.title(),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = NexioTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(17.dp))
            section.blocks.forEach { block ->
                PolicyBlockView(block)
            }
        }
    }
}

@Composable
internal fun PolicyBlockView(block: PolicyBlock) {
    when (block) {
        is PolicyBlock.Para -> {
            Text(
                text = block.text(),
                fontSize = 14.sp,
                lineHeight = 23.sp,
                color = NexioTheme.colorScheme.onSurfaceVariantActions
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        is PolicyBlock.Sub -> {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = block.text(),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = NexioTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        is PolicyBlock.Bullets -> {
            block.items.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .width(5.dp)
                            .height(5.dp)
                            .background(
                                NexioTheme.colorScheme.primary,
                                ContinuousRoundedRectangle(2.5f.dp)
                            )
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = item(),
                        fontSize = 14.sp,
                        lineHeight = 23.sp,
                        color = NexioTheme.colorScheme.onSurfaceVariantActions
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        is PolicyBlock.Note -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        NexioTheme.colorScheme.primary.copy(alpha = 0.08f),
                        com.haooz.softglass.shape.ContinuousRoundedRectangle(12.dp)
                    )
                    .padding(16.dp)
            ) {
                Text(
                    text = block.text(),
                    fontSize = 13.sp,
                    lineHeight = 22.sp,
                    color = NexioTheme.colorScheme.onSurfaceVariantActions
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        is PolicyBlock.Table -> {
            PolicyTable(block.rows)
        }

        is PolicyBlock.Code -> {
            Text(
                text = block.text,
                fontSize = 12.sp,
                lineHeight = 20.sp,
                fontFamily = FontFamily.Monospace,
                color = NexioTheme.colorScheme.onSurfaceVariantActions,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        NexioTheme.colorScheme.primary.copy(alpha = 0.08f),
                        com.haooz.softglass.shape.ContinuousRoundedRectangle(12.dp)
                    )
                    .padding(14.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        is PolicyBlock.Raw -> {
            Text(
                text = block.text,
                fontSize = 14.sp,
                lineHeight = 23.sp,
                color = NexioTheme.colorScheme.onSurfaceVariantActions
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PolicyTable(rows: List<List<L10n>>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        rows.forEachIndexed { index, row ->
            if (index > 0) {
                Spacer(modifier = Modifier.height(16.dp))
            } else {
                Spacer(modifier = Modifier.height(4.dp))
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                // 第一列：权限 / 服务名
                Text(
                    text = row.getOrNull(0)?.invoke() ?: "",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = NexioTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                // 第二列：用途说明
                Text(
                    text = row.getOrNull(1)?.invoke() ?: "",
                    fontSize = 13.sp,
                    lineHeight = 21.sp,
                    color = NexioTheme.colorScheme.onSurfaceVariantActions
                )
                // 第三列：必需 / 可选（权限表）
                val third = row.getOrNull(2)
                if (third === TAG_REQUIRED || third === TAG_OPTIONAL) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = third.invoke(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (third === TAG_REQUIRED) NexioTheme.colorScheme.primary
                        else NexioTheme.colorScheme.onSurfaceVariantActions
                    )
                }
            }
            if (index < rows.lastIndex) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}