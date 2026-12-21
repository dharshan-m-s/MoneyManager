package com.moneymanager.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Colors
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Shapes
import androidx.compose.material.Typography
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneymanager.app.ui.components.MmSquircleShape

// Warm porcelain + neutral graphite + muted slate-petrol.
//
// The palette is deliberately quiet. Neutral surfaces carry almost the whole interface; the
// slate-petrol brand is reserved for identity, navigation and primary actions. Income, expense,
// transfer and warning each keep their own fixed colour, and the switch keeps iOS green. Nothing
// here is user-selectable, so every screen inherits exactly the same language in Light and Dark.

// ---------------------------------------------------------------------------------------------
// Light: warm porcelain canvas, crisp white paper, cool graphite ink.
// ---------------------------------------------------------------------------------------------
internal val LightBackground = Color(0xFFF5F5F2)
internal val LightSurface = Color(0xFFFFFFFF)
internal val LightSurfaceContainer = Color(0xFFF0F1EE)
internal val LightSurfaceContainerHigh = Color(0xFFE7E9E6)
internal val LightOutline = Color(0xFFDCE1DC)
internal val LightOutlineVariant = Color(0xFFE5E8E5)
internal val LightTextPrimary = Color(0xFF202729)
internal val LightTextSecondary = Color(0xFF6C7475)
internal val LightTextTertiary = Color(0xFF92999A)
internal val LightSelected = Color(0xFFE7EFF0)
internal val LightDisabled = Color(0xFFA6ACAB)
internal val LightSwitchTrackOff = Color(0xFFD8DCD9)

// ---------------------------------------------------------------------------------------------
// Dark foregrounds for Material's own text roles. Surfaces come from the pure-black ladder below.
// ---------------------------------------------------------------------------------------------
internal val DarkTextPrimary = Color(0xFFF1F3F2)
internal val DarkTextSecondary = Color(0xFFB7C2C1)

// ---------------------------------------------------------------------------------------------
// Dark: genuine pure-black canvas with a three-step near-black surface ladder. Borders stay
// visible but quiet so cards do not disappear into the black page.
// ---------------------------------------------------------------------------------------------
internal val AmoledBackground = Color(0xFF000000)
internal val AmoledSurface = Color(0xFF111718)
internal val AmoledSurfaceContainer = Color(0xFF192122)
internal val AmoledSurfaceContainerHigh = Color(0xFF222C2D)
internal val AmoledOutline = Color(0xFF3B494A)
internal val AmoledOutlineVariant = Color(0xFF303B3C)
internal val AmoledDisabled = Color(0xFF879392)
internal val AmoledSwitchTrackOff = Color(0xFF2A3234)

// ---------------------------------------------------------------------------------------------
// Brand + semantic colours (fixed; never user-selectable)
// ---------------------------------------------------------------------------------------------
internal val BrandLight = Color(0xFF176B65)
internal val BrandDark = Color(0xFF67DCC3)
internal val BrandPressedLight = Color(0xFF12564F)
internal val BrandPressedDark = Color(0xFF8CEBD7)
internal val BrandSubtleLight = Color(0xFFDDF2EC)
internal val BrandSubtleAmoled = Color(0xFF183A35)

/** Foregrounds that sit on a filled brand/semantic surface. Dark mode uses ink on light slate. */
internal val OnBrandLight = Color(0xFFFFFFFF)
internal val OnBrandDark = Color(0xFF0E1416)

internal val IncomeLight = Color(0xFF21865B)
internal val IncomeDark = Color(0xFF65D39A)
internal val ExpenseLight = Color(0xFFB84343)
internal val ExpenseDark = Color(0xFFF18B83)
internal val TransferLight = Color(0xFF477DA5)
internal val TransferDark = Color(0xFF85B9DF)
internal val WarningLight = Color(0xFF986B23)
internal val WarningDark = Color(0xFFE7B85F)
internal val SwitchEnabledLight = Color(0xFF34C759)
internal val SwitchEnabledDark = Color(0xFF30D158)

/**
 * The floating Add orb keeps a deeper slate than the text brand in dark mode, because the orb
 * always carries a white plus. These fills stay dark enough for white to remain legible while
 * still reading as the same slate-petrol family.
 */
internal val AddOrbFillLight = BrandLight
internal val AddOrbFillAmoled = Color(0xFF285D54)
internal val OnAddOrb = Color(0xFFFFFFFF)

/** Neutral single-series chart colour, so a timeline is not painted in the action slate. */
internal val ChartSeriesLight = Color(0xFF5B8499)
internal val ChartSeriesDark = Color(0xFF8BDCCB)

// ---------------------------------------------------------------------------------------------
// Category palette: coordinated, muted and distinct. The brand slate is one hue among twelve,
// never the chart background. The dark list brightens each hue just enough to stay legible on
// #111416 without turning into a neon rainbow.
// ---------------------------------------------------------------------------------------------
internal val CategoryLight = listOf(
    Color(0xFFA8554C), Color(0xFF2F7D6B), Color(0xFFA87A2C), Color(0xFF3F7295),
    Color(0xFF7C6A56), Color(0xFF8A5A44), Color(0xFF2F827B), Color(0xFF586A96),
    Color(0xFFA05672), Color(0xFF64804A), Color(0xFFA76C2C), Color(0xFF5C6E7B)
)
internal val CategoryDark = listOf(
    Color(0xFFD98A80), Color(0xFF65C7B0), Color(0xFFD9B36A), Color(0xFF82B4DA),
    Color(0xFFB7A791), Color(0xFFC89679), Color(0xFF6FC7BE), Color(0xFF93A7D6),
    Color(0xFFD98FA9), Color(0xFF9DBA7E), Color(0xFFD9A05E), Color(0xFF95A9B7)
)

val MMGreenDark: Color = Color(0xFF1C1C1E)
val MMWhite: Color = Color(0xFFFFFFFF)

object MmColors {
    const val isModern: Boolean = true

    private val light: Boolean
        @Composable get() = MaterialTheme.colors.isLight

    // Dark is the unified AMOLED-black appearance; there is no third user-facing mode.

    // ---- Surfaces ---------------------------------------------------------------------------
    val background: Color @Composable get() = if (light) LightBackground else AmoledBackground
    val canvas: Color @Composable get() = background
    val backdrop: Color @Composable get() = background
    val surface: Color @Composable get() = if (light) LightSurface else AmoledSurface
    val surfaceContainer: Color @Composable get() = if (light) LightSurfaceContainer else AmoledSurfaceContainer
    val surfaceContainerHigh: Color @Composable get() = if (light) LightSurfaceContainerHigh else AmoledSurfaceContainerHigh
    val surfaceMuted: Color @Composable get() = surfaceContainer
    val surfaceElevated: Color @Composable get() = surfaceContainerHigh

    val divider: Color @Composable get() = if (light) LightOutlineVariant else AmoledOutlineVariant
    val outline: Color @Composable get() = if (light) LightOutline else AmoledOutline
    val hairline: Color @Composable get() = outline
    val cardBorder: Color @Composable get() = outline

    // ---- Text -------------------------------------------------------------------------------
    val textPrimary: Color @Composable get() = if (light) LightTextPrimary else DarkTextPrimary
    val textSecondary: Color @Composable get() = if (light) LightTextSecondary else DarkTextSecondary
    val textTertiary: Color @Composable get() = if (light) LightTextTertiary else AmoledDisabled
    val disabled: Color @Composable get() = if (light) LightDisabled else AmoledDisabled

    // ---- Brand + selection ------------------------------------------------------------------
    /** Text/icon/stroke brand colour. Use [brandFill] when painting a filled primary control. */
    val brand: Color @Composable get() = if (light) BrandLight else BrandDark
    val brandPressed: Color @Composable get() = if (light) BrandPressedLight else BrandPressedDark
    /** Subtle selected-control background, never a large saturated capsule. */
    val brandSubtle: Color @Composable get() = if (light) BrandSubtleLight else BrandSubtleAmoled
    /** Solid primary fill. Light mode is deep slate with white ink; dark is light slate. */
    val brandFill: Color @Composable get() = brand
    /** Ink that always contrasts with [brandFill] and the other filled semantic colours. */
    val onBrand: Color @Composable get() = if (light) OnBrandLight else OnBrandDark
    /** Background for the selected navigation tab. */
    val selection: Color @Composable get() = brandSubtle
    val onBrandContainer: Color @Composable get() = brand

    // Backwards-compatible semantic aliases used throughout the modern UI.
    val accent: Color @Composable get() = brand
    val accentFill: Color @Composable get() = brandFill
    val accentGlow: Color @Composable get() = brand
    val onAccent: Color @Composable get() = onBrand

    // ---- Financial semantics ----------------------------------------------------------------
    val income: Color @Composable get() = if (light) IncomeLight else IncomeDark
    val expense: Color @Composable get() = if (light) ExpenseLight else ExpenseDark
    val warning: Color @Composable get() = if (light) WarningLight else WarningDark
    /** Neutral blue for transfers and refunds; never used for category names or icons. */
    val transfer: Color @Composable get() = if (light) TransferLight else TransferDark
    val info: Color @Composable get() = transfer
    val positive: Color @Composable get() = income
    val negative: Color @Composable get() = expense
    val success: Color @Composable get() = income
    val destructive: Color @Composable get() = expense
    /** iOS-style enabled switch track; deliberately independent of the brand. */
    val switchEnabled: Color @Composable get() = if (light) SwitchEnabledLight else SwitchEnabledDark
    val switchTrackOff: Color @Composable get() = if (light) LightSwitchTrackOff else AmoledSwitchTrackOff
    /** Restrained slate-petrol orb that always carries a white glyph. */
    val addOrbFill: Color @Composable get() = if (light) AddOrbFillLight else AddOrbFillAmoled
    val onAddOrb: Color @Composable get() = OnAddOrb
    /** Explicit "Not a spend" rows keep the ordinary foreground in both appearances. */
    val notSpend: Color @Composable get() = textPrimary

    val chartSeries: Color @Composable get() = if (light) ChartSeriesLight else ChartSeriesDark

    // ---- Content-safe brand gradients -------------------------------------------------------
    // Used only by legacy chrome and card headers that still render a coloured header; modern
    // dashboard content uses neutral surfaces. Deep slate keeps white labels readable.
    val brandGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF3B6B7A), Color(0xFF315C6B), Color(0xFF244954))
    } else {
        listOf(Color(0xFF285B52), Color(0xFF1D443E), Color(0xFF142F2C))
    }
    val glassChromeGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFFF8F8F5), Color(0xFFF0F1EE), Color(0xFFE7E9E6))
    } else {
        listOf(AmoledSurfaceContainerHigh, AmoledSurface, AmoledSurfaceContainer)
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
    fun background(isLight: Boolean): Color = if (isLight) LightBackground else AmoledBackground
}

@Composable
fun ModernTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val onPrimary = if (darkTheme) OnBrandDark else OnBrandLight
    val colors: Colors = if (darkTheme) {
        darkColors(
            primary = BrandDark,
            primaryVariant = BrandPressedDark,
            secondary = BrandDark,
            background = AmoledBackground,
            surface = AmoledSurface,
            error = ExpenseDark,
            onPrimary = onPrimary,
            onSecondary = onPrimary,
            onBackground = DarkTextPrimary,
            onSurface = DarkTextPrimary,
            onError = onPrimary
        )
    } else {
        lightColors(
            primary = BrandLight,
            primaryVariant = BrandPressedLight,
            secondary = BrandLight,
            background = LightBackground,
            surface = LightSurface,
            error = ExpenseLight,
            onPrimary = onPrimary,
            onSecondary = onPrimary,
            onBackground = LightTextPrimary,
            onSurface = LightTextPrimary,
            onError = onPrimary
        )
    }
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

// Palette colours (kept for the legacy screens and shared category artwork).
val MmPaletteLightIncome = Color(0xFF21865B)
val MmPaletteDarkIncome = Color(0xFF65D39A)
val MmPaletteLightExpense = Color(0xFFB84343)
val MmPaletteDarkExpense = Color(0xFFF18B83)
val MmPaletteLightOnAccent = Color(0xFFFFFFFF)
val MmPaletteDarkOnAccent = Color(0xFF0E1416)
val MmPaletteLightWarning = Color(0xFF986B23)
val MmPaletteDarkWarning = Color(0xFFE7B85F)
val MmPaletteLightAmberDue = Color(0xFF986B23)
val MmPaletteDarkAmberDue = Color(0xFFE7B85F)
val MmPaletteLightMaroonOverdue = Color(0xFFB84343)
val MmPaletteDarkMaroonOverdue = Color(0xFFF18B83)
val MmPaletteLightCyan = Color(0xFF477DA5)
val MmPaletteDarkCyan = Color(0xFF85B9DF)
val MmPaletteLightPurple = Color(0xFF586A96)
val MmPaletteDarkPurple = Color(0xFF93A7D6)
val MmPaletteLightTextPrimary = Color(0xFF202729)
val MmPaletteDarkTextPrimary = Color(0xFFF1F3F2)
val MmPaletteLightTextSecondary = Color(0xFF6C7475)
val MmPaletteDarkTextSecondary = Color(0xFFA5AEAE)
val MmPaletteLightTextTertiary = Color(0xFF92999A)
val MmPaletteDarkTextTertiary = Color(0xFF778181)
val MmPaletteLightSurfaceMuted = Color(0xFFF0F1EE)
val MmPaletteDarkSurfaceMuted = Color(0xFF202629)
val MmPaletteLightOutline = Color(0xFFDCE1DC)
val MmPaletteDarkOutline = Color(0xFF3A4346)
val MmPaletteLightDivider = Color(0xFFE5E8E5)
val MmPaletteDarkDivider = Color(0xFF30383A)
val MmPaletteLightBackground = Color(0xFFF5F5F2)
val MmPaletteDarkBackground = Color(0xFF111416)
val MmPaletteLightSurface = Color(0xFFFFFFFF)
val MmPaletteDarkSurface = Color(0xFF1A1E20)
val MmPaletteLightBrown = Color(0xFF8A5A44)
val MmPaletteDarkBrown = Color(0xFFC89679)
