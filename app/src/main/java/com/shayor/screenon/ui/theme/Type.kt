package com.shayor.screenon.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.shayor.screenon.R

/**
 * Outfit: round, open shapes drawn with an even line, which suit the glass. Cut down to Latin, so
 * anything else falls back to the system's font. Its licence is in licenses/Outfit-OFL.txt.
 */
val Outfit = FontFamily(
    Font(R.font.outfit_light, FontWeight.Light),
    Font(R.font.outfit_regular, FontWeight.Normal),
    Font(R.font.outfit_medium, FontWeight.Medium),
)

val Typography = Typography().run {
    copy(bodyLarge = bodyLarge.copy(fontFamily = Outfit))
}
