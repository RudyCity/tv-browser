package io.rudycity.tvbrowser.compose

import android.app.Activity
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.rudycity.tvbrowser.BrowserChrome

/** Check if a URL represents an empty or start page (e.g. about:blank). */
internal fun isBlankOrHomeUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return true
    val lower = url.trim().lowercase()
    return lower == "about:blank" ||
           lower == "about:start" ||
           lower == "about:home" ||
           lower == "about:newtab" ||
           lower.startsWith("about:blank")
}

private data class ChromeSnapshot(
    val url: String = "",
    val loading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val bookmarked: Boolean = false,
    val tabCount: Int = 1
)

private data class TabSheetState(
    val items: List<BrowserChrome.TabItem>,
    val maxTabs: Int,
    val handler: BrowserChrome.TabSheetHandler
)

private data class HistorySheetState(
    val items: List<BrowserChrome.HistoryItem>,
    val handler: BrowserChrome.HistoryHandler
)

private data class BookmarkSheetState(
    val items: List<BrowserChrome.BookmarkItem>,
    val handler: BrowserChrome.BookmarkHandler
)

private data class SettingsSheetState(
    val state: BrowserChrome.SettingsState,
    val handler: BrowserChrome.SettingsHandler
)

private data class ExtensionSheetState(
    val items: List<BrowserChrome.ExtensionItem>,
    val currentHost: String,
    val handler: BrowserChrome.ExtensionManagerHandler
)

private data class ToolsSheetState(
    val state: BrowserChrome.ToolsState,
    val handler: BrowserChrome.ToolsHandler
)

/**
 * Modern minimalist toolbar for Rudy Browser.
 * Adheres to Rudy Design System v2: bespoke line iconography, cool-slate surfaces,
 * 48dp touch targets, WCAG AA contrast, and zero stock Material slop.
 */
class ComposeBrowserToolbar(
    activity: Activity,
    private val actions: BrowserChrome.Actions
) : BrowserChrome {

    private var darkMode by mutableStateOf(
        activity.getSharedPreferences("tv_browser", android.content.Context.MODE_PRIVATE)
            .getBoolean("dark_mode", true)
    )
    private var snapshot by mutableStateOf(ChromeSnapshot())
    private var tabItems by mutableStateOf<List<BrowserChrome.TabItem>>(emptyList())
    private var focusSignal by mutableIntStateOf(0)

    // Modal Sheet States
    private var tabSheet by mutableStateOf<TabSheetState?>(null)
    private var historySheet by mutableStateOf<HistorySheetState?>(null)
    private var bookmarkSheet by mutableStateOf<BookmarkSheetState?>(null)
    private var settingsSheet by mutableStateOf<SettingsSheetState?>(null)
    private var extensionSheet by mutableStateOf<ExtensionSheetState?>(null)
    private var toolsSheet by mutableStateOf<ToolsSheetState?>(null)

    // Common Dialog States
    private var actionSheet by mutableStateOf<ActionSheet?>(null)
    private var richActionSheet by mutableStateOf<RichActionSheet?>(null)
    private var confirmationSheet by mutableStateOf<ConfirmationRequest?>(null)
    private var securityConfirmationSheet by mutableStateOf<SecurityConfirmationRequest?>(null)
    private var aboutSheet by mutableStateOf<AboutInfo?>(null)

    private val composeView = ComposeView(activity).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setContent {
            RudyBrowserTheme(darkMode) {
                Surface(
                    color = RudyTheme.palette.toolbar,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val headerLayout = ChromeHeaderLayout.forViewport(
                            maxWidth.value.toInt(), LocalConfiguration.current.screenHeightDp
                        )
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (headerLayout.showTabStrip && tabItems.isNotEmpty()) {
                                TabletTabStrip(
                                    tabs = tabItems,
                                    onSelect = { actions.selectTab(it) },
                                    onClose = { actions.closeTab(it) },
                                    onNewTab = { actions.newTab() }
                                )
                            }
                            BrowserMinimalistHeader(
                                snapshot = snapshot,
                                actions = actions,
                                focusSignal = focusSignal,
                                headerLayout = headerLayout,
                                onOpenTabs = { actions.tabs() }
                            )
                        }
                    }
                }

                // Modal Bottom Sheet Overlays
                tabSheet?.let { sheet ->
                    BrowserTabManagerDialog(
                        items = sheet.items,
                        maxTabs = sheet.maxTabs,
                        handler = sheet.handler,
                        onDismiss = { tabSheet = null }
                    )
                }

                historySheet?.let { sheet ->
                    BrowserHistoryManagerDialog(
                        items = sheet.items,
                        handler = sheet.handler,
                        onDismiss = { historySheet = null }
                    )
                }

                bookmarkSheet?.let { sheet ->
                    BrowserBookmarkManagerDialog(
                        items = sheet.items,
                        handler = sheet.handler,
                        onDismiss = { bookmarkSheet = null }
                    )
                }

                settingsSheet?.let { sheet ->
                    BrowserSettingsDialog(
                        state = sheet.state,
                        handler = sheet.handler,
                        onDismiss = { settingsSheet = null }
                    )
                }

                extensionSheet?.let { sheet ->
                    BrowserExtensionManagerDialog(
                        items = sheet.items,
                        currentHost = sheet.currentHost,
                        handler = sheet.handler,
                        onDismiss = { extensionSheet = null }
                    )
                }

                toolsSheet?.let { sheet ->
                    BrowserToolsManagerDialog(
                        state = sheet.state,
                        handler = sheet.handler,
                        onDismiss = { toolsSheet = null }
                    )
                }

                actionSheet?.let { sheet ->
                    BrowserActionsDialog(
                        sheet = sheet,
                        onDismiss = { actionSheet = null },
                        onChoice = { index ->
                            actionSheet = null
                            sheet.callback.onChoice(index)
                        }
                    )
                }

                richActionSheet?.let { sheet ->
                    BrowserRichActionsDialog(
                        sheet = sheet,
                        onDismiss = { richActionSheet = null },
                        onChoice = { index ->
                            richActionSheet = null
                            sheet.callback.onChoice(index)
                        }
                    )
                }

                confirmationSheet?.let { request ->
                    BrowserConfirmationDialog(
                        request = request,
                        onDismiss = { confirmationSheet = null },
                        onConfirm = {
                            confirmationSheet = null
                            request.callback.run()
                        }
                    )
                }

                securityConfirmationSheet?.let { request ->
                    BrowserSecurityConfirmationDialog(
                        request = request,
                        onDismiss = { securityConfirmationSheet = null },
                        onConfirm = {
                            securityConfirmationSheet = null
                            request.callback.run()
                        }
                    )
                }

                aboutSheet?.let { info ->
                    BrowserAboutDialog(
                        info = info,
                        onDismiss = { aboutSheet = null }
                    )
                }
            }
        }
    }

    override fun view(): View = composeView

    override fun setDarkTheme(dark: Boolean) { darkMode = dark }

    override fun focusAddress() { focusSignal += 1 }

    override fun update(
        url: String?,
        loading: Boolean,
        progress: Int,
        canGoBack: Boolean,
        canGoForward: Boolean,
        bookmarked: Boolean
    ) {
        update(url, loading, progress, canGoBack, canGoForward, bookmarked, snapshot.tabCount)
    }

    override fun update(
        url: String?,
        loading: Boolean,
        progress: Int,
        canGoBack: Boolean,
        canGoForward: Boolean,
        bookmarked: Boolean,
        tabCount: Int
    ) {
        snapshot = ChromeSnapshot(
            url = url.orEmpty(),
            loading = loading,
            progress = progress.coerceIn(0, 100),
            canGoBack = canGoBack,
            canGoForward = canGoForward,
            bookmarked = bookmarked,
            tabCount = tabCount.coerceAtLeast(1)
        )
    }

    override fun updateTabs(items: MutableList<BrowserChrome.TabItem>?, maxTabs: Int) {
        tabItems = items?.toList().orEmpty()
        if (items != null && items.isNotEmpty()) {
            snapshot = snapshot.copy(tabCount = items.size)
        }
    }

    override fun showTabManager(
        items: MutableList<BrowserChrome.TabItem>?,
        maxTabs: Int,
        handler: BrowserChrome.TabSheetHandler?
    ): Boolean {
        if (items == null || handler == null) return false
        tabSheet = TabSheetState(items.toList(), maxTabs, handler)
        return true
    }

    override fun showHistoryManager(
        items: MutableList<BrowserChrome.HistoryItem>?,
        handler: BrowserChrome.HistoryHandler?
    ): Boolean {
        if (items == null || handler == null) return false
        historySheet = HistorySheetState(items.toList(), handler)
        return true
    }

    override fun showBookmarkManager(
        items: MutableList<BrowserChrome.BookmarkItem>?,
        handler: BrowserChrome.BookmarkHandler?
    ): Boolean {
        if (items == null || handler == null) return false
        bookmarkSheet = BookmarkSheetState(items.toList(), handler)
        return true
    }

    override fun showSettings(
        state: BrowserChrome.SettingsState?,
        handler: BrowserChrome.SettingsHandler?
    ): Boolean {
        if (state == null || handler == null) return false
        settingsSheet = SettingsSheetState(state, handler)
        return true
    }

    override fun showExtensionManager(
        items: MutableList<BrowserChrome.ExtensionItem>?,
        currentHost: String?,
        handler: BrowserChrome.ExtensionManagerHandler?
    ): Boolean {
        if (items == null || handler == null) return false
        extensionSheet = ExtensionSheetState(items.toList(), currentHost.orEmpty(), handler)
        return true
    }

    override fun showToolsManager(
        state: BrowserChrome.ToolsState?,
        handler: BrowserChrome.ToolsHandler?
    ): Boolean {
        if (state == null || handler == null) return false
        toolsSheet = ToolsSheetState(state, handler)
        return true
    }

    override fun showActions(
        title: String,
        labels: Array<String>,
        handler: BrowserChrome.ChoiceHandler
    ) {
        if (labels.isNotEmpty()) actionSheet = ActionSheet(title, labels.toList(), handler)
    }

    override fun showRichActions(
        title: String?,
        items: MutableList<BrowserChrome.ActionItem>?,
        emptyTitle: String?,
        emptyDetail: String?,
        handler: BrowserChrome.ChoiceHandler?
    ): Boolean {
        if (items == null || handler == null) return false
        richActionSheet = RichActionSheet(
            title = title.orEmpty(),
            items = items.toList(),
            emptyTitle = emptyTitle.orEmpty(),
            emptyDetail = emptyDetail.orEmpty(),
            callback = handler
        )
        return true
    }

    override fun showConfirmation(
        title: String,
        message: String,
        actionLabel: String,
        onConfirm: Runnable
    ) {
        confirmationSheet = ConfirmationRequest(title, message, actionLabel, onConfirm)
    }

    override fun showSecurityConfirmation(
        title: String?,
        summary: String?,
        sourceLabel: String?,
        destinationLabel: String?,
        warning: String?,
        safeDismissLabel: String?,
        confirmLabel: String?,
        destructive: Boolean,
        onConfirm: Runnable?
    ): Boolean {
        if (title == null || onConfirm == null) return false
        securityConfirmationSheet = SecurityConfirmationRequest(
            title = title,
            summary = summary.orEmpty(),
            sourceLabel = sourceLabel.orEmpty(),
            destinationLabel = destinationLabel.orEmpty(),
            warning = warning.orEmpty(),
            safeDismissLabel = safeDismissLabel ?: "Cancel",
            confirmLabel = confirmLabel ?: "Confirm",
            destructive = destructive,
            callback = onConfirm
        )
        return true
    }

    override fun showAbout(
        appName: String?,
        versionName: String?,
        packageId: String?,
        flavor: String?,
        androidSdk: Int,
        activeEngine: String?,
        engineDetail: String?,
        cleartextAllowed: Boolean,
        openTabs: Int
    ): Boolean {
        aboutSheet = AboutInfo(
            appName = appName.orEmpty(),
            versionName = versionName.orEmpty(),
            packageId = packageId.orEmpty(),
            flavor = flavor.orEmpty(),
            androidSdk = androidSdk,
            activeEngine = activeEngine.orEmpty(),
            engineDetail = engineDetail.orEmpty(),
            cleartextAllowed = cleartextAllowed,
            openTabs = openTabs
        )
        return true
    }
}

/**
 * The page stays dominant: essential controls remain visible and additional
 * navigation actions are disclosed in the existing browser menu.
 */
@Composable
private fun BrowserMinimalistHeader(
    snapshot: ChromeSnapshot,
    actions: BrowserChrome.Actions,
    focusSignal: Int,
    headerLayout: ChromeHeaderLayout,
    onOpenTabs: () -> Unit
) {
    val palette = RudyTheme.palette
    var showMenuSheet by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = RudySpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RudySpacing.xs)
        ) {
            ChromeIconButton(
                label = stringResource(R.string.rui_back),
                enabled = snapshot.canGoBack,
                onClick = { actions.back() }
            ) { tint -> RudyIcons.Back(tint = tint, size = 22.dp) }

            if (headerLayout.showForward) {
                ChromeIconButton(
                    label = stringResource(R.string.rui_forward),
                    enabled = snapshot.canGoForward,
                    onClick = { actions.forward() }
                ) { tint -> RudyIcons.Forward(tint = tint, size = 22.dp) }
            }
            if (headerLayout.showHome) {
                ChromeIconButton(
                    label = stringResource(R.string.rui_home),
                    onClick = { actions.home() }
                ) { tint -> RudyIcons.Home(tint = tint, size = 22.dp) }
            }

            Box(modifier = Modifier.weight(1f)) {
                MinimalistOmnibox(
                    snapshot = snapshot,
                    onNavigate = { actions.navigate(it) },
                    focusSignal = focusSignal,
                    compact = headerLayout.compact
                )
            }
            if (headerLayout.showReload) {
                ChromeIconButton(
                    label = stringResource(R.string.rui_reload),
                    onClick = { actions.reload() }
                ) { tint -> RudyIcons.Reload(tint = tint, size = 22.dp) }
            }

            TabCounterButton(snapshot.tabCount, onOpenTabs)
            ChromeIconButton(
                label = stringResource(R.string.rui_more),
                onClick = { showMenuSheet = true }
            ) { tint -> RudyIcons.More(tint = tint, size = 22.dp) }
        }

        // Reserve the same height in idle and loading states to avoid viewport jumps.
        if (snapshot.loading) {
            LinearProgressIndicator(
                progress = { snapshot.progress / 100f },
                modifier = Modifier.fillMaxWidth().height(RudyDimensions.progressHeight),
                color = palette.accent,
                trackColor = palette.outlineSubtle
            )
        } else {
            Box(modifier = Modifier.fillMaxWidth().height(RudyDimensions.progressHeight)
                .background(palette.outlineSubtle.copy(alpha = 0.5f)))
        }
    }

    if (showMenuSheet) {
        BrowserMenuBottomSheet(snapshot, actions, onDismiss = { showMenuSheet = false })
    }
}

@Composable
private fun ChromeIconButton(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    val palette = RudyTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val tint = when {
        !enabled -> palette.muted.copy(alpha = 0.42f)
        focused -> palette.onAccent
        else -> palette.foreground
    }
    Box(
        modifier = Modifier
            .size(RudyDimensions.touchTarget)
            .rudyInteractiveFeedback(interaction, RudyCorners.control)
            .clip(RudyCorners.control)
            .background(if (focused && enabled) palette.accent else Color.Transparent)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) { icon(tint) }
}

/**
 * Modern Omnibox with Lock/Search icon, editing clear button, and focus elevation.
 * Automatically clears (auto-deletes) about:blank/start URLs on click/focus,
 * and automatically selects-all ("di-blok") any website URL for immediate replacement.
 */
@Composable
private fun MinimalistOmnibox(
    snapshot: ChromeSnapshot,
    onNavigate: (String) -> Unit,
    focusSignal: Int,
    compact: Boolean
) {
    val palette = RudyTheme.palette
    val addressLabel = stringResource(R.string.rui_address)
    val isBlankPage = isBlankOrHomeUrl(snapshot.url)

    // Formatted host for non-focused display (clean domain, never "about:blank")
    val displayHost = remember(snapshot.url) {
        if (isBlankOrHomeUrl(snapshot.url)) {
            ""
        } else {
            val clean = snapshot.url.removePrefix("https://").removePrefix("http://")
            clean.substringBefore('/')
        }
    }

    var textFieldValue by remember {
        mutableStateOf(
            if (isBlankPage) TextFieldValue("")
            else TextFieldValue(displayHost)
        )
    }
    var hasFocus by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    // Sync state when URL changes externally while not actively typing
    LaunchedEffect(snapshot.url) {
        if (!hasFocus) {
            val isBlank = isBlankOrHomeUrl(snapshot.url)
            textFieldValue = if (isBlank) {
                TextFieldValue("")
            } else {
                TextFieldValue(displayHost)
            }
        }
    }

    // When focus is requested from external trigger (e.g. Home search bar or shortcut)
    LaunchedEffect(focusSignal) {
        if (focusSignal > 0) {
            focusRequester.requestFocus()
            val isBlank = isBlankOrHomeUrl(snapshot.url)
            textFieldValue = if (isBlank) {
                // Auto-delete: blank/about:blank is cleared immediately
                TextFieldValue(text = "", selection = TextRange.Zero)
            } else {
                // Auto select-all: URL is fully "di-blok" for instant overwrite
                val fullUrl = snapshot.url
                TextFieldValue(text = fullUrl, selection = TextRange(0, fullUrl.length))
            }
            keyboard?.show()
        }
    }

    val isSecure = snapshot.url.startsWith("https://", ignoreCase = true)
    val omniboxBackground = if (hasFocus) palette.omniboxFocused else palette.omnibox
    val borderColor = if (hasFocus) palette.accent else palette.outlineSubtle.copy(alpha = 0.6f)

    Surface(
        color = omniboxBackground,
        shape = RudyCorners.omnibox,
        modifier = Modifier
            .fillMaxWidth()
            .height(RudyDimensions.omniboxHeight)
            .border(if (hasFocus) RudyDimensions.focusStroke else RudyDimensions.hairline,
                borderColor, RudyCorners.omnibox)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
                        val wasFocused = hasFocus
                        hasFocus = state.hasFocus
                        if (state.hasFocus && !wasFocused) {
                            val isBlank = isBlankOrHomeUrl(snapshot.url)
                            if (isBlank) {
                                // Auto delete: blank URL is cleared immediately
                                textFieldValue = TextFieldValue(text = "", selection = TextRange.Zero)
                            } else {
                                // Auto select-all: URL is fully "di-blok"
                                val urlToEdit = snapshot.url
                                textFieldValue = TextFieldValue(
                                    text = urlToEdit,
                                    selection = TextRange(0, urlToEdit.length)
                                )
                            }
                        } else if (!state.hasFocus && wasFocused) {
                            // On blur, revert to host display if not empty
                            val isBlank = isBlankOrHomeUrl(snapshot.url)
                            if (isBlank) {
                                textFieldValue = TextFieldValue("")
                            } else {
                                val clean = snapshot.url.removePrefix("https://").removePrefix("http://")
                                textFieldValue = TextFieldValue(clean.substringBefore('/'))
                            }
                        }
                }
                .focusGroup()
                .padding(horizontal = if (compact) RudySpacing.sm else RudySpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RudySpacing.xs)
        ) {
            // Lock or Search icon
            if (!(compact && hasFocus)) {
                if (isSecure && !isBlankPage) {
                    RudyIcons.Lock(size = 18.dp, tint = palette.positive)
                } else {
                    RudyIcons.Search(size = 18.dp, tint = palette.muted)
                }
            }

            // Address Input with auto-select and auto-delete
            BasicTextField(
                value = textFieldValue,
                onValueChange = { newValue ->
                    textFieldValue = newValue
                },
                singleLine = true,
                textStyle = RudyTypography.bodyMedium.copy(color = palette.foreground),
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Go,
                    keyboardType = KeyboardType.Uri
                ),
                keyboardActions = KeyboardActions(
                    onGo = {
                        val target = textFieldValue.text.trim()
                        focusManager.clearFocus()
                        keyboard?.hide()
                        if (target.isNotBlank()) {
                            onNavigate(target)
                        }
                    }
                ),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (textFieldValue.text.isEmpty()) {
                            Text(
                                text = addressLabel,
                                style = RudyTypography.bodyMedium,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .semantics { contentDescription = addressLabel }
            )

            // Clear button while focused and has text
            if (hasFocus && textFieldValue.text.isNotEmpty()) {
                ChromeIconButton(
                    label = stringResource(R.string.rui_clear),
                    onClick = {
                        textFieldValue = TextFieldValue(text = "", selection = TextRange.Zero)
                        focusRequester.requestFocus()
                    }
                ) { tint -> RudyIcons.Clear(size = 18.dp, tint = tint) }
            }
        }
    }
}

@Composable
private fun TabCounterButton(count: Int, onClick: () -> Unit) {
    val palette = RudyTheme.palette
    val formattedCount = if (count > 99) "99+" else count.toString()
    ChromeIconButton(
        label = stringResource(R.string.rui_tabs, count),
        onClick = onClick
    ) { tint ->
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RudyCorners.badge)
                .border(RudyDimensions.hairline, tint, RudyCorners.badge),
            contentAlignment = Alignment.Center
        ) {
            Text(formattedCount, style = RudyTypography.labelMedium,
                color = tint)
        }
    }
}

/**
 * Flagship Control Center Menu (Modal Bottom Sheet).
 * Replaces crude standard dropdown menus with a world-class browser action sheet.
 */
@Composable
private fun BrowserMenuBottomSheet(
    snapshot: ChromeSnapshot,
    actions: BrowserChrome.Actions,
    onDismiss: () -> Unit
) {
    val palette = RudyTheme.palette

    RudyBottomSheet(
        title = "Rudy Browser",
        subtitle = snapshot.url.ifEmpty { stringResource(R.string.rui_menu_sub) },
        icon = { RudyIcons.RudyMark(size = 22.dp) },
        onDismiss = onDismiss,
        swipeDismissEnabled = true
    ) {
        // Quick 4-Action Pill Bar
        Surface(
            color = palette.surfaceElevated,
            shape = RudyCorners.tile,
            modifier = Modifier
                .fillMaxWidth()
                .border(RudyDimensions.hairline, palette.outlineSubtle.copy(alpha = 0.6f), RudyCorners.tile)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = RudySpacing.sm, horizontal = RudySpacing.xs),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickIconAction(
                    label = stringResource(R.string.rui_reload),
                    icon = { RudyIcons.Reload(size = 20.dp, tint = palette.accent) },
                    onClick = {
                        onDismiss()
                        actions.reload()
                    }
                )
                QuickIconAction(
                    label = if (snapshot.bookmarked) stringResource(R.string.rui_saved) else stringResource(R.string.rui_bookmark),
                    icon = {
                        RudyIcons.Star(
                            filled = snapshot.bookmarked,
                            size = 20.dp,
                            tint = if (snapshot.bookmarked) palette.accent else palette.foreground
                        )
                    },
                    onClick = {
                        onDismiss()
                        actions.bookmark()
                    }
                )
                QuickIconAction(
                    label = stringResource(R.string.rui_home),
                    icon = { RudyIcons.Home(size = 20.dp, tint = palette.foreground) },
                    onClick = {
                        onDismiss()
                        actions.home()
                    }
                )
                QuickIconAction(
                    label = stringResource(R.string.rui_forward),
                    icon = {
                        RudyIcons.Forward(
                            size = 20.dp,
                            tint = if (snapshot.canGoForward) palette.foreground else palette.muted.copy(alpha = 0.35f)
                        )
                    },
                    enabled = snapshot.canGoForward,
                    onClick = {
                        onDismiss()
                        actions.forward()
                    }
                )
            }
        }

        // Section 1: Library & Tabs
        Text(
            text = stringResource(R.string.rui_library_tabs),
            style = RudyTypography.labelMedium,
            color = palette.muted.copy(alpha = 0.85f),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = RudySpacing.xs, top = RudySpacing.xs)
        )

        Surface(
            color = palette.surfaceElevated,
            shape = RudyCorners.tile,
            modifier = Modifier
                .fillMaxWidth()
                .border(RudyDimensions.hairline, palette.outlineSubtle.copy(alpha = 0.6f), RudyCorners.tile)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MenuRowItem(
                    title = stringResource(R.string.rui_tabs_label),
                    subtitle = stringResource(R.string.rui_tabs_count, snapshot.tabCount),
                    icon = { RudyIcons.Tabs(size = 18.dp, tint = palette.accent) },
                    onClick = {
                        onDismiss()
                        actions.tabs()
                    }
                )
                MenuDivider()
                MenuRowItem(
                    title = stringResource(R.string.rui_bookmarks),
                    subtitle = stringResource(R.string.rui_bookmarks_sub),
                    icon = { RudyIcons.Bookmark(size = 18.dp, tint = palette.accent) },
                    onClick = {
                        onDismiss()
                        actions.bookmarks()
                    }
                )
                MenuDivider()
                MenuRowItem(
                    title = stringResource(R.string.rui_history),
                    subtitle = stringResource(R.string.rui_history_sub),
                    icon = { RudyIcons.History(size = 18.dp, tint = palette.accent) },
                    onClick = {
                        onDismiss()
                        actions.history()
                    }
                )
            }
        }

        // Section 2: Tools & Add-ons
        Text(
            text = stringResource(R.string.rui_tools_ext),
            style = RudyTypography.labelMedium,
            color = palette.muted.copy(alpha = 0.85f),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = RudySpacing.xs, top = RudySpacing.xs)
        )

        Surface(
            color = palette.surfaceElevated,
            shape = RudyCorners.tile,
            modifier = Modifier
                .fillMaxWidth()
                .border(RudyDimensions.hairline, palette.outlineSubtle.copy(alpha = 0.6f), RudyCorners.tile)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MenuRowItem(
                    title = stringResource(R.string.rui_extensions),
                    subtitle = stringResource(R.string.rui_extensions_sub),
                    icon = { RudyIcons.Extension(size = 18.dp, tint = palette.accent) },
                    onClick = {
                        onDismiss()
                        actions.extensions()
                    }
                )
                MenuDivider()
                MenuRowItem(
                    title = stringResource(R.string.rui_tools),
                    subtitle = stringResource(R.string.rui_tools_sub),
                    icon = { RudyIcons.Tools(size = 18.dp, tint = palette.accent) },
                    onClick = {
                        onDismiss()
                        actions.menu()
                    }
                )
            }
        }

        // Section 3: Preferences & System
        Text(
            text = stringResource(R.string.rui_system),
            style = RudyTypography.labelMedium,
            color = palette.muted.copy(alpha = 0.85f),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = RudySpacing.xs, top = RudySpacing.xs)
        )

        Surface(
            color = palette.surfaceElevated,
            shape = RudyCorners.tile,
            modifier = Modifier
                .fillMaxWidth()
                .border(RudyDimensions.hairline, palette.outlineSubtle.copy(alpha = 0.6f), RudyCorners.tile)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MenuRowItem(
                    title = stringResource(R.string.rui_settings),
                    subtitle = stringResource(R.string.rui_settings_sub),
                    icon = { RudyIcons.Settings(size = 18.dp, tint = palette.accent) },
                    onClick = {
                        onDismiss()
                        actions.settings()
                    }
                )
                MenuDivider()
                MenuRowItem(
                    title = stringResource(R.string.rui_about),
                    subtitle = stringResource(R.string.rui_about_sub),
                    icon = { RudyIcons.Info(size = 18.dp, tint = palette.accent) },
                    onClick = {
                        onDismiss()
                        actions.about()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(RudySpacing.md))
    }
}

@Composable
private fun QuickIconAction(
    label: String,
    icon: @Composable () -> Unit,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val palette = RudyTheme.palette
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .rudyInteractiveFeedback(interaction, RudyCorners.control)
            .clip(RudyCorners.control)
            .clickable(interactionSource = interaction, indication = null,
                enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = RudySpacing.sm, vertical = RudySpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RudyCorners.control)
                .background(palette.background),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Text(
            label,
            style = RudyTypography.bodySmall,
            color = if (enabled) palette.foreground else palette.muted.copy(alpha = 0.4f)
        )
    }
}

@Composable
private fun MenuRowItem(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val palette = RudyTheme.palette
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .rudyInteractiveFeedback(interaction, RudyCorners.tile)
            .clip(RudyCorners.tile)
            .clickable(interactionSource = interaction, indication = null,
                role = Role.Button, onClick = onClick)
            .padding(horizontal = RudySpacing.md, vertical = RudySpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = RudySpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RudySpacing.md)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RudyCorners.control)
                    .background(palette.background),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            Column {
                Text(title, style = RudyTypography.titleSmall, color = palette.foreground, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = RudyTypography.bodySmall, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Text("›", style = RudyTypography.titleMedium, color = palette.muted.copy(alpha = 0.6f))
    }
}

@Composable
private fun MenuDivider() {
    val palette = RudyTheme.palette
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RudySpacing.md)
            .height(RudyDimensions.hairline)
            .background(palette.outlineSubtle.copy(alpha = 0.35f))
    )
}

@Composable
private fun TabletTabStrip(
    tabs: List<BrowserChrome.TabItem>,
    onSelect: (Int) -> Unit,
    onClose: (Int) -> Unit,
    onNewTab: () -> Unit
) {
    val palette = RudyTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(palette.background)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = RudySpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RudySpacing.xs)
    ) {
        tabs.forEachIndexed { index, tab ->
            TabletTabChip(tab, onClick = { onSelect(index) }, onClose = { onClose(index) })
        }
        ChromeIconButton(label = stringResource(R.string.rui_new_tab), onClick = onNewTab) {
            tint -> RudyIcons.Plus(size = 22.dp, tint = tint)
        }
    }
}

@Composable
private fun TabletTabChip(tab: BrowserChrome.TabItem, onClick: () -> Unit, onClose: () -> Unit) {
    val palette = RudyTheme.palette
    val title = tab.title.ifEmpty { stringResource(R.string.rui_new_tab) }
    val selectionLabel = stringResource(R.string.rui_select_tab, title)
    val closeLabel = stringResource(R.string.rui_close_tab, title)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val tint = if (focused) palette.onAccent else palette.foreground
    val border = if (tab.active) palette.accent else palette.outlineSubtle

    Row(
        modifier = Modifier
            .width(196.dp)
            .height(48.dp)
            .clip(RudyCorners.control)
            .background(if (tab.active) palette.omniboxFocused else palette.toolbar)
            .border(RudyDimensions.hairline, border, RudyCorners.control),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .rudyInteractiveFeedback(interaction, RudyCorners.control)
                .clip(RudyCorners.control)
                .background(if (focused) palette.accent else Color.Transparent)
                .clickable(interactionSource = interaction, indication = null,
                    role = Role.Tab, onClick = onClick)
                .semantics { contentDescription = selectionLabel; selected = tab.active }
                .padding(horizontal = RudySpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RudySpacing.xs)
        ) {
            if (tab.privateMode) RudyIcons.Lock(size = 16.dp, tint = tint)
            Text(title, style = RudyTypography.bodySmall, color = tint,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        ChromeIconButton(label = closeLabel, onClick = onClose) {
            color -> RudyIcons.Clear(size = 18.dp, tint = color)
        }
    }
}
