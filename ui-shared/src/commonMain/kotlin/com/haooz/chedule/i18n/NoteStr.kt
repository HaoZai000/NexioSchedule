package com.haooz.chedule.i18n

/**
 * 课程备注文案。
 *
 * 备注正文是用户自己写的原文，不参与本地化；这里只有入口、范围与占位提示。
 */
object NoteStr {

    /** 卡片底部没备注时的入口 */
    val addNote = L("添加备注", "Add note", "新增備註", "添加備註", "メモを追加")

    /** 有备注时的前缀标签 */
    val noteLabel = L("备注", "Note", "備註", "備註", "メモ")

    val notePlaceholder = L("临时通知、要带的东西…", "Notice, things to bring…", "臨時通知、要帶的東西…", "臨時通知、要帶的東西…", "臨時連絡、持っていくもの…")

    /** 备注输入框右侧徽标：这条备注只写当前这一周 */
    val scopeThisWeek = L("仅第%d周", "Week%d only", "僅第%d周", "僅第%d周", "第%d週のみ")
}
