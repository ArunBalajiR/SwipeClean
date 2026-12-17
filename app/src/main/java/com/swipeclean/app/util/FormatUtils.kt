package com.swipeclean.app.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object FormatUtils {

    private val dateFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    }

    private val monthLabelFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("MMM yyyy", Locale.getDefault())
    }

    private val monthKeyFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM", Locale.US)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.1f GB", bytes / gb)
            bytes >= 100 * mb -> String.format(Locale.US, "%d MB", (bytes / mb).roundToInt())
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%d KB", (bytes / kb).roundToInt())
            else -> "$bytes B"
        }
    }

    fun formatDuration(durationMillis: Long): String {
        if (durationMillis <= 0L) return "0:00"
        val totalSeconds = (durationMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return "Unknown date"
        return dateFormatter.get()?.format(Date(millis)) ?: ""
    }

    fun toMonthKeyAndLabel(millis: Long): Pair<String, String> {
        if (millis <= 0L) return "0000-00" to "Unknown"
        val date = Date(millis)
        val key = monthKeyFormatter.get()?.format(date) ?: "0000-00"
        val label = monthLabelFormatter.get()?.format(date) ?: "Unknown"
        return key to label
    }
}
