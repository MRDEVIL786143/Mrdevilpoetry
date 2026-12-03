package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.LinearProgressIndicator
import com.example.domain.model.FillLibraryProgress
import com.example.domain.model.GeminiErrorType
import com.example.domain.model.GeneratedSher
import com.example.domain.model.Poem
import com.example.domain.model.PoemCategories
import com.example.domain.model.PoemTypes
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ShimmerLoadingCard
import com.example.ui.theme.urduTextStyle
import com.example.ui.util.ShareAndClipboardHelper
import com.example.ui.viewmodel.GeminiUiState

@Composable
fun CreateHubScreen(
    userCreatedPoems: List<Poem>,
    hasApiKey: Boolean,
    geminiState: GeminiUiState,
    fillProgress: FillLibraryProgress,
    moods: List<String>,
    onSaveCustomPoem: (urdu: String, roman: String, category: String, type: String, author: String, openCardStudio: Boolean) -> Unit,
    onDeleteCustomPoem: (String) -> Unit,
    onOpenPoem: (String) -> Unit,
    onOpenCardForPoem: (Poem) -> Unit,
    onOpenCardForGenerated: (GeneratedSher) -> Unit,
    onSelectAiCategory: (String) -> Unit,
    onSelectAiMood: (String) -> Unit,
    onGenerateAi: () -> Unit,
    onSaveAiSher: (Int, GeneratedSher) -> Unit,
    onStartFillLibrary: (categories: List<String>, count: Int) -> Unit,
    onPauseFillLibrary: () -> Unit,
    onResumeFillLibrary: () -> Unit,
    onStopFillLibrary: () -> Unit,
    onOpenSettingsForKey: () -> Unit,
    initialTab: Int = 0
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Poetry Studio",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier.testTag("tab_write_own")
                ) {
                    Text("Write My Own")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier.testTag("tab_gemini_ai")
                ) {
                    Text("Gemini Studio")
                }
            }
        }

        if (selectedTab == 0) {
            CreateOwnPoetrySection(
                userCreatedPoems = userCreatedPoems,
                onSaveCustomPoem = onSaveCustomPoem,
                onDeleteCustomPoem = onDeleteCustomPoem,
                onOpenPoem = onOpenPoem,
                onOpenCardForPoem = onOpenCardForPoem
            )
        } else {
            GeminiPoetrySection(
                hasApiKey = hasApiKey,
                state = geminiState,
                fillProgress = fillProgress,
                moods = moods,
                onSelectCategory = onSelectAiCategory,
                onSelectMood = onSelectAiMood,
                onGenerate = onGenerateAi,
                onSaveSher = onSaveAiSher,
                onStartFillLibrary = onStartFillLibrary,
                onPauseFillLibrary = onPauseFillLibrary,
                onResumeFillLibrary = onResumeFillLibrary,
                onStopFillLibrary = onStopFillLibrary,
                onOpenCardForGenerated = onOpenCardForGenerated,
                onOpenSettingsForKey = onOpenSettingsForKey
            )
        }
    }
}

@Composable
private fun CreateOwnPoetrySection(
    userCreatedPoems: List<Poem>,
    onSaveCustomPoem: (urdu: String, roman: String, category: String, type: String, author: String, openCardStudio: Boolean) -> Unit,
    onDeleteCustomPoem: (String) -> Unit,
    onOpenPoem: (String) -> Unit,
    onOpenCardForPoem: (Poem) -> Unit
) {
    val context = LocalContext.current
    var urduText by remember { mutableStateOf("") }
    var romanText by remember { mutableStateOf("") }
    var authorName by remember { mutableStateOf("MR DEVIL") }
    var selectedCategory by remember { mutableStateOf("Zindagi") }
    var selectedType by remember { mutableStateOf("2-line sher") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "compose_form") {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Compose Original Shayari",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        OutlinedTextField(
                            value = urduText,
                            onValueChange = { urduText = it },
                            label = { Text("Urdu Shayari (اردو)") },
                            textStyle = urduTextStyle(fontSizeSp = 20f, lineSpacingMultiplier = 1.9f),
                            minLines = 3,
                            maxLines = 8,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_urdu_input")
                        )
                    }

                    OutlinedTextField(
                        value = romanText,
                        onValueChange = { romanText = it },
                        label = { Text("Roman Urdu (Optional)") },
                        minLines = 2,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_roman_input")
                    )

                    OutlinedTextField(
                        value = authorName,
                        onValueChange = { authorName = it },
                        label = { Text("Pen Name / Author") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PoemCategories.all, key = { "create_cat_$it" }) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    Text(
                        text = "Form",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PoemTypes.all, key = { "create_type_$it" }) { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = type },
                                label = { Text(type) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (urduText.isBlank() && romanText.isBlank()) {
                                    Toast.makeText(context, "Enter Urdu or Roman text first", Toast.LENGTH_SHORT).show()
                                    return@OutlinedButton
                                }
                                val finalUrdu = urduText.ifBlank { romanText }
                                onSaveCustomPoem(finalUrdu, romanText, selectedCategory, selectedType, authorName, false)
                                urduText = ""
                                romanText = ""
                                Toast.makeText(context, "Saved to your notebook", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_custom_poem_btn")
                        ) {
                            Text("Save Local")
                        }

                        Button(
                            onClick = {
                                if (urduText.isBlank() && romanText.isBlank()) {
                                    Toast.makeText(context, "Enter Urdu or Roman text first", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val finalUrdu = urduText.ifBlank { romanText }
                                onSaveCustomPoem(finalUrdu, romanText, selectedCategory, selectedType, authorName, true)
                                urduText = ""
                                romanText = ""
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_and_style_card_btn")
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Style Card")
                        }
                    }
                }
            }
        }

        item(key = "my_notebook_header") {
            Text(
                text = "My Notebook (${userCreatedPoems.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (userCreatedPoems.isEmpty()) {
            item(key = "my_notebook_empty") {
                EmptyStatePanel(
                    icon = Icons.Outlined.EditNote,
                    title = "Your notebook is empty",
                    subtitle = "Write your own verses above, save them offline, and design shareable image cards."
                )
            }
        } else {
            items(userCreatedPoems, key = { "custom_${it.id}" }) { poem ->
                Card(
                    onClick = { onOpenPoem(poem.id) },
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${poem.category} • ${poem.type}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row {
                                IconButton(onClick = { onOpenCardForPoem(poem) }, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = "Style as image card",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onDeleteCustomPoem(poem.id) }, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete custom poem",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = poem.urdu,
                                style = urduTextStyle(fontSizeSp = 20f, lineSpacingMultiplier = 1.9f),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (poem.roman.isNotBlank()) {
                            Text(
                                text = poem.roman,
                                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeminiPoetrySection(
    hasApiKey: Boolean,
    state: GeminiUiState,
    fillProgress: FillLibraryProgress,
    moods: List<String>,
    onSelectCategory: (String) -> Unit,
    onSelectMood: (String) -> Unit,
    onGenerate: () -> Unit,
    onSaveSher: (Int, GeneratedSher) -> Unit,
    onStartFillLibrary: (categories: List<String>, count: Int) -> Unit,
    onPauseFillLibrary: () -> Unit,
    onResumeFillLibrary: () -> Unit,
    onStopFillLibrary: () -> Unit,
    onOpenCardForGenerated: (GeneratedSher) -> Unit,
    onOpenSettingsForKey: () -> Unit
) {
    val context = LocalContext.current
    var fillCategories by remember { mutableStateOf(listOf(PoemCategories.all.first(), "Zindagi", "Mohabbat/Romantic").distinct()) }
    var fillTargetCount by remember { mutableIntStateOf(20) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!hasApiKey) {
            item(key = "gemini_missing_key_banner") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Gemini API Key Required",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Add your personal Gemini API key in Settings (stored locally with AES-256 EncryptedSharedPreferences) to compose 5 original Urdu shers or batch-fill your library with gemini-2.5-flash.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenSettingsForKey,
                            modifier = Modifier.testTag("gemini_open_settings_btn")
                        ) {
                            Text("Configure API Key in Settings")
                        }
                    }
                }
            }
        }

        // Fill Library Card (WorkManager Foreground Batch Generator)
        item(key = "fill_library_card") {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Fill Library",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Generate original shers in background batches of 10 with deduplication & 429 rate-limit backoff.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Categories (${fillCategories.size} selected)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { fillCategories = PoemCategories.all }) {
                                Text("Select All")
                            }
                            if (fillCategories.size > 1) {
                                TextButton(onClick = { fillCategories = listOf(PoemCategories.all.first()) }) {
                                    Text("Reset")
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PoemCategories.all.forEach { cat ->
                            val selected = cat in fillCategories
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    fillCategories = if (selected && fillCategories.size > 1) {
                                        fillCategories - cat
                                    } else if (!selected) {
                                        fillCategories + cat
                                    } else {
                                        fillCategories
                                    }
                                },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    Text(
                        text = "Batch Target Count",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 20, 50, 100).forEach { count ->
                            FilterChip(
                                selected = fillTargetCount == count,
                                onClick = { fillTargetCount = count },
                                label = { Text("$count") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                )
                            )
                        }
                    }

                    if (fillProgress.isRunning || fillProgress.statusMessage.isNotBlank()) {
                        if (fillProgress.targetCount > 0) {
                            LinearProgressIndicator(
                                progress = {
                                    (fillProgress.completedCount.toFloat() / fillProgress.targetCount.toFloat())
                                        .coerceIn(0f, 1f)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = fillProgress.errorMessage ?: fillProgress.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (fillProgress.errorMessage != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }

                    if (!fillProgress.isRunning) {
                        Button(
                            onClick = {
                                if (!hasApiKey) {
                                    Toast.makeText(context, "Configure your Gemini API key in Settings first", Toast.LENGTH_SHORT).show()
                                    onOpenSettingsForKey()
                                } else {
                                    onStartFillLibrary(fillCategories, fillTargetCount)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("fill_library_start_btn")
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Fill ($fillTargetCount Poems)")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (fillProgress.isPaused) onResumeFillLibrary() else onPauseFillLibrary()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("fill_library_pause_btn")
                            ) {
                                Icon(
                                    imageVector = if (fillProgress.isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (fillProgress.isPaused) "Resume" else "Pause")
                            }
                            Button(
                                onClick = onStopFillLibrary,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("fill_library_stop_btn")
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Stop")
                            }
                        }
                    }
                }
            }
        }

        item(key = "gemini_controls") {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Instant Single-Batch Compose",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Select Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PoemCategories.all, key = { "ai_cat_$it" }) { cat ->
                            FilterChip(
                                selected = state.selectedCategory == cat,
                                onClick = { onSelectCategory(cat) },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    Text(
                        text = "Select Mood",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(moods, key = { "ai_mood_$it" }) { mood ->
                            FilterChip(
                                selected = state.selectedMood == mood,
                                onClick = { onSelectMood(mood) },
                                label = { Text(mood) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                )
                            )
                        }
                    }

                    Button(
                        onClick = onGenerate,
                        enabled = !state.isGenerating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("gemini_generate_btn")
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (state.isGenerating) "Composing 5 Shers..." else "Generate 5 Original Shers")
                    }
                }
            }
        }

        if (state.isGenerating) {
            items(3, key = { "ai_shimmer_$it" }) {
                ShimmerLoadingCard()
            }
        } else if (state.errorMessage != null) {
            item(key = "gemini_error_card") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = when (state.errorType) {
                                    GeminiErrorType.MISSING_KEY -> "API Key Missing"
                                    GeminiErrorType.NO_INTERNET -> "No Internet Connection"
                                    GeminiErrorType.INVALID_KEY -> "Invalid API Key"
                                    GeminiErrorType.RATE_LIMIT -> "Rate Limit Reached"
                                    GeminiErrorType.PARSE_ERROR -> "Response Format Error"
                                    else -> "Generation Failed"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onGenerate,
                                modifier = Modifier.testTag("gemini_retry_btn")
                            ) {
                                Text("Retry")
                            }
                            if (state.errorType == GeminiErrorType.MISSING_KEY ||
                                state.errorType == GeminiErrorType.INVALID_KEY
                            ) {
                                OutlinedButton(onClick = onOpenSettingsForKey) {
                                    Text("Settings")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!state.isGenerating && state.generatedShers.isNotEmpty()) {
            itemsIndexed(state.generatedShers, key = { idx, _ -> "ai_res_$idx" }) { index, sher ->
                val isSaved = state.savedIndices.contains(index)
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "COUPLET ${index + 1} • ${sher.category.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = MaterialTheme.colorScheme.primary
                        )

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = sher.urdu,
                                style = urduTextStyle(fontSizeSp = 21f, lineSpacingMultiplier = 1.95f),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Text(
                            text = sher.roman,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontStyle = FontStyle.Italic,
                                fontSize = 15.sp,
                                lineHeight = 22.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!isSaved) {
                                        onSaveSher(index, sher)
                                        Toast.makeText(context, "Saved to Favorites & Notebook", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = !isSaved
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Outlined.Check else Icons.Outlined.BookmarkAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isSaved) "Saved" else "Save")
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(
                                    onClick = {
                                        val tempPoem = Poem(
                                            id = "gen_$index",
                                            category = sher.category,
                                            type = sher.type,
                                            urdu = sher.urdu,
                                            roman = sher.roman,
                                            author = "MR DEVIL",
                                            dateAdded = "",
                                            isFavorite = false
                                        )
                                        ShareAndClipboardHelper.copyPoemWithAttribution(context, tempPoem)
                                        Toast.makeText(context, "Copied with attribution", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "Copy generated sher",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(onClick = { onOpenCardForGenerated(sher) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share Image")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
