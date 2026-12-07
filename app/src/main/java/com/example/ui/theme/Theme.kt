package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BlackGoldColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = ObsidianBlack,
    primaryContainer = OnyxElevated,
    onPrimaryContainer = ChampagneGold,
    secondary = ChampagneGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = OnyxCard,
    onSecondaryContainer = IvoryText,
    tertiary = MicEmerald,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = IvoryText,
    surface = CharcoalSurface,
    onSurface = IvoryText,
    surfaceVariant = OnyxCard,
    onSurfaceVariant = ChampagneMuted,
    outline = GoldBorder,
    error = AlertCrimson,
    onError = IvoryText
)

@Composable
fun BlackVoiceChatTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BlackGoldColorScheme,
        typography = Typography,
        content = content
    )
}
