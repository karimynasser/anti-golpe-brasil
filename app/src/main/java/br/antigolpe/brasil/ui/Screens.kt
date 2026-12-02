package br.antigolpe.brasil.ui

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import br.antigolpe.brasil.BuildConfig
import br.antigolpe.brasil.data.EventLog
import br.antigolpe.brasil.data.Intents
import br.antigolpe.brasil.data.Notifs
import br.antigolpe.brasil.data.Prefs
import br.antigolpe.brasil.golpe.*
import br.antigolpe.brasil.security.AdminReceiver
import br.antigolpe.brasil.security.AdminShell
import br.antigolpe.brasil.security.LinkCheck
import br.antigolpe.brasil.service.GolpeService
import br.antigolpe.brasil.update.UpdateChecker
import br.antigolpe.brasil.update.Updater
import br.antigolpe.brasil.wellbeing.UsageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun Screen(content: LazyListScope.() -> Unit) =
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp), content = content)

@Composable
private fun Hint(t: String) = Text(t, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

// ============================================================ Início
@Composable
fun HomeScreen(onGo: (Tab) -> Unit, onRedoOnboarding: () -> Unit) {
    val ctx = LocalContext.current
    val auth = LocalAuth.current
    val resume = rememberResumeTick()
    val scope = rememberCoroutineScope()
    var on by remember { mutableStateOf(GolpeService.running) }
    var usage by remember { mutableStateOf(true) }
    var overlay by remember { mutableStateOf(true) }
    var notif by remember { mutableStateOf(true) }
    var listener by remember { mutableStateOf(true) }
    var admin by remember { mutableStateOf(true) }
    var risk by remember { mutableStateOf<ScreenRisk.Report?>(null) }
    var events by remember { mutableStateOf<List<EventLog.Entry>>(emptyList()) }
    LaunchedEffect(resume) {
        usage = UsageHelper.hasAccess(ctx); overlay = Settings.canDrawOverlays(ctx); notif = Notifs.canNotify(ctx)
        listener = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
        admin = AdminReceiver.isActive(ctx)
        risk = withContext(Dispatchers.IO) { ScreenRisk.check(ctx) }
        events = withContext(Dispatchers.IO) { EventLog.read(ctx, 2000).filter { it.category == EventLog.SCAM || it.category == EventLog.LOCK }.take(8) }
    }
    LaunchedEffect(Unit) { while (true) { on = GolpeService.running; delay(1000) } }
    val checks = listOf(on, usage, overlay, notif, listener, admin, risk?.risky == false)
    val score = checks.count { it }
    val primary = MaterialTheme.colorScheme.primary

    Screen {
        item {
            Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(primary.copy(alpha = 0.22f), MaterialTheme.colorScheme.background)))
                .padding(top = 20.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Anti-Golpe Brasil", style = MaterialTheme.typography.headlineMedium)
                        Text("Proteção contra golpes de banco, Pix, ligação e roubo", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Tag("v${BuildConfig.VERSION_NAME}", primary)
                }
                Spacer(Modifier.height(16.dp))
                ScoreRing(score, checks.size)
                Spacer(Modifier.height(8.dp))
                Text(if (on) "Proteção ativa" else "Proteção desligada", style = MaterialTheme.typography.titleSmall,
                    color = if (on) Green else Red)
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAction(Icons.Filled.Shield, if (on) "Proteção ligada" else "Ligar proteção", Green, on, Modifier.weight(1f)) {
                        if (!on) { GolpeService.start(ctx); on = true } else auth("Desligar a proteção") { GolpeService.stop(ctx); on = false }
                    }
                    QuickAction(Icons.Filled.QrCodeScanner, "Ler QR / Pix", primary, false, Modifier.weight(1f)) { QrScanActivity.open(ctx) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAction(Icons.Filled.Link, "Verificar link", MaterialTheme.colorScheme.tertiary, false, Modifier.weight(1f)) { onGo(Tab.SCAM) }
                    QuickAction(Icons.Filled.Luggage, "Modo viagem", Amber, GolpeSettings(ctx).travelActive, Modifier.weight(1f)) { onGo(Tab.PROTECT) }
                }
            }
        }
        item {
            Section("Situação", icon = Icons.Filled.Insights) {
                StatusLine(if (on) Green else Red, "Proteção contínua", if (on) "Vigiando" else "Desligada")
                StatusLine(if (usage) Green else Red, "Detectar app de banco aberto", if (usage) "OK" else "Falta o acesso ao uso")
                StatusLine(if (overlay) Green else Amber, "Alerta em tela cheia", if (overlay) "OK" else "Falta permissão")
                StatusLine(if (listener) Green else Amber, "Antigolpe em mensagens", if (listener) "Lendo links das notificações" else "Desligado")
                StatusLine(if (admin) Green else Amber, "Administrador (travar tela)", if (admin) "Ativo" else "Inativo")
                risk?.let { r -> StatusLine(if (!r.risky) Green else Red, "Controle do celular", if (!r.risky) "Nada lendo sua tela" else "${r.reasons().size} risco(s) — veja em Golpes") }
                if (!usage) TextButton(onClick = { Intents.open(ctx, Intents.usageAccess()) }) { Text("Permitir acesso ao uso") }
                if (!overlay) TextButton(onClick = { Intents.open(ctx, Intents.overlay(ctx.packageName)) }) { Text("Permitir alerta em tela cheia") }
                if (!listener) TextButton(onClick = { Intents.open(ctx, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Ativar antigolpe em mensagens") }
                if (!admin) TextButton(onClick = { Intents.open(ctx, AdminReceiver.activationIntent(ctx)) }) { Text("Ativar administrador") }
                if (!Intents.isBatteryExempt(ctx)) TextButton(onClick = { Intents.open(ctx, Intents.batteryExemption(ctx.packageName), Intents.batteryList()) }) { Text("Não deixar a Samsung desligar o app") }
            }
        }
        if (events.isNotEmpty()) item {
            Section("Últimos alertas", icon = Icons.Filled.History) {
                events.forEach { Text("${fmtDateTime(it.time)} — ${it.message}", style = MaterialTheme.typography.bodySmall, maxLines = 2) }
            }
        }
        item { UpdatesSection() }
        item {
            Section("Dicas que evitam 9 em cada 10 golpes", icon = Icons.Filled.Lightbulb) {
                listOf(
                    "Banco NUNCA liga pedindo senha, código, Pix \"de teste\", instalação de app ou compartilhamento de tela.",
                    "Recebeu ligação do \"banco\"? Desligue e ligue você para o número atrás do cartão.",
                    "Parente pedindo dinheiro por número novo? Ligue para o número antigo ou faça uma pergunta que só ele sabe.",
                    "Antes de pagar um Pix, confira o NOME do recebedor.",
                    "Ative a verificação em duas etapas do WhatsApp (Configurações > Conta).",
                ).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp)) }
                TextButton(onClick = onRedoOnboarding) { Text("Refazer a configuração inicial") }
            }
        }
    }
}

@Composable
private fun UpdatesSection() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var release by remember { mutableStateOf<UpdateChecker.Release?>(null) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    Section("Atualizações", icon = Icons.Filled.SystemUpdate) {
        Hint("O app procura versões novas no GitHub 1x por dia. Antes de instalar, confere se o arquivo foi assinado com a mesma chave.")
        Button(enabled = !checking, onClick = {
            checking = true
            scope.launch {
                val r = withContext(Dispatchers.IO) { runCatching { UpdateChecker.check(ctx, false) } }
                checking = false
                r.onSuccess { release = it; if (it == null) Toast.makeText(ctx, "Você já tem a versão mais recente", Toast.LENGTH_SHORT).show() }
                    .onFailure { Toast.makeText(ctx, "Não foi possível verificar: ${it.message}", Toast.LENGTH_LONG).show() }
            }
        }) { Text(if (checking) "Verificando..." else "Verificar agora") }
        release?.let { r ->
            Text("Nova versão: ${r.version}", fontWeight = FontWeight.Bold, color = Green)
            val apk = r.apkUrl
            when {
                apk == null || !Updater.isAllowedUrl(apk) -> Button(onClick = { Intents.open(ctx, Intents.url(r.pageUrl)) }) { Text("Abrir página") }
                !Updater.canInstall(ctx) -> Button(onClick = { Intents.open(ctx, Updater.installPermissionIntent(ctx)) }) { Text("Permitir instalar atualizações") }
                progress != null -> LinearProgressIndicator(progress = { progress ?: 0f }, modifier = Modifier.fillMaxWidth())
                else -> Button(onClick = {
                    progress = 0f; error = null
                    scope.launch {
                        error = withContext(Dispatchers.IO) {
                            try {
                                val f = Updater.download(ctx, apk) { p -> progress = p }
                                val v = Updater.verify(ctx, f, r.apkSha256)
                                if (v.ok) { Updater.install(ctx, f); null } else { f.delete(); v.reason }
                            } catch (e: Exception) { "Falha no download: ${e.message}" }
                        }
                        progress = null
                    }
                }) { Text("Baixar e instalar") }
            }
            error?.let { Text(it, color = Red) }
        }
    }
}

// ============================================================ Golpes
@Composable
fun ScamScreen() = Screen {
    item { BankGuardSection() }
    item { QrSection() }
    item { MessageGuardSection() }
    item { LinkCheckSection() }
}

@Composable
private fun MessageGuardSection() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val resume = rememberResumeTick()
    var guard by remember { mutableStateOf(prefs.linkGuard) }
    var listenerOn by remember { mutableStateOf(false) }
    var threats by remember { mutableIntStateOf(0) }
    var updating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(resume) {
        listenerOn = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
        threats = withContext(Dispatchers.IO) { LinkCheck.threats(ctx).size }
    }
    Section("Antigolpe em mensagens", icon = Icons.Filled.Sms, tint = if (guard && listenerOn) Green else Amber) {
        Hint("Analisa os links que chegam por SMS, WhatsApp, Telegram e e-mail e avisa na hora se forem golpe. O texto das mensagens não é guardado.")
        SwitchRow("Ativo", guard && listenerOn, if (listenerOn) "$threats domínios de golpe conhecidos" else "Precisa do acesso às notificações") { on ->
            prefs.linkGuard = on; guard = on
            if (on && !listenerOn) Intents.open(ctx, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        TextButton(enabled = !updating, onClick = {
            updating = true
            scope.launch {
                val r = withContext(Dispatchers.IO) { runCatching { LinkCheck.update(ctx) } }
                updating = false; threats = withContext(Dispatchers.IO) { LinkCheck.threats(ctx).size }
                Toast.makeText(ctx, r.getOrElse { "Falhou: ${it.message}" }, Toast.LENGTH_LONG).show()
            }
        }) { Text(if (updating) "Atualizando..." else "Atualizar listas de golpes") }
    }
}

@Composable
private fun LinkCheckSection() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var r by remember { mutableStateOf<LinkCheck.Result?>(null) }
    Section("Verificar um link", icon = Icons.Filled.Link) {
        Hint("Cole um link — ou, em qualquer app, toque em Compartilhar > Verificar link.")
        OutlinedTextField(url, { url = it; r = null }, Modifier.fillMaxWidth(), label = { Text("Link") }, singleLine = true)
        Button(enabled = url.isNotBlank(), onClick = {
            scope.launch {
                val res = withContext(Dispatchers.IO) { LinkCheck.check(ctx, url.trim()) }
                r = res
                EventLog.add(ctx, EventLog.SCAM, "Link verificado: ${res.host} → ${res.verdict}")
            }
        }) { Text("Verificar") }
        r?.let { LinkVerdict(it) }
    }
}

@Composable
fun LinkVerdict(r: LinkCheck.Result) {
    val (col, txt) = when (r.verdict) {
        LinkCheck.Verdict.DANGEROUS -> Red to "PERIGOSO: golpe conhecido"
        LinkCheck.Verdict.SUSPICIOUS -> Amber to "SUSPEITO"
        LinkCheck.Verdict.SAFE -> Green to "Site conhecido e confiável"
        LinkCheck.Verdict.UNKNOWN -> Blue to "Sem registro de golpe (cuidado mesmo assim)"
    }
    Text(txt, color = col, fontWeight = FontWeight.Bold)
    if (r.host.isNotEmpty()) Text("Domínio: ${r.host}", style = MaterialTheme.typography.bodySmall)
    r.reasons.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
}

// ============================================================ Proteção
@Composable
fun ProtectScreen() = Screen {
    item { DuressSection() }
    item { TravelSection() }
    item { AutoLockSection() }
    item { TrackerSection() }
    item { SystemWatchSection() }
    item { AdminSection() }
}

@Composable
private fun AdminSection() {
    val ctx = LocalContext.current
    val auth = LocalAuth.current
    val resume = rememberResumeTick()
    var state by remember { mutableStateOf(AdminShell.State.NOT_INSTALLED) }
    var admin by remember { mutableStateOf(false) }
    LaunchedEffect(resume) { state = AdminShell.state(ctx); admin = AdminReceiver.isActive(ctx) }
    Section("Admin: administrador e Shizuku", icon = Icons.Filled.AdminPanelSettings, tint = if (admin && state == AdminShell.State.READY) Green else Amber) {
        StatusLine(if (admin) Green else Amber, "Administrador do dispositivo", if (admin) "Ativo: trava a tela e registra tentativas erradas" else "Inativo")
        if (admin) TextButton(onClick = { auth("Desativar administrador") { AdminReceiver.deactivate(ctx); admin = false } }) { Text("Desativar", color = Red) }
        else Button(onClick = { Intents.open(ctx, AdminReceiver.activationIntent(ctx)) }) { Text("Ativar administrador") }
        Spacer(Modifier.height(8.dp))
        Hint("Com o app gratuito Shizuku (sem root), o Anti-Golpe Brasil desliga a acessibilidade de apps espiões, suspende bancos no modo viagem, " +
            "lista redes Wi-Fi salvas e liga o modo avião no pânico. Para iniciar: Opções do desenvolvedor > Depuração por Wi-Fi > no Shizuku, \"Parear\" e \"Iniciar\". Repita após reiniciar o celular.")
        StatusLine(when (state) { AdminShell.State.READY -> Green; AdminShell.State.NOT_INSTALLED -> Red; else -> Amber }, "Shizuku",
            when (state) { AdminShell.State.READY -> "Pronto"; AdminShell.State.NOT_INSTALLED -> "Não instalado"; AdminShell.State.NOT_RUNNING -> "Instalado, mas parado"; AdminShell.State.NO_PERMISSION -> "Falta autorizar" })
        when (state) {
            AdminShell.State.NOT_INSTALLED -> Button(onClick = {
                Intents.open(ctx, Intents.url("market://details?id=${AdminShell.SHIZUKU_PKG}"), Intents.url("https://play.google.com/store/apps/details?id=${AdminShell.SHIZUKU_PKG}"))
            }) { Text("Instalar Shizuku") }
            AdminShell.State.NOT_RUNNING -> Button(onClick = { Intents.open(ctx, ctx.packageManager.getLaunchIntentForPackage(AdminShell.SHIZUKU_PKG)) }) { Text("Abrir Shizuku") }
            AdminShell.State.NO_PERMISSION -> Button(onClick = { AdminShell.requestPermission() }) { Text("Autorizar") }
            AdminShell.State.READY -> Hint("Desligue a depuração por Wi-Fi quando terminar.")
        }
    }
}

// ============================================================ Ferramentas
@Composable
fun ToolsScreen() = Screen {
    item { PasswordSection() }
    item { HygieneSection() }
    item { CellSection() }
    item { WifiCleanupSection() }
    item { MonthlyReportSection() }
    item { LogIntegritySection() }
    item { EventsSection() }
}

@Composable
private fun EventsSection() {
    val ctx = LocalContext.current
    val resume = rememberResumeTick()
    var events by remember { mutableStateOf<List<EventLog.Entry>>(emptyList()) }
    var all by remember { mutableStateOf(false) }
    LaunchedEffect(resume) { events = withContext(Dispatchers.IO) { EventLog.read(ctx, 1500) } }
    Section("Registro de eventos", icon = Icons.Filled.ListAlt) {
        if (events.isEmpty()) Hint("Nada registrado ainda.")
        events.take(if (all) 200 else 15).forEach {
            Text("${fmtDateTime(it.time)} [${it.category}] ${it.message}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
        }
        if (events.size > 15) TextButton(onClick = { all = !all }) { Text(if (all) "Mostrar menos" else "Mostrar mais") }
    }
}
