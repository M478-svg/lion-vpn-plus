# LION VPN PLUS — المشروع الإنتاجي (User + Admin + Xray-core)

هذا المشروع جاهز للرفع على **GitHub** ليبني لك تلقائياً تطبيقين أندرويد حقيقيين مع محرك **`Xray-core` (`libv2ray.aar`)**:
- **تطبيق المستخدم:** `com.lionvpn.plus` (`LION VPN PLUS`)
- **تطبيق الإدارة:** `com.lionvpn.admin` (`LION VPN ADMIN`)

## خطوات بناء الـ APK تلقائياً عبر GitHub Actions
1. أنشئ مستودع (Repository) جديد على GitHub.
2. ارفع محتويات مجلد `lion_vpn_plus_pro` إليه.
3. ادخل إلى تبويب **Actions** ← **Build LION VPN PLUS APKs** ← **Run workflow**.
4. بعد دقائق، ستجد ملفين جاهزين للتحميل في قسم **Artifacts**:
   - `LION_VPN_PLUS_USER_APK`
   - `LION_VPN_PLUS_ADMIN_APK`

## الملفات الأساسية
- `app/build.gradle`: إعدادات الـ Flavors (`user` و `admin`) ودعم `app/libs/libv2ray.aar`.
- `app/src/main/java/com/lionvpn/plus/core/V2RayConfigBuilder.java`: محوّل روابط **`vless://` و `vmess://` و `trojan://` و `ss://`** إلى ملف **JSON** متكامل لمحرك **`Xray-core`**.
- `.github/workflows/build-apk.yml`: أتمتة تحميل `libv2ray.aar` من `2dust/AndroidLibXrayLite` وبناء التطبيقين.
