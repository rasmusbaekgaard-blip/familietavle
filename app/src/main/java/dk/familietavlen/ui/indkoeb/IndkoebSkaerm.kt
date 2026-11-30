package dk.familietavlen.ui.indkoeb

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.Indkoeb
import dk.familietavlen.data.ItemHistoryEntity
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.data.QuickItemEntity
import dk.familietavlen.data.ShoppingItemEntity
import dk.familietavlen.google.GmailApi
import dk.familietavlen.sikkerhed.LocalPinVagt
import dk.familietavlen.ui.komponenter.BekraeftDialog
import dk.familietavlen.ui.komponenter.TomTekst
import dk.familietavlen.ui.tema.Tavle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val klFmt = DateTimeFormatter.ofPattern("d/M 'kl.' HH:mm")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IndkoebSkaerm(container: AppContainer, aktivProfil: ProfileEntity?) {
    val db = container.db
    val dao = db.shoppingDao()
    val varer by dao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val faste by dao.observeQuickItems().collectAsStateWithLifecycle(initialValue = emptyList())
    val profiler by db.profileDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val indstillinger by container.settings.indstillinger.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val vagt = LocalPinVagt.current

    var input by remember { mutableStateOf("") }
    var forslag by remember { mutableStateOf<List<ItemHistoryEntity>>(emptyList()) }
    var besked by remember { mutableStateOf<String?>(null) }
    var redigerFaste by remember { mutableStateOf(false) }
    var bekraeftRydAlt by remember { mutableStateOf(false) }
    var sender by remember { mutableStateOf(false) }

    fun tilfoejTekst(tekst: String) {
        val dele = Indkoeb.fortolkTale(tekst)
        if (dele.isEmpty()) return
        scope.launch {
            dele.forEach { v -> Indkoeb.tilfoej(db, v.navn, v.maengde, v.enhed, aktivProfil?.id) }
            besked = if (dele.size == 1) "Tilføjet: ${dele.first().navn}" else "Tilføjet ${dele.size} varer"
        }
    }

    val tale = rememberTale { tekst -> tilfoejTekst(tekst) }

    LaunchedEffect(input) {
        if (input.length >= 2) {
            delay(150)
            forslag = dao.suggestions(input.trim()).filter { h -> varer.none { !it.checked && it.name.equals(h.name, true) } }
        } else {
            forslag = emptyList()
        }
    }

    Row(Modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        // ---------- Listen ----------
        Column(Modifier.weight(1.3f).fillMaxHeight()) {
            Text("Indkøbsliste", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.take(80) },
                    placeholder = { Text("Tilføj vare, fx \"2 l mælk\"") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { tilfoejTekst(input); input = "" }),
                    modifier = Modifier.weight(1f).testTag("indkoeb_input"),
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = { if (tale.lytter) tale.stop() else tale.lyt() },
                    modifier = Modifier.size(56.dp),
                    colors = if (tale.lytter) IconButtonDefaults.filledIconButtonColors(containerColor = Tavle.roed) else IconButtonDefaults.filledIconButtonColors(),
                ) { Icon(Icons.Filled.Mic, contentDescription = "Indtal varer") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { tilfoejTekst(input); input = "" }, enabled = input.isNotBlank(), modifier = Modifier.height(56.dp).testTag("indkoeb_tilfoej")) { Text("Tilføj") }
            }
            if (tale.lytter || tale.delvis.isNotBlank()) {
                Text("🎙️ " + tale.delvis.ifBlank { "Jeg lytter … sig fx \"mælk, æg og to pakker smør\"" }, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyLarge)
            }
            tale.fejl?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            if (forslag.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    forslag.forEach { h ->
                        AssistChip(onClick = {
                            scope.launch { Indkoeb.tilfoej(db, h.name, null, null, aktivProfil?.id, kategori = h.category) }
                            input = ""
                        }, label = { Text(h.name) })
                    }
                }
            }
            besked?.let { Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium) }
            Spacer(Modifier.height(8.dp))

            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                val aabne = varer.filter { !it.checked }
                val krydsede = varer.filter { it.checked }
                if (varer.isEmpty()) TomTekst("Indkøbslisten er tom")
                val grupper = aabne.groupBy { it.category }
                (Indkoeb.KATEGORIER + grupper.keys.filter { it !in Indkoeb.KATEGORIER }).forEach { kat ->
                    val liste = grupper[kat]
                    if (liste != null) {
                        Text(kat, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                        liste.forEach { v -> VareRaekke(v, profiler, { scope.launch { dao.upsert(v.copy(checked = !v.checked)) } }, { scope.launch { dao.delete(v) } }) }
                    }
                }
                if (krydsede.isNotEmpty()) {
                    Text("I kurven", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                    krydsede.forEach { v -> VareRaekke(v, profiler, { scope.launch { dao.upsert(v.copy(checked = !v.checked)) } }, { scope.launch { dao.delete(v) } }) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    enabled = varer.any { !it.checked } && !sender,
                    onClick = {
                        val modtagere = indstillinger?.mailModtagere.orEmpty()
                        if (modtagere.isEmpty()) {
                            besked = "Tilføj mailmodtagere under Indstillinger → Google"
                        } else {
                            vagt.kraev("Send indkøbslisten på mail") {
                                sender = true
                                scope.launch {
                                    besked = try {
                                        // Send fra den aktive persons egen konto, hvis personen har en – ellers fra den primære.
                                        val konto = indstillinger?.googleKonti?.firstOrNull { it.profilId != null && it.profilId == aktivProfil?.id }?.email
                                        val token = container.google.token(konto)
                                        val html = Indkoeb.mailHtml(varer.filter { !it.checked }, profiler, aktivProfil?.name)
                                        GmailApi.send(token, modtagere, "Indkøbsliste " + LocalDate.now().format(DateTimeFormatter.ofPattern("d/M")), html)
                                        "Sendt til ${modtagere.joinToString(", ")}"
                                    } catch (e: Exception) {
                                        "Kunne ikke sende: ${e.message?.take(140)}"
                                    }
                                    sender = false
                                }
                            }
                        }
                    },
                ) { Text(if (sender) "Sender …" else "Send på mail") }
                OutlinedButton(onClick = { scope.launch { dao.deleteChecked() } }, enabled = varer.any { it.checked }) { Text("Ryd kurven") }
                TextButton(onClick = { bekraeftRydAlt = true }, enabled = varer.isNotEmpty()) { Text("Ryd hele listen", color = MaterialTheme.colorScheme.error) }
            }
        }

        // ---------- Faste varer ----------
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Faste varer", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    if (redigerFaste) {
                        redigerFaste = false
                    } else {
                        vagt.kraev("Redigér faste varer") { redigerFaste = true }
                    }
                }) {
                    Text(if (redigerFaste) "Færdig" else "Redigér")
                }
            }
            Text(
                if (redigerFaste) "Tryk ✕ for at fjerne en knap." else "Tryk for at lægge varen på listen.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    faste.forEach { f ->
                        FastKnap(f, redigerFaste,
                            paaTryk = {
                                scope.launch { Indkoeb.tilfoej(db, f.name, null, null, aktivProfil?.id, kategori = f.category) }
                                besked = "Tilføjet: ${f.name}"
                            },
                            paaSlet = { scope.launch { dao.deleteQuickItem(f) } },
                        )
                    }
                }
                if (redigerFaste) {
                    Spacer(Modifier.height(16.dp))
                    var ny by remember { mutableStateOf("") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = ny, onValueChange = { ny = it.take(30) }, placeholder = { Text("Ny fast vare") }, singleLine = true, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(enabled = ny.isNotBlank(), onClick = {
                            val navn = ny.trim().replaceFirstChar { it.uppercase() }
                            scope.launch { dao.insertQuickItem(QuickItemEntity(name = navn, category = Indkoeb.kategoriFor(db, navn), sortOrder = faste.size)) }
                            ny = ""
                        }) { Text("Tilføj") }
                    }
                }
            }
        }
    }

    if (bekraeftRydAlt) {
        BekraeftDialog(
            titel = "Ryd hele indkøbslisten?",
            tekst = "Alle ${varer.size} varer slettes.",
            knap = "Ryd listen",
            paaJa = {
                bekraeftRydAlt = false
                vagt.kraev("Ryd hele indkøbslisten") { scope.launch { dao.deleteAll() } }
            },
            paaNej = { bekraeftRydAlt = false },
        )
    }
}

@Composable
private fun VareRaekke(v: ShoppingItemEntity, profiler: List<ProfileEntity>, paaSkift: () -> Unit, paaSlet: () -> Unit) {
    val hvem = profiler.firstOrNull { it.id == v.addedByProfileId }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Checkbox(checked = v.checked, onCheckedChange = { paaSkift() })
        Column(Modifier.weight(1f)) {
            Text(
                Indkoeb.visVare(v),
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (v.checked) TextDecoration.LineThrough else null,
                color = if (v.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            val tid = Instant.ofEpochMilli(v.addedAt).atZone(ZoneId.systemDefault()).format(klFmt)
            val kilde = v.source?.let { " · $it" }.orEmpty()
            Text(
                (if (hvem != null) "${hvem.emoji} ${hvem.name} · " else "") + tid + kilde,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = paaSlet) { Icon(Icons.Filled.Close, contentDescription = "Fjern") }
    }
}

@Composable
private fun FastKnap(f: QuickItemEntity, rediger: Boolean, paaTryk: () -> Unit, paaSlet: () -> Unit) {
    Surface(
        onClick = { if (rediger) paaSlet() else paaTryk() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.heightIn(min = 64.dp),
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(f.name, fontSize = 20.sp)
            if (rediger) {
                Spacer(Modifier.width(8.dp))
                Text("✕", color = MaterialTheme.colorScheme.error, fontSize = 20.sp)
            }
        }
    }
}
