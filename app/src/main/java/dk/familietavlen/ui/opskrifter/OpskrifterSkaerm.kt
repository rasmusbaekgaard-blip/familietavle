package dk.familietavlen.ui.opskrifter

import dk.familietavlen.sikkerhed.markerAktivitet
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.Indkoeb
import dk.familietavlen.data.MealPlanEntity
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.data.RecipeEntity
import dk.familietavlen.data.RecipeIngredientEntity
import dk.familietavlen.sikkerhed.LocalPinVagt
import dk.familietavlen.ui.komponenter.AntalVaelger
import dk.familietavlen.ui.komponenter.DatoKnap
import dk.familietavlen.ui.komponenter.TomTekst
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

@Composable
fun OpskrifterSkaerm(container: AppContainer, aktivProfil: ProfileEntity?) {
    val vagt = LocalPinVagt.current
    val dao = container.db.recipeDao()
    val opskrifter by dao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    var soeg by rememberSaveable { mutableStateOf("") }
    var valgtId by rememberSaveable { mutableStateOf<Long?>(null) }
    var redigerer by remember { mutableStateOf<RecipeEntity?>(null) }
    var ny by remember { mutableStateOf(false) }
    val filtreret = opskrifter.filter { soeg.isBlank() || it.name.contains(soeg.trim(), ignoreCase = true) }
    val valgt = opskrifter.firstOrNull { it.id == valgtId } ?: filtreret.firstOrNull()

    Row(Modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(Modifier.width(380.dp).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Opskrifter", style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = { vagt.kraev("Ny opskrift") { ny = true } }) {
                    Icon(Icons.Filled.Add, contentDescription = "Ny opskrift")
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = soeg,
                onValueChange = { soeg = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Søg") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(filtreret, key = { it.id }) { o ->
                    val erValgt = o.id == valgt?.id
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (erValgt) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                RoundedCornerShape(12.dp),
                            )
                            .clickable { valgtId = o.id }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Text(
                            o.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (erValgt) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        o.minutes?.let { Text("$it min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        }

        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.weight(1f).fillMaxHeight()) {
            if (valgt == null) {
                Column(Modifier.padding(24.dp)) { TomTekst("Ingen opskrifter fundet") }
            } else {
                OpskriftDetalje(container, valgt, aktivProfil, paaRediger = { redigerer = valgt }, paaSlettet = { valgtId = null })
            }
        }
    }

    val aaben = redigerer
    if (aaben != null || ny) {
        OpskriftEditor(container, aaben, paaLuk = { redigerer = null; ny = false }, paaGemt = { id -> valgtId = id; redigerer = null; ny = false })
    }
}

@Composable
private fun OpskriftDetalje(
    container: AppContainer,
    opskrift: RecipeEntity,
    aktivProfil: ProfileEntity?,
    paaRediger: () -> Unit,
    paaSlettet: () -> Unit,
) {
    val dao = container.db.recipeDao()
    val ingredienser by remember(opskrift.id) { dao.observeIngredients(opskrift.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var personer by remember(opskrift.id) { mutableIntStateOf(opskrift.baseServings) }
    val faktor = personer.toDouble() / opskrift.baseServings.coerceAtLeast(1)
    val scope = rememberCoroutineScope()
    val vagt = LocalPinVagt.current
    var besked by remember(opskrift.id) { mutableStateOf<String?>(null) }
    var vaelgDato by remember { mutableStateOf(false) }

    Column(Modifier.padding(28.dp).verticalScroll(rememberScrollState())) {
        Text(opskrift.name, style = MaterialTheme.typography.headlineLarge)
        opskrift.minutes?.let {
            Text("Ca. $it minutter", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AntalVaelger(personer, 1, 10, { personer = it }, "personer")
            Spacer(Modifier.width(12.dp))
            Button(onClick = { vagt.kraev("Kun voksne kan ændre madplanen") { vaelgDato = true } }) { Text("Sæt på madplan") }
            OutlinedButton(onClick = {
                scope.launch {
                    ingredienser.forEach { ing ->
                        Indkoeb.tilfoej(
                            container.db, ing.name, ing.amount?.let { Indkoeb.rundOp(it * faktor, ing.unit) }, ing.unit,
                            aktivProfil?.id, opskrift.name, ing.category,
                        )
                    }
                    besked = "${ingredienser.size} varer lagt på indkøbslisten"
                }
            }) { Text("Til indkøbslisten") }
        }
        besked?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Ingredienser", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                ingredienser.forEach { ing ->
                    val m = ing.amount?.let { Indkoeb.formatMaengde(Indkoeb.rundOp(it * faktor, ing.unit)) }.orEmpty()
                    Row(Modifier.padding(vertical = 4.dp)) {
                        Text(listOf(m, ing.unit).filter { it.isNotBlank() }.joinToString(" "), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.width(110.dp))
                        Text(ing.name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Column(Modifier.weight(1.4f)) {
                Text("Sådan gør du", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                opskrift.steps.lines().filter { it.isNotBlank() }.forEachIndexed { i, trin ->
                    Row(Modifier.padding(vertical = 6.dp)) {
                        Text("${i + 1}.", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(36.dp))
                        Text(trin, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { vagt.kraev("Redigér ${opskrift.name}") { paaRediger() } }) { Text("Redigér opskrift") }
            TextButton(onClick = {
                vagt.kraev("Slet ${opskrift.name}") {
                    scope.launch {
                        dao.deleteIngredients(opskrift.id)
                        dao.deleteRecipe(opskrift.id)
                    }
                    paaSlettet()
                }
            }) { Text("Slet", color = MaterialTheme.colorScheme.error) }
        }
    }

    if (vaelgDato) {
        var dato by remember { mutableStateOf(LocalDate.now()) }
        AlertDialog(
            modifier = Modifier.markerAktivitet(),
            onDismissRequest = { vaelgDato = false },
            title = { Text("Sæt på madplanen") },
            text = {
                Column {
                    Text("${opskrift.name} til $personer personer", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(12.dp))
                    DatoKnap(dato, { dato = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        container.db.mealPlanDao().upsert(MealPlanEntity(date = dato.toString(), recipeId = opskrift.id, servings = personer))
                    }
                    besked = "Lagt på madplanen"
                    vaelgDato = false
                }) { Text("Gem") }
            },
            dismissButton = { TextButton(onClick = { vaelgDato = false }) { Text("Annuller") } },
        )
    }
}

/** Redigering af opskrift: ingredienser skrives én pr. linje, fx "500 g hakket oksekød". */
@Composable
private fun OpskriftEditor(container: AppContainer, start: RecipeEntity?, paaLuk: () -> Unit, paaGemt: (Long) -> Unit) {
    val dao = container.db.recipeDao()
    val scope = rememberCoroutineScope()
    var navn by remember { mutableStateOf(start?.name ?: "") }
    var minutter by remember { mutableStateOf(start?.minutes?.toString() ?: "") }
    var personer by remember { mutableIntStateOf(start?.baseServings ?: 4) }
    var ingTekst by remember { mutableStateOf("") }
    var trinTekst by remember { mutableStateOf(start?.steps ?: "") }

    LaunchedEffect(start?.id) {
        if (start != null) {
            ingTekst = dao.ingredients(start.id).joinToString("\n") { i ->
                listOf(i.amount?.let { Indkoeb.formatMaengde(it).replace("½", "0,5").replace("¼", "0,25").replace("¾", "0,75") }.orEmpty(), i.unit, i.name)
                    .filter { it.isNotBlank() }.joinToString(" ")
            }
        }
    }

    Dialog(onDismissRequest = paaLuk, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.markerAktivitet().width(1000.dp)) {
            Column(Modifier.padding(28.dp)) {
                Text(if (start == null) "Ny opskrift" else "Redigér opskrift", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = navn, onValueChange = { navn = it.take(60) }, label = { Text("Navn") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = minutter,
                        onValueChange = { minutter = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Minutter") },
                        singleLine = true,
                        modifier = Modifier.width(140.dp),
                    )
                    AntalVaelger(personer, 1, 10, { personer = it }, "pers.")
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = ingTekst,
                        onValueChange = { ingTekst = it },
                        label = { Text("Ingredienser – én pr. linje, fx \"500 g hakket oksekød\"") },
                        minLines = 10,
                        maxLines = 14,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = trinTekst,
                        onValueChange = { trinTekst = it },
                        label = { Text("Fremgangsmåde – ét trin pr. linje") },
                        minLines = 10,
                        maxLines = 14,
                        modifier = Modifier.weight(1.3f),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.align(Alignment.End)) {
                    TextButton(onClick = paaLuk) { Text("Annuller") }
                    Button(enabled = navn.isNotBlank(), onClick = {
                        scope.launch {
                            val id = dao.upsert(
                                RecipeEntity(
                                    id = start?.id ?: 0,
                                    name = navn.trim(),
                                    baseServings = personer,
                                    minutes = minutter.toIntOrNull(),
                                    steps = trinTekst.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n"),
                                    builtIn = start?.builtIn ?: false,
                                )
                            ).let { if (start != null) start.id else it }
                            dao.deleteIngredients(id)
                            dao.insertIngredients(fortolkIngredienser(ingTekst, id))
                            paaGemt(id)
                        }
                    }) { Text("Gem") }
                }
            }
        }
    }
}

private val kendteEnheder = setOf(
    "g", "kg", "dl", "l", "ml", "cl", "spsk", "tsk", "stk", "fed", "dåse", "glas", "pose", "pakke", "bundt", "skiver", "knivspids",
)

fun fortolkIngredienser(tekst: String, opskriftId: Long): List<RecipeIngredientEntity> =
    tekst.lines().map { it.trim() }.filter { it.isNotEmpty() }.mapIndexed { i, linje ->
        val ord = linje.split(Regex("\\s+")).toMutableList()
        val maengde = ord.firstOrNull()?.replace(',', '.')?.let { t ->
            when (t) {
                "½" -> 0.5
                "¼" -> 0.25
                "¾" -> 0.75
                else -> if (t.contains('/')) {
                    val (a, b) = t.split('/', limit = 2)
                    val x = a.toDoubleOrNull()
                    val y = b.toDoubleOrNull()
                    if (x != null && y != null && y != 0.0) x / y else null
                } else t.toDoubleOrNull()
            }
        }
        if (maengde != null) ord.removeAt(0)
        val enhed = if (ord.size > 1 && ord[0].lowercase(Locale.ROOT) in kendteEnheder) ord.removeAt(0).lowercase(Locale.ROOT) else ""
        val navn = ord.joinToString(" ")
        RecipeIngredientEntity(
            recipeId = opskriftId,
            name = navn,
            amount = maengde,
            unit = enhed,
            category = Indkoeb.gaetKategori(navn),
            sortOrder = i,
        )
    }
