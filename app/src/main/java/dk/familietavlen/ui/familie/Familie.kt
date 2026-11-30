package dk.familietavlen.ui.familie

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.data.Rolle
import dk.familietavlen.ui.komponenter.ProfilAvatar
import dk.familietavlen.ui.tema.Tavle
import dk.familietavlen.ui.tema.somFarve

/** Liste over familiemedlemmer med knapper til at tilføje, redigere og slette. */
@Composable
fun FamilieListe(
    profiler: List<ProfileEntity>,
    paaGem: (ProfileEntity) -> Unit,
    paaSlet: (ProfileEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var redigerer by remember { mutableStateOf<ProfileEntity?>(null) }
    var nyProfil by remember { mutableStateOf(false) }
    var sletter by remember { mutableStateOf<ProfileEntity?>(null) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        profiler.forEach { p ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProfilAvatar(p, 52.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleMedium)
                        val ekstra = if (p.role == Rolle.SKOLEBARN && !p.schoolClass.isNullOrBlank()) " · ${p.schoolClass}" else ""
                        Text(
                            Rolle.navn(p.role) + ekstra,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { redigerer = p }) { Icon(Icons.Default.Edit, contentDescription = "Redigér ${p.name}") }
                    IconButton(onClick = { sletter = p }) { Icon(Icons.Default.Delete, contentDescription = "Slet ${p.name}") }
                }
            }
        }
        OutlinedButton(onClick = { nyProfil = true }) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Tilføj familiemedlem")
        }
    }

    if (nyProfil || redigerer != null) {
        ProfilDialog(
            start = redigerer,
            naesteFarve = Tavle.personFarver[profiler.size % Tavle.personFarver.size],
            naesteSortering = profiler.size,
            paaLuk = { nyProfil = false; redigerer = null },
            paaGem = { paaGem(it); nyProfil = false; redigerer = null },
        )
    }

    sletter?.let { p ->
        AlertDialog(
            onDismissRequest = { sletter = null },
            title = { Text("Slet ${p.name}?") },
            text = { Text("Profilen fjernes fra tavlen. Ting, ${p.name} har tilføjet, bliver liggende.") },
            confirmButton = { Button(onClick = { paaSlet(p); sletter = null }) { Text("Slet") } },
            dismissButton = { TextButton(onClick = { sletter = null }) { Text("Annuller") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilDialog(
    start: ProfileEntity?,
    naesteFarve: Long,
    naesteSortering: Int,
    paaLuk: () -> Unit,
    paaGem: (ProfileEntity) -> Unit,
) {
    var navn by remember { mutableStateOf(start?.name ?: "") }
    var rolle by remember { mutableStateOf(start?.role ?: Rolle.VOKSEN) }
    var klasse by remember { mutableStateOf(start?.schoolClass ?: "") }
    var farve by remember { mutableStateOf(start?.colorArgb ?: naesteFarve) }
    var emoji by remember { mutableStateOf(start?.emoji ?: Tavle.emojis.first()) }

    Dialog(onDismissRequest = paaLuk, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.width(820.dp),
        ) {
            Row(Modifier.padding(28.dp)) {
                // Venstre: navn, rolle, klasse
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Text(if (start == null) "Nyt familiemedlem" else "Redigér ${start.name}", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = navn,
                        onValueChange = { navn = it.take(20) },
                        label = { Text("Navn") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profil_navn"),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("Rolle", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(Rolle.VOKSEN, Rolle.SKOLEBARN, Rolle.BOERNEHAVEBARN).forEach { r ->
                            FilterChip(
                                selected = rolle == r,
                                onClick = { rolle = r },
                                label = { Text(Rolle.navn(r)) },
                                modifier = Modifier.testTag("rolle_$r"),
                            )
                        }
                    }
                    if (rolle == Rolle.SKOLEBARN) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = klasse,
                            onValueChange = { klasse = it.take(10) },
                            label = { Text("Klasse (fx 2.B)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Farve", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Tavle.personFarver.forEach { f ->
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .background(f.somFarve(), CircleShape)
                                    .then(
                                        if (f == farve) Modifier.border(4.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { farve = f }
                            )
                        }
                    }
                }

                Spacer(Modifier.width(28.dp))

                // Højre: avatar og knapper
                Column(Modifier.width(330.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProfilAvatar(
                            ProfileEntity(name = navn, role = rolle, colorArgb = farve, emoji = emoji),
                            stoerrelse = 72.dp,
                            valgt = true,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("Vælg et billede", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Tavle.emojis.forEach { e ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(
                                        if (e == emoji) farve.somFarve().copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                                        RoundedCornerShape(12.dp),
                                    )
                                    .clickable { emoji = e },
                            ) { Text(e, fontSize = 26.sp) }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.align(Alignment.End)) {
                        TextButton(onClick = paaLuk) { Text("Annuller") }
                        Button(
                            enabled = navn.isNotBlank(),
                            onClick = {
                                paaGem(
                                    ProfileEntity(
                                        id = start?.id ?: 0,
                                        name = navn.trim(),
                                        role = rolle,
                                        colorArgb = farve,
                                        emoji = emoji,
                                        schoolClass = if (rolle == Rolle.SKOLEBARN) klasse.trim().ifBlank { null } else null,
                                        sortOrder = start?.sortOrder ?: naesteSortering,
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

/** Dialog hvor man vælger, hvem der bruger tavlen lige nu. */
@Composable
fun VaelgProfilDialog(
    profiler: List<ProfileEntity>,
    aktivId: Long?,
    paaVaelg: (ProfileEntity) -> Unit,
    paaLuk: () -> Unit,
) {
    Dialog(onDismissRequest = paaLuk, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Hvem er du?", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    profiler.forEach { p ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { paaVaelg(p) }
                                .padding(8.dp),
                        ) {
                            ProfilAvatar(p, 96.dp, valgt = p.id == aktivId)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                p.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (p.id == aktivId) p.colorArgb.somFarve() else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
