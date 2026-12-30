package com.haooz.chedule.ui.navigation

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.haooz.chedule.R
import com.haooz.chedule.i18n.PreferenceStr
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.shape.continuousBorder

// PackageManager persists each user's choice across restarts and upgrades.
private class LauncherIcons(context: Context) {
    private val pm = context.packageManager
    private val standard = ComponentName(context, "com.haooz.chedule.LauncherDefault")
    private val classic = ComponentName(context, "com.haooz.chedule.LauncherClassic")

    fun isClassic() = pm.getComponentEnabledSetting(classic) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED

    fun select(useClassic: Boolean) {
        val target = if (useClassic) classic else standard
        val previous = if (useClassic) standard else classic
        val enable = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        val disable = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        val flags = PackageManager.DONT_KILL_APP
        if (Build.VERSION.SDK_INT >= 33) {
            pm.setComponentEnabledSettings(listOf(
                PackageManager.ComponentEnabledSetting(target, enable, flags),
                PackageManager.ComponentEnabledSetting(previous, disable, flags),
            ))
        } else {
            // Never leave a window where neither launcher entry is available.
            val oldState = pm.getComponentEnabledSetting(target)
            pm.setComponentEnabledSetting(target, enable, flags)
            try {
                pm.setComponentEnabledSetting(previous, disable, flags)
            } catch (e: RuntimeException) {
                pm.setComponentEnabledSetting(target, oldState, flags)
                throw e
            }
        }
    }
}

@Composable
internal fun LauncherIconPicker() {
    val context = LocalContext.current
    val icons = remember(context) { LauncherIcons(context) }
    var classic by remember(icons) { mutableStateOf(icons.isClassic()) }
    val error = PreferenceStr.launcherError()
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            for (legacy in listOf(false, true)) {
                val selected = legacy == classic
                val color = if (selected) NexioTheme.colorScheme.primary else NexioTheme.colorScheme.onSurfaceSecondary
                val bitmap = remember(context, legacy) {
                    val id = if (legacy) R.mipmap.launcher_classic else R.mipmap.nexio_schedule
                    requireNotNull(context.getDrawable(id)).toBitmap(216, 216).asImageBitmap()
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).selectable(
                        selected = selected,
                        interactionSource = null,
                        indication = null,
                        role = Role.RadioButton,
                    ) {
                        if (!selected) {
                            try {
                                icons.select(legacy)
                            } catch (e: RuntimeException) {
                                Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                            }
                            classic = icons.isClassic()
                        }
                    }.padding(vertical = 6.dp)
                ) {
                    Image(bitmap, null, Modifier.size(82.dp).continuousBorder(
                        width = 3.dp, color = if (selected) color else Color.Transparent, cornerRadius = 24.dp
                    ).padding(7.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(if (legacy) PreferenceStr.launcherClassic() else PreferenceStr.launcherDefault(),
                        color = color, fontSize = 15.sp)
                }
            }
        }
    }
}
