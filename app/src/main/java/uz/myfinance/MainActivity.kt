package uz.myfinance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import android.widget.Toast
import kotlinx.coroutines.delay
import java.time.YearMonth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AppVm = viewModel()
            val mode by vm.theme.collectAsStateWithLifecycle()
            val dark = when (mode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
            DisposableEffect(dark) {
                val transparent = android.graphics.Color.TRANSPARENT
                val style = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            MyFinanceTheme(mode) { Root(vm) }
        }
    }
}

@Composable
fun Root(vm: AppVm) {
    val ctx = LocalContext.current
    LaunchedEffect(vm) { vm.errors.collect { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show() } }
    val txns by vm.txns.collectAsStateWithLifecycle()
    var minDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(700); minDone = true }
    val splash = txns == null || !minDone
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Nav(vm)
        AnimatedVisibility(splash, exit = fadeOut(tween(400))) { Splash() }
    }
}

@Composable
fun Splash() {
    val c = MaterialTheme.colorScheme
    val logo = remember { Animatable(0.6f) }
    val title = remember { Animatable(0f) }
    val subtitle = remember { Animatable(0f) }
    LaunchedEffect(Unit) { logo.animateTo(1f, spring(dampingRatio = 0.45f)) }
    LaunchedEffect(Unit) {
        title.animateTo(1f, tween(450, delayMillis = 250))
        subtitle.animateTo(1f, tween(400))
    }
    Box(Modifier.fillMaxSize().background(c.primary), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(96.dp).scale(logo.value).clip(RoundedCornerShape(30.dp)).background(Color.White.copy(alpha = 0.18f)), Alignment.Center) {
                Icon(Icons.Rounded.AccountBalanceWallet, null, tint = Color.White, modifier = Modifier.size(52.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("MyFinance", color = c.onPrimary, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.alpha(title.value))
            Text("Shaxsiy moliya hisobi", color = c.onPrimary.copy(alpha = 0.8f), modifier = Modifier.alpha(subtitle.value))
        }
    }
}

@Composable
fun Nav(vm: AppVm) {
    // Navigatsiya steki matn sifatida saqlanadi: ekran burilganda yoki jarayon qayta yaratilganda yo'qolmaydi.
    var stackStr by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val stack = if (stackStr.isEmpty()) emptyList() else stackStr.split("|")
    val go: (String) -> Unit = { stackStr = if (stackStr.isEmpty()) it else "$stackStr|$it" }
    val back: () -> Unit = { stackStr = stack.dropLast(1).joinToString("|") }
    BackHandler(stack.isNotEmpty()) { back() }
    AnimatedContent(
        targetState = stack.lastOrNull(),
        transitionSpec = { (slideInHorizontally { it / 5 } + fadeIn(tween(250))) togetherWith fadeOut(tween(150)) },
        label = "nav"
    ) { r ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            when {
                r == null -> Home(vm, tab, { tab = it }, go)
                r.startsWith("add:") -> AddScreen(vm, r.removePrefix("add:").toIntOrNull() ?: 1, null, back)
                r.startsWith("edit:") -> AddScreen(vm, 0, r.removePrefix("edit:").toLongOrNull() ?: -1L, back)
                r == "budget" -> BudgetScreen(vm, back)
                r == "rem" -> RemindersScreen(vm, back)
                r == "set" -> SettingsScreen(vm, go, back)
                r == "cats" -> CategoriesScreen(vm, back)
                r.startsWith("month:") -> {
                    val ym = runCatching { YearMonth.parse(r.removePrefix("month:")) }.getOrNull()
                    if (ym != null) MonthScreen(vm, ym, go, back)
                }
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
