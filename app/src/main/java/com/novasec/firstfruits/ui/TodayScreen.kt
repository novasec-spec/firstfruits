package com.novasec.firstfruits.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novasec.firstfruits.bible.Bible
import com.novasec.firstfruits.data.DayMark
import com.novasec.firstfruits.data.Store
import com.novasec.firstfruits.guard.GuardService
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(go: (Tab) -> Unit) {
    val s by Store.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var guardOn by remember { mutableStateOf(GuardService.isEnabled(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { guardOn = GuardService.isEnabled(context) }
    val today = s.todayDate()

    DawnBackground {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val hour = LocalTime.now().hour
            val greet = when (hour) { in 4..11 -> "Good morning"; in 12..16 -> "Good afternoon"; else -> "Good evening" }
            Text(today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")).uppercase(),
                style = MaterialTheme.typography.labelMedium, color = Dawn.Mist)
            Text(greet, style = MaterialTheme.typography.headlineLarge)

            if (!guardOn) {
                SoftCard(color = Dawn.Ember.copy(alpha = 0.35f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassIcon(Icons.Outlined.GppMaybe, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("The guard is off, so your apps aren't locked.", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }) { Text("Turn on Firstfruits guard") }
                }
            }

            // Status
            SoftCard(color = if (s.dayComplete) Dawn.Sage.copy(alpha = 0.22f) else Dawn.Card) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIcon(
                        if (s.dayComplete) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                        tint = if (s.dayComplete) Dawn.Sage else Dawn.Gold, size = 48.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (s.dayComplete) "Today is given to God first" else "${s.blocked.size} apps are resting",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            if (s.dayComplete) "Your apps are open until tomorrow morning."
                            else "Read and pray to open them for the rest of the day.",
                            color = Dawn.Mist, style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            // Steps
            val chapterRef = Bible.name(s.planBook, s.planChapter)
            StepCard(
                icon = Icons.Outlined.MenuBook,
                title = "Read",
                detail = if (s.readDone) "Done: ${s.readRefs.ifEmpty { "today's reading" }}"
                    else "${s.chaptersToday} of ${s.chaptersPerDay} · next: $chapterRef",
                progress = if (s.readDone) 1f else s.chaptersToday.toFloat() / (s.chaptersPerDay + 1),
                done = s.readDone,
                action = if (s.readDone) "Read more" else "Start reading",
                onClick = { go(Tab.READ) },
            )
            StepCard(
                icon = Icons.Outlined.VolunteerActivism,
                title = "Pray",
                detail = if (s.prayDone) "Done: ${s.prayerSecondsToday / 60} minutes with God"
                    else "${mmss(s.prayerSecondsToday)} of ${s.prayerMinutes}:00",
                progress = if (s.prayDone) 1f else s.prayerSecondsToday.toFloat() / s.prayerGoalSeconds,
                done = s.prayDone,
                action = if (s.prayDone) "Pray again" else "Begin prayer",
                onClick = { go(Tab.PRAY) },
            )

            VerseCard(Bible.verseOfDay(today))

            // Streak
            SectionTitle("Faithfulness", Icons.Outlined.LocalFireDepartment)
            SoftCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat("${s.visibleStreak()}", "day streak")
                    Stat("${s.bestStreak}", "best")
                    Stat("${s.chaptersTotal}", "chapters")
                    Stat("${s.prayerSecondsTotal / 60}", "min prayed")
                }
                Spacer(Modifier.height(16.dp))
                Text("Last 4 weeks", style = MaterialTheme.typography.labelMedium, color = Dawn.Mist)
                Spacer(Modifier.height(8.dp))
                val days = (27 downTo 0).map { today.minusDays(it.toLong()) }
                days.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        week.forEach { d ->
                            val key = d.toString()
                            val mark = s.history[key]
                            val color = when {
                                mark == DayMark.COMPLETE -> Dawn.Gold
                                mark == DayMark.PARTIAL -> Dawn.Gold.copy(alpha = 0.35f)
                                d == today -> Color.White.copy(alpha = 0.25f)
                                else -> Color.White.copy(alpha = 0.08f)
                            }
                            Box(Modifier.padding(4.dp).size(22.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
                                if ((s.emergencyDays[key] ?: 0) > 0) {
                                    Box(Modifier.size(6.dp).background(Dawn.Ember, CircleShape))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Gold: read and prayed · faint: started · red dot: emergency access used",
                    style = MaterialTheme.typography.bodySmall, color = Dawn.Mist)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = Dawn.Cream)
        Text(label, style = MaterialTheme.typography.bodySmall, color = Dawn.Mist)
    }
}

@Composable
private fun StepCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String, detail: String, progress: Float, done: Boolean, action: String, onClick: () -> Unit,
) {
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progress, size = 56.dp, stroke = 4.dp) {
                GlassIcon(if (done) Icons.Outlined.Check else icon, tint = if (done) Dawn.Sage else Dawn.Gold,
                    size = 42.dp, iconSize = 21.dp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(detail, color = Dawn.Mist, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(12.dp))
        if (done) OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(action) }
        else Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(action) }
    }
}
