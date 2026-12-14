package com.novasec.firstfruits.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.novasec.firstfruits.bible.Bible
import com.novasec.firstfruits.data.Rules
import com.novasec.firstfruits.data.Store
import kotlinx.coroutines.delay

@Composable
fun ReadScreen(goPray: () -> Unit) {
    val s by Store.state.collectAsStateWithLifecycle()
    var keepReading by remember { mutableStateOf(false) }
    var pickBook by remember { mutableStateOf(false) }

    DawnBackground {
        when {
            // The day's chapters are read: ask for a takeaway before reading counts as done.
            !s.readDone && s.chaptersToday >= s.chaptersPerDay -> TakeawayStep(s.readRefs, goPray)
            s.readDone && !keepReading -> ReadingDone(s.readRefs, s.prayDone, goPray, onMore = { keepReading = true })
            else -> ChapterReader(
                book = s.planBook, chapter = s.planChapter,
                header = if (s.readDone) "Extra reading" else "Chapter ${s.chaptersToday + 1} of ${s.chaptersPerDay} today",
                onChangeBook = { pickBook = true },
                onFinished = { ref -> Store.finishChapter(Bible.chapterCounts(), ref) },
            )
        }
    }

    if (pickBook) BookPicker(onPick = { b ->
        Store.update { it.copy(planBook = b, planChapter = 1) }
        pickBook = false
    }, onDismiss = { pickBook = false })
}

@Composable
private fun ChapterReader(book: Int, chapter: Int, header: String, onChangeBook: () -> Unit, onFinished: (String) -> Unit) {
    val verses = remember(book, chapter) { Bible.chapter(book, chapter) }
    val minSeconds = remember(book, chapter) { Rules.chapterMinSeconds(Bible.wordCount(book, chapter)) }
    var elapsed by remember(book, chapter) { mutableIntStateOf(0) }
    var reachedEnd by remember(book, chapter) { mutableStateOf(false) }
    val list = rememberLazyListState()
    LaunchedEffect(book, chapter) { list.scrollToItem(0) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(book, chapter) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) { delay(1000); elapsed++ }
        }
    }
    val atEnd by remember {
        derivedStateOf {
            val info = list.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()
            last != null && last.index == info.totalItemsCount - 1
        }
    }
    LaunchedEffect(atEnd) { if (atEnd) reachedEnd = true }
    val ref = Bible.name(book, chapter)

    LazyColumn(state = list, modifier = Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(22.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(header.uppercase(), style = MaterialTheme.typography.labelMedium, color = Dawn.Mist, modifier = Modifier.weight(1f))
                TextButton(onClick = onChangeBook) {
                    Icon(Icons.Outlined.SwapHoriz, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Change book")
                }
            }
            Text(ref, style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(18.dp))
        }
        itemsIndexed(verses) { i, v ->
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Dawn.Gold, fontSize = 12.sp, baselineShift = androidx.compose.ui.text.style.BaselineShift.Superscript)) {
                        append("${i + 1} ")
                    }
                    append(v)
                },
                fontFamily = Scripture, fontSize = 19.sp, lineHeight = 30.sp,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }
        item {
            Spacer(Modifier.height(16.dp))
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(elapsed.toFloat() / minSeconds, size = 56.dp) {
                        Icon(Icons.Outlined.Schedule, null, tint = Dawn.Cream, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        val left = (minSeconds - elapsed).coerceAtLeast(0)
                        Text(if (left > 0) "Take your time" else "Well read", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (left > 0) "Finish unlocks in ${mmss(left)}. Read slowly; let it speak."
                            else "You can finish this chapter now.",
                            color = Dawn.Mist, style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onFinished(ref) },
                    enabled = reachedEnd && elapsed >= minSeconds,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Icon(Icons.Outlined.Done, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Finish $ref")
                }
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun TakeawayStep(refs: String, goPray: () -> Unit) {
    var text by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(Icons.Outlined.Lightbulb, null, tint = Dawn.Gold, modifier = Modifier.size(36.dp))
        Text("What stood out to you?", style = MaterialTheme.typography.headlineLarge)
        Text("From $refs. One line is enough: a verse, a thought, a word for today.", color = Dawn.Mist)
        OutlinedTextField(
            value = text, onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
            placeholder = { Text("Today I noticed…") },
        )
        Button(
            onClick = {
                Store.completeReading(refs, text)
                goPray()
            },
            enabled = Rules.takeawayOk(text),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) { Text("Save and finish reading") }
    }
}

@Composable
private fun ReadingDone(refs: String, prayDone: Boolean, goPray: () -> Unit, onMore: () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Outlined.AutoStories, null, tint = Dawn.Gold, modifier = Modifier.size(48.dp))
        Text("Reading done", style = MaterialTheme.typography.headlineLarge)
        Text(refs.ifEmpty { "Today's reading" }, color = Dawn.Mist)
        if (!prayDone) Button(onClick = goPray, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Icon(Icons.Outlined.VolunteerActivism, null)
            Spacer(Modifier.width(8.dp))
            Text("Now, pray")
        }
        OutlinedButton(onClick = onMore, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Keep reading") }
    }
}

@Composable
fun BookPicker(onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Read from") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                itemsIndexed(Bible.books) { i, name ->
                    Text(
                        name,
                        Modifier.fillMaxWidth().clickable { onPick(i) }.padding(vertical = 10.dp),
                        color = if (i >= 39) Dawn.Cream else Dawn.Mist,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
