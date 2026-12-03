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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.example.domain.model.Poem
import com.example.domain.model.PoemCategories
import com.example.domain.model.PoemTypes
import com.example.domain.model.SortOrder
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PoemCard
import com.example.ui.components.ShimmerLoadingCard
import com.example.ui.components.categoryIconFor
import com.example.ui.util.ShareAndClipboardHelper
import java.text.NumberFormat

@Composable
fun ExploreScreen(
    totalCount: Int,
    categoryCounts: Map<String, Int>,
    pagingItems: LazyPagingItems<Poem>,
    selectedCategory: String?,
    selectedType: String?,
    sortOrder: SortOrder,
    includeClassic: Boolean,
    includeGenerated: Boolean,
    includeCommunity: Boolean,
    showRoman: Boolean,
    onSelectCategory: (String?) -> Unit,
    onSelectType: (String?) -> Unit,
    onSelectSort: (SortOrder) -> Unit,
    onToggleSource: (String) -> Unit,
    onResetFilters: () -> Unit,
    onOpenPoem: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteOrReportPoem: (Poem) -> Unit
) {
    val context = LocalContext.current
    val numberFmt = remember { NumberFormat.getIntegerInstance() }
    val activeCategoryCount = if (selectedCategory != null) {
        categoryCounts[selectedCategory] ?: 0
    } else {
        totalCount
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "explore_top_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Explore Archive",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${numberFmt.format(activeCategoryCount)} works available (${numberFmt.format(totalCount)} total)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("explore_search_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search poetry",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Categories 2-column grid with live Room counts
        item(key = "explore_category_grid") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Categories",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (selectedCategory != null) {
                        Text(
                            text = "Show All",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSelectCategory(null) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                val chunked = remember { PoemCategories.all.chunked(2) }
                chunked.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { category ->
                            val isSelected = selectedCategory == category
                            val count = categoryCounts[category] ?: 0
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable {
                                        onSelectCategory(if (isSelected) null else category)
                                    }
                                    .testTag("explore_cat_$category"),
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.dp else 0.75.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = categoryIconFor(category),
                                        contentDescription = null,
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = category,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${numberFmt.format(count)} entries",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Type, Source, & Sort filters
        item(key = "explore_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "type_all") {
                        FilterChip(
                            selected = selectedType == null,
                            onClick = { onSelectType(null) },
                            label = { Text("All Types") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                    items(PoemTypes.all, key = { "type_$it" }) { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { onSelectType(if (selectedType == type) null else type) },
                            label = { Text(type) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                // Source filters
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "src_classic") {
                        FilterChip(
                            selected = includeClassic,
                            onClick = { onToggleSource("classic") },
                            label = { Text("Classic / Curated") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                    item(key = "src_generated") {
                        FilterChip(
                            selected = includeGenerated,
                            onClick = { onToggleSource("generated") },
                            label = { Text("AI Generated") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                    item(key = "src_community") {
                        FilterChip(
                            selected = includeCommunity,
                            onClick = { onToggleSource("community") },
                            label = { Text("Community") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FilterList,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Sort:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SortOrder.entries.forEach { order ->
                        FilterChip(
                            selected = sortOrder == order,
                            onClick = { onSelectSort(order) },
                            label = { Text(order.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            )
                        )
                    }
                }
            }
        }

        val isInitialLoad = pagingItems.loadState.refresh is LoadState.Loading && pagingItems.itemCount == 0
        if (isInitialLoad) {
            items(3, key = { "explore_shimmer_$it" }) {
                ShimmerLoadingCard(modifier = Modifier.padding(horizontal = 20.dp))
            }
        } else if (pagingItems.itemCount == 0 && pagingItems.loadState.refresh is LoadState.NotLoading) {
            item(key = "explore_empty") {
                EmptyStatePanel(
                    icon = Icons.Outlined.AutoStories,
                    title = "No matching poetry",
                    subtitle = "Try clearing one of the active category, type, or source filters.",
                    actionLabel = "Reset Filters",
                    onAction = onResetFilters
                )
            }
        } else {
            items(
                count = pagingItems.itemCount,
                key = pagingItems.itemKey { "explore_poem_${it.id}" }
            ) { index ->
                val poem = pagingItems[index] ?: return@items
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

            if (pagingItems.loadState.append is LoadState.Loading) {
                item(key = "explore_append_shimmer") {
                    ShimmerLoadingCard(modifier = Modifier.padding(horizontal = 20.dp))
                }
            }
        }
    }
}
