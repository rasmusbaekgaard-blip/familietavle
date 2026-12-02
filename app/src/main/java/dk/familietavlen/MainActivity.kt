package dk.familietavlen

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dk.familietavlen.sikkerhed.KioskStyring
import dk.familietavlen.sikkerhed.LocalKiosk
import dk.familietavlen.sikkerhed.LocalPinVagt
import dk.familietavlen.sikkerhed.PinVagt
import dk.familietavlen.ui.FamilieAppRod
import dk.familietavlen.ui.tema.FamilieTema
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var kiosk: KioskStyring

    /** Skal appen være fastgjort? Læses fra indstillingerne. */
    private var kioskOenskes = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        skjulSystembjaelker()

        kiosk = KioskStyring(this)
        val c = container

        // Reagér på indstillinger: hold skærmen tændt og fuld skærm til/fra.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                c.settings.indstillinger.collect { s ->
                    if (s.holdSkaermTaendt) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    kioskOenskes = s.opstartFaerdig && s.kioskSlaaetTil
                    if (kioskOenskes && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        kiosk.fastgoer()
                    }
                }
            }
        }

        setContent {
            val vagt = remember { PinVagt(c.pin) }
            FamilieTema {
                CompositionLocalProvider(
                    LocalKiosk provides kiosk,
                    LocalPinVagt provides vagt,
                ) {
                    FamilieAppRod(container = c, vagt = vagt)
                }
            }
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        container.aktivitet.roert()
    }

    override fun onResume() {
        super.onResume()
        container.aktivitet.roert()
        skjulSystembjaelker()
        kiosk.opdater()
        if (kioskOenskes) kiosk.fastgoer()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) skjulSystembjaelker()
    }

    /** Fuld skærm: status- og navigationsbjælker skjules og vises kun midlertidigt ved swipe. */
    private fun skjulSystembjaelker() {
        val styring = WindowCompat.getInsetsController(window, window.decorView)
        styring.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        styring.hide(WindowInsetsCompat.Type.systemBars())
    }
}
