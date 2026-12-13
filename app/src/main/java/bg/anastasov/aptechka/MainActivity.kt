package bg.anastasov.aptechka

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import bg.anastasov.aptechka.data.*
import bg.anastasov.aptechka.screens.*
import bg.anastasov.aptechka.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.YearMonth

class MainActivity : ComponentActivity() {
    private lateinit var app: AppState

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Notify.channels(this)
        app = AppState(this)
        handle(intent)
        setContent { CompositionLocalProvider(LocalApp provides app) { Root() } }
        Notify.schedule(this)
        app.checkUpdate(false)
    }

    override fun onResume() {
        super.onResume()
        app.reload()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent?) {
        i ?: return
        when (i.getStringExtra("tab")) {
            "today" -> { app.tab = Tab.TODAY; app.stack = emptyList() }
            "cabinet" -> { app.tab = Tab.CABINET; app.stack = emptyList() }
        }
        // за автоматичните снимки на екраните при билда
        if (i.hasExtra("shot")) {
            if (i.getBooleanExtra("shot_demo", false)) app.loadDemo()
            if (i.getBooleanExtra("shot_wipe", false)) app.wipe()
            app.settings { it.copy(theme = i.getIntExtra("shot_theme", 1), askedNotif = true) }
            app.stack = emptyList(); app.addSheet = false
            app.tab = when (i.getStringExtra("shot")) {
                "today" -> Tab.TODAY
                "family", "card" -> Tab.FAMILY
                "more" -> Tab.MORE
                else -> Tab.CABINET
            }
            val db = app.db
            when (i.getStringExtra("shot")) {
                "detail" -> db.meds.firstOrNull { it.name.startsWith("Нурофен") }?.let { app.open(Screen.Detail(it.id)) }
                "plan" -> db.meds.firstOrNull { it.plan != null }?.let { app.open(Screen.PlanEdit(it.id)) }
                "card" -> db.members.lastOrNull()?.let { app.open(Screen.Card(it.id)) }
                "edit" -> {
                    val ym = YearMonth.now().plusMonths(15)
                    app.open(Screen.Edit(Med(System.currentTimeMillis(), "Аналгин 500 мг", Form.TAB, 20, ym.year, ym.monthValue, cat = "Болка и температура"), true))
                }
                "add" -> app.addSheet = true
            }
        }
    }

    @Composable
    private fun Root() {
        val a = LocalApp.current
        val ctx = LocalContext.current
        val sysDark = isSystemInDarkTheme()
        val dark = when (a.db.settings.theme) { 1 -> false; 2 -> true; else -> sysDark }
        Th.c = if (dark) DarkPal else LightPal
        LaunchedEffect(dark) {
            val st = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            enableEdgeToEdge(st, st)
        }
        LaunchedEffect(Unit) { while (true) { delay(30_000); a.tick() } }

        val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
        LaunchedEffect(Unit) {
            if (!a.db.settings.askedNotif) {
                a.settings { it.copy(askedNotif = true) }
                if (Build.VERSION.SDK_INT >= 33) notif.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val scope = rememberCoroutineScope()
        val shotFile = remember { File(File(ctx.cacheDir, "photo").apply { mkdirs() }, "box.jpg") }
        val shotUri = remember { FileProvider.getUriForFile(ctx, "bg.anastasov.aptechka.files", shotFile) }
        val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
            if (!ok) return@rememberLauncherForActivityResult
            val id = System.currentTimeMillis()
            a.busy = "Чета кутията…"
            scope.launch {
                val f = Scan.photo(ctx, shotUri, id)
                a.busy = ""
                a.open(Screen.Edit(draft(a, id, f), true))
            }
        }
        fun scanBarcode() {
            scope.launch {
                val raw = Scan.barcode(ctx) ?: return@launch
                val f = Scan.gs1(raw)
                a.open(Screen.Edit(draft(a, System.currentTimeMillis(), f), true))
            }
        }

        Box(Modifier.fillMaxSize().background(C.bg)) {
            AnimatedContent(
                targetState = a.tab,
                transitionSpec = {
                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (fadeIn(tween(260)) + slideInHorizontally(tween(300)) { it / 12 * dir }) togetherWith
                        (fadeOut(tween(160)) + slideOutHorizontally(tween(300)) { -it / 12 * dir })
                },
                label = "tabs"
            ) { t ->
                when (t) {
                    Tab.CABINET -> CabinetScreen()
                    Tab.TODAY -> TodayScreen()
                    Tab.FAMILY -> FamilyScreen()
                    Tab.MORE -> MoreScreen()
                }
            }

            val u = a.update
            AnimatedVisibility(u != null && a.tab != Tab.MORE && a.stack.isEmpty(), Modifier.align(Alignment.TopCenter), enter = slideInVertically { -it } + fadeIn(), exit = fadeOut()) {
                Row(
                    Modifier.statusBarsPadding().padding(12.dp).fillMaxWidth().shadow(10.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp))
                        .background(C.primary).press { a.tab = Tab.MORE }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Ico(Ic.DOWNLOAD, C.onPrimary, 20.dp)
                    Spacer(Modifier.width(10.dp))
                    T("Нова версия ${u?.version ?: ""} – натисни за обновяване", 14.sp, C.onPrimary, 700)
                }
            }

            if (a.tab == Tab.CABINET && a.db.meds.isNotEmpty()) {
                Row(
                    Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 18.dp, bottom = 96.dp)
                        .press { a.addSheet = true }
                        .shadow(14.dp, CircleShape, ambientColor = C.shadow, spotColor = C.shadow)
                        .height(56.dp).clip(CircleShape).background(C.accent).padding(start = 18.dp, end = 22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Ico(Ic.CAMERA, C.onAccent, 22.dp, 2.2f)
                    Spacer(Modifier.width(8.dp))
                    T("Добави", 15.sp, C.onAccent, 700)
                }
            }

            TabBar(Modifier.align(Alignment.BottomCenter))

            // екрани над разделите
            val top = a.top
            AnimatedContent(
                targetState = top,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInHorizontally(tween(300)) { it / 6 }) togetherWith (fadeOut(tween(180)))
                },
                label = "stack",
                contentKey = { it?.javaClass?.name + (it?.hashCode() ?: 0) }
            ) { s ->
                when (s) {
                    is Screen.Detail -> DetailScreen(s.id)
                    is Screen.Edit -> EditScreen(s.med, s.isNew)
                    is Screen.Card -> MemberCardScreen(s.id)
                    is Screen.MemberEdit -> MemberEditScreen(s.member, s.isNew)
                    is Screen.PlanEdit -> PlanScreen(s.id)
                    null -> Box(Modifier.size(0.dp))
                }
            }

            Sheet(a.addSheet, { a.addSheet = false }) {
                T("Добави лекарство", 20.sp, C.ink, 800)
                Spacer(Modifier.height(14.dp))
                AddOption(Ic.CAMERA, "Снимай кутията", "Чета името и срока от снимката") {
                    a.addSheet = false
                    runCatching { camera.launch(shotUri) }.onFailure { a.say("Няма приложение за камера") }
                }
                Spacer(Modifier.height(10.dp))
                AddOption(Ic.SCAN, "Сканирай баркода", "Квадратният код на лекарствата по рецепта дава точния срок") {
                    a.addSheet = false; scanBarcode()
                }
                Spacer(Modifier.height(10.dp))
                AddOption(Ic.TYPE, "Напиши ръчно", "Име, срок и колко има") {
                    a.addSheet = false
                    a.open(Screen.Edit(Med(System.currentTimeMillis(), ""), true))
                }
            }

            if (a.busy.isNotEmpty()) {
                Box(Modifier.fillMaxSize().background(Color(0x88000000)), contentAlignment = Alignment.Center) {
                    Column(Modifier.clip(RoundedCornerShape(22.dp)).background(C.surface).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Spinner()
                        Spacer(Modifier.height(14.dp))
                        T(a.busy, 16.sp, C.ink, 700)
                    }
                }
            }

            Toast(Modifier.align(Alignment.BottomCenter))

            BackHandler(a.addSheet) { a.addSheet = false }
            BackHandler(!a.addSheet && a.stack.isNotEmpty()) { a.back() }
            BackHandler(!a.addSheet && a.stack.isEmpty() && a.tab != Tab.CABINET) { a.tab = Tab.CABINET }
        }
    }

    private fun draft(a: AppState, id: Long, f: Found): Med {
        val known = if (f.gtin.isNotEmpty()) a.db.settings.known[f.gtin] else null
        val prev = if (f.gtin.isNotEmpty()) a.db.meds.firstOrNull { it.gtin == f.gtin } else null
        return Med(
            id, known ?: f.name, prev?.form ?: Form.TAB, -1, f.expY, f.expM,
            cat = prev?.cat ?: "", gtin = f.gtin, photo = f.photo, owner = prev?.owner ?: 0
        )
    }
}

@Composable
private fun AddOption(icon: String, title: String, sub: String, onClick: () -> Unit) {
    Row(
        Modifier.press(onClick = onClick).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.soft).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Tile(C.onPrimarySoft, C.primarySoft, 48.dp, icon = icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            T(title, 16.sp, C.ink, 800)
            T(sub, 13.sp, C.mute, 500)
        }
        Ico(Ic.CHEV, C.mute, 18.dp)
    }
}

@Composable
private fun TabBar(modifier: Modifier) {
    val a = LocalApp.current
    if (a.stack.isNotEmpty()) return
    Row(
        modifier.fillMaxWidth().shadow(16.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), ambientColor = C.shadow, spotColor = C.shadow)
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(C.bar).navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        val icons = mapOf(Tab.CABINET to Ic.BOX, Tab.TODAY to Ic.CLOCK, Tab.FAMILY to Ic.USERS, Tab.MORE to Ic.MORE)
        Tab.entries.forEach { t ->
            val on = a.tab == t
            val c by androidx.compose.animation.animateColorAsState(if (on) C.primaryText else C.mute, label = "tab")
            val bg by androidx.compose.animation.animateColorAsState(if (on) C.primarySoft else Color.Transparent, label = "tabbg")
            Column(
                Modifier.weight(1f).press { a.tab = t }.padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(56.dp, 32.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) { Ico(icons.getValue(t), c, 22.dp) }
                Spacer(Modifier.height(3.dp))
                T(t.title, 12.sp, c, 700, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Toast(modifier: Modifier) {
    val a = LocalApp.current
    var shown by remember { mutableStateOf("") }
    LaunchedEffect(a.toast) {
        if (a.toast.isNotEmpty()) { shown = a.toast; delay(2600); a.toast = "" }
    }
    AnimatedVisibility(a.toast.isNotEmpty(), modifier, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
        Box(Modifier.navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 100.dp)) {
            Row(Modifier.clip(RoundedCornerShape(18.dp)).background(C.ink).padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Ico(Ic.CHECK, C.bg, 18.dp, 2.6f)
                Spacer(Modifier.width(10.dp))
                T(shown, 14.sp, C.bg, 700)
            }
        }
    }
}

@Composable
fun Spinner() {
    val inf = rememberInfiniteTransition(label = "sp")
    val r by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(800, easing = LinearEasing)), label = "spr")
    val col = C.primary; val track = C.soft
    androidx.compose.foundation.Canvas(Modifier.size(40.dp)) {
        val st = androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawArc(track, 0f, 360f, false, style = st)
        drawArc(col, r, 90f, false, style = st)
    }
}

@Suppress("unused")
private fun keepUri(u: Uri) = u
