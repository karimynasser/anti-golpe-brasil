package br.antigolpe.brasil.ui

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import br.antigolpe.brasil.data.Intents
import br.antigolpe.brasil.data.Notifs
import br.antigolpe.brasil.security.AdminReceiver
import br.antigolpe.brasil.service.GolpeService
import br.antigolpe.brasil.update.Updater
import br.antigolpe.brasil.wellbeing.UsageHelper

/** Configuração inicial em ~2 minutos. */
@Composable
fun Onboarding(onFinish: () -> Unit) {
    val ctx = LocalContext.current
    val resume = rememberResumeTick()
    var step by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    data class Step(val title: String, val text: String, val done: () -> Boolean, val action: String?, val run: () -> Unit, val optional: Boolean = false)

    val steps = remember {
        listOf(
            Step("Bem-vindo ao Anti-Golpe Brasil",
                "Protege contra os golpes que mais fazem vítimas no Brasil: falsa central do banco, app que lê sua tela, Pix e QR code falsos, links de golpe, celular roubado e rastreadores escondidos. " +
                    "Tudo é analisado no seu celular — nada é enviado para servidores.", { true }, null, {}),
            Step("Notificações", "Para avisar na hora quando algo suspeito acontecer.",
                { Notifs.canNotify(ctx) }, "Permitir", { notif.launch(Manifest.permission.POST_NOTIFICATIONS) }),
            Step("Saber qual app está aberto", "Necessário para perceber quando você abre um app de banco durante uma ligação. Procure \"Anti-Golpe Brasil\" e ative.",
                { UsageHelper.hasAccess(ctx) }, "Abrir configuração", { Intents.open(ctx, Intents.usageAccess()) }),
            Step("Alerta em tela cheia", "Permite mostrar o aviso de golpe por cima do app do banco, na hora em que importa.",
                { Settings.canDrawOverlays(ctx) }, "Permitir", { Intents.open(ctx, Intents.overlay(ctx.packageName)) }),
            Step("Não deixar a Samsung desligar o app", "O One UI coloca apps para dormir. Permita rodar sem restrição de bateria.",
                { Intents.isBatteryExempt(ctx) }, "Permitir", { Intents.open(ctx, Intents.batteryExemption(ctx.packageName), Intents.batteryList()) }),
            Step("Antigolpe em mensagens (recomendado)", "Analisa os links que chegam por SMS, WhatsApp e e-mail. Ative \"Anti-Golpe Brasil\" na tela que abrir.",
                { NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName) }, "Ativar",
                { Intents.open(ctx, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, optional = true),
            Step("Administrador do dispositivo (recomendado)", "Permite travar a tela no pânico, na senha de coação e se o chip for removido, e registra tentativas erradas de desbloqueio.",
                { AdminReceiver.isActive(ctx) }, "Ativar", { Intents.open(ctx, AdminReceiver.activationIntent(ctx)) }, optional = true),
            Step("Atualizações (recomendado)", "Permita que o app instale as próprias atualizações. Ele confere a assinatura antes de instalar.",
                { Updater.canInstall(ctx) }, "Permitir", { Intents.open(ctx, Updater.installPermissionIntent(ctx)) }, optional = true),
            Step("Ligar a proteção", "Vigia ligações, apps de banco, novos apps e mudanças que dão controle do seu celular a terceiros.",
                { GolpeService.running }, "Ligar agora", { GolpeService.start(ctx) }),
        )
    }
    val s = steps[step]
    val done = remember(step, tick, resume) { s.done() }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(24.dp)) {
            LinearProgressIndicator(progress = { (step + 1f) / steps.size }, modifier = Modifier.fillMaxWidth())
            Text("Passo ${step + 1} de ${steps.size}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center) {
                Text(s.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text(s.text, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(20.dp))
                if (s.action != null) {
                    if (done) Text("✓ Concluído", color = Green, fontWeight = FontWeight.Bold)
                    else Button(onClick = { s.run(); tick++ }) { Text(s.action) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (step > 0) TextButton(onClick = { step-- }) { Text("Voltar") }
                Spacer(Modifier.weight(1f))
                if (step < steps.lastIndex) {
                    if (!done && s.action != null) TextButton(onClick = { step++ }) { Text("Pular") }
                    Button(onClick = { step++ }, enabled = done || s.action == null || s.optional) { Text("Próximo") }
                } else Button(onClick = onFinish) { Text("Concluir") }
            }
        }
    }
}
