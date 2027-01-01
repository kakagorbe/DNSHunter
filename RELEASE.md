# انتشار DNS Hunter نسخه ۱٫۰

ساخته‌شده توسط **Aminnoo Mehraban**

## یادداشت انتشار ۱٫۰

- به‌روزرسانی داخل همان نسخه ۱٫۰: کد داخلی نسخه ۹ شد تا روی نسخه قبلی آپدیت شود؛ نام نسخه همان ۱٫۰ می‌ماند
- انتخاب تعداد سالم عادی (همه، ۱۰، ۲۵، ۵۰، ۱۰۰ یا دلخواه): اسکن عادی با همان تعداد می‌ایستد و مرحله سخت‌گیرانه فقط همان‌ها را تست می‌کند؛ «همه» یعنی کل لیست
- قطع شبکه وسط اسکن اعلان می‌دهد، اسکن نگه داشته می‌شود و با برگشت همان شبکه از همان‌جا ادامه می‌دهد، نه از اول
- مرحله سخت‌گیرانه برای همه پروتکل‌ها (DNSTT، NetMod، Unbar، MasterDNS و بقیه) با ترکیب پرسش‌های TXT/NULL/A/CNAME و تأیید واقع‌بینانه مسیر دامنه اجرا می‌شود؛ فقط با دامنه تونل، بدون دامنه رد می‌شود و برنامه واضح می‌نویسد «دامنه تونل وارد نشده؛ مرحله سخت‌گیرانه رد شد» و نتیجه‌ها فقط «پاسخ‌دهنده»‌اند
- تشخیص کانفیگ همه تونل‌های DNS: کل کانفیگ را بچسبان تا برنامه خودش دامنه تونل را دربیاورد؛ فقط دامنه ذخیره می‌شود، نه کانفیگ و کلیدش
- اسکن واقعی دومرحله‌ای روی ۸٬۶۸۰ ریزالور داخلی، بدون نیاز به اینترنت برای لیست
- امتیاز ۰ تا ۱۰۰، تشخیص هایجک، تست EDNS و نام بلند و TXT
- تست دامنه تونل: با دامنه خودت، نشان «برای دامنه‌ات تأیید شد» فقط با جواب واقعی
- بسته‌های آفلاین برای نت ملی و کد پیامکی DH1 برای فرستادن بهترین‌ها با پیامک
- وضعیت شبکه، تست DNSهای معروف، تاریخچه هر شبکه، علاقه‌مندی و پشتیبان
- اسکن در پس‌زمینه با اعلان پیشرفت و پایان فوری تک‌ضربه‌ای
- فارسی راست‌چین، دارک‌مود، صدا و لرزش دکمه‌ها، راهنمای ساده هر بخش

محدودیت صادقانه: ریزالور سالم تضمین اتصال تونل نیست؛ بهترین‌ها را در
SlipNet یا WhiteDNS یا NetMod تست نهایی بگیر.

## ساخت نسخه انتشار امضاشده

هیچ رازی در ریپو نیست. امضا فقط از متغیرهای محیطی خوانده می‌شود و بیلد
انتشار بدون امضا عمداً خطا می‌دهد.

### رازهای لازم در GitHub

در ریپو: Settings ← Secrets and variables ← Actions ← New repository secret

| نام راز | مقدار |
|---|---|
| `DNSHUNTER_KEYSTORE_BASE64` | فایل keystore به صورت base64 |
| `DNSHUNTER_KEYSTORE_PASSWORD` | رمز keystore |
| `DNSHUNTER_KEY_ALIAS` | نام کلید |
| `DNSHUNTER_KEY_PASSWORD` | رمز کلید |

keystore را خودت بساز و نگه دار؛ اگر گم شود، نسخه‌های بعدی روی نسخه
قبلی نصب نمی‌شوند. رمزها را در چت نفرست.

### ورک‌فلوی انتشار

ورک‌فلوی فعلی فقط Debug می‌سازد. برای Release، این فایل را از رابط وب
GitHub در مسیر `.github/workflows/release.yml` اضافه کن:

```yaml
name: Build Release APK
on:
  workflow_dispatch:
jobs:
  release:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
      - uses: android-actions/setup-android@v4
      - uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.9'
      - name: Decode keystore
        env:
          KS: ${{ secrets.DNSHUNTER_KEYSTORE_BASE64 }}
        run: echo "$KS" | base64 -d > "$RUNNER_TEMP/release.keystore"
      - name: Build Release APK
        env:
          DNSHUNTER_KEYSTORE_PATH: ${{ runner.temp }}/release.keystore
          DNSHUNTER_KEYSTORE_PASSWORD: ${{ secrets.DNSHUNTER_KEYSTORE_PASSWORD }}
          DNSHUNTER_KEY_ALIAS: ${{ secrets.DNSHUNTER_KEY_ALIAS }}
          DNSHUNTER_KEY_PASSWORD: ${{ secrets.DNSHUNTER_KEY_PASSWORD }}
        run: gradle assembleRelease --no-daemon --stacktrace
      - name: Rename APK
        run: cp app/build/outputs/apk/release/app-release.apk DNSHunter-1.0.apk
      - uses: actions/upload-artifact@v4
        with:
          name: DNSHunter-1.0
          path: DNSHunter-1.0.apk
          if-no-files-found: error
```

بعد از ساخت، فایل `DNSHunter-1.0.apk` را روی گوشی نصب و تست کن، سپس در
GitHub یک Release با برچسب `v1.0` بساز و همان فایل را به آن بچسبان.
