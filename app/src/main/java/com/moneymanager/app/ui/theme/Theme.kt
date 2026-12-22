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

// Balanced multicolour finance identity: warm neutral foundations, green primary action, and a
// coordinated accent family (amber, coral, teal, ocean blue, mint, cyan, rose) where each feature
// keeps its own identity. Semantic financial colours (income/expense/transfer/investment/warning) stay
// fixed and separate from the decorative palette. Tokens are intentional per mode, never
// mechanical inversions: light is warm and airy, dark is AMOLED-rich and saturated.

// ---------------------------------------------------------------------------------------------
// Light mode
// ---------------------------------------------------------------------------------------------
internal val LightBackground = Color(0xFFF8F5F0)        // warm paper canvas
internal val LightSurface = Color(0xFFFFFFFF)            // primary surface
internal val LightSurfaceContainer = Color(0xFFF3EEE6)   // secondary surface (warm tint)
internal val LightSurfaceContainerHigh = Color(0xFFEAE3D8)
internal val LightOutline = Color(0xFFE6DCD0)            // border
internal val LightOutlineVariant = Color(0xFFF0E9E0)
internal val LightTextPrimary = Color(0xFF201B16)
internal val LightTextSecondary = Color(0xFF6D635A)
internal val LightTextTertiary = Color(0xFF73695E)        // 4.9:1 on the warm canvas
internal val LightSelected = Color(0xFFE3F2E9)            // green wash for selected states
internal val LightDisabled = Color(0xFFA79E93)
internal val LightSwitchTrackOff = Color(0xFFDED5C9)
internal val LightAccountTile = Color(0xFFFFFFFF)          // compact account tile (white on warm canvas)
internal val LightAccountTileBorder = Color(0xFFE6DCD0)

// ---------------------------------------------------------------------------------------------
// Dark mode (AMOLED charcoal foundation + vivid accents)
// ---------------------------------------------------------------------------------------------
internal val AmoledBackground = Color(0xFF080708)        // main canvas (true near-black)
internal val AmoledSurface = Color(0xFF161311)           // primary surface (warm charcoal)
internal val AmoledSurfaceContainer = Color(0xFF1D1917)  // between primary/elevated
internal val AmoledSurfaceContainerHigh = Color(0xFF26211E) // elevated surface
internal val AmoledOutline = Color(0xFF373330)            // border
internal val AmoledOutlineVariant = Color(0xFF2A2624)
// Compact account tile: a subtle step above the primary surface, with a restrained rim.
internal val AmoledAccountTile = Color(0xFF191614)
internal val AmoledAccountTileBorder = Color(0xFF2C2825)
internal val AmoledDisabled = Color(0xFF8C847C)
internal val AmoledSwitchTrackOff = Color(0xFF413B37)
internal val DarkTextPrimary = Color(0xFFF7F3EE)
internal val DarkTextSecondary = Color(0xFFBDB5AB)

// ---------------------------------------------------------------------------------------------
// Brand + supporting accents (fixed; never user-selectable)
// ---------------------------------------------------------------------------------------------
internal val BrandLight = Color(0xFF137A4B)              // emerald green foreground (5.4:1 on white)
internal val BrandDark = Color(0xFF4ADE80)               // vivid green foreground (10.6:1 on charcoal)
// Filled primary control: in dark mode a deep emerald carries white text comfortably, so the
// bright accent stays reserved for text, icons and strokes instead of a harsh neon block.
internal val BrandFillLight = BrandLight
internal val BrandFillDark = Color(0xFF0E7A4C)           // 5.4:1 with white text
internal val BrandFillDarkEnd = Color(0xFF12855C)        // gradient end, 4.6:1 with white text
internal val BrandSecondaryLight = Color(0xFFB87510)      // deep amber companion
internal val BrandSecondaryDark = Color(0xFFFFC05A)
internal val BrandPressedLight = Color(0xFF0F5F3A)
internal val BrandPressedDark = Color(0xFF6FEB9C)
internal val BrandSubtleLight = Color(0xFFE3F2E9)
internal val BrandSubtleAmoled = Color(0xFF12301F)

// Light accent foregrounds are chosen to stay text-safe (>= 4.5:1 on white) so the same token
// can carry an icon, a label or a chart mark without a separate text variant.
internal val CoralLight = Color(0xFFC04932)              // 5.0:1 on white
internal val CoralDark = Color(0xFFFF795F)
internal val AmberLight = Color(0xFF9E640A)              // budget accent, 4.9:1 on white
internal val AmberDark = Color(0xFFFFC05A)
internal val TealLight = Color(0xFF157568)               // 5.6:1 on white
internal val TealDark = Color(0xFF32C6A4)
internal val OceanLight = Color(0xFF2F6FD0)              // 4.9:1 on white
internal val OceanDark = Color(0xFF559AFF)
internal val CyanLight = Color(0xFF15738C)               // 5.4:1 on white
internal val CyanDark = Color(0xFF48C9E5)
internal val MintLight = Color(0xFF1E7F54)               // 5.0:1 on white
internal val MintDark = Color(0xFF65D99C)
internal val RoseLight = Color(0xFFC2476F)
internal val RoseDark = Color(0xFFF07EAA)

/** Foregrounds on filled brand/semantic surfaces. Both modes fill primary controls deep. */
internal val OnBrandLight = Color(0xFFFFFFFF)
internal val OnBrandDark = Color(0xFFFFFFFF)

// Financial semantics (consistent meaning across the app)
internal val IncomeLight = Color(0xFF0F766E)             // teal for money in (never the brand)
internal val IncomeDark = Color(0xFF48D9A8)
internal val ExpenseLight = Color(0xFFC2476F)            // rose for money out (never the brand)
internal val ExpenseDark = Color(0xFFF07EAA)
internal val TransferLight = Color(0xFF2F6FD0)           // ocean blue for transfers
internal val TransferDark = Color(0xFF559AFF)
internal val WarningLight = Color(0xFF9A5D06)            // amber, text-safe on light surfaces (5.3:1)
internal val WarningDark = Color(0xFFFFC05A)
internal val InvestmentLight = Color(0xFF176E85)         // deep cyan for investments
internal val InvestmentDark = Color(0xFF48C9E5)

// Selected-chip / active-navigation wash in dark mode.
internal val AmoledSelected = BrandSubtleAmoled

// Budget feature container (soft amber wash behind budget summary cards).
internal val BudgetContainerLight = Color(0xFFFBF3E4)
internal val BudgetContainerDark = Color(0xFF241C10)

internal val SwitchEnabledLight = BrandLight
internal val SwitchEnabledDark = BrandDark

// The floating Add orb keeps a deep cobalt fill (white glyph stays legible).
internal val AddOrbFillLight = BrandLight
// Deep emerald rather than the bright dark-mode accent: the orb keeps a white glyph.
internal val AddOrbFillAmoled = Color(0xFF15794F)
internal val OnAddOrb = Color(0xFFFFFFFF)

/** Non-composable fallbacks for issuerless institution card artwork. */
internal val BankArtworkFallback = listOf(Color(0xFF1B4494), OceanLight, Color(0xFF12306B))
internal val BankWalletFallback = listOf(Color(0xFF0E6A5D), TealLight, Color(0xFF0A4C43))

/** Chart series palette (deliberate multi-series, distinct in both modes). */
internal val ChartSeriesLight = OceanLight
internal val ChartSeriesDark = OceanDark
internal val ChartPaletteLight = listOf(
    OceanLight, CoralLight, AmberLight, TealLight, CyanLight, RoseLight, MintLight
)
internal val ChartPaletteDark = listOf(
    OceanDark, CoralDark, AmberDark, TealDark, CyanDark, RoseDark, MintDark
)

// ---------------------------------------------------------------------------------------------
// Category palette: coordinated, distinct multicolour (examples mapped by meaning in UI).
// Dark values are saturated jewel tones on AMOLED, not pale/washed.
// ---------------------------------------------------------------------------------------------
internal val CategoryLight = listOf(
    Color(0xFFDD5A3E), // food: warm coral
    Color(0xFFC2476F), // shopping: rose
    Color(0xFF2F6FD0), // transport: ocean blue
    Color(0xFF1E8FAD), // entertainment: cyan
    Color(0xFF1F8F80), // health: teal
    Color(0xFFB57812), // home: deep amber
    Color(0xFF4763C4), // education: indigo (supporting, never the brand)
    Color(0xFFAD5C8A), // personal: plum rose
    Color(0xFF2E9E6B), // groceries: mint
    Color(0xFFA9694A), // dining: terracotta
    Color(0xFF55718E), // utilities: slate
    Color(0xFF8C7355)  // other: warm neutral
)
internal val CategoryDark = listOf(
    Color(0xFFFF7A52),
    Color(0xFFF07EAA),
    Color(0xFF559AFF),
    Color(0xFF48C9E5),
    Color(0xFF32C6A4),
    Color(0xFFFFC05A),
    Color(0xFF7C97FF),
    Color(0xFFE98BB8),
    Color(0xFF65D99C),
    Color(0xFFD98E63),
    Color(0xFF7FA8C9),
    Color(0xFFC9A27A)
)

// Legacy alias: old top bars paint this and then draw white glyphs on it. Kept a deep warm
// charcoal so white content stays readable in both modes.
val MMGreenDark: Color = Color(0xFF2B211C)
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
    /** Filled primary control fill start. */
    val brandFill: Color @Composable get() = if (light) BrandFillLight else BrandFillDark
    /** Filled primary control gradient end (lighter emerald, still white-text safe). */
    val brandFillEnd: Color @Composable get() = if (light) BrandPressedLight else BrandFillDarkEnd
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
    val ocean: Color @Composable get() = if (light) OceanLight else OceanDark
    val cyan: Color @Composable get() = if (light) CyanLight else CyanDark
    val mint: Color @Composable get() = if (light) MintLight else MintDark
    val rose: Color @Composable get() = if (light) RoseLight else RoseDark
    /** Feature identities: budgets are warm amber, savings/goals are mint. */
    val budget: Color @Composable get() = if (light) AmberLight else AmberDark
    val savings: Color @Composable get() = if (light) MintLight else MintDark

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

    // ---- Semantic containers (soft tinted surfaces behind semantic content) ---------------
    val incomeContainer: Color @Composable get() = income.copy(alpha = if (light) 0.09f else 0.16f)
    val expenseContainer: Color @Composable get() = expense.copy(alpha = if (light) 0.09f else 0.16f)
    val transferContainer: Color @Composable get() = transfer.copy(alpha = if (light) 0.09f else 0.16f)
    val warningContainer: Color @Composable get() = warning.copy(alpha = if (light) 0.10f else 0.16f)
    val investmentContainer: Color @Composable get() = investment.copy(alpha = if (light) 0.09f else 0.16f)
    val budgetContainer: Color @Composable get() = if (light) BudgetContainerLight else BudgetContainerDark
    val notSpendContainer: Color @Composable get() = surfaceContainer

    // ---- Account list tiles -----------------------------------------------------------------
    val accountTile: Color @Composable get() = if (light) LightAccountTile else AmoledAccountTile
    val accountTileBorder: Color @Composable get() = if (light) LightAccountTileBorder else AmoledAccountTileBorder

    // ---- Category visuals -------------------------------------------------------------------
    /** Wash strength for category tiles: soft in light, richer tonal surface in dark. */
    val categorySurfaceAlpha: Float @Composable get() = if (light) 0.16f else 0.24f
    /** Category tile edge strength; light draws a tinted hairline, dark a faint luminous rim. */
    val categoryBorderAlpha: Float @Composable get() = if (light) 0.30f else 0.34f

    // ---- Charts -----------------------------------------------------------------------------
    val chartSeries: Color @Composable get() = if (light) ChartSeriesLight else ChartSeriesDark
    val chartPalette: List<Color> @Composable get() = if (light) ChartPaletteLight else ChartPaletteDark

    // ---- Gradients --------------------------------------------------------------------------
    /** Hero: green to teal to deep ocean, white-text safe in both modes. */
    // Dark hero stays deep emerald-to-teal: rich, not a bright luminous block on AMOLED.
    val heroGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF0A5C39), Color(0xFF0F7A56), Color(0xFF0C5F73))
    } else {
        listOf(Color(0xFF0A5335), Color(0xFF0E6B4A), Color(0xFF0A5364))
    }
    /** Transaction-detail heroes: one deep gradient per financial class, white-text safe. */
    val heroIncomeGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF0B5F55), Color(0xFF0F7A6C), Color(0xFF0A4F4C))
    } else {
        listOf(Color(0xFF0C6B5F), Color(0xFF11877A), Color(0xFF0A5750))
    }
    val heroExpenseGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF8E2C48), Color(0xFFB23A5C), Color(0xFF7A2339))
    } else {
        listOf(Color(0xFF9E3352), Color(0xFFBE4468), Color(0xFF832944))
    }
    val heroTransferGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF1B3F86), Color(0xFF2A5FBF), Color(0xFF16326B))
    } else {
        listOf(Color(0xFF224C9E), Color(0xFF326CD4), Color(0xFF1A3C7D))
    }
    val heroNeutralGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF3E3833), Color(0xFF4E463F), Color(0xFF35302C))
    } else {
        listOf(Color(0xFF3A3430), Color(0xFF49413B), Color(0xFF2E2925))
    }
    /** Savings / "safe to spend" identity: warm amber to coral, white-text safe in both modes. */
    val secondaryGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFFA85B0E), Color(0xFFC25526), Color(0xFF8E3A1B))
    } else {
        listOf(Color(0xFFB5651A), Color(0xFFC25526), Color(0xFF8E3A1B))
    }
    val brandGradient: List<Color> @Composable get() = heroGradient
    val glassHeroGradient: List<Color> @Composable get() = heroGradient
    val cardHeaderGradient: List<Color> @Composable get() = heroGradient
    val glassChromeGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFFFFFFFF), LightSurfaceContainer, LightSurfaceContainerHigh)
    } else {
        listOf(AmoledSurfaceContainerHigh, AmoledSurface, AmoledSurfaceContainer)
    }
    /** Distinct account-type card identities: ocean credit, teal debit, warm prepaid. */
    val creditCardGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF1B4494), Color(0xFF2F6FD0), Color(0xFF12306B))
    } else {
        listOf(Color(0xFF20488F), Color(0xFF3A78D8), Color(0xFF122E5F))
    }
    val debitCardGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF0E6A5D), Color(0xFF1F8F80), Color(0xFF0A4C43))
    } else {
        listOf(Color(0xFF116E60), Color(0xFF27A795), Color(0xFF0A4C43))
    }
    val prepaidCardGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFFB93B24), Color(0xFFC25526), Color(0xFF8E4E1B))
    } else {
        listOf(Color(0xFFC2492C), Color(0xFFD26A2C), Color(0xFF8E4E1B))
    }
    val walletArtworkGradient: List<Color> @Composable get() = debitCardGradient
    val investmentArtworkGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF0C6B4C), Color(0xFF2E9E6B), Color(0xFF07472F))
    } else {
        listOf(Color(0xFF0F7050), Color(0xFF34A878), Color(0xFF07472F))
    }
    val loanArtworkGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF8A5A12), Color(0xFFA66A0E), Color(0xFF5F3D08))
    } else {
        listOf(Color(0xFF9A6514), Color(0xFFB87B12), Color(0xFF5F3D08))
    }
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
