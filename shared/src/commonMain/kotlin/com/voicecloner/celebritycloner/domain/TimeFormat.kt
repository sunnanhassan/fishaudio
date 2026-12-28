package com.voicecloner.celebritycloner.domain

import kotlinx.datetime.Instant

private fun parse(iso: String?): Instant? = iso?.let { runCatching { Instant.parse(it) }.getOrNull() }

/** "Just now", "3 mins ago", "2 hours ago", "5 days ago", or the date for anything older than 30 days. */
fun relativeTime(iso: String?, now: Instant): String {
    val then = parse(iso) ?: return ""
    val secs = (now - then).inWholeSeconds
    fun plural(n: Long, unit: String) = "$n $unit${if (n == 1L) "" else "s"} ago"
    return when {
        secs < 60 -> "Just now" // also covers small clock skew where `then` is in the future
        secs < 3_600 -> plural(secs / 60, "min")
        secs < 86_400 -> plural(secs / 3_600, "hour")
        secs < 30 * 86_400 -> plural(secs / 86_400, "day")
        else -> iso!!.take(10)
    }
}

/** Whole seconds from [now] until [iso]; 0 when it's already past or unparseable. */
fun secondsUntil(iso: String?, now: Instant): Long =
    parse(iso)?.let { (it - now).inWholeSeconds.coerceAtLeast(0) } ?: 0

/** 125 -> "2:05". */
fun formatClock(totalSeconds: Long): String {
    val s = totalSeconds.coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}
