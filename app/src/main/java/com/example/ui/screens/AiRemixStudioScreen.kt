package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.WidgetCustomization
import com.example.model.WidgetItem
import com.example.repository.AiRemixResult
import com.example.repository.PlaceholderAiRemixRepository
import com.example.repository.RemixTarget
import com.example.repository.WidgetCatalogRepository
import com.example.ui.components.AppleGlassCard
import com.example.ui.components.GlassActionChip
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.components.GlassTokens
import com.example.ui.components.tabular
import com.example.utils.HapticHelper

@Composable
fun AiRemixStudioScreen(
    onBack: () -> Unit,
    onOpenWidgetWithCustomization: (WidgetItem, WidgetCustomization) -> Unit,
    remixViewModel: AiRemixViewModel = viewModel()
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    val uiState by remixViewModel.uiState.collectAsStateWithLifecycle()

    var promptText by remember { mutableStateOf(PlaceholderAiRemixRepository.quickPromptSuggestions.first()) }
    var targetIndex by remember { mutableIntStateOf(0) }
    val targets = RemixTarget.entries
    val selectedTarget = targets.getOrElse(targetIndex) { RemixTarget.FULL_VIBE }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("ai_remix_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.textPrimary
                    )
                }
                Column {
                    Text(
                        "AI Vibe Remix Studio",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                    Text(
                        "Remix themes, glass presets & widget copy",
                        color = palette.primaryAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 880.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Honest Firebase requirement banner
            AppleGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_remix_firebase_notice"),
                cornerRadius = GlassTokens.RadiusTile,
                accentTint = Color(0xFFF59E0B),
                elevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = "Firebase notice",
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Sample Remix Mode (Firebase Required)",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                        Text(
                            "Live Gemini AI remixing requires Firebase AI Logic. Sample remixes are shown so you can still preview and apply glass styles locally.",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            // Prompt & Mode Card
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = GlassTokens.RadiusHero,
                accentTint = palette.primaryAccent,
                elevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "DESCRIBE YOUR VIBE",
                        color = palette.primaryAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.sp
                    )

                    GlassSegmentedControl(
                        options = targets.map { it.label },
                        selectedIndex = targetIndex,
                        onSelect = {
                            targetIndex = it
                            HapticHelper.tick(context)
                        },
                        accent = palette.primaryAccent,
                        testTagPrefix = "ai_remix_target"
                    )

                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        label = { Text("Mood, palette, or focus style", fontSize = 12.sp) },
                        placeholder = { Text("e.g. Bioluminescent Tokyo Rain", fontSize = 12.sp) },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(GlassTokens.RadiusControl),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_remix_prompt_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primaryAccent,
                            unfocusedBorderColor = palette.cardBorder,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            focusedLabelColor = palette.primaryAccent,
                            unfocusedLabelColor = palette.textSecondary,
                            cursorColor = palette.primaryAccent
                        )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlaceholderAiRemixRepository.quickPromptSuggestions.forEach { suggestion ->
                            GlassActionChip(
                                label = suggestion,
                                accent = palette.secondaryAccent,
                                selected = promptText.equals(suggestion, ignoreCase = true),
                                onClick = {
                                    promptText = suggestion
                                    HapticHelper.tick(context)
                                }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            HapticHelper.click(context)
                            remixViewModel.generateRemix(promptText, selectedTarget)
                        },
                        enabled = uiState !is AiRemixUiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ai_remix_generate_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                        shape = RoundedCornerShape(GlassTokens.RadiusPill)
                    ) {
                        val ink = if (palette.isDark) Color(0xFF030712) else Color.White
                        if (uiState is AiRemixUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = ink
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Crafting Sample Remix...", color = ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ink, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Sample Remix", color = ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            // State Output
            when (val state = uiState) {
                AiRemixUiState.Idle -> {
                    AppleGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = GlassTokens.RadiusCard,
                        elevation = 4.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "Ready to Remix",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                "Pick a vibe preset above or write your own description, then tap Generate Sample Remix to preview a matching glass theme, widget recipe, and focus note.",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                AiRemixUiState.Loading -> {
                    AppleGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = GlassTokens.RadiusCard,
                        elevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.2.dp,
                                color = palette.primaryAccent
                            )
                            Text(
                                "Assembling sample glass palette & widget layout...",
                                color = palette.textSecondary,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }

                is AiRemixUiState.Error -> {
                    AppleGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = GlassTokens.RadiusCard,
                        accentTint = Color(0xFFF87171),
                        elevation = 4.dp
                    ) {
                        Text(
                            state.message,
                            color = Color(0xFFF87171),
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                is AiRemixUiState.Success -> {
                    RemixResultSection(
                        state = state,
                        palette = palette,
                        onApplyTheme = {
                            remixViewModel.applyTheme(context)
                            HapticHelper.splash(context)
                        },
                        onSavePreset = {
                            remixViewModel.saveWidgetPreset(context)
                            HapticHelper.click(context)
                        },
                        onApplyNotes = {
                            remixViewModel.applyNoteAndTasks(context)
                            HapticHelper.click(context)
                        },
                        onOpenWidget = { item, custom ->
                            HapticHelper.click(context)
                            onOpenWidgetWithCustomization(item, custom)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RemixResultSection(
    state: AiRemixUiState.Success,
    palette: GlassUiPalette,
    onApplyTheme: () -> Unit,
    onSavePreset: () -> Unit,
    onApplyNotes: () -> Unit,
    onOpenWidget: (WidgetItem, WidgetCustomization) -> Unit
) {
    val result = state.result
    val spec = result.themeSpec
    val previewInk = if (spec.isDarkTheme) Color.White else Color(0xFF0F172A)
    val previewCardFill = if (spec.isDarkTheme) {
        Color.White.copy(alpha = (spec.glassAlpha * 0.30f).coerceIn(0.08f, 0.24f))
    } else {
        Color.White.copy(alpha = (0.50f + spec.glassAlpha * 0.40f).coerceIn(0.60f, 0.92f))
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Explicit inline notice near AI output
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(GlassTokens.RadiusControl))
                .background(Color(0xFFF59E0B).copy(alpha = 0.14f))
                .border(GlassTokens.Hairline, Color(0xFFF59E0B).copy(alpha = 0.38f), RoundedCornerShape(GlassTokens.RadiusControl))
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text(
                text = result.firebaseNotice,
                color = palette.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Spatial Live Preview Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(GlassTokens.RadiusHero))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(spec.backgroundTopArgb),
                            Color(spec.backgroundMidArgb),
                            Color(spec.backgroundBottomArgb)
                        )
                    )
                )
                .border(
                    GlassTokens.ThinStroke,
                    Color(spec.primaryAccentArgb).copy(alpha = 0.55f),
                    RoundedCornerShape(GlassTokens.RadiusHero)
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        result.title.uppercase(),
                        color = Color(spec.primaryAccentArgb),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "${spec.glassStyle.label} • ${if (spec.isDarkTheme) "Dark" else "Light"}",
                        color = previewInk.copy(alpha = 0.78f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(spec.cornerRadiusDp.dp))
                        .background(previewCardFill)
                        .border(
                            GlassTokens.ThinStroke,
                            Color(spec.primaryAccentArgb).copy(alpha = 0.45f),
                            RoundedCornerShape(spec.cornerRadiusDp.dp)
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        spec.name,
                        color = previewInk,
                        fontFamily = spec.displayFont.toComposeFontFamily(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp
                    )
                    Text(
                        result.summary,
                        color = previewInk.copy(alpha = 0.82f),
                        fontFamily = spec.bodyFont.toComposeFontFamily(),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    Text(
                        "Opacity ${(spec.glassAlpha * 100).toInt()}% • ${spec.displayFont.label} • ${spec.cornerRadiusDp}dp",
                        color = previewInk.copy(alpha = 0.68f),
                        style = LocalTextStyle.current.tabular(),
                        fontSize = 11.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            spec.backgroundTopArgb,
                            spec.backgroundMidArgb,
                            spec.primaryAccentArgb,
                            spec.secondaryAccentArgb
                        ).forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // Apply Actions
        val btnInk = if (palette.isDark) Color(0xFF030712) else Color.White
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onApplyTheme,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("ai_remix_apply_theme_button"),
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                shape = RoundedCornerShape(GlassTokens.RadiusPill)
            ) {
                Icon(
                    if (state.appliedTheme) Icons.Default.Check else Icons.Default.Palette,
                    contentDescription = null,
                    tint = btnInk,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (state.appliedTheme) "Theme Applied" else "Apply Theme",
                    color = btnInk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = onSavePreset,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("ai_remix_save_preset_button"),
                shape = RoundedCornerShape(GlassTokens.RadiusPill)
            ) {
                Icon(
                    if (state.savedPreset) Icons.Default.Check else Icons.Default.BookmarkAdd,
                    contentDescription = null,
                    tint = palette.primaryAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (state.savedPreset) "Preset Saved" else "Save Preset",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }

        // Sample Mantra & Tasks Card
        AppleGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = GlassTokens.RadiusCard,
            accentTint = palette.secondaryAccent,
            elevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "SAMPLE WIDGET COPY & TASKS",
                    color = palette.secondaryAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.9.sp
                )
                Text(
                    result.mantraNote,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                result.suggestedTasks.forEach { task ->
                    Text(
                        "• $task",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
                Button(
                    onClick = onApplyNotes,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_remix_apply_notes_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.secondaryAccent.copy(alpha = 0.22f)),
                    shape = RoundedCornerShape(GlassTokens.RadiusPill)
                ) {
                    Icon(
                        if (state.appliedNoteAndTasks) Icons.Default.Check else Icons.Default.EditNote,
                        contentDescription = null,
                        tint = palette.secondaryAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (state.appliedNoteAndTasks) "Applied to Notes & To-Do Widgets" else "Apply to Notes & To-Do Widgets",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (!state.statusBanner.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(GlassTokens.RadiusControl))
                    .background(Color(0xFF10B981).copy(alpha = 0.16f))
                    .border(GlassTokens.Hairline, Color(0xFF10B981).copy(alpha = 0.45f), RoundedCornerShape(GlassTokens.RadiusControl))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(state.statusBanner, color = palette.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Recommended Widgets to Open with Remixed Style
        val recommendedWidgets = remember(result.recommendedWidgetIds) {
            result.recommendedWidgetIds.mapNotNull { WidgetCatalogRepository.findById(it) }
        }
        if (recommendedWidgets.isNotEmpty()) {
            Text(
                "OPEN WIDGET WITH THIS REMIX",
                color = palette.textSecondary,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                letterSpacing = 0.9.sp
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                recommendedWidgets.forEach { widget ->
                    AppleGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = GlassTokens.RadiusTile,
                        elevation = 3.dp,
                        onClick = { onOpenWidget(widget, result.widgetCustomization) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(widget.title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Text("${widget.category.shortTitle} • ${widget.sizeType.label}", color = palette.textSecondary, fontSize = 11.sp)
                            }
                            Icon(Icons.Default.Tune, contentDescription = "Customize ${widget.title}", tint = palette.primaryAccent)
                        }
                    }
                }
            }
        }
    }
}
