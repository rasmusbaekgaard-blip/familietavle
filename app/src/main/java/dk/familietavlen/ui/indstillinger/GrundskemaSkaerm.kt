package dk.familietavlen.ui.indstillinger

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.Rolle
import dk.familietavlen.ui.boernehave.GrundskemaBoernehave
import dk.familietavlen.ui.komponenter.ProfilChips
import dk.familietavlen.ui.komponenter.TomTekst
import dk.familietavlen.ui.skole.GrundskemaSkole

/** Grundskema for skole og børnehave – gentages hver uge. Enkelte dage rettes under fanerne Skole og Børnehave. */
@Composable
fun GrundskemaSkaerm(container: AppContainer, paaTilbage: () -> Unit) {
    val profiler by container.db.profileDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    var visSkole by rememberSaveable { mutableStateOf(true) }
    var valgtId by rememberSaveable { mutableStateOf<Long?>(null) }
    val boern = profiler.filter { it.role == if (visSkole) Rolle.SKOLEBARN else Rolle.BOERNEHAVEBARN }
    val barn = boern.firstOrNull { it.id == valgtId } ?: boern.firstOrNull()

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = paaTilbage) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Tilbage til indstillinger") }
            Text("Grundskema", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.width(24.dp))
            FilterChip(selected = visSkole, onClick = { visSkole = true; valgtId = null }, label = { Text("Skole") })
            Spacer(Modifier.width(8.dp))
            FilterChip(selected = !visSkole, onClick = { visSkole = false; valgtId = null }, label = { Text("Børnehave") })
            Spacer(Modifier.width(24.dp))
            ProfilChips(boern, barn?.id, { valgtId = it.id }, Modifier.weight(1f))
        }
        Text(
            "Grundskemaet gentages hver uge. Enkelte dage rettes under fanerne Skole og Børnehave.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        when {
            barn == null -> TomTekst(if (visSkole) "Tilføj et skolebarn under Familien." else "Tilføj et børnehavebarn under Familien.")
            visSkole -> GrundskemaSkole(container, barn)
            else -> GrundskemaBoernehave(container, barn)
        }
    }
}
