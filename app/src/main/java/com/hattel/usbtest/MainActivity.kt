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
import android.os.Build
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
            val device: UsbDevice? = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
            }
            if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false) && device != null) {
                connect(device)
            } else log("مجوز USB داده نشد.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        usbManager = getSystemService(Context.USB_SERVICE) as UsbManager

        val ink = Color.rgb(247, 247, 249)
        val panel = Color.rgb(255, 255, 255)
        val border = Color.rgb(230, 230, 235)
        val white = Color.rgb(25, 26, 32)
        val muted = Color.rgb(112, 114, 124)
        fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

        fun card(): LinearLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = GradientDrawable().apply {
                setColor(panel)
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), border)
            }
        }
        fun label(text: String, size: Float = 14f, color: Int = white, bold: Boolean = false): TextView =
            TextView(this).apply {
                this.text = text
                textSize = size
                setTextColor(color)
                typeface = Typeface.create(if (bold) "sans-serif-medium" else "sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
                setPadding(0, dp(4), 0, dp(6))
            }
        fun action(text: String, onClick: () -> Unit): Button = Button(this).apply {
            this.text = text
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(white)
            backgroundTintList = ColorStateList.valueOf(Color.rgb(241, 241, 244))
            minHeight = (52 * resources.displayMetrics.density).toInt()
            setOnClickListener { onClick() }
        }
        fun divider(): android.view.View = android.view.View(this).apply {
            setBackgroundColor(border)
        }

        output = TextView(this).apply {
            textSize = 13f
            setTextColor(white)
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextIsSelectable(true)
        }
        scanButton = action("جست‌وجوی پروگرامر USB") { scanDevices() }.apply {
            backgroundTintList = ColorStateList.valueOf(Color.rgb(235, 105, 35))
            setTextColor(Color.WHITE)
        }
        closeButton = action("قطع اتصال USB") {
            closePort()
            log("اتصال سریال بسته شد.")
        }
        statusButton = action("بررسی ارتباط کنترلر Hattel") { checkController() }.apply {
            isEnabled = false
            alpha = 0.45f
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ink)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(14))
            setBackgroundColor(ink)
        }
        val mark = android.widget.ImageView(this).apply {
            setImageResource(R.drawable.ic_hnmi)
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            background = GradientDrawable().apply {
                setColor(Color.rgb(242, 242, 245))
                cornerRadius = 16f
                setStroke(dp(1), border)
            }
            val p = (54 * resources.displayMetrics.density).toInt()
            layoutParams = LinearLayout.LayoutParams(p, p).apply { marginEnd = 14 }
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(label("HNMI", 26f, white, true))
        brand.addView(label("HARDWARE  ·  PROGRAMMER  ·  ANALYZER", 9.5f, muted, true))
        header.addView(mark)
        header.addView(brand)
        root.addView(header)

        val content = android.widget.FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        root.addView(content)

        fun scrollPage(builder: LinearLayout.() -> Unit): ScrollView {
            val body = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(10), dp(18), dp(22))
                builder()
            }
            return ScrollView(this).apply {
                isFillViewport = true
                addView(body)
            }
        }
        fun sectionCard(title: String, description: String): LinearLayout = card().apply {
            addView(label(title, 17f, white, true))
            addView(label(description, 12.5f, muted))
        }

        var refreshNavigation: ((String) -> Unit)? = null
        lateinit var showPage: (String) -> Unit
        showPage = { page ->
            refreshNavigation?.invoke(page)
            // These controls are shared across pages; detach them before rebuilding
            // the home view so navigating away and back cannot cause "already has a parent".
            listOf(scanButton, statusButton, closeButton, output).forEach { view ->
                (view.parent as? android.view.ViewGroup)?.removeView(view)
            }
            content.removeAllViews()
            val view = when (page) {
                "home" -> scrollPage {
                    addView(label("سلام، خوش آمدی 👋", 24f, white, true))
                    addView(label("میزکار هوشمند ابزارهای سخت‌افزاری تو", 13f, muted))
                    val search = EditText(this@MainActivity).apply {
                        hint = "جست‌وجوی ابزار، قطعه یا قابلیت..."
                        textSize = 14f
                        isSingleLine = true
                        setTextColor(white)
                        setHintTextColor(muted)
                        setPadding(dp(16), dp(8), dp(16), dp(8))
                        background = GradientDrawable().apply {
                            setColor(panel)
                            cornerRadius = dp(18).toFloat()
                            setStroke(1, border)
                        }
                        imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
                    }
                    val searchAction = action("جست‌وجو") {
                        val query = search.text.toString().trim().lowercase()
                        when {
                            query.contains("555") || query.contains("تایمر") -> showPage("ne555")
                            query.contains("avr") || query.contains("امگا") -> showPage("avr")
                            query.contains("8051") -> showPage("8051")
                            query.contains("قطعه") || query.contains("میکرو") -> showPage("parts")
                            query.contains("آزمایش") || query.contains("lab") -> showPage("lab")
                            query.contains("قابلیت") || query.contains("امکانات") -> showPage("features")
                            query.contains("hex") || query.contains("firmware") || query.contains("فریم") -> {
                                val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                    addCategory(Intent.CATEGORY_OPENABLE)
                                    type = "*/*"
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                startActivityForResult(picker, REQUEST_HEX_FILE)
                            }
                            else -> log("موردی با این عبارت پیدا نشد. از دسته‌بندی‌های پایین استفاده کن.")
                        }
                    }
                    addView(search, LinearLayout.LayoutParams(-1, (54 * resources.displayMetrics.density).toInt()).apply { topMargin = 16 })
                    addView(searchAction, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8; bottomMargin = 10 })
                    val prompt = card().apply {
                        setPadding(dp(20), dp(20), dp(20), dp(20))
                        addView(label("شروع سریع", 18f, white, true))
                        addView(label("ابزار مناسب را انتخاب کن و مستقیم وارد کار شو.", 12f, muted))
                        addView(action("بررسی Firmware · Intel HEX") {
                            val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                type = "*/*"
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            startActivityForResult(picker, REQUEST_HEX_FILE)
                        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12 })
                        addView(action("آزمایشگاه آفلاین · ATmega16") { showPage("lab") },
                            LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8 })
                    }
                    addView(prompt, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14; bottomMargin = 18 })
                    addView(label("دسترسی سریع", 16f, white, true))
                    val shortcuts = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        addView(action("کتابخانه قطعات") { showPage("parts") }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = 6 })
                        addView(action("آزمایشگاه") { showPage("lab") }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = 6 })
                    }
                    addView(shortcuts, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8; bottomMargin = 16 })
                    addView(label("اتصال سخت‌افزار", 16f, white, true))
                    addView(scanButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8; bottomMargin = 8 })
                    addView(statusButton, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 })
                    addView(closeButton, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 16 })
                    addView(label("گزارش و وضعیت", 16f, white, true))
                    val logCard = card()
                    logCard.addView(output)
                    addView(logCard, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8 })
                    addView(label("HNMI  ·  محیط مهندسی آفلاین و سخت‌افزاری", 10f, muted),
                        LinearLayout.LayoutParams(-1, -2).apply { topMargin = 18 })
                }
                "lab" -> scrollPage {
                    addView(label("آزمایشگاه آفلاین", 23f, white, true))
                    addView(label("بدون اتصال تراشه؛ برای توسعه و بررسی فایل‌ها و منطق نرم‌افزار.", 13f, muted))
                    addView(sectionCard("تراشهٔ مرجع: ATmega16", "Signature مرجع: 1E 94 03\nFlash: 16 KB  ·  EEPROM: 512 B  ·  SRAM: 1 KB\nصفحه Flash: 128 B\nاین اطلاعات پروفایل دیتاشیت است، نه تشخیص سخت‌افزاری."), LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14 })
                    addView(sectionCard("تست‌های خودکار", "Parser فایل HEX، کنترل checksum، آدرس‌ها، Signature plan و کدک بایت‌های پروتکل در CI آزمایش می‌شوند."), LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })
                    addView(sectionCard("شبیه‌سازی چه چیزی نیست؟", "این نسخه هنوز اجرای واقعی کد AVR یا شبیه‌سازی چرخه‌به‌چرخهٔ CPU را انجام نمی‌دهد. برای آن باید موتور شبیه‌ساز AVR به اپ اضافه و با آزمون‌های مستقل اعتبارسنجی شود."), LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })
                    addView(action("انتخاب Firmware برای بررسی ATmega16") {
                        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "*/*"
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        startActivityForResult(picker, REQUEST_HEX_FILE)
                    }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14 })
                    addView(action("بازگشت به خانه") { showPage("home") },
                        LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8 })
                }
                "parts" -> scrollPage {
                    addView(label("کتابخانه قطعات", 21f, white, true))
                    addView(label("خانواده‌ها را انتخاب کن تا مدل‌ها، حافظه، رابط و سطح پشتیبانی را جداگانه ببینی.", 13f, muted))
                    MicrocontrollerCatalog.targets.forEach { target ->
                        val item = sectionCard(target.family, "مدل‌ها: ${target.models}\nرابط: ${target.interfaceName}\nوضعیت: ${target.status}")
                        item.isClickable = true
                        item.setOnClickListener { showPage("detail:${target.family}") }
                        item.background = GradientDrawable().apply { setColor(panel); cornerRadius = 22f; setStroke(1, border) }
                        addView(item, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })
                    }
                    val avr = sectionCard("پایگاه شناسه AVR", "شناسه‌های مرجع و ظرفیت حافظه برای مدل‌های شناخته‌شده")
                    avr.setOnClickListener { showPage("avr") }
                    avr.isClickable = true
                    addView(avr, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })
                    val legacy = sectionCard("خانواده 8051 سریال", "AT89S51 / AT89S52 / AT89S53 و مشخصات حافظه")
                    legacy.setOnClickListener { showPage("8051") }
                    legacy.isClickable = true
                    addView(legacy, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })
                    val timer = sectionCard("قطعات تایمر", "NE555 و محاسبه‌گر مدار Astable")
                    timer.setOnClickListener { showPage("ne555") }
                    timer.isClickable = true
                    addView(timer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })
                }
                "features" -> scrollPage {
                    addView(label("قابلیت‌های HNMI", 21f, white, true))
                    addView(label("وضعیت هر قابلیت دقیقاً مشخص شده؛ موارد برنامه‌ریزی‌نشده به‌عنوان قابلیت فعال نمایش داده نمی‌شوند.", 13f, muted))
                    val rows = listOf(
                        "اتصال USB و FTDI" to "فعال · شناسایی مبدل و بازکردن پورت سریال",
                        "بررسی کنترلر Hattel" to "فعال · فقط تبادل وضعیت کنترلر، بدون فرمان به آی‌سی هدف",
                        "اعتبارسنجی Intel HEX" to "فعال · ساختار، checksum، آدرس و رکورد EOF",
                        "پایگاه Signature AVR" to "مرجع نرم‌افزاری · هنوز خواندن Signature واقعی فعال نیست",
                        "خواندن Flash و EEPROM" to "در دست توسعه · پس از تأیید پروتکل و آزمون امن",
                        "نوشتن و پاک‌کردن حافظه" to "غیرفعال تا تکمیل آزمون‌های ایمنی",
                        "Fuse و Lock bits" to "فقط اطلاعات و طراحی؛ اجرای سخت‌افزاری فعال نیست",
                        "XMEGA PDI و 8051" to "نیازمند پیاده‌سازی و اعتبارسنجی مستقل پروتکل"
                    )
                    rows.forEach { (name, state) ->
                        addView(sectionCard(name, state), LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })
                    }
                }
                "avr" -> scrollPage {
                    addView(label("مرجع AVR · شناسه و حافظه", 20f, white, true))
                    addView(label("این جدول مرجع نرم‌افزاری است؛ مدل واقعی فقط با خواندن Signature از تراشه تأیید می‌شود.", 12.5f, muted))
                    MicrocontrollerCatalog.commonAvrSignatures.forEach { s ->
                        val mem = { n: Int? -> n?.let { if (it >= 1024 && it % 1024 == 0) "${it / 1024} KB" else "${it} B" } ?: "—" }
                        addView(sectionCard(s.model, "Signature: ${s.bytes}\nFlash: ${mem(s.flashBytes)}  ·  EEPROM: ${mem(s.eepromBytes)}  ·  SRAM: ${mem(s.sramBytes)}\nصفحه Flash: ${mem(s.flashPageBytes)}  ·  صفحه EEPROM: ${mem(s.eepromPageBytes)}"), LinearLayout.LayoutParams(-1, -2).apply { topMargin = 9 })
                    }
                }
                "8051" -> scrollPage {
                    addView(label("مرجع 8051 سریال", 20f, white, true))
                    addView(label("اطلاعات حافظه از خانواده AT89S؛ این صفحه به‌تنهایی به معنی فعال بودن برنامه‌ریزی نیست.", 12.5f, muted))
                    Legacy8051Catalog.devices.forEach { d ->
                        addView(sectionCard(d.model, "Flash: ${d.flashBytes / 1024} KB\nRAM داخلی: ${d.internalRamBytes} B\nEEPROM داخلی: ${d.eepromBytes?.toString() ?: "ندارد"}"), LinearLayout.LayoutParams(-1, -2).apply { topMargin = 9 })
                    }
                }
                "ne555" -> scrollPage {
                    addView(label("NE555 · محاسبه‌گر Astable", 20f, white, true))
                    addView(label("NE555 میکروکنترلر نیست؛ این ابزار فقط زمان و فرکانس مدار را محاسبه می‌کند.", 12.5f, muted))
                    fun field(hintText: String, initial: String) = EditText(this@MainActivity).apply {
                        hint = hintText
                        setText(initial)
                        setSingleLine(true)
                        inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                        setTextColor(white)
                        setHintTextColor(muted)
                        backgroundTintList = ColorStateList.valueOf(border)
                    }
                    val ra = field("RA بر حسب kΩ", "10")
                    val rb = field("RB بر حسب kΩ", "47")
                    val cap = field("C بر حسب µF", "100")
                    val result = label("نتیجه محاسبه اینجا نمایش داده می‌شود.", 13f, white)
                    addView(ra); addView(rb); addView(cap)
                    addView(action("محاسبه زمان و فرکانس") {
                        try {
                            val v = Ne555AstableCalculator.calculate(
                                ra.text.toString().toDouble() * 1000.0,
                                rb.text.toString().toDouble() * 1000.0,
                                cap.text.toString().toDouble() * 1e-6
                            )
                            result.text = "HIGH: %.3f s  ·  LOW: %.3f s\nدوره: %.3f s  ·  فرکانس: %.5f Hz\nDuty: %.1f%%".format(v.highSeconds, v.lowSeconds, v.periodSeconds, v.frequencyHz, v.outputHighDutyCycle * 100.0)
                        } catch (_: Exception) { result.text = "مقادیر نامعتبر است؛ ورودی‌ها باید مثبت باشند." }
                    })
                    addView(result)
                }
                else -> {
                    val family = page.removePrefix("detail:")
                    val target = MicrocontrollerCatalog.targets.firstOrNull { it.family == family }
                    scrollPage {
                        addView(label(family, 21f, white, true))
                        if (target != null) {
                            addView(sectionCard("مدل‌های فهرست‌شده", target.models))
                            addView(sectionCard("رابط برنامه‌ریزی", target.interfaceName))
                            addView(sectionCard("عملیات مورد انتظار", target.operations))
                            addView(sectionCard("وضعیت فعلی HNMI", target.status))
                        }
                        addView(sectionCard("محدودیت مهم", "پشتیبانی اعلام‌شدهٔ پروگرامر با قابلیت فعال در اپ یکی نیست. پیش از هر عملیات نوشتن، پروتکل و مدل دقیق تراشه باید تأیید شوند."))
                        addView(action("بازگشت به قطعات") { showPage("parts") })
                    }
                }
            }
            content.addView(view, android.widget.FrameLayout.LayoutParams(-1, -1))
        }

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(Color.rgb(255, 255, 255))
            elevation = 12f
        }
        val navItems = linkedMapOf<String, TextView>()
        listOf("home" to "خانه", "lab" to "آزمایشگاه", "parts" to "قطعات", "features" to "امکانات", "avr" to "AVR").forEach { (key, title) ->
            val item = TextView(this).apply {
                text = title
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(muted)
                setPadding(dp(4), dp(13), dp(4), dp(13))
                isFocusable = true
                isClickable = true
                contentDescription = "رفتن به بخش $title"
                setOnClickListener { showPage(key) }
            }
            navItems[key] = item
            nav.addView(item, LinearLayout.LayoutParams(0, -2, 1f))
        }
        refreshNavigation = { selected ->
            navItems.forEach { (key, item) ->
                item.setTextColor(if (key == selected) Color.rgb(235, 105, 35) else muted)
                item.typeface = Typeface.create("sans-serif-medium", if (key == selected) Typeface.BOLD else Typeface.NORMAL)
            }
        }
        root.addView(nav)
        setContentView(root)
        showPage("home")
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(permissionReceiver, IntentFilter(permissionAction), Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(permissionReceiver, IntentFilter(permissionAction))
        }
        log("به HNMI خوش آمدید. پروگرامر را با OTG متصل کنید و جست‌وجوی USB را بزنید.\nتوجه: بررسی کنترلر با شناسایی آی‌سی داخل سوکت متفاوت است.")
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
            val targetCheck = Atmega16FirmwarePreflight.validateFlashImage(image)
            log("فایل Intel HEX از نظر ساختار معتبر است.\nبایت‌های داده: ${image.byteCount}\nمحدوده آدرس: $low تا $high\nآدرس شروع خطی: ${image.startLinearAddress?.let { "0x%08X".format(it) } ?: "ثبت نشده"}\n\nبررسی هدف ATmega16: ${targetCheck.message}\n\nاین فقط پیش‌بررسی آفلاین است؛ هیچ ارتباطی با تراشه یا عملیات نوشتن انجام نشده است.")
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
