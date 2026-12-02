package br.antigolpe.brasil

import android.app.Application
import br.antigolpe.brasil.data.Notifs
import br.antigolpe.brasil.golpe.GolpeHooks

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifs.createChannels(this)
        GolpeHooks.appName = "Anti-Golpe Brasil"
    }
}
