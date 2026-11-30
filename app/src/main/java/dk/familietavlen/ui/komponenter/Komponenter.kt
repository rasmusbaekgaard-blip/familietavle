package dk.familietavlen.ui.komponenter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.ui.tema.somFarve

/** Et kort på tavlen med overskrift og indhold der kan scrolle internt. */
@Composable
fun TavleKort(
    titel: String,
    ikon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    handling: (@Composable () -> Unit)? = null,
    indhold: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(ikon, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    titel,
                    style = MaterialTheme.typography.titleLarge,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (handling != null) handling()
            }
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                content = indhold,
            )
        }
    }
}

@Composable
fun ProfilAvatar(profil: ProfileEntity?, stoerrelse: Dp = 44.dp, valgt: Boolean = false) {
    val farve = profil?.colorArgb?.somFarve() ?: MaterialTheme.colorScheme.outline
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(stoerrelse)
            .background(farve.copy(alpha = 0.25f), CircleShape)
            .border(if (valgt) 3.dp else 2.dp, farve, CircleShape),
    ) {
        Text(profil?.emoji ?: "?", fontSize = (stoerrelse.value * 0.5f).sp)
    }
}

/** Lille farvet prik – fx foran en kalenderbegivenhed. */
@Composable
fun Prik(farve: Color, stoerrelse: Dp = 14.dp) {
    Box(Modifier.size(stoerrelse).background(farve, CircleShape))
}

@Composable
fun TomTekst(tekst: String) {
    Text(
        tekst,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Vises for faner, der bygges i en senere fase. */
@Composable
fun KommerSnart(titel: String, ikon: ImageVector, fase: Int, beskrivelse: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(ikon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(96.dp))
        Spacer(Modifier.height(16.dp))
        Text(titel, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Kommer i fase $fase",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            beskrivelse,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(640.dp),
        )
    }
}

/** Overskrift i indstillinger og lignende lister. */
@Composable
fun SektionsTitel(tekst: String, modifier: Modifier = Modifier) {
    Text(
        tekst,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 24.dp, bottom = 8.dp),
    )
}
