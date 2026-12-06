package uz.myfinance

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private val PALETTE = listOf(Color(0xFF0A9F6E), Color(0xFFE0A21B), Color(0xFFD9573A), Color(0xFF4C7BD9), Color(0xFF9B5DE5), Color(0xFF7A8B84))

@Composable
fun StatsScreen(vm: AppVm) {
    val txns by vm.txns.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()
    var n by rememberSaveable { mutableIntStateOf(6) }
    val c = MaterialTheme.colorScheme
    val t = txns
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { TopBar("Statistika", "Tahlil va hisobotlar") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(n == 6, { n = 6 }, { Text("6 oy") }); FilterChip(n == 12, { n = 12 }, { Text("12 oy") })
            }
        }
        if (t == null) { items(3) { Skel(160.dp) } }
        else if (t.isEmpty()) { item { Empty("Statistika uchun ma'lumot yo'q", "Operatsiyalar qo'shilgach grafiklar paydo bo'ladi") } }
        else {
            val cm = cats.associateBy { it.id }
            val start = YearMonth.now().minusMonths(n - 1L)
            val range = t.filter { it.dateDay.ym() >= start }
            val tot = range.totals()
            item { AppCard { Text("Daromad va xarajat taqqoslash", fontWeight = FontWeight.ExtraBold); Spacer(Modifier.height(10.dp)); BarChart(monthSeries(t, n)) } }
            item {
                AppCard {
                    Row {
                        Column(Modifier.weight(1f)) { Text("Daromad", fontSize = 12.sp, color = c.onSurfaceVariant); Text(tot.inc.uzs(), fontWeight = FontWeight.ExtraBold, color = c.primary) }
                        Column(Modifier.weight(1f)) { Text("Xarajat", fontSize = 12.sp, color = c.onSurfaceVariant); Text(tot.exp.uzs(), fontWeight = FontWeight.ExtraBold, color = c.error) }
                        Column(Modifier.weight(1f)) { Text("Balans", fontSize = 12.sp, color = c.onSurfaceVariant); Text(tot.net.signed(), fontWeight = FontWeight.ExtraBold) }
                    }
                }
            }
            val byCat = range.filter { it.type == 1 }.groupBy { it.categoryId }.map { (id, l) -> (cm[id]?.name ?: "—") to l.sumOf { it.amount } }.sortedByDescending { it.second }
            item {
                AppCard {
                    Text("Xarajatlar kategoriyalari", fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(10.dp))
                    if (byCat.isEmpty()) Text("Xarajat yo'q", color = c.onSurfaceVariant)
                    else {
                        val top = byCat.take(5) + (if (byCat.size > 5) listOf("Boshqa" to byCat.drop(5).sumOf { it.second }) else emptyList())
                        val sum = byCat.sumOf { it.second }.coerceAtLeast(1L)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Donut(top, PALETTE)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                top.forEachIndexed { i, (nm, v) -> Dot(PALETTE[i % PALETTE.size], nm + " " + (v * 100 / sum) + "%") }
                            }
                        }
                    }
                }
            }
            item {
                AppCard {
                    Text("Eng ko'p xarajat qilingan kategoriyalar", fontWeight = FontWeight.ExtraBold)
                    val max = (byCat.firstOrNull()?.second ?: 1L).coerceAtLeast(1L)
                    byCat.take(5).forEach { (nm, v) ->
                        Spacer(Modifier.height(10.dp))
                        Row { Text(nm, Modifier.weight(1f), fontWeight = FontWeight.Bold); Text(v.uzs()) }
                        Spacer(Modifier.height(4.dp)); Progress(v.toFloat() / max.toFloat(), c.error)
                    }
                    if (byCat.isEmpty()) Text("Xarajat yo'q", color = c.onSurfaceVariant)
                }
            }
            val bySrc = range.filter { it.type == 0 }.groupBy { it.title.ifBlank { cm[it.categoryId]?.name ?: "—" } }.map { (k, l) -> k to l.sumOf { it.amount } }.sortedByDescending { it.second }
            item {
                AppCard {
                    Text("Daromad manbalari", fontWeight = FontWeight.ExtraBold)
                    val max = (bySrc.firstOrNull()?.second ?: 1L).coerceAtLeast(1L)
                    bySrc.take(5).forEach { (nm, v) ->
                        Spacer(Modifier.height(10.dp))
                        Row { Text(nm, Modifier.weight(1f), fontWeight = FontWeight.Bold); Text(v.uzs()) }
                        Spacer(Modifier.height(4.dp)); Progress(v.toFloat() / max.toFloat(), c.primary)
                    }
                    if (bySrc.isEmpty()) Text("Daromad yo'q", color = c.onSurfaceVariant)
                }
            }
            val now = YearMonth.now()
            val cur = t.filter { it.dateDay.ym() == now }.totals()
            val prev = t.filter { it.dateDay.ym() == now.minusMonths(1) }.totals()
            item {
                AppCard {
                    Text("Oylik moliyaviy xulosa", fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(6.dp))
                    Text(now.uz() + ": daromad " + cur.inc.uzs() + ", xarajat " + cur.exp.uzs() + " UZS. " +
                        (if (cur.net >= 0) "Sof foyda: " else "Sof zarar: ") + kotlin.math.abs(cur.net).uzs() + " UZS.")
                    if (prev.exp > 0) {
                        val d = (cur.exp - prev.exp) * 100 / prev.exp
                        Text("O'tgan oyga nisbatan xarajat " + (if (d >= 0) "$d% ko'p." else "${-d}% kam."), color = c.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ArchiveScreen(vm: AppVm, go: (String) -> Unit) {
    val txns by vm.txns.collectAsStateWithLifecycle()
    val c = MaterialTheme.colorScheme
    var year by rememberSaveable { mutableIntStateOf(-1) }
    val t = txns
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { TopBar("Arxiv", "Oldingi oylar") }
        if (t == null) { items(4) { Skel(70.dp) } }
        else {
            val now = YearMonth.now()
            val months = t.groupBy { it.dateDay.ym() }.filterKeys { it < now }.entries.sortedByDescending { it.key }
            if (months.isEmpty()) { item { Empty("Arxiv hozircha bo'sh", "Oy tugagach, uning hisoboti shu yerda saqlanadi") } }
            else {
                val years = months.map { it.key.year }.distinct()
                val y = if (year in years) year else years.first()
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { years.forEach { yy -> FilterChip(y == yy, { year = yy }, { Text(yy.toString()) }) } }
                }
                val yt = t.filter { it.dateDay.ym().year == y }.totals()
                item {
                    AppCard {
                        Text("$y yillik statistika", fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(8.dp))
                        Row {
                            Column(Modifier.weight(1f)) { Text("Kirim", fontSize = 12.sp, color = c.onSurfaceVariant); Text(yt.inc.uzs(), fontWeight = FontWeight.ExtraBold, color = c.primary) }
                            Column(Modifier.weight(1f)) { Text("Chiqim", fontSize = 12.sp, color = c.onSurfaceVariant); Text(yt.exp.uzs(), fontWeight = FontWeight.ExtraBold, color = c.error) }
                            Column(Modifier.weight(1f)) { Text("Balans", fontSize = 12.sp, color = c.onSurfaceVariant); Text(yt.net.signed(), fontWeight = FontWeight.ExtraBold) }
                        }
                    }
                }
                items(months.filter { it.key.year == y }, key = { it.key.toString() }) { e ->
                    val s = e.value.totals()
                    AppCard(onClick = { go("month:" + e.key) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(e.key.uz(), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                Text("Kirim " + s.inc.uzs() + " · Chiqim " + s.exp.uzs(), fontSize = 12.sp, color = c.onSurfaceVariant)
                            }
                            Text(s.net.signed(), fontWeight = FontWeight.ExtraBold, color = if (s.net >= 0) c.primary else c.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MonthScreen(vm: AppVm, ym: YearMonth, go: (String) -> Unit, back: () -> Unit) {
    val txns by vm.txns.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()
    var sel by remember { mutableStateOf<Txn?>(null) }
    val c = MaterialTheme.colorScheme
    val cm = cats.associateBy { it.id }
    val list = (txns ?: emptyList()).filter { it.dateDay.ym() == ym }
    val s = list.totals()
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        SubTop(ym.uz(), back)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(20.dp, 4.dp, 20.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                AppCard {
                    Row {
                        Column(Modifier.weight(1f)) { Text("Daromad", fontSize = 12.sp, color = c.onSurfaceVariant); Text(s.inc.uzs(), fontWeight = FontWeight.ExtraBold, color = c.primary) }
                        Column(Modifier.weight(1f)) { Text("Xarajat", fontSize = 12.sp, color = c.onSurfaceVariant); Text(s.exp.uzs(), fontWeight = FontWeight.ExtraBold, color = c.error) }
                        Column(Modifier.weight(1f)) { Text("Balans", fontSize = 12.sp, color = c.onSurfaceVariant); Text(s.net.signed(), fontWeight = FontWeight.ExtraBold) }
                    }
                }
            }
            if (list.isEmpty()) item { Empty("Bu oyda operatsiya qolmadi", "Hammasi o'chirilgan") }
            items(list, key = { it.id }) { r -> TxnRow(r, cm[r.categoryId]) { sel = r } }
        }
    }
    TxnDialogs(vm, cm, sel, { sel = it }, go)
}

@Composable
fun BudgetScreen(vm: AppVm, back: () -> Unit) {
    val txns by vm.txns.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()
    val budget by vm.budget.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    var txt by remember(budget) { mutableStateOf(if (budget > 0) budget.toString() else "") }
    var edit by remember { mutableStateOf<Category?>(null) }
    val now = YearMonth.now()
    val spent = (txns ?: emptyList()).filter { it.type == 1 && it.dateDay.ym() == now }.groupBy { it.categoryId }.mapValues { e -> e.value.sumOf { it.amount } }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        SubTop("Byudjet va limitlar", back)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(20.dp, 4.dp, 20.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                AppCard {
                    Text("Oylik byudjet", fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(txt, { s -> txt = s.filter { it.isDigit() }.take(15) }, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp),
                        suffix = { Text("UZS") }, label = { Text("Xarajat byudjeti") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = { Text((txt.toLongOrNull() ?: 0L).uzs() + " UZS") })
                    Spacer(Modifier.height(8.dp))
                    Button({ vm.setBudget(txt.toLongOrNull() ?: 0L); Toast.makeText(ctx, "Saqlandi", Toast.LENGTH_SHORT).show() }, Modifier.fillMaxWidth().height(48.dp)) { Text("Saqlash") }
                }
            }
            item { Text("Kategoriya limitlari (joriy oy)", fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 4.dp)) }
            items(cats.filter { it.type == 1 }, key = { it.id }) { cat ->
                val sp = spent[cat.id] ?: 0L
                AppCard(onClick = { edit = cat }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(cat.name, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text(if (cat.limitAmount > 0) sp.uzs() + " / " + cat.limitAmount.uzs() else "Limit yo'q", fontSize = 13.sp, color = c.onSurfaceVariant)
                        Icon(Icons.Rounded.Edit, null, tint = c.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp).size(18.dp))
                    }
                    if (cat.limitAmount > 0) {
                        Spacer(Modifier.height(8.dp))
                        val r = sp.toFloat() / cat.limitAmount.toFloat()
                        Progress(r, if (r >= 0.8f) c.error else c.primary)
                    }
                }
            }
        }
    }
    val e = edit
    if (e != null) {
        var v by remember(e.id) { mutableStateOf(if (e.limitAmount > 0) e.limitAmount.toString() else "") }
        AlertDialog(
            onDismissRequest = { edit = null },
            title = { Text(e.name + " limiti") },
            text = { OutlinedTextField(v, { s -> v = s.filter { it.isDigit() }.take(15) }, singleLine = true, suffix = { Text("UZS") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), placeholder = { Text("0 = limitsiz") }) },
            confirmButton = { TextButton(onClick = { vm.setLimit(e, v.toLongOrNull() ?: 0L); edit = null }) { Text("Saqlash") } },
            dismissButton = { TextButton(onClick = { edit = null }) { Text("Bekor qilish") } }
        )
    }
}

@Composable
fun RemindersScreen(vm: AppVm, back: () -> Unit) {
    val list by vm.reminders.collectAsStateWithLifecycle()
    val c = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    var add by remember { mutableStateOf(false) }
    val today = LocalDate.now().toEpochDay()
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        SubTop("Kutilayotgan to'lovlar", back)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(20.dp, 4.dp, 20.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (list.isEmpty()) item { Empty("Eslatmalar yo'q", "To'lov muddatini qo'shib qo'ying") }
            items(list, key = { it.id }) { r ->
                val late = !r.done && r.dueDay < today
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(r.done, { vm.toggleReminder(r) })
                        Column(Modifier.weight(1f)) {
                            Text(r.title, fontWeight = FontWeight.Bold)
                            Text(r.dueDay.toDate().uz() + (if (r.amount > 0) " · " + r.amount.uzs() + " UZS" else "") + (if (late) " · muddati o'tgan" else ""),
                                fontSize = 12.sp, color = if (late) c.error else c.onSurfaceVariant)
                        }
                        IconButton(onClick = { vm.deleteReminder(r) }) { Icon(Icons.Rounded.Delete, "O'chirish", tint = c.onSurfaceVariant) }
                    }
                }
            }
        }
        Button({ add = true }, Modifier.fillMaxWidth().padding(20.dp).height(52.dp), shape = RoundedCornerShape(18.dp)) { Text("Yangi eslatma", fontWeight = FontWeight.ExtraBold) }
    }
    if (add) {
        var ti by remember { mutableStateOf("") }
        var am by remember { mutableStateOf("") }
        var dt by remember { mutableStateOf(LocalDate.now()) }
        AlertDialog(
            onDismissRequest = { add = false },
            title = { Text("Yangi eslatma") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(ti, { ti = it }, singleLine = true, label = { Text("Nomi") })
                    OutlinedTextField(am, { s -> am = s.filter { it.isDigit() }.take(15) }, singleLine = true, label = { Text("Summa (ixtiyoriy)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedButton(onClick = { DatePickerDialog(ctx, { _, y, m, d -> dt = LocalDate.of(y, m + 1, d) }, dt.year, dt.monthValue - 1, dt.dayOfMonth).show() }) { Text(dt.uz()) }
                }
            },
            confirmButton = { TextButton(onClick = { if (ti.isNotBlank()) { vm.addReminder(Reminder(title = ti.trim(), amount = am.toLongOrNull() ?: 0L, dueDay = dt.toEpochDay())); add = false } }) { Text("Qo'shish") } },
            dismissButton = { TextButton(onClick = { add = false }) { Text("Bekor qilish") } }
        )
    }
}

@Composable
fun SettingsScreen(vm: AppVm, go: (String) -> Unit, back: () -> Unit) {
    val mode by vm.theme.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.colorScheme
    var pending by remember { mutableStateOf<android.net.Uri?>(null) }

    fun write(uri: android.net.Uri?, producer: suspend () -> String) {
        if (uri == null) return
        scope.launch {
            try {
                val s = producer()
                ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(s.toByteArray(Charsets.UTF_8)) }
                Toast.makeText(ctx, "Fayl saqlandi", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) { Toast.makeText(ctx, "Xatolik: fayl saqlanmadi", Toast.LENGTH_LONG).show() }
        }
    }
    val jsonOut = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { write(it) { vm.exportJson() } }
    val csvOut = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { write(it) { vm.exportCsv() } }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { pending = it }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())) {
        SubTop("Sozlamalar", back)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AppCard {
                Text("Mavzu", fontWeight = FontWeight.ExtraBold)
                listOf("Tizim bo'yicha", "Yorug' (Light)", "Qorong'i (Dark)").forEachIndexed { i, l ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { vm.setTheme(i) }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(mode == i, { vm.setTheme(i) }); Text(l)
                    }
                }
            }
            AppCard(onClick = { go("cats") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Kategoriyalar", Modifier.weight(1f), fontWeight = FontWeight.ExtraBold)
                    Icon(Icons.Rounded.Edit, null, tint = c.onSurfaceVariant)
                }
                Text("Qo'shish, nomini o'zgartirish, o'chirish", fontSize = 13.sp, color = c.onSurfaceVariant)
            }
            AppCard {
                Text("Ma'lumotlar", fontWeight = FontWeight.ExtraBold)
                Text("Barcha ma'lumotlar faqat shu telefonda saqlanadi.", fontSize = 13.sp, color = c.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                OutlinedButton({ jsonOut.launch("MyFinance-zaxira.json") }, Modifier.fillMaxWidth().height(48.dp)) { Icon(Icons.Rounded.Download, null); Text("  JSON zaxira nusxa / eksport") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton({ csvOut.launch("MyFinance.csv") }, Modifier.fillMaxWidth().height(48.dp)) { Icon(Icons.Rounded.Download, null); Text("  CSV eksport") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton({ pick.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth().height(48.dp)) { Icon(Icons.Rounded.Upload, null); Text("  Zaxiradan tiklash") }
            }
            Text("MyFinance 1.0", Modifier.padding(8.dp), color = c.onSurfaceVariant, fontSize = 12.sp)
        }
    }
    val p = pending
    if (p != null) {
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Ma'lumotlar tiklansinmi?") },
            text = { Text("Hozirgi barcha ma'lumotlar zaxiradagi ma'lumotlar bilan almashtiriladi.") },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    scope.launch {
                        try {
                            val s = ctx.contentResolver.openInputStream(p)?.use { it.readLimited(MAX_IMPORT_BYTES).toString(Charsets.UTF_8) } ?: throw IllegalStateException()
                            vm.importJson(s)
                            Toast.makeText(ctx, "Ma'lumotlar tiklandi", Toast.LENGTH_LONG).show()
                        } catch (e: IllegalArgumentException) {
                            Toast.makeText(ctx, "Tiklanmadi: " + (e.message ?: "fayl noto'g'ri"), Toast.LENGTH_LONG).show()
                        } catch (e: Exception) { Toast.makeText(ctx, "Xatolik: fayl noto'g'ri yoki buzilgan", Toast.LENGTH_LONG).show() }
                    }
                }) { Text("Tiklash", color = c.error) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Bekor qilish") } }
        )
    }
}

@Composable
fun CategoriesScreen(vm: AppVm, back: () -> Unit) {
    val cats by vm.cats.collectAsStateWithLifecycle()
    val txns by vm.txns.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    var rename by remember { mutableStateOf<Category?>(null) }
    var delete by remember { mutableStateOf<Category?>(null) }
    var addType by remember { mutableIntStateOf(-1) }
    val used = (txns ?: emptyList()).groupBy { it.categoryId }.mapValues { e -> e.value.size }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        SubTop("Kategoriyalar", back)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(20.dp, 4.dp, 20.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "Daromad kategoriyalari", 1 to "Xarajat kategoriyalari").forEach { (type, label) ->
                item(key = "h$type") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.weight(1f), fontWeight = FontWeight.ExtraBold)
                        TextButton(onClick = { addType = type }) { Text("+ Yangi") }
                    }
                }
                items(cats.filter { it.type == type }, key = { it.id }) { cat ->
                    AppCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(cat.name, fontWeight = FontWeight.Bold)
                                Text((used[cat.id] ?: 0).toString() + " ta operatsiya", fontSize = 12.sp, color = c.onSurfaceVariant)
                            }
                            IconButton(onClick = { rename = cat }) { Icon(Icons.Rounded.Edit, "Nomini o'zgartirish") }
                            IconButton(onClick = { delete = cat }) { Icon(Icons.Rounded.Delete, "O'chirish", tint = c.error) }
                        }
                    }
                }
            }
        }
    }
    val r = rename
    if (r != null) {
        var v by remember(r.id) { mutableStateOf(r.name) }
        AlertDialog(
            onDismissRequest = { rename = null },
            title = { Text("Nomini o'zgartirish") },
            text = { OutlinedTextField(v, { v = it }, singleLine = true, label = { Text("Nomi") }) },
            confirmButton = {
                TextButton(onClick = {
                    if (vm.renameCategory(r, v)) rename = null
                    else Toast.makeText(ctx, "Nom bo'sh yoki bunday kategoriya mavjud", Toast.LENGTH_SHORT).show()
                }) { Text("Saqlash") }
            },
            dismissButton = { TextButton(onClick = { rename = null }) { Text("Bekor qilish") } }
        )
    }
    val d = delete
    if (d != null) {
        val n = used[d.id] ?: 0
        AlertDialog(
            onDismissRequest = { delete = null },
            title = { Text("Kategoriya o'chirilsinmi?") },
            text = {
                Text(
                    if (n > 0) d.name + " kategoriyasi " + n + " ta operatsiyada ishlatilgan, shuning uchun o'chirib bo'lmaydi. Avval operatsiyalarni boshqa kategoriyaga o'tkazing."
                    else d.name + " kategoriyasi o'chiriladi."
                )
            },
            confirmButton = {
                if (n > 0) TextButton(onClick = { delete = null }) { Text("Tushunarli") }
                else TextButton(onClick = { vm.deleteCategory(d); delete = null }) { Text("O'chirish", color = c.error) }
            },
            dismissButton = { if (n == 0) TextButton(onClick = { delete = null }) { Text("Bekor qilish") } }
        )
    }
    if (addType != -1) {
        var nm by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addType = -1 },
            title = { Text("Yangi kategoriya") },
            text = { OutlinedTextField(nm, { nm = it }, singleLine = true, label = { Text("Nomi") }) },
            confirmButton = { TextButton(onClick = { if (nm.isNotBlank()) { vm.addCategory(nm, addType) { }; addType = -1 } }) { Text("Qo'shish") } },
            dismissButton = { TextButton(onClick = { addType = -1 }) { Text("Bekor qilish") } }
        )
    }
}
