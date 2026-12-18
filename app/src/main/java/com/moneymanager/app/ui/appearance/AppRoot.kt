package com.moneymanager.app.ui.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.rememberPlatformOverscrollFactory
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.moneymanager.app.ui.modern.navigation.ModernRoot
import com.moneymanager.app.ui.components.LocalMmGlassEnabled
import com.moneymanager.app.ui.components.LocalMmGlassUserEnabled
import com.moneymanager.app.ui.theme.ModernSystemColors
import com.moneymanager.app.ui.theme.ModernTheme
import com.moneymanager.app.ui.theme.MmColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Modern UI is now the only UI of Money Manager.
 */
@Composable
fun AppRoot(
    appearance: MmAppearance = MmAppearance.MODERN,
    darkTheme: Boolean,
    glassEnabled: Boolean = true,
    // Legacy parameter kept for compatibility; dark mode is unified to AMOLED-black.
    amoledEnabled: Boolean = darkTheme
) {
    ModernTheme(darkTheme = darkTheme, amoledEnabled = amoledEnabled) {
        CompositionLocalProvider(
            LocalMmGlassEnabled provides glassEnabled,
            LocalMmGlassUserEnabled provides glassEnabled
        ) {
            // Keep the platform stretch effect enabled across every scrollable in the app.
            // Android 12+ renders the native elastic stretch; older supported versions retain
            // a restrained brand-coloured edge glow instead of silently disabling overscroll.
            val overscrollFactory = rememberPlatformOverscrollFactory(
                glowColor = MmColors.brand.copy(alpha = 0.20f),
                glowDrawPadding = PaddingValues(horizontal = 8.dp)
            )
            CompositionLocalProvider(LocalOverscrollFactory provides overscrollFactory) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MmColors.background)
                ) {
                    ModernRoot()
                }
            }
        }
    }
}

/**
 * Window navigation-bar colour for the active look.
 */
fun navigationBarColor(
    appearance: MmAppearance = MmAppearance.MODERN,
    darkTheme: Boolean,
    // Legacy parameter kept for compatibility; dark mode is unified to AMOLED-black.
    amoledEnabled: Boolean = darkTheme
): Int {
    return ModernSystemColors.background(isLight = !darkTheme, amoled = darkTheme).toArgb()
}
