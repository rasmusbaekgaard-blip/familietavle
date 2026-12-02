package dk.familietavlen.ui.boernehave

import dk.familietavlen.sikkerhed.markerAktivitet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.KindergartenDateNoteEntity
import dk.familietavlen.data.KindergartenWeeklyEntity
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.data.Rolle
import dk.familietavlen.sikkerhed.LocalPinVagt
import dk.familietavlen.ui.komponenter.DatoKnap
import dk.familietavlen.ui.komponenter.LANG_DATO
import dk.familietavlen.ui.komponenter.ProfilChips
import dk.familietavlen.ui.komponenter.TomTekst
import dk.familietavlen.ui.komponenter.UGEDAGE
import dk.familietavlen.ui.komponenter.storForbogstav
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields

/** Den aktuelle uge med datoer. Grundskemaet vises, og hver dag kan ændres for sig. */
@Composable
fun BoernehaveSkaerm(container: AppContainer) {
    val profiler by container.db.profileDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val boern = profiler.filter { it.role == Rolle.BOERNEHAVEBARN }
    var valgtId by rememberSaveable { mutableStateOf<Long?>(null) }
    val barn = boern.firstOrNull { it.id == valgtId } ?: boern.firstOrNull()
    val idag = remember { LocalDate.now() }
    var mandag by remember {
        mutableStateOf((if (idag.dayOfWeek.value >= 6) idag.plusWeeks(1) else idag).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))
    }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Børnehave", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.width(28.dp))
            ProfilChips(boern, barn?.id, { valgtId = it.id }, Modifier.weight(1f))
            IconButton(onClick = { mandag = mandag.minusWeeks(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Forrige uge") }
            Text("Uge ${mandag.get(WeekFields.ISO.weekOfWeekBasedYear())}", style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { mandag = mandag.plusWeeks(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Næste uge") }
        }
        Text(
            "Ugen bygger på grundskemaet (Indstillinger → Grundskema). Tryk på en dag for at ændre netop den dag.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        if (barn == null) {
            TomTekst("Tilføj et børnehavebarn under Indstillinger → Familien.")
        } else {
            BoernehaveUge(container, barn, mandag)
        }
    }
}

@Composable
private fun BoernehaveUge(container: AppContainer, barn: ProfileEntity, mandag: LocalDate) {
    val vagt = LocalPinVagt.current
    val dao = container.db.kindergartenDao()
    val fredag = mandag.plusDays(4)
    val fast by remember(barn.id) { dao.observeWeeklyForChild(barn.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val noter by remember(barn.id, mandag) { dao.observeDateNotesBetween(barn.id, mandag.toString(), fredag.toString()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val idag = LocalDate.now()
    var redigerDato by remember { mutableStateOf<LocalDate?>(null) }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (i in 0..4) {
            val dato = mandag.plusDays(i.toLong())
            val note = noter.firstOrNull { it.date == dato.toString() }
            val tekst = note?.text ?: fast.firstOrNull { it.weekday == i + 1 }?.text.orEmpty()
            val erIdag = dato == idag
            Surface(
                onClick = { vagt.kraev("Ret børnehavedagen") { redigerDato = dato } },
                shape = MaterialTheme.shapes.large,
                color = if (erIdag) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "${UGEDAGE[i]} ${dato.dayOfMonth}/${dato.monthValue}",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (erIdag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    if (note != null) {
                        Text("Ændret denne dag", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                    Spacer(Modifier.height(12.dp))
                    if (tekst.isBlank()) TomTekst("Intet særligt") else Text(tekst, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text("Ret dagen", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    redigerDato?.let { dato ->
        val note = noter.firstOrNull { it.date == dato.toString() }
        var tekst by remember(dato) { mutableStateOf(note?.text ?: fast.firstOrNull { it.weekday == dato.dayOfWeek.value }?.text.orEmpty()) }
        AlertDialog(
            modifier = Modifier.markerAktivitet(),
            onDismissRequest = { redigerDato = null },
            title = { Text("${barn.name} – ${UGEDAGE[dato.dayOfWeek.value - 1].lowercase()} ${dato.dayOfMonth}/${dato.monthValue}") },
            text = {
                Column {
                    OutlinedTextField(
                        value = tekst,
                        onValueChange = { tekst = it.take(100) },
                        placeholder = { Text("Fx Tur – madpakke og regntøj") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Gælder kun denne dag. Grundskemaet ændres ikke.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (note != null) {
                        TextButton(onClick = {
                            scope.launch { dao.deleteDateNoteFor(barn.id, dato.toString()) }
                            redigerDato = null
                        }) { Text("Nulstil til grundskema") }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch { dao.upsertDateNote(KindergartenDateNoteEntity(childId = barn.id, date = dato.toString(), text = tekst.trim())) }
                    redigerDato = null
                }) { Text("Gem for denne dag") }
            },
            dismissButton = { TextButton(onClick = { redigerDato = null }) { Text("Annuller") } },
        )
    }
}

/** Redigering af børnehavens grundskema. Bruges fra Indstillinger → Grundskema. */
@Composable
fun GrundskemaBoernehave(container: AppContainer, barn: ProfileEntity) {
    val dao = container.db.kindergartenDao()
    val fast by remember(barn.id) { dao.observeWeeklyForChild(barn.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val idag = LocalDate.now().dayOfWeek.value
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text(
            "Teksten gentages hver uge og gemmes automatisk.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        for (dag in 1..5) {
            val gemt = fast.firstOrNull { it.weekday == dag }?.text.orEmpty()
            UgedagFelt(
                dag = dag,
                gemt = gemt,
                erIdag = dag == idag,
                paaGem = { tekst -> scope.launch { dao.upsertWeekly(KindergartenWeeklyEntity(barn.id, dag, tekst)) } },
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Tekstfelt for én ugedag, der gemmer sig selv kort efter man er holdt op med at skrive. */
@Composable
private fun UgedagFelt(dag: Int, gemt: String, erIdag: Boolean, paaGem: (String) -> Unit) {
    var tekst by remember(gemt) { mutableStateOf(gemt) }
    LaunchedEffect(tekst) {
        if (tekst != gemt) {
            delay(800)
            paaGem(tekst)
        }
    }
    OutlinedTextField(
        value = tekst,
        onValueChange = { tekst = it.take(100) },
        label = { Text(UGEDAGE[dag - 1] + if (erIdag) " (i dag)" else "") },
        placeholder = { Text("Fx legetøjsdag, tur, skovdag …") },
        modifier = Modifier.fillMaxWidth(),
    )
}
