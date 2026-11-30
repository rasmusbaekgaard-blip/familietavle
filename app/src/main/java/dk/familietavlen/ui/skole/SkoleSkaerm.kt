package dk.familietavlen.ui.skole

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.data.Rolle
import dk.familietavlen.data.SchoolDayNoteEntity
import dk.familietavlen.data.SchoolLessonEntity
import dk.familietavlen.sikkerhed.LocalPinVagt
import dk.familietavlen.ui.komponenter.FarveVaelger
import dk.familietavlen.ui.komponenter.ProfilChips
import dk.familietavlen.ui.komponenter.TidKnap
import dk.familietavlen.ui.komponenter.TomTekst
import dk.familietavlen.ui.komponenter.UGEDAGE
import dk.familietavlen.ui.komponenter.minutterTilTekst
import dk.familietavlen.ui.tema.somFarve
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Fag med standardfarve. */
val FAG: List<Pair<String, Long>> = listOf(
    "Dansk" to 0xFF8AB6F0, "Matematik" to 0xFFF08A7E, "Engelsk" to 0xFFC9A0F0, "Tysk" to 0xFFB39DDB,
    "Natur/teknologi" to 0xFF7BC8A4, "Biologi" to 0xFF81C784, "Geografi" to 0xFF4DB6AC, "Fysik/kemi" to 0xFF64B5F6,
    "Historie" to 0xFFD7A86E, "Kristendom" to 0xFFF2C14E, "Samfundsfag" to 0xFFFFB74D, "Idræt" to 0xFFF5A65B,
    "Musik" to 0xFFF29AC8, "Billedkunst" to 0xFF6FD3D9, "Håndværk og design" to 0xFFA1887F, "Madkundskab" to 0xFFE57373,
    "Klassens tid" to 0xFF90A4AE, "Understøttende" to 0xFFB0BEC5, "Valgfag" to 0xFFAED581,
)

val FAG_FARVER: List<Long> = FAG.map { it.second }.distinct()

@Composable
fun SkoleSkaerm(container: AppContainer) {
    val profiler by container.db.profileDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val boern = profiler.filter { it.role == Rolle.SKOLEBARN }
    var valgtId by rememberSaveable { mutableStateOf<Long?>(null) }
    val barn = boern.firstOrNull { it.id == valgtId } ?: boern.firstOrNull()

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Skoleskema", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.width(28.dp))
            ProfilChips(boern, barn?.id, { valgtId = it.id })
        }
        Spacer(Modifier.height(16.dp))
        if (barn == null) {
            TomTekst("Tilføj et skolebarn under Indstillinger → Familien.")
        } else {
            SkemaUge(container, barn)
        }
    }
}

@Composable
private fun SkemaUge(container: AppContainer, barn: ProfileEntity) {
    val dao = container.db.schoolDao()
    val timer by remember(barn.id) { dao.observeLessonsForChild(barn.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val husk by remember(barn.id) { dao.observeDayNotesForChild(barn.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val vagt = LocalPinVagt.current
    val idag = LocalDate.now().dayOfWeek.value

    var redigerer by remember { mutableStateOf<SchoolLessonEntity?>(null) }
    var nyTimeDag by remember { mutableStateOf<Int?>(null) }
    var huskDag by remember { mutableStateOf<Int?>(null) }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (dag in 1..5) {
            val dagensTimer = timer.filter { it.weekday == dag }
            val dagensHusk = husk.firstOrNull { it.weekday == dag }?.text.orEmpty()
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (dag == idag) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        UGEDAGE[dag - 1],
                        style = MaterialTheme.typography.titleLarge,
                        color = if (dag == idag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    // Husk-feltet
                    Surface(
                        color = if (dagensHusk.isBlank()) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().clickable { huskDag = dag },
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (dagensHusk.isBlank()) "Husk …" else "Husk: $dagensHusk",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (dagensHusk.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Icons.Filled.Edit, contentDescription = "Redigér husk", modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        dagensTimer.forEach { t ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(t.colorArgb.somFarve().copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                    .clickable { redigerer = t }
                                    .padding(8.dp),
                            ) {
                                Box(Modifier.size(width = 6.dp, height = 40.dp).background(t.colorArgb.somFarve(), RoundedCornerShape(3.dp)))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "${minutterTilTekst(t.startMinutes)}–${minutterTilTekst(t.endMinutes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(t.subject, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        if (dagensTimer.isEmpty()) TomTekst("Ingen timer")
                    }
                    TextButton(onClick = { nyTimeDag = dag }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Tilføj time")
                    }
                }
            }
        }
    }

    // ---------- Dialoger ----------
    val aabenTime = redigerer
    if (aabenTime != null || nyTimeDag != null) {
        val dag = aabenTime?.weekday ?: nyTimeDag ?: 1
        val sidste = timer.filter { it.weekday == dag }.maxOfOrNull { it.endMinutes }
        val start = aabenTime?.startMinutes ?: (sidste?.plus(5) ?: (8 * 60))
        TimeDialog(
            start = aabenTime,
            dag = dag,
            foreslaaetStart = start,
            paaLuk = { redigerer = null; nyTimeDag = null },
            paaGem = { ny, dage ->
                scope.launch {
                    if (ny.id != 0L) {
                        dao.upsertLesson(ny)
                    } else {
                        dage.forEach { d -> dao.upsertLesson(ny.copy(childId = barn.id, weekday = d)) }
                    }
                }
                redigerer = null; nyTimeDag = null
            },
            paaSlet = aabenTime?.let { t ->
                {
                    vagt.kraev("Slet ${t.subject}") {
                        scope.launch { dao.deleteLesson(t) }
                        redigerer = null
                    }
                }
            },
        )
    }

    huskDag?.let { dag ->
        var tekst by remember(dag) { mutableStateOf(husk.firstOrNull { it.weekday == dag }?.text.orEmpty()) }
        AlertDialog(
            onDismissRequest = { huskDag = null },
            title = { Text("Husk – ${UGEDAGE[dag - 1].lowercase()}") },
            text = {
                Column {
                    OutlinedTextField(
                        value = tekst,
                        onValueChange = { tekst = it.take(60) },
                        placeholder = { Text("Fx idrætstøj og håndklæde") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Vises på forsiden hver ${UGEDAGE[dag - 1].lowercase()}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch { dao.upsertDayNote(SchoolDayNoteEntity(barn.id, dag, tekst.trim())) }
                    huskDag = null
                }) { Text("Gem") }
            },
            dismissButton = { TextButton(onClick = { huskDag = null }) { Text("Annuller") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimeDialog(
    start: SchoolLessonEntity?,
    dag: Int,
    foreslaaetStart: Int,
    paaLuk: () -> Unit,
    paaGem: (SchoolLessonEntity, Set<Int>) -> Unit,
    paaSlet: (() -> Unit)?,
) {
    var fag by remember { mutableStateOf(start?.subject ?: "") }
    var fra by remember { mutableStateOf(start?.startMinutes ?: foreslaaetStart) }
    var til by remember { mutableStateOf(start?.endMinutes ?: (foreslaaetStart + 45)) }
    var farve by remember { mutableStateOf(start?.colorArgb ?: FAG.first().second) }
    var dage by remember { mutableStateOf(setOf(dag)) }

    Dialog(onDismissRequest = paaLuk, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.width(900.dp)) {
            Row(Modifier.padding(28.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Text(if (start == null) "Ny time" else "Redigér time", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = fag,
                        onValueChange = { fag = it.take(30) },
                        label = { Text("Fag") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FAG.forEach { (navn, f) ->
                            FilterChip(selected = fag == navn, onClick = { fag = navn; farve = f }, label = { Text(navn) })
                        }
                    }
                }
                Spacer(Modifier.width(24.dp))
                Column(Modifier.width(330.dp)) {
                    Text("Tid", style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TidKnap(fra, { ny -> val varighed = til - fra; fra = ny; til = (ny + varighed).coerceAtMost(23 * 60 + 59) })
                        Text("  –  ")
                        TidKnap(til, { til = it })
                    }
                    if (start == null) {
                        Spacer(Modifier.height(12.dp))
                        Text("Dage", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..5).forEach { d ->
                                FilterChip(
                                    selected = d in dage,
                                    onClick = { dage = if (d in dage && dage.size > 1) dage - d else dage + d },
                                    label = { Text(UGEDAGE[d - 1].take(3)) },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Farve", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FarveVaelger(FAG_FARVER, farve, { farve = it }, stoerrelse = 36)
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (paaSlet != null) TextButton(onClick = paaSlet) { Text("Slet", color = MaterialTheme.colorScheme.error) }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = paaLuk) { Text("Annuller") }
                        Button(
                            enabled = fag.isNotBlank() && til > fra,
                            onClick = {
                                paaGem(
                                    SchoolLessonEntity(
                                        id = start?.id ?: 0,
                                        childId = start?.childId ?: 0,
                                        weekday = start?.weekday ?: dag,
                                        startMinutes = fra,
                                        endMinutes = til,
                                        subject = fag.trim(),
                                        colorArgb = farve,
                                    ),
                                    dage,
                                )
                            },
                        ) { Text("Gem") }
                    }
                }
            }
        }
    }
}

@Suppress("unused")
private val tomFlow = flowOf(emptyList<SchoolLessonEntity>())
