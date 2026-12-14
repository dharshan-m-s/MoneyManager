package com.moneymanager.app.ui.modern.screens.settings

import com.moneymanager.app.ui.components.mmSquircle
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import com.moneymanager.app.ui.components.LocalDockContentPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.moneymanager.app.AccountingRepairPrefs
import com.moneymanager.app.BuildConfig
import com.moneymanager.app.MainActivity
import com.moneymanager.app.data.repository.BackupManager
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.security.AppLock
import com.moneymanager.app.security.LockMethod
import com.moneymanager.app.ui.components.MmSnackbarHost
import com.moneymanager.app.ui.components.MoneyFormat
import com.moneymanager.app.ui.components.MmCard
import com.moneymanager.app.ui.components.MmDialog
import com.moneymanager.app.ui.components.MmIconBadge
import com.moneymanager.app.ui.components.MmIosSwitch
import com.moneymanager.app.ui.components.MmPill
import com.moneymanager.app.ui.components.MmSwitchRow
import com.moneymanager.app.ui.components.MoneyManagerTopBar
import com.moneymanager.app.ui.components.LocalMmGlassBackdrop
import com.moneymanager.app.ui.components.LocalMmGlassEnabled
import com.moneymanager.app.ui.components.rememberVisiblePageGlassBackdrop
import com.moneymanager.app.ui.components.mmLiquidGlass
import com.moneymanager.app.ui.components.glass.backdrop.backdrops.layerBackdrop
import com.moneymanager.app.ui.components.overlayWithoutLayoutSpace
import com.moneymanager.app.ui.components.rememberScrollChromeState
import com.moneymanager.app.ui.home.HomePreferences
import com.moneymanager.app.ui.modern.screens.security.PinSetupDialog
import com.moneymanager.app.ui.modern.screens.security.SystemLockPrompt
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import com.moneymanager.app.ui.components.MmPrimaryButton
import com.moneymanager.app.ui.components.MmSpotlightPanel
import com.moneymanager.app.ui.components.revealOnAppear
import com.moneymanager.app.ui.components.pressableClick
import com.moneymanager.app.ui.components.pressScale
import com.moneymanager.app.ui.appearance.AppearanceEntryPoint
import com.moneymanager.app.ui.appearance.AppearancePreferences
import com.moneymanager.app.ui.appearance.MmAppearance
import com.moneymanager.app.ui.components.MmSecondaryButton
import com.moneymanager.app.ui.settings.BackupEntryPoint
import com.moneymanager.app.ui.settings.SettingsEntryPoint

/** Kept for the updater screen, which shares this chrome. */
@Composable
fun SimpleTopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    MoneyManagerTopBar(title = title, onBack = onBack, actions = actions)
}

@Composable
private fun SettingsSectionHeader(title: String, subtitle: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = MmSpacing.screen, end = MmSpacing.screen, top = MmSpacing.xl, bottom = MmSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(width = 4.dp, height = 22.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MmColors.accentFill)
        )
        Spacer(Modifier.width(MmSpacing.sm))
        Column(Modifier.weight(1f)) {
            Text(title, style = MmType.sectionTitle, color = MmColors.textPrimary)
            subtitle?.let { Text(it, style = MmType.caption, color = MmColors.textTertiary) }
        }
    }
}

@Composable
private fun SettingsGroup(
    modifier: Modifier = Modifier.padding(horizontal = MmSpacing.lg),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(modifier),
        shape = mmSquircle(24.dp),
        color = MmColors.surface,
        border = BorderStroke(0.7.dp, MmColors.outline.copy(alpha = 0.42f)),
        elevation = 0.dp
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsItemDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 64.dp, end = 14.dp)
            .height(0.7.dp)
            .background(MmColors.divider.copy(alpha = 0.72f))
    )
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    grouped: Boolean = false,
    showDivider: Boolean = true
) {
    if (grouped) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (onClick != null) Modifier.pressableClick(onClick = onClick) else Modifier)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    MmIconBadge(icon = icon, tint = MmColors.textSecondary, size = 38.dp)
                    Spacer(Modifier.width(MmSpacing.md))
                }
                Column(Modifier.weight(1f)) {
                    Text(title, style = MmType.body, color = MmColors.textPrimary)
                    subtitle?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            it,
                            style = MmType.caption,
                            color = MmColors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (trailing != null) {
                    trailing.invoke()
                } else if (onClick != null) {
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MmColors.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (showDivider) SettingsItemDivider()
        }
    } else {
        MmCard(
            modifier = Modifier.padding(horizontal = MmSpacing.lg, vertical = MmSpacing.xs),
            onClick = onClick,
            contentPadding = PaddingValues(MmSpacing.md)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    MmIconBadge(icon = icon, tint = MmColors.textSecondary, size = 42.dp)
                    Spacer(Modifier.width(MmSpacing.md))
                }
                Column(Modifier.weight(1f)) {
                    Text(title, style = MmType.body, color = MmColors.textPrimary)
                    subtitle?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            it,
                            style = MmType.caption,
                            color = MmColors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (trailing != null) {
                    trailing.invoke()
                } else if (onClick != null) {
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MmColors.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    badge: (@Composable () -> Unit)? = null,
    grouped: Boolean = false,
    showDivider: Boolean = true
) {
    if (grouped) {
        Column(Modifier.fillMaxWidth()) {
            val interaction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScale(interaction)
                    .toggleable(
                        value = checked,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Switch,
                        onValueChange = onCheckedChange
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MmIconBadge(icon = icon, tint = MmColors.textSecondary, size = 36.dp)
                Spacer(Modifier.width(MmSpacing.md))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(title, style = MmType.body, color = MmColors.textPrimary)
                        badge?.invoke()
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, style = MmType.caption, color = MmColors.textSecondary)
                    }
                }
                MmIosSwitch(
                    checked = checked,
                    onCheckedChange = null,
                    contentDescription = title
                )
            }
            if (showDivider) SettingsItemDivider()
        }
    } else {
        MmCard(
            modifier = Modifier.padding(horizontal = MmSpacing.lg, vertical = MmSpacing.xs),
            contentPadding = PaddingValues(horizontal = MmSpacing.md, vertical = MmSpacing.xs)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MmIconBadge(icon = icon, tint = MmColors.textSecondary, size = 40.dp)
                Spacer(Modifier.width(MmSpacing.md))
                Column(Modifier.weight(1f)) {
                    MmSwitchRow(
                        title = title,
                        subtitle = subtitle,
                        checked = checked,
                        onCheckedChange = onCheckedChange,
                        badge = badge
                    )
                }
            }
        }
    }
}

/**
 * The appearance controls, split out of the main Settings list so that page stays a short
 * index and this page can hold the theme and glass choices without crowding.
 */
@Composable
private fun AppearancePreview(
    darkMode: Boolean,
    amoledEnabled: Boolean,
    glassEnabled: Boolean,
    onSelect: (dark: Boolean, amoled: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = when {
        darkMode && amoledEnabled -> AppearancePreviewPalette(
            name = "AMOLED black",
            canvas = Color(0xFF000000),
            surface = Color(0xFF111216),
            line = Color(0xFF2A2D33),
            text = Color(0xFFF4F2EE),
            sub = Color(0xFF9CA2AA),
            income = Color(0xFF58C795),
            expense = Color(0xFFF07C72)
        )
        darkMode -> AppearancePreviewPalette(
            name = "Graphite dark",
            canvas = Color(0xFF15171B),
            surface = Color(0xFF1E2126),
            line = Color(0xFF30343B),
            text = Color(0xFFF2F0EC),
            sub = Color(0xFFA3A9B1),
            income = Color(0xFF58C795),
            expense = Color(0xFFF07C72)
        )
        else -> AppearancePreviewPalette(
            name = "Warm porcelain",
            canvas = Color(0xFFF6F2EC),
            surface = Color(0xFFFFFFFF),
            line = Color(0xFFE1DBD1),
            text = Color(0xFF1D2125),
            sub = Color(0xFF676D75),
            income = Color(0xFF2F7A54),
            expense = Color(0xFFB0483E)
        )
    }
    val shape = mmSquircle(24.dp)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = MmSpacing.lg)
            .clip(shape)
            .background(preview.canvas)
            .border(0.8.dp, preview.line, shape)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "PREVIEW",
                style = MmType.caption.copy(fontSize = 9.sp, letterSpacing = 1.sp),
                color = preview.sub,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.weight(1f))
            Text(
                preview.name + if (glassEnabled) " · Liquid Glass" else " · Opaque",
                style = MmType.caption,
                color = preview.sub,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(mmSquircle(18.dp))
                .background(preview.surface)
                .padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Text("Available balance", style = MmType.caption, color = preview.sub)
            Text(
                MoneyFormat.rupeesNoDecimals(Money(124_500_00L)),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = preview.text,
                maxLines = 1,
                softWrap = false
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PreviewAmountChip("Income", preview.income)
                PreviewAmountChip("Spent", preview.expense)
                PreviewAmountChip("Transfer", preview.sub)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
            AppearanceChoice(
                label = "Light",
                dot = Color(0xFFF6F2EC),
                selected = !darkMode,
                textColor = preview.text,
                subColor = preview.sub,
                modifier = Modifier.weight(1f)
            ) { onSelect(false, false) }
            AppearanceChoice(
                label = "Dark",
                dot = Color(0xFF1E2126),
                selected = darkMode && !amoledEnabled,
                textColor = preview.text,
                subColor = preview.sub,
                modifier = Modifier.weight(1f)
            ) { onSelect(true, false) }
            AppearanceChoice(
                label = "Black",
                dot = Color(0xFF000000),
                selected = darkMode && amoledEnabled,
                textColor = preview.text,
                subColor = preview.sub,
                modifier = Modifier.weight(1f)
            ) { onSelect(true, true) }
        }
    }
}

private data class AppearancePreviewPalette(
    val name: String,
    val canvas: Color,
    val surface: Color,
    val line: Color,
    val text: Color,
    val sub: Color,
    val income: Color,
    val expense: Color
)

@Composable
private fun PreviewAmountChip(label: String, tint: Color) {
    Row(
        Modifier
            .clip(mmSquircle(8.dp))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(tint))
        Text(label, style = MmType.caption.copy(fontSize = 9.sp), color = tint, maxLines = 1)
    }
}

@Composable
private fun AppearanceChoice(
    label: String,
    dot: Color,
    selected: Boolean,
    textColor: Color,
    subColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = mmSquircle(12.dp)
    Row(
        modifier
            .clip(shape)
            .border(
                width = if (selected) 1.2.dp else 0.7.dp,
                color = if (selected) textColor.copy(alpha = 0.55f) else subColor.copy(alpha = 0.30f),
                shape = shape
            )
            .pressableClick(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(13.dp).clip(CircleShape).background(dot).border(0.7.dp, subColor.copy(alpha = 0.45f), CircleShape))
        Text(
            label,
            style = MmType.caption.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
            color = if (selected) textColor else subColor,
            maxLines = 1
        )
    }
}

@Composable
fun AppearanceSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val entryPoint = remember {
        EntryPointAccessors.fromApplication(context.applicationContext, SettingsEntryPoint::class.java)
    }
    val homePreferences: HomePreferences = remember { entryPoint.homePreferences() }
    val appearancePreferences: AppearancePreferences = remember {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            AppearanceEntryPoint::class.java
        ).appearancePreferences()
    }

    val scrollChrome = rememberScrollChromeState(collapseDistance = 96.dp)
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerInset = with(LocalDensity.current) {
        if (headerHeightPx > 0) headerHeightPx.toDp() else 100.dp
    }
    var darkMode by remember { mutableStateOf(homePreferences.isDarkMode()) }
    val glassEnabled by appearancePreferences.glassEnabled.collectAsState()
    val amoledEnabled by appearancePreferences.amoledEnabled.collectAsState()

    Column(Modifier.fillMaxSize().background(MmColors.background)) {
        MoneyManagerTopBar(
            title = "Appearance",
            onBack = onBack,
            collapseProgress = scrollChrome.progress,
            keepTitleOnCollapse = true,
            modifier = Modifier
                .overlayWithoutLayoutSpace()
                .onSizeChanged { headerHeightPx = it.height }
        )
        Column(
            Modifier
                .fillMaxSize()
                .nestedScroll(scrollChrome.connection)
                .verticalScroll(rememberScrollState())
                .padding(top = headerInset)
                .padding(bottom = MmSpacing.xxl + LocalDockContentPadding.current)
        ) {
            AppearancePreview(
                darkMode = darkMode,
                amoledEnabled = amoledEnabled,
                glassEnabled = glassEnabled,
                onSelect = { dark, amoled ->
                    darkMode = dark
                    homePreferences.setDarkMode(dark)
                    appearancePreferences.setAmoledEnabled(amoled)
                },
                modifier = Modifier.padding(top = MmSpacing.md)
            )
            SettingsSectionHeader("Theme", "Choose how Money Manager feels")
            SettingsGroup {
                SettingsSwitchRow(
                    title = "Dark mode",
                    subtitle = "Use graphite surfaces and softer contrast at night",
                    icon = Icons.Filled.DarkMode,
                    checked = darkMode,
                    onCheckedChange = {
                        darkMode = it
                        homePreferences.setDarkMode(it)
                    },
                    grouped = true
                )
                SettingsSwitchRow(
                    title = "AMOLED black",
                    subtitle = if (darkMode) {
                        "Pure black canvas with deeper contrast"
                    } else {
                        "Turn on dark mode to see pure black"
                    },
                    icon = Icons.Filled.Brightness4,
                    checked = amoledEnabled,
                    onCheckedChange = appearancePreferences::setAmoledEnabled,
                    grouped = true,
                    showDivider = false
                )
            }

            SettingsSectionHeader("Liquid Glass", "Personalize blur and optical distortion")
            SettingsGroup {
                SettingsSwitchRow(
                    title = "Liquid Glass",
                    subtitle = if (glassEnabled) {
                        "Translucent surfaces with live backdrop effects"
                    } else {
                        "Off · surfaces use fully opaque theme colors"
                    },
                    icon = Icons.Filled.Info,
                    checked = glassEnabled,
                    onCheckedChange = appearancePreferences::setGlassEnabled,
                    grouped = true,
                    showDivider = false
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onImportStatement: () -> Unit,
    onBudget: () -> Unit = {},
    onAppUpdates: () -> Unit = {},
    onAppearance: () -> Unit = {}
) {
    val context = LocalContext.current
    val backupManager = remember {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            BackupEntryPoint::class.java
        ).backupManager()
    }
    val entryPoint = remember {
        EntryPointAccessors.fromApplication(context.applicationContext, SettingsEntryPoint::class.java)
    }
    val homePreferences: HomePreferences = remember { entryPoint.homePreferences() }
    val appLock: AppLock = remember { entryPoint.appLock() }

    val scope = rememberCoroutineScope()
    val scrollChrome = rememberScrollChromeState(collapseDistance = 144.dp)
    val pageGlassBackdrop = androidx.compose.runtime.key(LocalMmGlassBackdrop.current) { rememberVisiblePageGlassBackdrop() }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerInset = with(LocalDensity.current) {
        if (headerHeightPx > 0) headerHeightPx.toDp() else 100.dp
    }
    val snackbarState = remember { SnackbarHostState() }

    var backupFolder by remember { mutableStateOf(backupManager.configuredTreeUri()) }
    var backupBusy by remember { mutableStateOf(false) }
    var restoreBusy by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var lastBackup by remember { mutableStateOf(backupManager.lastSuccessfulBackup.value) }

    val showIncome by homePreferences.showIncome.collectAsState()
    val showCashSummary by homePreferences.showCashSummary.collectAsState()
    val hideAmounts by homePreferences.hideAmounts.collectAsState()
    var autoBackup by remember { mutableStateOf(backupManager.autoBackupEnabled()) }
    var lockEnabled by remember { mutableStateOf(appLock.isEnabled()) }
    var lockMethod by remember { mutableStateOf(appLock.method()) }
    var systemLockAvailable by remember { mutableStateOf(appLock.canUseSystemLock()) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showMethodPicker by remember { mutableStateOf(false) }
    // Set while the system screen-lock prompt is deciding whether the system method may be used.
    var pendingSystemVerify by remember { mutableStateOf(false) }
    // Non-null when the open PIN dialog is part of switching to the in-app PIN method, rather
    // than just changing or adding the recovery code.
    var pendingPinMethod by remember { mutableStateOf<LockMethod?>(null) }
    // True while the "turn app lock off?" confirmation is up, so the switch stays visually on
    // until the user confirms.
    var switchArmed by remember { mutableStateOf(false) }
    // Non-null while the "change how you unlock?" confirmation is up.
    var confirmSwitchTo by remember { mutableStateOf<LockMethod?>(null) }
    // Authorization for turning the lock off: the current credential must be presented first.
    // IN_APP_PIN re-uses the unlock keypad; SYSTEM_BIOMETRIC re-uses the platform prompt.
    var disablePinVerify by remember { mutableStateOf(false) }
    var disableSystemVerify by remember { mutableStateOf(false) }

    fun message(text: String) {
        scope.launch { snackbarState.showSnackbar(text) }
    }

    val backupFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching { backupManager.setTreeUri(uri) }
                .onFailure { message(it.message ?: "Could not use that folder") }
                .onSuccess {
                    backupFolder = uri
                    backupBusy = true
                    scope.launch {
                        backupManager.backupNow()
                            .onFailure { message(it.message ?: "Backup failed") }
                            .onSuccess {
                                lastBackup = backupManager.lastSuccessfulBackup.value
                                message("Backup created in the selected folder")
                            }
                        backupBusy = false
                    }
                }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                backupManager.exportCsvToUri(uri)
                    .onFailure { message(it.message ?: "CSV export failed") }
                    .onSuccess { message("CSV exported successfully") }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) pendingRestoreUri = uri
    }

    if (pendingRestoreUri != null) {
        MmDialog(
            onDismissRequest = { if (!restoreBusy) pendingRestoreUri = null },
            title = "Restore this backup?",
            message = "Everything in the app - transactions, accounts, bills and budgets - will be " +
                "replaced by the selected file. Your current data is kept as " +
                "moneymanager.db.pre_restore, and the app restarts when the restore is done. " +
                "Receipt images are not part of backups.",
            confirmLabel = if (restoreBusy) "Restoring…" else "Restore",
            confirmEnabled = !restoreBusy,
            confirmLoading = restoreBusy,
            dismissLabel = "Cancel",
            dismissEnabled = !restoreBusy,
            onConfirm = {
                val uri = pendingRestoreUri ?: return@MmDialog
                restoreBusy = true
                scope.launch {
                    backupManager.restoreFromUri(uri)
                        .onFailure {
                            message(it.message ?: "Restore failed; your data was left unchanged")
                            restoreBusy = false
                            pendingRestoreUri = null
                        }
                        .onSuccess { result ->
                            // Re-run the compatibility repair against the restored DB.
                            AccountingRepairPrefs.requireRepairOnNextLaunch(context)
                            message(
                                "Restored ${result.accountCount} accounts and " +
                                    "${result.transactionCount} transactions - restarting…"
                            )
                            restartApp(context)
                        }
                }
            }
        )
    }

    Box(Modifier.fillMaxSize()) {
      Box(Modifier.fillMaxSize().layerBackdrop(pageGlassBackdrop)) {
        Box(Modifier.fillMaxSize().background(MmColors.background))
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollChrome.connection)
                    .verticalScroll(rememberScrollState())
                    .padding(top = headerInset)
                    .padding(bottom = MmSpacing.xxl + LocalDockContentPadding.current)
            ) {
                MmSpotlightPanel(
                    eyebrow = "YOUR MONEY SPACE",
                    title = "Make it yours",
                    description = "Shape how you view, protect and back up your financial life.",
                    icon = Icons.Filled.Info,
                    modifier = Modifier.padding(horizontal = MmSpacing.lg, vertical = MmSpacing.sm)
                )
                SettingsSectionHeader("Appearance", "Choose how Money Manager feels")
                SettingsGroup {
                    SettingsRow(
                        title = "Appearance",
                        subtitle = "Dark mode, AMOLED and Liquid Glass",
                        icon = Icons.Filled.Brightness4,
                        onClick = onAppearance,
                        grouped = true,
                        showDivider = false
                    )
                }

                SettingsSectionHeader("Money & planning", "Keep your monthly picture clear")
                SettingsGroup {
                    SettingsRow(
                        title = "Monthly budget",
                        subtitle = "Set your personal spending limit for the month",
                        icon = Icons.Filled.MonetizationOn,
                        onClick = onBudget,
                        grouped = true,
                        showDivider = false
                    )
                }

                SettingsSectionHeader("Home screen", "Choose what deserves attention first")
                SettingsGroup {
                    SettingsSwitchRow(
                        title = "Show income",
                        subtitle = "Include this month's income in the dashboard summary",
                        icon = Icons.Filled.Share,
                        checked = showIncome,
                        onCheckedChange = homePreferences::setShowIncome,
                        grouped = true
                    )
                    SettingsSwitchRow(
                        title = "Show cash wallet",
                        subtitle = "Show the cash card and its monthly activity",
                        icon = Icons.Filled.MonetizationOn,
                        checked = showCashSummary,
                        onCheckedChange = homePreferences::setShowCashSummary,
                        grouped = true
                    )
                    SettingsSwitchRow(
                        title = "Hide amounts by default",
                        subtitle = "Balances and totals stay masked until you tap to reveal them",
                        icon = Icons.Filled.VisibilityOff,
                        checked = hideAmounts,
                        onCheckedChange = homePreferences::setHideAmounts,
                        grouped = true,
                        showDivider = false
                    )
                }

                SettingsSectionHeader("Security", "Protect access to your private ledger")
                SettingsGroup {
                    SettingsSwitchRow(
                        title = "App lock",
                        subtitle = if (lockEnabled) {
                            when (lockMethod) {
                                LockMethod.IN_APP_PIN ->
                                    "On · unlock with your in-app PIN after 30s in the background"
                                LockMethod.SYSTEM_BIOMETRIC ->
                                    "On · unlock with your fingerprint, face or device PIN"
                            }
                        } else "Protect the app with a PIN or your device screen lock",
                        icon = Icons.Filled.Lock,
                        checked = lockEnabled || switchArmed,
                        badge = if (lockEnabled) {
                            {
                                MmPill(
                                    text = if (lockMethod == LockMethod.IN_APP_PIN) "PIN" else "System",
                                    tint = MmColors.income,
                                    filled = true
                                )
                            }
                        } else null,
                        grouped = true,
                        showDivider = lockEnabled,
                        onCheckedChange = { enabled ->
                            when {
                                enabled -> {
                                    // The method choice always comes first: the PIN dialog only follows
                                    // when the in-app PIN method is picked, and the system method
                                    // verifies through Android's own screen-lock prompt instead.
                                    showMethodPicker = true
                                }
                                // Turning the lock off is confirmed so a stray tap can't strip
                                // protection from the whole app.
                                lockEnabled -> switchArmed = true
                                else -> Unit
                            }
                        }
                    )
                    if (lockEnabled) {
                        SettingsRow(
                            title = "Unlock with",
                            subtitle = when (lockMethod) {
                                LockMethod.IN_APP_PIN -> "In-app PIN"
                                LockMethod.SYSTEM_BIOMETRIC ->
                                    if (systemLockAvailable) "System screen lock (biometrics or device PIN)"
                                    else "System screen lock (needs a device screen lock)"
                            },
                            icon = when (lockMethod) {
                                LockMethod.IN_APP_PIN -> Icons.Filled.Password
                                LockMethod.SYSTEM_BIOMETRIC -> Icons.Filled.Fingerprint
                            },
                            onClick = { showMethodPicker = true },
                            grouped = true
                        )
                        SettingsRow(
                            title = if (appLock.hasPin()) "Change PIN" else "Add recovery PIN",
                            subtitle = when {
                                lockMethod == LockMethod.SYSTEM_BIOMETRIC && !appLock.hasPin() ->
                                    "Backup code in case biometrics fail or the screen lock is unavailable"
                                lockMethod == LockMethod.SYSTEM_BIOMETRIC ->
                                    "Backup code in case the screen lock is unavailable"
                                else -> "Set a new PIN for this device"
                            },
                            icon = Icons.Filled.Security,
                            onClick = { showPinDialog = true },
                            grouped = true,
                            showDivider = false
                        )
                    }
                }

                SettingsSectionHeader("Backup & restore", "Keep a safe copy without leaving the app")
                MmCard(modifier = Modifier.padding(horizontal = MmSpacing.lg, vertical = MmSpacing.xs)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MmIconBadge(icon = Icons.Filled.CloudUpload, tint = MmColors.textSecondary, size = 44.dp)
                        Spacer(Modifier.width(MmSpacing.md))
                        Column(Modifier.weight(1f)) {
                            Text("Backup & restore", style = MmType.sectionTitle, color = MmColors.textPrimary)
                            Text(
                                "Keeps a database snapshot and a CSV in the folder you choose",
                                style = MmType.caption,
                                color = MmColors.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(MmSpacing.md))
                    Text("Location", style = MmType.caption, color = MmColors.textSecondary)
                    Text(
                        if (backupFolder == null) "Not connected yet"
                        else DocumentFile.fromTreeUri(context, backupFolder!!)?.name ?: "Selected folder",
                        style = MmType.body,
                        color = MmColors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(MmSpacing.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (lastBackup == null) {
                            MmPill("No backup yet", tint = MmColors.warning, filled = true)
                        } else {
                            MmPill("Last backup ${prettyStamp(lastBackup)}", tint = MmColors.income, filled = true)
                        }
                    }
                    Spacer(Modifier.height(MmSpacing.md))
                    MmPrimaryButton(
                        text = when {
                            backupBusy -> "Creating backup…"
                            backupFolder == null -> "Choose folder & back up"
                            else -> "Back up now"
                        },
                        onClick = {
                            if (backupFolder == null) {
                                backupFolderLauncher.launch(null)
                                return@MmPrimaryButton
                            }
                            backupBusy = true
                            scope.launch {
                                backupManager.backupNow()
                                    .onFailure { message(it.message ?: "Backup failed") }
                                    .onSuccess {
                                        lastBackup = backupManager.lastSuccessfulBackup.value
                                        message("Backup created")
                                    }
                                backupBusy = false
                            }
                        },
                        enabled = !backupBusy,
                        loading = backupBusy,
                        icon = Icons.Filled.CloudUpload,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    )
                    Spacer(Modifier.height(MmSpacing.sm))
                    MmSecondaryButton(
                        text = if (backupFolder == null) "Choose backup folder" else "Change backup folder",
                        onClick = { backupFolderLauncher.launch(null) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(MmSpacing.sm))
                    MmSecondaryButton(
                        text = if (restoreBusy) "Restoring…" else "Restore from a backup file",
                        onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                        enabled = !restoreBusy && !backupBusy,
                        loading = restoreBusy,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Replaces everything with the selected backup file. " +
                            "Receipt images are not included.",
                        style = MmType.caption,
                        color = MmColors.textSecondary
                    )
                    Box(Modifier.fillMaxWidth()) {
                        MmSwitchRow(
                            title = "Automatic backup",
                            subtitle = if (backupFolder == null)
                                "Connect a folder to keep it up to date automatically"
                            else
                                "Every change is written to the folder shortly after you make it",
                            checked = autoBackup,
                            onCheckedChange = {
                                autoBackup = it
                                backupManager.setAutoBackupEnabled(it)
                            }
                        )
                    }
                    Text(
                        "Backup files are unencrypted. Anyone with access to the folder can read your financial data.",
                        style = MmType.caption,
                        color = MmColors.expense
                    )
                }

                SettingsSectionHeader("Data", "Move your information in and out")
                SettingsGroup {
                    SettingsRow(
                        title = "Export transactions as CSV",
                        subtitle = "Save your full history to a file you choose",
                        icon = Icons.Filled.Description,
                        onClick = { csvExportLauncher.launch("moneymanager_transactions.csv") },
                        grouped = true
                    )
                    SettingsRow(
                        title = "Import a statement",
                        subtitle = "Bring in a Moneyview consolidated CSV",
                        icon = Icons.Filled.Download,
                        onClick = onImportStatement,
                        grouped = true,
                        showDivider = false
                    )
                }

                SettingsSectionHeader("About", "Money Manager at a glance")
                SettingsGroup {
                    SettingsRow(
                        title = "App updates",
                        subtitle = "Check GitHub for the latest stable release",
                        icon = Icons.Filled.SystemUpdate,
                        onClick = onAppUpdates,
                        grouped = true
                    )
                    SettingsRow(
                        title = "Version ${BuildConfig.VERSION_NAME}",
                        subtitle = "Build ${BuildConfig.VERSION_CODE}",
                        icon = Icons.Filled.Info,
                        grouped = true,
                        showDivider = false
                    )
                }
            }
        }
      }
      androidx.compose.runtime.CompositionLocalProvider(
          LocalMmGlassBackdrop provides pageGlassBackdrop,
          LocalMmGlassEnabled provides true
      ) {
            MoneyManagerTopBar(
                title = "Settings",
                onBack = onBack,
                collapseProgress = scrollChrome.progress,
                keepTitleOnCollapse = true,
                modifier = Modifier.fillMaxWidth().zIndex(3f).onSizeChanged { headerHeightPx = it.height }
            )
      }

        MmSnackbarHost(
            hostState = snackbarState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    // The method chooser reuses the app's standard bottom sheet, exactly like the account and
    // category pickers, instead of a standout block of radio cards.
    if (showMethodPicker) {
        LockMethodSheet(
            // Nothing counts as selected until the lock is actually enabled.
            selected = if (lockEnabled) lockMethod else null,
            systemLockAvailable = systemLockAvailable,
            onSelect = { method ->
                showMethodPicker = false
                when {
                    method == LockMethod.SYSTEM_BIOMETRIC && !appLock.canUseSystemLock() -> {
                        systemLockAvailable = false
                        message("Set a screen lock on this device first")
                    }
                    // Switching methods while the lock is live is confirmed, so the protection
                    // never changes on a stray tap.
                    lockEnabled && method != lockMethod -> confirmSwitchTo = method
                    method == LockMethod.SYSTEM_BIOMETRIC -> pendingSystemVerify = true
                    else -> {
                        pendingPinMethod = LockMethod.IN_APP_PIN
                        showPinDialog = true
                    }
                }
            },
            onDismiss = { showMethodPicker = false }
        )
    }

    // Switching methods while the lock is on is confirmed first; the active method keeps
    // protecting the app until the user finishes the new one's setup.
    confirmSwitchTo?.let { target ->
        MmDialog(
            onDismissRequest = { confirmSwitchTo = null },
            title = "Change how you unlock?",
            message = if (target == LockMethod.SYSTEM_BIOMETRIC)
                "App lock will verify with this device's screen lock. Your in-app PIN " +
                    "stays saved as a recovery code."
            else
                "App lock will verify with a 4-8 digit code that only works in this app. " +
                    "The device screen lock stops being used.",
            confirmLabel = "Continue",
            onConfirm = {
                confirmSwitchTo = null
                if (target == LockMethod.SYSTEM_BIOMETRIC) {
                    pendingSystemVerify = true
                } else {
                    pendingPinMethod = LockMethod.IN_APP_PIN
                    showPinDialog = true
                }
            },
            dismissLabel = "Cancel"
        )
    }

    // Turning the lock off is destructive (the saved code is forgotten), so it is confirmed.
    if (switchArmed) {
        MmDialog(
            onDismissRequest = { switchArmed = false },
            title = "Turn off app lock?",
            message = "Your ledger will open without asking for verification, and the saved " +
                "recovery code is forgotten. You can turn the lock back on at any time.",
            confirmLabel = "Turn off",
            onConfirm = {
                switchArmed = false
                // Turning protection off requires proving the current credential first, so a
                // fleeting tap on an unlocked device can't silently strip the lock.
                when (lockMethod) {
                    LockMethod.SYSTEM_BIOMETRIC -> disableSystemVerify = true
                    LockMethod.IN_APP_PIN ->
                        if (appLock.hasPin()) disablePinVerify = true
                        else {
                            // Corrupt/lost PIN with a live lock: nothing to verify against.
                            lockEnabled = false
                            lockMethod = LockMethod.IN_APP_PIN
                            appLock.disable()
                            message("App lock turned off")
                        }
                }
            },
            dismissLabel = "Keep it on",
            destructive = true
        )
    }

    // The system method has no app-side secret to set up: the platform screen-lock prompt is the
    // verification. Success enables the lock directly; dismissing or failing keeps the lock off.
    if (pendingSystemVerify) {
        SystemLockPrompt(
            title = "Confirm to turn on app lock",
            subtitle = "Money Manager will use this device's screen lock",
            negativeButtonText = "Cancel",
            onUnlocked = {
                pendingSystemVerify = false
                appLock.enable(LockMethod.SYSTEM_BIOMETRIC)
                lockMethod = LockMethod.SYSTEM_BIOMETRIC
                lockEnabled = true
                systemLockAvailable = true
                message(
                    if (appLock.hasPin()) "App lock is on · unlock with your screen lock"
                    else "App lock is on · set a recovery PIN as a backup for biometric failures"
                )
            },
            onUnavailable = {
                pendingSystemVerify = false
                if (!lockEnabled) {
                    message("App lock stays off - the screen lock was not confirmed")
                } else {
                    message("Could not verify - still using the previous method")
                }
            }
        )
    }

    // Authorizing a turn-off through the system screen lock: success is the only path that clears
    // the lock. A cancellation or a failed prompt keeps protection engaged.
    if (disableSystemVerify) {
        SystemLockPrompt(
            title = "Confirm to turn off app lock",
            subtitle = "Verify it's you before disabling protection",
            negativeButtonText = "Keep it on",
            onUnlocked = {
                disableSystemVerify = false
                lockEnabled = false
                lockMethod = LockMethod.IN_APP_PIN
                appLock.disable()
                message("App lock turned off")
            },
            onUnavailable = {
                disableSystemVerify = false
                message("Could not verify - app lock stays on")
            },
            onCancelled = {
                disableSystemVerify = false
                message("App lock stays on")
            }
        )
    }

    // Authorizing a turn-off through the in-app PIN. The dialog runs PBKDF2 off the main thread.
    if (disablePinVerify) {
        PinVerifyDialog(
            expectedLength = appLock.pinLength(),
            onDismiss = { disablePinVerify = false },
            onVerify = { pin ->
                val ok = withContext(Dispatchers.Default) { appLock.verify(pin) }
                if (ok) {
                    disablePinVerify = false
                    lockEnabled = false
                    lockMethod = LockMethod.IN_APP_PIN
                    appLock.disable()
                    message("App lock turned off")
                }
                ok
            }
        )
    }

    if (showPinDialog) {
        PinSetupDialog(
            isChange = pendingPinMethod == null && appLock.hasPin(),
            onDismiss = {
                showPinDialog = false
                pendingPinMethod = null
            },
            onSubmit = { pin ->
                // PBKDF2 hashing is deliberately expensive: run it off the main thread so the
                // settings UI never janks or blocks while the PIN is salted and digested.
                val ok = withContext(Dispatchers.Default) { appLock.setPin(pin) }
                if (ok) {
                    pendingPinMethod?.let { method ->
                        appLock.setMethod(method)
                        pendingPinMethod = null
                    }
                    lockMethod = appLock.method()
                    lockEnabled = appLock.isEnabled()
                    showPinDialog = false
                    message(
                        if (lockMethod == LockMethod.SYSTEM_BIOMETRIC)
                            "Recovery PIN saved · app lock stays on your screen lock"
                        else "App lock is on with your PIN"
                    )
                }
                ok
            }
        )
    }
}

private fun prettyStamp(stamp: String?): String = stamp?.let {
    runCatching {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
            .format(SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).parse(it)!!)
    }.getOrNull() ?: it
} ?: ""

private fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

/**
 * Cold-restarts the app after a restore, so every collected flow and Room-backed
 * singleton is rebuilt against the restored database.
 */
private fun restartApp(context: Context) {
    val intent = Intent(context, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }
    runCatching { context.startActivity(intent) }
    Runtime.getRuntime().exit(0)
}

@Composable
fun FeedbackScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repoUrl = "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPOSITORY}"

    Column(Modifier.fillMaxSize().background(MmColors.background)) {
        MoneyManagerTopBar(title = "Help & feedback", onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(MmSpacing.lg)
                .revealOnAppear(),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)
        ) {
            MmSpotlightPanel(
                eyebrow = "HELP & FEEDBACK",
                title = "Help make the app better",
                description = "Share the screen, expected result and what happened. Never attach exports or backups to a public issue.",
                icon = Icons.Filled.BugReport,
                tint = MmColors.accent
            )
            SettingsGroup(modifier = Modifier) {
                SettingsRow(
                    title = "Report a bug",
                    subtitle = "Opens a new issue on the project's GitHub repository",
                    icon = Icons.Filled.BugReport,
                    grouped = true,
                    onClick = { openUrl(context, "$repoUrl/issues/new") }
                )
                SettingsRow(
                    title = "Browse existing issues",
                    subtitle = "Check whether someone already reported it",
                    icon = Icons.Filled.Description,
                    grouped = true,
                    onClick = { openUrl(context, "$repoUrl/issues") }
                )
                SettingsRow(
                    title = "Project repository",
                    subtitle = repoUrl,
                    icon = Icons.Filled.Code,
                    grouped = true,
                    showDivider = false,
                    onClick = { openUrl(context, repoUrl) }
                )
            }
        }
    }
}

private data class LicenseEntry(val name: String, val license: String)

private val LICENSES = listOf(
    LicenseEntry("AndroidX / Jetpack Compose", "Apache License 2.0"),
    LicenseEntry("Kotlin & kotlinx.coroutines", "Apache License 2.0"),
    LicenseEntry("Room", "Apache License 2.0"),
    LicenseEntry("Hilt / Dagger", "Apache License 2.0"),
    LicenseEntry("WorkManager", "Apache License 2.0"),
    LicenseEntry("Navigation Compose", "Apache License 2.0"),
    LicenseEntry("OpenCSV", "Apache License 2.0"),
    LicenseEntry("Gson", "Apache License 2.0"),
    LicenseEntry("Timber", "Apache License 2.0"),
    LicenseEntry("JUnit & Robolectric (test only)", "Eclipse Public License 1.0 / MIT")
)

@Composable
fun OpenSourceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repoUrl = "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPOSITORY}"

    Column(Modifier.fillMaxSize().background(MmColors.background)) {
        MoneyManagerTopBar(title = "Open source", onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(MmSpacing.lg)
                .revealOnAppear(),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)
        ) {
            MmSpotlightPanel(
                eyebrow = "OPEN SOURCE",
                title = "Built in the open",
                description = "A local-first finance app. Your ledger stays on this device unless you choose to export it.",
                icon = Icons.Filled.Code,
                tint = MmColors.brand
            )
            MmCard {
                Text("Source repository", style = MmType.sectionTitle, color = MmColors.textPrimary)
                Spacer(Modifier.height(MmSpacing.md))
                MmPrimaryButton(
                    text = "Open the repository",
                    onClick = { openUrl(context, repoUrl) },
                    icon = Icons.Filled.Code,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            MmCard {
                Text("Third-party libraries", style = MmType.sectionTitle, color = MmColors.textPrimary)
                Spacer(Modifier.height(MmSpacing.sm))
                LICENSES.forEach { entry ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(entry.name, style = MmType.body, color = MmColors.textPrimary, modifier = Modifier.weight(1f))
                        Text(entry.license, style = MmType.caption, color = MmColors.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repoUrl = "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPOSITORY}"

    Column(Modifier.fillMaxSize().background(MmColors.background)) {
        MoneyManagerTopBar(title = "About", onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(MmSpacing.lg)
                .revealOnAppear(),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)
        ) {
            MmSpotlightPanel(
                eyebrow = "MONEY MANAGER",
                title = "Your finances, on your device",
                description = "Version ${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE} · local-first by design.",
                icon = Icons.Filled.Info,
                tint = MmColors.brand
            )
            SettingsGroup(modifier = Modifier) {
                SettingsRow(
                    title = "Project repository",
                    subtitle = "Source code and documentation",
                    icon = Icons.Filled.Code,
                    grouped = true,
                    onClick = { openUrl(context, repoUrl) }
                )
                SettingsRow(
                    title = "Privacy",
                    subtitle = "Transactions, accounts and receipts stay in the app's private storage",
                    icon = Icons.Filled.Security,
                    grouped = true
                )
                SettingsRow(
                    title = "Licenses",
                    subtitle = "Open-source dependencies used by this app",
                    icon = Icons.Filled.Description,
                    grouped = true,
                    showDivider = false
                )
            }
        }
    }
}

/**
 * Compact authorization prompt for turning the app lock off with the in-app PIN. Verification
 * runs through [onVerify] (which must hop off the main thread for PBKDF2) and the dialog stays
 * open with an error until the correct PIN is entered.
 */
@Composable
private fun PinVerifyDialog(
    expectedLength: Int,
    onDismiss: () -> Unit,
    onVerify: suspend (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    MmDialog(
        onDismissRequest = { if (!checking) onDismiss() },
        title = "Confirm your PIN",
        message = "Enter your current PIN to turn off app lock.",
        confirmLabel = "Confirm",
        confirmEnabled = !checking,
        confirmLoading = checking,
        dismissLabel = "Cancel",
        dismissEnabled = !checking,
        onConfirm = {
            if (pin.length < 4) {
                error = "Enter your PIN"
                return@MmDialog
            }
            checking = true
            val entered = pin
            scope.launch {
                val ok = onVerify(entered)
                checking = false
                if (!ok) {
                    pin = ""
                    error = "Incorrect PIN"
                }
            }
        },
        content = {
            Spacer(Modifier.height(MmSpacing.md))
            OutlinedTextField(
                value = pin,
                onValueChange = { value ->
                    pin = value.filter { it.isDigit() }.take(expectedLength.coerceIn(4, 8))
                    error = null
                },
                label = { Text("PIN") },
                singleLine = true,
                enabled = !checking,
                isError = error != null,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                ),
                shape = mmSquircle(18.dp),
                colors = com.moneymanager.app.ui.components.mmFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            error?.let {
                Spacer(Modifier.height(MmSpacing.xs))
                Text(it, style = MmType.caption, color = MmColors.expense)
            }
        }
    )
}
