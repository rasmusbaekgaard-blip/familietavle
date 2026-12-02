package dk.familietavlen

import android.app.Application
import android.content.Context
import android.util.Log
import dk.familietavlen.data.FamilieDatabase
import dk.familietavlen.data.SeedData
import dk.familietavlen.google.Arbejdere
import dk.familietavlen.google.Backup
import dk.familietavlen.google.GoogleKonto
import dk.familietavlen.google.Synkronisering
import dk.familietavlen.data.SettingsRepository
import dk.familietavlen.data.familieDataStore
import dk.familietavlen.sikkerhed.PinManager
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** Simpel manuel afhængighedsinjektion – én instans af hver for hele appen. */
class AppContainer(context: Context, scope: CoroutineScope) {
    val db: FamilieDatabase = FamilieDatabase.create(context)
    val settings = SettingsRepository(context.familieDataStore)
    val pin = PinManager(context.familieDataStore)
    val aktivitet = dk.familietavlen.sikkerhed.Aktivitet(pin)
    val google = GoogleKonto(context, settings)
    val sync = Synkronisering(db, settings, google, scope)
    val backup = Backup(context, db, settings, google)
}

class FamilieApp : Application() {

    lateinit var container: AppContainer
        private set

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, appScope)
        installerCrashLog()
        // Sørg for opskrifter og faste varer (også for dem der har installeret en tidligere version).
        appScope.launch { runCatching { SeedData.sikrStandardData(container.db) } }
        runCatching { Arbejdere.planlaeg(this) }
    }

    /**
     * Gemmer den seneste fejl i en fil, så den kan ses under Indstillinger.
     * Selve genstarten klares af Android: Familietavlen er startskærm-app,
     * så systemet åbner den igen, når processen er død.
     */
    private fun installerCrashLog() {
        val tidligere = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { traad, fejl ->
            runCatching {
                File(filesDir, CRASH_FIL).writeText(
                    "${LocalDateTime.now()}\n${Log.getStackTraceString(fejl)}"
                )
            }
            tidligere?.uncaughtException(traad, fejl)
        }
    }

    companion object {
        const val CRASH_FIL = "seneste_fejl.txt"
    }
}

val Context.container: AppContainer
    get() = (applicationContext as FamilieApp).container
