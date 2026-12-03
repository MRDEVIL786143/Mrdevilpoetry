package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.Poem
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PoemCard
import com.example.ui.util.ShareAndClipboardHelper
import kotlinx.coroutines.launch

@Composable
fun FavoritesScreen(
    favorites: List<Poem>,
    collections: List<String>,
    showRoman: Boolean,
    onCreateCollection: (String) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onOpenPoem: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteOrReportPoem: (Poem) -> Unit,
    onExportFavorites: suspend () -> String,
    onExploreClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedCollection by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newCollectionName by remember { mutableStateOf("") }

    val displayedPoems = remember(favorites, selectedCollection) {
        if (selectedCollection == "All") {
            favorites
        } else {
            favorites.filter { it.collectionName == selectedCollection }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "fav_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Saved Favorites",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${favorites.size} offline bookmarks across ${collections.size} collections",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("fav_add_collection_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "New collection",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (favorites.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    val exported = onExportFavorites()
                                    if (exported.isNotBlank()) {
                                        ShareAndClipboardHelper.sharePlainText(
                                            context,
                                            "MR DEVIL Poetry Favorites",
                                            exported
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.testTag("fav_export_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.IosShare,
                                contentDescription = "Export favorites as text",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }

        item(key = "fav_collection_tabs") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "col_All") {
                    FilterChip(
                        selected = selectedCollection == "All",
                        onClick = { selectedCollection = "All" },
                        label = { Text("All (${favorites.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }

                items(collections, key = { "col_$it" }) { name ->
                    val count = favorites.count { it.collectionName == name }
                    FilterChip(
                        selected = selectedCollection == name,
                        onClick = { selectedCollection = name },
                        label = { Text("$name ($count)") },
                        trailingIcon = if (name != "General") {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete collection $name",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        if (selectedCollection != "All" && selectedCollection != "General") {
            item(key = "delete_col_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            onDeleteCollection(selectedCollection)
                            selectedCollection = "All"
                        }
                    ) {
                        Text(
                            text = "Delete \"$selectedCollection\" collection",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        if (displayedPoems.isEmpty()) {
            item(key = "fav_empty") {
                EmptyStatePanel(
                    icon = Icons.Outlined.BookmarkBorder,
                    title = if (selectedCollection == "All") "No favorites saved yet" else "Collection is empty",
                    subtitle = "Tap the heart or bookmark icon on any poem to save it here for offline reading.",
                    actionLabel = "Browse Poetry",
                    onAction = onExploreClick
                )
            }
        } else {
            items(displayedPoems, key = { "fav_${it.id}" }) { poem ->
                PoemCard(
                    poem = poem,
                    showRoman = showRoman,
                    onClick = { onOpenPoem(poem.id) },
                    onToggleFavorite = { onToggleFavorite(poem.id) },
                    onCopy = {
                        ShareAndClipboardHelper.copyPoemWithAttribution(context, poem)
                        Toast.makeText(context, "Copied with attribution", Toast.LENGTH_SHORT).show()
                    },
                    onShare = { ShareAndClipboardHelper.sharePoemAsText(context, poem) },
                    onDeleteOrReport = { onDeleteOrReportPoem(poem) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Collection") },
            text = {
                OutlinedTextField(
                    value = newCollectionName,
                    onValueChange = { newCollectionName = it },
                    label = { Text("Collection Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newCollectionName.trim()
                        if (trimmed.isNotBlank()) {
                            onCreateCollection(trimmed)
                            selectedCollection = trimmed
                            newCollectionName = ""
                            showCreateDialog = false
                        }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
