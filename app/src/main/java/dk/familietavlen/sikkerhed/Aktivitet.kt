package dk.familietavlen.sikkerhed

import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import dk.familietavlen.container

/**
 * Holder styr på, hvornår tavlen sidst blev brugt.
 * Bruges til "tilbage til forsiden", natdæmpning og hvor længe voksen-PIN er låst op.
 *
 * Berøringer i hovedvinduet, i dialoger og tastaturindtastning tæller alle med,
 * og mens et Google-login står åbent, regnes tavlen som i brug.
 */
class Aktivitet(private val pin: PinManager) {

    @Volatile
    var sidst: Long = System.currentTimeMillis()
        private set

    /** Sidste rigtige berøring (bruges til at begrænse, hvor længe et åbent tastatur holder tavlen vågen). */
    @Volatile
    var sidstTryk: Long = System.currentTimeMillis()
        private set

    @Volatile
    private var vaagenTil: Long = 0L

    fun roert() {
        val nu = System.currentTimeMillis()
        sidst = nu
        sidstTryk = nu
        pin.forlaengOplaasning()
    }

    /** Aktivitet uden berøring, fx mens der skrives på tastaturet. */
    fun aktivUdenTryk() {
        sidst = System.currentTimeMillis()
        pin.forlaengOplaasning()
    }

    /** Hold tavlen "i brug" et stykke tid, fx mens Google-login vises i et andet vindue. */
    fun holdVaagen(ms: Long) {
        vaagenTil = System.currentTimeMillis() + ms
        roert()
    }

    fun slipVaagen() {
        vaagenTil = 0L
        roert()
    }

    /** Hvor længe tavlen har været uden brug (0 mens den holdes vågen). */
    fun inaktivMs(nu: Long = System.currentTimeMillis()): Long =
        if (nu < vaagenTil) 0L else (nu - sidst).coerceAtLeast(0L)
}

/** Lægges på dialogers yderste flade, så berøringer i dialogen også tæller som brug, og tryk ved siden af tekstfelter lukker tastaturet. */
fun Modifier.markerAktivitet(): Modifier = composed {
    val aktivitet = LocalContext.current.container.aktivitet
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial)
                aktivitet.roert()
            }
        }
    }.skjulTastaturVedTryk()
}
