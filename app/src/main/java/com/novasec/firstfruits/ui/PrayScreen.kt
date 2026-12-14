package com.novasec.firstfruits.ui

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.novasec.firstfruits.bible.Bible
import com.novasec.firstfruits.data.PrayerItem
import com.novasec.firstfruits.data.Store
import kotlinx.coroutines.delay

private data class PrayStep(val title: String, val icon: ImageVector, val prompt: String, val ref: Bible.Ref)

private val steps by lazy {
    fun r(book: String, c: Int, v: Int) = Bible.Ref(Bible.books.indexOf(book), c, v)
    listOf(
        PrayStep("Adoration", Icons.Outlined.AutoAwesome,
            "Praise God for who He is: faithful, holy, kind, near. Tell Him what you love about Him.",
            r("Psalms", 145, 3)),
        PrayStep("Confession", Icons.Outlined.WaterDrop,
            "Be honest about where you fell short. Name it, and receive His forgiveness.",
            r("1 John", 1, 9)),
        PrayStep("Thanksgiving", Icons.Outlined.Favorite,
            "Thank Him for specific things: today, people, answered prayers, small mercies.",
            r("1 Thessalonians", 5, 18)),
        PrayStep("Supplication", Icons.Outlined.Diversity3,
            "Bring your requests and pray for others. Here's your prayer list.",
            r("Philippians", 4, 6)),
    )
}

@Composable
fun PrayScreen(goToday: () -> Unit) {
    val s by Store.state.collectAsStateWithLifecycle()
    var praying by remember { mutableStateOf(false) }

    DawnBackground(warm = praying) {
        if (praying) {
            PrayerSession(onEnd = { praying = false; if (Store.current.dayComplete) goToday() })
        } else {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Pray", style = MaterialTheme.typography.headlineLarge)
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(if (s.prayDone) 1f else s.prayerSecondsToday.toFloat() / s.prayerGoalSeconds, size = 64.dp) {
                            Icon(if (s.prayDone) Icons.Outlined.Check else Icons.Outlined.VolunteerActivism, null,
                                tint = if (s.prayDone) Dawn.Sage else Dawn.Cream)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (s.prayDone) "Amen. You prayed today" else "${s.prayerMinutes} minutes with God",
                                style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (s.prayDone) "${s.prayerSecondsToday / 60} minutes today"
                                else "A guided prayer: adore, confess, thank, ask. ${mmss(s.prayerSecondsToday)} so far.",
                                color = Dawn.Mist, style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { praying = true }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                        Icon(Icons.Outlined.SelfImprovement, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (s.prayDone) "Pray again" else if (s.prayerSecondsToday > 0) "Continue praying" else "Begin prayer")
                    }
                }
                PrayerList(s.prayers)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PrayerSession(onEnd: () -> Unit) {
    val s by Store.state.collectAsStateWithLifecycle()
    var step by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }
    var pending by remember { mutableIntStateOf(0) }
    val goal = s.prayerGoalSeconds
    val total = s.prayerSecondsToday + pending
    val reached = total >= goal

    // Keep the screen awake while praying.
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
        }
    }
    // Count time only while this screen is open, and save it every 10 seconds.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(Unit) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                while (true) {
                    delay(1000)
                    pending++
                    if (pending >= 10) { Store.addPrayerSeconds(pending); pending = 0 }
                }
            } finally {
                if (pending > 0) { Store.addPrayerSeconds(pending); pending = 0 }
            }
        }
    }
    var chimed by remember { mutableStateOf(reached) }
    LaunchedEffect(reached) {
        if (reached && !chimed) {
            chimed = true
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60)
                tg.startTone(ToneGenerator.TONE_PROP_ACK, 400)
                delay(600)
                tg.release()
            }
        }
    }

    val p = steps[step]
    Column(
        Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (pending > 0) { Store.addPrayerSeconds(pending); pending = 0 }
                onEnd()
            }) { Icon(Icons.Outlined.Close, "Leave") }
            Spacer(Modifier.weight(1f))
            Text("${step + 1} of ${steps.size}", color = Dawn.Mist)
        }
        ProgressRing(total.toFloat() / goal, size = 150.dp, stroke = 8.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(mmss(total), style = MaterialTheme.typography.headlineLarge)
                Text("of ${s.prayerMinutes}:00", color = Dawn.Mist, style = MaterialTheme.typography.bodySmall)
            }
        }
        Icon(p.icon, null, tint = Dawn.Gold, modifier = Modifier.size(34.dp))
        Text(p.title, style = MaterialTheme.typography.headlineLarge)
        Text(p.prompt, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        Text(
            "“${Bible.verse(p.ref) ?: ""}”  ${p.ref}",
            fontFamily = Scripture, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center, color = Dawn.Cream.copy(alpha = 0.85f),
        )
        if (step == steps.lastIndex) {
            val open = s.prayers.filter { it.answered == null }
            if (open.isEmpty()) Text("Your prayer list is empty. You can add people and needs on the Pray page.", color = Dawn.Mist, textAlign = TextAlign.Center)
            open.forEach { item ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Person, null, tint = Dawn.Mist, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(item.text)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { step-- }, enabled = step > 0, modifier = Modifier.weight(1f)) { Text("Back") }
            if (step < steps.lastIndex) {
                Button(onClick = { step++ }, modifier = Modifier.weight(1f)) { Text("Next") }
            }
        }
        if (step == steps.lastIndex) {
            OutlinedTextField(
                value = note, onValueChange = { note = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("A note for your journal (optional)") },
            )
            Button(
                onClick = {
                    if (pending > 0) { Store.addPrayerSeconds(pending); pending = 0 }
                    Store.completePrayer(note)
                    onEnd()
                },
                enabled = reached || s.prayDone,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(if (reached || s.prayDone) "Amen" else "Amen in ${mmss(goal - total)}")
            }
        }
    }
}

@Composable
private fun PrayerList(items: List<PrayerItem>) {
    var text by remember { mutableStateOf("") }
    SectionTitle("Prayer list", Icons.Outlined.FormatListBulleted)
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text, onValueChange = { text = it }, singleLine = true,
                placeholder = { Text("Someone or something to pray for") },
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { Store.addPrayer(text); text = "" }, enabled = text.isNotBlank()) {
                Icon(Icons.Outlined.AddCircle, "Add", tint = Dawn.Gold)
            }
        }
        if (items.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Add people and needs here. They show up during your prayer.", color = Dawn.Mist)
        }
        items.forEach { item ->
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { Store.toggleAnswered(item.id) }) {
                    Icon(
                        if (item.answered != null) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        if (item.answered != null) "Answered" else "Mark answered",
                        tint = if (item.answered != null) Dawn.Sage else Dawn.Mist,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(item.text, textDecoration = if (item.answered != null) TextDecoration.LineThrough else null)
                    if (item.answered != null) Text("Answered ${item.answered}", color = Dawn.Sage, style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = { Store.deletePrayer(item.id) }) {
                    Icon(Icons.Outlined.DeleteOutline, "Remove", tint = Dawn.Mist)
                }
            }
        }
    }
}
