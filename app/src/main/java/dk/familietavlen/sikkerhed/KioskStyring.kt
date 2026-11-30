package dk.familietavlen.sikkerhed

import android.app.Activity
import android.app.ActivityManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Fuld skærm via Androids skærmfastgørelse (startLockTask uden device owner).
 *
 * - Appen fastgøres automatisk ved start, når kiosk er slået til i indstillingerne.
 * - Inde i appen kommer man ud via "Forlad fuld skærm" (kræver voksen-PIN).
 * - Bruger man Androids egen genvej til at frigøre, kræves tablettens
 *   skærmlås-PIN, hvis "Bed om PIN før frigørelse" er slået til.
 */
@Stable
class KioskStyring(private val activity: Activity) {

    private val am = activity.getSystemService(ActivityManager::class.java)
    private val haandtag = Handler(Looper.getMainLooper())

    var tilstand by mutableIntStateOf(ActivityManager.LOCK_TASK_MODE_NONE)
        private set

    val erFastgjort: Boolean get() = tilstand != ActivityManager.LOCK_TASK_MODE_NONE

    val tilstandTekst: String
        get() = when (tilstand) {
            ActivityManager.LOCK_TASK_MODE_PINNED -> "Fastgjort (skærmfastgørelse)"
            ActivityManager.LOCK_TASK_MODE_LOCKED -> "Låst (kiosk)"
            else -> "Ikke fastgjort"
        }

    fun opdater() {
        tilstand = am.lockTaskModeState
    }

    fun fastgoer() {
        if (am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) {
            opdater()
            return
        }
        try {
            activity.startLockTask()
        } catch (e: Exception) {
            Log.w("Kiosk", "Kunne ikke fastgøre appen", e)
        }
        // Tilstanden skifter først et øjeblik efter kaldet.
        haandtag.postDelayed({ opdater() }, 800)
    }

    fun frigoer() {
        try {
            activity.stopLockTask()
        } catch (e: Exception) {
            Log.w("Kiosk", "Kunne ikke frigøre appen", e)
        }
        haandtag.postDelayed({ opdater() }, 800)
    }

    /** Er Familietavlen valgt som startskærm-app? */
    fun erStartskaerm(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val info = activity.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return info?.activityInfo?.packageName == activity.packageName
    }

    /** Åbner Androids indstilling for standard-startskærm. */
    fun aabnStartskaermIndstilling() {
        aabn(Intent(Settings.ACTION_HOME_SETTINGS))
    }

    /** Åbner Androids indstillinger for sikkerhed (her findes "Fastgør app"). */
    fun aabnSikkerhedsIndstillinger() {
        aabn(Intent(Settings.ACTION_SECURITY_SETTINGS))
    }

    fun erUndtagetBatterioptimering(): Boolean {
        val pm = activity.getSystemService(PowerManager::class.java)
        return pm.isIgnoringBatteryOptimizations(activity.packageName)
    }

    @android.annotation.SuppressLint("BatteryLife")
    fun anmodOmBatteriUndtagelse() {
        aabn(
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                .setData(Uri.parse("package:${activity.packageName}"))
        )
    }

    /** Midlertidigt frigøre for at kunne åbne Androids indstillinger, og så starte dem. */
    private fun aabn(intent: Intent) {
        try {
            if (erFastgjort) frigoer()
            activity.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            Log.w("Kiosk", "Kunne ikke åbne indstilling", e)
            try {
                activity.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
            }
        }
    }
}

val LocalKiosk = staticCompositionLocalOf<KioskStyring> { error("KioskStyring mangler") }
