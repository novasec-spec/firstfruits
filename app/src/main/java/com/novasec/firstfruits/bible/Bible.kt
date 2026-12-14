package com.novasec.firstfruits.bible

import android.content.Context
import java.time.LocalDate

/** The King James Version (public domain), bundled in assets/kjv.txt as "book|chapter|verse|text". */
object Bible {
    val books = listOf(
        "Genesis", "Exodus", "Leviticus", "Numbers", "Deuteronomy", "Joshua", "Judges", "Ruth",
        "1 Samuel", "2 Samuel", "1 Kings", "2 Kings", "1 Chronicles", "2 Chronicles", "Ezra",
        "Nehemiah", "Esther", "Job", "Psalms", "Proverbs", "Ecclesiastes", "Song of Solomon",
        "Isaiah", "Jeremiah", "Lamentations", "Ezekiel", "Daniel", "Hosea", "Joel", "Amos",
        "Obadiah", "Jonah", "Micah", "Nahum", "Habakkuk", "Zephaniah", "Haggai", "Zechariah",
        "Malachi", "Matthew", "Mark", "Luke", "John", "Acts", "Romans", "1 Corinthians",
        "2 Corinthians", "Galatians", "Ephesians", "Philippians", "Colossians", "1 Thessalonians",
        "2 Thessalonians", "1 Timothy", "2 Timothy", "Titus", "Philemon", "Hebrews", "James",
        "1 Peter", "2 Peter", "1 John", "2 John", "3 John", "Jude", "Revelation",
    )

    // chapters[book][chapter-1] = verses
    @Volatile private var chapters: List<List<List<String>>>? = null

    fun isLoaded() = chapters != null

    @Synchronized
    fun load(context: Context) {
        if (chapters != null) return
        val data = List(books.size) { ArrayList<ArrayList<String>>() }
        context.assets.open("kjv.txt").bufferedReader().useLines { lines ->
            lines.forEach { line ->
                if (line.isBlank()) return@forEach
                val p1 = line.indexOf('|')
                val p2 = line.indexOf('|', p1 + 1)
                val p3 = line.indexOf('|', p2 + 1)
                val b = line.substring(0, p1).toInt()
                val c = line.substring(p1 + 1, p2).toInt()
                val list = data[b]
                while (list.size < c) list.add(ArrayList())
                list[c - 1].add(line.substring(p3 + 1))
            }
        }
        chapters = data
    }

    private fun all() = chapters ?: error("Bible not loaded")

    fun chapterCounts(): List<Int> = all().map { it.size }

    fun chapter(book: Int, chapter: Int): List<String> = all()[book][chapter - 1]

    fun verse(ref: Ref): String? = runCatching { all()[ref.book][ref.chapter - 1][ref.verse - 1] }.getOrNull()

    /** A verse quoted on its own: a trailing comma, colon or semicolon becomes a full stop. */
    fun quote(ref: Ref): String = (verse(ref) ?: "").trimEnd().let {
        if (it.isNotEmpty() && it.last() in ",;:") it.dropLast(1) + "." else it
    }

    fun wordCount(book: Int, chapter: Int) = chapter(book, chapter).sumOf { it.split(' ').size }

    fun name(book: Int, chapter: Int) = "${books[book]} $chapter"

    data class Ref(val book: Int, val chapter: Int, val verse: Int) {
        override fun toString() = "${books[book]} $chapter:$verse"
    }

    private fun ref(book: String, chapter: Int, verse: Int) = Ref(books.indexOf(book), chapter, verse)

    /** Verses for the lock screen and reminders. */
    val daily: List<Ref> = listOf(
        ref("Proverbs", 3, 9), ref("Matthew", 6, 33), ref("Psalms", 5, 3), ref("Lamentations", 3, 23),
        ref("Mark", 1, 35), ref("Psalms", 119, 105), ref("Joshua", 1, 8), ref("Psalms", 46, 10),
        ref("Isaiah", 40, 31), ref("Matthew", 4, 4), ref("Psalms", 143, 8), ref("James", 4, 8),
        ref("Romans", 12, 2), ref("Philippians", 4, 6), ref("Psalms", 63, 1), ref("John", 15, 5),
        ref("Colossians", 3, 2), ref("Hebrews", 4, 12), ref("Psalms", 90, 14), ref("1 Thessalonians", 5, 17),
        ref("Jeremiah", 29, 13), ref("Psalms", 27, 4), ref("Isaiah", 26, 3), ref("Matthew", 11, 28),
        ref("Psalms", 1, 2), ref("2 Timothy", 3, 16), ref("Psalms", 16, 11), ref("John", 6, 68),
        ref("Ephesians", 5, 16), ref("Psalms", 84, 10), ref("Isaiah", 55, 6), ref("Luke", 10, 42),
        ref("Psalms", 19, 14), ref("Proverbs", 4, 23), ref("Psalms", 37, 4), ref("Romans", 8, 28),
        ref("Galatians", 5, 22), ref("Psalms", 34, 8), ref("Hebrews", 12, 2), ref("1 Corinthians", 10, 31),
        ref("Psalms", 139, 23), ref("John", 8, 32), ref("Micah", 6, 8), ref("Psalms", 118, 24),
        ref("Matthew", 26, 41), ref("Psalms", 42, 1), ref("Isaiah", 41, 10), ref("Philippians", 4, 8),
        ref("Psalms", 73, 26), ref("2 Corinthians", 4, 18), ref("Psalms", 25, 4), ref("John", 14, 27),
        ref("Proverbs", 16, 3), ref("Psalms", 121, 1), ref("Romans", 15, 13), ref("Psalms", 23, 1),
    )

    fun verseOfDay(day: LocalDate): Ref = daily[(day.toEpochDay() % daily.size).toInt().let { if (it < 0) it + daily.size else it }]
}
