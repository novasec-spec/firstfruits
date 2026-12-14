package com.novasec.firstfruits

import com.novasec.firstfruits.data.Rules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class RulesTest {
    private val zone = ZoneId.of("Africa/Nairobi")
    private fun at(y: Int, m: Int, d: Int, h: Int) = ZonedDateTime.of(y, m, d, h, 0, 0, 0, zone).toInstant().toEpochMilli()

    @Test fun dayStartsAtResetHour() {
        assertEquals(LocalDate.of(2026, 12, 14), Rules.dayKey(at(2026, 12, 15, 1), zone, 4))
        assertEquals(LocalDate.of(2026, 12, 15), Rules.dayKey(at(2026, 12, 15, 4), zone, 4))
        assertEquals(LocalDate.of(2026, 12, 15), Rules.dayKey(at(2026, 12, 15, 0), zone, 0))
    }

    @Test fun chapterTimeIsHalfReadingTimeAtLeastAMinute() {
        assertEquals(60, Rules.chapterMinSeconds(100))
        assertEquals(240, Rules.chapterMinSeconds(1920)) // 8 min to read, 4 min required
    }

    @Test fun emergencyPhraseIgnoresCaseAndPunctuation() {
        assertTrue(Rules.phraseMatches("i will come back to God today."))
        assertTrue(Rules.phraseMatches("  I  will come back to god TODAY "))
        assertFalse(Rules.phraseMatches("I will come back"))
    }

    @Test fun streaks() {
        val d = LocalDate.of(2026, 12, 15)
        assertEquals(1, Rules.nextStreak(null, 0, d))
        assertEquals(4, Rules.nextStreak(d.minusDays(1), 3, d))
        assertEquals(3, Rules.nextStreak(d, 3, d))
        assertEquals(1, Rules.nextStreak(d.minusDays(2), 3, d))
        assertEquals(3, Rules.visibleStreak(d.minusDays(1), 3, d))
        assertEquals(0, Rules.visibleStreak(d.minusDays(2), 3, d))
    }

    @Test fun planMovesThroughTheBible() {
        val counts = listOf(2, 1, 3)
        assertEquals(0 to 2, Rules.nextChapter(0, 1, counts))
        assertEquals(1 to 1, Rules.nextChapter(0, 2, counts))
        assertEquals(0 to 1, Rules.nextChapter(2, 3, counts))
    }

    @Test fun commitmentLock() {
        assertFalse(Rules.canLoosen(commitmentLock = true, dayComplete = false))
        assertTrue(Rules.canLoosen(commitmentLock = true, dayComplete = true))
        assertTrue(Rules.canLoosen(commitmentLock = false, dayComplete = false))
    }

    @Test fun takeaway() {
        assertFalse(Rules.takeawayOk("good"))
        assertTrue(Rules.takeawayOk("God is faithful to me"))
    }
}
