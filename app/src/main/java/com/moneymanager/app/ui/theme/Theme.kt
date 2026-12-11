package com.moneymanager.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Colors
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Shapes
import androidx.compose.material.Typography
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneymanager.app.ui.components.MmSquircleShape

// One UI 9 inspired - clean, restrained, modern.
//
// The colour system is deliberately small and semantic. Neutral surfaces carry almost the
// whole interface; the forest-green brand is reserved for primary actions and selected states;
// income, expense, transfer and warning each keep their own fixed colour. Nothing here is
// user-selectable, so every screen inherits exactly the same language.

// ---------------------------------------------------------------------------------------------
// Fixed light palette
// ---------------------------------------------------------------------------------------------
internal val LightBackground = Color(0xFFF4F6F3)
internal val LightSurface = Color(0xFFFFFFFF)
internal val LightSurfaceContainer = Color(0xFFF0F2EF)
internal val LightSurfaceContainerHigh = Color(0xFFE7ECE6)
internal val LightOutline = Color(0xFFD6DED7)
internal val LightOutlineVariant = Color(0xFFE1E7E1)
internal val LightTextPrimary = Color(0xFF17211C)
// #66716A is the requested secondary tone; the supporting tone is a shade deeper so small
// captions still clear 4.5:1 on the green-grey containers, not only on white.
internal val LightTextSecondary = Color(0xFF5E6961)
internal val LightTextTertiary = Color(0xFF66716A)
internal val LightSelected = Color(0xFFE8F1EB)
internal val LightDisabled = Color(0xFF929B94)

// ---------------------------------------------------------------------------------------------
// Fixed dark palette
// ---------------------------------------------------------------------------------------------
internal val DarkBackground = Color(0xFF111713)
internal val DarkSurface = Color(0xFF1A211D)
internal val DarkSurfaceContainer = Color(0xFF1F2822)
internal val DarkSurfaceContainerHigh = Color(0xFF222B25)
internal val DarkOutline = Color(0xFF303B33)
internal val DarkOutlineVariant = Color(0xFF29332C)
internal val DarkTextPrimary = Color(0xFFF1F5F1)
internal val DarkTextSecondary = Color(0xFFA5B1A8)
internal val DarkTextTertiary = Color(0xFF8E9A91)
internal val DarkSelected = Color(0xFF20382B)
internal val DarkDisabled = Color(0xFF778078)

// ---------------------------------------------------------------------------------------------
// AMOLED black: a pure-black canvas with a deliberate three-step surface hierarchy so cards and
// elevated content never disappear. The borders stay subtle but visible against #000000.
// ---------------------------------------------------------------------------------------------
internal val AmoledBackground = Color(0xFF000000)
internal val AmoledSurface = Color(0xFF101010)
internal val AmoledSurfaceContainer = Color(0xFF141414)
internal val AmoledSurfaceContainerHigh = Color(0xFF181818)
internal val AmoledOutline = Color(0xFF2A2A2A)
internal val AmoledOutlineVariant = Color(0xFF212121)
internal val AmoledSelected = Color(0xFF17261D)

/**
 * Pure-black surfaces, applied only while dark mode is on.
 */
val LocalMmAmoledEnabled = staticCompositionLocalOf { false }

// ---------------------------------------------------------------------------------------------
// Brand + semantic colours (fixed; never user-selectable)
// ---------------------------------------------------------------------------------------------
internal val BrandLight = Color(0xFF176B45)
internal val BrandDark = Color(0xFF65C58A)
/** Solid primary-action fill. The dark fill is deep enough to keep white labels accessible. */
internal val BrandFillLight = Color(0xFF176B45)
internal val BrandFillDark = Color(0xFF2E7D57)
internal val OnPrimary = Color(0xFFFFFFFF)

internal val IncomeLight = Color(0xFF176B45)
internal val IncomeDark = Color(0xFF65C58A)
internal val ExpenseLight = Color(0xFFB84040)
internal val ExpenseDark = Color(0xFFF08A83)
internal val TransferLight = Color(0xFF326B9A)
internal val TransferDark = Color(0xFF83B7E0)
internal val WarningLight = Color(0xFF946313)
internal val WarningDark = Color(0xFFE6B65C)

/** Neutral single-series chart colour, so a timeline is not painted in the action green. */
internal val ChartSeriesLight = Color(0xFF4A7693)
internal val ChartSeriesDark = Color(0xFF8FB6CF)

// ---------------------------------------------------------------------------------------------
// Category palette: coordinated, muted and distinct. Green is one category among twelve, never
// the chart background. The light list is the stored default; the dark list brightens each hue
// just enough to stay legible on #111713 without turning into a neon rainbow.
// ---------------------------------------------------------------------------------------------
internal val CategoryLight = listOf(
    Color(0xFFA8554C), Color(0xFF2F7A57), Color(0xFFA87A2C), Color(0xFF3B7099),
    Color(0xFF7C6A56), Color(0xFF8A5A44), Color(0xFF2F827B), Color(0xFF586A96),
    Color(0xFFA05672), Color(0xFF64804A), Color(0xFFA76C2C), Color(0xFF5C6E7B)
)
internal val CategoryDark = listOf(
    Color(0xFFD98A80), Color(0xFF65C58A), Color(0xFFD9B36A), Color(0xFF7FB4DC),
    Color(0xFFB7A791), Color(0xFFC89679), Color(0xFF6FC7BE), Color(0xFF93A7D6),
    Color(0xFFD98FA9), Color(0xFF9DBA7E), Color(0xFFD9A05E), Color(0xFF95A9B7)
)

val MMGreenDark: Color = Color(0xFF1C1C1E)
val MMWhite: Color = Color(0xFFFFFFFF)

object MmColors {
    const val isModern: Boolean = true

    private val light: Boolean
        @Composable get() = MaterialTheme.colors.isLight

    private val amoled: Boolean
        @Composable get() = !light && LocalMmAmoledEnabled.current

    // ---- Surfaces ---------------------------------------------------------------------------
    val background: Color @Composable get() = when {
        light -> LightBackground
        amoled -> AmoledBackground
        else -> DarkBackground
    }
    val backdrop: Color @Composable get() = background
    val surface: Color @Composable get() = when {
        light -> LightSurface
        amoled -> AmoledSurface
        else -> DarkSurface
    }
    val surfaceContainer: Color @Composable get() = when {
        light -> LightSurfaceContainer
        amoled -> AmoledSurfaceContainer
        else -> DarkSurfaceContainer
    }
    val surfaceContainerHigh: Color @Composable get() = when {
        light -> LightSurfaceContainerHigh
        amoled -> AmoledSurfaceContainerHigh
        else -> DarkSurfaceContainerHigh
    }
    val surfaceMuted: Color @Composable get() = surfaceContainer
    val surfaceElevated: Color @Composable get() = surfaceContainerHigh

    val divider: Color @Composable get() = when {
        light -> LightOutlineVariant
        amoled -> AmoledOutlineVariant
        else -> DarkOutlineVariant
    }
    val outline: Color @Composable get() = when {
        light -> LightOutline
        amoled -> AmoledOutline
        else -> DarkOutline
    }
    val hairline: Color @Composable get() = outline
    val cardBorder: Color @Composable get() = outline

    // ---- Text -------------------------------------------------------------------------------
    val textPrimary: Color @Composable get() = when {
        light -> LightTextPrimary
        else -> DarkTextPrimary
    }
    val textSecondary: Color @Composable get() = when {
        light -> LightTextSecondary
        else -> DarkTextSecondary
    }
    val textTertiary: Color @Composable get() = when {
        light -> LightTextTertiary
        else -> DarkTextTertiary
    }
    val disabled: Color @Composable get() = if (light) LightDisabled else DarkDisabled

    // ---- Brand + selection ------------------------------------------------------------------
    /** Text/icon/stroke brand colour. Use [brandFill] when painting a filled primary control. */
    val brand: Color @Composable get() = if (light) BrandLight else BrandDark
    /** Solid primary fill that always carries white foreground. */
    val brandFill: Color @Composable get() = if (light) BrandFillLight else BrandFillDark
    /** Subtle selected-control background, never a large saturated capsule. */
    val selection: Color @Composable get() = when {
        light -> LightSelected
        amoled -> AmoledSelected
        else -> DarkSelected
    }
    val onBrand: Color get() = OnPrimary
    val onBrandContainer: Color @Composable get() = brand

    // Backwards-compatible semantic aliases used throughout the modern UI.
    val accent: Color @Composable get() = brand
    val accentFill: Color @Composable get() = brandFill
    val accentGlow: Color @Composable get() = brand
    val onAccent: Color get() = OnPrimary

    // ---- Financial semantics ----------------------------------------------------------------
    val income: Color @Composable get() = if (light) IncomeLight else IncomeDark
    val expense: Color @Composable get() = if (light) ExpenseLight else ExpenseDark
    val warning: Color @Composable get() = if (light) WarningLight else WarningDark
    /** Neutral blue for transfers and refunds; never used for category names or icons. */
    val transfer: Color @Composable get() = if (light) TransferLight else TransferDark
    val info: Color @Composable get() = transfer
    val positive: Color @Composable get() = income
    val negative: Color @Composable get() = expense
    /** Explicit "Not a spend" rows keep the ordinary foreground in both appearances. */
    val notSpend: Color @Composable get() = textPrimary

    val chartSeries: Color @Composable get() = if (light) ChartSeriesLight else ChartSeriesDark

    // ---- Content-safe brand gradients -------------------------------------------------------
    // Used only by the legacy chrome that still renders a coloured header; modern dashboard
    // content uses neutral surfaces. Deep forest-to-graphite keeps white labels readable.
    val brandGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF2C7A55), Color(0xFF176B45), Color(0xFF104C32))
    } else {
        listOf(Color(0xFF1E5C3D), Color(0xFF17462F), Color(0xFF0F2A1D))
    }
    val glassChromeGradient: List<Color> @Composable get() = when {
        amoled -> listOf(AmoledSurfaceContainerHigh, AmoledSurface, AmoledSurfaceContainer)
        light -> listOf(Color(0xFFF6F8F5), Color(0xFFEDF1EC), Color(0xFFE6EBE4))
        else -> listOf(Color(0xFF242E27), Color(0xFF1C251F), Color(0xFF151C18))
    }
    val heroGradient: List<Color> @Composable get() = brandGradient
    val glassHeroGradient: List<Color> @Composable get() = heroGradient
    val cardHeaderGradient: List<Color> @Composable get() = brandGradient

    val categoryPalette: List<Color> @Composable get() = if (light) CategoryLight else CategoryDark

    // Keep for compatibility
    val glassSurface: Color @Composable get() = surface
    val glassRaised: Color @Composable get() = surfaceContainerHigh
    val glassMuted: Color @Composable get() = surfaceContainer
    val glassOutline: Color @Composable get() = outline
    val glassHighlight: Color @Composable get() = Color.Transparent
    val glassEdge: Color @Composable get() = outline
    val glassRim: Color @Composable get() = outline
    val glassSurfaceFill: Color @Composable get() = surface
    val glassRaisedFill: Color @Composable get() = surfaceContainerHigh
    val glassEdgeColor: Color @Composable get() = outline
    val glassRimColor: Color @Composable get() = outline
}

object MmSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    val screen = 20.dp
    val card = 16.dp
    val touchTarget = 48.dp
    val radiusCard = 26.dp
    val radiusRow = 20.dp
    val radiusField = 18.dp
    val radiusSheet = 32.dp
}

object MmShape {
    val card: androidx.compose.foundation.shape.CornerBasedShape @Composable get() = MmSquircleShape(MmSpacing.radiusCard)
    val row: androidx.compose.foundation.shape.CornerBasedShape @Composable get() = MmSquircleShape(MmSpacing.radiusRow)
    val field: androidx.compose.foundation.shape.CornerBasedShape @Composable get() = MmSquircleShape(MmSpacing.radiusField)
    val segment: RoundedCornerShape @Composable get() = RoundedCornerShape(999.dp)
    val sheet: androidx.compose.foundation.shape.CornerBasedShape @Composable get() = MmSquircleShape(
        topStart = androidx.compose.foundation.shape.CornerSize(MmSpacing.radiusSheet),
        topEnd = androidx.compose.foundation.shape.CornerSize(MmSpacing.radiusSheet),
        bottomEnd = androidx.compose.foundation.shape.CornerSize(0.dp),
        bottomStart = androidx.compose.foundation.shape.CornerSize(0.dp)
    )
}

object MmType {
    private const val TABULAR_NUMS = "tnum"

    val screenTitle: TextStyle @Composable get() = TextStyle(
        fontSize = 30.sp, lineHeight = 37.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp
    )
    val sectionTitle: TextStyle @Composable get() = TextStyle(
        fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.25).sp
    )
    val body: TextStyle @Composable get() = TextStyle(fontSize = 16.sp, lineHeight = 24.sp)
    val label: TextStyle @Composable get() = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
    val caption: TextStyle @Composable get() = TextStyle(fontSize = 13.sp, lineHeight = 18.sp)
    val amountHero: TextStyle @Composable get() = TextStyle(
        fontSize = 44.sp, lineHeight = 52.sp, fontWeight = FontWeight.Bold,
        letterSpacing = (-1.2).sp, fontFeatureSettings = TABULAR_NUMS
    )
    val amountLarge: TextStyle @Composable get() = TextStyle(
        fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp, fontFeatureSettings = TABULAR_NUMS
    )
    val amountRow: TextStyle @Composable get() = TextStyle(
        fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR_NUMS
    )
    val amountTile: TextStyle @Composable get() = TextStyle(
        fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR_NUMS
    )
}

object ModernSystemColors {
    fun background(isLight: Boolean, amoled: Boolean = false): Color = when {
        isLight -> LightBackground
        amoled -> AmoledBackground
        else -> DarkBackground
    }
}

@Composable
fun ModernTheme(
    darkTheme: Boolean = false,
    amoledEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val amoled = darkTheme && amoledEnabled
    val colors: Colors = if (darkTheme) {
        darkColors(
            primary = BrandDark,
            primaryVariant = BrandDark,
            secondary = BrandDark,
            background = if (amoled) AmoledBackground else DarkBackground,
            surface = if (amoled) AmoledSurface else DarkSurface,
            error = ExpenseDark,
            onPrimary = OnPrimary,
            onSecondary = OnPrimary,
            onBackground = DarkTextPrimary,
            onSurface = DarkTextPrimary,
            onError = OnPrimary
        )
    } else {
        lightColors(
            primary = BrandLight,
            primaryVariant = BrandLight,
            secondary = BrandLight,
            background = LightBackground,
            surface = LightSurface,
            error = ExpenseLight,
            onPrimary = OnPrimary,
            onSecondary = OnPrimary,
            onBackground = LightTextPrimary,
            onSurface = LightTextPrimary,
            onError = OnPrimary
        )
    }
    CompositionLocalProvider(LocalMmAmoledEnabled provides amoled) {
        MaterialTheme(
            colors = colors,
            shapes = Shapes(
                small = RoundedCornerShape(10.dp),
                medium = RoundedCornerShape(12.dp),
                large = RoundedCornerShape(16.dp)
            ),
            typography = Typography(
                h4 = TextStyle(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp),
                h5 = TextStyle(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp),
                h6 = TextStyle(fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
                subtitle1 = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
                subtitle2 = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
                body1 = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
                body2 = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                caption = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
                button = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
            ),
            content = content
        )
    }
}

// Palette colours (kept for the legacy screens and shared category artwork).
val MmPaletteLightIncome = Color(0xFF176B45)
val MmPaletteDarkIncome = Color(0xFF65C58A)
val MmPaletteLightExpense = Color(0xFFB84040)
val MmPaletteDarkExpense = Color(0xFFF08A83)
val MmPaletteLightOnAccent = Color(0xFFFFFFFF)
val MmPaletteDarkOnAccent = Color(0xFFFFFFFF)
val MmPaletteLightWarning = Color(0xFF946313)
val MmPaletteDarkWarning = Color(0xFFE6B65C)
val MmPaletteLightAmberDue = Color(0xFF946313)
val MmPaletteDarkAmberDue = Color(0xFFE6B65C)
val MmPaletteLightMaroonOverdue = Color(0xFFB84040)
val MmPaletteDarkMaroonOverdue = Color(0xFFF08A83)
val MmPaletteLightCyan = Color(0xFF326B9A)
val MmPaletteDarkCyan = Color(0xFF83B7E0)
val MmPaletteLightPurple = Color(0xFF586A96)
val MmPaletteDarkPurple = Color(0xFF93A7D6)
val MmPaletteLightTextPrimary = Color(0xFF17211C)
val MmPaletteDarkTextPrimary = Color(0xFFF1F5F1)
val MmPaletteLightTextSecondary = Color(0xFF5E6961)
val MmPaletteDarkTextSecondary = Color(0xFFA5B1A8)
val MmPaletteLightTextTertiary = Color(0xFF66716A)
val MmPaletteDarkTextTertiary = Color(0xFF8E9A91)
val MmPaletteLightSurfaceMuted = Color(0xFFF0F2EF)
val MmPaletteDarkSurfaceMuted = Color(0xFF1F2822)
val MmPaletteLightOutline = Color(0xFFD6DED7)
val MmPaletteDarkOutline = Color(0xFF303B33)
val MmPaletteLightDivider = Color(0xFFE1E7E1)
val MmPaletteDarkDivider = Color(0xFF29332C)
val MmPaletteLightBackground = Color(0xFFF4F6F3)
val MmPaletteDarkBackground = Color(0xFF111713)
val MmPaletteLightSurface = Color(0xFFFFFFFF)
val MmPaletteDarkSurface = Color(0xFF1A211D)
val MmPaletteLightBrown = Color(0xFF8A5A44)
val MmPaletteDarkBrown = Color(0xFFC89679)
