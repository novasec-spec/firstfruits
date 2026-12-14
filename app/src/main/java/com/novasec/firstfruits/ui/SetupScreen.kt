package com.novasec.firstfruits.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novasec.firstfruits.bible.Bible
import com.novasec.firstfruits.data.Store
import com.novasec.firstfruits.guard.GuardService
import com.novasec.firstfruits.reminder.Reminder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SetupScreen(onDone: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    // Tick the scrolling apps that are installed, once.
    LaunchedEffect(Unit) {
        if (Store.current.blocked.isEmpty()) {
            val installed = withContext(Dispatchers.IO) { launchableApps(context).map { it.pkg }.toSet() }
            Store.update { it.copy(blocked = SUGGESTED.filter { p -> p in installed }.toSet()) }
        }
    }
    androidx.activity.compose.BackHandler(enabled = page > 0) { page-- }

    DawnBackground(warm = page == 0) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Box(Modifier.weight(1f)) {
                when (page) {
                    0 -> Welcome()
                    1 -> AppList(Modifier.fillMaxSize(), header = {
                        Text("Which apps should wait?", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 16.dp))
                        Spacer(Modifier.height(6.dp))
                        Text("Scrolling apps you have are already ticked. Add anything else that steals your mornings.", color = Dawn.Mist)
                    })
                    2 -> Goals()
                    else -> Permissions()
                }
            }
            Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${page + 1} / 4", color = Dawn.Mist, modifier = Modifier.weight(1f))
                if (page > 0) TextButton(onClick = { page-- }) { Text("Back") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    if (page < 3) page++
                    else {
                        Store.update { it.copy(onboarded = true) }
                        Reminder.schedule(context)
                        onDone()
                    }
                }) { Text(if (page == 0) "Begin" else if (page < 3) "Next" else "Start my first day") }
            }
        }
    }
}

@Composable
private fun Welcome() {
    val ref = Bible.Ref(Bible.books.indexOf("Proverbs"), 3, 9)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(40.dp))
        Icon(Icons.Outlined.WbTwilight, null, tint = Dawn.Gold, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(18.dp))
        Text("Firstfruits", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(10.dp))
        Text("Give God the first of your day.", textAlign = TextAlign.Center)
        Spacer(Modifier.height(26.dp))
        VerseCard(ref, label = "Why")
        Spacer(Modifier.height(20.dp))
        Text(
            "Each morning your scrolling apps rest until you've read your Bible and prayed. Then they open for the rest of the day.",
            color = Dawn.Mist, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Goals() {
    val s by Store.state.collectAsStateWithLifecycle()
    var pickBook by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Your daily rhythm", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 16.dp))
        Text("Start small and keep it. You can raise these any time.", color = Dawn.Mist)
        SoftCard {
            Stepper("Chapters a day", "${s.chaptersPerDay}",
                onMinus = if (s.chaptersPerDay > 1) ({ Store.update { it.copy(chaptersPerDay = it.chaptersPerDay - 1) } }) else null,
                onPlus = if (s.chaptersPerDay < 10) ({ Store.update { it.copy(chaptersPerDay = it.chaptersPerDay + 1) } }) else null)
            Stepper("Prayer minutes", "${s.prayerMinutes}",
                onMinus = if (s.prayerMinutes > 1) ({ Store.update { it.copy(prayerMinutes = it.prayerMinutes - 1) } }) else null,
                onPlus = if (s.prayerMinutes < 60) ({ Store.update { it.copy(prayerMinutes = it.prayerMinutes + 1) } }) else null)
        }
        SectionTitle("Start reading from", Icons.Outlined.MenuBook)
        SoftCard {
            val quick = listOf("Matthew", "John", "Genesis", "Psalms", "Proverbs", "Romans")
            FlowRowChips(quick, selected = Bible.books[s.planBook]) { name ->
                Store.update { it.copy(planBook = Bible.books.indexOf(name), planChapter = 1) }
            }
            TextButton(onClick = { pickBook = true }) { Text("Another book") }
            Text("Starting at ${Bible.name(s.planBook, s.planChapter)}, then straight on, chapter by chapter.", color = Dawn.Mist)
        }
        SectionTitle("Daily reminder", Icons.Outlined.NotificationsActive)
        SoftCard {
            Text("A gentle reminder at 6:00 AM with the verse of the day. You can change the time in Settings.")
        }
    }
    if (pickBook) BookPicker(onPick = { b -> Store.update { it.copy(planBook = b, planChapter = 1) }; pickBook = false },
        onDismiss = { pickBook = false })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowChips(options: List<String>, selected: String, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o -> FilterChip(selected = o == selected, onClick = { onPick(o) }, label = { Text(o) }) }
    }
}

@Composable
private fun Permissions() {
    val context = LocalContext.current
    var guardOn by remember { mutableStateOf(GuardService.isEnabled(context)) }
    fun notifGranted() = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    var notifOn by remember { mutableStateOf(notifGranted()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        guardOn = GuardService.isEnabled(context)
        notifOn = notifGranted()
    }
    val askNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifOn = it }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Turn on the guard", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 16.dp))
        Text("Android needs your permission before Firstfruits can rest your apps.", color = Dawn.Mist)

        if (Build.VERSION.SDK_INT >= 33) {
            PermStep(
                n = 1, done = guardOn, title = "Allow restricted settings",
                body = "Because Firstfruits isn't from the Play Store, Android hides its switch at first. Open App info, tap the menu at the top right, then Allow restricted settings. Skip this if the switch in step 2 already works.",
                action = "Open App info",
            ) { openAppInfo(context) }
        }
        PermStep(
            n = if (Build.VERSION.SDK_INT >= 33) 2 else 1, done = guardOn, title = "Turn on Firstfruits guard",
            body = "In Accessibility, open Installed apps (or Downloaded apps), choose Firstfruits guard and switch it on. It only sees which app is open, never what's on your screen.",
            action = "Open Accessibility",
        ) { openAccessibility(context) }
        if (Build.VERSION.SDK_INT >= 33) {
            PermStep(
                n = 3, done = notifOn, title = "Allow notifications",
                body = "For the morning reminder.",
                action = "Allow",
            ) { askNotif.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
        if (!guardOn) Text("You can finish setup now and turn the guard on later from the Today page.", color = Dawn.Mist,
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun PermStep(n: Int, done: Boolean, title: String, body: String, action: String, onClick: () -> Unit) {
    SoftCard(color = if (done) Dawn.Sage.copy(alpha = 0.18f) else Dawn.Card) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (done) Icon(Icons.Outlined.CheckCircle, null, tint = Dawn.Sage)
            else Text("$n", style = MaterialTheme.typography.titleMedium, color = Dawn.Gold)
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(6.dp))
        Text(body, color = Dawn.Mist, style = MaterialTheme.typography.bodyMedium)
        if (!done) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onClick) { Text(action) }
        }
    }
}
