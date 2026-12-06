package uz.myfinance

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightC = lightColorScheme(
    primary = Color(0xFF0A7F58), onPrimary = Color.White, primaryContainer = Color(0xFFDDF3E8), onPrimaryContainer = Color(0xFF06382A),
    background = Color(0xFFF4F7F5), onBackground = Color(0xFF0F1F1A), surface = Color.White, onSurface = Color(0xFF0F1F1A),
    surfaceVariant = Color(0xFFE6EDE9), onSurfaceVariant = Color(0xFF55665F), outline = Color(0xFFD5DED9),
    error = Color(0xFFB4331A), errorContainer = Color(0xFFFBE5DF)
)
private val DarkC = darkColorScheme(
    primary = Color(0xFF3DDC97), onPrimary = Color(0xFF06201A), primaryContainer = Color(0xFF17382B), onPrimaryContainer = Color(0xFFBFF0DA),
    background = Color(0xFF0D1411), onBackground = Color(0xFFE8F1EC), surface = Color(0xFF17211C), onSurface = Color(0xFFE8F1EC),
    surfaceVariant = Color(0xFF243029), onSurfaceVariant = Color(0xFF9DB0A6), outline = Color(0xFF2C3A33),
    error = Color(0xFFFF8A6B), errorContainer = Color(0xFF3A201A)
)

@Composable
private fun anim(c: Color): Color = animateColorAsState(c, tween(500), label = "theme").value

@Composable
fun MyFinanceTheme(mode: Int, content: @Composable () -> Unit) {
    val dark = when (mode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val s = if (dark) DarkC else LightC
    val scheme = s.copy(
        primary = anim(s.primary), onPrimary = anim(s.onPrimary), primaryContainer = anim(s.primaryContainer),
        onPrimaryContainer = anim(s.onPrimaryContainer), background = anim(s.background), onBackground = anim(s.onBackground),
        surface = anim(s.surface), onSurface = anim(s.onSurface), surfaceVariant = anim(s.surfaceVariant),
        onSurfaceVariant = anim(s.onSurfaceVariant), outline = anim(s.outline), error = anim(s.error), errorContainer = anim(s.errorContainer)
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun AppCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    val m = modifier.fillMaxWidth().then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier)
    Card(m, shape = shape, colors = CardDefaults.cardColors(containerColor = c.surface), border = BorderStroke(1.dp, c.outline)) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun Skel(h: androidx.compose.ui.unit.Dp) {
    val t = rememberInfiniteTransition(label = "skel")
    val a by t.animateFloat(0.05f, 0.16f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "a")
    Box(Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = a)))
}

@Composable
fun Progress(p: Float, color: Color) {
    val a by animateFloatAsState(p.coerceIn(0f, 1f), tween(700), label = "p")
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(a).clip(RoundedCornerShape(4.dp)).background(color))
    }
}

@Composable
fun Empty(title: String, sub: String) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(88.dp).clip(RoundedCornerShape(30.dp)).background(c.primaryContainer), Alignment.Center) {
            Icon(Icons.Rounded.Inbox, null, tint = c.primary, modifier = Modifier.size(42.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text(sub, fontSize = 14.sp, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
fun TopBar(title: String, sub: String, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(sub, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(title, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        }
        actions()
    }
}

@Composable
fun SubTop(title: String, back: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Orqaga") }
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun CountUp(v: Long, color: Color, size: Int) {
    val p = remember(v) { Animatable(0f) }
    LaunchedEffect(v) { p.animateTo(1f, tween(700)) }
    val shown = if (p.value >= 1f) v else (v * p.value.toDouble()).toLong()
    Text(shown.uzs(), color = color, fontSize = size.sp, fontWeight = FontWeight.ExtraBold)
}

@Composable
fun BarChart(data: List<Triple<String, Long, Long>>) {
    val c = MaterialTheme.colorScheme
    val inc = c.primary; val exp = c.error
    val p = remember { Animatable(0f) }
    LaunchedEffect(data) { p.snapTo(0f); p.animateTo(1f, tween(900)) }
    val max = (data.maxOfOrNull { maxOf(it.second, it.third) } ?: 1L).coerceAtLeast(1L)
    Column {
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val slot = size.width / data.size
            val bw = minOf(slot * 0.32f, 18.dp.toPx())
            val gap = 1.dp.toPx()
            data.forEachIndexed { i, (_, a, b) ->
                val cx = slot * i + slot / 2
                val ha = size.height * (a.toFloat() / max) * p.value
                val hb = size.height * (b.toFloat() / max) * p.value
                drawRoundRect(inc, Offset(cx - bw - gap, size.height - ha), Size(bw, ha), CornerRadius(bw / 2))
                drawRoundRect(exp, Offset(cx + gap, size.height - hb), Size(bw, hb), CornerRadius(bw / 2))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            data.forEach { Text(it.first, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 10.sp, maxLines = 1, color = c.onSurfaceVariant) }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Dot(inc, "Daromad"); Dot(exp, "Xarajat")
        }
    }
}

@Composable
fun Dot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(color))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Donut(items: List<Pair<String, Long>>, colors: List<Color>) {
    val total = items.sumOf { it.second }.coerceAtLeast(1L)
    val p = remember { Animatable(0f) }
    LaunchedEffect(items) { p.snapTo(0f); p.animateTo(1f, tween(900)) }
    Canvas(Modifier.size(130.dp)) {
        val sw = 26.dp.toPx()
        val d = Size(size.width - sw, size.height - sw)
        val tl = Offset(sw / 2, sw / 2)
        var start = -90f
        items.forEachIndexed { i, (_, v) ->
            val full = 360f * v.toFloat() / total.toFloat() * p.value
            drawArc(color = colors[i % colors.size], startAngle = start, sweepAngle = maxOf(0f, full - 1.5f), useCenter = false, topLeft = tl, size = d, style = Stroke(sw))
            start += full
        }
    }
}

@Composable
fun TxnRow(t: Txn, cat: Category?, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val inc = t.type == 0
    val col = if (inc) c.primary else c.error
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(if (inc) c.primaryContainer else c.errorContainer), Alignment.Center) {
            Icon(if (inc) Icons.Rounded.NorthEast else Icons.Rounded.SouthEast, null, tint = col)
        }
        Column(Modifier.weight(1f)) {
            Text(t.title.ifBlank { cat?.name ?: "—" }, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text((cat?.name ?: "—") + " · " + t.dateDay.toDate().uz(), fontSize = 12.sp, color = c.onSurfaceVariant)
        }
        Text((if (inc) "+" else "−") + t.amount.uzs(), color = col, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun TxnDialogs(vm: AppVm, cats: Map<Long, Category>, sel: Txn?, onSel: (Txn?) -> Unit, go: (String) -> Unit) {
    val c = MaterialTheme.colorScheme
    var del by remember { mutableStateOf<Txn?>(null) }
    if (sel != null) {
        AlertDialog(
            onDismissRequest = { onSel(null) },
            title = { Text(if (sel.type == 0) "Daromad" else "Xarajat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text((if (sel.type == 0) "+" else "−") + sel.amount.uzs() + " UZS", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Kategoriya: " + (cats[sel.categoryId]?.name ?: "—"))
                    if (sel.title.isNotBlank()) Text((if (sel.type == 0) "Manba: " else "Nima uchun: ") + sel.title)
                    Text("Sana: " + sel.dateDay.toDate().uz())
                    if (sel.note.isNotBlank()) Text("Izoh: " + sel.note)
                }
            },
            confirmButton = { TextButton(onClick = { go("edit:" + sel.id); onSel(null) }) { Text("Tahrirlash") } },
            dismissButton = { TextButton(onClick = { del = sel; onSel(null) }) { Text("O'chirish", color = c.error) } }
        )
    }
    val d = del
    if (d != null) {
        AlertDialog(
            onDismissRequest = { del = null },
            title = { Text("Operatsiya o'chirilsinmi?") },
            text = { Text("Bu amalni qaytarib bo'lmaydi. Barcha hisobotlar qayta hisoblanadi.") },
            confirmButton = { TextButton(onClick = { vm.deleteTxn(d); del = null }) { Text("O'chirish", color = c.error) } },
            dismissButton = { TextButton(onClick = { del = null }) { Text("Bekor qilish") } }
        )
    }
}
