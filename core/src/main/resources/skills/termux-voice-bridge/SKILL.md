---
name: termux-voice-bridge
display: Termux 桥与 SIP IVR
description: 经 Termux 本地桥控制 SIP 电话、IVR 菜单与本地服务器
aliases: ["Termux 电话", "SIP 桥", "IVR 菜单", "本地桥服务器", "电话桥"]
terms: ["Termux", "SIP", "IVR", "bridge", "sipctl", "桥接", "电话", "服务器", "端口", "路由表"]
apps: ["termux"]
---
## 入口
本地桥都在 Termux 家目录里,不走界面点按:
- SIP/IVR 工作区:`/data/data/com.termux/files/home/bridge_workspace/sip/`,主控 `sip_ctl.py`,菜单 `routes.json`,状态 `state.json`,日志 `events.log`。
- 可选桥服务器:`/data/data/com.termux/files/home/bridge/server.py`;Android 10(API 29)没有 `CALL_COMPANION_APP`,电话只能走这条 Termux 路。
- 先读 `knowledge/apps/termux/APP.md` 的已知现象,再按下面步骤做;要连别的手机应用时互链由 `apps` 回指保证。

## 步骤
1. 只读勘查先行:看 `state.json` 有没有活通话、`events.log` 最近事件、`routes.json` 的按键表;同时 `dumpsys telecom` 看系统层状态。
2. 经根路径运行,解释器固定用 Termux 的 python3:`su -c '/data/data/com.termux/files/usr/bin/python3 .../sip_ctl.py status'` 看状态;菜单按键用 `dtmf <键> <号码>`,转呼用 `refer <号码>`。
3. 监听器先单次后常驻:`sim_watch.py once` 确认一轮没问题,再用 `nohup ... watch --auto-answer` 放后台;起完用进程列表确认只剩一个。
4. 通话动作兜底:`cmd telecom accept-ringer-call` 或 `KEYCODE_HEADSETHOOK` 接听,`cmd telecom end-call` 或 `KEYCODE_ENDCALL` 挂断;拨出用 `CALL` 意图,号码必须是用户这次给的。
5. 改 `routes.json` 先备份再校验 JSON,改完回读确认;当前按键:0 录音、1 销售、2 支持、3 转指定号码、4 在线服务发链接、5 挂断。
6. 收尾报告:桥状态、监听器是否单实例、执行过的按键/转呼、备份位置。

## 容易出错的地方
- 路径写错会静默跑错目录;每次执行前先确认 `sip_ctl.py`、`routes.json` 真实存在。
- 后台监听起过两次会双份应答;起之前先查进程,已在跑就不要再起。
- 未经用户确认就拨打客户号码、发送任何外发消息,都不能做;先确认号码与目的。
- 桥服务器的密钥只存在本机文件里,不要写进技能、日志或报告;接口返回 401 说明密钥不对,先重读本机配置。
- 改菜单时直接覆盖文件会丢按键定义;必须先备份,JSON 不合法就不要保存。

## 怎样算办成
状态查询返回当前通话与菜单表,单次监听跑通一轮,后台监听确认单实例;每个通话动作都能在 `events.log` 或系统电话状态里对上结果。

## 什么时候停下交给用户
找不到桥工作区、需要新号码的外拨、修改按键路由、或要重启长期服务时,停下问用户;本地密钥缺失时让用户先在 Termux 里启动桥服务。
