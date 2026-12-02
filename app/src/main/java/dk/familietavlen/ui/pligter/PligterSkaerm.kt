package dk.familietavlen.ui.pligter

import dk.familietavlen.sikkerhed.markerAktivitet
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.ChoreEntity
import dk.familietavlen.data.Gentagelse
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.data.Rolle
import dk.familietavlen.data.StarAdjustmentEntity
import dk.familietavlen.sikkerhed.LocalPinVagt
import dk.familietavlen.ui.komponenter.AntalVaelger
import dk.familietavlen.ui.komponenter.BekraeftDialog
import dk.familietavlen.ui.komponenter.DatoKnap
import dk.familietavlen.ui.komponenter.EmojiVaelger
import dk.familietavlen.ui.komponenter.KORT_DATO
import dk.familietavlen.ui.komponenter.ProfilAvatar
import dk.familietavlen.ui.komponenter.TomTekst
import dk.familietavlen.ui.komponenter.UGEDAGE_KORT
import dk.familietavlen.ui.komponenter.storForbogstav
import dk.familietavlen.ui.tema.somFarve
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields

val PLIGT_IKONER = listOf(
    "🛏️", "🪥", "🍽️", "🧺", "🧸", "🗑️", "🐶", "🐱", "🌱", "📚",
    "🎒", "👕", "🧹", "🚿", "🥦", "🧽", "🚲", "✏️", "🎹", "🏃",
)

fun beskrivGentagelse(p: ChoreEntity): String = when (p.recurrence) {
    Gentagelse.DAGLIG -> "Hver dag"
    Gentagelse.UGEDAGE -> (0..6).filter { (p.weekdaysMask shr it) and 1 == 1 }.joinToString(", ") { UGEDAGE_KORT[it] }
    Gentagelse.EN_GANG -> p.oneTimeDate?.let { LocalDate.parse(it).format(KORT_DATO).storForbogstav() } ?: "Én gang"
    else -> ""
}

@Composable
fun PligterSkaerm(container: AppContainer) {
    val dao = container.db.choreDao()
    val profiler by container.db.profileDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val boern = profiler.filter { it.role != Rolle.VOKSEN }
    var mandag by remember { mutableStateOf(LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))) }
    val soendag = mandag.plusDays(6)
    val pligter by dao.observeActive().collectAsStateWithLifecycle(initialValue = emptyList())
    val udfoert by remember(mandag) { dao.observeCompletionsBetween(mandag.toString(), soendag.toString()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val justeringer by remember(mandag) { dao.observeAdjustmentsBetween(mandag.toString(), soendag.toString()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val vagt = LocalPinVagt.current

    var redigerer by remember { mutableStateOf<ChoreEntity?>(null) }
    var nyTil by remember { mutableStateOf<ProfileEntity?>(null) }
    var nulstil by remember { mutableStateOf<Pair<ProfileEntity, Int>?>(null) }

    fun juster(barn: ProfileEntity, delta: Int, grund: String) {
        vagt.kraev(if (delta > 0) "Giv stjerne til ${barn.name}" else "Fjern stjerne fra ${barn.name}") {
            scope.launch {
                val dato = if (LocalDate.now() in mandag..soendag) LocalDate.now() else mandag
                dao.insertAdjustment(StarAdjustmentEntity(childId = barn.id, delta = delta, date = dato.toString(), reason = grund))
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pligter og stjerner", style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
            IconButton(onClick = { mandag = mandag.minusWeeks(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Forrige uge") }
            Text("Uge ${mandag.get(WeekFields.ISO.weekOfWeekBasedYear())}", style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { mandag = mandag.plusWeeks(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Næste uge") }
        }
        Spacer(Modifier.height(12.dp))
        if (boern.isEmpty()) {
            TomTekst("Tilføj børn under Indstillinger → Familien.")
        }
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            boern.forEach { barn ->
                val barnetsPligter = pligter.filter { it.childId == barn.id }
                val barnetsUdfoert = udfoert.filter { it.childId == barn.id }
                val total = barnetsUdfoert.sumOf { it.stars } + justeringer.filter { it.childId == barn.id }.sumOf { it.delta }
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProfilAvatar(barn, 48.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(barn.name, style = MaterialTheme.typography.headlineSmall, color = barn.colorArgb.somFarve(), modifier = Modifier.weight(1f))
                            Text("⭐ $total", style = MaterialTheme.typography.headlineMedium)
                        }
                        Spacer(Modifier.height(12.dp))
                        // Stjerner pr. dag
                        Row(Modifier.fillMaxWidth()) {
                            (0..6).forEach { i ->
                                val dato = mandag.plusDays(i.toLong()).toString()
                                val antal = barnetsUdfoert.filter { it.date == dato }.sumOf { it.stars }
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(UGEDAGE_KORT[i], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(if (antal > 0) "$antal" else "·", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { juster(barn, 1, "Ekstra stjerne") }) { Text("+ ⭐") }
                            OutlinedButton(onClick = { juster(barn, -1, "Stjerne fjernet") }, enabled = total > 0) { Text("– ⭐") }
                            TextButton(onClick = { nulstil = barn to total }, enabled = total != 0) { Text("Nulstil") }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("Pligter", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        if (barnetsPligter.isEmpty()) TomTekst("Ingen pligter endnu")
                        barnetsPligter.forEach { p ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vagt.kraev("Redigér pligt") { redigerer = p } }
                                    .padding(vertical = 8.dp),
                            ) {
                                Text(p.icon, fontSize = 28.sp, modifier = Modifier.width(44.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(p.title, style = MaterialTheme.typography.bodyLarge)
                                    Text(beskrivGentagelse(p), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("⭐".repeat(p.stars), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        FilledTonalButton(onClick = { vagt.kraev("Ny pligt til ${barn.name}") { nyTil = barn } }) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Ny pligt")
                        }
                    }
                }
            }
        }
    }

    val aaben = redigerer
    val nyBarn = nyTil
    if (aaben != null || nyBarn != null) {
        PligtDialog(
            start = aaben,
            barnId = aaben?.childId ?: nyBarn!!.id,
            paaLuk = { redigerer = null; nyTil = null },
            paaGem = { p ->
                scope.launch { dao.upsertChore(p) }
                redigerer = null; nyTil = null
            },
            paaSlet = aaben?.let { p ->
                {
                    scope.launch {
                        dao.deleteCompletionsForChore(p.id)
                        dao.deleteChore(p)
                    }
                    redigerer = null
                }
            },
        )
    }

    nulstil?.let { (barn, total) ->
        BekraeftDialog(
            titel = "Nulstil ${barn.name}s stjerner?",
            tekst = "Ugens $total stjerner sættes til 0.",
            knap = "Nulstil",
            paaJa = {
                nulstil = null
                vagt.kraev("Nulstil stjerner") {
                    scope.launch {
                        dao.insertAdjustment(StarAdjustmentEntity(childId = barn.id, delta = -total, date = mandag.toString(), reason = "Nulstillet"))
                    }
                }
            },
            paaNej = { nulstil = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PligtDialog(
    start: ChoreEntity?,
    barnId: Long,
    paaLuk: () -> Unit,
    paaGem: (ChoreEntity) -> Unit,
    paaSlet: (() -> Unit)?,
) {
    var titel by remember { mutableStateOf(start?.title ?: "") }
    var ikon by remember { mutableStateOf(start?.icon ?: PLIGT_IKONER.first()) }
    var gentagelse by remember { mutableStateOf(start?.recurrence ?: Gentagelse.DAGLIG) }
    var maske by remember { mutableStateOf(start?.weekdaysMask ?: 0b0011111) }
    var dato by remember { mutableStateOf(start?.oneTimeDate?.let { LocalDate.parse(it) } ?: LocalDate.now()) }
    var stjerner by remember { mutableStateOf(start?.stars ?: 1) }

    Dialog(onDismissRequest = paaLuk, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.markerAktivitet().widthIn(max = 920.dp)) {
            Row(Modifier.padding(28.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Text(if (start == null) "Ny pligt" else "Redigér pligt", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = titel,
                        onValueChange = { titel = it.take(30) },
                        label = { Text("Pligt") },
                        placeholder = { Text("Fx Red seng") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Hvornår", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(Gentagelse.DAGLIG to "Hver dag", Gentagelse.UGEDAGE to "Bestemte dage", Gentagelse.EN_GANG to "Én gang").forEach { (k, navn) ->
                            FilterChip(selected = gentagelse == k, onClick = { gentagelse = k }, label = { Text(navn) })
                        }
                    }
                    if (gentagelse == Gentagelse.UGEDAGE) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (0..6).forEach { i ->
                                val valgt = (maske shr i) and 1 == 1
                                FilterChip(selected = valgt, onClick = { maske = maske xor (1 shl i) }, label = { Text(UGEDAGE_KORT[i]) })
                            }
                        }
                    }
                    if (gentagelse == Gentagelse.EN_GANG) {
                        Spacer(Modifier.height(6.dp))
                        DatoKnap(dato, { dato = it })
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Stjerner for pligten", style = MaterialTheme.typography.labelLarge)
                    AntalVaelger(stjerner, 1, 5, { stjerner = it }, "⭐")
                }
                Spacer(Modifier.width(24.dp))
                Column(Modifier.width(340.dp)) {
                    Text("Ikon", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    EmojiVaelger(PLIGT_IKONER, ikon, { ikon = it })
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (paaSlet != null) TextButton(onClick = paaSlet) { Text("Slet", color = MaterialTheme.colorScheme.error) }
                        Box(Modifier.weight(1f))
                        TextButton(onClick = paaLuk) { Text("Annuller") }
                        Button(
                            enabled = titel.isNotBlank() && (gentagelse != Gentagelse.UGEDAGE || maske != 0),
                            onClick = {
                                paaGem(
                                    ChoreEntity(
                                        id = start?.id ?: 0,
                                        childId = barnId,
                                        title = titel.trim(),
                                        icon = ikon,
                                        recurrence = gentagelse,
                                        weekdaysMask = maske,
                                        oneTimeDate = if (gentagelse == Gentagelse.EN_GANG) dato.toString() else null,
                                        stars = stjerner,
                                    )
                                )
                            },
                        ) { Text("Gem") }
                    }
                }
            }
        }
    }
}
