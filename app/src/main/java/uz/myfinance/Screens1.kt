package uz.myfinance

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun Dashboard(vm: AppVm, go: (String) -> Unit) {
    val txns by vm.txns.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()
    val rems by vm.reminders.collectAsStateWithLifecycle()
    val budget by vm.budget.collectAsStateWithLifecycle()
    val c = MaterialTheme.colorScheme
    val t = txns
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            TopBar("MyFinance", "Xayrli kun") {
                IconButton(onClick = { go("rem") }) { Icon(Icons.Rounded.Notifications, "Eslatmalar") }
                IconButton(onClick = { go("budget") }) { Icon(Icons.Rounded.Savings, "Byudjet") }
                IconButton(onClick = { go("set") }) { Icon(Icons.Rounded.Settings, "Sozlamalar") }
            }
        }
        if (t == null) {
            items(4) { Skel(110.dp) }
        } else {
            val now = YearMonth.now()
            val all = t.totals()
            val cur = t.filter { it.dateDay.ym() == now }.totals()
            val cm = cats.associateBy { it.id }
            item {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(c.primary, c.primary.copy(alpha = 0.72f)))).padding(20.dp)) {
                    Column {
                        Text("Jami sof natija", color = c.onPrimary.copy(alpha = 0.85f), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CountUp(all.net, c.onPrimary, 32); Text("UZS", color = c.onPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 5.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MiniStat("Daromad · " + UZ_MONTHS_SHORT[now.monthValue - 1], cur.inc, Modifier.weight(1f))
                            MiniStat("Xarajat · " + UZ_MONTHS_SHORT[now.monthValue - 1], cur.exp, Modifier.weight(1f))
                        }
                    }
                }
            }
            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (cur.net >= 0) "Sof foyda (joriy oy)" else "Sof zarar (joriy oy)", Modifier.weight(1f), color = c.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        Text(cur.net.signed() + " UZS", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = if (cur.net >= 0) c.primary else c.error)
                    }
                    if (budget > 0) {
                        Spacer(Modifier.height(12.dp))
                        val ratio = cur.exp.toFloat() / budget.toFloat()
                        Row { Text("Oylik byudjet", Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Bold); Text(cur.exp.uzs() + " / " + budget.uzs(), fontSize = 13.sp) }
                        Spacer(Modifier.height(6.dp))
                        Progress(ratio, if (ratio >= 0.9f) c.error else c.primary)
                    }
                }
            }
            val alerts = limitAlerts(t, cats)
            if (alerts.isNotEmpty()) item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    alerts.forEach { (cat, _, pct) ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.errorContainer).clickable { go("budget") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Warning, null, tint = c.error)
                            Text(cat.name + (if (pct >= 100) " limiti oshdi (" else " limiti yaqinlashdi (") + pct + "%)", color = c.error, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
            val today0 = LocalDate.now().toEpochDay()
            val soon = rems.filter { !it.done && it.dueDay >= today0 && it.dueDay <= today0 + 7 }
            if (soon.isNotEmpty()) item {
                AppCard(onClick = { go("rem") }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Notifications, null, tint = c.primary)
                        Text("Yaqin 7 kunda " + soon.size + " ta to'lov kutilmoqda", fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button({ go("add:0") }, Modifier.weight(1f).height(48.dp)) { Icon(Icons.Rounded.Add, null); Text(" Daromad") }
                    FilledTonalButton({ go("add:1") }, Modifier.weight(1f).height(48.dp)) { Icon(Icons.Rounded.Remove, null); Text(" Xarajat") }
                }
            }
            item { AppCard { Text("Oylar bo'yicha taqqoslash", fontWeight = FontWeight.ExtraBold); Spacer(Modifier.height(10.dp)); BarChart(monthSeries(t, 6)) } }
            item {
                AppCard {
                    Text("Oxirgi operatsiyalar", fontWeight = FontWeight.ExtraBold)
                    if (t.isEmpty()) Empty("Hali operatsiya yo'q", "Birinchi daromad yoki xarajatni qo'shing")
                    else t.take(5).forEach { TxnRow(it, cm[it.categoryId]) { go("edit:" + it.id) } }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, v: Long, m: Modifier) {
    Column(m.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.16f)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(label, color = MaterialTheme.colorScheme.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(v.uzs(), color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun HistoryScreen(vm: AppVm, go: (String) -> Unit) {
    val txns by vm.txns.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()
    var q by rememberSaveable { mutableStateOf("") }
    var f by rememberSaveable { mutableIntStateOf(-1) }
    var asc by rememberSaveable { mutableStateOf(false) }
    var catF by rememberSaveable { mutableLongStateOf(-1L) }
    var menu by remember { mutableStateOf(false) }
    var sel by remember { mutableStateOf<Txn?>(null) }
    val cm = cats.associateBy { it.id }
    val t = txns
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { TopBar("Amallar tarixi", "Barcha kirim va chiqim") }
        item {
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp),
                leadingIcon = { Icon(Icons.Rounded.Search, null) }, placeholder = { Text("Operatsiyani qidirish") })
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(f == -1, { f = -1 }, { Text("Barchasi") })
                FilterChip(f == 0, { f = 0 }, { Text("Kirim") })
                FilterChip(f == 1, { f = 1 }, { Text("Chiqim") })
                FilterChip(true, { asc = !asc }, { Text(if (asc) "Sana ↑" else "Sana ↓") })
                Box {
                    FilterChip(catF != -1L, { menu = true }, { Text(cm[catF]?.name ?: "Kategoriya") })
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(text = { Text("Barcha kategoriyalar") }, onClick = { catF = -1L; menu = false })
                        cats.forEach { cat -> DropdownMenuItem(text = { Text(cat.name) }, onClick = { catF = cat.id; menu = false }) }
                    }
                }
            }
        }
        if (t == null) {
            items(5) { Skel(60.dp) }
        } else {
            val qq = q.trim()
            val list = t.filter {
                (f == -1 || it.type == f) && (catF == -1L || it.categoryId == catF) &&
                    (qq.isEmpty() || listOf(it.title, it.note, cm[it.categoryId]?.name ?: "", it.amount.toString()).any { s -> s.contains(qq, true) })
            }.let { l -> if (asc) l.sortedWith(compareBy<Txn>({ it.dateDay }, { it.id })) else l.sortedWith(compareByDescending<Txn> { it.dateDay }.thenByDescending { it.id }) }
            if (list.isEmpty()) {
                item { if (t.isEmpty()) Empty("Hali operatsiya yo'q", "+ tugmasi orqali birinchisini qo'shing") else Empty("Hech narsa topilmadi", "Qidiruv yoki filtrni o'zgartirib ko'ring") }
            } else {
                list.groupBy { it.dateDay }.forEach { (day, rows) ->
                    item(key = "h$day") { Text(day.toDate().uz().uppercase(), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp)) }
                    items(rows, key = { it.id }) { r -> TxnRow(r, cm[r.categoryId]) { sel = r } }
                }
            }
        }
    }
    TxnDialogs(vm, cm, sel, { sel = it }, go)
}

@Composable
fun AddScreen(vm: AppVm, startType: Int, editId: Long?, back: () -> Unit) {
    val txns by vm.txns.collectAsStateWithLifecycle()
    val t = txns
    if (editId == null) {
        AddForm(vm, startType, null, back)
    } else if (t == null) {
        Column(Modifier.fillMaxSize().statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SubTop("Yuklanmoqda", back)
            Box(Modifier.padding(horizontal = 20.dp)) { Skel(120.dp) }
        }
    } else {
        val e = t.firstOrNull { it.id == editId }
        if (e == null) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                SubTop("Topilmadi", back)
                Empty("Operatsiya topilmadi", "U o'chirilgan bo'lishi mumkin")
            }
        } else {
            key(e.id) { AddForm(vm, startType, e, back) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddForm(vm: AppVm, startType: Int, editing: Txn?, back: () -> Unit) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val txns by vm.txns.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()
    val budget by vm.budget.collectAsStateWithLifecycle()
    var type by rememberSaveable { mutableIntStateOf(editing?.type ?: startType) }
    var amount by rememberSaveable { mutableStateOf(editing?.amount?.toString() ?: "") }
    var catId by rememberSaveable { mutableLongStateOf(editing?.categoryId ?: -1L) }
    var title by rememberSaveable { mutableStateOf(editing?.title ?: "") }
    var note by rememberSaveable { mutableStateOf(editing?.note ?: "") }
    var dateDay by rememberSaveable { mutableLongStateOf(editing?.dateDay ?: LocalDate.now().toEpochDay()) }
    val date = dateDay.toDate()
    var err by rememberSaveable { mutableStateOf<String?>(null) }
    var newCat by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState())) {
        SubTop(if (editing != null) "Tahrirlash" else if (type == 0) "Daromad qo'shish" else "Xarajat qo'shish", back)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surfaceVariant).padding(4.dp)) {
                listOf("Daromad", "Xarajat").forEachIndexed { i, l ->
                    val on = type == i
                    Box(
                        Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp)).background(if (on) (if (i == 0) c.primary else c.error) else Color.Transparent)
                            .clickable { type = i; if (cats.none { it.id == catId && it.type == i }) catId = -1L },
                        Alignment.Center
                    ) { Text(l, fontWeight = FontWeight.ExtraBold, color = if (on) c.surface else c.onSurfaceVariant) }
                }
            }
            OutlinedTextField(
                amount, { s -> amount = s.filter { it.isDigit() }.take(15) }, Modifier.fillMaxWidth(),
                label = { Text("Summa") }, suffix = { Text("UZS") }, singleLine = true, shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold),
                supportingText = { Text(((amount.toLongOrNull() ?: 0L).uzs()) + " UZS") }
            )
            Text("Kategoriya", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = c.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                cats.filter { it.type == type }.forEach { cat -> FilterChip(catId == cat.id, { catId = cat.id }, { Text(cat.name) }) }
                AssistChip(onClick = { newCat = true }, label = { Text("+ Yangi") })
            }
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), singleLine = true,
                label = { Text(if (type == 0) "Daromad manbasi" else "Nima uchun sarflandi") })
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), label = { Text("Izoh (ixtiyoriy)") })
            OutlinedButton(
                onClick = { DatePickerDialog(ctx, { _, y, m, d -> dateDay = LocalDate.of(y, m + 1, d).toEpochDay() }, date.year, date.monthValue - 1, date.dayOfMonth).show() },
                Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)
            ) { Icon(Icons.Rounded.CalendarMonth, null); Text("  " + date.uz()) }
            if (err != null) Text(err!!, color = c.error, fontWeight = FontWeight.Bold)
            Button(
                onClick = {
                    val a = amount.toLongOrNull() ?: 0L
                    if (a <= 0L) { err = "Summani kiriting" }
                    else if (cats.none { it.id == catId }) { err = "Kategoriyani tanlang" }
                    else {
                        val tx = Txn(id = editing?.id ?: 0L, type = type, amount = a, categoryId = catId, title = title.trim(), note = note.trim(),
                            dateDay = date.toEpochDay(), createdAt = editing?.createdAt ?: System.currentTimeMillis())
                        if (editing != null) vm.updateTxn(tx) else vm.addTxn(tx)
                        if (type == 1) {
                            val ym = YearMonth.from(date)
                            val others = (txns ?: emptyList()).filter { it.type == 1 && it.id != tx.id && it.dateDay.ym() == ym }
                            val spentCat = others.filter { it.categoryId == catId }.sumOf { it.amount } + a
                            val lim = cats.firstOrNull { it.id == catId }?.limitAmount ?: 0L
                            val spentAll = others.sumOf { it.amount } + a
                            if (lim > 0 && spentCat >= lim) Toast.makeText(ctx, "Diqqat: kategoriya limiti oshdi!", Toast.LENGTH_LONG).show()
                            else if (lim > 0 && spentCat * 100 >= lim * 80) Toast.makeText(ctx, "Kategoriya limiti yaqinlashmoqda", Toast.LENGTH_LONG).show()
                            else if (budget > 0 && spentAll >= budget) Toast.makeText(ctx, "Diqqat: oylik byudjet oshdi!", Toast.LENGTH_LONG).show()
                        }
                        back()
                    }
                },
                Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(18.dp)
            ) { Text("Saqlash", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (newCat) {
        var nm by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { newCat = false },
            title = { Text("Yangi kategoriya") },
            text = { OutlinedTextField(nm, { nm = it }, singleLine = true, label = { Text("Nomi") }) },
            confirmButton = { TextButton(onClick = { if (nm.isNotBlank()) { vm.addCategory(nm, type) { id -> catId = id }; newCat = false } }) { Text("Qo'shish") } },
            dismissButton = { TextButton(onClick = { newCat = false }) { Text("Bekor qilish") } }
        )
    }
}
