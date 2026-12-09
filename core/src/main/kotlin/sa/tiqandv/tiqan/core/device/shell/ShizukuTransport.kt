package sa.tiqandv.tiqan.core.device.shell

/**
 * 手机内置助手走哪条通道启动。
 * [Auto] 优先用可用的 apatch,不行时按原有 root / 无线调试兜底;
 * [WirelessDebugging] 忽略 apatch,只走原有路线;
 * [apatch] 只走 apatch,绝不回落到 root 或无线调试。
 */
enum class ShellTransport {
    Auto,
    WirelessDebugging,
    APatch;

    companion object {
        fun parse(raw: String?): ShellTransport {
            val normalized = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return Auto
            return entries.firstOrNull { it.name.equals(normalized, ignoreCase = true) } ?: Auto
        }
    }
}

/** 平台上看到的 apatch 状态:有没有装、服务跑没跑、有没有给 Mika 授权。 */
data class apatchPlatformState(
    val installed: Boolean = false,
    val running: Boolean = false,
    val permissionGranted: Boolean = false,
) {
    val ready: Boolean get() = installed && running && permissionGranted

    fun failure(): BuiltinShellFailure = when {
        !installed -> BuiltinShellFailure.apatchNotInstalled
        !running -> BuiltinShellFailure.apatchNotRunning
        !permissionGranted -> BuiltinShellFailure.apatchPermissionNeeded
        else -> BuiltinShellFailure.apatchBindFailed
    }

    companion object {
        val Unavailable = apatchPlatformState()
    }
}
