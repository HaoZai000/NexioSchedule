package com.haooz.chedule.wearable

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.bluetooth.le.BluetoothLeScanner
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import com.haooz.chedule.data.platform.NexioLog
import com.haooz.chedule.data.repo.CourseRepository
import com.haooz.chedule.data.util.ignoreFailure
import com.haooz.chedule.i18n.L
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.ByteBuffer
import java.util.UUID

/** 扫描到的手表设备 */
data class WatchDevice(val name: String, val address: String)

/**
 * 手机侧蓝牙发送端（BLE 中心设备），与手表端 [com.haooz.chedule.sync.BleScheduleServer] 对应。
 *
 * 手表广播并提供 GATT 服务，手机扫描、连接并把整表分片写入；导出入口在手机设置页，用户先选附近手表。
 * 数据格式：4 字节大端总长度 + 整表 JSON，按协商 MTU 分片写入同一特征，手表累计足够长度后解析落盘。
 * 用 WRITE_TYPE_DEFAULT（带响应）而非 NO_RESPONSE：整表约 70 片需要流控，否则手表 GATT 缓冲会被打满而丢片。
 */
@SuppressLint("MissingPermission")
class BleScheduleSender(private val context: Context) {

    companion object {
        private const val TAG = "BleScheduleSender"

        /** 与手表端 BleScheduleServer 保持一致 */
        val SERVICE_UUID: UUID = UUID.fromString("0000ab10-0000-1000-8000-00805f9b34fb")
        val CHAR_UUID: UUID = UUID.fromString("0000ab11-0000-1000-8000-00805f9b34fb")

        private const val REQUEST_MTU = 512
        private const val MIN_MTU = 23
        private const val CONNECT_TIMEOUT_MS = 15_000L
        private const val OP_TIMEOUT_MS = 8_000L

        /** 扫描需要的运行时权限：S 起是 BLUETOOTH_SCAN/CONNECT，之前靠定位权限才能扫 */
        fun requiredPermissions(): Array<String> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT,
                )
            } else {
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
            }

        fun hasPermissions(context: Context): Boolean =
            requiredPermissions().all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
    }

    private val appContext = context.applicationContext
    private var scanner: BluetoothLeScanner? = null
    private var scanCallback: ScanCallback? = null

    private fun adapter(): BluetoothAdapter? =
        (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    /**
     * 扫描广播了 Nexio 服务 UUID 的设备，[timeoutMs] 后返回结果。
     *
     * 不做「扫到就返回」：多块手表/同名设备时让用户自己选，比自动连第一个可靠。
     */
    suspend fun scan(timeoutMs: Long = 8_000L): List<WatchDevice> = withContext(Dispatchers.IO) {
        val bt = adapter() ?: throw IllegalStateException(L("此设备不支持蓝牙", "Bluetooth is not supported on this device", "此裝置不支援藍牙", "此裝置不支援藍牙", "このデバイスは Bluetooth に対応していません")())
        if (!bt.isEnabled) throw IllegalStateException(L("请先打开手机蓝牙", "Turn on Bluetooth on your phone first", "請先開啟手機藍牙", "請先開啟手機藍牙", "まずスマートフォンの Bluetooth をオンにしてください")())
        val le = bt.bluetoothLeScanner ?: throw IllegalStateException(L("蓝牙扫描不可用", "Bluetooth scanning is unavailable", "藍牙掃描不可用", "藍牙掃描不可用", "Bluetoothスキャンが利用できません")())

        val found = LinkedHashMap<String, WatchDevice>()
        val finished = CompletableDeferred<Unit>()
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device ?: return
                val name = runCatching { device.name }.getOrNull().orEmpty()
                found[device.address] = WatchDevice(
                    name = name.ifBlank { device.address },
                    address = device.address,
                )
            }

            override fun onScanFailed(errorCode: Int) {
                NexioLog.w(TAG, "scan failed: $errorCode")
                finished.complete(Unit)
            }
        }

        scanner = le
        scanCallback = callback
        try {
            val filters = listOf(
                ScanFilter.Builder().setServiceUuid(ParcelUuid(SERVICE_UUID)).build()
            )
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            le.startScan(filters, settings, callback)
            withTimeoutOrNull(timeoutMs) { finished.await() }
        } finally {
            ignoreFailure { le.stopScan(callback) }
            scanner = null
            scanCallback = null
        }
        found.values.sortedBy { it.name }
    }

    /** 取消进行中的扫描（用户关掉面板时调用） */
    fun stopScan() {
        val cb = scanCallback ?: return
        ignoreFailure { scanner?.stopScan(cb) }
        scanCallback = null
        scanner = null
    }

    /**
     * 连上 [device] 并把整表推过去。
     *
     * 失败会带回可读原因：连不上（超时/被拒）、找不到特征、写入中断。
     */
    suspend fun send(device: WatchDevice, scheduleName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val repo = CourseRepository.getInstance()
                val json = WatchPayload.buildFullJson(repo, appContext, scheduleName)
                val bytes = json.toByteArray(Charsets.UTF_8)
                if (bytes.isEmpty() || json.length <= 2) {
                    throw IllegalStateException(L("课表为空，无法导出", "The schedule is empty and cannot be exported", "課程表為空，無法匯出", "課程表為空，無法匯出", "時間割が空のためエクスポートできません")())
                }
                NexioLog.i(TAG, "payload ${bytes.size}B -> ${device.address}")
                writeFramed(device, bytes)
            }
        }

    /** 首片带 4 字节长度头，其余裸写；写完断开 */
    @Suppress("DEPRECATION")
    private suspend fun writeFramed(device: WatchDevice, bytes: ByteArray) {
        val bt = adapter() ?: throw IllegalStateException(L("此设备不支持蓝牙", "Bluetooth is not supported on this device", "此裝置不支援藍牙", "此裝置不支援藍牙", "このデバイスは Bluetooth に対応していません")())
        val remote = runCatching { bt.getRemoteDevice(device.address) }.getOrNull()
            ?: throw IllegalStateException(L("设备地址无效", "Invalid device address", "裝置地址無效", "裝置地址無效", "デバイスアドレスが無効です")())

        val connected = CompletableDeferred<Boolean>()
        val mtuReady = CompletableDeferred<Int>()
        val servicesReady = CompletableDeferred<Boolean>()
        var written = CompletableDeferred<Boolean>()

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED &&
                    status == BluetoothGatt.GATT_SUCCESS
                ) {
                    connected.complete(true)
                    ignoreFailure { gatt.requestMtu(REQUEST_MTU) }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    connected.complete(false)
                    if (!mtuReady.isCompleted) mtuReady.complete(MIN_MTU)
                    if (!servicesReady.isCompleted) servicesReady.complete(false)
                    if (!written.isCompleted) written.complete(false)
                }
            }

            override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
                // 协商失败就退回默认 MTU，仍然可以按 20 字节分片慢慢写
                mtuReady.complete(if (status == BluetoothGatt.GATT_SUCCESS) mtu else MIN_MTU)
                ignoreFailure { gatt.discoverServices() }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                servicesReady.complete(status == BluetoothGatt.GATT_SUCCESS)
            }

            override fun onCharacteristicWrite(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int,
            ) {
                written.complete(status == BluetoothGatt.GATT_SUCCESS)
            }

            @Deprecated("API 33 起由带 value 的重载替代，仍需实现以兼容低版本")
            override fun onDescriptorWrite(
                gatt: BluetoothGatt,
                descriptor: BluetoothGattDescriptor,
                status: Int,
            ) = Unit
        }

        // 必须显式指定 LE 传输：默认传输在部分机型（OPPO Watch X2 实测）会先尝试
        // 经典蓝牙 BR/EDR 链路，导致 GATT 连接一直超时；TRANSPORT_LE 直连低功耗链路。
        val gatt = remote.connectGatt(appContext, false, callback, BluetoothDevice.TRANSPORT_LE)
            ?: throw IllegalStateException(L("无法建立 GATT 连接", "Could not establish a GATT connection", "無法建立 GATT 連線", "無法建立 GATT 連接", "GATT 接続を確立できませんでした")())

        try {
            val ok = withTimeoutOrNull(CONNECT_TIMEOUT_MS) { connected.await() } ?: false
            if (!ok) throw IllegalStateException(
                L("连接手表超时，请确认手表端已打开 Nexio 并停在首页", "Timed out connecting to the watch. Make sure Nexio is open on the watch and on its home screen", "連線手錶逾時，請確認手錶端已開啟 Nexio 並停在首頁", "連接手錶超時，請確認手錶端已開啟 Nexio 並停留主頁", "時計への接続がタイムアウトしました。時計で Nexio を開き、ホーム画面に表示されていることを確認してください")()
            )

            val mtu = withTimeoutOrNull(OP_TIMEOUT_MS) { mtuReady.await() } ?: MIN_MTU
            val discovered = withTimeoutOrNull(OP_TIMEOUT_MS) { servicesReady.await() } ?: false
            if (!discovered) throw IllegalStateException(L("未发现手表的课表服务", "No schedule service found on the watch", "未發現手錶的課表服務", "未發現手錶的課表服務", "時計に時間割サービスが見つかりませんでした")())

            val service = gatt.getService(SERVICE_UUID)
                ?: throw IllegalStateException(
                    L("手表未提供课表服务，请确认手表端版本", "The watch did not provide a schedule service. Check the watch app version", "手錶未提供課表服務，請確認手錶端版本", "手錶未提供課表服務，請確認手錶端版本", "時計が時間割サービスを提供していません。時計側のバージョンを確認してください")()
                )
            val characteristic = service.getCharacteristic(CHAR_UUID)
                ?: throw IllegalStateException(L("手表未提供课表特征", "The watch did not provide the schedule characteristic", "手錶未提供課程表特徵", "手錶未提供課程表特徵", "時計から時間割のキャラクタリスティックが提供されていません")())

            val framed = ByteBuffer.allocate(bytes.size + 4)
                .putInt(bytes.size)
                .put(bytes)
                .array()

            // GATT 单次写入上限为 GATT_MAX_ATTR_LEN(512)，MTU 517 时 mtu-3=514 会被系统拒绝
            val chunkSize = minOf(mtu - 3, 512).coerceAtLeast(20)
            var offset = 0
            var index = 0
            while (offset < framed.size) {
                val len = minOf(chunkSize, framed.size - offset)
                val chunk = framed.copyOfRange(offset, offset + len)

                written = CompletableDeferred()
                val queued = runCatching {
                    @Suppress("DEPRECATION")
                    characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                    @Suppress("DEPRECATION")
                    characteristic.value = chunk
                    @Suppress("DEPRECATION")
                    gatt.writeCharacteristic(characteristic)
                }.getOrDefault(false)
                if (!queued) throw IllegalStateException(
                    L("写入被系统拒绝（第 %d 片）", "Write rejected by the system (chunk %d)", "寫入被系統拒絕（第 %d 片）", "寫入被系統拒絕（第 %d 片）", "システムによって書き込みが拒否されました（%d 番目のチャンク）")(index + 1)
                )

                val chunkOk = withTimeoutOrNull(OP_TIMEOUT_MS) { written.await() } ?: false
                if (!chunkOk) throw IllegalStateException(
                    L("传输中断（第 %d 片）", "Transfer interrupted (chunk %d)", "傳輸中斷（第 %d 片）", "傳輸中斷（第 %d 片）", "転送が中断されました（チャンク %d）")(index + 1)
                )

                offset += len
                index++
            }
            NexioLog.i(TAG, "sent ${framed.size}B in $index chunks (mtu=$mtu)")
        } finally {
            ignoreFailure { gatt.disconnect() }
            ignoreFailure { gatt.close() }
        }
    }
}
