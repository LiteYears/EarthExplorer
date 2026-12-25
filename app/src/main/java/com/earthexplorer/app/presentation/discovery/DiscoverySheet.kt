package com.earthexplorer.app.presentation.discovery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.earthexplorer.app.data.CountryCatalog
import com.earthexplorer.app.domain.model.ContinentGroup
import com.earthexplorer.app.domain.model.CountryItem
import com.earthexplorer.app.domain.model.LocationEntry
import com.earthexplorer.app.domain.model.MapCrunchSnapshot
import com.earthexplorer.app.ui.theme.AuroraTeal
import com.earthexplorer.app.ui.theme.AuroraTealContainer
import com.earthexplorer.app.ui.theme.AuroraTealDeep
import com.earthexplorer.app.ui.theme.GlassBorder
import com.earthexplorer.app.ui.theme.HorizonAmber
import com.earthexplorer.app.ui.theme.HorizonAmberContainer
import com.earthexplorer.app.ui.theme.SurfaceElevated
import com.earthexplorer.app.ui.theme.SurfaceObsidian
import com.earthexplorer.app.ui.theme.TextOnAccent
import com.earthexplorer.app.ui.theme.TextSecondary
import com.earthexplorer.app.ui.theme.TextTertiary
import com.earthexplorer.app.utils.DateTimeFormatterUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverySheet(
    snapshot: MapCrunchSnapshot,
    recentHistory: List<LocationEntry>,
    savedFavorites: List<LocationEntry>,
    isRawChromeVisible: Boolean,
    onDismiss: () -> Unit,
    onExploreWorldwide: () -> Unit,
    onSelectCountry: (CountryItem) -> Unit,
    onOpenLocation: (String) -> Unit,
    onToggleUrban: () -> Unit,
    onToggleIndoor: () -> Unit,
    onToggleStealth: () -> Unit,
    onToggleRawChrome: () -> Unit,
    onOpenSiteOptions: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedContinentId by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredCountries = remember(selectedContinentId, searchQuery) {
        val query = searchQuery.trim()
        CountryCatalog.countries.filter { item ->
            val matchesContinent = selectedContinentId == 0 || item.continentId == selectedContinentId
            val matchesQuery = query.isEmpty() || item.name.contains(query, ignoreCase = true)
            matchesContinent && matchesQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceObsidian,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Discover",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(AuroraTealContainer, SurfaceElevated)
                                )
                            )
                            .border(1.dp, AuroraTeal.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Explore the world",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Teleport to a random Street View anywhere MapCrunch covers.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Button(
                                    onClick = {
                                        onExploreWorldwide()
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AuroraTeal,
                                        contentColor = TextOnAccent
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("discover_worldwide_go")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Casino,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Go", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val randomCountry = CountryCatalog.countries.random()
                                    onSelectCountry(randomCountry)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("discover_surprise_country")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = null,
                                    tint = AuroraTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Surprise Country (${CountryCatalog.countries.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AuroraTeal
                                )
                            }
                        }
                    }
                }
            }

            // MapCrunch live mode toggles
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Exploration Modes",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Site Options",
                            style = MaterialTheme.typography.labelMedium,
                            color = AuroraTeal,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onOpenSiteOptions()
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModeChip(
                            label = "Urban",
                            icon = Icons.Rounded.Apartment,
                            active = snapshot.isUrban,
                            onClick = onToggleUrban,
                            modifier = Modifier.weight(1f)
                        )
                        ModeChip(
                            label = "Indoor",
                            icon = Icons.Rounded.MeetingRoom,
                            active = snapshot.isIndoor,
                            onClick = onToggleIndoor,
                            modifier = Modifier.weight(1f)
                        )
                        ModeChip(
                            label = "Stealth",
                            icon = Icons.Rounded.VisibilityOff,
                            active = snapshot.isStealth,
                            onClick = onToggleStealth,
                            modifier = Modifier.weight(1f)
                        )
                        ModeChip(
                            label = if (isRawChromeVisible) "Clean UI" else "Web UI",
                            icon = if (isRawChromeVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            active = isRawChromeVisible,
                            onClick = {
                                onToggleRawChrome()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceElevated)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .clickable {
                                onOpenSiteOptions()
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = AuroraTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Open MapCrunch Options Panel",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Saved destinations
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(
                        icon = Icons.Rounded.Favorite,
                        title = "Saved Destinations",
                        tint = HorizonAmber
                    )
                    if (savedFavorites.isEmpty()) {
                        CompactEmptyBanner(
                            text = "Tap the heart button while exploring to pin favorite places here."
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(savedFavorites, key = { it.id }) { entry ->
                                LocationQuickCard(
                                    entry = entry,
                                    accentColor = HorizonAmber,
                                    containerColor = HorizonAmberContainer.copy(alpha = 0.45f),
                                    onClick = {
                                        onOpenLocation(entry.url)
                                        onDismiss()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Recently visited
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(
                        icon = Icons.Rounded.History,
                        title = "Recently Visited",
                        tint = AuroraTeal
                    )
                    if (recentHistory.isEmpty()) {
                        CompactEmptyBanner(
                            text = "Locations you explore will automatically appear here."
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recentHistory, key = { it.id }) { entry ->
                                LocationQuickCard(
                                    entry = entry,
                                    accentColor = AuroraTeal,
                                    containerColor = SurfaceElevated,
                                    onClick = {
                                        onOpenLocation(entry.url)
                                        onDismiss()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Country Discovery powered by verified MapCrunch countries
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(
                        icon = Icons.Rounded.Public,
                        title = "Country Discovery",
                        tint = AuroraTeal
                    )
                    Text(
                        text = if (snapshot.controlsReady) {
                            "Select any country supported by MapCrunch to jump straight there."
                        } else {
                            "Countries become interactive once MapCrunch finishes loading."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text("Search 83 countries…", color = TextTertiary)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AuroraTeal,
                            unfocusedBorderColor = GlassBorder,
                            focusedContainerColor = SurfaceElevated,
                            unfocusedContainerColor = SurfaceElevated
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ContinentGroup.entries, key = { it.id }) { continent ->
                            val selected = selectedContinentId == continent.id
                            FilterChip(
                                selected = selected,
                                onClick = { selectedContinentId = continent.id },
                                label = {
                                    Text(
                                        text = continent.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AuroraTealContainer,
                                    selectedLabelColor = AuroraTeal,
                                    containerColor = SurfaceElevated,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = GlassBorder,
                                    selectedBorderColor = AuroraTeal.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }
                }
            }

            if (filteredCountries.isEmpty()) {
                item {
                    CompactEmptyBanner(text = "No countries match \"$searchQuery\".")
                }
            } else {
                items(
                    items = filteredCountries.chunked(2),
                    key = { row -> row.joinToString("-") { it.code } }
                ) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { country ->
                            val active = country.code in snapshot.activeCountries
                            CountryPillCard(
                                country = country,
                                active = active,
                                onClick = {
                                    onSelectCountry(country)
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SectionTitle(
    icon: ImageVector,
    title: String,
    tint: androidx.compose.ui.graphics.Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ModeChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) AuroraTealContainer else SurfaceElevated)
            .border(
                width = 1.dp,
                color = if (active) AuroraTeal.copy(alpha = 0.6f) else GlassBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) AuroraTeal else TextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) AuroraTeal else TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun CompactEmptyBanner(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceElevated.copy(alpha = 0.7f))
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun LocationQuickCard(
    entry: LocationEntry,
    accentColor: androidx.compose.ui.graphics.Color,
    containerColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(190.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(accentColor, CircleShape)
            )
            Text(
                text = DateTimeFormatterUtil.formatRelative(entry.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
                maxLines = 1
            )
        }
        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CountryPillCard(
    country: CountryItem,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) AuroraTealContainer else SurfaceElevated)
            .border(
                width = 1.dp,
                color = if (active) AuroraTeal.copy(alpha = 0.65f) else GlassBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = CountryCatalog.flagEmoji(country.code),
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            text = country.name,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) AuroraTeal else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
