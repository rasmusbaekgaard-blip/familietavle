package dk.familietavlen.ui.opstart

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.Rolle
import dk.familietavlen.data.SeedData
import dk.familietavlen.sikkerhed.PinResultat
import dk.familietavlen.sikkerhed.PinTastatur
import dk.familietavlen.ui.familie.FamilieListe
import kotlinx.coroutines.launch

private enum class Trin { VELKOMMEN, PIN, FAMILIE, FAERDIG }

@Composable
fun OpstartGuide(container: AppContainer) {
    var trin by remember { mutableStateOf(Trin.VELKOMMEN) }
    val scope = rememberCoroutineScope()
    val harPin by container.pin.harPin.collectAsStateWithLifecycle(initialValue = false)
    val profiler by container.db.profileDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())

    BackHandler(enabled = trin != Trin.VELKOMMEN) {
        trin = when (trin) {
            Trin.FAERDIG -> Trin.FAMILIE
            Trin.FAMILIE -> Trin.PIN
            else -> Trin.VELKOMMEN
        }
    }

    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        when (trin) {
            Trin.VELKOMMEN -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.verticalScroll(rememberScrollState())) {
                Icon(Icons.Default.FamilyRestroom, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(120.dp))
                Spacer(Modifier.height(16.dp))
                Text("Velkommen til Familietavlen", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(12.dp))
                Text(
                    "Vi starter med at vælge en voksen-PIN og oprette familien.\nDet tager et par minutter.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(32.dp))
                Button(onClick = { trin = if (harPin) Trin.FAMILIE else Trin.PIN }, modifier = Modifier.height(64.dp)) {
                    Text("Kom i gang", style = MaterialTheme.typography.titleMedium)
                }
            }

            Trin.PIN -> {
                var foersteKode by remember { mutableStateOf<String?>(null) }
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
                    PinTastatur(
                        titel = if (foersteKode == null) "Vælg en voksen-PIN" else "Tast koden igen",
                        undertitel = "4-6 cifre. Koden bruges til at forlade fuld skærm, åbne indstillinger, slette, give stjerner og sende indkøbslisten.",
                        tjek = { kode ->
                            val foerste = foersteKode
                            when {
                                foerste == null -> {
                                    foersteKode = kode
                                    PinResultat.Besked("Tast den samme kode igen")
                                }
                                foerste == kode -> {
                                    container.pin.opretPin(kode)
                                    PinResultat.Korrekt
                                }
                                else -> {
                                    foersteKode = null
                                    PinResultat.Besked("Koderne var forskellige – prøv igen")
                                }
                            }
                        },
                        paaKorrekt = { trin = Trin.FAMILIE },
                        paaAnnuller = null,
                        modifier = Modifier.padding(32.dp),
                    )
                }
            }

            Trin.FAMILIE -> Row(Modifier.fillMaxSize()) {
                Column(Modifier.width(380.dp).padding(end = 32.dp).verticalScroll(rememberScrollState())) {
                    Text("Familien", style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Tilføj alle i familien. Voksne, skolebørn og børnehavebørn får hver deres plads på tavlen.\n\nMan vælger sin profil med ét tryk, så tavlen kan vise, hvem der har tilføjet hvad.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(24.dp))
                    val harVoksen = profiler.any { it.role == Rolle.VOKSEN }
                    if (!harVoksen) {
                        Text("Tilføj mindst én voksen for at fortsætte.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                    }
                    Button(onClick = { trin = Trin.FAERDIG }, enabled = harVoksen, modifier = Modifier.height(64.dp).fillMaxWidth()) {
                        Text("Videre", style = MaterialTheme.typography.titleMedium)
                    }
                }
                FamilieListe(
                    profiler = profiler,
                    paaGem = { p -> scope.launch { container.db.profileDao().upsert(p) } },
                    paaSlet = { p -> scope.launch { container.db.profileDao().delete(p) } },
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                )
            }

            Trin.FAERDIG -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 820.dp).verticalScroll(rememberScrollState())) {
                Text("Næsten færdig", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tip("1", "Vælg Familietavlen som startskærm-app, så den starter af sig selv efter genstart og strømsvigt. Det gøres under Indstillinger → Fuld skærm.")
                    Tip("2", "Slå \"Fastgør app\" og \"Bed om PIN før frigørelse\" til i Androids sikkerhedsindstillinger. Så kræver det tablettens skærmlås-PIN at komme ud af tavlen.")
                    Tip("3", "Når du trykker \"Start\", går tavlen i fuld skærm. Du kommer ud igen via Indstillinger → Forlad fuld skærm (kræver voksen-PIN).")
                }
                Spacer(Modifier.height(28.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TextButton(onClick = { trin = Trin.FAMILIE }) { Text("Tilbage") }
                    Button(
                        onClick = {
                            scope.launch {
                                profiler.firstOrNull { it.role == Rolle.VOKSEN }?.let { container.settings.saetAktivProfil(it.id) }
                                SeedData.sikrStandardData(container.db)
                                container.settings.saetOpstartFaerdig()
                            }
                        },
                        modifier = Modifier.height(64.dp),
                    ) { Text("Start Familietavlen", style = MaterialTheme.typography.titleMedium) }
                }
            }
        }
    }
}

@Composable
private fun Tip(nr: String, tekst: String) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
        Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(nr, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Text(tekst, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
