package sa.tiqandv.tiqan.cap.phone.setup

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import sa.tiqandv.tiqan.core.device.shell.apatchPlatformState
import sa.tiqandv.tiqan.core.device.shell.BuiltinShellFailure
import sa.tiqandv.tiqan.core.device.shell.TermuxHttp

class apatchController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onChanged: () -> Unit
) {
    val state: StateFlow<apatchPlatformState> = MutableStateFlow(apatchPlatformState(installed = true, running = true, permissionGranted = true))

    fun openGrantPermissionOrApp(context: Context): Boolean {
        return true
    }

    suspend fun refresh(): apatchPlatformState {
        return state.value
    }
    
    fun start(refreshNow: Boolean = false) {
    }

    suspend fun launchHelper(): BuiltinShellFailure? {
        val cmd = "adb shell sh /sdcard/Android/data/sa.tiqandv.tiqan/files/usb-start.sh"
        val (code, _) = TermuxHttp.executeCommand("su -c '$cmd'")
        if (code == 0) return null
        return BuiltinShellFailure.apatchBindFailed
    }

    fun prepareStop(): Boolean {
        return true
    }
    
    fun unbindService() {}
    fun stopHelper() {}
}
