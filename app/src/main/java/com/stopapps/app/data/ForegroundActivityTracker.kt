package com.stopapps.app.data

/**
 * Reconstructs the foreground package from UsageEvents without confusing
 * activity transitions inside the same app. A package stays protected while
 * any of its resumed activities remains active.
 */
internal class ForegroundActivityTracker {
    private data class ActiveActivity(val packageName: String, val timestamp: Long)
    private val active = linkedMapOf<String, ActiveActivity>()

    fun record(
        packageName: String?,
        className: String?,
        timestamp: Long,
        resumed: Boolean
    ) {
        if (packageName.isNullOrBlank()) return
        val activityKey = packageName + "/" + className.orEmpty()
        if (resumed) {
            active[activityKey] = ActiveActivity(packageName, timestamp)
        } else {
            val existing = active[activityKey]
            if (existing != null && timestamp >= existing.timestamp) {
                active.remove(activityKey)
            }
        }
    }

    fun foregroundPackage(): String? =
        active.values.maxByOrNull { it.timestamp }?.packageName
}
