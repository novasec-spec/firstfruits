package com.novasec.firstfruits.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Pure rules, kept free of Android so they can be unit tested. */
object Rules {
    const val EMERGENCY_PHRASE = "I will come back to God today"
    const val EMERGENCY_WAIT_SECONDS = 30
    const val EMERGENCY_MINUTES = 10
    const val EMERGENCY_PER_DAY = 2
    const val TAKEAWAY_MIN_CHARS = 12
    private const val WORDS_PER_MINUTE = 240

    /** The "day" begins at [resetHour], so 1 AM still belongs to yesterday when resetHour = 4. */
    fun dayKey(nowMillis: Long, zone: ZoneId, resetHour: Int): LocalDate =
        Instant.ofEpochMilli(nowMillis).atZone(zone).minusHours(resetHour.toLong()).toLocalDate()

    /** Half the normal reading time of a chapter, at least one minute. */
    fun chapterMinSeconds(wordCount: Int): Int {
        val fullSeconds = wordCount * 60 / WORDS_PER_MINUTE
        return maxOf(60, fullSeconds / 2)
    }

    fun phraseMatches(typed: String): Boolean =
        normalize(typed) == normalize(EMERGENCY_PHRASE)

    private fun normalize(s: String) =
        s.lowercase().replace(Regex("[^a-z ]"), "").replace(Regex("\\s+"), " ").trim()

    fun takeawayOk(text: String) = text.trim().length >= TAKEAWAY_MIN_CHARS

    /** New streak after [day] is completed, given the last completed day. */
    fun nextStreak(lastComplete: LocalDate?, currentStreak: Int, day: LocalDate): Int = when {
        lastComplete == null -> 1
        lastComplete == day -> currentStreak
        lastComplete == day.minusDays(1) -> currentStreak + 1
        else -> 1
    }

    /** Streak to show today: it stays alive until a full day is missed. */
    fun visibleStreak(lastComplete: LocalDate?, streak: Int, today: LocalDate): Int =
        if (lastComplete != null && !lastComplete.isBefore(today.minusDays(1))) streak else 0

    /** Next chapter in a straight-through plan. Wraps from Revelation back to Genesis. */
    fun nextChapter(book: Int, chapter: Int, chapterCounts: List<Int>): Pair<Int, Int> =
        if (chapter < chapterCounts[book]) book to chapter + 1
        else if (book + 1 < chapterCounts.size) book + 1 to 1
        else 0 to 1

    /** While today isn't done, the commitment lock only lets settings get stricter. */
    fun canLoosen(commitmentLock: Boolean, dayComplete: Boolean) = !commitmentLock || dayComplete
}
