package dk.familietavlen.ui

import dk.familietavlen.sikkerhed.markerAktivitet
import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import dk.familietavlen.sikkerhed.SkjulTastaturKnap
import dk.familietavlen.sikkerhed.skjulTastaturVedTryk
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.Indstillinger
import dk.familietavlen.data.Rolle
import dk.familietavlen.google.GmailApi
import dk.familietavlen.sikkerhed.NyPinDialog
import dk.familietavlen.sikkerhed.PinVagt
import dk.familietavlen.sikkerhed.PinVagtDialog
import dk.familietavlen.ui.boernehave.BoernehaveSkaerm
import dk.familietavlen.ui.familie.VaelgProfilDialog
import dk.familietavlen.ui.hjem.HjemSkaerm
import dk.familietavlen.ui.hjem.minutTaeller
import dk.familietavlen.ui.indkoeb.IndkoebSkaerm
import dk.familietavlen.ui.indstillinger.IndstillingerSkaerm
import dk.familietavlen.ui.kalender.KalenderSkaerm
import dk.familietavlen.ui.kalender.tidTekst
import dk.familietavlen.ui.komponenter.ProfilAvatar
import dk.familietavlen.ui.komponenter.UR_FORMAT
import dk.familietavlen.ui.madplan.MadplanSkaerm
import dk.familietavlen.ui.noter.NoterSkaerm
import dk.familietavlen.ui.opskrifter.OpskrifterSkaerm
import dk.familietavlen.ui.opstart.OpstartGuide
import dk.familietavlen.ui.pligter.PligterSkaerm
import dk.familietavlen.ui.skole.SkoleSkaerm
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.time.LocalDateTime
import java.time.ZoneId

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
private const val TILBAGE_TIL_HJEM_MS = 2 * 60 * 1000L

/** Så længe er skærmen vågen om natten efter et tryk. */
private const val VAAGEN_OM_NATTEN_MS = 2 * 60 * 1000L

@Composable
fun FamilieAppRod(container: AppContainer, vagt: PinVagt) {
    val indstillinger by container.settings.indstillinger
        .collectAsStateWithLifecycle<Indstillinger?>(initialValue = null)

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize().skjulTastaturVedTryk()) {
        val s = indstillinger
        when {
            s == null -> Box(Modifier.fillMaxSize()) // indlæser
            !s.opstartFaerdig -> OpstartGuide(container)
            else -> HovedSkaerm(container, s, vagt)
        }
        SkjulTastaturKnap()
        PinVagtDialog(vagt, container.pin)
        if (s != null && s.opstartFaerdig) {
            dk.familietavlen.ui.noter.NoteAlarmVagt(container)
        }
        if (vagt.visGlemt && s != null) {
            GlemtPinDialog(container, s, paaLuk = { vagt.visGlemt = false })
        }
    }
}

fun erNat(minut: Int, start: Int, slut: Int): Boolean =
    if (start == slut) false else if (start < slut) minut in start until slut else minut >= start || minut < slut

@Composable
private fun HovedSkaerm(container: AppContainer, indstillinger: Indstillinger, vagt: PinVagt) {
    var fane by rememberSaveable { mutableStateOf(Fane.HJEM) }
    var visProfilvalg by remember { mutableStateOf(false) }
    val aktivitet = container.aktivitet
    var nuMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val fokusStyring = LocalFocusManager.current
    val tastaturStyring = LocalSoftwareKeyboardController.current
    val profiler by container.db.profileDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val aktivProfil = profiler.firstOrNull { it.id == indstillinger.aktivProfilId } ?: profiler.firstOrNull()

    // Tilbage-knappen fører altid til forsiden (appen må ikke lukkes).
    BackHandler { fane = Fane.HJEM }

    // Ur til natdæmpning og "tilbage til forsiden".
    val imm = remember { context.getSystemService(android.view.inputmethod.InputMethodManager::class.java) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(10_000)
            nuMs = System.currentTimeMillis()
            // Er der et tekstfelt i gang (tastaturet), tæller det som brug – dog højst 10 min efter sidste berøring.
            if (imm?.isAcceptingText == true && nuMs - aktivitet.sidstTryk < 10 * 60_000L) aktivitet.aktivUdenTryk()
            if (aktivitet.inaktivMs(nuMs) > TILBAGE_TIL_HJEM_MS) {
                if (fane != Fane.HJEM) fane = Fane.HJEM
                fokusStyring.clearFocus(force = true)
                tastaturStyring?.hide()
                // Luk et åbent PIN-tastatur og lås igen.
                if (vagt.aktivAnmodning != null) vagt.afslut(false)
                container.pin.laas()
            }
        }
    }

    // Synkronisér kalenderen hvert 5. minut, mens tavlen er synlig.
    LaunchedEffect(indstillinger.googleKonto) {
        if (indstillinger.googleKonto != null) {
            while (true) {
                container.sync.synkroniser()
                delay(5 * 60_000L)
            }
        }
    }

    val nu = LocalDateTime.now()
    val minut = nu.hour * 60 + nu.minute
    val natAktiv = indstillinger.natdaempning &&
        erNat(minut, indstillinger.natStart, indstillinger.natSlut) &&
        aktivitet.inaktivMs(nuMs) > VAAGEN_OM_NATTEN_MS

    // Tastaturet lukkes, når man skifter fane eller tavlen går hjem.
    LaunchedEffect(fane) {
        fokusStyring.clearFocus(force = true)
        tastaturStyring?.hide()
    }

    // Voksen-koden gælder kun, til tavlen er tilbage på forsiden.
    val laastOpTil by container.pin.laastOpTil.collectAsStateWithLifecycle()
    LaunchedEffect(fane, laastOpTil) {
        if (fane == Fane.HJEM && laastOpTil > 0L) container.pin.laas()
    }

    // Skru lysstyrken ned om natten.
    LaunchedEffect(natAktiv) {
        val vindue = (context as? Activity)?.window ?: return@LaunchedEffect
        val attr = vindue.attributes
        attr.screenBrightness = if (natAktiv) 0.01f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        vindue.attributes = attr
    }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        aktivitet.roert()
                        nuMs = aktivitet.sidst
                    }
                }
            }
    ) {
        Row(Modifier.fillMaxSize()) {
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
                    if (laastOpTil > 0L) {
                        // Vises mens voksen-koden er låst op: tryk for at låse med det samme.
                        FilledTonalButton(
                            onClick = { container.pin.laas(); fane = Fane.HJEM },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("laas_knap"),
                        ) {
                            Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Lås", style = MaterialTheme.typography.labelLarge)
                        }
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
                            modifier = Modifier.fillMaxWidth().testTag("fane_${f.name}"),
                        )
                    }
                }
            }

            Box(Modifier.weight(1f).fillMaxHeight()) {
                when (fane) {
                    Fane.HJEM -> HjemSkaerm(container, aktivProfil)
                    Fane.KALENDER -> KalenderSkaerm(container, aktivProfil)
                    Fane.SKOLE -> SkoleSkaerm(container)
                    Fane.BOERNEHAVE -> BoernehaveSkaerm(container)
                    Fane.PLIGTER -> PligterSkaerm(container)
                    Fane.MADPLAN -> MadplanSkaerm(container, aktivProfil)
                    Fane.OPSKRIFTER -> OpskrifterSkaerm(container, aktivProfil)
                    Fane.INDKOEB -> IndkoebSkaerm(container, aktivProfil)
                    Fane.NOTER -> NoterSkaerm(container, aktivProfil)
                    Fane.INDSTILLINGER -> IndstillingerSkaerm(
                        container = container,
                        indstillinger = indstillinger,
                        profiler = profiler,
                        paaLaast = { fane = Fane.HJEM },
                    )
                }
            }
        }

        if (natAktiv) {
            NatSkaerm(container)
        }
    }

    if (visProfilvalg) {
        VaelgProfilDialog(
            profiler = profiler,
            aktivId = aktivProfil?.id,
            paaVaelg = { p ->
                visProfilvalg = false
                if (p.role == Rolle.VOKSEN && p.id != aktivProfil?.id) {
                    // Voksenprofiler er beskyttet af voksen-PIN.
                    vagt.kraev("Skift til ${p.name}") { scope.launch { container.settings.saetAktivProfil(p.id) } }
                } else {
                    scope.launch { container.settings.saetAktivProfil(p.id) }
                }
            },
            paaLuk = { visProfilvalg = false },
        )
    }
}

/** Natdæmpning: sort skærm med et dæmpet ur og morgendagens første aftale. Et tryk vækker tavlen. */
@Composable
private fun NatSkaerm(container: AppContainer) {
    val nu by remember { minutTaeller() }.collectAsStateWithLifecycle(initialValue = LocalDateTime.now())
    val zone = remember { ZoneId.systemDefault() }
    val imorgen = nu.toLocalDate().plusDays(if (nu.hour >= 12) 1 else 0)
    val fra = imorgen.atStartOfDay(zone).toInstant().toEpochMilli()
    val til = imorgen.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val aftaler by remember(fra) { container.db.calendarDao().observeBetween(fra, til) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val foerste = aftaler.distinctBy { it.localUid }.firstOrNull { !it.allDay } ?: aftaler.firstOrNull()
    val daempet = Color(0xFF5A5F66)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            // Fanger tryk, så man ikke kommer til at trykke på noget bag nat-skærmen.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(nu.format(UR_FORMAT), color = daempet, fontSize = 140.sp)
            if (foerste != null) {
                Spacer(Modifier.height(12.dp))
                val dag = if (imorgen == nu.toLocalDate()) "I dag" else "I morgen"
                Text("$dag ${tidTekst(foerste, zone).lowercase()}: ${foerste.title}", color = daempet, fontSize = 28.sp)
            }
            Spacer(Modifier.height(24.dp))
            Text("Tryk for at vække tavlen", color = daempet.copy(alpha = 0.6f), fontSize = 18.sp)
        }
    }
}

/** Glemt PIN: en engangskode sendes til den forbundne Google-konto via Gmail. */
@Composable
private fun GlemtPinDialog(container: AppContainer, s: Indstillinger, paaLuk: () -> Unit) {
    val scope = rememberCoroutineScope()
    var kode by remember { mutableStateOf<String?>(null) }
    var indtastet by remember { mutableStateOf("") }
    var besked by remember { mutableStateOf<String?>(null) }
    var sender by remember { mutableStateOf(false) }
    var nyPin by remember { mutableStateOf(false) }
    val konto = s.googleKonto

    if (nyPin) {
        NyPinDialog(container.pin, paaLuk = paaLuk)
        return
    }

    AlertDialog(
        modifier = Modifier.markerAktivitet(),
        onDismissRequest = paaLuk,
        title = { Text("Glemt voksen-PIN") },
        text = {
            Column {
                if (konto == null) {
                    Text(
                        "Der er ikke forbundet en Google-konto, så koden kan ikke nulstilles her. " +
                            "Afinstallér og geninstallér appen for at starte forfra (alt på tavlen slettes)."
                    )
                } else if (kode == null) {
                    Text("Vi sender en engangskode til $konto. Åbn mailen på din telefon og tast koden her.")
                } else {
                    Text("Tast koden fra mailen sendt til $konto:")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = indtastet,
                        onValueChange = { indtastet = it.filter { c -> c.isDigit() }.take(6) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                besked?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            when {
                konto == null -> TextButton(onClick = paaLuk) { Text("OK") }
                kode == null -> Button(enabled = !sender, onClick = {
                    sender = true
                    val ny = (100000 + SecureRandom().nextInt(900000)).toString()
                    scope.launch {
                        try {
                            GmailApi.send(
                                container.google.token(), listOf(konto), "Kode til Familietavlen",
                                "<p style=\"font-size:18px\">Din kode til at nulstille voksen-PIN på Familietavlen:</p>" +
                                    "<p style=\"font-size:32px;font-weight:bold;letter-spacing:6px\">$ny</p>",
                            )
                            kode = ny
                            besked = null
                        } catch (e: Exception) {
                            besked = "Kunne ikke sende mailen: ${e.message?.take(120)}"
                        }
                        sender = false
                    }
                }) { Text(if (sender) "Sender …" else "Send kode") }
                else -> Button(enabled = indtastet.length == 6, onClick = {
                    if (indtastet == kode) {
                        nyPin = true
                    } else {
                        besked = "Forkert kode"
                    }
                }) { Text("Bekræft") }
            }
        },
        dismissButton = { if (konto != null) TextButton(onClick = paaLuk) { Text("Annuller") } },
    )
}
