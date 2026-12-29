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
    private var openedPort: UsbSerialPort? = null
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
            text = "آزمایش اتصال پروگرامر Hattel"
            textSize = 22f
            gravity = Gravity.CENTER
        }
        output = TextView(this).apply { textSize = 15f; setTextIsSelectable(true) }
        val scan = Button(this).apply { text = "جست‌وجوی USB"; setOnClickListener { scanDevices() } }
        val close = Button(this).apply { text = "قطع اتصال"; setOnClickListener { closePort(); log("پورت بسته شد.") } }
        root.addView(title)
        root.addView(scan)
        root.addView(close)
        val scroll = ScrollView(this)
        scroll.addView(output)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        registerReceiver(permissionReceiver, IntentFilter(permissionAction))
        log("کابل OTG و پروگرامر را وصل کنید، سپس جست‌وجوی USB را بزنید.")
    }

    private fun scanDevices() {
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
            // V103 binary disassembly confirms 500000 baud, 8 data bits, no parity, 1 stop bit.
            // Setting UART parameters is not a programmer command and sends no protocol bytes.
            port.setParameters(500000, UsbSerialPort.DATABITS_8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
            openedPort = port
            log("اتصال USB/سریال برقرار شد.\\nVID: %04X  PID: %04X\\nتنظیم سریال: 500000 baud، 8N1\\nپورت آماده است؛ هنوز هیچ فرمانی به پروگرامر ارسال نشده است.".format(device.vendorId, device.productId))
        } catch (e: Exception) {
            closePort()
            log("خطا در اتصال: ${e.message}")
        }
    }

    private fun closePort() {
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
