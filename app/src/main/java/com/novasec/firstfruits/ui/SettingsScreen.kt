package com.novasec.firstfruits.ui

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novasec.firstfruits.BuildConfig
import com.novasec.firstfruits.bible.Bible
import com.novasec.firstfruits.data.Store
import com.novasec.firstfruits.guard.GuardService
import com.novasec.firstfruits.reminder.Reminder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun openAccessibility(context: Context) =
    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

fun openAppInfo(context: Context) =
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )

private fun hourLabel(h: Int) = "%d:00 %s".format(if (h % 12 == 0) 12 else h % 12, if (h < 12) "AM" else "PM")
private fun timeLabel(h: Int, m: Int) = "%d:%02d %s".format(if (h % 12 == 0) 12 else h % 12, m, if (h < 12) "AM" else "PM")

@Composable
fun SettingsScreen(pickApps: () -> Unit) {
    val s by Store.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var guardOn by remember { mutableStateOf(GuardService.isEnabled(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { guardOn = GuardService.isEnabled(context) }
    val loosen = s.canLoosen

    DawnBackground {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Settings", style = MaterialTheme.typography.headlineLarge)
            if (!loosen) {
                SoftCard(color = Dawn.Gold.copy(alpha = 0.15f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassIcon(Icons.Outlined.Shield, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Commitment lock is on. Until you've read and prayed today, settings can only get stricter.")
                    }
                }
            }

            SectionTitle("Locked apps", Icons.Outlined.Lock)
            SoftCard {
                Text("${s.blocked.size} apps rest until you've read and prayed.")
                Spacer(Modifier.height(10.dp))
                Button(onClick = pickApps) { Text("Choose apps") }
            }

            SectionTitle("Guard", Icons.Outlined.Security)
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIcon(if (guardOn) Icons.Outlined.VerifiedUser else Icons.Outlined.GppMaybe,
                        tint = if (guardOn) Dawn.Sage else Dawn.Gold, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(if (guardOn) "Firstfruits guard is on" else "Firstfruits guard is off")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { openAccessibility(context) }) { Text("Accessibility settings") }
                Spacer(Modifier.height(6.dp))
                Text("If Android greys out the switch: App info, the menu at the top right, then Allow restricted settings.",
                    color = Dawn.Mist, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { openAppInfo(context) }) { Text("Open App info") }
            }

            SectionTitle("Daily goals", Icons.Outlined.Flag)
            SoftCard {
                Stepper("Chapters a day", "${s.chaptersPerDay}",
                    onMinus = if (loosen && s.chaptersPerDay > 1) ({ Store.update { it.copy(chaptersPerDay = it.chaptersPerDay - 1) } }) else null,
                    onPlus = if (s.chaptersPerDay < 10) ({ Store.update { it.copy(chaptersPerDay = it.chaptersPerDay + 1) } }) else null,
                )
                Stepper("Prayer minutes", "${s.prayerMinutes}",
                    onMinus = if (loosen && s.prayerMinutes > 1) ({ Store.update { it.copy(prayerMinutes = it.prayerMinutes - 1) } }) else null,
                    onPlus = if (s.prayerMinutes < 60) ({ Store.update { it.copy(prayerMinutes = it.prayerMinutes + 1) } }) else null,
                )
                Stepper("New day starts at", hourLabel(s.resetHour),
                    onMinus = if (loosen && s.resetHour > 0) ({ Store.update { it.copy(resetHour = it.resetHour - 1) } }) else null,
                    onPlus = if (loosen && s.resetHour < 8) ({ Store.update { it.copy(resetHour = it.resetHour + 1) } }) else null,
                )
                Text("Reading now: ${Bible.name(s.planBook, s.planChapter)}", color = Dawn.Mist)
            }

            SectionTitle("Commitment lock", Icons.Outlined.Shield)
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Only allow stricter changes until today is done", Modifier.weight(1f))
                    Switch(
                        checked = s.commitmentLock,
                        onCheckedChange = { on -> if (on || loosen) Store.update { it.copy(commitmentLock = on) } },
                        enabled = !s.commitmentLock || loosen,
                    )
                }
            }

            SectionTitle("Morning reminder", Icons.Outlined.NotificationsActive)
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Remind me at ${timeLabel(s.reminderHour, s.reminderMinute)}", Modifier.weight(1f))
                    Switch(checked = s.reminderOn, onCheckedChange = { on ->
                        Store.update { it.copy(reminderOn = on) }
                        Reminder.schedule(context)
                    })
                }
                TextButton(onClick = {
                    TimePickerDialog(context, { _, h, m ->
                        Store.update { it.copy(reminderHour = h, reminderMinute = m, reminderOn = true) }
                        Reminder.schedule(context)
                    }, s.reminderHour, s.reminderMinute, false).show()
                }) { Text("Change time") }
            }

            SectionTitle("About", Icons.Outlined.Info)
            SoftCard {
                Text("Firstfruits ${BuildConfig.VERSION_NAME}")
                Text("Scripture: King James Version (public domain), stored on your phone. The guard only sees which app is open, never what's on the screen.",
                    color = Dawn.Mist, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** Full list of installed apps with checkboxes. */
@Composable
fun AppList(modifier: Modifier = Modifier, header: @Composable () -> Unit = {}) {
    val s by Store.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppInfo>?>(null) }
    var query by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { launchableApps(context) } }
    val loosen = s.canLoosen || !s.onboarded

    val shown = apps.orEmpty()
        .filter { query.isBlank() || it.label.contains(query, true) }
        .sortedWith(compareByDescending<AppInfo> { it.pkg in SUGGESTED }.thenBy { it.label.lowercase() })

    LazyColumn(modifier, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
        item {
            header()
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                placeholder = { Text("Search apps") },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
            if (apps == null) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        items(shown, key = { it.pkg }) { app ->
            val checked = app.pkg in s.blocked
            val canToggle = !checked || loosen
            Row(
                Modifier.fillMaxWidth()
                    .clickable(enabled = canToggle) {
                        Store.update { st -> st.copy(blocked = if (checked) st.blocked - app.pkg else st.blocked + app.pkg) }
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val icon = remember(app.pkg) { appIcon(context, app.pkg) }
                if (icon != null) Image(icon, null, Modifier.size(40.dp))
                else Icon(Icons.Outlined.Apps, null, Modifier.size(40.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.label)
                    if (app.pkg in SUGGESTED) Text("Scrolling app", color = Dawn.Mist, style = MaterialTheme.typography.bodySmall)
                }
                if (checked && !canToggle) Icon(Icons.Outlined.Lock, "Locked until today is done", tint = Dawn.Gold)
                else Checkbox(checked = checked, onCheckedChange = null)
            }
        }
    }
}

@Composable
fun AppPickerScreen(onClose: () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onClose)
    DawnBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Outlined.ArrowBack, "Back") }
                Text("Apps to lock", style = MaterialTheme.typography.headlineSmall)
            }
            AppList(Modifier.weight(1f))
        }
    }
}
