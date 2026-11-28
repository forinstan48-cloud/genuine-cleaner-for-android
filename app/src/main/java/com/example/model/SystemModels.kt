package com.example.model

enum class AppTab {
    DASHBOARD,
    TUNE_UP,
    APP_GUARD,
    DEBLOAT
}

sealed interface ShizukuState {
    data object NotInstalled : ShizukuState
    data object Disconnected : ShizukuState
    data object PermissionRequired : ShizukuState
    data class Connected(
        val uid: Int,
        val serverVersion: Int
    ) : ShizukuState {
        val isRoot: Boolean get() = uid == 0
        val privilegeLabel: String get() = if (isRoot) "Root (UID 0)" else "ADB Shell (UID $uid)"
    }
}

enum class LogStream {
    CMD,
    STDOUT,
    STDERR,
    INFO
}

data class LiveTerminalLine(
    val id: Long,
    val stream: LogStream,
    val text: String,
    val timestampLabel: String
)

enum class OptimizationCategory {
    ART_COMPILE,
    FSTRIM,
    FREEZER,
    ANIMATION,
    APP_GUARD,
    DEBLOAT,
    SYSTEM_PROBE
}

data class ShellLogEntry(
    val id: Long,
    val command: String,
    val category: OptimizationCategory,
    val timestampLabel: String,
    val exitCode: Int?,
    val durationMs: Long,
    val outputPreview: String,
    val fullOutput: String
) {
    val isSuccess: Boolean get() = exitCode == 0
}

data class DeviceInfoSnapshot(
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val sdkInt: Int,
    val securityPatch: String,
    val primaryAbi: String
)

data class TuneUpState(
    val isArtCompiling: Boolean = false,
    val artStatusText: String = "Not run this session",
    val isTrimming: Boolean = false,
    val trimStatusText: String = "Not run this session",
    val freezerEnabled: Boolean? = null,
    val isCheckingFreezer: Boolean = false,
    val windowAnimationScale: Float? = null,
    val transitionAnimationScale: Float? = null,
    val animatorDurationScale: Float? = null,
    val isUpdatingAnimation: Boolean = false
) {
    val currentScaleLabel: String
        get() {
            val w = windowAnimationScale ?: return "Unknown"
            return "${trimFloat(w)}x"
        }

    val isFastScaleActive: Boolean
        get() = windowAnimationScale == 0.5f &&
            transitionAnimationScale == 0.5f &&
            animatorDurationScale == 0.5f

    private fun trimFloat(value: Float): String {
        return if (value % 1f == 0f) value.toInt().toString() else value.toString()
    }
}

enum class AppOpsMode {
    ALLOW,
    IGNORE,
    UNKNOWN
}

data class AppGuardItem(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val runAnyInBackground: AppOpsMode = AppOpsMode.UNKNOWN,
    val wakeLock: AppOpsMode = AppOpsMode.UNKNOWN,
    val isUpdating: Boolean = false
) {
    val isRestricted: Boolean
        get() = runAnyInBackground == AppOpsMode.IGNORE || wakeLock == AppOpsMode.IGNORE
}

enum class AppGuardFilter {
    ALL,
    RESTRICTED,
    UNRESTRICTED
}

data class DebloatAppItem(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val isEnabled: Boolean,
    val isToggling: Boolean = false
)

enum class DebloatFilter {
    ALL,
    ENABLED,
    FROZEN
}

data class OptimizationSummary(
    val artStatus: String = "Idle",
    val trimStatus: String = "Idle",
    val freezerEnabled: Boolean? = null,
    val animationScaleLabel: String = "Unknown",
    val restrictedAppsCount: Int = 0,
    val frozenSystemAppsCount: Int = 0,
    val totalCommandsExecuted: Int = 0,
    val successfulCommandsCount: Int = 0
)
