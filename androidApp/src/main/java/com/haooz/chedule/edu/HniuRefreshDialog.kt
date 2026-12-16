package com.haooz.chedule.edu

import android.app.AlertDialog
import android.content.Context
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.haooz.chedule.data.repo.CourseRepository
import java.time.LocalDate
import java.time.ZoneId

fun showHniuRefreshDialog(context: Context) {
    val current = CourseRepository.getInstance().getCurrentScheduleId()
    val saved = HniuRefresh.config(context)
    val date = LocalDate.now(ZoneId.of("Asia/Shanghai"))
    val year = if (date.monthValue >= 8) date.year else date.year - 1
    val termNumber = if (date.monthValue >= 8 || date.monthValue == 1) 1 else 2
    val input = EditText(context).apply {
        inputType = InputType.TYPE_CLASS_TEXT
        hint = "学期，例如 2026-2027-1"
        setText(saved?.term ?: "$year-${year + 1}-$termNumber")
    }
    val student = EditText(context).apply {
        hint = "本人学号（只用于校验，不保存明文）"
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        isSaveEnabled = false
        importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_NO
    }
    val info = TextView(context).apply {
        setText(if (saved == null) {
            "当前课表：$current\n请先登录学校教务系统，进入教务页面，然后启用。首次请选空表。只自动新增，调课须人工核对。停用保留归属。之后有网时约每 6 小时检查一次。"
        } else {
            "当前绑定：${saved.target}\n${HniuRefresh.status(context)}\n保存将绑定当前课表：$current。重新登录后保存前，请确认还是原教务账号。"
        })
    }
    val layout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val padding = (24 * resources.displayMetrics.density).toInt()
        setPadding(padding, padding / 2, padding, 0)
        addView(android.widget.Button(context).apply {
            text = "成绩查询 · 独立登录核对空表"
            setOnClickListener {
                context.startActivity(android.content.Intent(context, HniuGradeActivity::class.java))
            }
        })
        addView(info)
        addView(input)
        addView(student)
        addView(android.widget.Button(context).apply {
            text = "解除当前空表归属（须先停用）"
            setOnClickListener {
                val ok = runCatching { HniuRefresh.unbindEmpty(context, current) }.getOrDefault(false)
                Toast.makeText(context, if (ok) "已解除空表归属" else "请先停用，且只能解除空表归属", Toast.LENGTH_LONG).show()
            }
        })
    }
    val builder = AlertDialog.Builder(context)
        .setTitle("湖南信息职院 · 教务自动刷新")
        .setView(android.widget.ScrollView(context).apply { addView(layout) })
        .setPositiveButton(if (saved == null) "启用" else "保存", null)
        .setNegativeButton("关闭窗口", null)
    if (saved != null) {
        builder.setNeutralButton("停用并保留归属") { _, _ -> HniuRefresh.disable(context) }
        info.setOnClickListener {
            if (HniuRefresh.enqueueNow(context)) {
                Toast.makeText(context, "已安排立即刷新，可稍后重新打开此处查看结果。", Toast.LENGTH_SHORT).show()
            }
        }
        info.append("\n点击这里安排立即刷新。")
    }
    val dialog = builder.create()
    dialog.setOnShowListener {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val error = runCatching {
                HniuRefresh.enable(context, current, input.text.toString().trim(), student.text.toString())
            }.getOrElse { "无法安全启用，请检查系统密钥和任务权限。" }
            if (error != null) input.error = error
            else dialog.dismiss()
        }
    }
    dialog.show()
}
