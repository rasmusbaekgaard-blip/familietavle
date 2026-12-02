package dk.familietavlen.ui.komponenter

import dk.familietavlen.sikkerhed.markerAktivitet
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.ui.tema.somFarve
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

val DANSK: Locale = Locale.forLanguageTag("da-DK")
val UR_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", DANSK)
val KORT_DATO: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d. MMM", DANSK)
val LANG_DATO: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d. MMMM yyyy", DANSK)

val UGEDAGE = listOf("Mandag", "Tirsdag", "Onsdag", "Torsdag", "Fredag", "Lørdag", "Søndag")
val UGEDAGE_KORT = listOf("Man", "Tir", "Ons", "Tor", "Fre", "Lør", "Søn")

fun minutterTilTekst(min: Int): String = LocalTime.of((min / 60) % 24, min % 60).format(UR_FORMAT)

fun String.storForbogstav(): String = replaceFirstChar { it.uppercase(DANSK) }

/** Række af chips til at vælge et barn (eller en anden profil). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilChips(
    profiler: List<ProfileEntity>,
    valgtId: Long?,
    paaVaelg: (ProfileEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        profiler.forEach { p ->
            FilterChip(
                selected = p.id == valgtId,
                onClick = { paaVaelg(p) },
                label = { Text("${p.emoji}  ${p.name}", style = MaterialTheme.typography.titleSmall) },
                modifier = Modifier.padding0(),
            )
        }
    }
}

private fun Modifier.padding0(): Modifier = this

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FarveVaelger(farver: List<Long>, valgt: Long, paaVaelg: (Long) -> Unit, stoerrelse: Int = 44) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        farver.forEach { f ->
            Box(
                Modifier
                    .size(stoerrelse.dp)
                    .background(f.somFarve(), CircleShape)
                    .then(
                        if (f == valgt) Modifier.border(4.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        else Modifier
                    )
                    .clickable { paaVaelg(f) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmojiVaelger(emojis: List<String>, valgt: String, paaVaelg: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        emojis.forEach { e ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        if (e == valgt) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        RoundedCornerShape(12.dp),
                    )
                    .clickable { paaVaelg(e) },
            ) { Text(e, fontSize = 28.sp) }
        }
    }
}

/** Knap der viser et klokkeslæt og åbner et ur til at vælge et nyt. */
@Composable
fun TidKnap(minutter: Int, paaValgt: (Int) -> Unit, modifier: Modifier = Modifier) {
    var aaben by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { aaben = true }, modifier = modifier) {
        Text(minutterTilTekst(minutter), style = MaterialTheme.typography.titleMedium)
    }
    if (aaben) {
        TidDialog(minutter, paaLuk = { aaben = false }, paaValgt = { paaValgt(it); aaben = false })
    }
}

/** Tidsvælger med store knapper: timer til venstre, minutter (i 5-minutters spring) til højre. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TidDialog(minutter: Int, paaLuk: () -> Unit, paaValgt: (Int) -> Unit) {
    var time by remember { mutableStateOf((minutter / 60) % 24) }
    var minut by remember { mutableStateOf(((minutter % 60) / 5) * 5) }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = paaLuk,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        androidx.compose.material3.Surface(modifier = Modifier.markerAktivitet(), 
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            androidx.compose.foundation.layout.Column(Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Vælg tidspunkt", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.width(24.dp))
                    Text(
                        String.format(DANSK, "%02d:%02d", time, minut),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row {
                    androidx.compose.foundation.layout.Column {
                        Text("Time", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        for (raekke in 0 until 4) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 3.dp)) {
                                for (kol in 0 until 6) {
                                    val t = raekke * 6 + kol
                                    TalKnap(String.format(DANSK, "%02d", t), t == time) { time = t }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.width(28.dp))
                    androidx.compose.foundation.layout.Column {
                        Text("Minut", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        for (raekke in 0 until 4) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 3.dp)) {
                                for (kol in 0 until 3) {
                                    val m = (raekke * 3 + kol) * 5
                                    TalKnap(String.format(DANSK, "%02d", m), m == minut) { minut = m }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = paaLuk) { Text("Annuller") }
                    Button(onClick = { paaValgt(time * 60 + minut) }) { Text("OK") }
                }
            }
        }
    }
}

@Composable
private fun TalKnap(tekst: String, valgt: Boolean, paaTryk: () -> Unit) {
    androidx.compose.material3.Surface(
        onClick = paaTryk,
        shape = RoundedCornerShape(12.dp),
        color = if (valgt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (valgt) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(width = 64.dp, height = 52.dp),
    ) {
        Box(contentAlignment = Alignment.Center) { Text(tekst, style = MaterialTheme.typography.titleMedium) }
    }
}

/** Knap der viser en dato og åbner en kalender til at vælge en ny. */
@Composable
fun DatoKnap(dato: LocalDate, paaValgt: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    var aaben by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { aaben = true }, modifier = modifier.testTag("dato_knap")) {
        Text(dato.format(KORT_DATO).storForbogstav(), style = MaterialTheme.typography.titleMedium)
    }
    if (aaben) {
        DatoDialog(dato, paaLuk = { aaben = false }, paaValgt = { paaValgt(it); aaben = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatoDialog(dato: LocalDate, paaLuk: () -> Unit, paaValgt: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = dato.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        modifier = Modifier.markerAktivitet(),
        onDismissRequest = paaLuk,
        confirmButton = {
            Button(onClick = {
                val ms = state.selectedDateMillis
                if (ms != null) paaValgt(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()) else paaLuk()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = paaLuk) { Text("Annuller") } },
    ) {
        DatePicker(state = state)
    }
}

/** Ja/nej-dialog. */
@Composable
fun BekraeftDialog(titel: String, tekst: String, knap: String, paaJa: () -> Unit, paaNej: () -> Unit) {
    AlertDialog(
        modifier = Modifier.markerAktivitet(),
        onDismissRequest = paaNej,
        title = { Text(titel) },
        text = { Text(tekst) },
        confirmButton = { Button(onClick = paaJa) { Text(knap) } },
        dismissButton = { TextButton(onClick = paaNej) { Text("Annuller") } },
    )
}

/** +/- vælger til antal (fx personer). */
@Composable
fun AntalVaelger(antal: Int, min: Int, max: Int, paaAendr: (Int) -> Unit, enhed: String = "") {
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { if (antal > min) paaAendr(antal - 1) }, enabled = antal > min, modifier = Modifier.size(52.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            Text("–", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.width(12.dp))
        Text("$antal $enhed".trim(), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(12.dp))
        OutlinedButton(onClick = { if (antal < max) paaAendr(antal + 1) }, enabled = antal < max, modifier = Modifier.size(52.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
    }
}
