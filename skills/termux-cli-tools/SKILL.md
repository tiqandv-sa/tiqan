---
name: termux-cli-tools
description: Run local coding agents, Termux-API commands, ADB wireless checks, and HuggingFace/GitHub model downloads on Android Termux without heavy environments. Use when working inside Termux or controlling Tiqan/local models from CLI.
---

# Termux & Local CLI Tools for Tiqan

Use lightweight POSIX shell commands and `SKILL.md` frontmatter discovery so small local models (like Gemma 4, FunctionGemma 270M, Qwen 2.5) stay fast and within context limits.

## 1. Progressive Skill Loading (Frontmatter First)
List only skill names and descriptions before loading full instructions:
```sh
sh skills/select-skill.sh
```
Read the full `SKILL.md` only for the skill you actually need:
```sh
cat skills/<skill-name>/SKILL.md
```

## 2. Local LiteRT-LM Models Directory
Tiqan searches `/sdcard/tiqan-models/` and `/sdcard/Download/` for `.litertlm` files:
```sh
ls -lh /sdcard/tiqan-models/ /sdcard/Download/*.litertlm 2>/dev/null
```

## 3. Tiqan Local MCP Server
When Tiqan MCP is enabled on the phone, it listens on port `8765`:
```sh
curl -s http://127.0.0.1:8765/health || echo "MCP not listening"
```

## 4. Termux-API Quick Checks
- Battery: `termux-battery-status`
- Clipboard: `termux-clipboard-get` / `termux-clipboard-set`
- Storage access: `termux-setup-storage`
