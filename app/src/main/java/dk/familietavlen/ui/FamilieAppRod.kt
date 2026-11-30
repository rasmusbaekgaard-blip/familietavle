package dk.familietavlen.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.Indstillinger
import dk.familietavlen.sikkerhed.PinVagt
import dk.familietavlen.sikkerhed.PinVagtDialog
import dk.familietavlen.ui.familie.VaelgProfilDialog
import dk.familietavlen.ui.hjem.HjemSkaerm
import dk.familietavlen.ui.indstillinger.IndstillingerSkaerm
import dk.familietavlen.ui.komponenter.KommerSnart
import dk.familietavlen.ui.komponenter.ProfilAvatar
import dk.familietavlen.ui.opstart.OpstartGuide
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Fane(val titel: String, val ikon: ImageVector) {
    HJEM("Hjem", Icons.Filled.Home),
    KALENDER("Kalender", Icons.Filled.CalendarMonth),
    SKOLE("Skole", Icons.Filled.School),
    BOERNEHAVE("Børnehave", Icons.Filled.ChildCare),
    PLIGTER("Pligter", Icons.Filled.Star),
    MADPLAN("Madplan", Icons.Filled.LocalDining),
    OPSKRIFTER("Opskrifter", Icons.Filled.Restaurant),
    INDKOEB("Indkøb", Icons.Filled.ShoppingCart),
    NOTER("Noter", Icons.Filled.PushPin),
    INDSTILLINGER("Indstillinger", Icons.Filled.Settings),
}

/** Efter så lang tid uden berøring vender tavlen selv tilbage til forsiden. */
private const val TILBAGE_TIL_HJEM_MS = 3 * 60 * 1000L

@Composable
fun FamilieAppRod(container: AppContainer, vagt: PinVagt) {
    val indstillinger by container.settings.indstillinger
        .collectAsStateWithLifecycle<Indstillinger?>(initialValue = null)

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        val s = indstillinger
        when {
            s == null -> Box(Modifier.fillMaxSize()) // indlæser
            !s.opstartFaerdig -> OpstartGuide(container)
            else -> HovedSkaerm(container, s, vagt)
        }
        PinVagtDialog(vagt, container.pin)
    }
}

@Composable
private fun HovedSkaerm(container: AppContainer, indstillinger: Indstillinger, vagt: PinVagt) {
    var fane by rememberSaveable { mutableStateOf(Fane.HJEM) }
    var visProfilvalg by remember { mutableStateOf(false) }
    val sidstRoert = remember { mutableLongStateOf(System.currentTimeMillis()) }
    val scope = rememberCoroutineScope()
    val profiler by container.db.profileDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val aktivProfil = profiler.firstOrNull { it.id == indstillinger.aktivProfilId } ?: profiler.firstOrNull()

    // Tilbage-knappen fører altid til forsiden (appen må ikke lukkes).
    BackHandler { fane = Fane.HJEM }

    // Vend tilbage til forsiden efter et stykke tid uden brug.
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            if (fane != Fane.HJEM && System.currentTimeMillis() - sidstRoert.longValue > TILBAGE_TIL_HJEM_MS) {
                fane = Fane.HJEM
                container.pin.laas()
            }
        }
    }

    Row(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        sidstRoert.longValue = System.currentTimeMillis()
                    }
                }
            }
    ) {
        // Navigation i venstre side
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxHeight().width(112.dp)) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { visProfilvalg = true }.padding(8.dp),
                ) {
                    ProfilAvatar(aktivProfil, 56.dp, valgt = true)
                    Text(
                        aktivProfil?.name ?: "Vælg",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Fane.entries.forEach { f ->
                    NavigationRailItem(
                        selected = fane == f,
                        onClick = {
                            if (f == Fane.INDSTILLINGER) {
                                vagt.kraev("Åbn indstillinger") { fane = f }
                            } else {
                                fane = f
                            }
                        },
                        icon = { Icon(f.ikon, contentDescription = null) },
                        label = {
                            Text(
                                f.titel,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                            )
                        },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            indicatorColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxHeight()) {
            when (fane) {
                Fane.HJEM -> HjemSkaerm(container, aktivProfil)
                Fane.INDSTILLINGER -> IndstillingerSkaerm(
                    container = container,
                    indstillinger = indstillinger,
                    profiler = profiler,
                    paaLaast = { fane = Fane.HJEM },
                )
                Fane.KALENDER -> KommerSnart(
                    "Kalender", f(fane), 4,
                    "Dags-, uge- og månedsvisning med tovejs-synkronisering til jeres Google-kalendere. " +
                        "Aftaler fra eksempeldata vises allerede på forsiden.",
                )
                Fane.SKOLE -> KommerSnart("Skoleskema", f(fane), 2, "Skema fra mandag til fredag for hvert skolebarn med fag, tider, farver og et \"husk\"-felt for hver dag.")
                Fane.BOERNEHAVE -> KommerSnart("Børnehave", f(fane), 2, "Fast ugeskema med fritekst for hver dag, plus enkeltnoter til bestemte datoer.")
                Fane.PLIGTER -> KommerSnart("Pligter", f(fane), 2, "Opgaver for hvert barn med stjerner og ugeoversigt. Pligterne kan allerede krydses af på forsiden.")
                Fane.MADPLAN -> KommerSnart("Madplan", f(fane), 3, "Madplan for alle 7 dage, valg af ret fra opskrifterne og overførsel af ingredienser til indkøbslisten.")
                Fane.OPSKRIFTER -> KommerSnart("Opskrifter", f(fane), 3, "30 danske livretter, der kan skaleres fra 1 til 10 personer, og mulighed for egne opskrifter.")
                Fane.INDKOEB -> KommerSnart("Indkøb", f(fane), 3, "Indkøbsliste med faste varer-knapper, forslag mens man skriver, stemmeinput og afsendelse via Gmail.")
                Fane.NOTER -> KommerSnart("Noter", f(fane), 2, "Sticky notes og huskeliste. Huskelisten kan allerede bruges på forsiden.")
            }
        }
    }

    if (visProfilvalg) {
        VaelgProfilDialog(
            profiler = profiler,
            aktivId = aktivProfil?.id,
            paaVaelg = { p ->
                scope.launch { container.settings.saetAktivProfil(p.id) }
                visProfilvalg = false
            },
            paaLuk = { visProfilvalg = false },
        )
    }
}

private fun f(fane: Fane): ImageVector = fane.ikon
