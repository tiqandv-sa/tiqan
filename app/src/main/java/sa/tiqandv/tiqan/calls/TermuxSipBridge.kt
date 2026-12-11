package sa.tiqandv.tiqan.calls

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import sa.tiqandv.tiqan.cap.phone.setup.RootShell
import sa.tiqandv.tiqan.core.device.shell.SuProbe
import java.util.concurrent.TimeUnit

/**
 * Direct bridge to the user's Termux SIP IVR & Voice Bridge workspace
 * (`/data/data/com.termux/files/home/bridge_workspace/sip/`) for Android 10+ devices
 * with APatch/root access where Android 12+ CALL_COMPANION_APP APIs are unavailable.
 */
object TermuxSipBridge {
    const val TERMUX_PYTHON = "/data/data/com.termux/files/usr/bin/python3"
    const val SIP_DIR = "/data/data/com.termux/files/home/bridge_workspace/sip"
    const val SIP_CTL = "$SIP_DIR/sip_ctl.py"
    const val SIM_WATCH = "$SIP_DIR/sim_watch.py"
    const val SIM_WATCH_LOG = "$SIP_DIR/sim_watch.log"
    const val ROUTES_FILE = "$SIP_DIR/routes.json"
    const val STATE_FILE = "$SIP_DIR/state.json"

    data class Result(val ok: Boolean, val exitCode: Int, val output: String)

    private fun shellQuote(arg: String): String = "'" + arg.replace("'", "'\"'\"'") + "'"

    suspend fun execRoot(command: String, timeoutMs: Long = 10_000L): Result = withContext(Dispatchers.IO) {
        val su = RootShell.su() ?: return@withContext Result(false, -1, "su not found")
        val process = runCatching { RootShell.start(SuProbe.rootArgs(su, command)) }.getOrElse {
            return@withContext Result(false, -1, it.message ?: "failed to start su")
        }
        val outFuture = RootShell.collect(process.inputStream)
        val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
        if (!finished) process.destroyForcibly()
        val output = runCatching { outFuture.get(1, TimeUnit.SECONDS) }.getOrDefault("").trim()
        val code = if (finished) process.exitValue() else -1
        Result(finished && code == 0, code, output)
    }

    suspend fun isAvailable(): Boolean =
        execRoot("test -f ${shellQuote(SIP_CTL)} && test -x ${shellQuote(TERMUX_PYTHON)}").ok

    suspend fun status(): Result =
        execRoot("${shellQuote(TERMUX_PYTHON)} ${shellQuote(SIP_CTL)} status")

    suspend fun triggerDtmf(digit: String, overridePhone: String? = null): Result {
        val extra = overridePhone?.takeIf { it.isNotBlank() }?.let { " ${shellQuote(it)}" }.orEmpty()
        return execRoot("${shellQuote(TERMUX_PYTHON)} ${shellQuote(SIP_CTL)} dtmf ${shellQuote(digit)}$extra")
    }

    suspend fun refer(target: String): Result =
        execRoot("${shellQuote(TERMUX_PYTHON)} ${shellQuote(SIP_CTL)} refer ${shellQuote(target)}")

    suspend fun dial(number: String): Result {
        val uri = if (":" in number) number else "tel:$number"
        return execRoot("am start -a android.intent.action.CALL -d ${shellQuote(uri)}")
    }

    suspend fun answer(): Result =
        execRoot("cmd telecom accept-ringer-call || input keyevent KEYCODE_HEADSETHOOK")

    suspend fun hangup(): Result =
        execRoot("cmd telecom end-call || input keyevent KEYCODE_ENDCALL")

    suspend fun startWatcher(autoAnswer: Boolean = true): Result {
        val flag = if (autoAnswer) " --auto-answer" else ""
        return execRoot(
            "nohup ${shellQuote(TERMUX_PYTHON)} ${shellQuote(SIM_WATCH)} watch$flag >${shellQuote(SIM_WATCH_LOG)} 2>&1 &",
        )
    }

    suspend fun stopWatcher(): Result =
        execRoot("pkill -f sim_watch.py || true")

    suspend fun isWatcherRunning(): Boolean =
        execRoot("ps -ef | grep sim_watch.py | grep -v grep").ok
}
