package dev.setu.mobile

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** The palette of the selected design (prototype.css). Light only, like the design. */
private val SetuColors = lightColorScheme(
    primary = Color(color = 0xFF704266),
    onPrimary = Color.White,
    primaryContainer = Color(color = 0xFFF0DFEB),
    onPrimaryContainer = Color(color = 0xFF422C3B),
    secondary = Color(color = 0xFF663B5C),
    onSecondary = Color.White,
    secondaryContainer = Color(color = 0xFFF2E1EB),
    onSecondaryContainer = Color(color = 0xFF663B5C),
    tertiary = Color(color = 0xFF355A42),
    onTertiary = Color.White,
    tertiaryContainer = Color(color = 0xFFE7F0E4),
    onTertiaryContainer = Color(color = 0xFF355A42),
    error = Color(color = 0xFF923247),
    onError = Color.White,
    errorContainer = Color(color = 0xFFF9E1E7),
    onErrorContainer = Color(color = 0xFF923247),
    background = Color(color = 0xFFFCF6EE),
    onBackground = Color(color = 0xFF30262C),
    surface = Color(color = 0xFFFCF6EE),
    onSurface = Color(color = 0xFF30262C),
    surfaceVariant = Color(color = 0xFFF2E1EB),
    onSurfaceVariant = Color(color = 0xFF62515B),
    surfaceContainerLowest = Color(color = 0xFFFFFAF4),
    surfaceContainerLow = Color(color = 0xFFFFFAF4),
    surfaceContainer = Color(color = 0xFFF8EFE6),
    surfaceContainerHigh = Color(color = 0xFFFFFAF4),
    surfaceContainerHighest = Color(color = 0xFFFFFAF4),
    outline = Color(color = 0xFF8A6F80),
    outlineVariant = Color(color = 0xFFE7D6D9),
)

private val SetuShapes = Shapes(
    small = RoundedCornerShape(11.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(24.dp),
)

private val SetuTypography = Typography().run {
    copy(
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.Bold),
        titleSmall = titleSmall.copy(fontWeight = FontWeight.Bold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.Bold),
    )
}

@Composable
fun SetuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SetuColors,
        shapes = SetuShapes,
        typography = SetuTypography,
        content = content,
    )
}
