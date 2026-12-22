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

// Cobalt + Coral + multicolour supporting accents.
// Neutral foundations carry most surfaces; cobalt is the brand identity and primary action.
// Semantic financial colours (income/expense/transfer/warning) are fixed and separate from the
// decorative accent palette. Light is clean and bright; dark is AMOLED-rich and saturated (not
// pale, not grey-washed). Tokens are intentional per mode, never mechanical inversions.

// ---------------------------------------------------------------------------------------------
// Light mode
// ---------------------------------------------------------------------------------------------
internal val LightBackground = Color(0xFFF4F6FA)        // main canvas
internal val LightSurface = Color(0xFFFFFFFF)            // primary surface
internal val LightSurfaceContainer = Color(0xFFEDF0F6)   // secondary surface
internal val LightSurfaceContainerHigh = Color(0xFFE5E9F2)
internal val LightOutline = Color(0xFFE1E5ED)            // border
internal val LightOutlineVariant = Color(0xFFEAEDF3)
internal val LightTextPrimary = Color(0xFF171D2A)
internal val LightTextSecondary = Color(0xFF667085)
internal val LightTextTertiary = Color(0xFF8A93A3)
internal val LightSelected = Color(0xFFE6EEFF)
internal val LightDisabled = Color(0xFFA0A8B8)
internal val LightSwitchTrackOff = Color(0xFFD3D9E4)

// ---------------------------------------------------------------------------------------------
// Dark mode (AMOLED, rich/saturated)
// ---------------------------------------------------------------------------------------------
internal val AmoledBackground = Color(0xFF080A0F)        // main canvas
internal val AmoledSurface = Color(0xFF151B27)           // primary surface
internal val AmoledSurfaceContainer = Color(0xFF1B2332)  // between primary/elevated
internal val AmoledSurfaceContainerHigh = Color(0xFF202A3A) // elevated surface
internal val AmoledOutline = Color(0xFF303A4B)            // border
internal val AmoledOutlineVariant = Color(0xFF273041)
internal val AmoledDisabled = Color(0xFF7E8A9C)
internal val AmoledSwitchTrackOff = Color(0xFF3A4558)
internal val DarkTextPrimary = Color(0xFFF4F6FC)
internal val DarkTextSecondary = Color(0xFFB1B9C8)

// ---------------------------------------------------------------------------------------------
// Brand + supporting accents (fixed; never user-selectable)
// ---------------------------------------------------------------------------------------------
internal val BrandLight = Color(0xFF2457D6)              // cobalt
internal val BrandDark = Color(0xFF245BE8)               // electric blue
internal val BrandSecondaryLight = Color(0xFF1689C9)      // secondary blue / cyan
internal val BrandSecondaryDark = Color(0xFF087BAF)
internal val BrandPressedLight = Color(0xFF1C49B8)
internal val BrandPressedDark = Color(0xFF4A7BFF)
internal val BrandSubtleLight = Color(0xFFE6EEFF)
internal val BrandSubtleAmoled = Color(0xFF162544)

internal val CoralLight = Color(0xFFF06F61)
internal val CoralDark = Color(0xFFC84F48)
internal val AmberLight = Color(0xFFE8A52C)
internal val AmberDark = Color(0xFFA96B13)
internal val TealLight = Color(0xFF159C83)
internal val TealDark = Color(0xFF087D69)
internal val CyanLight = Color(0xFF1689C9)
internal val CyanDark = Color(0xFF087BAF)
internal val RoseLight = Color(0xFFDB648C)
internal val RoseDark = Color(0xFFB74370)

/** Foregrounds on filled brand/semantic surfaces. */
internal val OnBrandLight = Color(0xFFFFFFFF)
internal val OnBrandDark = Color(0xFFFFFFFF)

// Financial semantics (consistent meaning across the app)
internal val IncomeLight = Color(0xFF1FA66A)
internal val IncomeDark = Color(0xFF34C98A)
internal val ExpenseLight = Color(0xFFF06F61)            // coral/red for expense
internal val ExpenseDark = Color(0xFFE06A63)
internal val TransferLight = Color(0xFF2457D6)           // blue for transfer
internal val TransferDark = Color(0xFF5B8CFF)
internal val WarningLight = Color(0xFFE8A52C)            // amber
internal val WarningDark = Color(0xFFE0A23A)
internal val InvestmentLight = Color(0xFF159C83)         // teal/cyan for investment
internal val InvestmentDark = Color(0xFF2BC4A8)

internal val SwitchEnabledLight = BrandLight
internal val SwitchEnabledDark = BrandDark

// The floating Add orb keeps a deep cobalt fill (white glyph stays legible).
internal val AddOrbFillLight = BrandLight
internal val AddOrbFillAmoled = Color(0xFF1E4FCF)
internal val OnAddOrb = Color(0xFFFFFFFF)

/** Non-composable fallbacks for issuerless institution card artwork. */
internal val BankArtworkFallback = listOf(Color(0xFF1E46B8), BrandLight, Color(0xFF102A73))
internal val BankWalletFallback = listOf(Color(0xFF153D9E), BrandLight, Color(0xFF0C2463))

/** Chart series palette (distinct in both modes). */
internal val ChartSeriesLight = BrandLight
internal val ChartSeriesDark = Color(0xFF5B8CFF)
internal val ChartPaletteLight = listOf(
    Color(0xFF2457D6), Color(0xFFF06F61), Color(0xFFE8A52C),
    Color(0xFF159C83), Color(0xFF1689C9), Color(0xFFDB648C)
)
internal val ChartPaletteDark = listOf(
    Color(0xFF5B8CFF), Color(0xFFE06A63), Color(0xFFE0A23A),
    Color(0xFF2BC4A8), Color(0xFF4DB8E8), Color(0xFFE07AA3)
)

// ---------------------------------------------------------------------------------------------
// Category palette: coordinated, distinct multicolour (examples mapped by meaning in UI).
// Dark values are saturated jewel tones on AMOLED, not pale/washed.
// ---------------------------------------------------------------------------------------------
internal val CategoryLight = listOf(
    Color(0xFFF07A5A), // food warm coral/orange
    Color(0xFFDB648C), // shopping rose
    Color(0xFF2457D6), // transport blue
    Color(0xFF1689C9), // entertainment cyan
    Color(0xFF159C83), // health teal
    Color(0xFFE8A52C), // home amber
    Color(0xFF3A7BD5), // education blue/teal
    Color(0xFF7A6AE6), // personal accent (supporting, not brand)
    Color(0xFF2FA86E), // finance/groceries green-support
    Color(0xFFB86A4B), // dining/brown-warm
    Color(0xFF5B6FD6), // utilities indigo-blue
    Color(0xFF8A6A4F)  // other neutral-warm
)
internal val CategoryDark = listOf(
    Color(0xFFE07A5A),
    Color(0xFFE07AA3),
    Color(0xFF5B8CFF),
    Color(0xFF4DB8E8),
    Color(0xFF2BC4A8),
    Color(0xFFE0A23A),
    Color(0xFF6AA0F2),
    Color(0xFFA08CF0),
    Color(0xFF45C987),
    Color(0xFFD08A68),
    Color(0xFF7A8CF0),
    Color(0xFFC0A07A)
)

val MMGreenDark: Color = Color(0xFF1C49B8) // legacy name kept; mapped to deep cobalt for headers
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
    /** Tinted badge/container fill strength; dark needs a stronger wash to stay rich on AMOLED. */
    val badgeSurfaceAlpha: Float @Composable get() = if (light) 0.12f else 0.22f
    /** Text/icon/stroke brand colour. Use [brandFill] when painting a filled primary control. */
    val brand: Color @Composable get() = if (light) BrandLight else BrandDark
    val brandSecondary: Color @Composable get() = if (light) BrandSecondaryLight else BrandSecondaryDark
    val brandPressed: Color @Composable get() = if (light) BrandPressedLight else BrandPressedDark
    val brandSubtle: Color @Composable get() = if (light) BrandSubtleLight else BrandSubtleAmoled
    val brandFill: Color @Composable get() = brand
    val onBrand: Color @Composable get() = if (light) OnBrandLight else OnBrandDark
    val selection: Color @Composable get() = brandSubtle
    val onBrandContainer: Color @Composable get() = brand

    val accent: Color @Composable get() = brand
    val accentFill: Color @Composable get() = brandFill
    val accentGlow: Color @Composable get() = brandSecondary
    val onAccent: Color @Composable get() = onBrand

    // ---- Supporting accents -----------------------------------------------------------------
    val coral: Color @Composable get() = if (light) CoralLight else CoralDark
    val amber: Color @Composable get() = if (light) AmberLight else AmberDark
    val teal: Color @Composable get() = if (light) TealLight else TealDark
    val cyan: Color @Composable get() = if (light) CyanLight else CyanDark
    val rose: Color @Composable get() = if (light) RoseLight else RoseDark

    // ---- Financial semantics ----------------------------------------------------------------
    val income: Color @Composable get() = if (light) IncomeLight else IncomeDark
    val expense: Color @Composable get() = if (light) ExpenseLight else ExpenseDark
    val warning: Color @Composable get() = if (light) WarningLight else WarningDark
    /** Blue for transfers and refunds; never used for category names or icons. */
    val transfer: Color @Composable get() = if (light) TransferLight else TransferDark
    val investment: Color @Composable get() = if (light) InvestmentLight else InvestmentDark
    val info: Color @Composable get() = transfer
    val positive: Color @Composable get() = income
    val negative: Color @Composable get() = expense
    val success: Color @Composable get() = income
    val destructive: Color @Composable get() = expense
    val switchEnabled: Color @Composable get() = if (light) SwitchEnabledLight else SwitchEnabledDark
    val switchTrackOff: Color @Composable get() = if (light) LightSwitchTrackOff else AmoledSwitchTrackOff
    val addOrbFill: Color @Composable get() = if (light) AddOrbFillLight else AddOrbFillAmoled
    val onAddOrb: Color @Composable get() = OnAddOrb
    val notSpend: Color @Composable get() = textPrimary

    // ---- Charts -----------------------------------------------------------------------------
    val chartSeries: Color @Composable get() = if (light) ChartSeriesLight else ChartSeriesDark
    val chartPalette: List<Color> @Composable get() = if (light) ChartPaletteLight else ChartPaletteDark

    // ---- Gradients --------------------------------------------------------------------------
    /** Cobalt hero: rich base to a brighter cobalt/blue transition in both appearances. */
    val heroGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF1E46B8), BrandLight, Color(0xFF3478E8))
    } else {
        listOf(Color(0xFF245BE8), Color(0xFF2E70FF), Color(0xFF1462D6))
    }
    /** Deliberate secondary financial gradient: coral -> warm amber (light) / saturated coral -> amber (dark). */
    val secondaryGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFFF06F61), Color(0xFFE88F58), Color(0xFFE8A52C))
    } else {
        listOf(Color(0xFFC84F48), Color(0xFFD16545), Color(0xFFA96B13))
    }
    val brandGradient: List<Color> @Composable get() = heroGradient
    val glassHeroGradient: List<Color> @Composable get() = heroGradient
    val cardHeaderGradient: List<Color> @Composable get() = heroGradient
    val glassChromeGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFFF8FAFE), LightSurfaceContainer, LightSurfaceContainerHigh)
    } else {
        listOf(AmoledSurfaceContainerHigh, AmoledSurface, AmoledSurfaceContainer)
    }
    /** Distinct account-type card identities (cobalt credit, cyan debit, coral->amber prepaid). */
    val creditCardGradient: List<Color> @Composable get() = listOf(Color(0xFF1E46B8), BrandLight, Color(0xFF13328C))
    val debitCardGradient: List<Color> @Composable get() = listOf(Color(0xFF0F6E9C), CyanLight, Color(0xFF0A4A6E))
    val prepaidCardGradient: List<Color> @Composable get() = listOf(Color(0xFFD9584A), CoralLight, Color(0xFFC97B2A))
    val walletArtworkGradient: List<Color> @Composable get() = debitCardGradient
    val investmentArtworkGradient: List<Color> @Composable get() = listOf(Color(0xFF0E7D69), TealLight, Color(0xFF095649))
    val loanArtworkGradient: List<Color> @Composable get() = listOf(Color(0xFFB27415), AmberLight, Color(0xFF7A4D0C))
    /** Neutral fallback for issuerless bank artwork, kept inside the cobalt/navy identity. */
    val bankArtworkFallbackGradient: List<Color> @Composable get() = BankArtworkFallback
    val bankWalletFallbackGradient: List<Color> @Composable get() = BankWalletFallback

    val categoryPalette: List<Color> @Composable get() = if (light) CategoryLight else CategoryDark

    // Compatibility aliases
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

// Palette colours (kept for legacy screens and shared category artwork).
val MmPaletteLightIncome = IncomeLight
val MmPaletteDarkIncome = IncomeDark
val MmPaletteLightExpense = ExpenseLight
val MmPaletteDarkExpense = ExpenseDark
val MmPaletteLightOnAccent = OnBrandLight
val MmPaletteDarkOnAccent = OnBrandDark
val MmPaletteLightWarning = WarningLight
val MmPaletteDarkWarning = WarningDark
val MmPaletteLightAmberDue = AmberLight
val MmPaletteDarkAmberDue = AmberDark
val MmPaletteLightMaroonOverdue = CoralLight
val MmPaletteDarkMaroonOverdue = CoralDark
val MmPaletteLightCyan = CyanLight
val MmPaletteDarkCyan = CyanDark
val MmPaletteLightPurple = RoseLight
val MmPaletteDarkPurple = RoseDark
val MmPaletteLightTextPrimary = LightTextPrimary
val MmPaletteDarkTextPrimary = DarkTextPrimary
val MmPaletteLightTextSecondary = LightTextSecondary
val MmPaletteDarkTextSecondary = DarkTextSecondary
val MmPaletteLightTextTertiary = LightTextTertiary
val MmPaletteDarkTextTertiary = AmoledDisabled
val MmPaletteLightSurfaceMuted = LightSurfaceContainer
val MmPaletteDarkSurfaceMuted = AmoledSurfaceContainer
val MmPaletteLightOutline = LightOutline
val MmPaletteDarkOutline = AmoledOutline
val MmPaletteLightDivider = LightOutlineVariant
val MmPaletteDarkDivider = AmoledOutlineVariant
val MmPaletteLightBackground = LightBackground
val MmPaletteDarkBackground = AmoledBackground
val MmPaletteLightSurface = LightSurface
val MmPaletteDarkSurface = AmoledSurface
val MmPaletteLightBrown = Color(0xFFB86A4B)
val MmPaletteDarkBrown = Color(0xFFD08A68)
