package com.aagstudios.glassvibe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.aagstudios.glassvibe.ui.theme.icons.AutoAwesome
import com.aagstudios.glassvibe.ui.theme.icons.Apps
import androidx.compose.material.icons.filled.Clear
import com.aagstudios.glassvibe.ui.theme.icons.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import com.aagstudios.glassvibe.ui.theme.icons.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.physics.LiquidViewModel
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.components.AppleGlassCard
import com.aagstudios.glassvibe.ui.components.GlassActionChip
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.ui.components.appleGlassSurface
import com.aagstudios.glassvibe.ui.components.renderers.WidgetRenderActions
import com.aagstudios.glassvibe.ui.components.tabular
import com.aagstudios.glassvibe.utils.HapticHelper
import com.aagstudios.glassvibe.utils.RealSystemDataState

enum class WidgetLibraryFilter(val title: String) {
    ALL("All"),
    POPULAR("Popular"),
    LIQUID("Liquid Physics"),
    NEW("New Releases"),
    FAVORITES("Saved"),
    RECENT("Recent")
}

enum class WidgetCollection(val title: String) {
    ALL("All Packs"),
    ESSENTIALS("Essentials"),
    PRODUCTIVITY("Productivity"),
    LIFESTYLE("Lifestyle"),
    AESTHETIC("Aesthetic"),
    AQUA("Aqua Fluid"),
    GAMES("Game Widgets")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetsLibraryScreen(
    liquidViewModel: LiquidViewModel,
    liveSystemData: RealSystemDataState,
    widgetCustomizations: Map<String, WidgetCustomization>,
    favoriteIds: Set<String>,
    recentIds: List<String>,
    installedCount: Int,
    selectedCategory: WidgetCategory?,
    onSelectCategory: (WidgetCategory?) -> Unit,
    renderActions: WidgetRenderActions,
    onOpenWidgetEditor: (WidgetItem) -> Unit,
    onToggleFavorite: (WidgetItem) -> Unit,
    onPinWidget: (WidgetItem, WidgetCustomization) -> Unit,
    onOpenInstalledWidgets: () -> Unit,
    onOpenGlassIcons: () -> Unit = {}
) {
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()

    var selectedFilter by remember { mutableStateOf(WidgetLibraryFilter.ALL) }
    var selectedCollection by remember { mutableStateOf(WidgetCollection.ALL) }
    var selectedSize by remember { mutableStateOf<WidgetSizeType?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showOneUiGuide by remember { mutableStateOf(false) }

    val displayedWidgets = remember(
        selectedFilter,
        selectedCollection,
        selectedCategory,
        selectedSize,
        searchQuery,
        favoriteIds,
        recentIds
    ) {
        val base = when (selectedFilter) {
            WidgetLibraryFilter.ALL -> WidgetCatalogRepository.allWidgets
            WidgetLibraryFilter.POPULAR -> WidgetCatalogRepository.getPopularWidgets()
            WidgetLibraryFilter.LIQUID -> WidgetCatalogRepository.getLiquidWidgets()
            WidgetLibraryFilter.NEW -> WidgetCatalogRepository.getNewReleases()
            WidgetLibraryFilter.FAVORITES -> WidgetCatalogRepository.allWidgets.filter { it.id in favoriteIds }
            WidgetLibraryFilter.RECENT -> recentIds.mapNotNull { WidgetCatalogRepository.findById(it) }
                .ifEmpty { WidgetCatalogRepository.getPopularWidgets().take(6) }
        }
        val collectionFiltered = when (selectedCollection) {
            WidgetCollection.ALL -> base
            WidgetCollection.ESSENTIALS -> base.filter { it.category in setOf(WidgetCategory.CLOCKS, WidgetCategory.BATTERY, WidgetCategory.WEATHER, WidgetCategory.SYSTEM) }
            WidgetCollection.PRODUCTIVITY -> base.filter { it.category == WidgetCategory.CALENDAR }
            WidgetCollection.LIFESTYLE -> base.filter { it.category in setOf(WidgetCategory.LIFESTYLE, WidgetCategory.MUSIC) }
            WidgetCollection.AESTHETIC -> base.filter { it.category == WidgetCategory.DECORATIVE }
            WidgetCollection.AQUA -> base.filter { it.isLiquid || it.category == WidgetCategory.LIQUID }
            WidgetCollection.GAMES -> base.filter { it.category == WidgetCategory.GAMES }
        }
        val catFiltered = if (selectedCategory != null && selectedFilter == WidgetLibraryFilter.ALL) {
            collectionFiltered.filter { it.category == selectedCategory }
        } else {
            collectionFiltered
        }
        val sizeFiltered = if (selectedSize != null) {
            catFiltered.filter { (widgetCustomizations[it.id]?.sizeOverride ?: it.sizeType) == selectedSize }
        } else {
            catFiltered
        }
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            sizeFiltered.filter {
                it.title.lowercase().contains(q) ||
                    it.description.lowercase().contains(q) ||
                    it.category.title.lowercase().contains(q) ||
                    it.tags.any { t -> t.lowercase().contains(q) }
            }
        } else {
            sizeFiltered
        }
    }

    val liveState by GlassVibeLiveManager.liveState.collectAsStateWithLifecycle()
    val topClearance = if (liveState.isPillEnabled) 52.dp else 10.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("discover_screen")
    ) {
        val columnsCount = if (maxWidth >= 720.dp) 4 else if (maxWidth >= 520.dp) 3 else 2

        LazyVerticalGrid(
            columns = GridCells.Fixed(columnsCount),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topClearance, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Unified Discover Header & Optical Filter Console
            item(span = { GridItemSpan(columnsCount) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.primaryAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    "WIDGET GALLERY",
                                    color = palette.primaryAccent,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                )
                            }
                            Text(
                                "Discover Widgets",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                letterSpacing = (-0.5).sp
                            )
                            Text(
                                "${WidgetCatalogRepository.allWidgets.size} Glass & Liquid Widgets • 10 Categories",
                                color = palette.textSecondary,
                                style = LocalTextStyle.current.tabular(),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .appleGlassSurface(
                                        cornerRadius = GlassTokens.RadiusPill,
                                        isDark = palette.isDark,
                                        elevation = 3.dp
                                    )
                                    .clickable {
                                        HapticHelper.click(context)
                                        showOneUiGuide = true
                                    }
                                    .padding(horizontal = 13.dp, vertical = 9.dp)
                                    .testTag("one_ui_guide_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = "One UI Setup Guide", tint = palette.primaryAccent, modifier = Modifier.size(15.dp))
                                Text("Setup", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }

                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .appleGlassSurface(
                                        cornerRadius = GlassTokens.RadiusPill,
                                        isDark = palette.isDark,
                                        accentTint = palette.primaryAccent,
                                        elevation = 4.dp
                                    )
                                    .clickable {
                                        onOpenInstalledWidgets()
                                        HapticHelper.click(context)
                                    }
                                    .padding(horizontal = 13.dp, vertical = 9.dp)
                                    .testTag("installed_widgets_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Default.Widgets, contentDescription = "Installed Widgets", tint = palette.primaryAccent, modifier = Modifier.size(16.dp))
                                Text(
                                    "$installedCount",
                                    color = palette.textPrimary,
                                    style = LocalTextStyle.current.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }

                    // Unified Optical Control Console
                    AppleGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = GlassTokens.RadiusCard,
                        accentTint = palette.primaryAccent,
                        elevation = 5.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("widget_search_field"),
                                placeholder = {
                                    Text(
                                        "Search ${WidgetCatalogRepository.allWidgets.size} widgets (clock, tic-tac-toe, weather, aqua...)",
                                        color = palette.textSecondary,
                                        fontSize = 12.5.sp
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = palette.primaryAccent) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear Search", tint = palette.textSecondary)
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(GlassTokens.RadiusTile),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.primaryAccent.copy(alpha = 0.72f),
                                    unfocusedBorderColor = palette.cardBorder,
                                    focusedContainerColor = if (palette.isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.65f),
                                    unfocusedContainerColor = if (palette.isDark) Color.White.copy(alpha = 0.03f) else Color.White.copy(alpha = 0.45f),
                                    focusedTextColor = palette.textPrimary,
                                    unfocusedTextColor = palette.textPrimary
                                )
                            )

                            // Curated Collections Strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WidgetCollection.entries.forEach { col ->
                                    val isSel = selectedCollection == col
                                    GlassActionChip(
                                        label = col.title,
                                        accent = palette.primaryAccent,
                                        selected = isSel,
                                        onClick = {
                                            selectedCollection = col
                                            onSelectCategory(null)
                                            HapticHelper.tick(context)
                                        }
                                    )
                                }
                            }

                            // Primary Filter Tabs
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WidgetLibraryFilter.entries.forEach { tab ->
                                    val isSelected = selectedFilter == tab
                                    val label = if (tab == WidgetLibraryFilter.ALL) "All (${WidgetCatalogRepository.allWidgets.size})" else tab.title
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 38.dp)
                                            .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                            .background(
                                                if (isSelected) {
                                                    Brush.horizontalGradient(
                                                        listOf(palette.primaryAccent, palette.secondaryAccent)
                                                    )
                                                } else {
                                                    Brush.horizontalGradient(
                                                        listOf(palette.chipSurface, palette.chipSurface)
                                                    )
                                                }
                                            )
                                            .border(
                                                GlassTokens.Hairline,
                                                if (isSelected) Color.White.copy(alpha = 0.45f) else palette.cardBorder,
                                                RoundedCornerShape(GlassTokens.RadiusPill)
                                            )
                                            .clickable {
                                                selectedFilter = tab
                                                onSelectCategory(null)
                                                HapticHelper.click(context)
                                            }
                                            .padding(horizontal = 15.dp, vertical = 8.dp)
                                            .testTag("tab_${tab.name.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            label,
                                            color = if (isSelected) (if (palette.isDark) Color(0xFF070707) else Color.White) else palette.textSecondary,
                                            style = LocalTextStyle.current.tabular(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }

                            // Category Filter Chips
                            if (selectedFilter == WidgetLibraryFilter.ALL) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isAll = selectedCategory == null
                                    GlassActionChip(
                                        label = "All Categories",
                                        accent = palette.primaryAccent,
                                        selected = isAll,
                                        onClick = { onSelectCategory(null); HapticHelper.tick(context) }
                                    )

                                    WidgetCategory.entries.forEach { cat ->
                                        val isSel = selectedCategory == cat
                                        val count = WidgetCatalogRepository.getWidgetsByCategory(cat).size
                                        GlassActionChip(
                                            label = "${cat.shortTitle} ($count)",
                                            accent = palette.primaryAccent,
                                            selected = isSel,
                                            onClick = { onSelectCategory(cat); HapticHelper.tick(context) },
                                            modifier = Modifier.testTag("category_chip_${cat.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            // Grid Cell Size Selector
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "GRID",
                                    color = palette.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                        .background(if (selectedSize == null) palette.secondaryAccent.copy(alpha = 0.20f) else palette.chipSurface)
                                        .border(GlassTokens.Hairline, if (selectedSize == null) palette.secondaryAccent else palette.cardBorder, RoundedCornerShape(GlassTokens.RadiusPill))
                                        .clickable { selectedSize = null; HapticHelper.tick(context) }
                                        .padding(horizontal = 11.dp, vertical = 5.dp)
                                ) {
                                    Text("Any", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                                WidgetSizeType.entries.forEach { sz ->
                                    val sel = selectedSize == sz
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                            .background(if (sel) palette.secondaryAccent.copy(alpha = 0.22f) else palette.chipSurface)
                                            .border(GlassTokens.Hairline, if (sel) palette.secondaryAccent else palette.cardBorder, RoundedCornerShape(GlassTokens.RadiusPill))
                                            .clickable { selectedSize = sz; HapticHelper.tick(context) }
                                            .padding(horizontal = 11.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            sz.label,
                                            color = if (sel) palette.textPrimary else palette.textSecondary,
                                            style = LocalTextStyle.current.tabular(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Count Row + Active Filter Reset
            val hasActiveFilters = selectedFilter != WidgetLibraryFilter.ALL ||
                selectedCollection != WidgetCollection.ALL ||
                selectedCategory != null ||
                selectedSize != null ||
                searchQuery.isNotBlank()
            item(span = { GridItemSpan(columnsCount) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedCategory != null && selectedFilter == WidgetLibraryFilter.ALL) {
                            "${selectedCategory.title} (${displayedWidgets.size})"
                        } else {
                            "${displayedWidgets.size} Widgets"
                        },
                        color = palette.textPrimary,
                        style = LocalTextStyle.current.tabular(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .appleGlassSurface(
                                    cornerRadius = GlassTokens.RadiusPill,
                                    isDark = palette.isDark,
                                    accentTint = palette.primaryAccent,
                                    elevation = 3.dp
                                )
                                .clickable {
                                    HapticHelper.click(context)
                                    onOpenGlassIcons()
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("glass_icons_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.Apps, contentDescription = "Glass Icons", tint = palette.primaryAccent, modifier = Modifier.size(15.dp))
                            Text("Icons", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                        if (hasActiveFilters) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                    .background(palette.primaryAccent.copy(alpha = 0.14f))
                                    .border(GlassTokens.Hairline, palette.primaryAccent.copy(alpha = 0.40f), RoundedCornerShape(GlassTokens.RadiusPill))
                                    .clickable {
                                        selectedFilter = WidgetLibraryFilter.ALL
                                        selectedCollection = WidgetCollection.ALL
                                        selectedSize = null
                                        searchQuery = ""
                                        onSelectCategory(null)
                                        HapticHelper.tick(context)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Clear Filters", color = palette.primaryAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 7. Grid
            if (displayedWidgets.isEmpty()) {
                item(span = { GridItemSpan(columnsCount) }) {
                    AppleGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = GlassTokens.RadiusCard,
                        accentTint = palette.primaryAccent,
                        elevation = 4.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(palette.primaryAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Explore, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(28.dp))
                            }
                            Text("No widgets match your filter", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                            Text("Try another keyword or reset your active filters", color = palette.textSecondary, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            GlassActionChip(
                                label = "Show All Widgets",
                                accent = palette.primaryAccent,
                                selected = true,
                                onClick = {
                                    selectedFilter = WidgetLibraryFilter.ALL
                                    selectedCollection = WidgetCollection.ALL
                                    selectedSize = null
                                    searchQuery = ""
                                    onSelectCategory(null)
                                    HapticHelper.click(context)
                                }
                            )
                        }
                    }
                }
            } else {
                items(
                    items = displayedWidgets,
                    key = { it.id },
                    span = { item ->
                        val effectiveSize = widgetCustomizations[item.id]?.sizeOverride ?: item.sizeType
                        val wide = effectiveSize == WidgetSizeType.MEDIUM_4x2 ||
                            effectiveSize == WidgetSizeType.LARGE_4x4 ||
                            effectiveSize == WidgetSizeType.WIDE_4x1
                        GridItemSpan(if (wide) minOf(2, columnsCount) else 1)
                    }
                ) { widget ->
                    val custom = widgetCustomizations[widget.id] ?: widget.defaultCustomization
                    WidgetGridCard(
                        widget = widget,
                        customization = custom,
                        stateHolder = liquidViewModel.stateHolder,
                        liveSystemData = liveSystemData,
                        actions = renderActions,
                        isFavorite = widget.id in favoriteIds,
                        onOpenEditor = { onOpenWidgetEditor(widget) },
                        onToggleFavorite = { onToggleFavorite(widget) },
                        onPinDirect = { onPinWidget(widget, custom) }
                    )
                }
            }
        }
    }

    if (showOneUiGuide) {
        ModalBottomSheet(
            onDismissRequest = { showOneUiGuide = false },
            containerColor = if (palette.isDark) GlassTokens.ObsidianElevated else Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("One UI & Android Launcher Setup", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                listOf(
                    "Pin Directly" to "Tap + on any card or Add to Home Screen inside the editor to open the system launcher pin prompt.",
                    "Resize Effortlessly" to "Long-press any placed widget on One UI / Pixel Launcher and drag its handles across 2×1, 2×2, 4×2, or 4×4 cells.",
                    "Zero-Drain Play" to "Interactive game widgets (Tic-Tac-Toe, Memory, Sudoku, Water Sort, Reaction, Number Merge) respond on tap with zero idle drain."
                ).forEachIndexed { idx, (stepTitle, stepBody) ->
                    AppleGlassCard(
                        cornerRadius = GlassTokens.RadiusTile,
                        accentTint = palette.primaryAccent,
                        elevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(13.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(palette.primaryAccent.copy(alpha = 0.18f))
                                    .border(GlassTokens.Hairline, palette.primaryAccent.copy(alpha = 0.40f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${idx + 1}", color = palette.primaryAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                Text(stepTitle, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(stepBody, color = palette.textSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                            }
                        }
                    }
                }
                Button(
                    onClick = { showOneUiGuide = false },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                    shape = RoundedCornerShape(GlassTokens.RadiusPill)
                ) {
                    Text("Got It", color = if (palette.isDark) Color(0xFF070707) else Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
