/** Shizuku 管理器 - 管理 Shizuku 服务的绑定和生命周期 */
package com.haooz.chedule.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.IBinder
import android.os.SystemClock
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.i18n.AndroidMiscStr
import com.haooz.chedule.ui.utils.ApiCompat
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.ShizukuRemoteProcess
import rikka.shizuku.SystemServiceHelper
import rikka.sui.Sui

object ShizukuManager {
    private const val TAG = "ShizukuManager"
    private const val XMSF_PACKAGE = "com.xiaomi.xmsf"
    private const val FIREWALL_CHAIN_OEM_DENY = 9

    /** shell / pm 子进程等待上限，避免命令卡死时永久阻塞调用线程。 */
    private const val PROCESS_WAIT_TIMEOUT_SECONDS = 60L

    /** 切铃声的等待上限：后台闹钟链路，卡住比失败更糟（失败还能保留快照下次重试）。 */
    private const val RINGER_WAIT_TIMEOUT_SECONDS = 3L

    /** 冷启动广播里 binder 可能还没就绪，最多等这么久。 */
    private const val BINDER_READY_TIMEOUT_MS = 500L

    private var privilegedService: IPrivilegedService? = null
    private var serviceConnected = false
    private var initialized = false
    private var bindLatch = CountDownLatch(1)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder != null && binder.pingBinder()) {
                privilegedService = IPrivilegedService.Stub.asInterface(binder)
                serviceConnected = true
                bindLatch.countDown()
                NexioLog.d(TAG, "Privileged service connected")
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            privilegedService = null
            serviceConnected = false
            bindLatch = CountDownLatch(1)
            NexioLog.d(TAG, "Privileged service disconnected")
        }
    }

    /**
     * 进程内只做一次。`Application.onCreate` 里调用：后台冷启动广播（闹钟、开机）不会经过
     * Activity，不在这里初始化的话，那些路径拿到的 binder 是没接上的。
     */
    @Synchronized
    fun init(context: Context) {
        if (initialized) return
        try {
            Sui.init(context.packageName)
            initialized = true
            NexioLog.d(TAG, "Shizuku initialized, running: ${isShizukuRunning()}")
        } catch (e: Exception) {
            NexioLog.e(TAG, "Failed to initialize Shizuku", e)
        }
    }

    /** 等 binder 就绪；冷启动后第一次 ping 可能还没连上，短暂重试比直接放弃可靠。 */
    private fun ensureBinderReady(timeoutMs: Long = BINDER_READY_TIMEOUT_MS): Boolean {
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (!isShizukuRunning()) {
            val remaining = deadline - SystemClock.elapsedRealtime()
            if (remaining <= 0) return false
            SystemClock.sleep(minOf(remaining, 25L))
        }
        return true
    }

    /**
     * 以 shell 身份改铃声模式。
     *
     * Android 17 起，应用在后台且没有合格的 while-in-use 前台服务时，`AudioManager.setRingerMode`
     * 会被系统静默忽略且不抛异常——只能绕到 shell。
     */
    fun setRingerMode(ringerMode: Int): Boolean {
        val arg = when (ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> "NORMAL"
            AudioManager.RINGER_MODE_SILENT -> "SILENT"
            AudioManager.RINGER_MODE_VIBRATE -> "VIBRATE"
            else -> return false
        }
        if (!ensureBinderReady()) {
            NexioLog.w(TAG, "Cannot set ringer mode: Shizuku is unavailable")
            return false
        }
        if (!checkSelfPermission()) {
            NexioLog.w(TAG, "Cannot set ringer mode: Shizuku is not authorized")
            return false
        }
        val (code, output) = execAsShell(
            arrayOf("cmd", "audio", "set-ringer-mode", arg),
            RINGER_WAIT_TIMEOUT_SECONDS,
        )
        if (code != 0) NexioLog.w(TAG, "set-ringer-mode $arg failed: exit=$code, $output")
        return code == 0
    }

    fun isShizukuRunning(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (e: Exception) {
            // 探测失败（未装 Shizuku / binder 断开）属预期，debug 级留痕便于排障
            NexioLog.d(TAG, "Shizuku.pingBinder 失败: ${e.message}", e)
            false
        }
    }

    fun checkSelfPermission(): Boolean {
        return try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            NexioLog.d(TAG, "Shizuku.checkSelfPermission 失败: ${e.message}", e)
            false
        }
    }

    fun requestPermission(callback: (Boolean) -> Unit) {
        if (!isShizukuRunning()) {
            callback(false)
            return
        }

        if (checkSelfPermission()) {
            callback(true)
            return
        }

        val listener = object : Shizuku.OnRequestPermissionResultListener {
            override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
                Shizuku.removeRequestPermissionResultListener(this)
                callback(grantResult == PackageManager.PERMISSION_GRANTED)
            }
        }

        Shizuku.addRequestPermissionResultListener(listener)
        try {
            Shizuku.requestPermission(1001)
        } catch (e: Exception) {
            Shizuku.removeRequestPermissionResultListener(listener)
            callback(false)
        }
    }

    fun setXmsfNetworkingEnabled(context: Context, enabled: Boolean): Boolean {
        if (!isShizukuRunning() || !checkSelfPermission()) {
            NexioLog.w(TAG, "Shizuku not available or no permission")
            return false
        }

        return try {
            val xmsfUid = context.packageManager.getPackageUid(XMSF_PACKAGE, 0)
            setPackageNetworkingEnabledViaService(xmsfUid, enabled)
        } catch (e: Exception) {
            NexioLog.e(TAG, "Failed to set networking via service, trying fallback", e)
            try {
                val xmsfUid = context.packageManager.getPackageUid(XMSF_PACKAGE, 0)
                setPackageNetworkingEnabledViaBinder(xmsfUid, enabled)
            } catch (e2: Exception) {
                NexioLog.e(TAG, "Failed to set networking via binder fallback", e2)
                false
            }
        }
    }

    private fun setPackageNetworkingEnabledViaService(uid: Int, enabled: Boolean): Boolean {
        val service = getPrivilegedService() ?: return false
        return service.setPackageNetworkingEnabled(uid, enabled)
    }

    private fun getPrivilegedService(): IPrivilegedService? {
        if (privilegedService != null && serviceConnected) {
            return privilegedService
        }

        return try {
            bindLatch = CountDownLatch(1)

            val args = Shizuku.UserServiceArgs(
                ComponentName("com.haooz.chedule", PrivilegedServiceImpl::class.java.name)
            )
                .daemon(false)
                .processNameSuffix("privileged")
                .debuggable(false)
                .version(1)

            Shizuku.bindUserService(args, serviceConnection)

            val connected = bindLatch.await(3, TimeUnit.SECONDS)
            if (connected) {
                NexioLog.d(TAG, "Privileged service bound successfully")
            } else {
                NexioLog.w(TAG, "Privileged service bind timed out")
            }

            privilegedService
        } catch (e: Exception) {
            NexioLog.e(TAG, "Failed to bind privileged service", e)
            null
        }
    }

    private fun setPackageNetworkingEnabledViaBinder(uid: Int, enabled: Boolean): Boolean {
        return try {
            val connectivityManager = SystemServiceHelper.getSystemService("connectivity")
                ?: return false

            val wrappedBinder = ShizukuBinderWrapper(connectivityManager)
            val iConnectivityManager = Class.forName("android.net.IConnectivityManager\$Stub")
                .getMethod("asInterface", IBinder::class.java)
                .invoke(null, wrappedBinder)

            val setFirewallChainEnabled = iConnectivityManager.javaClass.getMethod(
                "setFirewallChainEnabled",
                Int::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType
            )
            setFirewallChainEnabled.invoke(iConnectivityManager, FIREWALL_CHAIN_OEM_DENY, true)

            val rule = if (enabled) 0 else 2 // 0 = ALLOW, 2 = DENY
            val setUidFirewallRule = iConnectivityManager.javaClass.getMethod(
                "setUidFirewallRule",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType
            )
            setUidFirewallRule.invoke(iConnectivityManager, FIREWALL_CHAIN_OEM_DENY, uid, rule)

            true
        } catch (e: Exception) {
            NexioLog.e(TAG, "Failed to set networking via binder", e)
            false
        }
    }

    /**
     * 等 Shizuku 子进程退出。
     *
     * 不能直接用 `Process.waitFor(timeout, unit)`：它靠 `exitValue()` 轮询，而
     * [ShizukuRemoteProcess.exitValue] 在进程存活时抛出的 IllegalThreadStateException
     * 跨 binder 会变成 IllegalArgumentException，不会被 `waitFor` 捕获，导致刚启动就误判失败。
     * Shizuku 专门提供了在服务端轮询的 [ShizukuRemoteProcess.waitForTimeout]。
     */
    private fun waitForExit(process: java.lang.Process, timeoutSeconds: Long): Boolean =
        if (process is ShizukuRemoteProcess) {
            process.waitForTimeout(timeoutSeconds, TimeUnit.SECONDS)
        } else {
            process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
        }

    /**
     * 通过 Shizuku 以 shell 身份执行命令行（如 pm install）。
     * @param timeoutSeconds 等待上限；后台闹钟链路要传短值，别让它拖过接收器的时限。
     * @return 退出码与输出；退出码 -1 表示 Shizuku 不可用或执行异常。
     */
    fun execAsShell(
        arguments: Array<String>,
        timeoutSeconds: Long = PROCESS_WAIT_TIMEOUT_SECONDS,
    ): Pair<Int, String> {
        if (!isShizukuRunning() || !checkSelfPermission()) {
            return Pair(-1, AndroidMiscStr.shizukuUnavailable())
        }
        return try {
            // 13.x API 中 Shizuku.newProcess 为 private static，通过反射调用以 shell 身份启动子进程
            val clazz = Class.forName("rikka.shizuku.Shizuku")
            val newProcess = clazz.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            newProcess.isAccessible = true
            val process = newProcess.invoke(null, arguments, null, null) as java.lang.Process
            // 先带超时等待：若进程卡死，readText() 也会永久阻塞，所以不能在等待前读流。
            // 这些命令输出量小，不会填满管道缓冲区导致 waitFor 死锁。
            if (!waitForExit(process, timeoutSeconds)) {
                process.destroy()
                NexioLog.e(TAG, "execAsShell timeout after ${timeoutSeconds}s: ${arguments.joinToString(" ")}")
                Pair(-1, AndroidMiscStr.execError())
            } else {
                val output = StringBuilder()
                process.inputStream.bufferedReader().use { output.append(it.readText()) }
                process.errorStream.bufferedReader().use { output.append(it.readText()) }
                Pair(process.exitValue(), output.toString().trim())
            }
        } catch (e: Exception) {
            NexioLog.e(TAG, "execAsShell failed", e)
            Pair(-1, e.message ?: AndroidMiscStr.execError())
        }
    }

    /**
     * 通过 Shizuku 静默安装 APK（等效 ADB 的 pm install）。
     * 采用 stdin 流式传入安装包，避免 shell 无法读取 App 私有目录的问题。
     *
     * 结果以包管理器里的实际版本兜底：自更新时系统会在安装提交后立刻杀本进程，
     * pm 的退出码 / 输出可能拿不到，不能据此判定失败而回退系统安装器（那会因已是最新版本报安装失败）。
     */
    fun silentInstallApk(context: Context, apkPath: String): Pair<Boolean, String> {
        if (!isShizukuRunning() || !checkSelfPermission()) {
            return Pair(false, AndroidMiscStr.shizukuUnavailable())
        }
        val file = File(apkPath)
        if (!file.exists()) return Pair(false, AndroidMiscStr.apkNotFoundN(apkPath))
        return try {
            // 13.x API 中 Shizuku.newProcess 为 private static，通过反射以 shell 身份启动 pm install
            val clazz = Class.forName("rikka.shizuku.Shizuku")
            val newProcess = clazz.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            newProcess.isAccessible = true
            val process = newProcess.invoke(
                null,
                arrayOf("pm", "install", "-r", "-S", file.length().toString()),
                null,
                null
            ) as java.lang.Process

            // 把 APK 字节流写到 pm 的 stdin
            process.outputStream.use { out ->
                file.inputStream().use { it.copyTo(out) }
            }
            // 先带超时等待再读流：进程卡死时 readText() 同样会永久阻塞。
            // pm install 输出量小，不会填满管道缓冲区导致 waitFor 死锁。
            if (!waitForExit(process, PROCESS_WAIT_TIMEOUT_SECONDS)) {
                process.destroy()
                NexioLog.e(TAG, "silentInstallApk timeout after ${PROCESS_WAIT_TIMEOUT_SECONDS}s")
                return Pair(false, AndroidMiscStr.execError())
            }
            val output = StringBuilder()
            process.inputStream.bufferedReader().use { output.append(it.readText()) }
            process.errorStream.bufferedReader().use { output.append(it.readText()) }
            val exit = process.exitValue()
            val ok = (exit == 0 && output.contains("Success", ignoreCase = true)) ||
                isApkVersionInstalled(context, file)
            return Pair(
                ok,
                if (ok) AndroidMiscStr.silentInstallSuccess() else "exit=$exit, ${output.take(300)}"
            )
        } catch (e: Exception) {
            NexioLog.e(TAG, "silentInstallApk failed", e)
            if (isApkVersionInstalled(context, file)) {
                NexioLog.w(TAG, "silentInstallApk reported error but package is already updated: ${e.message}")
                Pair(true, AndroidMiscStr.silentInstallSuccess())
            } else {
                Pair(false, e.message ?: AndroidMiscStr.execError())
            }
        }
    }

    /** 已安装版本号是否已达到 [apkFile] 的版本（判定静默安装是否真的落地）。 */
    private fun isApkVersionInstalled(context: Context, apkFile: File): Boolean = try {
        val pm = context.packageManager
        val installed = pm.getPackageInfo(context.packageName, 0)
        val archive = pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
        archive != null &&
            archive.packageName == context.packageName &&
            ApiCompat.longVersionCode(installed) >= ApiCompat.longVersionCode(archive)
    } catch (_: Exception) {
        false
    }

    fun addBinderDeadListener(listener: Shizuku.OnBinderDeadListener) {
        Shizuku.addBinderDeadListener(listener)
    }

    fun removeBinderDeadListener(listener: Shizuku.OnBinderDeadListener) {
        Shizuku.removeBinderDeadListener(listener)
    }
}