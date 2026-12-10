---
name: termux-sip-bridge
display: ربط سنترال ومكالمات Termux SIP IVR
description: التحكم بسنترال ومكالمات Termux SIP IVR المحلي بالروت
aliases: ["سنترال تيقن", "الرد الآلي", "تحويل المكالمات", "مكالمات تيرمكس", "sip bridge", "ivr"]
terms: ["مكالمة", "مكالمات", "سنترال", "رد آلي", "تحويل", "واتساب", "sip", "ivr", "termux", "sim_watch", "routes"]
---
## نظرة عامة على الجسر المحلي (Termux SIP IVR Bridge)

على الأجهزة التي تعمل بنظام Android 10 (API 29) حيث لا تتوفر واجهة مرافق المكالمات المدمجة (`CALL_COMPANION_APP` تتطلب Android 12+)، يعمل نظام المكالمات والرد الآلي (IVR) عبر جسر Termux المحلي الموجود في:

- المجلد الرئيسي: `/data/data/com.termux/files/home/bridge_workspace/sip/`
- أداة التحكم الرئيسية: `/data/data/com.termux/files/home/bridge_workspace/sip/sip_ctl.py`
- مراقب الشريحة والرد التلقائي: `/data/data/com.termux/files/home/bridge_workspace/sip/sim_watch.py`
- إعدادات القائمة الصوتية والمسارات: `/data/data/com.termux/files/home/bridge_workspace/sip/routes.json`
- حالة المكالمة الحية: `/data/data/com.termux/files/home/bridge_workspace/sip/state.json`
- سجل الأحداث: `/data/data/com.termux/files/home/bridge_workspace/sip/events.log`
- خادم الجسر (اختياري): `/data/data/com.termux/files/home/bridge/server.py`

> استخدم أوامر الروت (`su -c ...`) عند تشغيل السكربتات أو قراءة ملفات Termux، مع استخدام بايثون Termux: `/data/data/com.termux/files/usr/bin/python3`.

## الأوامر الأساسية الجاهزة

### 1. فحص حالة السنترال والمكالمة الحالية
```sh
su -c '/data/data/com.termux/files/usr/bin/python3 /data/data/com.termux/files/home/bridge_workspace/sip/sip_ctl.py status'
```
ولفحص حالة المكالمات على مستوى النظام:
```sh
su -c 'dumpsys telecom | grep -iE "Call|Ringing|Active|Holding|Disconnected|mCalls" | head -n 30'
```

### 2. تشغيل أو إيقاف مراقب الشريحة والرد التلقائي (`sim_watch.py`)
- فحص لمرة واحدة:
```sh
su -c '/data/data/com.termux/files/usr/bin/python3 /data/data/com.termux/files/home/bridge_workspace/sip/sim_watch.py once'
```
- تشغيل المراقبة المستمرة مع الرد التلقائي في الخلفية:
```sh
su -c 'nohup /data/data/com.termux/files/usr/bin/python3 /data/data/com.termux/files/home/bridge_workspace/sip/sim_watch.py watch --auto-answer >/data/data/com.termux/files/home/bridge_workspace/sip/sim_watch.log 2>&1 &'
```
- التحقق من عمل المراقب:
```sh
su -c 'ps -ef | grep sim_watch.py | grep -v grep'
```
- إيقاف المراقب:
```sh
su -c 'pkill -f sim_watch.py'
```

### 3. التحكم المباشر بالمكالمات (اتصال / رد / إنهاء)
- **إجراء مكالمة:**
```sh
su -c 'am start -a android.intent.action.CALL -d tel:05XXXXXXXX'
```
- **الرد على مكالمة واردة:**
```sh
su -c 'cmd telecom accept-ringer-call || input keyevent KEYCODE_HEADSETHOOK'
```
- **إنهاء المكالمة:**
```sh
su -c 'cmd telecom end-call || input keyevent KEYCODE_ENDCALL'
```

### 4. تنفيذ خيارات قائمة الرد الآلي (DTMF Routes)
خيارات `routes.json` الحالية:
- `0`: تسجيل رسالة صوتية (`record`)
- `1`: تحويل إلى طابور المبيعات (`sales`)
- `2`: تحويل إلى طابور الدعم الفني (`support`)
- `3`: تحويل أو مكالمة جماعية إلى `0573544474`
- `4`: خدمات الأونلاين وإرسال رابط `TiqanNahtim.com` عبر واتساب (Evolution API)
- `5`: إنهاء المكالمة (`hangup`)

لتنفيذ أي خيار برمجياً (مثلاً الخيار `4` لرقم متصل معين):
```sh
su -c '/data/data/com.termux/files/usr/bin/python3 /data/data/com.termux/files/home/bridge_workspace/sip/sip_ctl.py dtmf 4 05XXXXXXXX'
```
لتحويل مكالمة:
```sh
su -c '/data/data/com.termux/files/usr/bin/python3 /data/data/com.termux/files/home/bridge_workspace/sip/sip_ctl.py refer 0573544474'
```

## قواعد مهمة قبل التنفيذ
- لا تجرِ مكالمة هاتفية أو ترسل رسالة واتساب لعميل إلا بعد تأكيد الرقم والهدف من المستخدم.
- عند تعديل `routes.json`، احتفظ بنسخة احتياطية أولاً وتحقق من صحة صيغة JSON قبل الحفظ.
