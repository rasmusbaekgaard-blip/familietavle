package dk.familietavlen.ui.hjem

import dk.familietavlen.sikkerhed.markerAktivitet
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dk.familietavlen.AppContainer
import dk.familietavlen.data.CalendarEventEntity
import dk.familietavlen.data.MealWithName
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.data.StickyNoteEntity
import dk.familietavlen.data.TodoEntity
import dk.familietavlen.ui.kalender.begivenhedsFarve
import dk.familietavlen.ui.komponenter.Prik
import dk.familietavlen.ui.komponenter.ProfilAvatar
import dk.familietavlen.ui.komponenter.TavleKort
import dk.familietavlen.ui.komponenter.TomTekst
import dk.familietavlen.ui.tema.Tavle
import dk.familietavlen.ui.tema.somFarve
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

private val dansk: Locale = Locale.forLanguageTag("da-DK")
private val urFormat = DateTimeFormatter.ofPattern("HH:mm", dansk)
private val ugedagFormat = DateTimeFormatter.ofPattern("EEEE", dansk)
private val datoFormat = DateTimeFormatter.ofPattern("d. MMMM yyyy", dansk)
private val lilla = Color(0xFFC9A0F0)

@Composable
fun HjemSkaerm(container: AppContainer, aktivProfil: ProfileEntity?) {
    val vm: HjemViewModel = viewModel { HjemViewModel(container) }
    val nu by vm.nu.collectAsStateWithLifecycle()
    val dato by vm.dato.collectAsStateWithLifecycle()
    val weekend = dato.dayOfWeek.value >= 6

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        TopBjaelke(nu, aktivProfil)
        Spacer(Modifier.height(12.dp))

        val mellemrum = Arrangement.spacedBy(16.dp)
        if (!weekend) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = mellemrum) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = mellemrum) {
                    KalenderKort(vm, nu, Modifier.weight(1.15f).fillMaxWidth())
                    MadKort(vm, Modifier.weight(0.85f).fillMaxWidth())
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = mellemrum) {
                    SkoleKort(vm, nu, Modifier.weight(1.25f).fillMaxWidth())
                    BoernehaveKort(vm, Modifier.weight(0.75f).fillMaxWidth())
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = mellemrum) {
                    PligterKort(vm, Modifier.weight(1.25f).fillMaxWidth())
                    HuskeKort(vm, aktivProfil, Modifier.weight(0.75f).fillMaxWidth())
                }
            }
            Spacer(Modifier.height(16.dp))
            NoteStrimmel(vm, Modifier.fillMaxWidth().height(140.dp))
        } else {
            // Weekend: ingen skole og børnehave – de andre kort får mere plads.
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = mellemrum) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = mellemrum) {
                    KalenderKort(vm, nu, Modifier.weight(1.3f).fillMaxWidth())
                    MadKort(vm, Modifier.weight(0.7f).fillMaxWidth())
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = mellemrum) {
                    PligterKort(vm, Modifier.weight(1f).fillMaxWidth())
                    HuskeKort(vm, aktivProfil, Modifier.weight(1f).fillMaxWidth())
                }
                NoteKolonne(vm, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

// ---------- Top: ur, dato og hilsen ----------

@Composable
private fun TopBjaelke(nu: LocalDateTime, aktivProfil: ProfileEntity?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(nu.format(urFormat), style = MaterialTheme.typography.displayLarge)
        Spacer(Modifier.width(28.dp))
        Column {
            Text(
                nu.format(ugedagFormat).replaceFirstChar { it.uppercase(dansk) },
                style = MaterialTheme.typography.headlineLarge,
            )
            val uge = nu.get(WeekFields.ISO.weekOfWeekBasedYear())
            Text(
                "${nu.format(datoFormat)}  ·  Uge $uge",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.weight(1f))
        val hilsen = when (nu.hour) {
            in 5..9 -> "Godmorgen"
            in 10..11 -> "God formiddag"
            in 12..16 -> "God eftermiddag"
            in 17..22 -> "Godaften"
            else -> "Godnat"
        }
        Text(
            if (aktivProfil != null) "$hilsen, ${aktivProfil.name}" else hilsen,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

// ---------- Kalender ----------

@Composable
private fun KalenderKort(vm: HjemViewModel, nu: LocalDateTime, modifier: Modifier) {
    val begivenheder by vm.begivenheder.collectAsStateWithLifecycle()
    val profiler by vm.alleProfiler.collectAsStateWithLifecycle()
    val zone = remember { ZoneId.systemDefault() }
    val nuMs = remember(nu) { nu.atZone(zone).toInstant().toEpochMilli() }

    TavleKort("Kalender i dag", Icons.Filled.CalendarMonth, Tavle.blaa, modifier) {
        if (begivenheder.isEmpty()) TomTekst("Ingen aftaler i dag")
        val (overstaaet, kommende) = begivenheder.partition { !it.allDay && it.endMillis <= nuMs }
        (kommende + overstaaet).forEach { b -> BegivenhedRaekke(b, begivenhedsFarve(b, profiler), zone, ovre = b in overstaaet) }
    }
}

@Composable
private fun BegivenhedRaekke(b: CalendarEventEntity, farve: Color, zone: ZoneId, ovre: Boolean) {
    val alfa = if (ovre) 0.45f else 1f
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Prik(farve.copy(alpha = alfa), 16.dp)
        Spacer(Modifier.width(12.dp))
        Column {
            val tid = if (b.allDay) "Hele dagen" else {
                val fra = Instant.ofEpochMilli(b.startMillis).atZone(zone).toLocalTime()
                val til = Instant.ofEpochMilli(b.endMillis).atZone(zone).toLocalTime()
                "${fra.format(urFormat)}–${til.format(urFormat)}"
            }
            Text(tid, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alfa))
            Text(b.title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alfa))
        }
    }
}

// ---------- Madplan ----------

@Composable
private fun MadKort(vm: HjemViewModel, modifier: Modifier) {
    val maaltid: MealWithName? by vm.maaltid.collectAsStateWithLifecycle()
    TavleKort("Aftensmad", Icons.Filled.LocalDining, Tavle.roed, modifier) {
        val ret = maaltid?.recipeName ?: maaltid?.freeText
        if (ret.isNullOrBlank()) {
            TomTekst("Ingen ret planlagt")
        } else {
            Text(ret, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "${maaltid?.servings ?: 4} personer",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------- Skole ----------

@Composable
private fun SkoleKort(vm: HjemViewModel, nu: LocalDateTime, modifier: Modifier) {
    val skole by vm.skole.collectAsStateWithLifecycle()
    val minutNu = nu.hour * 60 + nu.minute

    TavleKort("Skole i dag", Icons.Filled.School, Tavle.kridt, modifier) {
        if (skole.isEmpty()) TomTekst("Tilføj et skolebarn under Indstillinger")
        skole.forEachIndexed { i, s ->
            if (i > 0) Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProfilAvatar(s.barn, 36.dp)
                Spacer(Modifier.width(10.dp))
                Text(s.barn.name, style = MaterialTheme.typography.titleMedium, color = s.barn.colorArgb.somFarve(), modifier = Modifier.weight(1f))
                s.timer.maxOfOrNull { it.endMinutes }?.let { slut ->
                    Text(
                        "Fri ${LocalTime.of(slut / 60, slut % 60).format(urFormat)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            s.husk?.let { husk ->
                Spacer(Modifier.height(6.dp))
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        "Husk: $husk",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            if (s.timer.isEmpty()) TomTekst("Intet skema i dag")
            s.timer.forEach { t ->
                val igang = minutNu in t.startMinutes until t.endMinutes
                val ovre = minutNu >= t.endMinutes
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (igang) t.colorArgb.somFarve().copy(alpha = 0.18f) else Color.Transparent,
                            RoundedCornerShape(8.dp),
                        )
                        .padding(vertical = 1.dp, horizontal = 4.dp),
                ) {
                    Box(Modifier.size(width = 6.dp, height = 24.dp).background(t.colorArgb.somFarve(), RoundedCornerShape(3.dp)))
                    Spacer(Modifier.width(10.dp))
                    val alfa = if (ovre) 0.45f else 1f
                    Text(
                        LocalTime.of(t.startMinutes / 60, t.startMinutes % 60).format(urFormat),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alfa),
                        modifier = Modifier.width(68.dp),
                    )
                    Text(
                        t.subject,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = alfa),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// ---------- Børnehave ----------

@Composable
private fun BoernehaveKort(vm: HjemViewModel, modifier: Modifier) {
    val boern by vm.boernehave.collectAsStateWithLifecycle()
    TavleKort("Børnehave i dag", Icons.Filled.ChildCare, Tavle.groen, modifier) {
        if (boern.isEmpty()) TomTekst("Tilføj et børnehavebarn under Indstillinger")
        boern.forEachIndexed { i, b ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Top) {
                ProfilAvatar(b.barn, 36.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(b.barn.name, style = MaterialTheme.typography.titleMedium, color = b.barn.colorArgb.somFarve())
                    if (b.tekst == null) TomTekst("Ingen planer i dag")
                    else Text(b.tekst, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

// ---------- Pligter ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PligterKort(vm: HjemViewModel, modifier: Modifier) {
    val pligter by vm.pligter.collectAsStateWithLifecycle()
    TavleKort("Pligter i dag", Icons.Filled.Star, lilla, modifier) {
        if (pligter.isEmpty()) TomTekst("Ingen pligter i dag")
        pligter.forEachIndexed { i, bp ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProfilAvatar(bp.barn, 32.dp)
                Spacer(Modifier.width(10.dp))
                Text(bp.barn.name, style = MaterialTheme.typography.titleMedium, color = bp.barn.colorArgb.somFarve(), modifier = Modifier.weight(1f))
                Text("⭐ ${bp.stjernerIDag}", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bp.pligter.forEach { p -> PligtKnap(p, bp.barn.colorArgb.somFarve()) { vm.skiftPligt(p) } }
            }
        }
    }
}

/** Kompakt pligt-knap: tryk for at krydse af. */
@Composable
private fun PligtKnap(p: PligtIDag, farve: Color, paaTryk: () -> Unit) {
    Surface(
        onClick = paaTryk,
        shape = RoundedCornerShape(14.dp),
        color = if (p.udfoert) farve.copy(alpha = 0.30f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (p.udfoert) "✅" else p.pligt.icon, fontSize = 20.sp)
            Spacer(Modifier.width(6.dp))
            Text(
                p.pligt.title,
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = if (p.udfoert) TextDecoration.LineThrough else null,
                color = if (p.udfoert) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

// ---------- Huskeliste ----------

@Composable
private fun HuskeKort(vm: HjemViewModel, aktivProfil: ProfileEntity?, modifier: Modifier) {
    val huskeliste by vm.huskeliste.collectAsStateWithLifecycle()
    val profiler by vm.alleProfiler.collectAsStateWithLifecycle()
    var tilfoejer by remember { mutableStateOf(false) }

    TavleKort(
        "Huskeliste", Icons.Filled.CheckBox, Tavle.kridt, modifier,
        handling = {
            FilledTonalIconButton(onClick = { tilfoejer = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Tilføj til huskeliste")
            }
        },
    ) {
        if (huskeliste.isEmpty()) TomTekst("Intet at huske – godt gået!")
        huskeliste.forEach { t -> HuskRaekke(t, profiler.firstOrNull { it.id == t.addedByProfileId }) { vm.skiftHusk(t) } }
    }

    if (tilfoejer) {
        TilfoejHuskDialog(
            paaLuk = { tilfoejer = false },
            paaTilfoej = { tekst ->
                vm.tilfoejHusk(tekst, aktivProfil?.id)
                tilfoejer = false
            },
        )
    }
}

@Composable
private fun HuskRaekke(t: TodoEntity, forfatter: ProfileEntity?, paaSkift: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(onClick = paaSkift),
    ) {
        Checkbox(checked = t.done, onCheckedChange = { paaSkift() })
        Text(
            t.text,
            style = MaterialTheme.typography.bodyLarge,
            textDecoration = if (t.done) TextDecoration.LineThrough else null,
            color = if (t.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (forfatter != null) Text(forfatter.emoji, fontSize = 20.sp)
    }
}

@Composable
private fun TilfoejHuskDialog(paaLuk: () -> Unit, paaTilfoej: (String) -> Unit) {
    var tekst by remember { mutableStateOf("") }
    AlertDialog(
        modifier = Modifier.markerAktivitet(),
        onDismissRequest = paaLuk,
        title = { Text("Tilføj til huskelisten") },
        text = {
            OutlinedTextField(
                value = tekst,
                onValueChange = { tekst = it.take(80) },
                singleLine = true,
                placeholder = { Text("Fx Betal SFO") },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { Button(onClick = { paaTilfoej(tekst) }, enabled = tekst.isNotBlank()) { Text("Tilføj") } },
        dismissButton = { TextButton(onClick = paaLuk) { Text("Annuller") } },
    )
}

// ---------- Sticky notes ----------

@Composable
private fun NoteStrimmel(vm: HjemViewModel, modifier: Modifier) {
    val noter by vm.noter.collectAsStateWithLifecycle()
    val profiler by vm.alleProfiler.collectAsStateWithLifecycle()
    if (noter.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.CenterStart) {
            TomTekst("Ingen sticky notes på forsiden – de oprettes under Noter.")
        }
        return
    }
    LazyRow(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(noter, key = { it.id }) { n ->
            StickyNote(n, profiler.firstOrNull { it.id == n.authorProfileId }, Modifier.width(300.dp).fillMaxHeight(), maksLinjer = 2)
        }
    }
}

@Composable
private fun NoteKolonne(vm: HjemViewModel, modifier: Modifier) {
    val noter by vm.noter.collectAsStateWithLifecycle()
    val profiler by vm.alleProfiler.collectAsStateWithLifecycle()
    TavleKort("Noter", Icons.Filled.PushPin, Color(0xFFF2D675), modifier) {
        if (noter.isEmpty()) TomTekst("Ingen sticky notes")
        noter.forEach { n ->
            StickyNote(n, profiler.firstOrNull { it.id == n.authorProfileId }, Modifier.fillMaxWidth().heightIn(min = 100.dp))
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StickyNote(n: StickyNoteEntity, forfatter: ProfileEntity?, modifier: Modifier, maksLinjer: Int = 6) {
    Surface(color = n.colorArgb.somFarve(), shape = RoundedCornerShape(6.dp), modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(
                n.text,
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF1C1C1C),
                maxLines = maksLinjer,
                overflow = TextOverflow.Ellipsis,
            )
            n.alarmAt?.let { at ->
                Spacer(Modifier.height(6.dp))
                Text("⏰ " + dk.familietavlen.ui.noter.alarmTekst(at), style = MaterialTheme.typography.bodySmall, color = Color(0xFF1C1C1C))
            }
            if (forfatter != null) {
                Spacer(Modifier.height(6.dp))
                Text("${forfatter.emoji} ${forfatter.name}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF3A3A3A))
            }
        }
    }
}
