package com.novasec.firstfruits.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novasec.firstfruits.data.Store
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class Filter(val label: String) { ALL("All"), READING("Readings"), PRAYER("Prayers"), ANSWERED("Answered") }

@Composable
fun JournalScreen() {
    val s by Store.state.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf(Filter.ALL) }
    val fmt = remember { DateTimeFormatter.ofPattern("EEE d MMM yyyy") }

    DawnBackground {
        LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Journal", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Filter.entries.forEach { f ->
                        FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label) })
                    }
                }
            }
            if (filter == Filter.ANSWERED) {
                val answered = s.prayers.filter { it.answered != null }
                if (answered.isEmpty()) item { Empty("Answered prayers will gather here.") }
                items(answered, key = { it.id }) { p ->
                    SoftCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GlassIcon(Icons.Outlined.CheckCircle, tint = Dawn.Sage, size = 36.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(p.text, style = MaterialTheme.typography.titleMedium)
                                Text("Asked ${p.created} · answered ${p.answered}", color = Dawn.Mist,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            } else {
                val entries = s.journal.filter {
                    when (filter) {
                        Filter.READING -> it.kind == "reading"
                        Filter.PRAYER -> it.kind == "prayer"
                        else -> true
                    }
                }
                if (entries.isEmpty()) item { Empty("Your takeaways and prayer notes will gather here, day by day.") }
                items(entries, key = { it.time }) { e ->
                    SoftCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GlassIcon(if (e.kind == "reading") Icons.Outlined.MenuBook else Icons.Outlined.VolunteerActivism,
                                size = 28.dp, iconSize = 15.dp, glow = false)
                            Spacer(Modifier.width(8.dp))
                            Text(e.ref, color = Dawn.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            Text(runCatching { LocalDate.parse(e.day).format(fmt) }.getOrDefault(e.day),
                                color = Dawn.Mist, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(e.text, fontFamily = Scripture, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun Empty(text: String) {
    Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        GlassIcon(Icons.Outlined.EditNote, tint = Dawn.Mist, size = 72.dp, iconSize = 34.dp)
        Spacer(Modifier.height(10.dp))
        Text(text, color = Dawn.Mist)
    }
}
