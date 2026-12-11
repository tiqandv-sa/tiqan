# Tiqan CLI & Termux Skills (`SKILL.md`)

مجلد مهارات خفيف متوافق مع معيار `SKILL.md` المفتوح لتشغيل وكلاء البرمجة والأدوات المحلية في الطرفية (CLI / Termux) بدون استهلاك نافذة السياق.

## المهارات المثبتة محلياً في `skills/`
- `skill-creator`: من `anthropics/skills` — إنشاء وتنظيم مهارات `SKILL.md` جديدة.
- `mcp-builder`: من `anthropics/skills` — بناء خوادم وأدوات MCP.
- `coding-agent`: من `openclaw/openclaw` — تشغيل وإدارة وكلاء البرمجة في الطرفية والخلفية.
- `android-cli`: من `android/skills` — تطوير وتصحيح تطبيقات أندرويد من سطر الأوامر.
- `hf-cli`: من `huggingface/skills` — التعامل مع مستودعات ونماذج HuggingFace من الطرفية.
- `termux-cli-tools`: مهارة مخصصة لـ Termux وتيقن (استعراض المهارات، مجلدات `.litertlm`، فحص MCP `8765`).

## طريقة الاستخدام للنماذج المحلية (Frontmatter-First)
بدل تحميل كل الملفات دفعة واحدة، شغّل السكربت الخفيف لعرض اسم ووصف كل مهارة فقط:
```sh
sh skills/select-skill.sh
```
وبعد اختيار المهارة المناسبة للمهمة اقرأ ملفها فقط:
```sh
cat skills/<skill-name>/SKILL.md
```

## مراجع وفهارس إضافية
- `anthropics/skills`: https://github.com/anthropics/skills
- `openclaw/agent-skills`: https://github.com/openclaw/agent-skills
- `android/skills`: https://github.com/android/skills
- `huggingface/skills`: https://github.com/huggingface/skills
- `sickn33/agentic-awesome-skills`: https://github.com/sickn33/agentic-awesome-skills
- `Prat011/awesome-llm-skills`: https://github.com/Prat011/awesome-llm-skills
- `bradAGI/awesome-cli-coding-agents`: https://github.com/bradagi/awesome-cli-coding-agents
