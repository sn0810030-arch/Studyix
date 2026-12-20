package com.example.util

import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

fun formatRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val diff = (nowMillis - timestampMillis).coerceAtLeast(0L)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(diff)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    return when {
        seconds < 45 -> "now"
        minutes < 60 -> "${minutes}m"
        hours < 24 -> "${hours}h"
        days < 7 -> "${days}d"
        else -> "${days / 7}w"
    }
}

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return String.format(Locale.US, "%d:%02d", m, s)
}

fun formatCount(value: Int): String {
    return when {
        value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
        value >= 10_000 -> String.format(Locale.US, "%.0fK", value / 1_000.0)
        value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0)
        else -> value.toString()
    }
}

fun sanitizeUsername(raw: String): String {
    return raw.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_.]"), "")
}

fun generateInviteCode(seedName: String): String {
    val clean = seedName.uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "").take(5).ifEmpty { "SQUAD" }
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val suffix = buildString {
        repeat(4) { i ->
            val idx = abs((seedName.hashCode() * 31 + System.nanoTime() + i * 97).toInt()) % chars.length
            append(chars[idx])
        }
    }
    return "SQX-$clean-$suffix"
}
