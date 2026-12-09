package tachiyomi.core.common.util.system

import android.util.Log

enum class LogPriority(val priorityInt: Int) {
    VERBOSE(Log.VERBOSE),
    DEBUG(Log.DEBUG),
    INFO(Log.INFO),
    WARN(Log.WARN),
    ERROR(Log.ERROR),
}

inline fun Any.logcat(
    priority: LogPriority = LogPriority.DEBUG,
    throwable: Throwable? = null,
    message: () -> String,
) {
    val tag = this::class.java.simpleName.ifBlank { "CrimsonAngel" }
    val msg = if (throwable != null) "${message()}\n${Log.getStackTraceString(throwable)}" else message()
    Log.println(priority.priorityInt, tag, msg)
}
