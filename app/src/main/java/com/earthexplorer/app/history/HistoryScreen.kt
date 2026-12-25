package com.earthexplorer.app.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.earthexplorer.app.data.CountryCatalog
import com.earthexplorer.app.data.MapCrunchUrlValidator
import com.earthexplorer.app.domain.model.LocationEntry
import com.earthexplorer.app.ui.components.ConfirmActionDialog
import com.earthexplorer.app.ui.components.EmptyStateView
import com.earthexplorer.app.ui.theme.AuroraTeal
import com.earthexplorer.app.ui.theme.AuroraTealContainer
import com.earthexplorer.app.ui.theme.GlassBorder
import com.earthexplorer.app.ui.theme.HorizonAmber
import com.earthexplorer.app.ui.theme.SoftCoral
import com.earthexplorer.app.ui.theme.SurfaceObsidian
import com.earthexplorer.app.ui.theme.TextSecondary
import com.earthexplorer.app.ui.theme.TextTertiary
import com.earthexplorer.app.utils.DateTimeFormatterUtil

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onOpenLocation: (String) -> Unit,
    onGoExplore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var showClearDialog by remember { mutableStateOf(false) }

    val grouped = remember(state.filteredEntries) {
        state.filteredEntries.groupBy { DateTimeFormatterUtil.formatSectionLabel(it.timestamp) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "History",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (state.entries.isEmpty()) {
                        "Your exploration journal"
                    } else {
                        "${state.entries.size} visited place${if (state.entries.size == 1) "" else "s"}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            if (state.entries.isNotEmpty()) {
                IconButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(SurfaceObsidian)
                        .border(1.dp, GlassBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear history",
                        tint = SoftCoral,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (state.entries.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.History,
                title = "No journeys recorded yet",
                subtitle = "Places you visit through Random or Country Discovery will be logged here automatically with timestamps.",
                actionLabel = "Explore Now",
                onAction = onGoExplore,
                modifier = Modifier.padding(bottom = 90.dp)
            )
        } else {
            // Compact real-data Exploration Stats row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfaceObsidian)
                    .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatPill(value = state.entries.size.toString(), label = "Visited", accent = AuroraTeal)
                StatPill(value = state.favoriteUrls.size.toString(), label = "Saved", accent = HorizonAmber)
                StatPill(value = state.uniqueCountriesCount.toString(), label = "Countries", accent = AuroraTeal)
            }

            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::updateQuery,
                placeholder = { Text("Search history…", color = TextTertiary) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (state.query.isNotEmpty()) {
                    {
                        IconButton(onClick = { viewModel.updateQuery("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AuroraTeal,
                    unfocusedBorderColor = GlassBorder,
                    focusedContainerColor = SurfaceObsidian,
                    unfocusedContainerColor = SurfaceObsidian
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            )

            if (state.filteredEntries.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Search,
                    title = "No matches found",
                    subtitle = "No visited locations match \"${state.query}\".",
                    modifier = Modifier.padding(bottom = 90.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 2.dp,
                        bottom = 112.dp + navBarBottom
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    grouped.forEach { (sectionTitle, itemsInSection) ->
                        item(key = "section_$sectionTitle") {
                            Text(
                                text = sectionTitle.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = AuroraTeal,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
                            )
                        }
                        items(itemsInSection, key = { it.id }) { entry ->
                            val isFav = entry.url in state.favoriteUrls
                            HistoryCard(
                                entry = entry,
                                isFavorite = isFav,
                                onOpen = { onOpenLocation(entry.url) },
                                onToggleFavorite = { viewModel.toggleFavorite(entry) },
                                onRemove = { viewModel.removeEntry(entry.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        ConfirmActionDialog(
            title = "Clear exploration history?",
            message = "This permanently removes all ${state.entries.size} recorded visits from this device.",
            confirmLabel = "Clear History",
            onConfirm = {
                showClearDialog = false
                viewModel.clearHistory()
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

@Composable
private fun HistoryCard(
    entry: LocationEntry,
    isFavorite: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRemove: () -> Unit
) {
    val country = remember(entry.countryCode) { CountryCatalog.findByCode(entry.countryCode) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceObsidian)
            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AuroraTealContainer),
            contentAlignment = Alignment.Center
        ) {
            if (country != null) {
                Text(
                    text = CountryCatalog.flagEmoji(country.code),
                    style = MaterialTheme.typography.titleMedium
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = AuroraTeal,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = buildString {
                    append(DateTimeFormatterUtil.formatRelative(entry.timestamp))
                    append(" · ")
                    append(MapCrunchUrlValidator.extractDisplayHost(entry.url))
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Save favorite",
                    tint = if (isFavorite) HorizonAmber else TextSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove entry",
                    tint = TextSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun StatPill(
    value: String,
    label: String,
    accent: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}
