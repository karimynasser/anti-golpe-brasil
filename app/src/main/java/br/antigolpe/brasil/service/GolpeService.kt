package br.antigolpe.brasil.service

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import br.antigolpe.brasil.data.EventLog
import br.antigolpe.brasil.data.Notifs
import br.antigolpe.brasil.data.Prefs
import br.antigolpe.brasil.golpe.GolpeMonitor
import br.antigolpe.brasil.golpe.MonthlyReport
import br.antigolpe.brasil.security.DeviceWatch
import br.antigolpe.brasil.security.LinkCheck
import br.antigolpe.brasil.update.UpdateChecker
import java.util.concurrent.TimeUnit

/** Proteção contínua contra golpes: roda em primeiro plano com uma notificação discreta. */
class GolpeService : Service() {
    companion object {
        @Volatile var running = false
            private set

        fun start(c: Context) {
            Prefs(c).monitorEnabled = true
            ContextCompat.startForegroundService(c, Intent(c, GolpeService::class.java))
            DailyWorker.schedule(c)
            UpdateChecker.schedule(c)
        }

        fun stop(c: Context) {
            Prefs(c).monitorEnabled = false
            c.stopService(Intent(c, GolpeService::class.java))
        }
    }

    private lateinit var thread: HandlerThread
    private lateinit var h: Handler
    private lateinit var monitor: GolpeMonitor

    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
            val pkg = i.data?.schemeSpecificPart ?: return
            EventLog.add(c, EventLog.AV, "App instalado: $pkg", pkg)
            monitor.onPackageAdded(pkg)
        }
    }

    private val simTick = object : Runnable {
        override fun run() {
            try { DeviceWatch.checkChanges(this@GolpeService) } catch (_: Exception) {}
            h.postDelayed(this, 60_000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ServiceCompat.startForeground(this, Notifs.ID_GUARD,
            Notifs.ongoing(this, "Anti-Golpe Brasil ativo", "Vigiando ligações, apps de banco, QR codes e o controle do celular"),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        thread = HandlerThread("antigolpe").also { it.start() }
        h = Handler(thread.looper)
        running = true
        monitor = GolpeMonitor(this, h).also { it.start() }
        ContextCompat.registerReceiver(this, pkgReceiver,
            IntentFilter(Intent.ACTION_PACKAGE_ADDED).apply { addDataScheme("package") }, null, h, ContextCompat.RECEIVER_EXPORTED)
        h.post(simTick)
        EventLog.add(this, EventLog.AV, "Proteção antigolpe iniciada")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        running = false
        monitor.stop()
        try { unregisterReceiver(pkgReceiver) } catch (_: Exception) {}
        h.removeCallbacksAndMessages(null)
        thread.quitSafely()
        EventLog.add(this, EventLog.AV, "Proteção antigolpe parada")
        super.onDestroy()
    }
}

/** 1x por dia: relatório mensal, alerta de Android desatualizado e listas de golpes (semanal). */
class DailyWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        try { MonthlyReport.maybeRun(c) } catch (_: Exception) {}
        val prefs = Prefs(c)
        if (System.currentTimeMillis() - prefs.listsUpdated > 7 * 86_400_000L) {
            try { LinkCheck.update(c); prefs.listsUpdated = System.currentTimeMillis() } catch (_: Exception) {}
        }
        return Result.success()
    }

    companion object {
        fun schedule(c: Context) {
            WorkManager.getInstance(c).enqueueUniquePeriodicWork("diario", ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<DailyWorker>(1, TimeUnit.DAYS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build())
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (Prefs(c).monitorEnabled) try { GolpeService.start(c) } catch (_: Exception) {}
    }
}
