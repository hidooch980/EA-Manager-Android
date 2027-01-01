# EA Manager Android

برنامه اندرویدی مدیریت EA اسکلپر (پکیج `com.molido.eamanager`) — وضعیت زنده ترمینال‌های MT5 روی VPS، هشدارها، دفتر ثبت سشن، چک‌لیست هوشمند، معامله دستی با PIN (فقط RoboForex و FTMO) و آپدیتر داخلی.

> این ریپو خصوصی است چون آدرس سرور در کد هست. توکن سرور، PIN، کی‌استور و رمز آن هرگز اینجا کامیت نمی‌شوند.

## تاریخچه نسخه

- **2.38 (versionCode 40) — 2027-01-01**: طرح ۱۰ از نمایشگاه ۲۰ طرح (سبک iOS): پس‌زمینه روشن گروهی `#F2F2F7`، کارت‌های سفید توکار با شعاع ۲۰، عنوان بزرگ، آبی iOS `#007AFF`، کنترل سگمنتی خاکستری با نشان سفید، نوار تب پایینی سفید مات با آیکن و برچسب، رنگ‌های وضعیت سبز/قرمز iOS و جداکننده‌های ظریف. فقط لایه ظاهری عوض شد؛ همه قابلیت‌ها، داده‌ها، PIN و آپدیتر سر جایشان ماندند. با همان امضای 2.37 ساخته شد تا آپدیت درجا از 2.37 کار کند (از 2.36 هنوز حذف و نصب مجدد لازم است).
- **2.37 (versionCode 39) — 2027-01-01**: بازسازی از روی APK نسخه 2.36 (سورس اصلی موجود نبود؛ با jadx/Vineflower دیکامپایل و خطاهای دیکامپایل اصلاح شد تا کامپایل شود). حذف کامل FundedNext و حساب سایه ایچیموکو؛ سیستم حالا ۶ ترمینال است (RoboForex، FTMO، Shadow-Range، Shadow-Trend، Shadow-Breakout، Shadow-fxOva). نمایش نسخه EA ‏۳٫۵۳، هشدار گارد وقتی `account_trade_expert=false` است، ریسک FTMO نصف (۰٫۱۵٪، بقیه ۰٫۳۰٪)، ترمزهای جدید (سقف ضرر روزانه ۱٪، توقف بعد از ۲ ضرر پیاپی، کول‌داون هم‌جهت ۲۴۰ دقیقه)، فیلتر زنده روند D1+H4 و DXY با داده تازه (فید کهنه = نامشخص، مسدود نمی‌کند). امضای جدید دارد؛ روی گوشی یک بار حذف و نصب مجدد و واردکردن دوباره PIN لازم است.
- **2.36 (versionCode 38)**: نسخه قبلی روی سرور؛ سورس و کی‌استورش پیدا نشد.

## ساخت (Build)

پیش‌نیاز: JDK 17 و Android SDK (platform android-34 + build-tools 34.0.0). مسیرها در `build.sh` با `JAVA_HOME`/`ANDROID_HOME` قابل تنظیم‌اند (پیش‌فرض: `~/workspace/tools/jdk17` و `~/workspace/tools/android-sdk`).

1. توکن سرور را فقط محلی در `src/com/molido/eamanager/LiveConfig.java` به‌جای `REPLACE_WITH_SERVER_TOKEN` بگذارید و آن تغییر را کامیت نکنید.
2. کی‌استور امضا را بیرون از ریپو نگه دارید؛ پیش‌فرض اسکریپت: `~/.ea-manager/ea-manager-release.keystore` و رمز در `~/.ea-manager/keystore-password.txt` (با `KEYSTORE` و `KS_PASS_FILE` قابل تغییر).
3. اجرا: `./build.sh` — خروجی `build/EA-Manager-v2.38.apk` با aapt2 → javac → d8 → zipalign → apksigner ساخته و verify می‌شود.

## استقرار (Deploy)

APK نهایی و `version.json` روی VPS در `C:\EAStatus\` قرار می‌گیرند (`EA-Manager.apk` + فایل نسخه با `versionCode`، `versionName`، `size`، `sha256`، `changelog`) و کپی آن در `C:\EA-Ops\EA-Manager-verify.apk`. قبل از جایگزینی از نسخه قبلی بک‌آپ timestamped گرفته می‌شود. اندپوینت‌ها (`/status`، `/version.json`، `/EA-Manager.apk`) بدون توکن باید 401 بدهند.
