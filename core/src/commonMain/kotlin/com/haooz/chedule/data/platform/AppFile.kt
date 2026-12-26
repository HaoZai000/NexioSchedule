package com.haooz.chedule.data.platform

/**
 * 应用私有目录的文件/目录句柄，仅抽象项目实际用到能力（拼接/存在性/读/写/建目录）。
 * `java.io.File` 在 Kotlin/Native 与 JS 上不存在，故必须抽象。
 */
interface AppFile {
    /** 完整路径，仅用于日志与调试；不保证跨平台格式一致。 */
    val path: String

    fun exists(): Boolean

    fun readBytes(): ByteArray

    /** 按 UTF-8 读取文本。 */
    fun readText(): String = readBytes().decodeToString()

    /** 覆盖写入。**会自动创建缺失的父目录**（调用方不必再手动 mkdirs）。 */
    fun writeBytes(bytes: ByteArray)

    /** iOS 的 writeBytes 已为原子写入，JVM 需要显式使用同目录临时文件。 */
    fun replaceBytes(bytes: ByteArray) = writeBytes(bytes)

    /** 把本路径当作目录创建（含父级）。 */
    fun mkdirs()

    /** 删除本文件（不存在时返回 false，不抛）。 */
    fun delete(): Boolean = false

    /** 解析相对子路径（以 `/` 分隔）。 */
    fun resolve(relative: String): AppFile
}

/** 应用文件系统入口：平台实现启动时注入；须先 [init] 再用 [root]/[readAsset]，否则抛异常。 */
object AppFiles {
    private var rootFile: AppFile? = null
    private var assetReader: ((String) -> ByteArray)? = null

    /** 是否已初始化。 */
    val isReady: Boolean get() = rootFile != null

    /** 桌面端和离线测试可以只注入文件目录，不提供安装包资源。 */
    internal val hasAssetReader: Boolean get() = assetReader != null

    /**
     * @param root 应用私有目录（Android 传 `context.filesDir`）
     * @param readAsset 读取打包进安装包的资源（Android 传 `context.assets`）。
     *   读取失败时抛异常，由调用方决定如何降级。
     */
    fun init(root: AppFile, readAsset: ((String) -> ByteArray)? = null) {
        rootFile = root
        assetReader = readAsset
    }

    /** 应用私有目录根。 */
    val root: AppFile
        get() = rootFile ?: error(
            "AppFiles 未初始化：请在 Application.onCreate() 中调用 AppFiles.init(filesDir, assets)"
        )

    /** 读取内置资源；未注入读取器时抛异常（调用方通常已有 try/catch 降级）。 */
    fun readAsset(path: String): ByteArray =
        (assetReader ?: error("AppFiles 未注入 readAsset，无法读取内置资源: $path")).invoke(path)
}
