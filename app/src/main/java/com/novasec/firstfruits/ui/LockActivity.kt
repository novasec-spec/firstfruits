package com.novasec.firstfruits.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novasec.firstfruits.bible.Bible
import com.novasec.firstfruits.data.Rules
import com.novasec.firstfruits.data.Store
import kotlinx.coroutines.delay

/** The rest screen shown over a locked app. */
class LockActivity : ComponentActivity() {
    private var pkg by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Store.init(applicationContext)
        Bible.load(applicationContext)
        pkg = intent.getStringExtra(EXTRA_PKG) ?: ""
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goHome()
        })
        setContent {
            FirstfruitsTheme {
                LockScreen(
                    appLabel = labelOf(pkg),
                    pkg = pkg,
                    onOpen = { step ->
                        startActivity(
                            Intent(this, MainActivity::class.java)
                                .putExtra(MainActivity.EXTRA_OPEN, step)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        )
                        finish()
                    },
                    onHome = ::goHome,
                    onEmergency = {
                        if (Store.grantEmergency(pkg)) {
                            packageManager.getLaunchIntentForPackage(pkg)?.let {
                                startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                            finish()
                        }
                    },
                    onContinue = {
                        packageManager.getLaunchIntentForPackage(pkg)?.let {
                            startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                        finish()
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_PKG)?.let { pkg = it }
    }

    private fun labelOf(p: String): String = appLabel(packageManager, p) ?: "This app"

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }

    companion object {
        const val EXTRA_PKG = "pkg"
    }
}

@Composable
private fun LockScreen(
    appLabel: String,
    pkg: String,
    onOpen: (String) -> Unit,
    onHome: () -> Unit,
    onEmergency: () -> Unit,
    onContinue: () -> Unit,
) {
    val s by Store.state.collectAsStateWithLifecycle()
    var emergency by remember { mutableStateOf(false) }
    val ref = Bible.verseOfDay(s.todayDate())

    DawnBackground(warm = true) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            Icon(
                if (s.dayComplete) Icons.Outlined.WbSunny else Icons.Outlined.Spa,
                null, tint = Dawn.Gold, modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.height(16.dp))
            if (s.dayComplete) {
                Text("You gave God the first of today", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                Button(onClick = onContinue) { Text("Continue to $appLabel") }
                return@Column
            }
            Text("$appLabel is resting", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "It opens again once you've read and prayed today.",
                color = Dawn.Mist, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            Surface(color = Dawn.Card, shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(22.dp)) {
                    Text(
                        "“" + (Bible.verse(ref) ?: "") + "”",
                        fontFamily = Scripture, fontStyle = FontStyle.Italic,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(ref.toString(), color = Dawn.Gold, style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StepChip("Read", s.readDone, Icons.Outlined.MenuBook)
                StepChip("Pray", s.prayDone, Icons.Outlined.VolunteerActivism)
            }
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = { onOpen(if (!s.readDone) "read" else "pray") },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Icon(if (!s.readDone) Icons.Outlined.MenuBook else Icons.Outlined.VolunteerActivism, null)
                Spacer(Modifier.width(10.dp))
                Text(if (!s.readDone) "Open my Bible" else "Go and pray")
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.Outlined.Home, null)
                Spacer(Modifier.width(10.dp))
                Text("Go home")
            }
            Spacer(Modifier.height(18.dp))
            val left = Rules.EMERGENCY_PER_DAY - s.emergencyToday
            TextButton(onClick = { emergency = true }, enabled = left > 0 && pkg.isNotEmpty()) {
                Text(
                    if (left > 0) "I really need it (emergency, $left left today)" else "No emergency access left today",
                    color = Dawn.Cream.copy(alpha = 0.8f),
                )
            }
        }
    }

    if (emergency) EmergencyDialog(appLabel, verse = Bible.verse(ref) ?: "", ref = ref.toString(),
        onDismiss = { emergency = false }, onGrant = { emergency = false; onEmergency() })
}

@Composable
private fun StepChip(label: String, done: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Surface(
        color = if (done) Dawn.Sage.copy(alpha = 0.25f) else Dawn.Card,
        shape = RoundedCornerShape(50),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (done) Icons.Outlined.CheckCircle else icon, null,
                tint = if (done) Dawn.Sage else Dawn.Cream, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(label)
        }
    }
}

@Composable
private fun EmergencyDialog(appLabel: String, verse: String, ref: String, onDismiss: () -> Unit, onGrant: () -> Unit) {
    var wait by remember { mutableIntStateOf(Rules.EMERGENCY_WAIT_SECONDS) }
    var typed by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (wait > 0) { delay(1000); wait-- }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.HourglassTop, null) },
        title = { Text("Emergency access") },
        text = {
            Column {
                Text("Opens $appLabel for ${Rules.EMERGENCY_MINUTES} minutes. It's recorded in your history.")
                Spacer(Modifier.height(12.dp))
                Text("“$verse”  $ref", fontFamily = Scripture, fontStyle = FontStyle.Italic)
                Spacer(Modifier.height(12.dp))
                if (wait > 0) {
                    Text("Be still for $wait seconds…", color = Dawn.Gold)
                } else {
                    Text("Type: ${Rules.EMERGENCY_PHRASE}")
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = typed, onValueChange = { typed = it }, singleLine = true)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onGrant, enabled = wait == 0 && Rules.phraseMatches(typed)) { Text("Open for ${Rules.EMERGENCY_MINUTES} min") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Never mind") } },
    )
}
