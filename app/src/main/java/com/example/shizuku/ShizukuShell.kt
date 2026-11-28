package com.example.shizuku

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.model.LiveTerminalLine
import com.example.model.LogStream
import com.example.model.OptimizationCategory
import com.example.model.ShellLogEntry
import com.example.model.ShizukuState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import moe.shizuku.server.IRemoteProcess
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class CommandExecutionResult(
    val command: String,
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val durationMs: Long
) {
    val isSuccess: Boolean get() = exitCode == 0
    val combinedOutput: String
        get() = buildString {
            if (stdout.isNotBlank()) append(stdout.trimEnd())
            if (stderr.isNotBlank()) {
                if (isNotEmpty()) append('\n')
                append(stderr.trimEnd())
            }
        }
}

class ShizukuShell(private val context: Context) {

    companion object {
        private const val TAG = "ShizukuShell"
        private const val SHIZUKU_MANAGER_PKG = "moe.shizuku.privileged.api"
        private const val REQUEST_CODE_SHIZUKU = 1001
        private const val MAX_TERMINAL_LINES = 400
        private const val MAX_HISTORY_ENTRIES = 50
    }

    private val _state = MutableStateFlow<ShizukuState>(ShizukuState.Disconnected)
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    private val _terminalLines = MutableStateFlow<List<LiveTerminalLine>>(emptyList())
    val terminalLines: StateFlow<List<LiveTerminalLine>> = _terminalLines.asStateFlow()

    private val _commandHistory = MutableStateFlow<List<ShellLogEntry>>(emptyList())
    val commandHistory: StateFlow<List<ShellLogEntry>> = _commandHistory.asStateFlow()

    private val lineIdGen = AtomicLong(0L)
    private val entryIdGen = AtomicLong(0L)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    // Serialize privileged shell invocations that mutate system state when requested
    private val commandMutex = Mutex()
    private var listenersRegistered = false

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshState()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        refreshState()
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_CODE_SHIZUKU) {
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    appendTerminalLine(LogStream.INFO, "Shizuku permission granted.")
                } else {
                    appendTerminalLine(LogStream.STDERR, "Shizuku permission denied by user.")
                }
                refreshState()
            }
        }

    fun registerListeners() {
        if (listenersRegistered) return
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        listenersRegistered = true
        refreshState()
    }

    fun unregisterListeners() {
        if (!listenersRegistered) return
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        listenersRegistered = false
    }

    fun refreshState(): ShizukuState {
        val next = computeCurrentState()
        _state.value = next
        return next
    }

    private fun computeCurrentState(): ShizukuState {
        if (!isShizukuInstalled()) {
            return ShizukuState.NotInstalled
        }
        val binderAlive = try {
            Shizuku.pingBinder()
        } catch (t: Throwable) {
            Log.w(TAG, "pingBinder failed", t)
            false
        }
        if (!binderAlive) {
            return ShizukuState.Disconnected
        }
        if (Shizuku.isPreV11()) {
            return ShizukuState.Disconnected
        }
        val granted = try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (t: Throwable) {
            Log.w(TAG, "checkSelfPermission failed", t)
            false
        }
        if (!granted) {
            return ShizukuState.PermissionRequired
        }
        val uid = try {
            Shizuku.getUid()
        } catch (_: Throwable) {
            2000
        }
        val version = try {
            Shizuku.getVersion()
        } catch (_: Throwable) {
            13
        }
        return ShizukuState.Connected(uid = uid, serverVersion = version)
    }

    fun isShizukuInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo(SHIZUKU_MANAGER_PKG, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun requestPermission() {
        if (!Shizuku.pingBinder()) {
            appendTerminalLine(LogStream.STDERR, "Shizuku binder is not running.")
            refreshState()
            return
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            refreshState()
            return
        }
        try {
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
        } catch (t: Throwable) {
            appendTerminalLine(LogStream.STDERR, "Failed to request permission: ${t.message}")
        }
    }

    fun launchShizukuApp(): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_MANAGER_PKG)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun clearTerminal() {
        _terminalLines.value = emptyList()
    }

    fun appendTerminalLine(stream: LogStream, text: String) {
        val timestamp = formatNow()
        val entry = LiveTerminalLine(
            id = lineIdGen.incrementAndGet(),
            stream = stream,
            text = text,
            timestampLabel = timestamp
        )
        _terminalLines.update { current ->
            (current + entry).takeLast(MAX_TERMINAL_LINES)
        }
    }

    /**
     * Executes a shell command via Shizuku's IShizukuService binder and streams stdout/stderr
     * line-by-line in real time.
     */
    suspend fun executeStreaming(
        command: String,
        category: OptimizationCategory,
        recordInHistory: Boolean = true,
        streamToConsole: Boolean = true,
        onLine: ((LogStream, String) -> Unit)? = null
    ): CommandExecutionResult = withContext(Dispatchers.IO) {
        commandMutex.withLock {
            val currentState = refreshState()
            if (currentState !is ShizukuState.Connected) {
                val errMsg = when (currentState) {
                    ShizukuState.NotInstalled -> "Shizuku manager app is not installed."
                    ShizukuState.Disconnected -> "Shizuku service is not running. Start Shizuku via Wireless Debugging or ADB."
                    ShizukuState.PermissionRequired -> "Shizuku permission not granted."
                    is ShizukuState.Connected -> ""
                }
                if (streamToConsole) {
                    appendTerminalLine(LogStream.CMD, "$ $command")
                    appendTerminalLine(LogStream.STDERR, errMsg)
                }
                if (recordInHistory) {
                    recordHistory(
                        command = command,
                        category = category,
                        exitCode = -1,
                        durationMs = 0L,
                        output = errMsg
                    )
                }
                return@withLock CommandExecutionResult(
                    command = command,
                    exitCode = -1,
                    stdout = "",
                    stderr = errMsg,
                    durationMs = 0L
                )
            }

            val binder = Shizuku.getBinder()
            if (binder == null || !binder.pingBinder()) {
                val msg = "Shizuku binder became unavailable."
                if (streamToConsole) {
                    appendTerminalLine(LogStream.CMD, "$ $command")
                    appendTerminalLine(LogStream.STDERR, msg)
                }
                refreshState()
                if (recordInHistory) {
                    recordHistory(command, category, -1, 0L, msg)
                }
                return@withLock CommandExecutionResult(command, -1, "", msg, 0L)
            }

            if (streamToConsole) {
                appendTerminalLine(LogStream.CMD, "$ $command")
            }

            val startMs = System.currentTimeMillis()
            var remoteProcess: IRemoteProcess? = null
            val stdoutBuilder = StringBuilder()
            val stderrBuilder = StringBuilder()

            try {
                val service = IShizukuService.Stub.asInterface(binder)
                remoteProcess = service.newProcess(arrayOf("sh", "-c", command), null, null)

                // Close stdin immediately so commands never block waiting for input
                runCatching {
                    remoteProcess.outputStream?.close()
                }

                val stdoutPfd = remoteProcess.inputStream
                val stderrPfd = remoteProcess.errorStream

                val exitCode = coroutineScope {
                    val outJob = async(Dispatchers.IO) {
                        readStreamLines(stdoutPfd) { line ->
                            stdoutBuilder.appendLine(line)
                            if (streamToConsole) {
                                appendTerminalLine(LogStream.STDOUT, line)
                            }
                            onLine?.invoke(LogStream.STDOUT, line)
                        }
                    }
                    val errJob = async(Dispatchers.IO) {
                        readStreamLines(stderrPfd) { line ->
                            stderrBuilder.appendLine(line)
                            if (streamToConsole) {
                                appendTerminalLine(LogStream.STDERR, line)
                            }
                            onLine?.invoke(LogStream.STDERR, line)
                        }
                    }

                    val code = remoteProcess.waitFor()
                    outJob.await()
                    errJob.await()
                    code
                }

                val duration = System.currentTimeMillis() - startMs
                val stdoutStr = stdoutBuilder.toString().trimEnd()
                val stderrStr = stderrBuilder.toString().trimEnd()
                val combined = buildString {
                    if (stdoutStr.isNotEmpty()) append(stdoutStr)
                    if (stderrStr.isNotEmpty()) {
                        if (isNotEmpty()) append('\n')
                        append(stderrStr)
                    }
                }

                if (streamToConsole) {
                    val statusStream = if (exitCode == 0) LogStream.INFO else LogStream.STDERR
                    appendTerminalLine(statusStream, "[exit $exitCode in ${duration}ms]")
                }

                if (recordInHistory) {
                    recordHistory(
                        command = command,
                        category = category,
                        exitCode = exitCode,
                        durationMs = duration,
                        output = combined.ifEmpty { "(no output)" }
                    )
                }

                CommandExecutionResult(
                    command = command,
                    exitCode = exitCode,
                    stdout = stdoutStr,
                    stderr = stderrStr,
                    durationMs = duration
                )
            } catch (ce: CancellationException) {
                runCatching { remoteProcess?.destroy() }
                throw ce
            } catch (t: Throwable) {
                val duration = System.currentTimeMillis() - startMs
                val errMsg = t.message ?: t.javaClass.simpleName
                if (streamToConsole) {
                    appendTerminalLine(LogStream.STDERR, "Execution error: $errMsg")
                }
                if (recordInHistory) {
                    recordHistory(command, category, -1, duration, errMsg)
                }
                CommandExecutionResult(
                    command = command,
                    exitCode = -1,
                    stdout = stdoutBuilder.toString().trimEnd(),
                    stderr = errMsg,
                    durationMs = duration
                )
            } finally {
                runCatching { remoteProcess?.destroy() }
            }
        }
    }

    private fun readStreamLines(
        pfd: ParcelFileDescriptor?,
        onLine: (String) -> Unit
    ) {
        if (pfd == null) return
        ParcelFileDescriptor.AutoCloseInputStream(pfd).use { input ->
            BufferedReader(InputStreamReader(input)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    onLine(line)
                }
            }
        }
    }

    private fun recordHistory(
        command: String,
        category: OptimizationCategory,
        exitCode: Int,
        durationMs: Long,
        output: String
    ) {
        val preview = output.lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.take(140)
            ?: "(no output)"
        val entry = ShellLogEntry(
            id = entryIdGen.incrementAndGet(),
            command = command,
            category = category,
            timestampLabel = formatNow(),
            exitCode = exitCode,
            durationMs = durationMs,
            outputPreview = preview,
            fullOutput = output
        )
        _commandHistory.update { current ->
            (listOf(entry) + current).take(MAX_HISTORY_ENTRIES)
        }
    }

    private fun formatNow(): String = synchronized(timeFormat) {
        timeFormat.format(Date())
    }
}
