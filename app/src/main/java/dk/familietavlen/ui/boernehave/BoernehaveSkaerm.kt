package dk.familietavlen.ui.boernehave

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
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
import java.time.LocalDate

@Composable
fun BoernehaveSkaerm(container: AppContainer) {
    val profiler by container.db.profileDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val boern = profiler.filter { it.role == Rolle.BOERNEHAVEBARN }
    var valgtId by rememberSaveable { mutableStateOf<Long?>(null) }
    val barn = boern.firstOrNull { it.id == valgtId } ?: boern.firstOrNull()

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Børnehave", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.width(28.dp))
            ProfilChips(boern, barn?.id, { valgtId = it.id })
        }
        Spacer(Modifier.height(16.dp))
        if (barn == null) {
            TomTekst("Tilføj et børnehavebarn under Indstillinger → Familien.")
        } else {
            BoernehaveIndhold(container, barn)
        }
    }
}

@Composable
private fun BoernehaveIndhold(container: AppContainer, barn: ProfileEntity) {
    val dao = container.db.kindergartenDao()
    val idag = remember { LocalDate.now() }
    val fast by remember(barn.id) { dao.observeWeeklyForChild(barn.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val noter by remember(barn.id) { dao.observeDateNotesForChild(barn.id, idag.toString()) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val vagt = LocalPinVagt.current
    var nyNote by remember { mutableStateOf(false) }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        // Fast ugeskema
        Column(Modifier.weight(1.3f).fillMaxHeight().verticalScroll(rememberScrollState())) {
            Text("Fast ugeskema", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(
                "Teksten gemmes automatisk og vises på forsiden den pågældende dag.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            for (dag in 1..5) {
                val gemt = fast.firstOrNull { it.weekday == dag }?.text.orEmpty()
                UgedagFelt(
                    dag = dag,
                    gemt = gemt,
                    erIdag = dag == idag.dayOfWeek.value,
                    paaGem = { tekst -> scope.launch { dao.upsertWeekly(KindergartenWeeklyEntity(barn.id, dag, tekst)) } },
                )
                Spacer(Modifier.height(12.dp))
            }
        }

        // Enkeltnoter til datoer
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Særlige dage", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = { nyNote = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Tilføj")
                }
            }
            Text(
                "En note til en bestemt dato erstatter den faste tekst den dag.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (noter.isEmpty()) TomTekst("Ingen særlige dage")
                noter.forEach { n ->
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    LocalDate.parse(n.date).format(LANG_DATO).storForbogstav(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(n.text, style = MaterialTheme.typography.bodyLarge)
                            }
                            IconButton(onClick = {
                                vagt.kraev("Slet note") { scope.launch { dao.deleteDateNote(n) } }
                            }) { Icon(Icons.Filled.Delete, contentDescription = "Slet") }
                        }
                    }
                }
            }
        }
    }

    if (nyNote) {
        var dato by remember { mutableStateOf(idag.plusDays(1)) }
        var tekst by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { nyNote = false },
            title = { Text("Særlig dag") },
            text = {
                Column {
                    DatoKnap(dato, { dato = it })
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tekst,
                        onValueChange = { tekst = it.take(100) },
                        placeholder = { Text("Fx Fotograf – pænt tøj") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(enabled = tekst.isNotBlank(), onClick = {
                    scope.launch {
                        dao.upsertDateNote(KindergartenDateNoteEntity(childId = barn.id, date = dato.toString(), text = tekst.trim()))
                    }
                    nyNote = false
                }) { Text("Gem") }
            },
            dismissButton = { TextButton(onClick = { nyNote = false }) { Text("Annuller") } },
        )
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
