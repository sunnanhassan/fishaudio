package com.voicecloner.celebritycloner.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.voicecloner.celebritycloner.resources.Res
import com.voicecloner.celebritycloner.resources.poppins_bold
import com.voicecloner.celebritycloner.resources.poppins_medium
import com.voicecloner.celebritycloner.resources.poppins_regular
import com.voicecloner.celebritycloner.resources.poppins_semibold
import org.jetbrains.compose.resources.Font

// Poppins, SIL Open Font License (see licenses/Poppins-OFL.txt).
@Composable
private fun poppins() = FontFamily(
    Font(Res.font.poppins_regular, FontWeight.Normal),
    Font(Res.font.poppins_medium, FontWeight.Medium),
    Font(Res.font.poppins_semibold, FontWeight.SemiBold),
    // ExtraBold requests fall back to this closest weight.
    Font(Res.font.poppins_bold, FontWeight.Bold),
)

/** Every Material text style uses Poppins; sizes and weights below override the defaults. */
@Composable
fun appTypography(): Typography {
    val family = poppins()
    val base = Typography()
    fun TextStyle.p(weight: FontWeight? = null, size: Int? = null) = copy(
        fontFamily = family,
        fontWeight = weight ?: fontWeight,
        fontSize = size?.sp ?: fontSize,
    )
    return Typography(
        displayLarge = base.displayLarge.p(FontWeight.ExtraBold, 40),
        displayMedium = base.displayMedium.p(),
        displaySmall = base.displaySmall.p(),
        headlineLarge = base.headlineLarge.p(FontWeight.Bold, 28),
        headlineMedium = base.headlineMedium.p(FontWeight.Bold),
        headlineSmall = base.headlineSmall.p(FontWeight.SemiBold),
        titleLarge = base.titleLarge.p(FontWeight.SemiBold, 22),
        titleMedium = base.titleMedium.p(FontWeight.SemiBold, 18),
        titleSmall = base.titleSmall.p(FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.p(FontWeight.Normal, 16),
        bodyMedium = base.bodyMedium.p(FontWeight.Normal, 14),
        bodySmall = base.bodySmall.p(),
        labelLarge = base.labelLarge.p(FontWeight.Medium),
        labelMedium = base.labelMedium.p(FontWeight.Medium),
        labelSmall = base.labelSmall.p(FontWeight.Medium, 11),
    )
}
