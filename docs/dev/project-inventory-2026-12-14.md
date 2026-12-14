# جرد المشروع — tiqandv-sa/tiqan (تاريخ الجرد: 2026-12-14)

> وثيقة جرد مولّدة من فحص المستودع الفعلي عند اللقطة `e5b723c` على الفرع `main`.
> لا تحتوي على أي مفاتيح أو أسرار؛ أي مفتاح وصول يُحفظ خارج المستودع حصرًا.

## 1. هوية المشروع

| البند | القيمة |
| :--- | :--- |
| المستودع | `tiqandv-sa/tiqan` |
| الفرع الأساسي | `main` |
| رأس اللقطة المفحوصة | `e5b723cd748e4b254231800f262d398e2ad05761` |
| حزمة التطبيق | `sa.tiqandv.tiqan` |
| الوصف | Tiqan AI (تيقن AI) — Autonomous Android AI Assistant with APatch Root, Android 10+ Support & Termux SIP IVR Bridge |
| النسخة الاحتياطية قبل التعديل | أرشيف كامل لـ `main` عند اللقطة أعلاه (146MB، SHA-256 موثّق في بيان النسخ المحلي) |

ملاحظة: مستودع `tiqandv-sa/Mika` نسخة من مشروع آخر (Mika الأصلي)، وليس مشروع تيقن المستقل؛ لم يُمسّ.

## 2. اللغات والأدوات

| اللغة / الأداة | أين تُستخدم | الإصدار المقروء من المشروع |
| :--- | :--- | :--- |
| Kotlin | `:core` (JVM) و`:app` (Android) — الغالبية العظمى من المصدر | 2.1.20 |
| Java | هدف البناء `jvmToolchain(17)`؛ اختبارات JVM | JDK 17 (Temurin في CI) |
| Python | أدوات `tools/`، إضافات `plugins/`، مراجعات `companions/mika` و`companions/mika-feishu`، سكربتات المهارات | 3.12 في CI (`>=3.10` في المشاريع) |
| Go | بوابة الريلاي `companions/relay` | go 1.23 |
| Gradle / AGP | البناء الكامل (`core`, `app`, `plugins`) | AGP 8.7.3 |
| Shell | `tools/check.sh` وما يشبهه، سكربتات الإضافات | — |
| JavaScript / HTML / CSS | واجهات سطح المكتب المرافقة (`companions/mika/scripts/mika_desk`) | — |
| Protocol Buffers | مخططات التتبع OpenTelemetry (`opentelemetry-proto`) | protobuf 4.36.2 / plugin 0.9.5 |
| C/Native (داخل الصندوق) | بيئة الصندوق `tools/sandbox/` (proot 5.4.0، talloc 2.4.3) ومكتبة Sherpa-ONNX الساكنة | انظر `tools/sandbox/sources.lock` |

## 3. المكتبات والاعتماديات (من `gradle/libs.versions.toml` الفعلي)

### للمشروع (`:core`)

- `protobuf-javalite` 4.36.2 و`opentelemetry-proto` 1.11.1-alpha (تتبع OTLP).
- `okhttp` 4.12.0 — اتصالات HTTP.
- `kotlinx-serialization-json` 1.7.3 — JSON.
- `org.jetbrains.kotlinx:kotlinx-coroutines-core` 1.10.2 — تزامن.
- `commons-compress` 1.28.0 + `xz` 1.10 — أرشيفات وضغط.
- `snakeyaml-engine` 2.10 — تحليل رأس YAML في SKILL.md عند الاستيراد.
- `jsoup` 1.18.3 — تحويل HTML إلى نص مقروء في `web_fetch`.
- للاختبار فقط: `junit` 4.13.2، `okhttp-mockwebserver`، `kotlinx-coroutines-test`، `conscrypt-openjdk-uber` 2.7.0 (TLS)، `sqlite-jdbc` 3.47.1.0 (بديل JVM لقاعدة SQLite في التطبيقات المصغرة).

### للتطبيق (`:app`)

- Jetpack Compose (BOM 2024.12.01) + Material3 + `activity-compose` 1.9.3 + `window` 1.3.0 — الواجهات.
- `androidx.webkit` 1.12.1، `protobuf-lite`، `okhttp`، `kotlinx-serialization-json`، `kotlinx-coroutines-android`، `xz` — النواة والشبكة.
- `commonmark` 0.30.1 (+ GFM tables/strikethrough) — عرض Markdown.
- `mlkit:text-recognition` 16.0.1 (+ الصينية) — التعرف الضوئي على النص (OCR).
- `zxing:core` 3.5.3 — قراءة الباركود/QR.
- `shizuku api/provider` 13.1.5 — تشغيل مميزات النظام بصلاحيات.
- مكتبة محلية مرفقة: `app/libs/sherpa-onnx-2.0.3-static.aar` — استدلال صوتي على الجهاز (ASR/TTS).
- للاختبار: `androidx.test` runner/ext-junit/espresso واختبارات Compose.

### للمرافقات والأدوات

- `companions/relay` (Go): `coder/websocket` v1.8.15 — نفق WebSocket للبوابة.
- `companions/mika-feishu` (Python): `lark-oapi` >=1.7.5,<2 و`qrcode` >=8.2,<9.
- `companions/mika` (Python): بلا اعتماديات طرف ثالث (`dependencies = []`)؛ أدواته `tools/i18n` و`tools/mcp` و`tools/models` و`tools/release` و`tools/sandbox` و`tools/voice-models` كلها بايثون قياسي + اختبارات `unittest` مرفقة.
- نصوص تراخيص الطرف الثالث في `licenses/` (`THIRD_PARTY_NOTICES.md` + GPL-2.0/GPL-3.0/LGPL-3.0).

### نماذج الصوت (مفهرسة لا مدمجة)

- `tools/voice-models/packs.json` يفهرس حزم ASR متوافقة مع Sherpa-ONNX مثل `sensevoice-small-int8` (SenseVoice Small) و`dolphin-base-ctc-int8`، مع بصمات SHA-256 لكل ملف؛ التنزيل والنشر عبر `tools/voice-models/publish.py`. النماذج نفسها لا تُحفظ في المستودع.

## 4. بنية الأقسام ومهارات البرنامج

- **الوحدات**: `:core` (نواة JVM: الوكيل، الأدوات، الذاكرة، المهارات المدمجة) و`:app` (واجهات Compose، مساعد الهاتف، المكالمات، المتصفح المدمج). إضافة الرسوم المتحركة للترجمة Feishu، وإضافات عامة في `plugins/`، ومصاحبون في `companions/` (relay، mika، mika-feishu)، وأدوات تطوير في `tools/`، ووثائق في `docs/`، ومهام تقييم في `eval/`، ومواصفات `openspec/`، ونماذج في `tools/models` و`tools/voice-models`.
- **المهارات المدمجة** (`core/src/main/resources/skills/`): لكلٍّ مجلد فيه `SKILL.md` برأس YAML (`name`/`display`/`description`/`aliases`/`terms` واختياريًا `apps`/`sites`). موجود قبل هذا الجرد: `app-functions`، `configure-tiqan`، `content-transcribe`، `documents`، `info-research`، `messaging`، `miniapp-authoring`، `skill-authoring`.
- **معرفة التطبيقات/المواقع** (`core/src/main/resources/knowledge/`): `apps/<id>/APP.md` برأس (`packages`/`open`/`aliases`/`sites`) و`sites/<domain>/SITE.md`. عند اللقطة عشرات التطبيقات وعشرات المواقع، ومنها `github` و`github.com` — لكن **لا توجد معرفة Termux**، وهي فجوة حقيقية مُلئت في إصلاح هذا الجرد (انظر القسم 7).
- **التحقق البنائي**: مهمة `knowledgeIndex` في `core/build.gradle.kts` تمسح الأشجار الثلاثة وتبني `knowledge/index.json`؛ أي رأس غير صالح (مفتاح مجهول، اسم لا يطابق المجلد، وصف فوق 60 حرفًا، مرجع `app:`/`skill:` مكسور، مسار محلي) يُفشل البناء.

## 5. الأقسام الناقصة المرصودة عند الجرد

لا توجد `TODO`/`FIXME` في مصدر Kotlin/بايثون مقروء بالماسح، ولا أكواد NotImplemented/TODO()، ولا مجلدات فارغة. الاختبارات موجودة بكثافة (أكثر من ألف ملف اختبار JVM ومئات اختبارات أندرويد). النواقص الحقيقية المرصودة:

1. **معرفة تطبيق Termux غائبة** رغم أن اسم المشروع ووصفه يقومان على جسر Termux SIP IVR؛ فلا يوجد أي مدخل `knowledge/apps/termux/`. كما لا توجد مهارة مدمجة تغطي الجسر/المنافذ/الروت في المستودع (الموجود فقط ملف كود `TermuxHttp.kt` وذكر في README).
2. **مهارة إصلاح الصوت الحي غائبة** عن المهارات المدمجة، رغم وجود وثائق صوت (`docs/dev/live-asr.md`، `docs/dev/voice-input.md`، `tools/voice-models/`)؛ الإصلاح موثّق فقط كمهارات شخصية على الهاتف خارج المستودع.
3. **قضية مفتوحة واحدة** `#1` بعنوان «اعادة تطوير تيقن الذكي» بلا جسم ولا تعليقات — هي طلب التطوير الشامل هذا، وتُستكمل هنا كجرد + مهارات + اختبار، على أن تُبقى مفتوحة حتى مراجعة المالك.
4. **مهام `openspec` غير المنفذة** في `feat-screen-map` (المهام الثماني الأولى: ScreenNode/ScreenRecognizer/ScreenMapGraph) — تغيير ميزة كامل غير مبدوء؛ خارج نطاق هذا الجرد (يحتاج تصميمًا وتنفيذ Kotlin)، ويُذكر كعائق متبقٍّ لا كإنجاز.
5. **بيئة التحقق المحلية** في مساحة العمل هذه بلا JDK ولا Android SDK، فبناء Gradle الكامل (`:core:test`، `:app:assembleDebug`) لا يمكن تشغيله هنا؛ يُتحقق بدلًا منه بمحاكاة مدقق البناء واختبارات بايثون، ويُترك البناء الكامل لـ CI (`tools/check.sh`).

## 6. ما أُضيف في إصلاح هذا الجرد (قابل للاختبار)

- `core/src/main/resources/skills/termux-voice-bridge/SKILL.md` — مهارة الجسر الصوتي Termux/SIP IVR (المنافذ 127.0.0.1، الاكتشاف الذاتي، أوامر sip_ctl.py/sim_watch.py، مفاتيح IVR، قواعد الأمان) مربوطة بـ `apps: ["termux"]`.
- `core/src/main/resources/skills/live-voice-repair/SKILL.md` — مهارة إصلاح مسار الصوت الحي (توثيق ← فحص ← نسخ احتياطي ← حل آمن ← اختبار حي ← تقرير).
- `core/src/main/resources/knowledge/apps/termux/APP.md` — معرفة تطبيق Termux (`packages: ["com.termux"]`)، تربط في الاتجاهين مع مهارة الجسر.
- هذه الوثيقة نفسها `docs/dev/project-inventory-2026-12-14.md` — الجرد الكامل أعلاه.

كل ملف يلتزم بصيغة المشروع الرسمية (رأس YAML معتمد، وصف ≤ 60 حرفًا، الأقسام الخمسة للمهارات، بلا مسارات محلية، بلا أسرار)، وقد اجتاز محاكاة مدقق `KnowledgeIndex` قبل النشر.

## 7. التحقق والعوائق المتبقية

- **تم التحقق**: فهرسة المهارات والمعرفة بمحاكاة دقيقة لمدقق `KnowledgeIndex` (أسماء المجلدات، حدود الوصف، المفاتيح المعتمدة، المراجع المتبادلة، غياب الأسرار) — صفر أخطاء.
- **لم يُشغَّل**: بناء Gradle الكامل واختبارات Kotlin (لا JDK/Android SDK في مساحة العمل)؛ يُشغَّل في CI عند فتح طلب السحب، وأي فشل هناك يُعالج قبل الدمج.
- **متبقٍّ للمالك**: مراجعة طلب السحب واعتماده؛ استكمال تغيير `feat-screen-map` برمته؛ إغلاق القضية `#1` بعد المراجعة؛ وتدوير مفتاح الوصول الشخصي المستخدم في هذه المهمة لأنه سافر في قنوات غير آمنة.
