package uz.myfinance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import java.time.YearMonth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AppVm = viewModel()
            val mode by vm.theme.collectAsStateWithLifecycle()
            MyFinanceTheme(mode) { Root(vm) }
        }
    }
}

@Composable
fun Root(vm: AppVm) {
    var splash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(1400); splash = false }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Nav(vm)
        AnimatedVisibility(splash, exit = fadeOut(tween(400))) { Splash() }
    }
}

@Composable
fun Splash() {
    val c = MaterialTheme.colorScheme
    val s = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { s.animateTo(1f, spring(dampingRatio = 0.45f)) }
    Box(Modifier.fillMaxSize().background(c.primary), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(96.dp).scale(s.value).clip(RoundedCornerShape(30.dp)).background(Color.White.copy(alpha = 0.18f)), Alignment.Center) {
                Icon(Icons.Rounded.AccountBalanceWallet, null, tint = Color.White, modifier = Modifier.size(52.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("MyFinance", color = c.onPrimary, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Text("Shaxsiy moliya hisobi", color = c.onPrimary.copy(alpha = 0.8f))
        }
    }
}

@Composable
fun Nav(vm: AppVm) {
    var stack by remember { mutableStateOf(listOf<String>()) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val go: (String) -> Unit = { stack = stack + it }
    val back: () -> Unit = { stack = stack.dropLast(1) }
    BackHandler(stack.isNotEmpty()) { back() }
    AnimatedContent(
        targetState = stack.lastOrNull(),
        transitionSpec = { (slideInHorizontally { it / 5 } + fadeIn(tween(250))) togetherWith fadeOut(tween(150)) },
        label = "nav"
    ) { r ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            when {
                r == null -> Home(vm, tab, { tab = it }, go)
                r.startsWith("add:") -> AddScreen(vm, r.removePrefix("add:").toInt(), null, back)
                r.startsWith("edit:") -> AddScreen(vm, 0, r.removePrefix("edit:").toLong(), back)
                r == "budget" -> BudgetScreen(vm, back)
                r == "rem" -> RemindersScreen(vm, back)
                r == "set" -> SettingsScreen(vm, back)
                r.startsWith("month:") -> MonthScreen(vm, YearMonth.parse(r.removePrefix("month:")), go, back)
            }
        }
    }
}

@Composable
fun Home(vm: AppVm, tab: Int, setTab: (Int) -> Unit, go: (String) -> Unit) {
    val items = listOf("Asosiy" to Icons.Rounded.Home, "Tarix" to Icons.Rounded.FormatListBulleted, "Statistika" to Icons.Rounded.BarChart, "Arxiv" to Icons.Rounded.Inventory2)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                items.forEachIndexed { i, (l, ic) -> NavigationBarItem(selected = tab == i, onClick = { setTab(i) }, icon = { Icon(ic, l) }, label = { Text(l) }) }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { go("add:1") }, shape = CircleShape) { Icon(Icons.Rounded.Add, "Qo'shish") }
        }
    ) { pad ->
        Box(Modifier.padding(pad)) {
            Crossfade(tab, label = "tabs") { t ->
                when (t) {
                    0 -> Dashboard(vm, go)
                    1 -> HistoryScreen(vm, go)
                    2 -> StatsScreen(vm)
                    else -> ArchiveScreen(vm, go)
                }
            }
        }
    }
}
