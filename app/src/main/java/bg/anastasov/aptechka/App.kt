package bg.anastasov.aptechka

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import bg.anastasov.aptechka.data.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

enum class Tab(val title: String) { CABINET("Аптечка"), TODAY("Днес"), FAMILY("Семейство"), MORE("Още") }

/** Екраните, които се отварят над разделите. */
sealed class Screen {
    data class Detail(val id: Long) : Screen()
    data class Edit(val med: Med, val isNew: Boolean) : Screen()
    data class Card(val id: Long) : Screen()
    data class MemberEdit(val member: Member, val isNew: Boolean) : Screen()
    data class PlanEdit(val id: Long) : Screen()
}

class AppState(private val ctx: Context) {
    var db by mutableStateOf(Store.load(ctx))
        private set
    var tab by mutableStateOf(Tab.CABINET)
    var stack by mutableStateOf(listOf<Screen>())
    var addSheet by mutableStateOf(false)
    var busy by mutableStateOf("")
    var toast by mutableStateOf("")
    var today by mutableStateOf(LocalDate.now())
    var now by mutableStateOf(LocalDateTime.now())
    var update by mutableStateOf<UpdateInfo?>(null)
    var updateChecked by mutableStateOf(false)
    var updateProgress by mutableStateOf(-1f)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val top get() = stack.lastOrNull()
    fun open(s: Screen) { stack = stack + s }
    fun back() { stack = stack.dropLast(1) }
    fun replaceTop(s: Screen) { stack = stack.dropLast(1) + s }

    fun reload() { db = Store.load(ctx); tick() }
    fun tick() { today = LocalDate.now(); now = LocalDateTime.now() }

    fun change(f: (Db) -> Db) {
        db = Store.update(ctx, f)
        Notify.schedule(ctx)
    }

    fun med(id: Long) = db.meds.firstOrNull { it.id == id }
    fun member(id: Long) = db.members.firstOrNull { it.id == id }

    fun saveMed(m: Med) {
        change { d ->
            val known = if (m.gtin.isNotEmpty() && m.name.isNotBlank()) d.settings.known + (m.gtin to m.name) else d.settings.known
            val list = if (d.meds.any { it.id == m.id }) d.meds.map { if (it.id == m.id) m else it } else d.meds + m
            // нов срок → пак може да напомни
            d.copy(meds = list, settings = d.settings.copy(known = known, notified = d.settings.notified - m.id))
        }
    }

    fun deleteMed(id: Long) {
        med(id)?.photo?.takeIf { it.isNotEmpty() }?.let { runCatching { java.io.File(it).delete() } }
        change { d -> d.copy(meds = d.meds.filter { it.id != id }, takes = d.takes.filter { it.med != id }) }
    }

    fun saveMember(m: Member) = change { d ->
        d.copy(members = if (d.members.any { it.id == m.id }) d.members.map { if (it.id == m.id) m else it } else d.members + m)
    }

    fun deleteMember(id: Long) = change { d ->
        d.copy(members = d.members.filter { it.id != id }, meds = d.meds.map { if (it.owner == id) it.copy(owner = 0) else it })
    }

    fun take(med: Long, slot: Long, skipped: Boolean = false) {
        change { Logic.take(it, med, slot, skipped) }
        Notify.cancel(ctx, slot)
    }

    fun undoTake(med: Long, slot: Long) = change { d ->
        val t = Slots.taken(d, med, slot) ?: return@change d
        d.copy(
            takes = d.takes - t,
            meds = if (t.skipped) d.meds else d.meds.map { if (it.id == med && it.qty >= 0) it.copy(qty = it.qty + (it.plan?.amount ?: 1)) else it }
        )
    }

    fun settings(f: (Settings) -> Settings) = change { it.copy(settings = f(it.settings)) }

    fun say(text: String) { toast = text }

    fun checkUpdate(manual: Boolean) {
        scope.launch {
            update = Updater.check(ctx)
            updateChecked = true
            if (manual && update == null) say("Имаш последната версия")
        }
    }

    fun installUpdate() {
        val u = update ?: return
        if (!Updater.canInstall(ctx)) {
            Updater.openInstallPermission(ctx)
            say("Разреши инсталирането и натисни пак")
            return
        }
        scope.launch {
            updateProgress = 0f
            val f = Updater.download(ctx, u) { updateProgress = it }
            updateProgress = -1f
            if (f != null) Updater.install(ctx, f) else say("Свалянето не стана. Опитай пак.")
        }
    }

    fun loadDemo() {
        change { Demo.db(it.settings) }
    }

    fun wipe() {
        Store.photoDir(ctx).listFiles()?.forEach { it.delete() }
        change { Db(settings = it.settings.copy(notified = emptyMap())) }
    }
}

val LocalApp = staticCompositionLocalOf<AppState> { error("no app") }

fun cleanNotes(s: String) = s.lines().filterNot { it.startsWith("Co-Authored-By") || it.startsWith("Claude-Session") }.joinToString("\n").trim()
