package dk.familietavlen

import android.app.Application
import android.content.Context
import android.util.Log
import dk.familietavlen.data.FamilieDatabase
import dk.familietavlen.data.SettingsRepository
import dk.familietavlen.data.familieDataStore
import dk.familietavlen.sikkerhed.PinManager
import java.io.File
import java.time.LocalDateTime

/** Simpel manuel afhængighedsinjektion – én instans af hver for hele appen. */
class AppContainer(context: Context) {
    val db: FamilieDatabase = FamilieDatabase.create(context)
    val settings = SettingsRepository(context.familieDataStore)
    val pin = PinManager(context.familieDataStore)
}

class FamilieApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        installerCrashLog()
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
