package dk.familietavlen.ui.kalender

import dk.familietavlen.sikkerhed.markerAktivitet
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.CalendarEventEntity
import dk.familietavlen.data.KalenderValg
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.sikkerhed.LocalPinVagt
import dk.familietavlen.ui.komponenter.DANSK
import dk.familietavlen.ui.komponenter.DatoKnap
import dk.familietavlen.ui.komponenter.LANG_DATO
import dk.familietavlen.ui.komponenter.Prik
import dk.familietavlen.ui.komponenter.TidKnap
import dk.familietavlen.ui.komponenter.TomTekst
import dk.familietavlen.ui.komponenter.UGEDAGE_KORT
import dk.familietavlen.ui.komponenter.UR_FORMAT
import dk.familietavlen.ui.komponenter.storForbogstav
import dk.familietavlen.ui.tema.Tavle
import dk.familietavlen.ui.tema.somFarve
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields

private enum class Visning(val navn: String) { DAG("Dag"), UGE("Uge"), MAANED("Måned") }

private val maanedFmt = DateTimeFormatter.ofPattern("MMMM yyyy", DANSK)

private fun ms(d: LocalDate, zone: ZoneId) = d.atStartOfDay(zone).toInstant().toEpochMilli()

/** Farve for en begivenhed: første persons farve, ellers kalenderens. */
fun begivenhedsFarve(e: CalendarEventEntity, profiler: List<ProfileEntity>): Color {
    val forste = e.profileIds.split(",").mapNotNull { it.trim().toLongOrNull() }.firstOrNull()
    val p = profiler.firstOrNull { it.id == forste }
    return p?.colorArgb?.somFarve() ?: e.colorArgb?.somFarve() ?: Tavle.blaa
}

@Composable
fun KalenderSkaerm(container: AppContainer, aktivProfil: ProfileEntity?) {
    val zone = remember { ZoneId.systemDefault() }
    var visning by rememberSaveable { mutableStateOf(Visning.UGE) }
    var dato by remember { mutableStateOf(LocalDate.now()) }
    val profiler by container.db.profileDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val indstillinger by container.settings.indstillinger.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()

    val (fra, til) = when (visning) {
        Visning.DAG -> dato to dato.plusDays(1)
        Visning.UGE -> dato.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).let { it to it.plusDays(7) }
        Visning.MAANED -> dato.withDayOfMonth(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).let { it to it.plusDays(42) }
    }
    val raa by remember(fra, til) { container.db.calendarDao().observeBetween(ms(fra, zone), ms(til, zone)) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val begivenheder = remember(raa) { raa.distinctBy { it.localUid } }

    var redigerer by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var nyDato by remember { mutableStateOf<LocalDate?>(null) }
    var synkroniserer by remember { mutableStateOf(false) }

    fun paaDag(d: LocalDate): List<CalendarEventEntity> {
        val s = ms(d, zone)
        val e = ms(d.plusDays(1), zone)
        return begivenheder.filter { it.startMillis < e && it.endMillis > s }
            .sortedWith(compareByDescending<CalendarEventEntity> { it.allDay }.thenBy { it.startMillis })
    }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val titel = when (visning) {
                Visning.DAG -> dato.format(LANG_DATO).storForbogstav()
                Visning.UGE -> "Uge ${fra.get(WeekFields.ISO.weekOfWeekBasedYear())} · ${fra.format(maanedFmt).storForbogstav()}"
                Visning.MAANED -> dato.format(maanedFmt).storForbogstav()
            }
            Text(titel, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton(onClick = {
                dato = when (visning) { Visning.DAG -> dato.minusDays(1); Visning.UGE -> dato.minusWeeks(1); Visning.MAANED -> dato.minusMonths(1) }
            }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Tilbage") }
            OutlinedButton(onClick = { dato = LocalDate.now() }) { Text("I dag") }
            IconButton(onClick = {
                dato = when (visning) { Visning.DAG -> dato.plusDays(1); Visning.UGE -> dato.plusWeeks(1); Visning.MAANED -> dato.plusMonths(1) }
            }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Frem") }
            Spacer(Modifier.width(12.dp))
            Visning.entries.forEach { v ->
                FilterChip(selected = visning == v, onClick = { visning = v }, label = { Text(v.navn) }, modifier = Modifier.padding(horizontal = 3.dp))
            }
            Spacer(Modifier.width(12.dp))
            if (indstillinger?.googleKonto != null) {
                IconButton(onClick = {
                    synkroniserer = true
                    scope.launch { container.sync.synkroniser(); synkroniserer = false }
                }, enabled = !synkroniserer) { Icon(Icons.Filled.Sync, contentDescription = "Synkronisér nu") }
            }
            FilledTonalButton(onClick = { nyDato = if (visning == Visning.DAG) dato else LocalDate.now() }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Ny aftale")
            }
        }
        indstillinger?.syncFejl?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        if (indstillinger?.googleKonto == null) {
            Text(
                "Ikke forbundet til Google – aftaler gemmes kun på tavlen. Forbind under Indstillinger → Google.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))

        when (visning) {
            Visning.DAG -> DagVisning(paaDag(dato), profiler, zone) { redigerer = it }
            Visning.UGE -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0..6) {
                    val d = fra.plusDays(i.toLong())
                    val erIdag = d == LocalDate.now()
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (erIdag) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        Column(Modifier.padding(8.dp)) {
                            Text(
                                "${UGEDAGE_KORT[i]} ${d.dayOfMonth}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (erIdag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.clickable { dato = d; visning = Visning.DAG },
                            )
                            Spacer(Modifier.height(6.dp))
                            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                paaDag(d).forEach { e -> KortBegivenhed(e, profiler, zone) { redigerer = e } }
                            }
                            TextButton(onClick = { nyDato = d }, modifier = Modifier.fillMaxWidth()) { Text("+") }
                        }
                    }
                }
            }
            Visning.MAANED -> Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth()) {
                    UGEDAGE_KORT.forEach { Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f).padding(start = 6.dp)) }
                }
                for (uge in 0 until 6) {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (i in 0..6) {
                            val d = fra.plusDays((uge * 7 + i).toLong())
                            val iMaaned = d.month == dato.month
                            val erIdag = d == LocalDate.now()
                            val dagens = paaDag(d)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when {
                                    erIdag -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    iMaaned -> MaterialTheme.colorScheme.surface
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier.weight(1f).fillMaxHeight().padding(vertical = 2.dp).clickable { dato = d; visning = Visning.DAG },
                            ) {
                                Column(Modifier.padding(6.dp)) {
                                    Text(
                                        "${d.dayOfMonth}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = when {
                                            erIdag -> MaterialTheme.colorScheme.primary
                                            iMaaned -> MaterialTheme.colorScheme.onSurface
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                    dagens.take(3).forEach { e ->
                                        Text(
                                            e.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = Color(0xFF15191E),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 2.dp)
                                                .background(begivenhedsFarve(e, profiler), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 4.dp),
                                        )
                                    }
                                    if (dagens.size > 3) Text("+${dagens.size - 3}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val aaben = redigerer
    val ny = nyDato
    if (aaben != null || ny != null) {
        BegivenhedDialog(
            container = container,
            start = aaben,
            nyDato = ny ?: LocalDate.now(),
            profiler = profiler,
            kalendere = indstillinger?.kalendere.orEmpty(),
            aktivProfil = aktivProfil,
            paaLuk = { redigerer = null; nyDato = null },
        )
    }
}

@Composable
private fun DagVisning(liste: List<CalendarEventEntity>, profiler: List<ProfileEntity>, zone: ZoneId, paaTryk: (CalendarEventEntity) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (liste.isEmpty()) TomTekst("Ingen aftaler denne dag")
        liste.forEach { e ->
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().clickable { paaTryk(e) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(width = 8.dp, height = 48.dp).background(begivenhedsFarve(e, profiler), RoundedCornerShape(4.dp)))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tidTekst(e, zone), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(e.title, style = MaterialTheme.typography.titleLarge)
                    }
                    val personer = personerFor(e, profiler)
                    if (personer.isNotEmpty()) Text(personer.joinToString(" ") { it.emoji }, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@Composable
private fun KortBegivenhed(e: CalendarEventEntity, profiler: List<ProfileEntity>, zone: ZoneId, paaTryk: () -> Unit) {
    val farve = begivenhedsFarve(e, profiler)
    Row(
        Modifier
            .fillMaxWidth()
            .background(farve.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
            .clickable(onClick = paaTryk)
            .padding(6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Prik(farve, 10.dp)
        Spacer(Modifier.width(6.dp))
        Column {
            if (!e.allDay) Text(Instant.ofEpochMilli(e.startMillis).atZone(zone).toLocalTime().format(UR_FORMAT), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(e.title, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun personerFor(e: CalendarEventEntity, profiler: List<ProfileEntity>): List<ProfileEntity> {
    val ids = e.profileIds.split(",").mapNotNull { it.trim().toLongOrNull() }
    return profiler.filter { it.id in ids }
}

fun tidTekst(e: CalendarEventEntity, zone: ZoneId): String {
    if (e.allDay) return "Hele dagen"
    val fra = Instant.ofEpochMilli(e.startMillis).atZone(zone)
    val til = Instant.ofEpochMilli(e.endMillis).atZone(zone)
    return if (fra.toLocalDate() == til.toLocalDate()) {
        "${fra.toLocalTime().format(UR_FORMAT)}–${til.toLocalTime().format(UR_FORMAT)}"
    } else {
        "${fra.toLocalTime().format(UR_FORMAT)} – ${til.toLocalDate().dayOfMonth}/${til.toLocalDate().monthValue} ${til.toLocalTime().format(UR_FORMAT)}"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BegivenhedDialog(
    container: AppContainer,
    start: CalendarEventEntity?,
    nyDato: LocalDate,
    profiler: List<ProfileEntity>,
    kalendere: List<KalenderValg>,
    aktivProfil: ProfileEntity?,
    paaLuk: () -> Unit,
) {
    val zone = remember { ZoneId.systemDefault() }
    val scope = rememberCoroutineScope()
    val vagt = LocalPinVagt.current
    val startZ = start?.let { Instant.ofEpochMilli(it.startMillis).atZone(zone) }
    val slutZ = start?.let { Instant.ofEpochMilli(it.endMillis).atZone(zone) }

    var titel by remember { mutableStateOf(start?.title ?: "") }
    var heleDagen by remember { mutableStateOf(start?.allDay ?: false) }
    var fraDato by remember { mutableStateOf(startZ?.toLocalDate() ?: nyDato) }
    var tilDato by remember {
        mutableStateOf(
            when {
                start == null -> nyDato
                start.allDay -> slutZ!!.toLocalDate().minusDays(1).coerceAtLeastDato(startZ!!.toLocalDate())
                else -> slutZ!!.toLocalDate()
            }
        )
    }
    var fraMin by remember { mutableStateOf(startZ?.let { it.hour * 60 + it.minute } ?: 16 * 60) }
    var tilMin by remember { mutableStateOf(slutZ?.let { it.hour * 60 + it.minute } ?: 17 * 60) }
    var personer by remember {
        mutableStateOf(
            start?.profileIds?.split(",")?.mapNotNull { it.trim().toLongOrNull() }?.toSet()
                ?: setOfNotNull(aktivProfil?.id)
        )
    }
    val skrivbare = kalendere.filter { it.kanSkrive && it.vis }
    var valgteKal by remember { mutableStateOf(skrivbare.filter { it.skriv }.map { it.id }.toSet()) }
    val kanGemme = titel.isNotBlank() && (heleDagen || !tilDato.isBefore(fraDato)) &&
        (heleDagen || tilDato.isAfter(fraDato) || tilMin > fraMin)

    Dialog(onDismissRequest = paaLuk, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.markerAktivitet().width(980.dp)) {
            Row(Modifier.padding(28.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Text(if (start == null) "Ny aftale" else "Redigér aftale", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = titel, onValueChange = { titel = it.take(80) }, label = { Text("Titel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Hele dagen", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(checked = heleDagen, onCheckedChange = { heleDagen = it })
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Fra", style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DatoKnap(fraDato, { d -> if (tilDato.isBefore(d) || tilDato == fraDato) tilDato = d; fraDato = d })
                        if (!heleDagen) TidKnap(fraMin, { m -> val varighed = tilMin - fraMin; fraMin = m; if (tilDato == fraDato) tilMin = (m + varighed).coerceAtMost(23 * 60 + 59) })
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Til", style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DatoKnap(tilDato, { tilDato = it })
                        if (!heleDagen) TidKnap(tilMin, { tilMin = it })
                    }
                }
                Spacer(Modifier.width(28.dp))
                Column(Modifier.width(380.dp).verticalScroll(rememberScrollState())) {
                    Text("Hvem gælder det?", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        profiler.forEach { p ->
                            FilterChip(
                                selected = p.id in personer,
                                onClick = { personer = if (p.id in personer) personer - p.id else personer + p.id },
                                label = { Text("${p.emoji} ${p.name}") },
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    if (start == null) {
                        Text("Skriv til Google-kalendere", style = MaterialTheme.typography.labelLarge)
                        if (skrivbare.isEmpty()) {
                            Text("Ingen – aftalen gemmes kun på tavlen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        skrivbare.forEach { k ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 44.dp)) {
                                Checkbox(checked = k.id in valgteKal, onCheckedChange = { on -> valgteKal = if (on) valgteKal + k.id else valgteKal - k.id })
                                Prik(k.farve.somFarve())
                                Spacer(Modifier.width(8.dp))
                                Text(k.navn, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    } else if (start.googleCalendarId != null) {
                        val k = kalendere.firstOrNull { it.id == start.googleCalendarId }
                        Text("Kalender: ${k?.navn ?: start.googleCalendarId}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (start != null) {
                            TextButton(onClick = {
                                vagt.kraev("Slet \"${start.title}\"") {
                                    scope.launch { container.sync.sletBegivenhed(start.localUid) }
                                    paaLuk()
                                }
                            }) { Text("Slet", color = MaterialTheme.colorScheme.error) }
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = paaLuk) { Text("Annuller") }
                        Button(enabled = kanGemme, onClick = {
                            val (s, e) = if (heleDagen) {
                                ms(fraDato, zone) to ms(maxDato(tilDato, fraDato).plusDays(1), zone)
                            } else {
                                fraDato.atTime(fraMin / 60, fraMin % 60).atZone(zone).toInstant().toEpochMilli() to
                                    tilDato.atTime(tilMin / 60, tilMin % 60).atZone(zone).toInstant().toEpochMilli()
                            }
                            val ids = personer.toList()
                            val farve = profiler.firstOrNull { it.id in personer }?.colorArgb
                            scope.launch {
                                if (start == null) {
                                    container.sync.opretBegivenhed(titel.trim(), s, e, heleDagen, ids, farve, valgteKal.toList())
                                } else {
                                    container.sync.opdaterBegivenhed(start.localUid, titel.trim(), s, e, heleDagen, ids, farve)
                                }
                            }
                            paaLuk()
                        }) { Text("Gem") }
                    }
                }
            }
        }
    }
}

private fun LocalDate.coerceAtLeastDato(min: LocalDate): LocalDate = if (isBefore(min)) min else this
private fun maxDato(a: LocalDate, b: LocalDate): LocalDate = if (a.isAfter(b)) a else b
