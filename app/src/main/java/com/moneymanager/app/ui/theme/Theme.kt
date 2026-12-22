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

// Balanced multi-colour finance identity on true AMOLED black:
//  - Canvas: pure #000000 in dark mode, with neutral charcoal surfaces layered above it.
//  - Controls: neutral ink primary buttons, neutral selection washes and neutral radio marks, so
//    no single hue dominates the interface. Colour appears where it carries meaning.
//  - Accents: emerald (income/positive), rose (spending), ocean (transfers), amber (budget and
//    caution), cyan (investments), coral, teal, mint and rose give each feature its own identity.
//  - Light mode is a clean, cool neutral design with the same meanings, not an inverted dark.

// ---------------------------------------------------------------------------------------------
// Light mode
// ---------------------------------------------------------------------------------------------
internal val LightBackground = Color(0xFFF6F7F9)        // clean cool-neutral canvas
internal val LightSurface = Color(0xFFFFFFFF)            // primary surface
internal val LightSurfaceContainer = Color(0xFFEFF1F4)   // secondary surface
internal val LightSurfaceContainerHigh = Color(0xFFE4E7EC)
internal val LightSurfaceStrong = Color(0xFFD9DDE4)
internal val LightOutline = Color(0xFFDCE0E6)            // border
internal val LightOutlineVariant = Color(0xFFEBEEF2)
internal val LightTextPrimary = Color(0xFF17181B)
internal val LightTextSecondary = Color(0xFF5D626C)
internal val LightTextTertiary = Color(0xFF646A74)        // >= 4.7:1 on white and containers
internal val LightSelected = Color(0xFFE8EBEF)            // neutral selected wash
internal val LightDisabled = Color(0xFF9AA0A9)
internal val LightSwitchTrackOff = Color(0xFFCDD2DA)
internal val LightAccountTile = Color(0xFFFFFFFF)          // compact account tile
internal val LightAccountTileBorder = Color(0xFFDCE0E6)

// ---------------------------------------------------------------------------------------------
// Dark mode (true AMOLED black canvas + neutral charcoal hierarchy)
// ---------------------------------------------------------------------------------------------
internal val AmoledBackground = Color(0xFF000000)        // main canvas: pure AMOLED black
internal val AmoledSurface = Color(0xFF111214)           // primary card / surface
internal val AmoledSurfaceContainer = Color(0xFF191B1F)  // standard card / container
internal val AmoledSurfaceContainerHigh = Color(0xFF24272D) // elevated surface
internal val AmoledSurfaceStrong = Color(0xFF2B2F35)     // strongest neutral container
internal val AmoledOutline = Color(0xFF30343A)            // subtle border
internal val AmoledOutlineVariant = Color(0xFF202329)     // very subtle border
// Compact account tile: one quiet step above the canvas, with a restrained rim.
internal val AmoledAccountTile = Color(0xFF141619)
internal val AmoledAccountTileBorder = Color(0xFF2A2E34)
internal val AmoledDisabled = Color(0xFF9A9EA7)
internal val AmoledSwitchTrackOff = Color(0xFF3A3E46)
internal val DarkTextPrimary = Color(0xFFF5F5F2)
internal val DarkTextSecondary = Color(0xFFB9BBC2)

// ---------------------------------------------------------------------------------------------
// Brand/action + supporting accents (fixed; never user-selectable)
// ---------------------------------------------------------------------------------------------
// Primary controls use a neutral ink fill (near-black in light, elevated charcoal in dark) so no
// hue dominates buttons, chips, switches or navigation. `brand` is a neutral high-contrast
// foreground for selected labels and icons, never a colour wash.
internal val BrandLight = Color(0xFF17181B)              // neutral ink foreground
internal val BrandDark = Color(0xFFF5F5F2)               // neutral light foreground
internal val BrandFillLight = Color(0xFF23262B)         // primary button fill start
internal val BrandFillEndLight = Color(0xFF141619)       // primary button fill end
internal val BrandFillDark = Color(0xFF2B2F35)           // primary button fill start
internal val BrandFillDarkEnd = Color(0xFF1F2227)        // primary button fill end
internal val BrandSecondaryLight = Color(0xFF9E640A)     // warm companion for secondary highlights
internal val BrandSecondaryDark = Color(0xFFFFC15C)
internal val BrandPressedLight = Color(0xFF30343A)
internal val BrandPressedDark = Color(0xFF3A3E46)
internal val BrandSubtleLight = Color(0xFFE8EBEF)        // neutral selected wash
internal val BrandSubtleAmoled = Color(0xFF2B2F35)       // neutral selected wash on black

// Coordinated multi-colour accents. Light values are text-safe on white; dark values are vivid.
internal val EmeraldLight = Color(0xFF0D7A5B)
internal val EmeraldDark = Color(0xFF35C99A)
internal val CoralLight = Color(0xFFC04932)
internal val CoralDark = Color(0xFFFF8068)
internal val AmberLight = Color(0xFF9E640A)              // budget/gold accent
internal val AmberDark = Color(0xFFFFC15C)
internal val TealLight = Color(0xFF157568)
internal val TealDark = Color(0xFF39C6B0)
internal val OceanLight = Color(0xFF116AA6)              // ocean blue
internal val OceanDark = Color(0xFF55A9F5)
internal val CyanLight = Color(0xFF15738C)
internal val CyanDark = Color(0xFF54CDE5)
internal val MintLight = Color(0xFF1E7F54)
internal val MintDark = Color(0xFF8BD99B)
internal val RoseLight = Color(0xFFBA4069)
internal val RoseDark = Color(0xFFE985AD)

/** Foregrounds on filled brand/semantic surfaces. Both modes fill primary controls deep. */
internal val OnBrandLight = Color(0xFFFFFFFF)
internal val OnBrandDark = Color(0xFFFFFFFF)

// Financial semantics (consistent meaning across the app)
internal val IncomeLight = EmeraldLight              // emerald: money in, success
internal val IncomeDark = EmeraldDark
internal val ExpenseLight = RoseLight                // rose: money out
internal val ExpenseDark = RoseDark
internal val TransferLight = OceanLight              // ocean blue: transfers and refunds
internal val TransferDark = OceanDark
internal val WarningLight = AmberLight               // amber: caution, nearing a limit
internal val WarningDark = AmberDark
internal val InvestmentLight = CyanLight             // cyan: investments
internal val InvestmentDark = CyanDark
internal val DestructiveLight = Color(0xFFB3261E)     // red: critical / destructive actions only
internal val DestructiveDark = Color(0xFFFF7A70)

// Selected-chip / active-navigation wash in dark mode.
internal val AmoledSelected = BrandSubtleAmoled

// Budget feature container (soft amber wash behind budget summary cards).
internal val BudgetContainerLight = Color(0xFFF0F2F5)
internal val BudgetContainerDark = Color(0xFF202329)

// Switch: emerald communicates the positive "on" state; the track stays dark enough for a white thumb.
internal val SwitchEnabledLight = Color(0xFF0D7A5B)
internal val SwitchEnabledDark = Color(0xFF0E8A66)

// The floating Add action keeps one distinctive emerald-teal fill so it stands apart from the
// neutral primary buttons and the neutral navigation bar.
internal val AddOrbFillLight = Color(0xFF0D7A5B)
internal val AddOrbFillAmoled = Color(0xFF0E8A66)
internal val OnAddOrb = Color(0xFFFFFFFF)

/** Non-composable fallbacks for issuerless institution card artwork. */
internal val BankArtworkFallback = listOf(Color(0xFF0F3A6E), OceanLight, Color(0xFF0A2850))
internal val BankWalletFallback = listOf(Color(0xFF0B5568), CyanLight, Color(0xFF083D4C))

/** Chart series palette: varied and distinguishable in both modes, never green-dominated. */
internal val ChartSeriesLight = OceanLight
internal val ChartSeriesDark = OceanDark
internal val ChartPaletteLight = listOf(
    OceanLight, CoralLight, AmberLight, CyanLight, RoseLight, MintLight, TealLight
)
internal val ChartPaletteDark = listOf(
    OceanDark, CoralDark, AmberDark, CyanDark, RoseDark, MintDark, TealDark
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
    Color(0xFFC65B3D), // dining: coral
    Color(0xFF55718E), // utilities: slate
    Color(0xFF65717F)  // other: neutral slate
)
internal val CategoryDark = listOf(
    Color(0xFFFF8068), // food: coral
    Color(0xFFE985AD), // shopping: rose
    Color(0xFF55A9F5), // transport: ocean blue
    Color(0xFF54CDE5), // entertainment: cyan
    Color(0xFF39C6B0), // health: teal
    Color(0xFFFFC15C), // home: amber
    Color(0xFF93A4FF), // education: indigo
    Color(0xFFE58BBE), // personal: plum rose
    Color(0xFF8BD99B), // groceries: mint
    Color(0xFFFF9A72), // dining: coral
    Color(0xFF8FAAC8), // utilities: slate
    Color(0xFFB9BDC5)  // other: neutral
)

// Legacy alias: old top bars paint this and then draw white glyphs on it. Kept a deep neutral
// graphite so white content stays readable in both modes.
val MMGreenDark: Color = Color(0xFF2B2F35)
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
    val surfaceStrong: Color @Composable get() = if (light) LightSurfaceStrong else AmoledSurfaceStrong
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
    /** Filled primary control gradient end (neutral ink, still white-text safe). */
    val brandFillEnd: Color @Composable get() = if (light) BrandFillEndLight else BrandFillDarkEnd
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
    /** Red for destructive and critical actions only, never ordinary spending decoration. */
    val destructive: Color @Composable get() = if (light) DestructiveLight else DestructiveDark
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
    val destructiveContainer: Color @Composable get() = destructive.copy(alpha = if (light) 0.09f else 0.16f)
    val notSpendContainer: Color @Composable get() = surfaceContainer

    // ---- Account list tiles -----------------------------------------------------------------
    val accountTile: Color @Composable get() = if (light) LightAccountTile else AmoledAccountTile
    val accountTileBorder: Color @Composable get() = if (light) LightAccountTileBorder else AmoledAccountTileBorder

    // ---- Category visuals -------------------------------------------------------------------
    /** Wash strength for category tiles: soft in light, richer tonal surface in dark. */
    val categorySurfaceAlpha: Float @Composable get() = if (light) 0.16f else 0.26f
    /** Category tile edge strength; light draws a tinted hairline, dark a faint luminous rim. */
    val categoryBorderAlpha: Float @Composable get() = if (light) 0.30f else 0.38f

    // ---- Charts -----------------------------------------------------------------------------
    val chartSeries: Color @Composable get() = if (light) ChartSeriesLight else ChartSeriesDark
    val chartPalette: List<Color> @Composable get() = if (light) ChartPaletteLight else ChartPaletteDark

    // ---- Gradients --------------------------------------------------------------------------
    // Each gradient has one visual purpose and its own stops. No alias collapses them together.
    /** Dashboard balance hero: deep emerald-teal to ocean, white-text safe in both modes. */
    val heroGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF0C4A42), Color(0xFF0F5D66), Color(0xFF16437A))
    } else {
        listOf(Color(0xFF093B35), Color(0xFF0C4D58), Color(0xFF123763))
    }
    /** Transaction-detail heroes: one deep gradient per financial class, white-text safe. */
    val heroIncomeGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF085A46), Color(0xFF0C7360), Color(0xFF064A3D))
    } else {
        listOf(Color(0xFF075544), Color(0xFF0C6E5A), Color(0xFF064238))
    }
    val heroExpenseGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF8A2B4C), Color(0xFFB23A63), Color(0xFF781F3E))
    } else {
        listOf(Color(0xFF8E2E4F), Color(0xFFB43E69), Color(0xFF751F3F))
    }
    val heroTransferGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF124B7E), Color(0xFF196A9E), Color(0xFF0E3A66))
    } else {
        listOf(Color(0xFF123F68), Color(0xFF1A6A9A), Color(0xFF0D2E50))
    }
    val heroNeutralGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF3E4148), Color(0xFF4E525A), Color(0xFF34373D))
    } else {
        listOf(Color(0xFF2A2D33), Color(0xFF383B42), Color(0xFF1E2126))
    }
    /** Savings / goal / safe-to-spend identity: warm amber to coral, white-text safe. */
    val secondaryGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFFA85B0E), Color(0xFFC25526), Color(0xFF8E3A1B))
    } else {
        listOf(Color(0xFFA85414), Color(0xFFBF5324), Color(0xFF7E3216))
    }
    /** Primary statement surfaces: restrained neutral graphite, separate from the dashboard hero. */
    val brandGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF23262B), Color(0xFF333840), Color(0xFF1B1D21))
    } else {
        listOf(Color(0xFF24272D), Color(0xFF30343A), Color(0xFF191B1F))
    }
    /** Glass hero: deep emerald-teal glass for panels that carry a hero amount. */
    val glassHeroGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF0C3B36), Color(0xFF0F5158), Color(0xFF0E3F62))
    } else {
        listOf(Color(0xFF0A3632), Color(0xFF0D4A52), Color(0xFF0E3A5A))
    }
    /** Card detail header: deep neutral slate, quieter than the balance hero. */
    val cardHeaderGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF1E2126), Color(0xFF2C3038), Color(0xFF16181C))
    } else {
        listOf(Color(0xFF1E2126), Color(0xFF2C3038), Color(0xFF16181C))
    }
    val glassChromeGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFFFFFFFF), LightSurfaceContainer, LightSurfaceContainerHigh)
    } else {
        listOf(AmoledSurfaceContainerHigh, AmoledSurface, AmoledSurfaceContainer)
    }
    /** Distinct account-type card identities: ocean credit, teal debit, amber prepaid. */
    val creditCardGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF163D82), Color(0xFF1C5AA6), Color(0xFF102C60))
    } else {
        listOf(Color(0xFF16356B), Color(0xFF1F5BA8), Color(0xFF0E2348))
    }
    val debitCardGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF0D5F55), Color(0xFF136E63), Color(0xFF0A473F))
    } else {
        listOf(Color(0xFF0F5C52), Color(0xFF177869), Color(0xFF083B35))
    }
    val prepaidCardGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFFA6420E), Color(0xFFB34E18), Color(0xFF7E3A12))
    } else {
        listOf(Color(0xFF9C4212), Color(0xFFB04E18), Color(0xFF743410))
    }
    /** Wallet artwork: cyan, keeping it distinct from the teal debit card. */
    val walletArtworkGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF0B5568), Color(0xFF15768C), Color(0xFF083D4C))
    } else {
        listOf(Color(0xFF0C4A5C), Color(0xFF146A7F), Color(0xFF073542))
    }
    /** Investment artwork: mint-green growth identity. */
    val investmentArtworkGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF0D5F45), Color(0xFF16705A), Color(0xFF083F2E))
    } else {
        listOf(Color(0xFF0E5B43), Color(0xFF197A5E), Color(0xFF073829))
    }
    val loanArtworkGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF8A5A12), Color(0xFF9A600C), Color(0xFF5F3D08))
    } else {
        listOf(Color(0xFF9A6514), Color(0xFF9E670F), Color(0xFF5F3D08))
    }
    /** Fallback for issuerless bank artwork, inside the ocean identity. */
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
