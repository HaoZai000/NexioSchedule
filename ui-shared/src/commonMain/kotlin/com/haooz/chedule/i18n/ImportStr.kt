package com.haooz.chedule.i18n

/**
 * 导入相关页面文案：AI 文本导入、教务导入（学校 / 适配器选择、网页导入）与第三方导入落库。
 *
 * 节次配置行前缀（"上午节数" 等与 AI 输出格式约定的协议词）、JSON / prefs 键、
 * 学校名与适配器脚本名属于数据键，保留在调用方，不进本命名空间。
 */
object ImportStr {

    // ── AI 文本导入：页面结构 ──
    val scheduleData = L("课表数据", "Schedule data", "課表資料", "課表數據", "時間割データ")
    val pasteAiDataHint = L("请粘贴AI返回的课表数据", "Paste the AI-returned schedule data", "請貼上AI返回的課表資料", "請貼上AI返回的課表數據", "AI が返した時間割データを貼り付けてください")
    val parsePreview = L("解析预览", "Parse preview", "解析預覽", "解析預覽", "解析プレビュー")
    val identifiedCoursesN = L("已识别 %d 门课程", "Identified %d courses", "已識別 %d 門課程", "已識別 %d 門課程", "%d 科目を認識しました")
    val sectionConfigIdentified =
        L("已识别节次配置：上午%d节 · 下午%d节 · 晚上%d节", "Period config identified: %d morning · %d afternoon · %d evening periods", "已識別節次配置：上午%d節 · 下午%d節 · 晚上%d節", "已識別節次配置：上午%d節 · 下午%d節 · 晚上%d節", "時限設定を認識しました：午前 %d 時限 · 午後 %d 時限 · 夜 %d 時限")
    val withTimesSuffix = L("（含上课时间，导入时自动应用）", " (with class times, applied automatically on import)", "（含上課時間，匯入時自動應用）", "（含上課時間，導入時自動應用）", "（授業時刻を含み、インポート時に自動適用されます）")
    val autoApplySuffix = L("（导入时自动应用）", " (applied automatically on import)", "（匯入時自動應用）", "（導入時自動應用）", "（インポート時に自動適用）")
    val warningsCountN = L("提示 %d 条", "%d tips", "提示 %d 條", "提示 %d 條", "ヒント %d 件")
    val warningDetails = L("提示详情", "Tip Details", "提示詳情", "提示詳情", "ヒントの詳細")
    val usageGuide = L("使用说明", "Instructions", "使用說明", "使用說明", "使い方")
    val copyPrompt = L("复制提示词", "Copy prompt", "複製提示詞", "複製提示詞", "プロンプトをコピー")
    val promptCopied = L("提示词已复制到剪切板", "Prompt copied to clipboard", "提示詞已複製到剪貼簿", "提示詞已複製到剪貼板", "プロンプトをクリップボードにコピーしました")
    val promptUsageHint = L("请将以下提示词发送给 AI ，再将 AI 返回的文本粘贴到上方输入框。", "Send the prompt below to the AI, then paste its response into the input box above.", "請將以下提示詞傳送給 AI ，再將 AI 返回的文本貼上到上方輸入框。", "請將以下提示詞發送給 AI ，再將 AI 返回的文本貼上到上方輸入框。", "以下のプロンプトを AI に送信し、AI が返したテキストを上の入力欄に貼り付けてください。")

    // ── AI 文本导入：提示词（英文版约定同一格式，键名换英文，解析侧同步识别） ──
    val aiPrompt = L("请根据课表信息按以下格式返回，包含节次配置和课程列表两部分：\n\n第一部分 - 节次配置（放在课程列表之前，时间行可选，无时间则不输出）：\n上午节数=N\n下午节数=N\n晚上节数=N\n上午时间=1:08:00-08:45,2:08:55-09:40\n下午时间=1:14:00-14:45,2:14:55-15:40\n晚上时间=1:19:00-19:45,2:19:55-20:40\n\n第二部分 - 课程列表（每行一门课程，用\"|\"分隔）：\n课程名称|教室|教师|星期几|开始节次|结束节次|周次\n\n字段说明：\n- 星期几：1=周一 ... 7=周日\n- 周次：英文逗号分隔，连续周次展开，例：1-6周和10-12周写为 1,2,3,4,5,6,10,11,12\n- 教室和教师无法识别则留空\n\n重要：同名但教师或教室不同的课程必须分行输出，只有名称、教室、教师、星期、节次完全相同时才可合并周次。\n\n示例：\n上午节数=4\n下午节数=4\n晚上节数=2\n上午时间=1:08:00-08:45,2:08:55-09:40,3:10:00-10:45,4:10:55-11:40\n下午时间=1:14:00-14:45,2:14:55-15:40,3:16:00-16:45,4:16:55-17:40\n晚上时间=1:19:00-19:45,2:19:55-20:40\n高等数学|A101|张三|1|1|2|1,2,3,4,5,6,7,8,9,10\n高等数学|B202|李四|3|3|4|1,2,3,4,5,6,7,8,9,10\n大学英語|||3|3|4|1,2,3,4,5,6,7,8\n\n请严格按此格式返回，不要添加其他说明文字。", "Based on the schedule information below, reply in the following format, which has two parts: section configuration and the course list.\n\nPart 1 - Section configuration (before the course list; time lines are optional, omit them if unknown):\nMorning sections=N\nAfternoon sections=N\nEvening sections=N\nMorning times=1:08:00-08:45,2:08:55-09:40\nAfternoon times=1:14:00-14:45,2:14:55-15:40\nEvening times=1:19:00-19:45,2:19:55-20:40\n\nPart 2 - Course list (one course per line, fields separated by \"|\"):\nCourse name|Classroom|Teacher|Weekday|Start period|End period|Weeks\n\nField notes:\n- Weekday: 1=Monday ... 7=Sunday\n- Weeks: comma-separated, expand consecutive ranges, e.g. weeks 1-6 and 10-12 are written as 1,2,3,4,5,6,10,11,12\n- Leave classroom and teacher empty if unrecognized\n\nImportant: courses with the same name but a different teacher or classroom must be output on separate lines; weeks may be merged only when name, classroom, teacher, weekday and periods are all identical.\n\nExample:\nMorning sections=4\nAfternoon sections=4\nEvening sections=2\nMorning times=1:08:00-08:45,2:08:55-09:40,3:10:00-10:45,4:10:55-11:40\nAfternoon times=1:14:00-14:45,2:14:55-15:40,3:16:00-16:45,4:16:55-17:40\nEvening times=1:19:00-19:45,2:19:55-20:40\nAdvanced Mathematics|A101|John|1|1|2|1,2,3,4,5,6,7,8,9,10\nAdvanced Mathematics|B202|Jane|3|3|4|1,2,3,4,5,6,7,8,9,10\nCollege English|||3|3|4|1,2,3,4,5,6,7,8\n\nReply strictly in this format and do not add any other text.", "請根據課表資訊按以下格式返回，包含節次配置和課程列表兩部分：\n\n第一部分 - 節次配置（放在課程列表之前，時間行可選，無時間則不輸出）：\n上午節數=N\n下午節數=N\n晚上節數=N\n上午時間=1:08:00-08:45,2:08:55-09:40\n下午時間=1:14:00-14:45,2:14:55-15:40\n晚上時間=1:19:00-19:45,2:19:55-20:40\n\n第二部分 - 課程列表（每行一門課程，用\"|\"分隔）：\n課程名稱|教室|教師|星期幾|開始節次|結束節次|周次\n\n欄位說明：\n- 星期幾：1=週一 ... 7=週日\n- 周次：英文逗號分隔，連續周次展開，例：1-6周和10-12周寫為 1,2,3,4,5,6,10,11,12\n- 教室和教師無法識別則留空\n\n重要：同名但教師或教室不同的課程必須分行輸出，只有名稱、教室、教師、星期、節次完全相同時才可合併周次。\n\n示例：\n上午節數=4\n下午節數=4\n晚上節數=2\n上午時間=1:08:00-08:45,2:08:55-09:40,3:10:00-10:45,4:10:55-11:40\n下午時間=1:14:00-14:45,2:14:55-15:40,3:16:00-16:45,4:16:55-17:40\n晚上時間=1:19:00-19:45,2:19:55-20:40\n高等數學|A101|張三|1|1|2|1,2,3,4,5,6,7,8,9,10\n高等數學|B202|李四|3|3|4|1,2,3,4,5,6,7,8,9,10\n大學英語|||3|3|4|1,2,3,4,5,6,7,8\n\n請嚴格按此格式返回，不要新增其他說明文字。", "請根據課表資訊按以下格式返回，包含節次配置和課程列表兩部分：\n\n第一部分 - 節次配置（放在課程列表之前，時間行可選，無時間則不輸出）：\n上午節數=N\n下午節數=N\n晚上節數=N\n上午時間=1:08:00-08:45,2:08:55-09:40\n下午時間=1:14:00-14:45,2:14:55-15:40\n晚上時間=1:19:00-19:45,2:19:55-20:40\n\n第二部分 - 課程列表（每行一門課程，用\"|\"分隔）：\n課程名稱|教室|教師|星期幾|開始節次|結束節次|周次\n\n字段説明：\n- 星期幾：1=週一 ... 7=週日\n- 周次：英文逗號分隔，連續周次展開，例：1-6周和10-12周寫為 1,2,3,4,5,6,10,11,12\n- 教室和教師無法識別則留空\n\n重要：同名但教師或教室不同的課程必須分行輸出，只有名稱、教室、教師、星期、節次完全相同時才可合併周次。\n\n示例：\n上午節數=4\n下午節數=4\n晚上節數=2\n上午時間=1:08:00-08:45,2:08:55-09:40,3:10:00-10:45,4:10:55-11:40\n下午時間=1:14:00-14:45,2:14:55-15:40,3:16:00-16:45,4:16:55-17:40\n晚上時間=1:19:00-19:45,2:19:55-20:40\n高等數學|A101|張三|1|1|2|1,2,3,4,5,6,7,8,9,10\n高等數學|B202|李四|3|3|4|1,2,3,4,5,6,7,8,9,10\n大學英語|||3|3|4|1,2,3,4,5,6,7,8\n\n請嚴格按此格式返回，不要添加其他説明文字。", "以下の時間割情報に基づき、次の形式で回答してください。節次設定と授業リストの2部構成です。\n\n第1部 - 節次設定（授業リストの前に記載。時刻行は任意で、不明な場合は出力しない）：\n午前の時限数=N\n午後の時限数=N\n夜の時限数=N\n午前時刻=1:08:00-08:45,2:08:55-09:40\n午後時刻=1:14:00-14:45,2:14:55-15:40\n夜時刻=1:19:00-19:45,2:19:55-20:40\n\n第2部 - 授業リスト（1行に1科目、項目は\"|\"で区切る）：\n授業名|教室|担当教員|曜日|開始時限|終了時限|週次\n\n項目の説明：\n- 曜日：1=月曜 ... 7=日曜\n- 週次：カンマ区切り。連続する週は展開して記載。例：1〜6週と10〜12週は 1,2,3,4,5,6,10,11,12 と書く\n- 教室と担当教員が判別できない場合は空欄にする\n\n重要：同名でも担当教員または教室が異なる授業は別の行に出力してください。名称・教室・担当教員・曜日・時限がすべて同じ場合にのみ週次を統合できます。\n\n例：\n午前の時限数=4\n午後の時限数=4\n夜の時限数=2\n午前時刻=1:08:00-08:45,2:08:55-09:40,3:10:00-10:45,4:10:55-11:40\n午後時刻=1:14:00-14:45,2:14:55-15:40,3:16:00-16:45,4:16:55-17:40\n夜時刻=1:19:00-19:45,2:19:55-20:40\n高等数学|A101|張先生|1|1|2|1,2,3,4,5,6,7,8,9,10\n高等数学|B202|李先生|3|3|4|1,2,3,4,5,6,7,8,9,10\n大学英語|||3|3|4|1,2,3,4,5,6,7,8\n\n必ずこの形式で回答し、それ以外の説明は追加しないでください。")

    // ── AI 文本导入：确认导入弹窗 ──
    val appendDialogTitle = L("增量添加到当前课表？", "Append to the current schedule?", "增量新增到當前課表？", "增量添加到當前課表？", "現在の時間割に差分追加しますか？")
    val overwriteDialogTitle = L("导入并覆盖当前课表？", "Import and overwrite the current schedule?", "匯入並覆蓋當前課表？", "導入並覆蓋當前課表？", "インポートして現在の時間割を上書きしますか？")
    val appendSummaryCombined = L("当前课表 %d 门 + 新增 %d 门 → 共 %d 门", "Current %d + new %d → %d in total", "當前課表 %d 門 + 新增 %d 門 → 共 %d 門", "當前課表 %d 門 + 新增 %d 門 → 共 %d 門", "現在 %d 科目 + 追加 %d 科目 → 計 %d 科目")
    val appendKeepExisting = L("\n保留现有课程，不覆盖", "\nExisting courses are kept, nothing is overwritten", "\n保留現有課程，不覆蓋", "\n保留現有課程，不覆蓋", "\n既存の授業は保持し、上書きしません")
    val totalCoursesN = L("共 %d 门课程", "%d courses in total", "共 %d 門課程", "共 %d 門課程", "計 %d 科目")
    val replaceSummary = L("当前课表 %d 门 → 新课表 %d 门", "Current %d courses → new %d courses", "當前課表 %d 門 → 新課表 %d 門", "當前課表 %d 門 → 新課表 %d 門", "現在の時間割 %d 科目 → 新しい時間割 %d 科目")
    val applySectionConfigInfo =
        L("\n将同时应用节次配置：\n上午%d节 · 下午%d节 · 晚上%d节", "\nPeriod config will also be applied:\n%d morning · %d afternoon · %d evening periods", "\n將同時應用節次配置：\n上午%d節 · 下午%d節 · 晚上%d節", "\n將同時應用節次配置：\n上午%d節 · 下午%d節 · 晚上%d節", "\n時限設定も同時に適用されます：\n午前%d時限 · 午後%d時限 · 夜%d時限")
    val appendModeLabel = L("增量添加", "Append", "增量新增", "增量添加", "追加")
    val appendModeOnDesc = L("保留现有课程，追加到当前课表", "Keep existing courses and append to the current schedule", "保留現有課程，追加到當前課表", "保留現有課程，追加到當前課表", "既存の授業は保持し、現在の時間割に追加します")
    val appendModeOffDesc = L("关闭则清空现有课表后导入", "When off, the current schedule is cleared before importing", "關閉則清空現有課表後匯入", "關閉則清空現有課表後導入", "オフにすると、既存の時間割を消去してからインポートします")
    val confirmAppend = L("确认添加", "Append", "確認新增", "確認添加", "追加する")
    val confirmImport = L("确认导入", "Import", "確認匯入", "確認導入", "インポートを確定")
    val confirmImportCard = L("确定导入", "Import", "確定匯入", "確定導入", "インポート")
    val addedCoursesN = L("成功添加 %d 门课程", "Added %d courses", "成功新增 %d 門課程", "成功添加 %d 門課程", "%d 科目を追加しました")
    val importedCoursesN = L("成功导入 %d 门课程", "Imported %d courses", "成功匯入 %d 門課程", "成功導入 %d 門課程", "%d 科目をインポートしました")

    // ── AI 文本导入：课程预览行 ──
    val sectionRangeSuffix = L("｜第%d-%d节", " | Periods %d–%d", "｜第%d-%d節", "｜第%d-%d節", "｜第%d〜%d時限")
    val classroomSuffix = L("｜%s", " | %s", "｜%s", "｜%s", "｜%s")

    // ── AI 文本导入：解析（非 Composable，调用时刻取值） ──
    val unnamedCourse = L("未命名课程", "Unnamed course", "未命名課程", "未命名課程", "名称未設定の授業")
    val lineInsufficientFields = L("第%d行：字段数量不足，已跳过", "Line %d: not enough fields, skipped", "第%d行：欄位數量不足，已跳過", "第%d行：字段數量不足，已跳過", "%d 行目：フィールド数が不足しているため、スキップしました")
    val lineInvalidDay = L("第%d行「%s」：星期几无效，已跳过", "Line %d \"%s\": invalid weekday, skipped", "第%d行「%s」：星期幾無效，已跳過", "第%d行「%s」：星期幾無效，已跳過", "%d 行目「%s」：曜日が無効なためスキップしました")
    val lineInvalidStartSection =
        L("第%d行「%s」：开始节次无效（应为 1-%d），已跳过", "Line %d \"%s\": invalid start section (expected 1-%d), skipped", "第%d行「%s」：開始節次無效（應為 1-%d），已跳過", "第%d行「%s」：開始節次無效（應為 1-%d），已跳過", "%d 行目「%s」：開始時限が無効（1〜%d であるべき）、スキップしました")
    val lineInvalidEndSection =
        L("第%d行「%s」：结束节次无效（应为 %d-%d），已跳过", "Line %d \"%s\": invalid end section (expected %d-%d), skipped", "第%d行「%s」：結束節次無效（應為 %d-%d），已跳過", "第%d行「%s」：結束節次無效（應為 %d-%d），已跳過", "%d 行目「%s」：終了時限が無効（%d〜%d であるべき）のためスキップしました")
    val lineInvalidWeeks = L("第%d行「%s」：周次无效，已跳过", "Line %d \"%s\": invalid weeks, skipped", "第%d行「%s」：週次無效，已跳過", "第%d行「%s」：週次無效，已跳過", "%d 行目「%s」：週が無効なためスキップしました")
    val lineParseError = L("第%d行：格式解析异常，已跳过", "Line %d: failed to parse, skipped", "第%d行：格式解析異常，已跳過", "第%d行：格式解析異常，已跳過", "%d 行目：形式の解析に失敗したためスキップしました")

    // ── 教务导入：选择页 ──
    val tabSchoolImport = L("学校导入", "School import", "學校匯入", "學校導入", "学校インポート")
    val generalTools = L("通用工具", "General tools", "通用工具", "通用工具", "一般ツール")
    val selectSchool = L("选择学校", "Choose school", "選擇學校", "選擇學校", "学校を選択")
    val searchSchool = L("搜索学校", "Search schools", "搜尋學校", "搜尋學校", "学校を検索")

    // ── 教务导入：脚本更新 ──
    val alreadyLatest = L("已是最新版本", "Already up to date", "已是最新版本", "已是最新版本", "最新バージョンです")
    val updateComplete = L("更新完成", "Update complete", "更新完成", "更新完成", "更新が完了しました")
    val updateFailedNoNetwork = L("更新失败，请检查网络连接", "Update failed, check your network connection", "更新失敗，請檢查網路連線", "更新失敗，請檢查網絡連接", "更新に失敗しました。ネットワーク接続を確認してください")
    val updateFailed = L("更新失败", "Update failed", "更新失敗", "更新失敗", "更新に失敗しました")

    // ── 教务导入：后台日志 ──
    val logApplyPresetFailed = L("应用预设时间段失败：%s", "Failed to apply preset time slots: %s", "應用預設時間段失敗：%s", "應用預設時間段失敗：%s", "プリセット時間帯の適用に失敗：%s")
    val logApplyStartDate = L("应用开学日：raw=%s -> %s target=%s", "Applied semester start date: raw=%s -> %s target=%s", "應用開學日：raw=%s -> %s target=%s", "應用開學日：raw=%s -> %s target=%s", "学期開始日を適用：raw=%s -> %s target=%s")
    val logStartDateIgnored = L("开学日无法解析，已忽略：%s", "Semester start date unparseable, ignored: %s", "開學日無法解析，已忽略：%s", "開學日無法解析，已忽略：%s", "学期開始日を解析できなかったため、無視しました：%s")
    val logApplyDurations = L("应用默认节次时长：class=%d break=%d target=%s", "Applied default period durations: class=%d break=%d target=%s", "應用預設節次時長：class=%d break=%d target=%s", "應用預設節次時長：class=%d break=%d target=%s", "デフォルトの時限時間を適用：class=%d break=%d target=%s")
    val logNormalizeWeekdays =
        L("按周起始日归一化星期：firstDayOfWeek=%d target=%s", "Normalized weekdays by first day of week: firstDayOfWeek=%d target=%s", "按週起始日歸一化星期：firstDayOfWeek=%d target=%s", "按週起始日歸一化星期：firstDayOfWeek=%d target=%s", "週の開始日で曜日を正規化：firstDayOfWeek=%d target=%s")
    val logApplyConfigSuccess =
        L("应用课表配置成功：开学时间=%s, 总周数=%d, target=%s", "Applied schedule config: startDate=%s, totalWeeks=%d, target=%s", "應用課表配置成功：開學時間=%s, 總週數=%d, target=%s", "應用課表配置成功：開學時間=%s, 總週數=%d, target=%s", "時間割設定を適用しました：開始日=%s、総週数=%d、target=%s")
    val logApplyComboSuccess = L("应用组合作息成功：%d 个方案 target=%s", "Applied combo routines: %d plan(s), target=%s", "應用組合作息成功：%d 個方案 target=%s", "應用組合作息成功：%d 個方案 target=%s", "組み合わせ時間設定を適用：%d 件、target=%s")
    val logApplyComboFailed = L("应用组合作息失败：%s", "Failed to apply combo routines: %s", "應用組合作息失敗：%s", "應用組合作息失敗：%s", "組み合わせ時間設定の適用に失敗しました：%s")
    val logUpdateFailed = L("更新失败：%s", "Update failed: %s", "更新失敗：%s", "更新失敗：%s", "更新に失敗しました：%s")
    val logManualUpdateFailed = L("手动更新失败：%s", "Manual update failed: %s", "手動更新失敗：%s", "手動更新失敗：%s", "手動更新に失敗しました：%s")
    val defaultRoutineName = L("作息方案", "Routine", "作息方案", "作息方案", "時間設定")

    // ── 网页导入 ──
    val refresh = L("刷新", "Refresh", "重新整理", "刷新", "更新")
    val coursesSavedN = L("课程已保存，共 %d 门课程", "Courses saved, %d in total", "課程已儲存，共 %d 門課程", "課程已保存，共 %d 門課程", "授業を保存しました。計 %d 科目")

    // ── 适配器选择 ──
    val noAdapters = L("该学校暂无适配器", "No adapters available for this school yet", "該學校暫無適配器", "該學校暫無適配器", "この学校にはまだアダプターがありません")
    val categoryUndergraduate = L("本科", "Undergraduate", "本科", "本科", "学部生")
    val categoryPostgraduate = L("研究生", "Postgraduate", "研究生", "研究生", "大学院生")
    val enterUrl = L("输入网址", "Enter URL", "輸入網址", "輸入網址", "URL を入力")
    val enterUrlHint = L("请输入要访问的教务系统网址", "Enter the academic system URL to visit", "請輸入要訪問的教務系統網址", "請輸入要訪問的教務系統網址", "アクセスする学務システムの URL を入力してください")
    val urlLabel = L("网址", "URL", "網址", "網址", "URL")
    val noDescription = L("暂无详细描述", "No description yet", "暫無詳細描述", "暫無詳細描述", "詳しい説明はまだありません")
    val maintainerN = L("维护者：%s", "Maintainer: %s", "維護者：%s", "維護者：%s", "メンテナー：%s")

    // ── 学校选择 ──
    val noSchoolData = L("暂无学校数据", "No school data available", "暫無學校資料", "暫無學校數據", "学校データがまだありません")
    val noSchoolMatch = L("未找到匹配的学校", "No matching schools found", "未找到匹配的學校", "未找到匹配的學校", "一致する学校が見つかりませんでした")
    val noTools = L("暂无可用工具", "No tools available", "暫無可用工具", "暫無可用工具", "利用できるツールはありません")
    val noToolMatch = L("未找到匹配的工具", "No matching tools found", "找不到符合的工具", "未找到相符的工具", "一致するツールが見つかりませんでした")
    val noImportDataHint = L("刷新列表后再试", "Refresh the list and try again", "重新整理清單後再試", "刷新列表後再試", "一覧を更新して再度お試しください")
    val checkingUpdates = L("正在检查更新", "Checking for updates", "正在檢查更新", "正在檢查更新", "更新を確認中")

    // ── 导入落库（第三方分享 / WakeUp 等） ──
    val scheduleExists = L("课表「%s」已存在", "Schedule \"%s\" already exists", "課表「%s」已存在", "課表「%s」已存在", "時間割「%s」は既に存在します")
    val reorgNeedsStartDate =
        L("包含教学周重组的分享课表必须有有效开学日期", "A shared schedule with teaching-week reorganizations must have a valid semester start date", "包含教學週重組的分享課表必須有有效開學日期", "包含教學週重組的分享課表必須有有效開學日期", "授業週の再編成を含む共有時間割には、有効な学期開始日が必要です")
    val coursesIncomplete = L("分享课表中的课程数据无法完整导入", "Not all courses in the shared schedule could be imported", "分享課表中的課程資料無法完整匯入", "分享課表中的課程數據無法完整導入", "共有された時間割の授業データをすべてインポートできませんでした")
    val reorgWeeksConflict = L("教学周重组规则与课表总周数冲突", "Teaching-week reorganization rules conflict with the schedule's total weeks", "教學週重組規則與課表總週數衝突", "教學週重組規則與課表總週數衝突", "授業週の再編成ルールが時間割の総週数と競合しています")
    val importSuccess = L("成功导入课表「%s」\n共 %d 门课程", "Imported schedule \"%s\"\n%d courses in total", "成功匯入課表「%s」\n共 %d 門課程", "成功導入課表「%s」\n共 %d 門課程", "時間割「%s」をインポートしました\n計 %d 科目")
    val importSuccessCompact = L("成功导入课表「%s」\n共%d门课程", "Imported schedule \"%s\"\n%d courses in total", "成功匯入課表「%s」\n共%d門課程", "成功導入課表「%s」\n共%d門課程", "時間割「%s」をインポートしました\n計 %d 科目")
    /** 用户确认覆盖同名课表后的成功提示：必须点明「覆盖」，否则与新建的提示分不清谁被改了 */
    val importOverwritten = L("已覆盖课表「%s」\n共 %d 门课程", "Overwrote schedule \"%s\"\n%d courses in total", "已覆蓋課表「%s」\n共 %d 門課程", "已覆蓋課表「%s」\n共 %d 門課程", "時間割「%s」を上書きしました\n計 %d 科目")
    val importOverwrittenCompact = L("已覆盖课表「%s」\n共%d门课程", "Overwrote schedule \"%s\"\n%d courses in total", "已覆蓋課表「%s」\n共%d門課程", "已覆蓋課表「%s」\n共%d門課程", "時間割「%s」を上書きしました\n計 %d 科目")
    val importFailedReason = L("导入失败：%s", "Import failed: %s", "匯入失敗：%s", "導入失敗：%s", "インポートに失敗：%s")
    val noCoursesParsed = L("未解析到课程数据", "No course data parsed", "未解析到課程資料", "未解析到課程數據", "授業データを解析できませんでした")
    val icsNoEvents = L(
        "未找到课程事件",
        "No course events found",
        "未找到課程事件",
        "未找到課程事件",
        "授業イベントが見つかりません",
    )

    // ── 教务导入桥（注入 WebView 的桥接消息；方法名 / JSON 字段名是协议键，留在调用方） ──
    val bridgeParseCoursesFailed = L("课程数据解析失败：%s", "Failed to parse course data: %s", "課程資料解析失敗：%s", "課程數據解析失敗：%s", "授業データの解析に失敗しました：%s")
    val bridgeCoursesEmpty = L("课程数据为空", "Course data is empty", "課程資料為空", "課程數據為空", "授業データが空です")
    val bridgeInvalidDayWarningN = L("%d 门课程 day 不在 1..7，导入后可能不显示", "%d courses have a day outside 1..7 and may not show after import", "%d 門課程的 day 不在 1..7，匯入後可能不會顯示", "%d 門課程的 day 不在 1..7，導入後可能不會顯示", "%d 件の授業の day が 1..7 の範囲外です。インポート後に表示されない可能性があります")
    val bridgeParseConfigFailed = L("课表配置解析失败：%s", "Failed to parse schedule config: %s", "課表配置解析失敗：%s", "課表配置解析失敗：%s", "時間割設定の解析に失敗しました：%s")
    val bridgeConfigLog = L("课表配置：start=%s weeks=%d firstDay=%d", "Schedule config: start=%s weeks=%d firstDay=%d", "課表配置：start=%s weeks=%d firstDay=%d", "課表配置：start=%s weeks=%d firstDay=%d", "時間割設定：start=%s weeks=%d firstDay=%d")
    val bridgeComboAlreadySaved = L("组合作息已提交，本次导入不再接受基础时间段", "Combo routines already submitted; base time slots are no longer accepted in this import", "組合作息已提交，本次匯入不再接受基礎時段", "組合作息已提交，本次導入不再接受基礎時段", "組み合わせ時間設定はすでに送信済みです。今回のインポートでは基本時間枠を受け付けません")
    val bridgeParseTimeSlotsFailed = L("时间段数据解析失败：%s", "Failed to parse time slot data: %s", "時間段資料解析失敗：%s", "時間段數據解析失敗：%s", "時間帯データの解析に失敗しました：%s")
    val bridgeTimeSlotsEmpty = L("时间段数据为空", "Time slot data is empty", "時間段資料為空", "時間段數據為空", "時間帯のデータが空です")
    val bridgeCallSaveTimeSlotsFirst = L("请先调用 savePresetTimeSlots 提交基础时间段", "Call savePresetTimeSlots first to submit the base time slots", "請先呼叫 savePresetTimeSlots 提交基礎時段", "請先呼叫 savePresetTimeSlots 提交基礎時段", "まず savePresetTimeSlots を呼び出して基本の時間帯を送信してください")
    val bridgeParseComboFailed = L("组合作息解析失败：%s", "Failed to parse combo routines: %s", "組合作息解析失敗：%s", "組合作息解析失敗：%s", "組み合わせ時間設定の解析に失敗しました：%s")
    val bridgeComboNoPublicSchedules = L("组合作息没有 publicSchedules", "Combo routines have no publicSchedules", "組合作息沒有 publicSchedules", "組合作息沒有 publicSchedules", "組み合わせ時間設定に publicSchedules がありません")

    // ── AI 教务导入：模型自己读页面 / 打接口 / 写脚本 ──
    val aiEduImportTitle = L("AI 教务导入", "AI academic import", "AI 教務匯入", "AI 教務導入", "AI 学務インポート")
    val aiEduStart = L("开始分析", "Analyze", "開始分析", "開始分析", "解析開始")
    /** 收起对话去网页里操作后，从底栏回到同一段对话（不是重新开始） */
    val aiEduResumeChat = L("继续对话", "Resume chat", "繼續對話", "繼續對話", "対話を続ける")
    /** 输入地址命中本地适配时，底部弹窗里继续走 AI 的入口 */
    val aiEduContinue = L("继续AI教务导入", "Continue with AI import", "繼續AI教務匯入", "繼續AI教務導入", "AI 学務インポートを続ける")
    val aiEduResumeHint = L("已收起对话，点这里继续", "Chat hidden, tap to resume", "已收起對話，點這裡繼續", "已收起對話，點這裡繼續", "チャットを折りたたみました。ここをタップして再開")
    val aiEduStop = L("停止", "Stop", "停止", "停止", "停止")
    val aiEduFailed = L("这次没成", "Didn't work this time", "這次沒成", "這次沒成", "今回はだめでした")
    val aiEduParseFailed = L("课程数据解析失败", "Failed to parse course data", "課程資料解析失敗", "課程數據解析失敗", "授業データの解析に失敗しました")
    val aiEduReplyHint = L("补充缺失的信息", "Add the missing information", "補充缺失的資訊", "補充缺失的資訊", "不足している情報を補う")
    val aiEduSend = L("发送", "Send", "傳送", "發送", "送信")
    val aiEduNeedUrl = L("先填一个教务系统地址", "Enter your academic system address first", "先填一個教務系統地址", "先填一個教務系統地址", "まず学務システムのアドレスを入力してください")
    val aiEduUrlHint = L(
        "填写学校教务导入地址后打开教务系统，登录教务系统后进入课表页面再点击开始分析\n" +
            "AI自动开始分析页面与接口，撰写脚本",
        "Enter your school's academic system address and open it, sign in, go to the timetable page, " +
            "then tap Analyze.\nAI then reads the page and APIs and writes the adapter script.",
            zhTw = "填寫學校教務匯入地址後開啟教務系統，登入教務系統後進入課表頁面再點擊開始分析\nAI 自動開始分析頁面與 API，撰寫腳本",
            zhHk = "填寫學校教務導入地址後打開教務系統，登入教務系統後進入課表頁面再點擊開始分析\nAI 自動開始分析頁面與 API，撰寫腳本",
            ja = "学校の学務システムのアドレスを入力して開き、ログイン後に時間割ページへ進んでから「解析」をタップしてください。\nAI がページと API を読み取り、アダプタースクリプトを作成します。"
    )
    val aiEduUrlLabel = L("教务系统地址", "Academic system address", "教務系統地址", "教務系統地址", "学務システムのアドレス")
    val aiEduOpen = L("打开", "Open", "開啟", "打開", "開く")
    val aiEduEntrySubtitle = L("AI自动开始分析页面与接口，撰写脚本", "AI reads the page and APIs and writes the adapter script", "AI 自動開始分析頁面與 API，撰寫腳本", "AI 自動開始分析頁面與 API，撰寫腳本", "AIがページとAPIを自動で解析し、スクリプトを作成します")

    // ── AI 教务导入：三个阶段（网页 / 对话 / 预览） ──
    /** 底栏说明：告诉用户分析前要先把课表页翻出来 */
    val aiEduDockHint = L("请先打开课表页面再分析", "Open your timetable page first, then analyze", "請先開啟課表頁面再分析", "請先打開課表頁面再分析", "解析する前に、まず時間割ページを開いてください")

    val aiEduStatusRunning = L("思考中 · %s", "Thinking · %s", "思考中 · %s", "思考中 · %s", "考え中 · %s")
    val aiEduStatusDone = L("已完成 · %s · %d 步", "Done · %s · %d steps", "已完成 · %s · %d 步", "已完成 · %s · %d 步", "完了 · %s · %d ステップ")
    /** 模型自己说完了、但没拿到课程（例如在等用户补充）：不是「停止」 */
    val aiEduStatusIdle = L("已结束 · %s", "Finished · %s", "已結束 · %s", "已結束 · %s", "終了しました · %s")

    /** 思考块的标题：括号里是这一轮的耗时 */
    val aiEduThinkingBlock = L("思考 %s", "Thought for %s", "思考 %s", "思考 %s", "思考時間 %s")
    /** 流式思考中（正文还在增长） */
    val aiEduThinkingStreaming = L("思考中…", "Thinking…", "思考中…", "思考中…", "考えています…")
    val aiEduExpand = L("展开", "Expand", "展開", "展開", "展開")
    val aiEduCollapse = L("收起", "Collapse", "收起", "收起", "折りたたむ")

    val aiEduQueuedNote = L("%d 条补充已排队，下一个动作前送达", "%d queued, sent before the next step", "%d 條補充已排隊，下一個動作前送達", "%d 條補充已排隊，下一個動作前送達", "%d 件が待機中、次の操作前に届きます")
    val aiEduSteer = L("引导", "Guide", "引導", "引導", "ガイド")
    val aiEduSteerHint = L("补充要求（下一步前送达）", "Add guidance (sent before the next step)", "補充要求（下一步前送達）", "補充要求（下一步前送達）", "追加要件（次のステップ前に送信）")

    val aiEduPreviewActionN = L("查看预览（%d 门课）", "Preview %d courses", "檢視預覽（%d 門課）", "查看預覽（%d 門課）", "プレビューを見る（%d 科目）")
    val aiEduPreviewTitle = L("导入预览", "Import preview", "匯入預覽", "導入預覽", "インポートプレビュー")
    val aiEduPreviewEmpty = L("没有可预览的课程", "No courses to preview", "沒有可預覽的課程", "沒有可預覽的課程", "プレビューできる授業がありません")
    val aiEduPreviewEmptyHint = L("返回 AI 教务导入，重新打开预览", "Go back to AI import and reopen the preview", "返回 AI 教務匯入，重新開啟預覽", "返回 AI 教務導入，重新開啟預覽", "AI 学務インポートに戻り、プレビューを開き直してください")
    /** 预览页提示：同课的连续节次与重复记录已在解析期合并 */
    fun aiEduPreviewMergedN(count: Int): String =
        L("已合并 %d 条课程记录（重复或连续节次）", "Merged %d course entries (duplicates or consecutive periods)", "已合併 %d 條課程記錄（重複或連續節次）", "已合併 %d 條課程記錄（重複或連續節次）", "%d 件の授業記録を結合しました（重複または連続する時限）")(count)
    /** 预览页提示：缺少上课星期/节次/周次的课被跳过（不猜默认值） */
    fun aiEduPreviewSkippedN(count: Int): String = L("已跳过 %d 门课程：缺少上课星期、节次或周次", "Skipped %d courses: missing weekday, period or weeks", "已略過 %d 門課程：缺少上課星期、節次或週次", "已略過 %d 門課程：缺少上課星期、節次或週次", "%d 件の授業をスキップしました：曜日、時限、または週が未設定です")(count)
    /** 草稿一门都用不了：告诉用户是「信息缺失被跳过」而不是「解析失败」 */
    fun aiEduDraftNothingUsable(count: Int): String = L("有 %d 门课程缺少上课星期、节次或周次，已全部跳过；请让 AI 补齐后再预览", "%d courses are missing weekday, period or weeks and were skipped; ask the AI to fill them in", "有 %d 門課程缺少上課星期、節次或週次，已全部略過；請讓 AI 補齊後再預覽", "有 %d 門課程缺少上課星期、節次或週次，已全部略過；請讓 AI 補齊後再預覽", "%d 件の授業に曜日・時限・週が不足しているため、すべてスキップしました。AI に補完させてからプレビューしてください")(count)
    val aiEduImportDialogTitle = L("导入到选定的课表？", "Import into the selected schedule?", "匯入到選定的課表？", "導入到選定的課表？", "選択した時間割にインポートしますか？")
    val aiEduTargetSchedule = L("导入到课表", "Import into", "匯入到課表", "導入到課表", "時間割にインポート")
    /** 确认弹窗摘要：目标课表原有门数 → 导入门数 */
    fun aiEduImportTargetSummary(name: String, existing: Int, incoming: Int): String =
        L("「%s」现有 %d 门 → 导入 %d 门", "\"%s\" has %d courses → import %d", "「%s」現有 %d 門 → 匯入 %d 門", "「%s」現有 %d 門 → 導入 %d 門", "「%s」：既存 %d 科目 → インポート %d 科目")(name, existing, incoming)
    val aiEduSchoolLabel = L("学校名称", "School name", "學校名稱", "學校名稱", "学校名")
    val aiEduSchoolHint = L("导入后会把这次生成的脚本上传到服务器，同类教务系统的同学可以直接复用", "The script will be uploaded so others on the same system can reuse it", "匯入後會把這次產生的腳本上傳到伺服器，同類教務系統的同學可以直接重用", "導入後會把這次產生的腳本上傳到伺服器，同類教務系統的同學可以直接重用", "インポート後、今回生成したスクリプトをサーバーにアップロードします。同じ学務システムの学生はそのまま再利用できます。")
    val aiEduCollapseSheet = L("收起", "Collapse", "收起", "收起", "折りたたむ")

    // ── AI 教务导入：脚本历史 ──
    val aiEduHistory = L("历史", "History", "歷史", "歷史", "履歴")
    val aiEduHistoryTitle = L("AI 教务导入历史", "AI Import History", "AI 教務匯入歷史", "AI 教務導入歷史", "AI 学務インポート履歴")
    val aiEduHistoryEmpty = L("暂无脚本记录", "No scripts yet", "暫無腳本記錄", "暫無腳本記錄", "スクリプトの履歴はありません")
    val aiEduHistoryEmptyHint = L("AI 导入时生成的脚本会保存在这里", "Scripts from AI imports appear here", "AI 匯入時產生的腳本會儲存在這裡", "AI 導入時生成的腳本會儲存在這裡", "AI インポートで生成したスクリプトがここに保存されます")
    val aiEduHistoryViewScript = L("查看脚本", "View script", "檢視腳本", "查看腳本", "スクリプトを見る")
    val aiEduHistoryHideScript = L("收起脚本", "Hide script", "收起腳本", "收起腳本", "スクリプトを閉じる")
    val aiEduHistorySuccess = L("成功 · %d 门课", "OK · %d courses", "成功 · %d 門課", "成功 · %d 門課", "成功 · %d 科目")
    val aiEduHistoryFailed = L("未跑通", "Failed", "未跑通", "未跑通", "未成功")
    val aiEduHistoryNoNote = L("没有说明", "No note", "沒有說明", "沒有說明", "備考なし")
}

// ── CalDAV 导入页面文案（object CalDavStr） ──

internal object CalDavStr {
    val title = L("CalDAV 导入", "CalDAV Import", "CalDAV 匯入", "CalDAV 導入", "CalDAV インポート")

    // 服务器配置
    val serverSection = L("服务器配置", "Server", "伺服器設定", "服務器配置", "サーバー設定")
    val serverUrl = L("服务器地址", "Server URL", "伺服器地址", "服務器地址", "サーバー URL")
    val username = L("账号", "Username", "賬號", "賬號", "ユーザー名")
    val password = L("密码", "Password", "密碼", "密碼", "パスワード")
    val requiredHint = L("必填", "Required", "必填", "必填", "必須")
    val testConnection = L("测试连接", "Test connection", "測試連接", "測試連接", "接続テスト")
    fun testSuccess(count: Int): String = L(
        "连接成功，发现 $count 个日历",
        "Connected. $count calendar(s) found",
        "連接成功，發現 $count 個日曆",
        "連接成功，發現 $count 個日曆",
        "接続成功：カレンダー $count 件",
    )()
    val testFailed = L("连接失败：%s", "Connection failed: %s", "連接失敗：%s", "連接失敗：%s", "接続に失敗しました：%s")

    // 日历选择
    val calendarSection = L("选择日历", "Calendar", "選擇日曆", "選擇日曆", "カレンダー選択")
    val syncCalendarLabel = L("同步日历", "Sync calendar", "同步日曆", "同步日曆", "同期カレンダー")
    val calendarPlaceholder = L("先测试连接，再选择要导入的日历", "Test the connection first, then pick a calendar", "先測試連接，再選擇要匯入的日曆", "先測試連接，再選擇要導入的日曆", "まず接続テストを行い、インポートするカレンダーを選択してください")
    val configIncomplete = L(
        "请先填写服务器地址、账号并选择日历",
        "Enter the server address and username, and pick a calendar first",
        "請先填寫伺服器地址、賬號並選擇日曆",
        "請先填寫服務器地址、賬號並選擇日曆",
        "先にサーバー URL・ユーザー名を入力し、カレンダーを選択してください",
    )

    // 导入设置
    val importSection = L("导入设置", "Import", "匯入設定", "導入設置", "インポート設定")
    val targetSchedule = L("目标课表", "Target timetable", "目標課表", "目標課表", "対象の時間割")
    fun semesterDerived(date: String, weeks: Int): String = L(
        "目标课表为空：将以最早一节日程所在周的周一（$date）作为开学日，共 $weeks 周；学期外的日程会被忽略",
        "Target timetable is empty: $date (Monday of the earliest event's week) will be set as the semester start, $weeks weeks in total; events outside the semester are ignored",
        "目標課表為空：將以最早一節日曆所在週的週一（$date）作為開學日，共 $weeks 週；學期外的日程會被忽略",
        "目標課表為空：將以最早一節日曆所在週的週一（$date）作為開學日，共 $weeks 週；學期外的日程會被忽略",
        "対象の時間割が空です：最初の予定がある週の月曜日（$date）を開始日とし、全 $weeks 週とします。学期外の予定は無視されます",
    )()
    fun semesterExisting(date: String, weeks: Int): String = L(
        "沿用目标课表开学日（$date），共 $weeks 周",
        "Using the target timetable's semester start ($date), $weeks weeks",
        "沿用目標課表開學日（$date），共 $weeks 週",
        "沿用目標課表開學日（$date），共 $weeks 週",
        "対象の時間割の開始日（$date）をそのまま使用し、全 $weeks 週とします",
    )()
    val startImport = L("开始导入", "Import now", "開始匯入", "開始導入", "インポート開始")
    val importing = L("正在导入…", "Importing…", "正在匯入…", "正在導入…", "インポート中…")
    val autoRunning = L("后台定时导入进行中…", "Scheduled import in progress…", "後台定時匯入進行中…", "後台定時導入進行中…", "バックグラウンドの定期インポート中…")

    // 预览确认
    val confirmTitle = L("确认导入", "Confirm import", "確認匯入", "確認導入", "インポートの確認")
    fun confirmTarget(target: String): String = L("目标课表：$target", "Target timetable: $target", "目標課表：$target", "目標課表：$target", "対象の時間割：$target")()
    fun confirmCounts(courses: Int, occurrences: Int): String = L(
        "将写入 $courses 门课程（$occurrences 条日程）",
        "Will write $courses course(s) from $occurrences event(s)",
        "將寫入 $courses 門課程（$occurrences 條日程）",
        "將寫入 $courses 門課程（$occurrences 條日程）",
        "$courses 件の授業（$occurrences 件の予定）を書き込みます",
    )()
    fun confirmDiff(added: Int, updated: Int, removed: Int): String = L(
        "新增 $added · 更新 $updated · 移除 $removed",
        "Added $added · Updated $updated · Removed $removed",
        "新增 $added · 更新 $updated · 移除 $removed",
        "新增 $added · 更新 $updated · 移除 $removed",
        "追加 $added・更新 $updated・削除 $removed",
    )()
    fun ignoredOutOfRange(count: Int): String = L(
        "忽略 $count 条学期外的日程",
        "$count event(s) outside the semester ignored",
        "忽略 $count 條學期外的日程",
        "忽略 $count 條學期外的日程",
        "学期外の予定 $count 件を無視",
    )()
    fun skippedDetail(allDay: Int, cancelled: Int, unsupported: Int, invalid: Int): String = L(
        "跳过：全天 $allDay · 已取消 $cancelled · 不支持的重复规则 $unsupported · 无效 $invalid",
        "Skipped: all-day $allDay · cancelled $cancelled · unsupported recurrence $unsupported · invalid $invalid",
        "跳過：全天 $allDay · 已取消 $cancelled · 不支援的重複規則 $unsupported · 無效 $invalid",
        "跳過：全天 $allDay · 已取消 $cancelled · 不支持的重複規則 $unsupported · 無效 $invalid",
        "スキップ：終日 $allDay・キャンセル $cancelled・未対応の繰り返し $unsupported・無効 $invalid",
    )()
    val confirmOk = L("导入", "Import", "匯入", "導入", "インポート")
    val cancel = L("取消", "Cancel", "取消", "取消", "キャンセル")
    fun importSuccess(courses: Int, added: Int, updated: Int, removed: Int): String = L(
        "已导入 $courses 门课程（新增 $added · 更新 $updated · 移除 $removed）",
        "Imported $courses course(s) (added $added · updated $updated · removed $removed)",
        "已匯入 $courses 門課程（新增 $added · 更新 $updated · 移除 $removed）",
        "已導入 $courses 門課程（新增 $added · 更新 $updated · 移除 $removed）",
        "$courses 件の授業をインポートしました（追加 $added・更新 $updated・削除 $removed）",
    )()

    // 定时导入
    val autoTitle = L("定时导入", "Scheduled import", "定時匯入", "定時導入", "定期インポート")
    val intervalTitle = L("导入频率", "Frequency", "匯入頻率", "導入頻率", "インポート頻度")
    val lastImport = L("上次导入", "Last import", "上次匯入", "上次導入", "前回のインポート")
    val neverImported = L("尚未导入", "Never imported", "尚未匯入", "尚未導入", "未実行")
    val nextImport = L("下次自动导入", "Next auto import", "下次自動匯入", "下次自動導入", "次回の自動インポート")
    val autoOff = L("已关闭", "Off", "已關閉", "已關閉", "オフ")
    val autoPending = L("满足条件后导入", "Pending", "滿足條件後匯入", "滿足條件後導入", "条件を満たすと実行")
    val autoResult = L("上次结果", "Last result", "上次結果", "上次結果", "前回の結果")
    fun resultValue(added: Int, updated: Int, removed: Int): String = L(
        "新增 $added · 更新 $updated · 移除 $removed",
        "Added $added · Updated $updated · Removed $removed",
        "新增 $added · 更新 $updated · 移除 $removed",
        "新增 $added · 更新 $updated · 移除 $removed",
        "追加 $added・更新 $updated・削除 $removed",
    )()
    val lastFailure = L("上次失败", "Last error", "上次失敗", "上次失敗", "前回のエラー")

    fun intervalLabel(hours: Int): String = when (hours) {
        6 -> L("每 6 小时", "Every 6 hours", "每 6 小時", "每 6 小時", "6 時間ごと")()
        12 -> L("每 12 小时", "Every 12 hours", "每 12 小時", "每 12 小時", "12 時間ごと")()
        24 -> L("每天", "Daily", "每天", "每天", "毎日")()
        72 -> L("每 3 天", "Every 3 days", "每 3 天", "每 3 天", "3 日ごと")()
        168 -> L("每周", "Weekly", "每週", "每週", "毎週")()
        else -> L("每 $hours 小时", "Every $hours hours", "每 $hours 小時", "每 $hours 小時", "$hours 時間ごと")()
    }

    val locationFormatNote = L(
        "事件地点（LOCATION）支持\n「地点｜教师」或「地点 | 教师」\n导入时自动拆分教室与教师\n仅填写一处时另一处留空,不可省略分隔符",
        "Event LOCATION supports\n\"Room｜Teacher\" or \"Room | Teacher\"\nIt is split into classroom and teacher on import\nIf only one side is filled, leave the other empty; the separator is required",
        "事件地點（LOCATION）支援\n「地點｜教師」或「地點 | 教師」\n匯入時自動拆分教室與教師\n僅填寫一處時另一處留空,不可省略分隔符",
        "事件地點（LOCATION）支持\n「地點｜教師」或「地點 | 教師」\n導入時自動拆分教室與教師\n僅填寫一處時另一處留空,不可省略分隔符",
        "予定の場所（LOCATION）は次の形式に対応\n「教室｜教師」または「教室 | 教師」\nインポート時に教室と教師へ自動分割\n片方のみ入力する場合も区切り文字は省略不可",
    )

    val truncatedNotice = L(
        "日程超过 2000 条，本次仅导入前 2000 条",
        "More than 2,000 events; only the first 2,000 were imported",
        "日程超過 2000 條，本次僅匯入前 2000 條",
        "日程超過 2000 條，本次僅導入前 2000 條",
        "予定が 2000 件を超えています。今回のインポートは先頭 2000 件のみです",
    )

    val httpWarning = L(
        "当前使用 HTTP 明文连接，账号与密码会以明文（仅 Base64 编码）发送；如非本机测试，请改用 HTTPS",
        "You are using plain HTTP: the username and password are sent unencrypted (Base64 only). Use HTTPS unless testing locally",
        "目前使用 HTTP 明文連接，賬號與密碼會以明文（僅 Base64 編碼）傳送；如非本機測試，請改用 HTTPS",
        "当前使用 HTTP 明文连接，账号与密码会以明文（仅 Base64 编码）发送；如非本机测试，请改用 HTTPS",
        "現在 HTTP の平文接続を使用しています。ユーザー名とパスワードは暗号化されず（Base64 のみ）送信されます。ローカルテスト以外は HTTPS を使用してください",
    )

    // 错误
    val errorInvalidUrl = L("服务器地址无效", "Invalid server address", "伺服器地址無效", "服務器地址無效", "サーバー URL が無効です")
    val errorNetwork = L("网络请求失败，请检查网络或服务器地址", "Network request failed; check the network or server address", "網絡請求失敗，請檢查網絡或伺服器地址", "網絡請求失敗，請檢查網絡或服務器地址", "ネットワーク要求に失敗しました。ネットワークまたはサーバー URL を確認してください")
    val errorUnauthorized = L("账号或密码错误，请检查账号与密码（部分服务需使用应用专用密码）", "Incorrect username or password (some services require an app password)", "賬號或密碼錯誤，請檢查賬號與密碼（部分服務需使用應用專用密碼）", "賬號或密碼錯誤，請檢查賬號與密碼（部分服務需使用應用專用密碼）", "ユーザー名またはパスワードが正しくありません（アプリ用パスワードが必要な場合があります）")
    val errorDigest = L("服务器要求 Digest 认证，暂不支持，请改用 Basic 认证或应用专用密码", "The server requires Digest authentication, which is not supported yet; use Basic auth or an app password", "伺服器要求 Digest 認證，暫不支援，請改用 Basic 認證或應用專用密碼", "服務器要求 Digest 認證，暫不支持，請改用 Basic 認證或應用專用密碼", "サーバーが Digest 認証を要求していますが未対応です。Basic 認証またはアプリ用パスワードを使用してください")
    val errorForbidden = L("服务器拒绝访问（403）", "Access denied by the server (403)", "伺服器拒絕訪問（403）", "服務器拒絕訪問（403）", "サーバーにアクセスを拒否されました（403）")
    val errorNotFound = L("地址不存在（404），请检查服务器地址", "Not found (404); check the server address", "地址不存在（404），請檢查伺服器地址", "地址不存在（404），請檢查服務器地址", "見つかりません（404）。サーバー URL を確認してください")
    val errorNotCalDav = L("该地址不是 CalDAV 服务", "This address is not a CalDAV service", "該地址不是 CalDAV 服務", "該地址不是 CalDAV 服務", "この URL は CalDAV サービスではありません")
    val errorNoCalendars = L("没有找到可用的日历", "No usable calendar found", "沒有找到可用的日曆", "沒有找到可用的日曆", "利用可能なカレンダーが見つかりません")
    val errorNoEvents = L("所选日历在学期范围内没有可导入的日程", "The selected calendar has no importable events in range", "所選日曆在學期範圍內沒有可匯入的日程", "所選日曆在學期範圍內沒有可導入的日程", "選択したカレンダーにインポート可能な予定がありません")
    fun errorServer(code: String): String = L("服务器返回错误（$code）", "Server error ($code)", "伺服器返回錯誤（$code）", "服務器返回錯誤（$code）", "サーバーがエラーを返しました（$code）")()
    val errorUnsupported = L("服务器不支持读取日历事件", "The server does not support reading calendar events", "伺服器不支援讀取日曆事件", "服務器不支持讀取日曆事件", "サーバーが予定の読み取りに対応していません")
    val errorTooLarge = L("服务器返回的数据过大", "The server response is too large", "伺服器返回的資料過大", "服務器返回的數據過大", "サーバーの応答が大きすぎます")
    val errorRedirectLoop = L("重定向次数过多", "Too many redirects", "重定向次數過多", "重定向次數過多", "リダイレクトが多すぎます")
    fun errorRedirectCrossSite(target: String): String = L(
        "服务器重定向到其他站点，请直接填写该地址：$target",
        "The server redirects to another site; please enter this address directly: $target",
        "伺服器重定向到其他站點，請直接填寫該地址：$target",
        "服務器重定向到其他站點，請直接填寫該地址：$target",
        "サーバーが別サイトへリダイレクトしました。次の URL を直接入力してください：$target",
    )()
    val errorUnknown = L("导入失败：%s", "Import failed: %s", "匯入失敗：%s", "導入失敗：%s", "インポートに失敗しました：%s")

    fun errorText(kindName: String?, detail: String): String {
        if (kindName.isNullOrBlank()) return errorUnknown(detail.ifBlank { "" })
        return when (kindName) {
            "InvalidUrl" -> errorInvalidUrl()
            "Network" -> errorNetwork()
            "Unauthorized" -> errorUnauthorized()
            "DigestAuthUnsupported" -> errorDigest()
            "Forbidden" -> errorForbidden()
            "NotFound" -> errorNotFound()
            "NotCalDav" -> errorNotCalDav()
            "NoCalendars" -> errorNoCalendars()
            "NoEvents" -> errorNoEvents()
            "ServerError" -> errorServer(detail.ifBlank { "?" })
            "UnsupportedReport" -> errorUnsupported()
            "TooLarge" -> errorTooLarge()
            "RedirectLoop" -> errorRedirectLoop()
            "RedirectCrossSite" -> errorRedirectCrossSite(detail)
            else -> errorUnknown(detail)
        }
    }
}
