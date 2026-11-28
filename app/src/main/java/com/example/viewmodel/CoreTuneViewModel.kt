package com.example.viewmodel

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.AppGuardFilter
import com.example.model.AppGuardItem
import com.example.model.AppOpsMode
import com.example.model.AppTab
import com.example.model.DebloatAppItem
import com.example.model.DebloatFilter
import com.example.model.DeviceInfoSnapshot
import com.example.model.LiveTerminalLine
import com.example.model.LogStream
import com.example.model.OptimizationCategory
import com.example.model.OptimizationSummary
import com.example.model.ShellLogEntry
import com.example.model.ShizukuState
import com.example.model.TuneUpState
import com.example.shizuku.ShizukuShell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CoreTuneViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private val VALID_PACKAGE_REGEX = Regex("^[a-zA-Z0-9._]+$")

        private val PROTECTED_CORE_PACKAGES = setOf(
            "com.android.systemui",
            "com.android.settings",
            "com.android.phone",
            "com.google.android.gms",
            "com.android.vending",
            "android",
            "com.android.providers.settings",
            "com.android.shell",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "moe.shizuku.privileged.api"
        )
    }

    private val shell = ShizukuShell(application.applicationContext)
    private val packageManager: PackageManager = application.packageManager
    private val selfPackageName: String = application.packageName

    private val _selectedTab = MutableStateFlow(AppTab.DASHBOARD)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    val shizukuState: StateFlow<ShizukuState> = shell.state
    val terminalLines: StateFlow<List<LiveTerminalLine>> = shell.terminalLines
    val commandHistory: StateFlow<List<ShellLogEntry>> = shell.commandHistory

    val lastFiveCommands: StateFlow<List<ShellLogEntry>> = shell.commandHistory
        .map { it.take(5) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deviceInfo: StateFlow<DeviceInfoSnapshot> = MutableStateFlow(
        DeviceInfoSnapshot(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidRelease = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Build.VERSION.SECURITY_PATCH
            } else {
                "N/A"
            },
            primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
        )
    ).asStateFlow()

    private val _tuneUpState = MutableStateFlow(TuneUpState())
    val tuneUpState: StateFlow<TuneUpState> = _tuneUpState.asStateFlow()

    private val _artLiveProgressLine = MutableStateFlow<String?>(null)
    val artLiveProgressLine: StateFlow<String?> = _artLiveProgressLine.asStateFlow()

    // App Guard state
    private val _appGuardApps = MutableStateFlow<List<AppGuardItem>>(emptyList())
    private val _appGuardSearch = MutableStateFlow("")
    val appGuardSearch: StateFlow<String> = _appGuardSearch.asStateFlow()

    private val _appGuardFilter = MutableStateFlow(AppGuardFilter.ALL)
    val appGuardFilter: StateFlow<AppGuardFilter> = _appGuardFilter.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    val filteredAppGuardApps: StateFlow<List<AppGuardItem>> = combine(
        _appGuardApps,
        _appGuardSearch,
        _appGuardFilter
    ) { apps, query, filter ->
        val trimmed = query.trim().lowercase()
        apps.filter { item ->
            val matchesQuery = trimmed.isEmpty() ||
                item.appName.lowercase().contains(trimmed) ||
                item.packageName.lowercase().contains(trimmed)
            val matchesFilter = when (filter) {
                AppGuardFilter.ALL -> true
                AppGuardFilter.RESTRICTED -> item.isRestricted
                AppGuardFilter.UNRESTRICTED -> !item.isRestricted
            }
            matchesQuery && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Debloat state
    private val _debloatApps = MutableStateFlow<List<DebloatAppItem>>(emptyList())
    private val _debloatSearch = MutableStateFlow("")
    val debloatSearch: StateFlow<String> = _debloatSearch.asStateFlow()

    private val _debloatFilter = MutableStateFlow(DebloatFilter.ALL)
    val debloatFilter: StateFlow<DebloatFilter> = _debloatFilter.asStateFlow()

    private val _isLoadingSystemApps = MutableStateFlow(false)
    val isLoadingSystemApps: StateFlow<Boolean> = _isLoadingSystemApps.asStateFlow()

    val filteredDebloatApps: StateFlow<List<DebloatAppItem>> = combine(
        _debloatApps,
        _debloatSearch,
        _debloatFilter
    ) { apps, query, filter ->
        val trimmed = query.trim().lowercase()
        apps.filter { item ->
            val matchesQuery = trimmed.isEmpty() ||
                item.appName.lowercase().contains(trimmed) ||
                item.packageName.lowercase().contains(trimmed)
            val matchesFilter = when (filter) {
                DebloatFilter.ALL -> true
                DebloatFilter.ENABLED -> item.isEnabled
                DebloatFilter.FROZEN -> !item.isEnabled
            }
            matchesQuery && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dashboard Optimization Summary
    val optimizationSummary: StateFlow<OptimizationSummary> = combine(
        _tuneUpState,
        _appGuardApps,
        _debloatApps,
        shell.commandHistory
    ) { tune, guardApps, sysApps, history ->
        OptimizationSummary(
            artStatus = tune.artStatusText,
            trimStatus = tune.trimStatusText,
            freezerEnabled = tune.freezerEnabled,
            animationScaleLabel = tune.currentScaleLabel,
            restrictedAppsCount = guardApps.count { it.isRestricted },
            frozenSystemAppsCount = sysApps.count { !it.isEnabled },
            totalCommandsExecuted = history.size,
            successfulCommandsCount = history.count { it.isSuccess }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OptimizationSummary())

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        shell.registerListeners()
        loadInstalledUserApps()
        loadSystemApps()

        viewModelScope.launch {
            shizukuState.collect { state ->
                if (state is ShizukuState.Connected) {
                    probeSystemTuneUpState()
                    refreshAppOpsBatch()
                }
            }
        }
    }

    override fun onCleared() {
        shell.unregisterListeners()
        super.onCleared()
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun requestShizukuPermission() {
        shell.requestPermission()
    }

    fun openShizukuApp() {
        if (!shell.launchShizukuApp()) {
            _snackbarMessage.value = "Shizuku manager app is not installed on this device."
        }
    }

    fun refreshShizukuConnection() {
        val state = shell.refreshState()
        if (state is ShizukuState.Connected) {
            viewModelScope.launch {
                probeSystemTuneUpState()
                refreshAppOpsBatch()
            }
        }
    }

    fun clearTerminal() {
        shell.clearTerminal()
    }

    // =========================================================================
    // Module 1: System Tune-Up Engine
    // =========================================================================

    fun probeSystemTuneUpState() {
        if (shizukuState.value !is ShizukuState.Connected) return
        viewModelScope.launch {
            _tuneUpState.update { it.copy(isCheckingFreezer = true, isUpdatingAnimation = true) }

            val freezerRes = shell.executeStreaming(
                command = "device_config get activity_manager use_freezer",
                category = OptimizationCategory.FREEZER,
                recordInHistory = false,
                streamToConsole = false
            )
            val freezerVal = when (freezerRes.stdout.trim().lowercase()) {
                "true" -> true
                "false" -> false
                else -> null
            }

            val animRes = shell.executeStreaming(
                command = "settings get global window_animation_scale && settings get global transition_animation_scale && settings get global animator_duration_scale",
                category = OptimizationCategory.ANIMATION,
                recordInHistory = false,
                streamToConsole = false
            )
            val lines = animRes.stdout.lines().map { it.trim() }
            val wScale = parseScale(lines.getOrNull(0))
            val tScale = parseScale(lines.getOrNull(1))
            val aScale = parseScale(lines.getOrNull(2))

            _tuneUpState.update {
                it.copy(
                    freezerEnabled = freezerVal,
                    isCheckingFreezer = false,
                    windowAnimationScale = wScale,
                    transitionAnimationScale = tScale,
                    animatorDurationScale = aScale,
                    isUpdatingAnimation = false
                )
            }
        }
    }

    fun runArtAppCompiler() {
        if (_tuneUpState.value.isArtCompiling) return
        viewModelScope.launch {
            _tuneUpState.update {
                it.copy(isArtCompiling = true, artStatusText = "Compiling (speed-profile)...")
            }
            _artLiveProgressLine.value = "Starting ART speed-profile compilation..."

            val res = shell.executeStreaming(
                command = "cmd package compile -m speed-profile -a",
                category = OptimizationCategory.ART_COMPILE,
                recordInHistory = true,
                streamToConsole = true
            ) { _, line ->
                if (line.isNotBlank()) {
                    _artLiveProgressLine.value = line
                }
            }

            val status = if (res.isSuccess) {
                "Compiled in ${formatDuration(res.durationMs)}"
            } else {
                "Failed (exit ${res.exitCode})"
            }
            _artLiveProgressLine.value = null
            _tuneUpState.update {
                it.copy(isArtCompiling = false, artStatusText = status)
            }
            _snackbarMessage.value = if (res.isSuccess) {
                "ART speed-profile compilation finished"
            } else {
                "ART compile failed: ${res.stderr.ifBlank { "exit ${res.exitCode}" }}"
            }
        }
    }

    fun runFlashTrim() {
        if (_tuneUpState.value.isTrimming) return
        viewModelScope.launch {
            _tuneUpState.update { it.copy(isTrimming = true, trimStatusText = "Running fstrim...") }
            val res = shell.executeStreaming(
                command = "sm fstrim",
                category = OptimizationCategory.FSTRIM,
                recordInHistory = true,
                streamToConsole = true
            )
            val status = if (res.isSuccess) {
                "Trimmed (${formatDuration(res.durationMs)})"
            } else {
                "Failed (exit ${res.exitCode})"
            }
            _tuneUpState.update {
                it.copy(isTrimming = false, trimStatusText = status)
            }
            _snackbarMessage.value = if (res.isSuccess) {
                "NAND flash TRIM completed"
            } else {
                "fstrim failed: ${res.stderr.ifBlank { "exit ${res.exitCode}" }}"
            }
        }
    }

    fun toggleFreezer(enable: Boolean) {
        if (_tuneUpState.value.isCheckingFreezer) return
        viewModelScope.launch {
            _tuneUpState.update { it.copy(isCheckingFreezer = true) }
            val valueStr = if (enable) "true" else "false"
            val putRes = shell.executeStreaming(
                command = "device_config put activity_manager use_freezer $valueStr",
                category = OptimizationCategory.FREEZER,
                recordInHistory = true,
                streamToConsole = true
            )
            val verifyRes = shell.executeStreaming(
                command = "device_config get activity_manager use_freezer",
                category = OptimizationCategory.FREEZER,
                recordInHistory = false,
                streamToConsole = true
            )
            val verified = when (verifyRes.stdout.trim().lowercase()) {
                "true" -> true
                "false" -> false
                else -> if (putRes.isSuccess) enable else _tuneUpState.value.freezerEnabled
            }
            _tuneUpState.update {
                it.copy(freezerEnabled = verified, isCheckingFreezer = false)
            }
            _snackbarMessage.value = if (putRes.isSuccess) {
                "Cached App Freezer ${if (verified == true) "enabled" else "disabled"}"
            } else {
                "Failed to update freezer state"
            }
        }
    }

    fun setAnimationScale(scale: Float) {
        if (_tuneUpState.value.isUpdatingAnimation) return
        viewModelScope.launch {
            _tuneUpState.update { it.copy(isUpdatingAnimation = true) }
            val scaleStr = if (scale == 1.0f) "1.0" else "0.5"
            val cmd = "settings put global window_animation_scale $scaleStr && " +
                "settings put global transition_animation_scale $scaleStr && " +
                "settings put global animator_duration_scale $scaleStr"
            val res = shell.executeStreaming(
                command = cmd,
                category = OptimizationCategory.ANIMATION,
                recordInHistory = true,
                streamToConsole = true
            )
            if (res.isSuccess) {
                _tuneUpState.update {
                    it.copy(
                        windowAnimationScale = scale,
                        transitionAnimationScale = scale,
                        animatorDurationScale = scale,
                        isUpdatingAnimation = false
                    )
                }
                _snackbarMessage.value = "Animation scale set to ${scaleStr}x"
            } else {
                _tuneUpState.update { it.copy(isUpdatingAnimation = false) }
                _snackbarMessage.value = "Failed to set animation scale"
            }
        }
    }

    // =========================================================================
    // Module 2: Strict Background & Wake-Lock Guard
    // =========================================================================

    fun updateAppGuardSearch(query: String) {
        _appGuardSearch.value = query
    }

    fun updateAppGuardFilter(filter: AppGuardFilter) {
        _appGuardFilter.value = filter
    }

    fun loadInstalledUserApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            val list = withContext(Dispatchers.IO) {
                val installed = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
                installed.asSequence()
                    .filter { info ->
                        val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                        val isUpdatedSystem = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                        !isSystem && !isUpdatedSystem && info.packageName != selfPackageName
                    }
                    .map { info ->
                        val label = runCatching { info.loadLabel(packageManager).toString() }
                            .getOrDefault(info.packageName)
                        val version = runCatching {
                            packageManager.getPackageInfo(info.packageName, 0).versionName ?: "1.0"
                        }.getOrDefault("1.0")
                        AppGuardItem(
                            packageName = info.packageName,
                            appName = label,
                            versionName = version
                        )
                    }
                    .sortedBy { it.appName.lowercase() }
                    .toList()
            }
            _appGuardApps.value = list
            _isLoadingApps.value = false
            if (shizukuState.value is ShizukuState.Connected) {
                refreshAppOpsBatch()
            }
        }
    }

    fun refreshAppOpsBatch() {
        if (shizukuState.value !is ShizukuState.Connected) return
        viewModelScope.launch {
            val bgIgnored = queryIgnoredPackagesForOp("RUN_ANY_IN_BACKGROUND")
            val wakeIgnored = queryIgnoredPackagesForOp("WAKE_LOCK")

            if (bgIgnored != null && wakeIgnored != null) {
                _appGuardApps.update { apps ->
                    apps.map { item ->
                        item.copy(
                            runAnyInBackground = if (item.packageName in bgIgnored) {
                                AppOpsMode.IGNORE
                            } else {
                                AppOpsMode.ALLOW
                            },
                            wakeLock = if (item.packageName in wakeIgnored) {
                                AppOpsMode.IGNORE
                            } else {
                                AppOpsMode.ALLOW
                            }
                        )
                    }
                }
            }
        }
    }

    private suspend fun queryIgnoredPackagesForOp(opName: String): Set<String>? {
        val res = shell.executeStreaming(
            command = "cmd appops query-op $opName ignore",
            category = OptimizationCategory.SYSTEM_PROBE,
            recordInHistory = false,
            streamToConsole = false
        )
        if (!res.isSuccess) return null
        return res.stdout.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && VALID_PACKAGE_REGEX.matches(it) }
            .toSet()
    }

    fun inspectSingleAppOps(packageName: String) {
        if (!isValidPackage(packageName)) return
        viewModelScope.launch {
            setAppGuardItemUpdating(packageName, true)
            val bgRes = shell.executeStreaming(
                command = "cmd appops get $packageName RUN_ANY_IN_BACKGROUND",
                category = OptimizationCategory.APP_GUARD,
                recordInHistory = false,
                streamToConsole = true
            )
            val wakeRes = shell.executeStreaming(
                command = "cmd appops get $packageName WAKE_LOCK",
                category = OptimizationCategory.APP_GUARD,
                recordInHistory = false,
                streamToConsole = true
            )
            val bgMode = parseAppOpsMode(bgRes.stdout)
            val wakeMode = parseAppOpsMode(wakeRes.stdout)
            _appGuardApps.update { apps ->
                apps.map {
                    if (it.packageName == packageName) {
                        it.copy(
                            runAnyInBackground = bgMode,
                            wakeLock = wakeMode,
                            isUpdating = false
                        )
                    } else {
                        it
                    }
                }
            }
        }
    }

    fun toggleRunAnyInBackground(packageName: String, allow: Boolean) {
        if (!isValidPackage(packageName)) return
        val modeArg = if (allow) "allow" else "ignore"
        viewModelScope.launch {
            setAppGuardItemUpdating(packageName, true)
            val res = shell.executeStreaming(
                command = "cmd appops set $packageName RUN_ANY_IN_BACKGROUND $modeArg",
                category = OptimizationCategory.APP_GUARD,
                recordInHistory = true,
                streamToConsole = true
            )
            _appGuardApps.update { apps ->
                apps.map {
                    if (it.packageName == packageName) {
                        it.copy(
                            runAnyInBackground = if (res.isSuccess) {
                                if (allow) AppOpsMode.ALLOW else AppOpsMode.IGNORE
                            } else {
                                it.runAnyInBackground
                            },
                            isUpdating = false
                        )
                    } else {
                        it
                    }
                }
            }
            _snackbarMessage.value = if (res.isSuccess) {
                "$packageName background: $modeArg"
            } else {
                "Failed to update RUN_ANY_IN_BACKGROUND for $packageName"
            }
        }
    }

    fun toggleWakeLock(packageName: String, allow: Boolean) {
        if (!isValidPackage(packageName)) return
        val modeArg = if (allow) "allow" else "ignore"
        viewModelScope.launch {
            setAppGuardItemUpdating(packageName, true)
            val res = shell.executeStreaming(
                command = "cmd appops set $packageName WAKE_LOCK $modeArg",
                category = OptimizationCategory.APP_GUARD,
                recordInHistory = true,
                streamToConsole = true
            )
            _appGuardApps.update { apps ->
                apps.map {
                    if (it.packageName == packageName) {
                        it.copy(
                            wakeLock = if (res.isSuccess) {
                                if (allow) AppOpsMode.ALLOW else AppOpsMode.IGNORE
                            } else {
                                it.wakeLock
                            },
                            isUpdating = false
                        )
                    } else {
                        it
                    }
                }
            }
            _snackbarMessage.value = if (res.isSuccess) {
                "$packageName wake lock: $modeArg"
            } else {
                "Failed to update WAKE_LOCK for $packageName"
            }
        }
    }

    fun forceStopApp(packageName: String) {
        if (!isValidPackage(packageName)) return
        viewModelScope.launch {
            setAppGuardItemUpdating(packageName, true)
            val res = shell.executeStreaming(
                command = "am force-stop $packageName",
                category = OptimizationCategory.APP_GUARD,
                recordInHistory = true,
                streamToConsole = true
            )
            setAppGuardItemUpdating(packageName, false)
            _snackbarMessage.value = if (res.isSuccess) {
                "Force-stopped $packageName"
            } else {
                "Failed to force-stop $packageName"
            }
        }
    }

    private fun setAppGuardItemUpdating(packageName: String, updating: Boolean) {
        _appGuardApps.update { apps ->
            apps.map {
                if (it.packageName == packageName) it.copy(isUpdating = updating) else it
            }
        }
    }

    // =========================================================================
    // Module 3: Safe OEM Debloater
    // =========================================================================

    fun updateDebloatSearch(query: String) {
        _debloatSearch.value = query
    }

    fun updateDebloatFilter(filter: DebloatFilter) {
        _debloatFilter.value = filter
    }

    fun loadSystemApps() {
        viewModelScope.launch {
            _isLoadingSystemApps.value = true
            val list = withContext(Dispatchers.IO) {
                val flags = PackageManager.GET_META_DATA or PackageManager.MATCH_DISABLED_COMPONENTS
                val installed = packageManager.getInstalledApplications(flags)
                installed.asSequence()
                    .filter { info ->
                        val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                        isSystem &&
                            info.packageName !in PROTECTED_CORE_PACKAGES &&
                            info.packageName != selfPackageName
                    }
                    .map { info ->
                        val label = runCatching { info.loadLabel(packageManager).toString() }
                            .getOrDefault(info.packageName)
                        val version = runCatching {
                            packageManager.getPackageInfo(
                                info.packageName,
                                PackageManager.MATCH_DISABLED_COMPONENTS
                            ).versionName ?: "sys"
                        }.getOrDefault("sys")
                        DebloatAppItem(
                            packageName = info.packageName,
                            appName = label,
                            versionName = version,
                            isEnabled = info.enabled
                        )
                    }
                    .sortedWith(compareBy<DebloatAppItem> { it.isEnabled }.thenBy { it.appName.lowercase() })
                    .toList()
            }
            _debloatApps.value = list
            _isLoadingSystemApps.value = false
        }
    }

    fun toggleSystemPackageFreeze(packageName: String, freeze: Boolean) {
        if (!isValidPackage(packageName) || packageName in PROTECTED_CORE_PACKAGES) return
        viewModelScope.launch {
            _debloatApps.update { apps ->
                apps.map { if (it.packageName == packageName) it.copy(isToggling = true) else it }
            }
            val cmd = if (freeze) {
                "pm disable-user --user 0 $packageName"
            } else {
                "pm enable $packageName"
            }
            val res = shell.executeStreaming(
                command = cmd,
                category = OptimizationCategory.DEBLOAT,
                recordInHistory = true,
                streamToConsole = true
            )
            val refreshedEnabled = withContext(Dispatchers.IO) {
                runCatching {
                    packageManager.getApplicationInfo(
                        packageName,
                        PackageManager.MATCH_DISABLED_COMPONENTS
                    ).enabled
                }.getOrDefault(!freeze)
            }
            _debloatApps.update { apps ->
                apps.map {
                    if (it.packageName == packageName) {
                        it.copy(
                            isEnabled = if (res.isSuccess) refreshedEnabled else it.isEnabled,
                            isToggling = false
                        )
                    } else {
                        it
                    }
                }
            }
            _snackbarMessage.value = if (res.isSuccess) {
                if (freeze) "Froze $packageName" else "Re-enabled $packageName"
            } else {
                "Package command failed: ${res.stderr.ifBlank { "exit ${res.exitCode}" }}"
            }
        }
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private fun isValidPackage(packageName: String): Boolean {
        return VALID_PACKAGE_REGEX.matches(packageName)
    }

    private fun parseScale(raw: String?): Float? {
        if (raw.isNullOrBlank() || raw == "null") return null
        return raw.toFloatOrNull()
    }

    private fun parseAppOpsMode(rawOutput: String): AppOpsMode {
        val lower = rawOutput.lowercase()
        return when {
            "ignore" in lower -> AppOpsMode.IGNORE
            "allow" in lower || "default" in lower || "no operations" in lower -> AppOpsMode.ALLOW
            else -> AppOpsMode.UNKNOWN
        }
    }

    private fun formatDuration(durationMs: Long): String {
        return if (durationMs < 1000L) {
            "${durationMs}ms"
        } else {
            String.format(java.util.Locale.US, "%.1fs", durationMs / 1000.0)
        }
    }
}
