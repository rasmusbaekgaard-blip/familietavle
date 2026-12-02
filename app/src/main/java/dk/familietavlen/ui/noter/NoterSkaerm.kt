package dk.familietavlen.ui.noter

import dk.familietavlen.sikkerhed.markerAktivitet
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.data.StickyNoteEntity
import dk.familietavlen.data.TodoEntity
import dk.familietavlen.sikkerhed.LocalPinVagt
import dk.familietavlen.ui.komponenter.DatoKnap
import dk.familietavlen.ui.komponenter.FarveVaelger
import dk.familietavlen.ui.komponenter.TidKnap
import androidx.compose.material.icons.filled.Alarm
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import dk.familietavlen.ui.komponenter.TomTekst
import dk.familietavlen.ui.tema.Tavle
import dk.familietavlen.ui.tema.somFarve
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoterSkaerm(container: AppContainer, aktivProfil: ProfileEntity?) {
    val dao = container.db.noteDao()
    val noter by dao.observeNotes().collectAsStateWithLifecycle(initialValue = emptyList())
    val huskeliste by dao.observeAllTodos().collectAsStateWithLifecycle(initialValue = emptyList())
    val profiler by container.db.profileDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val vagt = LocalPinVagt.current

    var redigerer by remember { mutableStateOf<StickyNoteEntity?>(null) }
    var nyNote by remember { mutableStateOf(false) }

    Row(Modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        // ---------- Sticky notes ----------
        Column(Modifier.weight(1.6f).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sticky notes", style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = { nyNote = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Ny note")
                }
            }
            Text(
                "Tryk på en note for at redigere den. Huset viser, om noten står på forsiden.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (noter.isEmpty()) TomTekst("Ingen noter endnu")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    noter.forEach { n ->
                        val forfatter = profiler.firstOrNull { it.id == n.authorProfileId }
                        Surface(
                            color = n.colorArgb.somFarve(),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.width(260.dp).heightIn(min = 180.dp).clickable { redigerer = n },
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Text(
                                        n.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color(0xFF1C1C1C),
                                        maxLines = 6,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { scope.launch { dao.upsertNote(n.copy(showOnHome = !n.showOnHome)) } },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            if (n.showOnHome) Icons.Filled.Home else Icons.Outlined.Home,
                                            contentDescription = if (n.showOnHome) "Fjern fra forsiden" else "Vis på forsiden",
                                            tint = Color(0xFF1C1C1C).copy(alpha = if (n.showOnHome) 0.9f else 0.35f),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                n.alarmAt?.let { at ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Alarm, contentDescription = "Alarm", tint = Color(0xFF1C1C1C), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            alarmTekst(at) + if (n.sletEfterAlarm) " · slettes bagefter" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF1C1C1C),
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                }
                                if (forfatter != null) {
                                    Text("${forfatter.emoji} ${forfatter.name}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF3A3A3A))
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---------- Huskeliste ----------
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Text("Huskeliste", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(12.dp))
            var ny by remember { mutableStateOf("") }
            fun tilfoej() {
                val tekst = ny.trim()
                if (tekst.isNotEmpty()) {
                    scope.launch { dao.upsertTodo(TodoEntity(text = tekst, addedByProfileId = aktivProfil?.id, createdAt = System.currentTimeMillis())) }
                    ny = ""
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = ny,
                    onValueChange = { ny = it.take(80) },
                    placeholder = { Text("Tilføj punkt …") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { tilfoej() }),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(onClick = { tilfoej() }, enabled = ny.isNotBlank()) { Text("Tilføj") }
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (huskeliste.isEmpty()) TomTekst("Huskelisten er tom")
                huskeliste.forEach { t ->
                    val forfatter = profiler.firstOrNull { it.id == t.addedByProfileId }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Checkbox(checked = t.done, onCheckedChange = { faerdig ->
                            scope.launch { dao.upsertTodo(t.copy(done = faerdig, doneAt = if (faerdig) System.currentTimeMillis() else null)) }
                        })
                        Text(
                            t.text,
                            style = MaterialTheme.typography.bodyLarge,
                            textDecoration = if (t.done) TextDecoration.LineThrough else null,
                            color = if (t.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (forfatter != null) Text(forfatter.emoji, fontSize = 20.sp)
                        IconButton(onClick = { vagt.kraev("Slet \"${t.text}\"") { scope.launch { dao.deleteTodo(t) } } }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Slet")
                        }
                    }
                }
            }
            if (huskeliste.any { it.done }) {
                TextButton(onClick = { vagt.kraev("Ryd færdige punkter") { scope.launch { dao.deleteDoneTodos() } } }) {
                    Text("Ryd færdige punkter")
                }
            }
        }
    }

    val aaben = redigerer
    if (aaben != null || nyNote) {
        NoteDialog(
            start = aaben,
            paaLuk = { redigerer = null; nyNote = false },
            paaGem = { tekst, farve, forside, alarm, slet ->
                scope.launch {
                    if (aaben != null) {
                        dao.upsertNote(aaben.copy(text = tekst, colorArgb = farve, showOnHome = forside, alarmAt = alarm, sletEfterAlarm = slet))
                    } else {
                        dao.upsertNote(
                            StickyNoteEntity(
                                text = tekst, colorArgb = farve, authorProfileId = aktivProfil?.id,
                                showOnHome = forside, createdAt = System.currentTimeMillis(),
                                alarmAt = alarm, sletEfterAlarm = slet,
                            )
                        )
                    }
                }
                redigerer = null; nyNote = false
            },
            paaSlet = aaben?.let { n ->
                {
                    vagt.kraev("Slet note") {
                        scope.launch { dao.deleteNote(n) }
                        redigerer = null
                    }
                }
            },
        )
    }
}

@Composable
private fun NoteDialog(
    start: StickyNoteEntity?,
    paaLuk: () -> Unit,
    paaGem: (String, Long, Boolean, Long?, Boolean) -> Unit,
    paaSlet: (() -> Unit)?,
) {
    var tekst by remember { mutableStateOf(start?.text ?: "") }
    var farve by remember { mutableStateOf(start?.colorArgb ?: Tavle.noteFarver.first()) }
    var forside by remember { mutableStateOf(start?.showOnHome ?: true) }
    // Alarm er slået fra som standard.
    val startAlarm = start?.alarmAt?.let { LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(it), ZoneId.systemDefault()) }
        ?: LocalDateTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0)
    var alarmTil by remember { mutableStateOf(start?.alarmAt != null) }
    var alarmDato by remember { mutableStateOf(startAlarm.toLocalDate()) }
    var alarmMinut by remember { mutableStateOf(startAlarm.hour * 60 + startAlarm.minute) }
    var sletEfter by remember { mutableStateOf(start?.sletEfterAlarm ?: false) }
    val alarmMs = alarmDato.atTime(alarmMinut / 60, alarmMinut % 60).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val alarmPasseret = alarmTil && alarmMs <= System.currentTimeMillis()

    AlertDialog(
        modifier = Modifier.markerAktivitet(),
        onDismissRequest = paaLuk,
        title = { Text(if (start == null) "Ny sticky note" else "Redigér note") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = tekst,
                    onValueChange = { tekst = it.take(200) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                FarveVaelger(Tavle.noteFarver, farve, { farve = it })
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Vis på forsiden", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(checked = forside, onCheckedChange = { forside = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Alarm, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Alarm", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(
                        checked = alarmTil,
                        onCheckedChange = { alarmTil = it },
                        modifier = Modifier.testTag("note_alarm"),
                    )
                }
                if (alarmTil) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DatoKnap(alarmDato, { alarmDato = it })
                        TidKnap(alarmMinut, { alarmMinut = it })
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { sletEfter = !sletEfter },
                    ) {
                        Checkbox(checked = sletEfter, onCheckedChange = { sletEfter = it }, modifier = Modifier.testTag("note_slet_efter"))
                        Text("Slet efter alarm", style = MaterialTheme.typography.bodyLarge)
                    }
                    Text(
                        if (alarmPasseret) "Tidspunktet er allerede passeret – vælg et senere."
                        else "Alarmen ringer her på tavlen, til den afvises (højst 2 minutter).",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (alarmPasseret) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Row {
                if (paaSlet != null) TextButton(onClick = paaSlet) { Text("Slet", color = MaterialTheme.colorScheme.error) }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = paaLuk) { Text("Annuller") }
                Button(
                    onClick = { paaGem(tekst.trim(), farve, forside, if (alarmTil) alarmMs else null, alarmTil && sletEfter) },
                    enabled = tekst.isNotBlank() && !alarmPasseret,
                ) { Text("Gem") }
            }
        },
    )
}
