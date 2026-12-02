package dk.familietavlen.ui.indstillinger

import dk.familietavlen.sikkerhed.markerAktivitet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dk.familietavlen.AppContainer
import dk.familietavlen.BuildConfig
import dk.familietavlen.FamilieApp
import dk.familietavlen.data.Indstillinger
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.data.SeedData
import dk.familietavlen.sikkerhed.LocalKiosk
import dk.familietavlen.sikkerhed.NyPinDialog
import dk.familietavlen.ui.familie.FamilieListe
import dk.familietavlen.ui.komponenter.SektionsTitel
import dk.familietavlen.ui.tema.Tavle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun IndstillingerSkaerm(
    container: AppContainer,
    indstillinger: Indstillinger,
    profiler: List<ProfileEntity>,
    paaLaast: () -> Unit,
) {
    val kiosk = LocalKiosk.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var opdatering by remember { mutableIntStateOf(0) }
    var visNyPin by remember { mutableStateOf(false) }
    var bekraeftEksempel by remember { mutableStateOf(false) }
    var bekraeftRyd by remember { mutableStateOf(false) }
    var besked by remember { mutableStateOf<String?>(null) }
    var visGrundskema by remember { mutableStateOf(false) }

    // Indstillingerne lukker, når voksen-koden låses igen (forsiden eller "Lås").
    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000)
            if (!container.pin.erLaastOp()) paaLaast()
        }
    }
    // Hold status for fuld skærm, startskærm og batteri opdateret.
    LaunchedEffect(Unit) {
        while (true) {
            kiosk.opdater()
            opdatering++
            delay(2_000)
        }
    }

    if (visGrundskema) {
        Column(
            Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        container.aktivitet.roert()
                    }
                }
            }
        ) {
            GrundskemaSkaerm(container, paaTilbage = { visGrundskema = false })
        }
        return
    }

    Row(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        container.aktivitet.roert()
                    }
                }
            }
            .padding(24.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        // ---------- Venstre kolonne: familien ----------
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text("Indstillinger", style = MaterialTheme.typography.displaySmall)
            SektionsTitel("Grundskema")
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Skoleskema og børnehavens faste uge. Gentages hver uge – enkelte dage rettes under fanerne Skole og Børnehave.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Button(onClick = { visGrundskema = true }) { Text("Åbn grundskema") }
                }
            }
            SektionsTitel("Familien")
            FamilieListe(
                profiler = profiler,
                paaGem = { p -> scope.launch { container.db.profileDao().upsert(p) } },
                paaSlet = { p -> scope.launch { container.db.profileDao().delete(p) } },
            )
            GoogleSektion(container, indstillinger)
            MailSektion(container, indstillinger)
            BackupSektion(container, indstillinger)
        }

        // ---------- Højre kolonne: fuld skærm, skærm, PIN, data ----------
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            // Læs status (opdateres hvert 2. sekund)
            val statusNoegle = opdatering
            val erStartskaerm = remember(statusNoegle) { kiosk.erStartskaerm() }
            val batteriOk = remember(statusNoegle) { kiosk.erUndtagetBatterioptimering() }

            IndstillingsKort("Fuld skærm") {
                StatusRaekke(
                    ok = kiosk.erFastgjort,
                    tekst = kiosk.tilstandTekst,
                ) {
                    if (kiosk.erFastgjort) {
                        Button(onClick = {
                            scope.launch { container.settings.saetKiosk(false) }
                            kiosk.frigoer()
                        }) { Text("Forlad fuld skærm") }
                    } else {
                        Button(onClick = {
                            scope.launch { container.settings.saetKiosk(true) }
                            kiosk.fastgoer()
                        }) { Text("Start fuld skærm") }
                    }
                }
                StatusRaekke(
                    ok = erStartskaerm,
                    tekst = if (erStartskaerm) "Valgt som startskærm-app" else "Ikke valgt som startskærm-app",
                ) {
                    if (!erStartskaerm) OutlinedButton(onClick = { kiosk.aabnStartskaermIndstilling() }) { Text("Vælg") }
                }
                StatusRaekke(
                    ok = batteriOk,
                    tekst = if (batteriOk) "Undtaget fra batterioptimering" else "Batterioptimering kan stoppe synkronisering",
                ) {
                    if (!batteriOk) OutlinedButton(onClick = { kiosk.anmodOmBatteriUndtagelse() }) { Text("Undtag") }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Slå \"Fastgør app\" og \"Bed om PIN før frigørelse\" til i Androids sikkerhedsindstillinger. " +
                        "Så kræver Androids egen genvej tablettens skærmlås-PIN.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { kiosk.aabnSikkerhedsIndstillinger() }) { Text("Åbn Androids sikkerhedsindstillinger") }
            }

            IndstillingsKort("Skærm") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Hold skærmen tændt", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Skærmen slukker ikke, mens tavlen er åben.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = indstillinger.holdSkaermTaendt,
                        onCheckedChange = { on -> scope.launch { container.settings.saetHoldTaendt(on) } },
                    )
                }
                Spacer(Modifier.height(16.dp))
                NatSektion(container, indstillinger)
            }

            IndstillingsKort("Voksen-PIN") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledTonalButton(onClick = { visNyPin = true }) { Text("Skift PIN") }
                    OutlinedButton(onClick = {
                        container.pin.laas()
                        paaLaast()
                    }) { Text("Lås og gå til forsiden") }
                }
            }

            IndstillingsKort("Eksempeldata") {
                Text(
                    "Fyld tavlen med eksempler (skema, børnehave, pligter, madplan, noter og aftaler), så du kan se, hvordan forsiden ser ud. " +
                        "Mangler der et skole- eller børnehavebarn, oprettes et eksempel-barn.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledTonalButton(onClick = { bekraeftEksempel = true }) { Text("Indlæs eksempeldata") }
                    OutlinedButton(onClick = { bekraeftRyd = true }) { Text("Ryd tavlen") }
                }
                besked?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium)
                }
            }

            IndstillingsKort("Om") {
                Text("Familietavlen ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
                val crashFil = File(context.filesDir, FamilieApp.CRASH_FIL)
                val crash = remember(statusNoegle) { if (crashFil.exists()) crashFil.readText().take(700) else null }
                if (crash != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("Seneste fejl:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                    Text(crash, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { crashFil.delete(); opdatering++ }) { Text("Ryd fejllog") }
                }
            }
        }
    }

    if (visNyPin) {
        NyPinDialog(container.pin, paaLuk = { visNyPin = false })
    }
    if (bekraeftEksempel) {
        AlertDialog(
            modifier = Modifier.markerAktivitet(),
            onDismissRequest = { bekraeftEksempel = false },
            title = { Text("Indlæs eksempeldata?") },
            text = { Text("Skemaer, pligter, madplan, noter og lokale aftaler på tavlen bliver erstattet af eksempler.") },
            confirmButton = {
                Button(onClick = {
                    bekraeftEksempel = false
                    scope.launch {
                        SeedData.indlaesEksempeldata(container.db)
                        besked = "Eksempeldata er indlæst – se forsiden."
                    }
                }) { Text("Indlæs") }
            },
            dismissButton = { TextButton(onClick = { bekraeftEksempel = false }) { Text("Annuller") } },
        )
    }
    if (bekraeftRyd) {
        AlertDialog(
            modifier = Modifier.markerAktivitet(),
            onDismissRequest = { bekraeftRyd = false },
            title = { Text("Ryd tavlen?") },
            text = { Text("Skemaer, pligter, madplan, noter og lokale aftaler slettes. Familien og opskrifterne bliver liggende.") },
            confirmButton = {
                Button(onClick = {
                    bekraeftRyd = false
                    scope.launch {
                        SeedData.rydEksempeldata(container.db)
                        besked = "Tavlen er ryddet."
                    }
                }) { Text("Ryd") }
            },
            dismissButton = { TextButton(onClick = { bekraeftRyd = false }) { Text("Annuller") } },
        )
    }
}

@Composable
private fun IndstillingsKort(titel: String, indhold: @Composable ColumnScope.() -> Unit) {
    SektionsTitel(titel)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), content = indhold)
    }
}

@Composable
private fun StatusRaekke(ok: Boolean, tekst: String, knap: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (ok) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
            contentDescription = null,
            tint = if (ok) Tavle.groen else Tavle.kridt,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(tekst, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        knap()
    }
}
