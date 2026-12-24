# R8 规则（唯一生效文件）。
# 排查最终规则：app/build/outputs/mapping/release/configuration.txt

# 全局优化
-allowaccessmodification
-optimizationpasses 3

# 只停止改名，tree-shaking / 内联 / 类合并仍然生效。
-dontobfuscate
# 保留真实文件名与行号，配合未混淆的类名可直接读崩溃栈。
-keepattributes SourceFile,LineNumberTable

# Gson：泛型签名与运行期注解
-keepattributes Signature
-keepattributes *Annotation*

-keep class com.haooz.chedule.data.model.Course { <fields>; }
-keep class com.haooz.chedule.data.model.TimeConfig { <fields>; }
-keep class com.haooz.chedule.data.CombinationStyle { <fields>; }
-keep class com.haooz.chedule.data.model.SpecialBlock { <fields>; }
-keep class com.haooz.chedule.data.model.SpecialItem { <fields>; }
# Gson 枚举按 name() / valueOf() 读写
-keep class com.haooz.chedule.data.appearance.CardContentAlignment { <fields>; }
-keep class com.haooz.chedule.data.appearance.CardTextColor { <fields>; }
-keep class com.haooz.chedule.data.appearance.CardRefractionLevel { <fields>; }

# gson / lifecycle / AGP 默认规则已覆盖 TypeToken、AndroidViewModel、
# 枚举 values()/valueOf() 与 @JavascriptInterface，无需重复声明。

# Kotlin 枚举 when 映射
-keepclassmembers class **$WhenMappings { <fields>; }

# Shizuku：Class.forName + 反射调用
-keep class rikka.shizuku.** { *; }
-keep class rikka.sui.** { *; }
-dontwarn rikka.shizuku.**
-dontwarn rikka.sui.**
-keep class com.haooz.chedule.shizuku.** { *; }

# 超级岛：反射 SystemProperties 与 miui.focus.param extras
-keep class com.haooz.chedule.reminder.IslandNotificationHelper { *; }
-keep class com.haooz.chedule.reminder.IslandExpandReceiver { *; }

# 教务导入：WebView 反射 + Gson 字段名
-keep class com.haooz.chedule.ui.web.AndroidBridge { *; }
-keep class com.haooz.chedule.ui.web.AndroidBridge$* { <fields>; }
-keep class com.haooz.chedule.data.school.SchoolIndexData { <fields>; }
-keep class com.haooz.chedule.data.school.SchoolData { <fields>; }
-keep class com.haooz.chedule.data.school.AdapterData { <fields>; }

# WakeUp / 星链口令导入
-keep class com.haooz.chedule.ui.utils.WakeUpHeadlessBridge { *; }
-keep class com.haooz.chedule.ui.utils.WakeUpHeadlessBridge$* { <fields>; }
-keep class com.haooz.chedule.ui.utils.ThirdPartyShareImporter$* { <fields>; }
-keep class com.haooz.chedule.ui.utils.ThirdPartyCourse { <fields>; }
-keep class com.haooz.chedule.ui.utils.ThirdPartySharePayload { <fields>; }
-keep class com.haooz.chedule.ui.utils.ThirdPartyTimeSlot { <fields>; }

# Rust JNI 入口：native 方法名参与符号查找
-keep class com.haooz.chedule.data.NativePixels { *; }

# kotlinx-datetime JvmTimeZone.toString 引用 JDK 的 ZoneRulesProvider，Android 无此类
-dontwarn java.time.zone.ZoneRulesProvider
