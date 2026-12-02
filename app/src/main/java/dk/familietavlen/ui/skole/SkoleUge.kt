package dk.familietavlen.ui.skole

import dk.familietavlen.sikkerhed.markerAktivitet
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.data.Rolle
import dk.familietavlen.data.SchoolDateOverrideEntity
import dk.familietavlen.data.SchoolLessonEntity
import dk.familietavlen.data.Skema
import dk.familietavlen.ui.komponenter.ProfilChips
import dk.familietavlen.ui.komponenter.TomTekst
import dk.familietavlen.ui.komponenter.UGEDAGE
import dk.familietavlen.ui.komponenter.minutterTilTekst
import dk.familietavlen.ui.tema.somFarve
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields

/** Den aktuelle uge med datoer. Grundskemaet vises, og hver dag kan ændres for sig. */
@Composable
fun SkoleSkaerm(container: AppContainer) {
    val profiler by container.db.profileDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val boern = profiler.filter { it.role == Rolle.SKOLEBARN }
    var valgtId by rememberSaveable { mutableStateOf<Long?>(null) }
    val barn = boern.firstOrNull { it.id == valgtId } ?: boern.firstOrNull()
    val idag = remember { LocalDate.now() }
    // I weekenden vises næste uge.
    var mandag by remember {
        mutableStateOf(
            (if (idag.dayOfWeek.value >= 6) idag.plusWeeks(1) else idag).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        )
    }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Skoleskema", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.width(28.dp))
            ProfilChips(boern, barn?.id, { valgtId = it.id }, Modifier.weight(1f))
            IconButton(onClick = { mandag = mandag.minusWeeks(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Forrige uge") }
            Text("Uge ${mandag.get(WeekFields.ISO.weekOfWeekBasedYear())}", style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { mandag = mandag.plusWeeks(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Næste uge") }
        }
        Text(
            "Ugen bygger på grundskemaet (Indstillinger → Grundskema). Tryk \"Ret dagen\" for at ændre en enkelt dag.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        if (barn == null) {
            TomTekst("Tilføj et skolebarn under Indstillinger → Familien.")
        } else {
            SkoleUge(container, barn, mandag)
        }
    }
}

@Composable
private fun SkoleUge(container: AppContainer, barn: ProfileEntity, mandag: LocalDate) {
    val vagt = dk.familietavlen.sikkerhed.LocalPinVagt.current
    val dao = container.db.schoolDao()
    val fredag = mandag.plusDays(4)
    val grund by remember(barn.id) { dao.observeLessonsForChild(barn.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val grundHusk by remember(barn.id) { dao.observeDayNotesForChild(barn.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val aendringer by remember(barn.id, mandag) { dao.observeOverridesBetween(barn.id, mandag.toString(), fredag.toString()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val idag = LocalDate.now()
    var redigerDato by remember { mutableStateOf<LocalDate?>(null) }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (i in 0..4) {
            val dato = mandag.plusDays(i.toLong())
            val ugedag = i + 1
            val aendring = aendringer.firstOrNull { it.date == dato.toString() }
            val timer = Skema.timerForDag(barn.id, ugedag, grund, aendring)
            val husk = Skema.huskForDag(barn.id, ugedag, grundHusk, aendring)
            val erIdag = dato == idag
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (erIdag) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        "${UGEDAGE[i]} ${dato.dayOfMonth}/${dato.monthValue}",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (erIdag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (aendring != null) {
                        Text(
                            if (aendring.fri) "Fri – ingen skole" else "Ændret denne dag",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    if (husk != null) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Husk: $husk",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (timer.isEmpty()) TomTekst(if (aendring?.fri == true) "Fri" else "Ingen timer")
                        timer.forEach { t -> TimeKort(t) }
                    }
                    OutlinedButton(onClick = { vagt.kraev("Ret skoleskemaet") { redigerDato = dato } }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ret dagen")
                    }
                }
            }
        }
    }

    redigerDato?.let { dato ->
        val ugedag = dato.dayOfWeek.value
        val aendring = aendringer.firstOrNull { it.date == dato.toString() }
        DagSkemaDialog(
            container = container,
            barn = barn,
            dato = dato,
            startTimer = Skema.timerForDag(barn.id, ugedag, grund, aendring.takeIf { it?.fri != true }),
            startHusk = Skema.huskForDag(barn.id, ugedag, grundHusk, aendring).orEmpty(),
            startFri = aendring?.fri ?: false,
            erAendret = aendring != null,
            paaLuk = { redigerDato = null },
        )
    }
}

@Composable
private fun TimeKort(t: SchoolLessonEntity) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(t.colorArgb.somFarve().copy(alpha = 0.16f), RoundedCornerShape(10.dp))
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

/** Ret skemaet for én bestemt dato. Grundskemaet røres ikke. */
@Composable
private fun DagSkemaDialog(
    container: AppContainer,
    barn: ProfileEntity,
    dato: LocalDate,
    startTimer: List<SchoolLessonEntity>,
    startHusk: String,
    startFri: Boolean,
    erAendret: Boolean,
    paaLuk: () -> Unit,
) {
    val dao = container.db.schoolDao()
    val scope = rememberCoroutineScope()
    val ugedag = dato.dayOfWeek.value
    var timer by remember { mutableStateOf(startTimer.mapIndexed { i, t -> t.copy(id = -(i + 1).toLong()) }) }
    var husk by remember { mutableStateOf(startHusk) }
    var fri by remember { mutableStateOf(startFri) }
    var redigerer by remember { mutableStateOf<SchoolLessonEntity?>(null) }
    var ny by remember { mutableStateOf(false) }
    var naesteId by remember { mutableStateOf(-1000L) }

    Dialog(onDismissRequest = paaLuk, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.markerAktivitet().width(860.dp)) {
            Row(Modifier.padding(28.dp)) {
                Column(Modifier.weight(1f).heightIn(max = 560.dp)) {
                    Text("${barn.name} – ${UGEDAGE[ugedag - 1].lowercase()} ${dato.dayOfMonth}/${dato.monthValue}", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Ændringerne gælder kun denne dag.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    if (fri) {
                        TomTekst("Fri – ingen skole denne dag")
                    } else {
                        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (timer.isEmpty()) TomTekst("Ingen timer")
                            timer.sortedBy { it.startMinutes }.forEach { t ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.weight(1f).clickable { redigerer = t }) { TimeKort(t) }
                                    IconButton(onClick = { timer = timer.filter { it.id != t.id } }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Fjern ${t.subject}")
                                    }
                                }
                            }
                        }
                        TextButton(onClick = { ny = true }) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Tilføj time")
                        }
                    }
                }
                Spacer(Modifier.width(24.dp))
                Column(Modifier.width(320.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Fri denne dag", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(checked = fri, onCheckedChange = { fri = it })
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = husk,
                        onValueChange = { husk = it.take(60) },
                        label = { Text("Husk") },
                        placeholder = { Text("Fx madpakke og regntøj") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(24.dp))
                    if (erAendret) {
                        TextButton(onClick = {
                            scope.launch { dao.deleteOverride(barn.id, dato.toString()) }
                            paaLuk()
                        }) { Text("Nulstil til grundskema") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                        TextButton(onClick = paaLuk) { Text("Annuller") }
                        Button(onClick = {
                            scope.launch {
                                dao.upsertOverride(
                                    SchoolDateOverrideEntity(
                                        childId = barn.id,
                                        date = dato.toString(),
                                        lessonsJson = Skema.tilJson(if (fri) emptyList() else timer),
                                        husk = husk.trim().ifBlank { null },
                                        fri = fri,
                                    )
                                )
                            }
                            paaLuk()
                        }) { Text("Gem dagen") }
                    }
                }
            }
        }
    }

    val aaben = redigerer
    if (aaben != null || ny) {
        val sidste = timer.maxOfOrNull { it.endMinutes }
        TimeDialog(
            start = aaben,
            dag = ugedag,
            foreslaaetStart = aaben?.startMinutes ?: (sidste?.plus(5) ?: (8 * 60)),
            paaLuk = { redigerer = null; ny = false },
            paaGem = { t, _ ->
                if (aaben != null) {
                    timer = timer.map { if (it.id == aaben.id) t.copy(id = aaben.id, childId = barn.id, weekday = ugedag) else it }
                } else {
                    timer = timer + t.copy(id = naesteId, childId = barn.id, weekday = ugedag)
                    naesteId -= 1
                }
                redigerer = null; ny = false
            },
            paaSlet = aaben?.let { a -> { timer = timer.filter { it.id != a.id }; redigerer = null } },
            visDage = false,
        )
    }
}
