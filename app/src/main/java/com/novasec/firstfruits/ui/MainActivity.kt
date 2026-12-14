package com.novasec.firstfruits.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novasec.firstfruits.BuildConfig
import com.novasec.firstfruits.bible.Bible
import com.novasec.firstfruits.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class Tab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Outlined.WbTwilight),
    READ("Read", Icons.Outlined.MenuBook),
    PRAY("Pray", Icons.Outlined.VolunteerActivism),
    JOURNAL("Journal", Icons.Outlined.EditNote),
    SETTINGS("Settings", Icons.Outlined.Tune),
}

class MainActivity : ComponentActivity() {
    private var tab by mutableStateOf(Tab.TODAY)
    private var pickingApps by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Store.init(applicationContext)
        handle(intent)
        setContent {
            FirstfruitsTheme {
                var bibleReady by remember { mutableStateOf(Bible.isLoaded()) }
                LaunchedEffect(Unit) {
                    if (!bibleReady) {
                        withContext(Dispatchers.IO) { Bible.load(applicationContext) }
                        bibleReady = true
                    }
                }
                val s by Store.state.collectAsStateWithLifecycle()
                if (!bibleReady) {
                    DawnBackground { CircularProgressIndicator(Modifier.align(Alignment.Center)) }
                } else if (!s.onboarded) {
                    SetupScreen(onDone = { tab = Tab.TODAY })
                } else if (pickingApps) {
                    AppPickerScreen(onClose = { pickingApps = false })
                } else {
                    Scaffold(
                        containerColor = Dawn.Night,
                        bottomBar = {
                            NavigationBar(containerColor = Dawn.Deep) {
                                Tab.entries.forEach { t ->
                                    NavigationBarItem(
                                        selected = tab == t,
                                        onClick = { tab = t },
                                        icon = { Icon(t.icon, null) },
                                        label = { Text(t.label) },
                                    )
                                }
                            }
                        },
                    ) { pad ->
                        Box(Modifier.padding(pad).consumeWindowInsets(pad)) {
                            when (tab) {
                                Tab.TODAY -> TodayScreen(go = { tab = it })
                                Tab.READ -> ReadScreen(goPray = { tab = Tab.PRAY })
                                Tab.PRAY -> PrayScreen(goToday = { tab = Tab.TODAY })
                                Tab.JOURNAL -> JournalScreen()
                                Tab.SETTINGS -> SettingsScreen(pickApps = { pickingApps = true })
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        Store.ensureToday()
    }

    private fun handle(intent: Intent?) {
        intent ?: return
        if (BuildConfig.TEST_HOOKS) testHooks(intent)
        val open = intent.getStringExtra(EXTRA_OPEN) ?: return
        pickingApps = open == "apps"
        when (open) {
            "read" -> tab = Tab.READ
            "pray" -> tab = Tab.PRAY
            "journal" -> tab = Tab.JOURNAL
            "settings" -> tab = Tab.SETTINGS
            "today" -> tab = Tab.TODAY
            "apps" -> pickingApps = true
        }
    }

    /** Only in the "ci" build used by the emulator check. */
    private fun testHooks(intent: Intent) {
        if (intent.getBooleanExtra("test_reset", false)) {
            Store.update { it.copy(chaptersToday = 0, readDone = false, prayerSecondsToday = 0, prayDone = false,
                emergencyToday = 0, emergencyUntil = emptyMap(), history = it.history - it.today) }
        }
        intent.getStringExtra("test_block")?.let { list ->
            Store.update { it.copy(onboarded = true, blocked = list.split(',').map(String::trim).filter(String::isNotEmpty).toSet()) }
        }
        if (intent.getBooleanExtra("test_complete", false)) {
            Bible.load(applicationContext)
            Store.completeReading("Test", "Emulator check takeaway")
            Store.completePrayer("")
        }
    }

    companion object {
        const val EXTRA_OPEN = "open"
    }
}
