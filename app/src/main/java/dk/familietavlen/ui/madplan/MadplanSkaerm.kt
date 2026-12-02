package dk.familietavlen.ui.madplan

import dk.familietavlen.sikkerhed.markerAktivitet
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.Indkoeb
import dk.familietavlen.data.MealPlanEntity
import dk.familietavlen.data.MealWithName
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.data.RecipeEntity
import dk.familietavlen.sikkerhed.LocalPinVagt
import dk.familietavlen.ui.komponenter.AntalVaelger
import dk.familietavlen.ui.komponenter.UGEDAGE
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields

private val datoFmt = DateTimeFormatter.ofPattern("d/M")

@Composable
fun MadplanSkaerm(container: AppContainer, aktivProfil: ProfileEntity?) {
    val dao = container.db.mealPlanDao()
    var mandag by remember { mutableStateOf(LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))) }
    val soendag = mandag.plusDays(6)
    val plan by remember(mandag) { dao.observeBetween(mandag.toString(), soendag.toString()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val opskrifter by container.db.recipeDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val idag = LocalDate.now()
    val vagt = LocalPinVagt.current
    // Kun voksne må ændre madplanen: alle ændringer kræver voksen-PIN (springes over, hvis den lige er tastet).
    fun somVoksen(handling: () -> Unit) = vagt.kraev("Kun voksne kan ændre madplanen", handling = handling)

    var vaelgerTil by remember { mutableStateOf<LocalDate?>(null) }
    var medBasis by remember { mutableStateOf(false) }
    var besked by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Madplan", style = MaterialTheme.typography.displaySmall)
                Text("Kun voksne kan ændre madplanen (kræver voksen-PIN).", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { mandag = mandag.minusWeeks(1); besked = null }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Forrige uge") }
            Text("Uge ${mandag.get(WeekFields.ISO.weekOfWeekBasedYear())}", style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { mandag = mandag.plusWeeks(1); besked = null }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Næste uge") }
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 0..6) {
                val dato = mandag.plusDays(i.toLong())
                val ret: MealWithName? = plan.firstOrNull { it.date == dato.toString() }
                val erIdag = dato == idag
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (erIdag) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(horizontal = 18.dp, vertical = 10.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.width(150.dp)) {
                            Text(UGEDAGE[i], style = MaterialTheme.typography.titleMedium, color = if (erIdag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            Text(dato.format(datoFmt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val navn = ret?.recipeName ?: ret?.freeText
                        Text(
                            navn ?: "Vælg ret …",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (navn == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).clickable { somVoksen { vaelgerTil = dato } }.padding(vertical = 8.dp),
                        )
                        if (ret != null) {
                            AntalVaelger(ret.servings, 1, 10, { n ->
                                somVoksen { scope.launch { dao.upsert(MealPlanEntity(ret.date, ret.recipeId, ret.freeText, n)) } }
                            }, "pers.")
                            IconButton(onClick = { somVoksen { scope.launch { dao.delete(ret.date) } } }) {
                                Icon(Icons.Filled.Close, contentDescription = "Fjern ret")
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = {
                scope.launch {
                    val n = Indkoeb.overfoerMadplan(container.db, mandag, soendag, aktivProfil?.id, medBasis)
                    besked = if (n == 0) "Ingen opskrifter på ugens madplan" else "$n varer er lagt på indkøbslisten"
                }
            }) { Text("Overfør ugens ingredienser til indkøbslisten") }
            Spacer(Modifier.width(16.dp))
            Checkbox(checked = medBasis, onCheckedChange = { medBasis = it })
            Text("Medtag basisvarer (salt, peber, olie)", style = MaterialTheme.typography.bodyMedium)
        }
        besked?.let { Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyLarge) }
    }

    vaelgerTil?.let { dato ->
        val eksisterende = plan.firstOrNull { it.date == dato.toString() }
        VaelgRetDialog(
            dato = dato,
            opskrifter = opskrifter,
            paaLuk = { vaelgerTil = null },
            paaVaelg = { opskrift, fritekst ->
                scope.launch {
                    dao.upsert(
                        MealPlanEntity(
                            date = dato.toString(),
                            recipeId = opskrift?.id,
                            freeText = if (opskrift == null) fritekst else null,
                            servings = eksisterende?.servings ?: 4,
                        )
                    )
                }
                vaelgerTil = null
            },
        )
    }
}

@Composable
private fun VaelgRetDialog(
    dato: LocalDate,
    opskrifter: List<RecipeEntity>,
    paaLuk: () -> Unit,
    paaVaelg: (RecipeEntity?, String?) -> Unit,
) {
    var soeg by remember { mutableStateOf("") }
    val filtreret = opskrifter.filter { soeg.isBlank() || it.name.contains(soeg.trim(), ignoreCase = true) }
    Dialog(onDismissRequest = paaLuk, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.markerAktivitet().width(720.dp).heightIn(max = 640.dp)) {
            Column(Modifier.padding(24.dp)) {
                Text("Aftensmad – ${UGEDAGE[dato.dayOfWeek.value - 1].lowercase()}", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = soeg,
                    onValueChange = { soeg = it.take(60) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Søg, eller skriv din egen ret") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (soeg.isNotBlank()) {
                        FilledTonalButton(onClick = { paaVaelg(null, soeg.trim()) }) { Text("Brug \"${soeg.trim()}\" som fritekst") }
                    }
                    OutlinedButton(onClick = { opskrifter.randomOrNull()?.let { paaVaelg(it, null) } }, enabled = opskrifter.isNotEmpty()) {
                        Text("🎲 Tilfældig ret")
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(filtreret, key = { it.id }) { o ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp))
                                .clickable { paaVaelg(o, null) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Text(o.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            o.minutes?.let { Text("$it min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = paaLuk, modifier = Modifier.align(Alignment.End)) { Text("Annuller") }
            }
        }
    }
}
