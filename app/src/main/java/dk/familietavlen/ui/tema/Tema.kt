package dk.familietavlen.ui.tema

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** "Mørk tavle": skifergrå baggrund, kridtgul accent og høj kontrast. */
object Tavle {
    val baggrund = Color(0xFF15191E)
    val kort = Color(0xFF1F252C)
    val kortHoej = Color(0xFF28303A)
    val streg = Color(0xFF3A444F)
    val tekst = Color(0xFFF1F3F5)
    val tekstDaempet = Color(0xFFA9B4BF)
    val kridt = Color(0xFFF2C14E)
    val groen = Color(0xFF7BC8A4)
    val roed = Color(0xFFF08A7E)
    val blaa = Color(0xFF8AB6F0)

    /** Farver man kan vælge til personer. */
    val personFarver: List<Long> = listOf(
        0xFF8AB6F0, // blå
        0xFFF08A7E, // koral
        0xFF7BC8A4, // grøn
        0xFFF2C14E, // gul
        0xFFC9A0F0, // lilla
        0xFFF5A65B, // orange
        0xFF6FD3D9, // turkis
        0xFFF29AC8, // pink
    )

    /** Farver til sticky notes (dæmpede, så de ikke blænder på den mørke tavle). */
    val noteFarver: List<Long> = listOf(
        0xFFF2D675, 0xFFF4A99B, 0xFFA8DDB5, 0xFFA9C8F2, 0xFFD5B8F2,
    )

    val emojis = listOf(
        "👨", "👩", "🧔", "👱‍♀️", "👦", "👧", "🧒", "👶",
        "🦁", "🐻", "🐼", "🦊", "🐸", "🐱", "🐶", "🦄",
        "⚽", "🚀", "🌟", "🌈", "🎨", "🎸", "🦖", "🐬",
    )
}

fun Long.somFarve(): Color = Color(this.toInt())

private val farver = darkColorScheme(
    primary = Tavle.kridt,
    onPrimary = Color(0xFF1A1A1A),
    primaryContainer = Color(0xFF4A3D17),
    onPrimaryContainer = Tavle.kridt,
    secondary = Tavle.groen,
    onSecondary = Color(0xFF0E1A14),
    secondaryContainer = Color(0xFF24402F),
    onSecondaryContainer = Tavle.groen,
    tertiary = Tavle.blaa,
    background = Tavle.baggrund,
    onBackground = Tavle.tekst,
    surface = Tavle.kort,
    onSurface = Tavle.tekst,
    surfaceVariant = Tavle.kortHoej,
    onSurfaceVariant = Tavle.tekstDaempet,
    surfaceContainer = Tavle.kort,
    surfaceContainerHigh = Tavle.kortHoej,
    surfaceContainerHighest = Color(0xFF323B46),
    surfaceContainerLow = Color(0xFF1A1F25),
    surfaceContainerLowest = Tavle.baggrund,
    outline = Tavle.streg,
    outlineVariant = Color(0xFF2E3640),
    error = Tavle.roed,
    onError = Color(0xFF1A1A1A),
)

// Store skriftstørrelser, så tavlen kan læses på flere meters afstand.
private val skrift = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light, fontSize = 96.sp, lineHeight = 100.sp),
    displayMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light, fontSize = 64.sp, lineHeight = 70.sp),
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 44.sp, lineHeight = 50.sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 38.sp, lineHeight = 44.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 38.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 30.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 30.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 20.sp, lineHeight = 27.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 18.sp, lineHeight = 24.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 26.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 24.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
)

private val former = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun FamilieTema(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = farver, typography = skrift, shapes = former, content = content)
}
