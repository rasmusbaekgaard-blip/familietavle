package dk.familietavlen.sikkerhed

import dk.familietavlen.sikkerhed.markerAktivitet
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Beskytter handlinger med voksen-PIN.
 * Brug: `val vagt = LocalPinVagt.current; vagt.kraev("Slet aftale") { slet() }`
 */
@Stable
class PinVagt(private val pin: PinManager) {
    var aktivAnmodning by mutableStateOf<Anmodning?>(null)
        private set

    /** Sættes når nogen trykker "Glemt koden?". */
    var visGlemt by mutableStateOf(false)

    fun glemt() {
        val a = aktivAnmodning
        aktivAnmodning = null
        a?.annuller?.invoke()
        visGlemt = true
    }

    class Anmodning(val formaal: String, val handling: () -> Unit, val annuller: () -> Unit)

    /** Kører [handling] med det samme, hvis appen er låst op – ellers vises PIN-tastaturet. */
    fun kraev(formaal: String, annulleret: () -> Unit = {}, handling: () -> Unit) {
        if (pin.erLaastOp()) {
            pin.forlaengOplaasning()
            handling()
        } else {
            aktivAnmodning = Anmodning(formaal, handling, annulleret)
        }
    }

    internal fun afslut(ok: Boolean) {
        val a = aktivAnmodning ?: return
        aktivAnmodning = null
        if (ok) a.handling() else a.annuller()
    }
}

val LocalPinVagt = staticCompositionLocalOf<PinVagt> { error("PinVagt mangler") }

/** Lægges én gang i roden af appen. Viser PIN-tastaturet når nogen beder om det. */
@Composable
fun PinVagtDialog(vagt: PinVagt, pin: PinManager) {
    val anmodning = vagt.aktivAnmodning ?: return
    PinTastaturDialog(
        titel = "Voksen-PIN",
        undertitel = anmodning.formaal,
        paaAnnuller = { vagt.afslut(false) },
        tjek = { kode -> pin.tjek(kode) },
        paaKorrekt = { vagt.afslut(true) },
        paaGlemt = { vagt.glemt() },
    )
}

@Composable
fun PinTastaturDialog(
    titel: String,
    undertitel: String,
    paaAnnuller: () -> Unit,
    tjek: suspend (String) -> PinResultat,
    paaKorrekt: () -> Unit,
    paaGlemt: (() -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = paaAnnuller,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.markerAktivitet(), 
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            PinTastatur(
                titel = titel,
                undertitel = undertitel,
                tjek = tjek,
                paaKorrekt = paaKorrekt,
                paaAnnuller = paaAnnuller,
                paaGlemt = paaGlemt,
                modifier = Modifier.padding(28.dp),
            )
        }
    }
}

/** Selve tastaturet – bruges både i dialogen og i opstartsguiden. */
@Composable
fun PinTastatur(
    titel: String,
    undertitel: String,
    tjek: suspend (String) -> PinResultat,
    paaKorrekt: () -> Unit,
    paaAnnuller: (() -> Unit)?,
    modifier: Modifier = Modifier,
    maksLaengde: Int = 6,
    paaGlemt: (() -> Unit)? = null,
) {
    var kode by remember { mutableStateOf("") }
    var besked by remember { mutableStateOf<String?>(null) }
    var spaerretSek by remember { mutableStateOf(0L) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(spaerretSek) {
        if (spaerretSek > 0) {
            delay(1000)
            spaerretSek -= 1
            if (spaerretSek == 0L) besked = null
        }
    }

    fun proev() {
        if (kode.length < 4) {
            besked = "Koden er 4-6 cifre"
            return
        }
        val forsoeg = kode
        scope.launch {
            when (val r = tjek(forsoeg)) {
                PinResultat.Korrekt -> paaKorrekt()
                is PinResultat.Forkert -> {
                    besked = "Forkert kode – ${r.forsoegTilbage} forsøg tilbage"
                    kode = ""
                }
                is PinResultat.Spaerret -> {
                    spaerretSek = r.sekunderTilbage
                    kode = ""
                }
                is PinResultat.Besked -> {
                    besked = r.tekst
                    kode = ""
                }
            }
        }
    }

    val aktiv = spaerretSek == 0L
    Row(modifier = modifier.verticalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        // Venstre: titel, prikker og besked
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(300.dp),
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(8.dp))
            Text(titel, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(
                undertitel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(maksLaengde) { i ->
                    Box(
                        Modifier
                            .size(18.dp)
                            .background(
                                if (i < kode.length) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                                CircleShape,
                            )
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            val visBesked = if (spaerretSek > 0) "For mange forsøg – vent $spaerretSek sek." else besked
            Text(
                visBesked ?: " ",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            if (paaAnnuller != null) {
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = paaAnnuller) { Text("Annuller") }
            }
            if (paaGlemt != null) {
                TextButton(onClick = paaGlemt) { Text("Glemt koden?") }
            }
        }

        Spacer(Modifier.width(24.dp))

        // Højre: taltastatur
        Column {
            val raekker = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", "OK"))
            raekker.forEach { raekke ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                    raekke.forEach { tast ->
                        FilledTonalButton(
                            onClick = {
                                besked = null
                                when (tast) {
                                    "⌫" -> kode = kode.dropLast(1)
                                    "OK" -> proev()
                                    else -> if (kode.length < maksLaengde) kode += tast
                                }
                            },
                            enabled = aktiv,
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(80.dp).testTag("pin_$tast"),
                        ) {
                            if (tast == "⌫") {
                                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Slet ciffer")
                            } else {
                                Text(tast, style = if (tast == "OK") MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}


/** Opret en ny PIN (tastes to gange). */
@Composable
fun NyPinDialog(pin: PinManager, paaLuk: () -> Unit) {
    var foersteKode by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = paaLuk, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.markerAktivitet(), shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            PinTastatur(
                titel = if (foersteKode == null) "Ny voksen-PIN" else "Tast den nye kode igen",
                undertitel = "4-6 cifre",
                tjek = { kode ->
                    val foerste = foersteKode
                    when {
                        foerste == null -> {
                            foersteKode = kode
                            PinResultat.Besked("Tast den samme kode igen")
                        }
                        foerste == kode -> {
                            pin.opretPin(kode)
                            PinResultat.Korrekt
                        }
                        else -> {
                            foersteKode = null
                            PinResultat.Besked("Koderne var forskellige – prøv igen")
                        }
                    }
                },
                paaKorrekt = paaLuk,
                paaAnnuller = paaLuk,
                modifier = Modifier.padding(28.dp),
            )
        }
    }
}
