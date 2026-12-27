# إشعار التعديلات / Modification Notice

هذا المشروع نسخة معدلة من **v2rayNG** (https://github.com/2dust/v2rayNG)
الصادرة تحت رخصة **GNU GPL v3.0**. انظر ملف `LICENSE`.
This project is a modified version of v2rayNG, licensed under GPL-3.0.

Original copyright: the v2rayNG contributors (see upstream git history).
Xray-core: MPL-2.0 — https://github.com/XTLS/Xray-core
hev-socks5-tunnel: MIT — https://github.com/heiher/hev-socks5-tunnel

## التعديلات / Changes
- اسم التطبيق: «اتصالي» (Ittisali).
- معرّف الحزمة: `com.ramzyameen.ittisali` (نسخة F-Droid: `com.ramzyameen.ittisali.fdroid`)،
  ليتمكن التطبيق من التثبيت جنباً إلى جنب مع v2rayNG الأصلي.
  اسم الـ namespace بقي `com.v2ray.ang` عمداً لأن مسارات JNI الخاصة بـ hev-socks5-tunnel مرتبطة به.
- أيقونة التطبيق جديدة، وألوان الخلفية تم تغييرها.
- اختصارات التطبيق (shortcuts) تشير إلى المعرف الجديد.
- نص قناة الإشعارات معرّب.
- إضافة سكربت بناء GitHub Actions (`.github/workflows/build-ittisali.yml`).

Modified files retain their original license headers. This modification is distributed under GPL-3.0.
