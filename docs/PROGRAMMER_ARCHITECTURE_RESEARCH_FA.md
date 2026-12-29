# پژوهش معماری پروگرامرها و انطباق HNMI با Hattel Pocket

تاریخ بررسی: 2026-12-29

## 1. پروگرامر واقعاً چه کار می‌کند؟

یک پروگرامر معمولاً چهار بخش دارد:

1. رابط میزبان: USB، UART یا رابط دیگر برای اتصال به رایانه/گوشی.
2. Firmware کنترلر پروگرامر: فرمان‌های میزبان را دریافت می‌کند، تغذیه/کلاک/پایه‌های هدف را مدیریت می‌کند و رابط برنامه‌ریزی را راه می‌اندازد.
3. موتور پروتکل تراشه: مانند AVR ISP/SPI یا XMEGA PDI؛ این بخش دستورهای مخصوص خانواده تراشه را می‌فرستد.
4. مدیریت داده و ایمنی: فایل HEX/BIN، محدوده آدرس، حافظه هدف، پاک‌کردن، نوشتن، خواندن مجدد و مقایسه.

نرم‌افزار میزبان به‌تنهایی نمی‌تواند جای مدار سخت‌افزاری را بگیرد. اگر سخت‌افزار خطوط لازم، ولتاژ، سطح منطقی، کلاک یا روش ورود به حالت برنامه‌ریزی را فراهم نکند، صرفاً اضافه‌کردن کد کافی نیست.

## 2. شواهد رسمی درباره Hattel Pocket

صفحه مشخصات رسمی Hattel این موارد را اعلام می‌کند:
- خانواده‌های AVR و S51 از روش SPI.
- ارتباط USB Full Speed.
- پشتیبانی از AVR910 و شبیه‌سازی JTAGICE mkII.
- XMEGA از روش PDI با فعال‌سازی/هزینه جداگانه.
- فهرست مشخصی از ATmega، ATtiny، AT90 و AT89S51/52/53.

راهنمای رسمی Hattel عملیات واقعی نرم‌افزار رایانه‌ای را شرح می‌دهد:
- Read برای انتقال محتوای Flash یا EEPROM از تراشه به بافر.
- Program/Write برای انتقال محتوای بافر به تراشه.
- Erase برای پاک‌کردن Flash.
- Load/Save برای بافر و تبدیل فایل‌های Intel HEX و Motorola.
- Auto Program برای اجرای چند عملیات به ترتیب.

بنابراین سخت‌افزار از نظر سازنده توان عملیات حافظه را دارد؛ اما این به معنی آماده بودن پروتکل کامل در اپ Android ما نیست.

## 3. معماری سخت‌افزار و نرم‌افزار Hattel که تاکنون تأیید شده

### لایه USB/سریال
- نمونه دستگاه ما با FTDI FT232R و شناسه USB برابر VID 0403 / PID 6001 شناسایی شده است.
- مسیر V101/V103 در بررسی باینری با 500000 baud و 8N1 تنظیم می‌شود.
- FT232R ذاتاً مبدل USB به UART است و قابلیت‌های Bit Bang نیز در مستندات FTDI دارد؛ اما وجود قابلیت عمومی Bit Bang در خود تراشه FT232R به معنی استفاده Hattel از آن برای پایه‌های ISP نیست. در این طراحی، فعلاً مسیر UART اختصاصی Hattel را مبنا قرار می‌دهیم.

### لایه فرمان اختصاصی Hattel
- فرمان عادی با marker برابر 0x7E شروع می‌شود.
- در مسیر مشاهده‌شده، بایت 0x7E داخل command/payload دو برابر می‌شود.
- فرمان عادی و انتقال data mode مسیرهای جدا دارند.
- ورود به data mode در V101 به‌صورت خام 7E 19 mode مشاهده شده است.
- خروج از data mode به‌صورت خام 7E E7 مشاهده شده است.
- داده در data mode نیز 0x7E-escaping دارد.
- مسیر دریافت، شمارنده بایت‌های معوق را کنترل می‌کند و درخواست بیشتر از داده معوق را رد می‌کند.
- قالب کامل packet، حداکثر طول chunk، جزئیات header/ack و recovery پس از timeout هنوز کامل رمزگشایی نشده‌اند.

### فرمان‌های کنترلر مشاهده‌شده در V101
- A1 36: خواندن یک بایت selector/status.
- A2 37 04: آماده‌سازی خروجی LED در initialization.
- A4: EnsureMainProgram؛ در V101 پس از فرمان، دو بایت پاسخ با قواعد بررسی مشخص خوانده می‌شود.
- A5: ReadSerial؛ پاسخ دو بایتی.
- A6 channel: GetADC؛ پاسخ دو بایتی.
- 90 value: SetClock؛ مقدار یک‌بایتی.
- این موارد از مسیر V101 استخراج شده‌اند؛ تطبیق همه فرمان‌ها با هر revision سخت‌افزار یا firmware و رفتار کاملشان هنوز قطعی نیست. اپ فعلی فقط مسیر بررسی کنترلر A2 37 04 و A1 36 را اجرا می‌کند.

## 4. موتور AVR ISP

در ISP، کنترلر میزبان تراکنش SPI را آغاز می‌کند. خطوط اصلی در خانواده‌های پشتیبانی‌شده معمولاً RESET، SCK، MOSI، MISO، VCC و GND هستند. دستورهای AVR عموماً چهار بایت‌اند و هم‌زمان با ارسال دستور، داده برگشتی دریافت می‌شود.

مستندات Microchip تصریح می‌کنند که فرکانس SCK باید کمتر از یک‌چهارم فرکانس کلاک هدف باشد. همچنین Fuseهای خاص می‌توانند ISP را غیرفعال کنند؛ در آن حالت ممکن است روش بازیابی ولتاژبالا لازم شود. این پروگرامر را نباید بدون بررسی، قادر به HV programming فرض کرد.

### شواهد V101 از مسیر AVR
- دستور Programming Enable: AC 53 00 00.
- پاسخ مورد انتظار در بررسی، وجود 0x53 در بایت سوم پاسخ است.
- دستور خواندن Signature: 30 00 index 00.
- خواندن EEPROM: A0 address-high address-low 00.
- خواندن Flash از دستورهای 20 و 28 با تبدیل byte address به word address استفاده می‌کند.
- خواندن Calibration: 38 00 index 00.
- خواندن Lock byte: 58 00 00 00.
- جدول خواندن Fuse در V101:
  - Low: 50 00 00 00
  - High: 58 08 00 00
  - Extended: 50 08 00 00
- انتخاب بانک Flash بزرگ: 4D 00 bank 00.

این‌ها دستورهای سمت تراشه‌اند؛ نباید مستقیم به پورت سریال USB نوشته شوند. باید ابتدا در data mode و در packet انتقالی معتبر Hattel قرار گیرند.

### نکته حل‌نشده در پاسخ انتقال
در مسیر خواندن حافظه V101، داده‌های خروجی از offsetهای 4، 8، 12 و ... پاسخ استخراج می‌شوند. چهار بایت نخست ظاهراً سربار/وضعیت انتقال‌اند، اما تا تحلیل کامل parser و callerها نباید معنی دقیق آن‌ها حدس زده شود. به همین علت هنوز خواندن واقعی حافظه در Android فعال نشده است.

## 5. وضعیت پیاده‌سازی فعلی HNMI

| بخش | وضعیت |
|---|---|
| شناسایی USB و FTDI | پیاده‌سازی شده |
| بازکردن UART با 500000، 8N1 | پیاده‌سازی شده |
| بررسی وضعیت کنترلر | پیاده‌سازی شده؛ بدون شناسایی تراشه |
| فریم فرمان عادی Hattel | encoder و تست واحد دارد |
| ورود/خروج data mode | از V101 مستند شده؛ به سخت‌افزار متصل نیست |
| ساخت دستورهای AVR read | توابع pure و تست واحد دارد |
| ساخت برنامه خواندن سه بایت Signature | plan و تست واحد دارد؛ هنوز اجرا نمی‌شود |
| parser کامل پاسخ Hattel data packet | ناقص/نیازمند تحلیل بیشتر |
| شناسایی واقعی Signature | هنوز فعال نیست |
| خواندن Flash/EEPROM | هنوز فعال نیست |
| نوشتن/Erase/Fuse write | عمداً غیرفعال |

## 6. توسعه بعدی به ترتیب مهندسی

1. تکمیل تحلیل V101 و تطبیق نقاط حساس با V103: data mode، transfer، پاسخ‌ها، timeout و خطاها.
2. ساخت parser مستقل پاسخ Hattel و تست آن با نمونه‌های استخراج‌شده از کد ماشین یا لاگ معتبر.
3. ساخت یک شبیه‌ساز درون تست‌ها برای کنترل ترتیب فریم‌ها، timeout و پاسخ ناقص؛ بدون اتصال به پروگرامر واقعی.
4. ساخت مسیر شناسایی read-only برای Signature فقط پس از اثبات packet framing.
5. مقایسه Signature واقعی با جدول مدل و رد کردن شناسه ناشناخته.
6. خواندن Flash و EEPROM به‌صورت read-only، ذخیره فایل و محاسبه checksum.
7. افزودن Verify پس از خواندن/نوشتن.
8. نوشتن و Erase تنها پس از تأیید تغذیه، محدوده حافظه، فایل و پروتکل.
9. پیاده‌سازی PDI و 8051 به‌عنوان موتورهای مستقل، نه شاخه‌هایی از AVR ISP.

## 7. مرزهای سازگاری

- پشتیبانی Hattel از AVR/S51/XMEGA به معنی پشتیبانی از STM32، PIC، ESP32 یا همه MCUها نیست.
- FT232R در این محصول رابط USB/UART است؛ به‌تنهایی یک پروگرامر universal یا مبدل سطح ولتاژ هدف نیست.
- AVR910/JTAGICE mkII compatibility اعلام‌شده از سوی Hattel قابلیت مهمی است، اما برای انتخاب پروتکل Android باید مشخص شود این حالت از چه مسیر فریم و فرمانی در firmware دستگاه فعال می‌شود.
- تا وقتی مسیر واقعی target verified نشده، پیام «پروگرامر آماده» یا «تراشه شناسایی شد» نباید نمایش داده شود.

## منابع اولیه

- Hattel Pocket specifications: https://www.hattel.com/pocket/specifications
- Hattel Pocket manual: https://hattel.com/pocket/manual?language=en
- Hattel IDC/ISP connector safety and pinout: https://www.hattel.com/pocket/ISP
- Hattel software and driver page: https://hattel.com/pocket/software?language=en
- Microchip AVR ISP programming: https://onlinedocs.microchip.com/oxy/GUID-EE00BF20-2F37-4A8A-B685-B91173F8915D-en-US-14/GUID-27F0E9E7-8C1A-4512-9AF8-28BCBDCC86DF.html
- Microchip AVR hardware design considerations AN2519: https://www.microchip.com/content/dam/mchp/documents/MCU08/ApplicationNotes/ApplicationNotes/AN2519-AVR-Microcontroller-Hardware-Design-Considerations-00002519B.pdf
- AVRDUDE 7.3 documentation: https://avrdudes.github.io/avrdude/7.3/avrdude_1.html
- FTDI FT232R datasheet: https://www.ftdichip.com/Support/Documents/DataSheets/ICs/DS_FT232R_V212.pdf
- FTDI AN_232R-01 Bit Bang: https://ftdichip.com/wp-content/uploads/2020/08/AN_232R-01_Bit_Bang_Mode_Available_For_FT232R_and_Ft245R.pdf
