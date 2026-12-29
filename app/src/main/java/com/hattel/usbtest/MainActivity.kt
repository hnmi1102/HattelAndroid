package com.hattel.usbtest

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber

class MainActivity : Activity() {
    companion object {
        private const val REQUEST_HEX_FILE = 4107
    }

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
            setPadding(20, 20, 20, 28)
            setBackgroundColor(Color.rgb(243, 246, 250))
        }
        val title = TextView(this).apply {
            text = "HATTEL POCKET"
            textSize = 25f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(12, 24, 12, 4)
        }
        val subtitle = TextView(this).apply {
            text = "مرکز شناسایی و برنامه‌ریزی میکروکنترلرها"
            textSize = 15f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.rgb(219, 231, 248))
            gravity = Gravity.CENTER
            setPadding(12, 0, 12, 20)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(20, 38, 61), Color.rgb(37, 99, 235))
            ).apply { cornerRadius = 28f }
            addView(title)
            addView(subtitle)
        }
        output = TextView(this).apply { textSize = 15f; setTextIsSelectable(true) }
        scanButton = Button(this).apply {
            text = "جست‌وجوی پروگرامر USB"
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            backgroundTintList = ColorStateList.valueOf(Color.rgb(37, 99, 235))
            setTextColor(Color.WHITE)
            setOnClickListener { scanDevices() }
        }
        closeButton = Button(this).apply {
            text = "قطع اتصال"
            isAllCaps = false
            textSize = 14f
            setOnClickListener {
                closePort()
                log("پورت بسته شد.")
            }
        }
        statusButton = Button(this).apply {
            text = "بررسی ارتباط کنترلر (بدون پروگرام)"
            isAllCaps = false
            textSize = 14f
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
        root.addView(header, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18 })
        root.addView(scanButton, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 6 })
        root.addView(closeButton, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 6 })
        root.addView(statusButton, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 16 })

        val hexButton = Button(this).apply {
            text = "انتخاب و اعتبارسنجی فایل Firmware (Intel HEX)"
            isAllCaps = false
            textSize = 14f
            setOnClickListener {
                val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                }
                startActivityForResult(picker, REQUEST_HEX_FILE)
            }
        }
        root.addView(hexButton, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 16 })

        val catalogueCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 16, 18, 16)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 22f
                setStroke(1, Color.rgb(226, 232, 240))
            }
        }
        val catalogueHeading = TextView(this).apply {
            text = "خانواده‌های میکروکنترلر"
            textSize = 19f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.rgb(23, 43, 77))
            setPadding(0, 0, 0, 8)
        }
        catalogueCard.addView(catalogueHeading)
        MicrocontrollerCatalog.targets.forEach { target ->
            val item = TextView(this).apply {
                text = "${target.family}\nمدل‌ها: ${target.models}\nرابط: ${target.interfaceName}\nقابلیت‌ها: ${target.operations}\nوضعیت اپ: ${target.status}"
                textSize = 13.5f
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                setTextColor(Color.rgb(51, 65, 85))
                setPadding(0, 10, 0, 12)
            }
            catalogueCard.addView(item)
            val divider = android.view.View(this).apply {
                setBackgroundColor(Color.rgb(226, 232, 240))
            }
            catalogueCard.addView(divider, LinearLayout.LayoutParams(-1, 1))
        }
        root.addView(catalogueCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 })

        val signaturesCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 16, 18, 16)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 22f
                setStroke(1, Color.rgb(226, 232, 240))
            }
        }
        val signaturesHeading = TextView(this).apply {
            text = "پایگاه شناسه و حافظه AVR"
            textSize = 18f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.rgb(23, 43, 77))
        }
        signaturesCard.addView(signaturesHeading)
        val signaturesNote = TextView(this).apply {
            text = "جدول مرجع نرم‌افزاری؛ تا قبل از خواندن Signature از خود تراشه، مدل واقعی تأییدشده محسوب نمی‌شود."
            textSize = 12f
            setTextColor(Color.rgb(100, 116, 139))
            setPadding(0, 4, 0, 10)
        }
        signaturesCard.addView(signaturesNote)
        fun memoryLabel(bytes: Int?): String = bytes?.let {
            if (it >= 1024 && it % 1024 == 0) "${it / 1024} KB" else "${it} B"
        } ?: "نامشخص"
        MicrocontrollerCatalog.commonAvrSignatures.forEach { signature ->
            val details = TextView(this).apply {
                text = "${signature.model}  ·  ${signature.bytes}\nFlash: ${memoryLabel(signature.flashBytes)}  |  EEPROM: ${memoryLabel(signature.eepromBytes)}  |  SRAM: ${memoryLabel(signature.sramBytes)}\nصفحه Flash: ${memoryLabel(signature.flashPageBytes)}  |  صفحه EEPROM: ${memoryLabel(signature.eepromPageBytes)}"
                textSize = 12.5f
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                setTextColor(Color.rgb(51, 65, 85))
                setPadding(0, 8, 0, 8)
            }
            signaturesCard.addView(details)
            signaturesCard.addView(android.view.View(this).apply {
                setBackgroundColor(Color.rgb(226, 232, 240))
            }, LinearLayout.LayoutParams(-1, 1))
        }
        root.addView(signaturesCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 })

        val legacyCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 16, 18, 16)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 22f
                setStroke(1, Color.rgb(226, 232, 240))
            }
        }
        legacyCard.addView(TextView(this).apply {
            text = "پایگاه حافظه 8051 سریال"
            textSize = 18f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.rgb(23, 43, 77))
        })
        legacyCard.addView(TextView(this).apply {
            text = "مشخصات حافظه از دیتاشیت؛ هنوز شناسایی واقعی یا برنامه‌ریزی این تراشه‌ها در اپ فعال نیست."
            textSize = 12f
            setTextColor(Color.rgb(100, 116, 139))
            setPadding(0, 4, 0, 8)
        })
        Legacy8051Catalog.devices.forEach { device ->
            legacyCard.addView(TextView(this).apply {
                text = "${device.model}  ·  Flash: ${memoryLabel(device.flashBytes)}  ·  RAM داخلی: ${device.internalRamBytes} B  ·  EEPROM داخلی: ندارد"
                textSize = 13f
                setTextColor(Color.rgb(51, 65, 85))
                setPadding(0, 7, 0, 7)
            })
        }
        root.addView(legacyCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18 })
        root.addView(timerCategory)
        root.addView(ne555Entry)
        val calculatorTitle = TextView(this).apply {
            text = "محاسبه‌گر مدار astable برای NE555 (فقط محاسبه، بدون اتصال سخت‌افزاری)"
            textSize = 16f
            setPadding(8, 12, 8, 4)
        }
        fun numericField(hintText: String, initial: String): EditText =
            EditText(this).apply {
                hint = hintText
                setText(initial)
                inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                setSingleLine(true)
            }
        val raField = numericField("RA بر حسب کیلو‌اهم", "10")
        val rbField = numericField("RB بر حسب کیلو‌اهم", "47")
        val capField = numericField("C بر حسب میکروفاراد", "100")
        val calculateButton = Button(this).apply { text = "محاسبه زمان و فرکانس NE555" }
        val calculationResult = TextView(this).apply {
            text = "مقادیر نمونه: RA=10kΩ، RB=47kΩ، C=100µF"
            textSize = 14f
            setPadding(8, 4, 8, 16)
        }
        calculateButton.setOnClickListener {
            try {
                val ra = raField.text.toString().trim().toDouble() * 1_000.0
                val rb = rbField.text.toString().trim().toDouble() * 1_000.0
                val cap = capField.text.toString().trim().toDouble() * 1e-6
                val result = Ne555AstableCalculator.calculate(ra, rb, cap)
                calculationResult.text = "HIGH: %.3f s | LOW: %.3f s\nدوره: %.3f s | فرکانس: %.5f Hz\nچرخه کاری HIGH: %.1f%%\nاین محاسبه نظری است و سلامت آی‌سی را تأیید نمی‌کند.".format(result.highSeconds, result.lowSeconds, result.periodSeconds, result.frequencyHz, result.outputHighDutyCycle * 100.0)
            } catch (_: Exception) {
                calculationResult.text = "ورودی نامعتبر است؛ هر سه مقدار باید عددی و بزرگ‌تر از صفر باشند."
            }
        }
        root.addView(calculatorTitle)
        root.addView(raField)
        root.addView(rbField)
        root.addView(capField)
        root.addView(calculateButton)
        root.addView(calculationResult)
        val logCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 18f
                setStroke(1, Color.rgb(226, 232, 240))
            }
        }
        val logTitle = TextView(this).apply {
            text = "گزارش ارتباط و عملیات"
            textSize = 16f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.rgb(23, 43, 77))
            setPadding(0, 0, 0, 8)
        }
        output.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        output.setTextColor(Color.rgb(51, 65, 85))
        logCard.addView(logTitle)
        logCard.addView(output)
        root.addView(logCard, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14 })
        val page = ScrollView(this).apply {
            isFillViewport = true
            addView(root)
        }
        setContentView(page)
        registerReceiver(permissionReceiver, IntentFilter(permissionAction))
        log("کابل OTG و پروگرامر را وصل کنید، سپس جست‌وجوی USB را بزنید.\nپس از اتصال می‌توانید وضعیت خود کنترلر Hattel را بررسی کنید؛ این تست به آی‌سی داخل سوکت فرمان پروگرام نمی‌دهد.")
    }

    @Deprecated("Legacy activity result API used for compatibility with Activity base class")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_HEX_FILE || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val source = contentResolver.openInputStream(uri)?.use { IntelHexParser.readAscii(it) }
                ?: throw IllegalStateException("خواندن فایل انتخاب‌شده ممکن نشد")
            val image = IntelHexParser.parse(source)
            val low = image.lowestAddress?.let { "0x%08X".format(it) } ?: "—"
            val high = image.highestAddress?.let { "0x%08X".format(it) } ?: "—"
            log("فایل Intel HEX معتبر است.\nبایت‌های داده: ${image.byteCount}\nمحدوده آدرس: $low تا $high\nآدرس شروع خطی: ${image.startLinearAddress?.let { "0x%08X".format(it) } ?: "ثبت نشده"}\nاین فقط اعتبارسنجی فایل است؛ هنوز هیچ ارتباطی با تراشه یا عملیات نوشتن انجام نشده است.")
        } catch (e: Exception) {
            log("فایل Firmware رد شد: ${e.message ?: e.javaClass.simpleName}\nهیچ داده‌ای به پروگرامر یا میکروکنترلر ارسال نشده است.")
        }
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
