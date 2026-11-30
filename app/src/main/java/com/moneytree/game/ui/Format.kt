package com.moneytree.game.ui

import java.util.Locale
import kotlin.math.abs

private val suffixes = listOf("", "K", "M", "B", "T", "Qa", "Qi")

fun formatNumber(value: Double): String {
    if (value.isNaN()) return "0"
    val v = abs(value)
    if (v < 1000.0) {
        return if (v == Math.floor(v)) String.format(Locale.US, "%d", value.toLong())
        else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
    var scaled = value
    var i = 0
    while (abs(scaled) >= 1000.0 && i < suffixes.lastIndex) {
        scaled /= 1000.0
        i++
    }
    if (abs(scaled) >= 1000.0) return String.format(Locale.US, "%.2e", value)
    return String.format(Locale.US, "%.2f%s", scaled, suffixes[i])
}

fun formatDuration(seconds: Double): String {
    val total = seconds.toLong()
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m ${s}s"
        else -> "${s}s"
    }
}
