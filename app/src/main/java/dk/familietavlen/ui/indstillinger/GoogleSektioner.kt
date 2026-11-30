package dk.familietavlen.ui.indstillinger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dk.familietavlen.AppContainer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.data.Indstillinger
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.google.BackupFil
import dk.familietavlen.google.GoogleHjaelp
import dk.familietavlen.google.rememberGoogleLogin
import dk.familietavlen.ui.komponenter.BekraeftDialog
import dk.familietavlen.ui.komponenter.Prik
import dk.familietavlen.ui.komponenter.SektionsTitel
import dk.familietavlen.ui.komponenter.TidKnap
import dk.familietavlen.ui.komponenter.TomTekst
import dk.familietavlen.ui.tema.somFarve
import kotlinx.coroutines.launch

@Composable
fun Kort(titel: String, indhold: @Composable () -> Unit) {
    SektionsTitel(titel)
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) { indhold() }
    }
}

@Composable
private fun Daempet(tekst: String) {
    Text(tekst, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

// ---------- Google-konto og kalendere ----------

@Composable
fun GoogleSektion(container: AppContainer, s: Indstillinger) {
    val scope = rememberCoroutineScope()
    var besked by remember { mutableStateOf<String?>(null) }
    var arbejder by remember { mutableStateOf(false) }
    var bekraeftLogUd by remember { mutableStateOf(false) }
    val profiler by container.db.profileDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val login = rememberGoogleLogin(container) { email, fejl ->
        besked = fejl ?: "Forbundet som $email"
        arbejder = false
    }

    Kort("Google") {
        if (s.googleKonto == null) {
            Text("Ikke forbundet", style = MaterialTheme.typography.bodyLarge)
            Daempet(
                "Log ind for tovejs-kalender, afsendelse af indkøbslisten via Gmail og natlig backup til Google Drive. " +
                    "Hvis login-vinduet ikke åbner, så tryk først \"Forlad fuld skærm\"."
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = { arbejder = true; besked = null; login() }, enabled = !arbejder) { Text("Log ind med Google") }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Forbundet som", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(s.googleKonto, style = MaterialTheme.typography.titleMedium)
                }
                TextButton(onClick = { bekraeftLogUd = true }) { Text("Log ud") }
            }
            Spacer(Modifier.height(8.dp))
            val sidst = if (s.sidsteSync > 0) "Sidst synkroniseret ${container.backup.formatTid(s.sidsteSync)}" else "Ikke synkroniseret endnu"
            Daempet(sidst)
            s.syncFejl?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(enabled = !arbejder, onClick = {
                    arbejder = true
                    scope.launch {
                        val fejl = container.sync.synkroniser()
                        besked = fejl ?: "Kalenderen er synkroniseret"
                        arbejder = false
                    }
                }) { Text("Synkronisér nu") }
                OutlinedButton(enabled = !arbejder, onClick = {
                    arbejder = true
                    scope.launch {
                        besked = try {
                            GoogleHjaelp.opdaterKalendere(container, container.google.token())
                            "Kalenderlisten er opdateret"
                        } catch (e: Exception) {
                            "Kunne ikke hente kalendere: ${e.message?.take(120)}"
                        }
                        arbejder = false
                    }
                }) { Text("Hent kalendere igen") }
            }
            Spacer(Modifier.height(12.dp))
            Text("Kalendere", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Daempet("Vælg hvem hver kalender tilhører – så får aftalerne personens farve og billede. \"Vis\" = vises på tavlen. \"Skriv\" = nye aftaler fra tavlen lægges her. Bed din partner dele sin kalender med ${s.googleKonto} med \"Foretag ændringer i begivenheder\".")
            if (s.kalendere.isEmpty()) TomTekst("Ingen kalendere hentet endnu")
            s.kalendere.forEach { k ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Prik(k.farve.somFarve(), 16.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(k.navn, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    PersonVaelger(profiler, k.profilId) { pid ->
                        scope.launch {
                            container.settings.saetKalendere(s.kalendere.map { if (it.id == k.id) it.copy(profilId = pid) else it })
                            container.sync.snart()
                        }
                    }
                    Text("Vis", style = MaterialTheme.typography.labelMedium)
                    Checkbox(checked = k.vis, onCheckedChange = { on ->
                        scope.launch {
                            container.settings.saetKalendere(s.kalendere.map { if (it.id == k.id) it.copy(vis = on, skriv = it.skriv && on) else it })
                            container.sync.snart()
                        }
                    })
                    Text("Skriv", style = MaterialTheme.typography.labelMedium, color = if (k.kanSkrive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                    Checkbox(checked = k.skriv, enabled = k.kanSkrive && k.vis, onCheckedChange = { on ->
                        scope.launch { container.settings.saetKalendere(s.kalendere.map { if (it.id == k.id) it.copy(skriv = on) else it }) }
                    })
                }
            }
        }
        besked?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium)
        }
    }

    if (bekraeftLogUd) {
        BekraeftDialog(
            titel = "Log ud af Google?",
            tekst = "Aftaler hentet fra Google fjernes fra tavlen. Selve kalenderne i Google røres ikke.",
            knap = "Log ud",
            paaJa = {
                bekraeftLogUd = false
                scope.launch { GoogleHjaelp.logUd(container) }
                besked = "Logget ud"
            },
            paaNej = { bekraeftLogUd = false },
        )
    }
}

// ---------- Mailmodtagere ----------

@Composable
fun MailSektion(container: AppContainer, s: Indstillinger) {
    val scope = rememberCoroutineScope()
    var ny by remember { mutableStateOf("") }
    val gyldig = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(ny.trim())
    Kort("Mailmodtagere til indkøbslisten") {
        if (s.mailModtagere.isEmpty()) TomTekst("Ingen modtagere endnu")
        s.mailModtagere.forEach { m ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(m, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { scope.launch { container.settings.saetMailModtagere(s.mailModtagere - m) } }) {
                    Icon(Icons.Filled.Close, contentDescription = "Fjern $m")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = ny,
                onValueChange = { ny = it.take(80) },
                placeholder = { Text("navn@gmail.com") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(enabled = gyldig, onClick = {
                val adr = ny.trim().lowercase()
                scope.launch { container.settings.saetMailModtagere((s.mailModtagere + adr).distinct()) }
                ny = ""
            }) { Text("Tilføj") }
        }
        if (s.googleKonto != null && s.googleKonto !in s.mailModtagere) {
            TextButton(onClick = { scope.launch { container.settings.saetMailModtagere(s.mailModtagere + s.googleKonto) } }) {
                Text("Tilføj ${s.googleKonto}")
            }
        }
    }
}

// ---------- Backup ----------

@Composable
fun BackupSektion(container: AppContainer, s: Indstillinger) {
    val scope = rememberCoroutineScope()
    var besked by remember { mutableStateOf<String?>(null) }
    var arbejder by remember { mutableStateOf(false) }
    var filer by remember { mutableStateOf<List<BackupFil>?>(null) }
    var gendanner by remember { mutableStateOf<BackupFil?>(null) }

    Kort("Backup til Google Drive") {
        if (s.googleKonto == null) {
            Daempet("Log ind med Google for at få automatisk backup hver nat kl. 03.")
        } else {
            Daempet("Automatisk hver nat kl. 03. De seneste 14 backups gemmes i en skjult mappe på ${s.googleKonto}s Google Drive.")
            Spacer(Modifier.height(6.dp))
            Text(
                if (s.sidsteBackup > 0) "Seneste backup: ${container.backup.formatTid(s.sidsteBackup)}" else "Ingen backup endnu",
                style = MaterialTheme.typography.bodyLarge,
            )
            s.backupFejl?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(enabled = !arbejder, onClick = {
                    arbejder = true
                    scope.launch {
                        besked = container.backup.lav() ?: "Backup gemt"
                        arbejder = false
                    }
                }) { Text("Tag backup nu") }
                OutlinedButton(enabled = !arbejder, onClick = {
                    arbejder = true
                    scope.launch {
                        try {
                            filer = container.backup.liste()
                        } catch (e: Exception) {
                            besked = "Kunne ikke hente backups: ${e.message?.take(120)}"
                        }
                        arbejder = false
                    }
                }) { Text("Gendan …") }
            }
        }
        besked?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium)
        }
    }

    filer?.let { liste ->
        AlertDialog(
            onDismissRequest = { filer = null },
            title = { Text("Vælg backup") },
            text = {
                if (liste.isEmpty()) {
                    Text("Der er ingen backups endnu.")
                } else {
                    LazyColumn(Modifier.heightIn(max = 420.dp)) {
                        items(liste, key = { it.id }) { f ->
                            Row(
                                Modifier.fillMaxWidth().clickable { gendanner = f; filer = null }.padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(container.backup.formatTid(f.oprettet), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                Text("${f.stoerrelse / 1024} kB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { filer = null }) { Text("Luk") } },
        )
    }

    gendanner?.let { f ->
        BekraeftDialog(
            titel = "Gendan backup?",
            tekst = "Alt på tavlen erstattes med backuppen fra ${container.backup.formatTid(f.oprettet)}. Appen genstarter bagefter.",
            knap = "Gendan",
            paaJa = {
                gendanner = null
                arbejder = true
                besked = "Gendanner …"
                scope.launch {
                    try {
                        container.backup.gendan(f)
                    } catch (e: Exception) {
                        besked = "Gendannelse fejlede: ${e.message?.take(120)}"
                        arbejder = false
                    }
                }
            },
            paaNej = { gendanner = null },
        )
    }
}

// ---------- Natdæmpning ----------

@Composable
fun NatSektion(container: AppContainer, s: Indstillinger) {
    val scope = rememberCoroutineScope()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Natdæmpning", style = MaterialTheme.typography.bodyLarge)
            Daempet("Skærmen dæmpes til minimum og viser kun et ur. Et tryk vækker den i 2 minutter.")
        }
        Switch(checked = s.natdaempning, onCheckedChange = { on -> scope.launch { container.settings.saetNatdaempning(on) } })
    }
    if (s.natdaempning) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Fra", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.width(8.dp))
            TidKnap(s.natStart, { m -> scope.launch { container.settings.saetNatTider(m, s.natSlut) } })
            Spacer(Modifier.width(16.dp))
            Text("til", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.width(8.dp))
            TidKnap(s.natSlut, { m -> scope.launch { container.settings.saetNatTider(s.natStart, m) } })
        }
    }
}


/** Lille knap der viser og vælger, hvilken person en kalender tilhører. */
@Composable
private fun PersonVaelger(profiler: List<ProfileEntity>, valgt: Long?, paaVaelg: (Long?) -> Unit) {
    var aaben by remember { mutableStateOf(false) }
    val p = profiler.firstOrNull { it.id == valgt }
    Box {
        TextButton(onClick = { aaben = true }) {
            Text(if (p != null) "${p.emoji} ${p.name}" else "Vælg person", maxLines = 1)
        }
        DropdownMenu(expanded = aaben, onDismissRequest = { aaben = false }) {
            profiler.forEach { pr ->
                DropdownMenuItem(text = { Text("${pr.emoji}  ${pr.name}") }, onClick = { aaben = false; paaVaelg(pr.id) })
            }
            DropdownMenuItem(text = { Text("Ingen person") }, onClick = { aaben = false; paaVaelg(null) })
        }
    }
}
