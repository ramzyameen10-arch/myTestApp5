# اتصالي (Ittisali) — تعليمات البناء والتثبيت

مبني على مشروع v2rayNG الرسمي (GPL-3.0). راجع `NOTICE.md` لتفاصيل التعديلات.

## أولاً: البناء التلقائي عبر GitHub Actions (الأسهل)

1. ارفع هذا المشروع إلى مستودع GitHub خاص بك (فرع `main`).
2. من تبويب **Actions** اختر **Build Ittisali APK** ثم **Run workflow**.
3. بعد انتهاء البناء (حوالي 20–40 دقيقة في المرة الأولى) افتح الـ run وحمّل الملف
   `ittisali-apk` من قسم **Artifacts**.
4. داخله ستجد ملف APK. اختر ملف `arm64-v8a` لمعظم الهواتف الحديثة.

> ملاحظة: الـ APK الناتج موقّع بمفتاح Debug، وهو قابل للتثبيت والاختبار مباشرة،
> لكنه ليس مناسباً للنشر في المتاجر.

## ثانياً: البناء محلياً

### المتطلبات
- JDK 21
- Android SDK مع Platform 37.1 و Build-tools 37.0.0
- Android NDK `30.0.16248370`
- Git (مع تحميل المكتبات الفرعية)

### الخطوات
```bash
git clone --recursive https://github.com/<اسمك>/<المستودع>.git ittisali
cd ittisali

# 1) بناء مكتبة النفق الأصلية (تحتاج NDK_HOME)
export NDK_HOME=/path/to/android-sdk/ndk/30.0.16248370
bash compile-hevtun.sh
cp -r libs/. V2rayNG/app/libs/

# 2) تحميل محرك Xray (libv2ray.aar) بنفس الإصدار المحدد في الـ workflow
mkdir -p V2rayNG/app/libs
curl -fL -o V2rayNG/app/libs/libv2ray.aar \
  https://github.com/2dust/AndroidLibXrayLite/releases/download/v26.12.22/libv2ray.aar

# 3) بناء APK
cd V2rayNG
echo "sdk.dir=/path/to/android-sdk" > local.properties
./gradlew assemblePlaystoreDebug
```
الملف الناتج يكون في `V2rayNG/app/build/outputs/apk/playstore/debug/`.

## ثالثاً: التثبيت على الهاتف
1. انسخ ملف APK إلى الهاتف.
2. فعّل «تثبيت من مصادر غير معروفة» للتطبيق الذي ستفتح منه الملف.
3. اضغط الملف وثبّت. سيظهر التطبيق باسم **اتصالي** ويعمل جنباً إلى جنب مع v2rayNG.

## رابعاً: ملاحظات مهمة
- معرّف الحزمة: `com.ramzyameen.ittisali`.
- إذا أردت نسخة مستقلة للتوقيع، أضف أسرار التوقيع إلى المستودع وعدّل الـ workflow
  لاستخدام `assembleRelease` مع keystore خاص بك. لا تشارك مفاتيح التوقيع.
- عند تحديث النسخة الأصلية، حدّث `XRAY_LITE_TAG` ليطابق الإصدار الجديد.
