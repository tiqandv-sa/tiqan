<div align="center">

<img src="docs/media/logo.png" alt="Tiqan AI" width="88" />

# Tiqan AI — تيقن AI

**مساعد ذكاء اصطناعي متكامل يعمل داخل هاتفك الأندرويد — تحكم كامل بالتطبيقات، الأتمتة، الصوت، والمكالمات.**

**Autonomous Android AI Assistant with APatch Root, Android 10+ Support, Voice Models & Termux SIP IVR Bridge.**

<a href="https://github.com/tiqandv-sa/tiqan/releases/latest"><img src="https://img.shields.io/badge/Download%20APK-Android%2010%2B-2ea043?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" /></a>
<a href="https://github.com/tiqandv-sa/tiqan/releases/tag/voice-models-v1"><img src="https://img.shields.io/badge/Voice%20Models-voice--models--v1-1f6feb?style=for-the-badge" alt="Voice Models" /></a>
<a href="docs/readme/README.ar.md"><img src="https://img.shields.io/badge/التوثيق-العربي-555?style=for-the-badge" alt="Arabic Docs" /></a>

<a href="https://github.com/tiqandv-sa/tiqan"><img src="https://img.shields.io/github/stars/tiqandv-sa/tiqan?style=flat&logo=github&label=Star&color=FFD700" alt="Star" /></a>
<a href="https://github.com/tiqandv-sa/tiqan/releases"><img src="https://img.shields.io/github/v/release/tiqandv-sa/tiqan?include_prereleases&label=version" alt="version" /></a>

<sub>Package ID: <code>sa.tiqandv.tiqan</code> · Independent Repository: <code>tiqandv-sa/tiqan</code></sub>

</div>

---

## 📂 أقسام المستودع (Repository Structure)

| القسم / المجلد | الوصف (Description) |
| :--- | :--- |
| **`app/`** | تطبيق الأندرويد الرئيسي (`sa.tiqandv.tiqan`) — الواجهات (Jetpack Compose)، أداة مساعدة الهاتف (`HelperProcess`)، دعم APatch Root، المكالمات، والمتصفح المدمج. |
| **`core/`** | النواة البرمجية (JVM/Kotlin) — محرك الوكيل الذكي، إدارة الاتصال (`BuiltinShellEngine`)، والمهارات المدمجة (`core/src/main/resources/skills/`). |
| **`plugins/`** | الإضافات والمهارات القابلة للتوسيع (مثل الترجمة، موصلات الدردشة، وأدوات الأتمتة). |
| **`companions/`** | الخدمات والأدوات المرافقة (مثل خادم الربط Relay والوصول عن بُعد). |
| **`docs/`** | التوثيق الشامل وأدلة الاستخدام بعدة لغات بما فيها [الدليل العربي](docs/readme/README.ar.md). |
| **`tools/`** | سكربتات البناء، سحب السجلات، إدارة النماذج الصوتية، وإعداد بيئة التشغيل. |
| **`eval/`** | اختبارات التقييم وفحص جودة أداء الوكيل. |
| **`openspec/`** | مواصفات التعديلات والمقترحات الهندسية للميزات. |

---

## 🌿 الفروع النشطة (Branches)

| الفرع (Branch) | الاستخدام |
| :--- | :--- |
| **`main`** | النسخة الأساسية المستقرة من **تيقن AI** (`sa.tiqandv.tiqan`) مع دعم **APatch Root** وإصلاح تشغيل أداة مساعدة الهاتف على **Android 10+**. |
| **`feat/termux-sip-bridge`** | فرع مخصص يضيف الربط المباشر مع سنترال **Termux SIP IVR & Voice Bridge** (`/data/data/com.termux/files/home/bridge_workspace/sip/`) ومهارة `termux-sip-bridge` وجاهزية المكالمات على أندرويد 10. |

---

## 📦 قسم الإصدارات (Releases)

1. **[أحدث إصدار للتطبيق (App APK Releases)](https://github.com/tiqandv-sa/tiqan/releases/latest)** — ملفات التثبيت الجاهزة (`APK`) لكل من فرع `main` وفرع `feat/termux-sip-bridge`.
2. **[النماذج الصوتية (`voice-models-v1`)](https://github.com/tiqandv-sa/tiqan/releases/tag/voice-models-v1)** — جميع ملفات النماذج الصوتية (14 ملفاً، ~839 MB) مستضافة بالكامل داخل هذا المستودع.

---

## 🛠️ البناء والتشغيل السريع (Quick Build)

```bash
# بناء نسخة Debug APK
./gradlew :app:assembleDebug

# التثبيت مباشرة عبر ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 📄 الترخيص (License)

هذا المشروع مفتوح المصدر تحت رخصة [LICENSE](LICENSE).
