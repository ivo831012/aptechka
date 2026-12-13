package bg.anastasov.aptechka.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.anastasov.aptechka.LocalApp
import bg.anastasov.aptechka.cleanNotes
import bg.anastasov.aptechka.data.Updater
import bg.anastasov.aptechka.ui.*

@Composable
fun MoreScreen() {
    val a = LocalApp.current
    val ctx = LocalContext.current
    val s = a.db.settings
    var wipe by remember { mutableStateOf(false) }
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "" }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 130.dp)) {
            Header {
                T("Аптечка $version", 13.sp, C.mute, 600)
                T("Настройки", 22.sp, C.onHeader, 800)
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(Modifier.fillMaxWidth()) {
                    T("Тема", 15.sp, C.ink, 700)
                    Spacer(Modifier.height(10.dp))
                    Segmented(listOf("Като телефона", "Светла", "Тъмна"), s.theme, Modifier.fillMaxWidth()) { i -> a.settings { it.copy(theme = i) } }
                }
                Card(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            T("Известие за срокове", 15.sp, C.ink, 700)
                            T("Месец преди да изтече и когато изтече", 13.sp, C.mute, 500)
                        }
                        Toggle(s.expiryAlerts) { v -> a.settings { it.copy(expiryAlerts = v) } }
                    }
                    if (s.expiryAlerts) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            T("В колко часа", 14.sp, C.mute, 600, Modifier.weight(1f))
                            Stepper("${s.alertHour}:00", { a.settings { it.copy(alertHour = (it.alertHour + 23) % 24) } }, { a.settings { it.copy(alertHour = (it.alertHour + 1) % 24) } }, wide = 64.dp)
                        }
                    }
                }
                UpdateCard()
                Card(Modifier.fillMaxWidth()) {
                    T("Данни", 15.sp, C.ink, 700)
                    T("Всичко се пази само на този телефон. Без регистрация, реклами и проследяване.", 13.sp, C.mute, 500)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Btn("Примерни данни", Modifier.weight(1f), Kind.SOFT, height = 46.dp) { a.loadDemo(); a.say("Заредих примерни данни") }
                        Btn("Изтрий всичко", Modifier.weight(1f), Kind.DANGER, height = 46.dp) { wipe = true }
                    }
                }
                Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(C.primary), contentAlignment = Alignment.Center) { Ico(Ic.BOX, C.onPrimary, 28.dp) }
                    Spacer(Modifier.height(10.dp))
                    T("Аптечка · версия $version", 14.sp, C.ink, 700)
                    T("Разработено от Ивайло Анастасов", 13.sp, C.mute, 600)
                }
            }
        }
        Sheet(wipe, { wipe = false }) {
            T("Да изтрия ли всичко?", 20.sp, C.ink, 800)
            Spacer(Modifier.height(6.dp))
            T("Лекарства, хора, напомняния и снимки. Не може да се върне.", 15.sp, C.mute, 500)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Btn("Остави", Modifier.weight(1f), Kind.SOFT) { wipe = false }
                Btn("Изтрий", Modifier.weight(1f)) { wipe = false; a.wipe(); a.say("Аптечката е празна") }
            }
        }
    }
}

@Composable
fun UpdateCard() {
    val a = LocalApp.current
    val u = a.update
    Card(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Tile(C.onPrimarySoft, C.primarySoft, icon = Ic.DOWNLOAD)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                T("Обновяване", 15.sp, C.ink, 700)
                T(if (u != null) "Нова версия ${u.version}" else if (a.updateChecked) "Имаш последната версия" else "Проверявам…", 13.sp, if (u != null) C.primaryText else C.mute, 600)
            }
        }
        if (u != null) {
            if (u.notes.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                T(cleanNotes(u.notes), 13.sp, C.mute, 500)
            }
            Spacer(Modifier.height(12.dp))
            if (a.updateProgress >= 0f) {
                Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(C.soft)) {
                    Box(Modifier.fillMaxWidth(a.updateProgress).fillMaxHeight().clip(CircleShape).background(C.primary))
                }
                Spacer(Modifier.height(6.dp))
                T("Свалям… ${(a.updateProgress * 100).toInt()}%", 12.sp, C.mute, 600)
            } else Btn("Свали и инсталирай", Modifier.fillMaxWidth(), Kind.PRIMARY, Ic.DOWNLOAD) { a.installUpdate() }
        } else {
            Spacer(Modifier.height(12.dp))
            Btn("Провери за нова версия", Modifier.fillMaxWidth(), Kind.SOFT) { a.checkUpdate(true) }
        }
    }
}

@Suppress("unused")
private fun keepUpdater() = Updater
