---
name: termux
display: Termux
packages: ["com.termux"]
aliases: ["Termux", "终端模拟器", "Linux 终端", "本地桥"]
open: Termux
description: 终端模拟器与本地桥运行环境:SIP IVR 与开发服务
---
## 是什么
Termux 是 Android 上的 Linux 终端模拟器,包名 `com.termux`。本机电话桥(SIP IVR)与本地开发服务就跑在它的家目录里,入口与命令见技能 `skill:termux-voice-bridge`。

## 界面
启动后直接进入命令行会话,没有底部导航。会话标签在顶部横排,长按可新建或关闭会话;输入区是终端本身,历史上执行过的命令可用方向键翻。

## 功能
- **本地桥工作区**:`/data/data/com.termux/files/home/bridge_workspace/sip/` 里有主控、菜单表、状态与日志;可选桥服务器在 `/data/data/com.termux/files/home/bridge/`。跨应用执行这些命令的步骤在技能 `skill:termux-voice-bridge` 里。
- **本地服务**:桥服务器经本机回环地址提供接口,密钥只存本机文件;Python、Git 等工具可用 `pkg` 安装。
- **根路径操作**:读工作区常需要 `su -c` 与 Termux 自带解释器 `/data/data/com.termux/files/usr/bin/python3`。

## 已知现象
- Android 10 因缺少 `CALL_COMPANION_APP`,电话能力只能走 Termux 桥,不要尝试系统伴侣应用路线。
- 从后台拉起 Termux 界面常失败;要执行命令直接用根路径的 python3 与桥脚本,不要靠点界面。
- 后台监听脚本起两次会出现双份应答,起之前先查进程;改菜单表前先备份并验 JSON。
