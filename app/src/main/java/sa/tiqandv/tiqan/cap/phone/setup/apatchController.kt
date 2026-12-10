package sa.tiqandv.tiqan.cap.phone.setup

import android.content.Context
import android.os.Process
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import sa.tiqandv.tiqan.cap.phone.shell.HelperHub
import sa.tiqandv.tiqan.core.device.shell.BuiltinShellFailure
import sa.tiqandv.tiqan.core.device.shell.HelperHandoff
import sa.tiqandv.tiqan.core.device.shell.SuProbe
import sa.tiqandv.tiqan.core.device.shell.apatchPlatformState
import java.util.concurrent.TimeUnit

class apatchController(
    private val context: Context,
    private val hub: HelperHub,
    private val scope: CoroutineScope,
    private val onChanged: () -> Unit
) {
    private val _state = MutableStateFlow(probeState())
    val state: StateFlow<apatchPlatformState> = _state

    private fun probeState(): apatchPlatformState {
        val hasSu = RootShell.su() != null
        return apatchPlatformState(installed = hasSu, running = hasSu, permissionGranted = hasSu)
    }

    fun openGrantPermissionOrApp(context: Context): Boolean {
        return true
    }

    suspend fun refresh(): apatchPlatformState {
        val next = withContext(Dispatchers.IO) { probeState() }
        if (next != _state.value) {
            _state.value = next
            onChanged()
        }
        return next
    }

    fun start(refreshNow: Boolean = false) {
        if (refreshNow) {
            _state.value = probeState()
        }
    }

    suspend fun launchHelper(): BuiltinShellFailure? = withContext(Dispatchers.IO) {
        val su = RootShell.su() ?: return@withContext BuiltinShellFailure.apatchNotInstalled
        val app = context.applicationContext
        val command = HelperHandoff.rootCommand(
            app.applicationInfo.sourceDir,
            app.packageName,
            Process.myUid(),
            ownCertPin(app),
        )
        val p = runCatching { RootShell.start(SuProbe.shellArgs(su, command)) }.getOrNull()
            ?: return@withContext BuiltinShellFailure.apatchBindFailed
        try {
            val uid = runCatching { RootShell.readUid(p, 15_000L) }.getOrNull()
            if (uid != HelperHandoff.SHELL_UID) {
                return@withContext BuiltinShellFailure.apatchBindFailed
            }
            p.outputStream.apply {
                write(HelperHandoff.stdinLine(hub.issueLaunchNonce()))
                flush()
            }
            null
        } catch (_: Throwable) {
            BuiltinShellFailure.apatchBindFailed
        } finally {
            runCatching { p.outputStream.close() }
            if (!p.waitFor(2, TimeUnit.SECONDS)) p.destroy()
        }
    }

    fun prepareStop(): Boolean {
        return true
    }

    fun unbindService() {}
    fun stopHelper() {}
}
