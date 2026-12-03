package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CommunityFeedSort
import com.example.domain.model.CommunityPoem
import com.example.domain.model.CommunityUiState
import com.example.domain.model.PoemCategories
import com.example.domain.model.PoemTypes
import com.example.domain.model.ReportReason
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.ShimmerLoadingCard
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.urduTextStyle
import com.example.ui.util.ShareAndClipboardHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
    state: CommunityUiState,
    showRoman: Boolean,
    onRefresh: () -> Unit,
    onSelectSort: (CommunityFeedSort) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onPublishPoem: (displayName: String, category: String, type: String, urdu: String, roman: String, onDone: () -> Unit) -> Unit,
    onToggleLike: (String) -> Unit,
    onSaveFavorite: (CommunityPoem) -> Unit,
    onShareAsImage: (CommunityPoem) -> Unit,
    onReportPoem: (String, ReportReason) -> Unit,
    onDeleteOwnPost: (String) -> Unit,
    onOpenRules: () -> Unit,
    onClearStatus: () -> Unit
) {
    val context = LocalContext.current
    var showComposerSheet by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<CommunityPoem?>(null) }
    var deleteTarget by remember { mutableStateOf<CommunityPoem?>(null) }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            onClearStatus()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (state.isConfigured) {
                FloatingActionButton(
                    onClick = { showComposerSheet = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("community_compose_fab")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Post your poetry")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "comm_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Community Shayari",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Readers' original verses • anonymous & moderated",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenRules,
                            modifier = Modifier.testTag("community_rules_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Gavel,
                                contentDescription = "Community Rules & Terms",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (state.isConfigured) {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("community_refresh_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Refresh feed",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }

            if (!state.isConfigured) {
                item(key = "comm_not_configured") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .testTag("community_not_setup_card"),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Forum,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Community not set up yet",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Firebase configuration (google-services.json) is not added to this build yet. All offline reading, Gemini Studio, and GitHub archive features continue working normally.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "To activate Community: create a free Firebase project, enable Anonymous Auth & Firestore, add app/google-services.json to your GitHub repo, and rebuild.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                            TextButton(onClick = onOpenRules) {
                                Text("Read Community Rules & Terms")
                            }
                        }
                    }
                }
            } else {
                if (!state.errorMessage.isNullOrBlank()) {
                    item(key = "comm_error") {
                        ErrorBannerCard(
                            message = state.errorMessage,
                            onRetry = onRefresh,
                            onDismiss = onClearStatus,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }

                // Sort & category filters
                item(key = "comm_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CommunityFeedSort.entries.forEach { sort ->
                                FilterChip(
                                    selected = state.sort == sort,
                                    onClick = { onSelectSort(sort) },
                                    label = { Text(sort.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                    )
                                )
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "comm_cat_all") {
                                FilterChip(
                                    selected = state.selectedCategory == null,
                                    onClick = { onSelectCategory(null) },
                                    label = { Text("All") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                            items(PoemCategories.all, key = { "comm_cat_$it" }) { cat ->
                                FilterChip(
                                    selected = state.selectedCategory == cat,
                                    onClick = {
                                        onSelectCategory(if (state.selectedCategory == cat) null else cat)
                                    },
                                    label = { Text(cat) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                if (state.isLoading) {
                    items(3, key = { "comm_shimmer_$it" }) {
                        ShimmerLoadingCard(modifier = Modifier.padding(horizontal = 20.dp))
                    }
                } else if (state.poems.isEmpty()) {
                    item(key = "comm_empty") {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Forum,
                            title = "No community poems yet",
                            subtitle = "Be the first poet to share an original verse here.",
                            actionLabel = "Write & Post",
                            onAction = { showComposerSheet = true }
                        )
                    }
                } else {
                    items(state.poems, key = { "comm_${it.id}" }) { poem ->
                        CommunityPoemCard(
                            poem = poem,
                            showRoman = showRoman,
                            onLike = { onToggleLike(poem.id) },
                            onCopy = {
                                val shareable = poem.toSharePoem()
                                ShareAndClipboardHelper.copyPoemWithAttribution(context, shareable)
                                Toast.makeText(context, "Copied with attribution", Toast.LENGTH_SHORT).show()
                            },
                            onShareCard = { onShareAsImage(poem) },
                            onSaveFavorite = { onSaveFavorite(poem) },
                            onReport = { reportTarget = poem },
                            onDelete = { deleteTarget = poem },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }
        }
    }

    if (showComposerSheet) {
        CommunityComposeSheet(
            initialDisplayName = state.displayName,
            isPosting = state.isPosting,
            onDismiss = { showComposerSheet = false },
            onOpenRules = {
                showComposerSheet = false
                onOpenRules()
            },
            onPublish = { name, cat, type, urdu, roman ->
                onPublishPoem(name, cat, type, urdu, roman) {
                    showComposerSheet = false
                }
            }
        )
    }

    reportTarget?.let { target ->
        var chosenReason by remember { mutableStateOf(ReportReason.SPAM) }
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            title = { Text("Report Poem") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Posts with 3 or more reports are automatically hidden from the feed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ReportReason.entries.forEach { reason ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { chosenReason = reason }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = chosenReason == reason,
                                onClick = { chosenReason = reason }
                            )
                            Text(
                                text = reason.label,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReportPoem(target.id, chosenReason)
                        reportTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Your Post?") },
            text = { Text("This permanently removes your poem from the Community feed.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteOwnPost(target.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CommunityPoemCard(
    poem: CommunityPoem,
    showRoman: Boolean,
    onLike: () -> Unit,
    onCopy: () -> Unit,
    onShareCard: () -> Unit,
    onSaveFavorite: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = categoryIconFor(poem.category),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = poem.category,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = poem.type,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (poem.isOwnPost) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete your post",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                } else {
                    IconButton(onClick = onReport, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = "Report post",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = poem.urdu,
                    style = urduTextStyle(fontSizeSp = 21f, lineSpacingMultiplier = 1.95f),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (showRoman && poem.roman.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = poem.roman,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontStyle = FontStyle.Italic,
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Strictly "by <name>" (never MR DEVIL)
                Text(
                    text = poem.displayAuthor,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .clickable(onClick = onLike)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (poem.isLikedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like poem",
                            tint = if (poem.isLikedByMe) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = poem.likesCount.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (poem.isLikedByMe) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = onSaveFavorite, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdd,
                            contentDescription = "Save to Favorites",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy poem",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onShareCard, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = "Share as image card",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommunityComposeSheet(
    initialDisplayName: String,
    isPosting: Boolean,
    onDismiss: () -> Unit,
    onOpenRules: () -> Unit,
    onPublish: (displayName: String, category: String, type: String, urdu: String, roman: String) -> Unit
) {
    var displayName by remember { mutableStateOf(initialDisplayName) }
    var urduText by remember { mutableStateOf("") }
    var romanText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Zindagi") }
    var selectedType by remember { mutableStateOf("2-line sher") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Share With Community",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = onOpenRules) {
                    Text("Rules")
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Your Display Name (shown as \"by <name>\")") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("community_name_input")
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                OutlinedTextField(
                    value = urduText,
                    onValueChange = { urduText = it },
                    label = { Text("Urdu Poetry (min 10 characters)") },
                    textStyle = urduTextStyle(fontSizeSp = 20f, lineSpacingMultiplier = 1.9f),
                    minLines = 3,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("community_urdu_input")
                )
            }

            OutlinedTextField(
                value = romanText,
                onValueChange = { romanText = it },
                label = { Text("Roman Urdu (Optional)") },
                minLines = 2,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PoemCategories.all, key = { "comm_sheet_cat_$it" }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Text(
                text = "Form",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PoemTypes.all, key = { "comm_sheet_type_$it" }) { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type) }
                    )
                }
            }

            Text(
                text = "Daily limit: max 5 original posts per day. Respectful language only.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = {
                    onPublish(displayName, selectedCategory, selectedType, urduText, romanText)
                },
                enabled = !isPosting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("community_publish_btn")
            ) {
                if (isPosting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Publishing...")
                } else {
                    Text("Publish Poem")
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
