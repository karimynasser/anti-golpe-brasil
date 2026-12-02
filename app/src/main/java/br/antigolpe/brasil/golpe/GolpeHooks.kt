package br.antigolpe.brasil.golpe

import android.content.Context
import br.antigolpe.brasil.security.AdminReceiver
import br.antigolpe.brasil.security.AdminShell

/**
 * Ponto de integração com o app hospedeiro. O Anti-Golpe Brasil troca [cutInternet] pela versão
 * que corta a internet pela VPN local; sem isso, usa o modo avião via Shizuku (se ativo).
 */
object GolpeHooks {
    /** Corta a internet sem chamar atenção. Retorna true se conseguiu. */
    @Volatile
    var cutInternet: (Context) -> Boolean = { c ->
        AdminShell.ready(c) && AdminShell.exec("cmd connectivity airplane-mode enable").ok
    }

    /**
     * Pânico silencioso (senha de coação): corta a internet na hora — o golpista não consegue
     * fazer Pix, que falha como "sem conexão" — e trava a tela depois de 20 s.
     */
    fun silentPanic(c: Context) {
        try { cutInternet(c) } catch (_: Exception) {}
        Thread.sleep(20_000)
        AdminReceiver.lockNow(c)
    }

    /** Nome do app mostrado nas notificações. */
    @Volatile var appName: String = "Anti-Golpe Brasil"
}
