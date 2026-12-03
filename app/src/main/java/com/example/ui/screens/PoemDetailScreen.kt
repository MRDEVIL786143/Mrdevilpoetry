package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Poem
import com.example.domain.model.ReadingTheme
import com.example.ui.theme.urduTextStyle
import com.example.ui.util.ShareAndClipboardHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PoemDetailScreen(
    initialPoemId: String,
    poems: List<Poem>,
    collections: List<String>,
    readingTheme: ReadingTheme,
    fontSizeSp: Float,
    lineSpacingMultiplier: Float,
    showRomanUrdu: Boolean,
    onMarkRead: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAssignToCollection: (String, String) -> Unit,
    onCreateCollection: (String) -> Unit,
    onChangeReadingTheme: (ReadingTheme) -> Unit,
    onChangeFontSize: (Float) -> Unit,
    onChangeLineSpacing: (Float) -> Unit,
    onToggleRomanUrdu: (Boolean) -> Unit,
    onOpenCardStudio: (Poem) -> Unit,
    onDeleteOrReport: (Poem) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val initialIndex = remember(initialPoemId, poems) {
        poems.indexOfFirst { it.id == initialPoemId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { poems.size.coerceAtLeast(1) }
    )

    var showReaderControls by remember { mutableStateOf(false) }
    var showCollectionSheet by remember { mutableStateOf(false) }
    var showDeleteReportDialog by remember { mutableStateOf(false) }
    var newCollectionName by remember { mutableStateOf("") }

    val currentPoem = poems.getOrNull(pagerState.currentPage)

    LaunchedEffect(currentPoem?.id) {
        currentPoem?.let { onMarkRead(it.id) }
    }

    val bgColor = Color(readingTheme.bgHex)
    val cardColor = Color(readingTheme.cardHex)
    val urduColor = Color(readingTheme.urduTextHex)
    val romanColor = Color(readingTheme.romanTextHex)
    val accentColor = Color(readingTheme.accentHex)
    val borderColor = Color(readingTheme.borderHex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = urduColor
                        )
                    }
                    if (currentPoem != null) {
                        Column {
                            Text(
                                text = currentPoem.category,
                                style = MaterialTheme.typography.titleSmall,
                                color = accentColor
                            )
                            Text(
                                text = "${pagerState.currentPage + 1} of ${poems.size} • ${currentPoem.type}",
                                style = MaterialTheme.typography.labelSmall,
                                color = romanColor
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onToggleRomanUrdu(!showRomanUrdu) },
                        modifier = Modifier.testTag("detail_roman_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Translate,
                            contentDescription = "Toggle Roman Urdu",
                            tint = if (showRomanUrdu) accentColor else romanColor
                        )
                    }
                    IconButton(
                        onClick = { showReaderControls = !showReaderControls },
                        modifier = Modifier.testTag("detail_typography_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FormatSize,
                            contentDescription = "Reading theme and font controls",
                            tint = if (showReaderControls) accentColor else urduColor
                        )
                    }
                    if (currentPoem != null) {
                        IconButton(
                            onClick = { showDeleteReportDialog = true },
                            modifier = Modifier.testTag("detail_report_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Flag,
                                contentDescription = "Delete or report poem",
                                tint = romanColor
                            )
                        }
                        IconButton(
                            onClick = { showCollectionSheet = true },
                            modifier = Modifier.testTag("detail_collection_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkAdd,
                                contentDescription = "Save to collection",
                                tint = romanColor
                            )
                        }
                        IconButton(
                            onClick = { onToggleFavorite(currentPoem.id) },
                            modifier = Modifier.testTag("detail_favorite_btn")
                        ) {
                            Icon(
                                imageVector = if (currentPoem.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Toggle favorite",
                                tint = if (currentPoem.isFavorite) Color(0xFFD62849) else urduColor
                            )
                        }
                    }
                }
            }

            // Collapsible Typography + 6 Reading Themes Panel
            AnimatedVisibility(visible = showReaderControls) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = cardColor,
                    border = BorderStroke(0.75.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Reading Themes",
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ReadingTheme.entries.forEach { theme ->
                                val selected = theme == readingTheme
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onChangeReadingTheme(theme) }
                                        .padding(4.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.size(32.dp),
                                        shape = CircleShape,
                                        color = Color(theme.bgHex),
                                        border = BorderStroke(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) accentColor else borderColor
                                        )
                                    ) {}
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = theme.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) accentColor else romanColor
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Font Size (${fontSizeSp.toInt()}sp)",
                                style = MaterialTheme.typography.labelMedium,
                                color = urduColor
                            )
                            Text(
                                text = "Show Roman Urdu",
                                style = MaterialTheme.typography.labelMedium,
                                color = urduColor
                            )
                            Switch(
                                checked = showRomanUrdu,
                                onCheckedChange = onToggleRomanUrdu
                            )
                        }

                        Slider(
                            value = fontSizeSp,
                            onValueChange = onChangeFontSize,
                            valueRange = 16f..38f,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor
                            )
                        )

                        Text(
                            text = "Nastaliq Line Spacing (${String.format("%.2fx", lineSpacingMultiplier)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = urduColor
                        )
                        Slider(
                            value = lineSpacingMultiplier,
                            onValueChange = onChangeLineSpacing,
                            valueRange = 1.45f..2.75f,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor
                            )
                        )
                    }
                }
            }

            // Swipeable Poem Pager
            if (poems.isNotEmpty()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    val poem = poems[page]
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = cardColor,
                            border = BorderStroke(0.9.dp, borderColor)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 22.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${poem.category.uppercase()}  •  ${poem.type.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                    color = accentColor
                                )

                                Spacer(modifier = Modifier.height(22.dp))

                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = poem.urdu,
                                        style = urduTextStyle(
                                            fontSizeSp = fontSizeSp,
                                            lineSpacingMultiplier = lineSpacingMultiplier
                                        ),
                                        color = urduColor,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                if (showRomanUrdu && poem.roman.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(22.dp))
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = borderColor,
                                        modifier = Modifier.width(110.dp)
                                    )
                                    Spacer(modifier = Modifier.height(18.dp))
                                    Text(
                                        text = poem.roman,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontStyle = FontStyle.Italic,
                                            fontSize = (fontSizeSp * 0.68f).coerceIn(13f, 22f).sp,
                                            lineHeight = (fontSizeSp * 0.98f).coerceIn(20f, 32f).sp
                                        ),
                                        color = romanColor,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    text = "— ${poem.author}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = accentColor
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Swipe left or right for next poem",
                            style = MaterialTheme.typography.labelSmall,
                            color = romanColor.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            // Bottom Action Bar
            if (currentPoem != null) {
                Surface(
                    color = cardColor,
                    border = BorderStroke(0.75.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReaderActionItem(
                            icon = Icons.Outlined.ContentCopy,
                            label = "Copy",
                            tint = urduColor,
                            testTag = "action_copy_all",
                            onClick = {
                                ShareAndClipboardHelper.copyPoemWithAttribution(context, currentPoem)
                                Toast.makeText(context, "Copied with attribution", Toast.LENGTH_SHORT).show()
                            }
                        )
                        ReaderActionItem(
                            icon = Icons.Outlined.ContentCopy,
                            label = "Copy Urdu",
                            tint = romanColor,
                            testTag = "action_copy_urdu",
                            onClick = {
                                ShareAndClipboardHelper.copyOnlyUrdu(context, currentPoem)
                                Toast.makeText(context, "Urdu copied", Toast.LENGTH_SHORT).show()
                            }
                        )
                        ReaderActionItem(
                            icon = Icons.Outlined.Share,
                            label = "Share",
                            tint = urduColor,
                            testTag = "action_share_text",
                            onClick = { ShareAndClipboardHelper.sharePoemAsText(context, currentPoem) }
                        )
                        ReaderActionItem(
                            icon = Icons.Outlined.Image,
                            label = "Image Card",
                            tint = accentColor,
                            testTag = "action_image_card",
                            onClick = { onOpenCardStudio(currentPoem) }
                        )
                    }
                }
            }
        }

        // Collection Picker Bottom Sheet
        if (showCollectionSheet && currentPoem != null) {
            ModalBottomSheet(
                onDismissRequest = { showCollectionSheet = false },
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Save to Collection",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        collections.forEach { name ->
                            val active = currentPoem.isFavorite && currentPoem.collectionName == name
                            OutlinedButton(
                                onClick = {
                                    onAssignToCollection(currentPoem.id, name)
                                    showCollectionSheet = false
                                    Toast.makeText(context, "Saved to $name", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = name,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newCollectionName,
                            onValueChange = { newCollectionName = it },
                            label = { Text("New collection name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val trimmed = newCollectionName.trim()
                                if (trimmed.isNotBlank()) {
                                    onCreateCollection(trimmed)
                                    onAssignToCollection(currentPoem.id, trimmed)
                                    newCollectionName = ""
                                    showCollectionSheet = false
                                    Toast.makeText(context, "Saved to $trimmed", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text("Create")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showCollectionSheet = false }) {
                            Text("Close")
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }

        if (showDeleteReportDialog && currentPoem != null) {
            AlertDialog(
                onDismissRequest = { showDeleteReportDialog = false },
                title = { Text(if (currentPoem.isUserCreated) "Delete Poem?" else "Hide / Report Poem?") },
                text = {
                    Text(
                        if (currentPoem.isUserCreated) {
                            "This removes this poem permanently from your library."
                        } else {
                            "Hide this poem from your local archive and report it so it won't appear again."
                        }
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onDeleteOrReport(currentPoem)
                            showDeleteReportDialog = false
                            Toast.makeText(context, "Poem removed from view", Toast.LENGTH_SHORT).show()
                            onBack()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(if (currentPoem.isUserCreated) "Delete" else "Hide Poem")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteReportDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun ReaderActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}
