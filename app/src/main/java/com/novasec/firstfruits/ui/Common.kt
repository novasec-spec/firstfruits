package com.novasec.firstfruits.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.novasec.firstfruits.bible.Bible

@Composable
fun SoftCard(modifier: Modifier = Modifier, color: Color = Dawn.Card, content: @Composable ColumnScope.() -> Unit) {
    // Glass card; a colour other than the default card colour tints the glass.
    val tint = if (color == Dawn.Card) Color.Transparent else color
    Column(modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp), tint = tint).padding(18.dp), content = content)
}

@Composable
fun SectionTitle(text: String, icon: ImageVector? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
        if (icon != null) {
            GlassIcon(icon, size = 28.dp, iconSize = 15.dp, glow = false)
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, color = Dawn.Gold)
    }
}

@Composable
fun VerseCard(ref: Bible.Ref, label: String = "Verse of the day") {
    SoftCard {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Dawn.Mist)
        Spacer(Modifier.height(8.dp))
        Text(
            "“" + Bible.quote(ref) + "”",
            fontFamily = Scripture, fontStyle = FontStyle.Italic,
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(8.dp))
        Text(ref.toString(), color = Dawn.Gold, style = MaterialTheme.typography.labelLarge)
    }
}

/** A thin ring that fills as progress goes from 0 to 1. */
@Composable
fun ProgressRing(progress: Float, size: Dp = 64.dp, stroke: Dp = 6.dp, center: @Composable () -> Unit = {}) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val arc = Size(this.size.width - w, this.size.height - w)
            val tl = Offset(w / 2, w / 2)
            drawArc(Color.White.copy(alpha = 0.12f), 0f, 360f, false, tl, arc, style = Stroke(w))
            drawArc(Dawn.Gold, -90f, 360f * progress.coerceIn(0f, 1f), false, tl, arc, style = Stroke(w, cap = StrokeCap.Round))
        }
        center()
    }
}

fun mmss(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

@Composable
fun Stepper(label: String, value: String, onMinus: (() -> Any?)?, onPlus: (() -> Any?)?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        IconButton(onClick = { onMinus?.invoke() }, enabled = onMinus != null) {
            Icon(Icons.Outlined.RemoveCircleOutline, "Less")
        }
        Text(value, style = MaterialTheme.typography.titleMedium, modifier = Modifier.widthIn(min = 56.dp),
            textAlign = TextAlign.Center)
        IconButton(onClick = { onPlus?.invoke() }, enabled = onPlus != null) {
            Icon(Icons.Outlined.AddCircleOutline, "More")
        }
    }
}
