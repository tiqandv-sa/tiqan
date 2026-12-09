package sa.tiqandv.tiqan.cap.root

import android.os.SystemClock
import sa.tiqandv.tiqan.core.cap.root.RootPort
import sa.tiqandv.tiqan.core.cap.root.RootRun
import sa.tiqandv.tiqan.core.device.shell.SuAnswer
import sa.tiqandv.tiqan.core.device.shell.TermuxHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RootCommands(
    private val su: () -> String?,
    private val allowed: () -> Boolean,
    private val refused: (SuAnswer?) -> Unit,
) : RootPort {
    override suspend fun run(command: String, timeoutMs: Long): RootRun = withContext(Dispatchers.IO) {
        if (!allowed()) return@withContext RootRun.Denied
        val started = SystemClock.elapsedRealtime()
        
        // Use Termux HTTP API for Android System Commands and Scripts
        val (exitCode, output) = TermuxHttp.executeCommand(command)
        
        val duration = SystemClock.elapsedRealtime() - started
        
        if (exitCode == -1) {
            refused(SuAnswer.Denied)
            return@withContext RootRun.Denied
        }
        
        RootRun.Done(exitCode, false, output.trimEnd(), "", 0, duration)
    }
}
