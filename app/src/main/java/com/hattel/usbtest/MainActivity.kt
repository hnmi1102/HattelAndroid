package com.hattel.usbtest

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber

class MainActivity : Activity() {
    private lateinit var usbManager: UsbManager
    private lateinit var output: TextView
    private lateinit var scanButton: Button
    private lateinit var closeButton: Button
    private lateinit var statusButton: Button
    private var openedPort: UsbSerialPort? = null
    @Volatile private var checkingController = false
    private val permissionAction by lazy { "$packageName.USB_PERMISSION" }

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != permissionAction) return
            val device = intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE)
            if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false) && device != null) {
                connect(device)
            } else log("مجوز USB داده نشد.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        usbManager = getSystemService(Context.USB_SERVICE) as UsbManager
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }
        val title = TextView(this).apply {
            text = "ابزار ارتباطی پروگرامر Hattel"
            textSize = 22f
            gravity = Gravity.CENTER
        }
        output = TextView(this).apply { textSize = 15f; setTextIsSelectable(true) }
        scanButton = Button(this).apply {
            text = "جست‌وجوی USB"
            setOnClickListener { scanDevices() }
        }
        closeButton = Button(this).apply {
            text = "قطع اتصال"
            setOnClickListener {
                closePort()
                log("پورت بسته شد.")
            }
        }
        statusButton = Button(this).apply {
            text = "بررسی ارتباط کنترلر (بدون پروگرام)"
            isEnabled = false
            setOnClickListener { checkController() }
        }
        val timerCategory = TextView(this).apply {
            text = "دسته قطعات: آی‌سی‌های تایمر"
            textSize = 18f
            setPadding(0, 20, 0, 4)
        }
        val ne555Entry = TextView(this).apply {
            text = "NE555P — تایمر 555، بسته‌بندی DIP-8\nوضعیت: به فهرست قطعات اضافه شد؛ تست و تشخیص سخت‌افزاری هنوز فعال نشده است."
            textSize = 15f
            setPadding(8, 8, 8, 16)
        }
        root.addView(title)
        root.addView(scanButton)
        root.addView(closeButton)
        root.addView(statusButton)
        root.addView(timerCategory)
        root.addView(ne555Entry)
        val ne555Calculator = TextView(this).apply {
            text = "محاسبه‌گر مدار آزمایش NE555 (آزمایشی، بدون اتصال به پروگرامر)\\n" +
                "مقادیر نمونه: RA=10kΩ، RB=47kΩ، C=100µF\\n" +
                "زمان خروجی HIGH: 3.95 ثانیه\\n" +
                "زمان خروجی LOW: 3.26 ثانیه\\n" +
                "دوره: 7.21 ثانیه | فرکانس: حدود 0.139Hz\\n" +
                "این فقط محاسبه نظری است؛ نتیجه سلامت آی‌سی را تأیید نمی‌کند."
            textSize = 14f
            setPadding(8, 8, 8, 16)
        }
        root.addView(ne555Calculator)
        val scroll = ScrollView(this)
        scroll.addView(output)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        registerReceiver(permissionReceiver, IntentFilter(permissionAction))
        log("کابل OTG و پروگرامر را وصل کنید، سپس جست‌وجوی USB را بزنید.\nپس از اتصال می‌توانید وضعیت خود کنترلر Hattel را بررسی کنید؛ این تست به آی‌سی داخل سوکت فرمان پروگرام نمی‌دهد.")
    }

    private fun scanDevices() {
        if (checkingController) return
        closePort()
        val devices = usbManager.deviceList.values
        if (devices.isEmpty()) {
            log("هیچ دستگاه USB پیدا نشد. OTG، کابل و اجازه اتصال گوشی را بررسی کنید.")
            return
        }
        val drivers = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)
        val text = StringBuilder("دستگاه‌های USB پیدا شده: ${devices.size}\n")
        devices.forEach { d ->
            text.append("\nنام: ${d.deviceName}\nVID: %04X  PID: %04X\n".format(d.vendorId, d.productId))
        }
        text.append("\nمبدل‌های سریال شناخته‌شده: ${drivers.size}")
        log(text.toString())
        val driver = drivers.firstOrNull()
        if (driver == null) {
            log("درایور سریال سازگار پیدا نشد. هیچ فرمانی ارسال نشده است.")
            return
        }
        val device = driver.device
        if (usbManager.hasPermission(device)) connect(device)
        else {
            val pi = PendingIntent.getBroadcast(this, 0, Intent(permissionAction).setPackage(packageName), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            usbManager.requestPermission(device, pi)
            log("درخواست اجازه USB نمایش داده شد؛ آن را تأیید کنید.")
        }
    }

    private fun connect(device: UsbDevice) {
        try {
            val driver = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager).firstOrNull { it.device.deviceId == device.deviceId }
                ?: throw IllegalStateException("درایور سریال پیدا نشد")
            val connection = usbManager.openDevice(device) ?: throw IllegalStateException("باز کردن دستگاه ناموفق بود")
            val port = driver.ports.firstOrNull() ?: throw IllegalStateException("پورت سریال وجود ندارد")
            port.open(connection)
            openedPort = port
            // V101 and V103 disassembly confirm 500000 baud, 8N1 on the serial path.
            port.setParameters(500000, UsbSerialPort.DATABITS_8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
            statusButton.isEnabled = true
            log("اتصال USB/سریال برقرار شد.\nVID: %04X  PID: %04X\nتنظیم سریال: 500000 baud، 8N1\nبرای آزمایش ارتباط خود کنترلر، دکمهٔ «بررسی ارتباط کنترلر» را بزنید. این آزمایش آی‌سی هدف را پاک یا پروگرام نمی‌کند.".format(device.vendorId, device.productId))
        } catch (e: Exception) {
            closePort()
            log("خطا در اتصال: ${e.message}")
        }
    }

    private fun checkController() {
        val port = openedPort
        if (port == null || checkingController) return

        checkingController = true
        scanButton.isEnabled = false
        closeButton.isEnabled = false
        statusButton.isEnabled = false
        log("در حال بررسی کنترلر Hattel...\nفقط فرمان‌های وضعیت/خروجی LED ارسال می‌شوند؛ هیچ دستور AVR یا عملیات حافظه اجرا نمی‌شود.")

        Thread({
            var status: Int? = null
            var failure: String? = null
            try {
                val transport = HattelSerialTransport(object : HattelBytePort {
                    override fun write(data: ByteArray, timeoutMs: Int) {
                        port.write(data, timeoutMs)
                    }

                    override fun read(buffer: ByteArray, timeoutMs: Int): Int {
                        return port.read(buffer, timeoutMs)
                    }
                })
                status = transport.checkControllerStatus()
            } catch (e: Exception) {
                failure = e.message ?: e.javaClass.simpleName
            }

            runOnUiThread {
                checkingController = false
                scanButton.isEnabled = true
                closeButton.isEnabled = openedPort != null
                statusButton.isEnabled = openedPort != null

                when {
                    failure != null -> log("بررسی کنترلر ناموفق بود: $failure\nاتصال USB باز است، اما پاسخ معتبر دریافت نشد. فعلاً هیچ فرمان پروگرام یا پاک‌کردن ارسال نشده است.")
                    status == 0x0B -> log("پاسخ کنترلر معتبر است: 0x0B\nکنترلر Hattel در وضعیت مورد انتظار V101/V103 پاسخ داد.\nتوجه: این نتیجه فقط ارتباط با خود کنترلر را تأیید می‌کند؛ هنوز آی‌سی هدف شناسایی یا پروگرام نشده است.")
                    else -> log("کنترلر پاسخ داد، اما مقدار آن مورد انتظار نیست: 0x%02X\nپروتکل یا وضعیت firmware باید بیشتر بررسی شود. هیچ فرمان AVR، پاک‌کردن یا نوشتن ارسال نشده است.".format(status ?: -1))
                }
            }
        }, "hattel-controller-check").start()
    }

    private fun closePort() {
        statusButton.isEnabled = false
        try { openedPort?.close() } catch (_: Exception) {}
        openedPort = null
    }

    private fun log(message: String) { output.text = message }

    override fun onDestroy() {
        closePort()
        try { unregisterReceiver(permissionReceiver) } catch (_: Exception) {}
        super.onDestroy()
    }
}
