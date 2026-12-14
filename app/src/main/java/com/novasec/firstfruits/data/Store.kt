package com.novasec.firstfruits.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

enum class DayMark { COMPLETE, PARTIAL }

data class JournalEntry(
    val time: Long,
    val day: String,
    val kind: String, // "reading" or "prayer"
    val ref: String,
    val text: String,
)

data class PrayerItem(
    val id: Long,
    val text: String,
    val created: String,
    val answered: String? = null,
)

data class AppState(
    val onboarded: Boolean = false,
    val blocked: Set<String> = emptySet(),
    val resetHour: Int = 4,
    val chaptersPerDay: Int = 1,
    val prayerMinutes: Int = 5,
    val commitmentLock: Boolean = true,
    val planBook: Int = 39, // Matthew
    val planChapter: Int = 1,
    val today: String = "",
    val chaptersToday: Int = 0,
    val readRefs: String = "",
    val readDone: Boolean = false,
    val prayerSecondsToday: Int = 0,
    val prayDone: Boolean = false,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val lastComplete: String? = null,
    val chaptersTotal: Int = 0,
    val prayerSecondsTotal: Int = 0,
    val emergencyToday: Int = 0,
    val emergencyUntil: Map<String, Long> = emptyMap(),
    val history: Map<String, DayMark> = emptyMap(),
    val emergencyDays: Map<String, Int> = emptyMap(),
    val reminderOn: Boolean = true,
    val reminderHour: Int = 6,
    val reminderMinute: Int = 0,
    val journal: List<JournalEntry> = emptyList(),
    val prayers: List<PrayerItem> = emptyList(),
) {
    val dayComplete get() = readDone && prayDone
    val canLoosen get() = Rules.canLoosen(commitmentLock, dayComplete)
    val prayerGoalSeconds get() = prayerMinutes * 60
    fun todayDate(): LocalDate = LocalDate.parse(today)
    fun visibleStreak(): Int =
        Rules.visibleStreak(lastComplete?.let(LocalDate::parse), streak, todayDate())
}

/** Single source of truth, shared by the screens and the guard service (same process). */
object Store {
    private lateinit var prefs: SharedPreferences
    private lateinit var dir: File
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()
    val current get() = _state.value

    var clock: () -> Long = System::currentTimeMillis

    @Synchronized
    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.getSharedPreferences("firstfruits", Context.MODE_PRIVATE)
        dir = context.filesDir
        _state.value = load()
        ensureToday()
    }

    fun todayKey(s: AppState = current): String =
        Rules.dayKey(clock(), ZoneId.systemDefault(), s.resetHour).toString()

    /** Rolls the day over if the reset hour has passed. Returns the up-to-date state. */
    @Synchronized
    fun ensureToday(): AppState {
        val s = _state.value
        val key = todayKey(s)
        if (s.today == key) return s
        var history = s.history
        if (s.today.isNotEmpty() && !s.dayComplete &&
            (s.chaptersToday > 0 || s.prayerSecondsToday > 0 || s.readDone || s.prayDone)
        ) {
            history = history + (s.today to DayMark.PARTIAL)
        }
        val next = s.copy(
            today = key,
            chaptersToday = 0,
            readRefs = "",
            readDone = false,
            prayerSecondsToday = 0,
            prayDone = false,
            emergencyToday = 0,
            emergencyUntil = emptyMap(),
            history = history,
        )
        save(next)
        return next
    }

    @Synchronized
    fun update(f: (AppState) -> AppState): AppState {
        ensureToday()
        val next = f(_state.value)
        save(next)
        return next
    }

    // ---------- Actions ----------

    fun finishChapter(chapterCounts: List<Int>, ref: String) = update { s ->
        val (b, c) = Rules.nextChapter(s.planBook, s.planChapter, chapterCounts)
        s.copy(
            readRefs = if (s.readRefs.isEmpty()) ref else "${s.readRefs}, $ref",
            planBook = b, planChapter = c,
            chaptersToday = s.chaptersToday + 1,
            chaptersTotal = s.chaptersTotal + 1,
        )
    }

    fun completeReading(ref: String, takeaway: String) = update { s ->
        markIfComplete(
            s.copy(
                readDone = true,
                journal = listOf(JournalEntry(clock(), s.today, "reading", ref, takeaway.trim())) + s.journal,
            )
        )
    }

    fun addPrayerSeconds(sec: Int) = update { s ->
        s.copy(
            prayerSecondsToday = s.prayerSecondsToday + sec,
            prayerSecondsTotal = s.prayerSecondsTotal + sec,
        )
    }

    fun completePrayer(note: String) = update { s ->
        val journal = if (note.isNotBlank())
            listOf(JournalEntry(clock(), s.today, "prayer", "Prayer", note.trim())) + s.journal
        else s.journal
        markIfComplete(s.copy(prayDone = true, journal = journal))
    }

    private fun markIfComplete(s: AppState): AppState {
        if (!s.dayComplete || s.history[s.today] == DayMark.COMPLETE) return s
        val day = s.todayDate()
        val streak = Rules.nextStreak(s.lastComplete?.let(LocalDate::parse), s.streak, day)
        return s.copy(
            streak = streak,
            bestStreak = maxOf(s.bestStreak, streak),
            lastComplete = s.today,
            history = s.history + (s.today to DayMark.COMPLETE),
            emergencyUntil = emptyMap(),
        )
    }

    fun grantEmergency(pkg: String): Boolean {
        var ok = false
        update { s ->
            if (s.emergencyToday >= Rules.EMERGENCY_PER_DAY) return@update s
            ok = true
            s.copy(
                emergencyToday = s.emergencyToday + 1,
                emergencyUntil = s.emergencyUntil + (pkg to clock() + Rules.EMERGENCY_MINUTES * 60_000L),
                emergencyDays = s.emergencyDays + (s.today to (s.emergencyDays[s.today] ?: 0) + 1),
            )
        }
        return ok
    }

    /** Is [pkg] locked right now? Called by the guard on every app switch. */
    fun isLocked(pkg: String): Boolean {
        val s = ensureToday()
        if (!s.onboarded || pkg !in s.blocked || s.dayComplete) return false
        val until = s.emergencyUntil[pkg] ?: 0L
        return clock() >= until
    }

    fun addPrayer(text: String) = update { s ->
        s.copy(prayers = listOf(PrayerItem(clock(), text.trim(), s.today)) + s.prayers)
    }

    fun toggleAnswered(id: Long) = update { s ->
        s.copy(prayers = s.prayers.map {
            if (it.id == id) it.copy(answered = if (it.answered == null) s.today else null) else it
        })
    }

    fun deletePrayer(id: Long) = update { s -> s.copy(prayers = s.prayers.filterNot { it.id == id }) }

    // ---------- Persistence ----------

    private fun save(s: AppState) {
        _state.value = s
        prefs.edit()
            .putBoolean("onboarded", s.onboarded)
            .putStringSet("blocked", s.blocked)
            .putInt("resetHour", s.resetHour)
            .putInt("chaptersPerDay", s.chaptersPerDay)
            .putInt("prayerMinutes", s.prayerMinutes)
            .putBoolean("commitmentLock", s.commitmentLock)
            .putInt("planBook", s.planBook)
            .putInt("planChapter", s.planChapter)
            .putString("today", s.today)
            .putInt("chaptersToday", s.chaptersToday)
            .putString("readRefs", s.readRefs)
            .putBoolean("readDone", s.readDone)
            .putInt("prayerSecondsToday", s.prayerSecondsToday)
            .putBoolean("prayDone", s.prayDone)
            .putInt("streak", s.streak)
            .putInt("bestStreak", s.bestStreak)
            .putString("lastComplete", s.lastComplete)
            .putInt("chaptersTotal", s.chaptersTotal)
            .putInt("prayerSecondsTotal", s.prayerSecondsTotal)
            .putInt("emergencyToday", s.emergencyToday)
            .putString("emergencyUntil", JSONObject(s.emergencyUntil.mapValues { it.value }).toString())
            .putString("history", JSONObject(s.history.mapValues { it.value.name }).toString())
            .putString("emergencyDays", JSONObject(s.emergencyDays).toString())
            .putBoolean("reminderOn", s.reminderOn)
            .putInt("reminderHour", s.reminderHour)
            .putInt("reminderMinute", s.reminderMinute)
            .apply()
        writeLists(s)
    }

    private var lastJournal: List<JournalEntry>? = null
    private var lastPrayers: List<PrayerItem>? = null

    private fun writeLists(s: AppState) {
        if (s.journal !== lastJournal) {
            val arr = JSONArray()
            s.journal.forEach {
                arr.put(JSONObject().put("time", it.time).put("day", it.day).put("kind", it.kind)
                    .put("ref", it.ref).put("text", it.text))
            }
            File(dir, "journal.json").writeText(arr.toString())
            lastJournal = s.journal
        }
        if (s.prayers !== lastPrayers) {
            val arr = JSONArray()
            s.prayers.forEach {
                arr.put(JSONObject().put("id", it.id).put("text", it.text).put("created", it.created)
                    .put("answered", it.answered ?: JSONObject.NULL))
            }
            File(dir, "prayers.json").writeText(arr.toString())
            lastPrayers = s.prayers
        }
    }

    private fun load(): AppState {
        val d = AppState()
        fun obj(key: String): JSONObject =
            prefs.getString(key, null)?.let { runCatching { JSONObject(it) }.getOrNull() } ?: JSONObject()

        val until = obj("emergencyUntil").let { o -> o.keys().asSequence().associateWith { o.getLong(it) } }
        val history = obj("history").let { o ->
            o.keys().asSequence().mapNotNull { k ->
                runCatching { k to DayMark.valueOf(o.getString(k)) }.getOrNull()
            }.toMap()
        }
        val emDays = obj("emergencyDays").let { o -> o.keys().asSequence().associateWith { o.getInt(it) } }

        val journal = readArray("journal.json").map { o ->
            JournalEntry(o.getLong("time"), o.getString("day"), o.getString("kind"),
                o.optString("ref"), o.optString("text"))
        }
        val prayers = readArray("prayers.json").map { o ->
            PrayerItem(o.getLong("id"), o.getString("text"), o.optString("created"),
                if (o.isNull("answered")) null else o.optString("answered"))
        }
        lastJournal = journal
        lastPrayers = prayers

        return AppState(
            onboarded = prefs.getBoolean("onboarded", d.onboarded),
            blocked = prefs.getStringSet("blocked", d.blocked)?.toSet() ?: emptySet(),
            resetHour = prefs.getInt("resetHour", d.resetHour),
            chaptersPerDay = prefs.getInt("chaptersPerDay", d.chaptersPerDay),
            prayerMinutes = prefs.getInt("prayerMinutes", d.prayerMinutes),
            commitmentLock = prefs.getBoolean("commitmentLock", d.commitmentLock),
            planBook = prefs.getInt("planBook", d.planBook),
            planChapter = prefs.getInt("planChapter", d.planChapter),
            today = prefs.getString("today", "") ?: "",
            chaptersToday = prefs.getInt("chaptersToday", 0),
            readRefs = prefs.getString("readRefs", "") ?: "",
            readDone = prefs.getBoolean("readDone", false),
            prayerSecondsToday = prefs.getInt("prayerSecondsToday", 0),
            prayDone = prefs.getBoolean("prayDone", false),
            streak = prefs.getInt("streak", 0),
            bestStreak = prefs.getInt("bestStreak", 0),
            lastComplete = prefs.getString("lastComplete", null),
            chaptersTotal = prefs.getInt("chaptersTotal", 0),
            prayerSecondsTotal = prefs.getInt("prayerSecondsTotal", 0),
            emergencyToday = prefs.getInt("emergencyToday", 0),
            emergencyUntil = until,
            history = history,
            emergencyDays = emDays,
            reminderOn = prefs.getBoolean("reminderOn", d.reminderOn),
            reminderHour = prefs.getInt("reminderHour", d.reminderHour),
            reminderMinute = prefs.getInt("reminderMinute", d.reminderMinute),
            journal = journal,
            prayers = prayers,
        )
    }

    private fun readArray(name: String): List<JSONObject> {
        val f = File(dir, name)
        if (!f.exists()) return emptyList()
        val arr = runCatching { JSONArray(f.readText()) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
    }
}
