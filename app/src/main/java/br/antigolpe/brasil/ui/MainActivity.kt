package br.antigolpe.brasil.ui

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import br.antigolpe.brasil.data.Prefs
import br.antigolpe.brasil.golpe.Duress
import br.antigolpe.brasil.golpe.PinLockScreen
import br.antigolpe.brasil.security.Integrity

class MainActivity : FragmentActivity() {
    private var locked by mutableStateOf(false)
    private var lastStop = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        window.decorView.filterTouchesWhenObscured = true
        val prefs = Prefs(this)
        locked = Duress.hasPin(this)
        setContent {
            AppTheme {
                CompositionLocalProvider(LocalAuth provides { reason, ok -> authenticate(reason, ok) }) {
                    var onboarded by remember { mutableStateOf(prefs.onboarded) }
                    when {
                        locked -> PinLockScreen("Anti-Golpe Brasil", onUnlock = { locked = false },
                            onBiometric = { authenticate("Desbloquear o Anti-Golpe Brasil") { locked = false } })
                        !onboarded -> Onboarding(onFinish = { prefs.onboarded = true; onboarded = true })
                        else -> Root(onRedoOnboarding = { prefs.onboarded = false; onboarded = false })
                    }
                }
            }
        }
    }

    override fun onStop() { super.onStop(); lastStop = System.currentTimeMillis() }

    override fun onStart() {
        super.onStart()
        if (Duress.hasPin(this) && lastStop > 0 && System.currentTimeMillis() - lastStop > 60_000) locked = true
    }

    /** Pede digital/rosto/PIN do aparelho antes de ações sensíveis (quando há PIN do app definido). */
    fun authenticate(reason: String, ok: () -> Unit) {
        if (!Duress.hasPin(this)) { ok(); return }
        val auth = BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        if (BiometricManager.from(this).canAuthenticate(auth) != BiometricManager.BIOMETRIC_SUCCESS) { ok(); return }
        BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = ok()
        }).authenticate(BiometricPrompt.PromptInfo.Builder().setTitle("Anti-Golpe Brasil").setSubtitle(reason).setAllowedAuthenticators(auth).build())
    }
}

enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Início", Icons.Filled.Shield),
    SCAM("Golpes", Icons.Filled.GppMaybe),
    PROTECT("Proteção", Icons.Filled.Lock),
    TOOLS("Ferramentas", Icons.Filled.Build),
}

@Composable
fun Root(onRedoOnboarding: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    val ctx = LocalContext.current
    val tampered = remember { Integrity.isTampered(ctx) == true }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 0.dp) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(selected = tab == t, onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary))
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            if (tampered) Text("⚠ Este APK foi modificado (assinatura diferente). Reinstale a versão original.",
                color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().background(Red).padding(12.dp))
            Box(Modifier.weight(1f)) {
                when (tab) {
                    Tab.HOME -> HomeScreen(onGo = { tab = it }, onRedoOnboarding = onRedoOnboarding)
                    Tab.SCAM -> ScamScreen()
                    Tab.PROTECT -> ProtectScreen()
                    Tab.TOOLS -> ToolsScreen()
                }
            }
        }
    }
}
