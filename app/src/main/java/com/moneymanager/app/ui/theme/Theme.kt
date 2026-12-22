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

// Multi-colour finance identity, rebuilt for true AMOLED black:
//  - Canvas: pure #000000 in dark mode, with warm charcoal surfaces layered above it.
//  - Brand/action: cobalt, reserved for primary controls, focus and active selection. Green is no
//    longer the default accent; it carries positive meaning only (income, success, savings).
//  - Supporting accents (amber, coral, teal, ocean, cyan, mint, rose) each keep a distinct feature
//    role, and financial semantics stay fixed across every screen.
//  - Light mode is a separate warm, airy design, not an inversion of dark.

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
internal val LightSelected = Color(0xFFE4EAFA)            // cobalt wash for selected states
internal val LightDisabled = Color(0xFFA79E93)
internal val LightSwitchTrackOff = Color(0xFFDED5C9)
internal val LightAccountTile = Color(0xFFFFFFFF)          // compact account tile (white on warm canvas)
internal val LightAccountTileBorder = Color(0xFFE6DCD0)

// ---------------------------------------------------------------------------------------------
// Dark mode (true AMOLED black canvas + warm charcoal hierarchy)
// ---------------------------------------------------------------------------------------------
internal val AmoledBackground = Color(0xFF000000)        // main canvas: pure AMOLED black
internal val AmoledSurface = Color(0xFF141310)           // primary card / surface
internal val AmoledSurfaceContainer = Color(0xFF1C1A16)  // standard raised surface
internal val AmoledSurfaceContainerHigh = Color(0xFF25221D) // higher elevated surface
internal val AmoledSurfaceStrong = Color(0xFF2B2721)     // strongest neutral container
internal val AmoledOutline = Color(0xFF38332C)            // subtle border
internal val AmoledOutlineVariant = Color(0xFF29251F)     // very subtle border
// Compact account tile: one quiet step above the canvas, with a restrained rim.
internal val AmoledAccountTile = Color(0xFF181613)
internal val AmoledAccountTileBorder = Color(0xFF29251F)
internal val AmoledDisabled = Color(0xFFA39B90)
internal val AmoledSwitchTrackOff = Color(0xFF3A352F)
internal val DarkTextPrimary = Color(0xFFF4F0E9)
internal val DarkTextSecondary = Color(0xFFC4BCB2)

// ---------------------------------------------------------------------------------------------
// Brand/action + supporting accents (fixed; never user-selectable)
// ---------------------------------------------------------------------------------------------
// Cobalt is the primary action identity. It only paints controls that need primary emphasis
// (buttons, FAB, switch, focus, active selection), never charts, categories or feature cards.
internal val BrandLight = Color(0xFF2B4BC8)              // cobalt foreground
internal val BrandDark = Color(0xFF8AA8FF)               // bright cobalt foreground on charcoal
internal val BrandFillLight = Color(0xFF2B4BC8)         // filled primary control start
internal val BrandFillEndLight = Color(0xFF1F3EA8)       // filled primary control end
internal val BrandFillDark = Color(0xFF1D3F9E)           // deep cobalt fill start, white-text safe
internal val BrandFillDarkEnd = Color(0xFF2650BC)        // deep cobalt fill end, white-text safe
internal val BrandSecondaryLight = Color(0xFFB87510)     // warm companion for secondary highlights
internal val BrandSecondaryDark = Color(0xFFFFC05A)
internal val BrandPressedLight = Color(0xFF1C388F)
internal val BrandPressedDark = Color(0xFFA9BFFF)
internal val BrandSubtleLight = Color(0xFFE5EAFA)        // cobalt wash
internal val BrandSubtleAmoled = Color(0xFF131E3A)       // deep cobalt wash on black

// Light accent foregrounds are chosen to stay text-safe (>= 4.5:1 on white) so the same token
// can carry an icon, a label or a chart mark without a separate text variant.
internal val CoralLight = Color(0xFFC04932)
internal val CoralDark = Color(0xFFFF826A)
internal val AmberLight = Color(0xFF9E640A)              // budget/gold accent
internal val AmberDark = Color(0xFFFFC05A)
internal val TealLight = Color(0xFF157568)
internal val TealDark = Color(0xFF3DD4B0)
internal val OceanLight = Color(0xFF1479B8)              // ocean blue, distinct from cobalt
internal val OceanDark = Color(0xFF4FB6F0)
internal val CyanLight = Color(0xFF15738C)
internal val CyanDark = Color(0xFF52D3EA)
internal val MintLight = Color(0xFF1E7F54)
internal val MintDark = Color(0xFF6ADDA2)
internal val RoseLight = Color(0xFFC2476F)
internal val RoseDark = Color(0xFFF582AB)

/** Foregrounds on filled brand/semantic surfaces. Both modes fill primary controls deep. */
internal val OnBrandLight = Color(0xFFFFFFFF)
internal val OnBrandDark = Color(0xFFFFFFFF)

// Financial semantics (consistent meaning across the app)
internal val IncomeLight = Color(0xFF0E7C66)             // teal-emerald: money in, success
internal val IncomeDark = Color(0xFF3FD9A6)
internal val ExpenseLight = Color(0xFFC2476F)            // rose/coral: money out
internal val ExpenseDark = Color(0xFFF582AB)
internal val TransferLight = Color(0xFF1479B8)           // ocean blue: transfers and refunds
internal val TransferDark = Color(0xFF4FB6F0)
internal val WarningLight = Color(0xFF9A5D06)            // amber: caution, nearing a limit
internal val WarningDark = Color(0xFFFFC05A)
internal val InvestmentLight = Color(0xFF15738C)         // cyan: investments
internal val InvestmentDark = Color(0xFF52D3EA)
internal val DestructiveLight = Color(0xFFB3261E)        // red: critical / destructive actions only
internal val DestructiveDark = Color(0xFFFF7A70)

// Selected-chip / active-navigation wash in dark mode.
internal val AmoledSelected = BrandSubtleAmoled

// Budget feature container (soft amber wash behind budget summary cards).
internal val BudgetContainerLight = Color(0xFFFBF3E4)
internal val BudgetContainerDark = Color(0xFF221A0D)

internal val SwitchEnabledLight = BrandLight
internal val SwitchEnabledDark = BrandDark

// The floating Add orb keeps the deep cobalt fill (white glyph stays legible).
internal val AddOrbFillLight = BrandFillLight
internal val AddOrbFillAmoled = Color(0xFF1D3F9E)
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
val MMGreenDark: Color = Color(0xFF2B2721)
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
    val surfaceStrong: Color @Composable get() = if (light) LightSurfaceContainerHigh else AmoledSurfaceStrong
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
    /** Filled primary control gradient end (slightly deeper cobalt, still white-text safe). */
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
    /** Dashboard balance hero: deep ocean to blue to cyan-teal, white-text safe in both modes. */
    val heroGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF0A3466), Color(0xFF0E5A86), Color(0xFF0C6B75))
    } else {
        listOf(Color(0xFF08284C), Color(0xFF0B4563), Color(0xFF0A5C63))
    }
    /** Transaction-detail heroes: one deep gradient per financial class, white-text safe. */
    val heroIncomeGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF0A5A50), Color(0xFF0E7668), Color(0xFF084A45))
    } else {
        listOf(Color(0xFF0A5A50), Color(0xFF0F7264), Color(0xFF074641))
    }
    val heroExpenseGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF8A2B46), Color(0xFFB2395C), Color(0xFF781F36))
    } else {
        listOf(Color(0xFF8E2E4B), Color(0xFFB43E64), Color(0xFF751F3B))
    }
    val heroTransferGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF124B7E), Color(0xFF196A9E), Color(0xFF0E3A66))
    } else {
        listOf(Color(0xFF123F68), Color(0xFF1A6A9A), Color(0xFF0D2E50))
    }
    val heroNeutralGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF3E3833), Color(0xFF4E463F), Color(0xFF35302C))
    } else {
        listOf(Color(0xFF2A2725), Color(0xFF3A3632), Color(0xFF201E1C))
    }
    /** Savings / goal / safe-to-spend identity: warm amber to coral, white-text safe. */
    val secondaryGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFFA85B0E), Color(0xFFC25526), Color(0xFF8E3A1B))
    } else {
        listOf(Color(0xFFA85414), Color(0xFFBF5324), Color(0xFF7E3216))
    }
    /** Primary brand statement surfaces (cobalt), separate from the dashboard hero. */
    val brandGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF1C3A96), Color(0xFF2B4BC8), Color(0xFF162E7A))
    } else {
        listOf(Color(0xFF152C78), Color(0xFF2242B0), Color(0xFF101F55))
    }
    /** Glass hero: cooler ocean-cyan tint for glass panels that carry a hero amount. */
    val glassHeroGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF0C2F5E), Color(0xFF114F78), Color(0xFF0D6570))
    } else {
        listOf(Color(0xFF071F3E), Color(0xFF0A3A56), Color(0xFF0A545C))
    }
    /** Card detail header: deep slate-cobalt, quieter than the balance hero. */
    val cardHeaderGradient: List<Color> @Composable get() = if (light) {
        listOf(Color(0xFF1A2F63), Color(0xFF24468E), Color(0xFF152449))
    } else {
        listOf(Color(0xFF14244C), Color(0xFF1D3B78), Color(0xFF0F1A38))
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
val MmPaletteLightBrown = Color(0xFFB86A4B)
val MmPaletteDarkBrown = Color(0xFFD08A68)
