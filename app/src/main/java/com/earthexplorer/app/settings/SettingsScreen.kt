package com.earthexplorer.app.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.earthexplorer.app.BuildConfig
import com.earthexplorer.app.R
import com.earthexplorer.app.domain.model.AiConfig
import com.earthexplorer.app.domain.model.AiProviderPreset
import com.earthexplorer.app.ui.components.ConfirmActionDialog
import com.earthexplorer.app.ui.theme.AuroraTeal
import com.earthexplorer.app.ui.theme.AuroraTealContainer
import com.earthexplorer.app.ui.theme.GlassBorder
import com.earthexplorer.app.ui.theme.HairlineDivider
import com.earthexplorer.app.ui.theme.SoftCoral
import com.earthexplorer.app.ui.theme.SoftCoralContainer
import com.earthexplorer.app.ui.theme.SurfaceElevated
import com.earthexplorer.app.ui.theme.SurfaceObsidian
import com.earthexplorer.app.ui.theme.TextOnAccent
import com.earthexplorer.app.ui.theme.TextPrimary
import com.earthexplorer.app.ui.theme.TextSecondary
import com.earthexplorer.app.ui.theme.TextTertiary

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onClearBrowsingData: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val aiConfig by viewModel.aiConfig.collectAsState()
    val isTestingAi by viewModel.isTestingAi.collectAsState()
    val aiTestResult by viewModel.aiTestResult.collectAsState()

    var confirmClearBrowsing by remember { mutableStateOf(false) }
    var confirmClearHistory by remember { mutableStateOf(false) }
    var confirmClearFavorites by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Tailor your Earth Explorer experience",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                SettingsGroup(title = "AI Guide (OpenAI-Compatible API)") {
                    ToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Enable AI Location Guide",
                        subtitle = "Explain location, culture & metadata using your API key",
                        checked = aiConfig.enabled,
                        onCheckedChange = viewModel::setAiEnabled
                    )
                    if (aiConfig.enabled) {
                        GroupDivider()
                        AiConfigPanel(
                            config = aiConfig,
                            isTesting = isTestingAi,
                            testResult = aiTestResult,
                            onSelectPreset = viewModel::selectAiPreset,
                            onBaseUrlChange = viewModel::setAiBaseUrl,
                            onApiKeyChange = viewModel::setAiApiKey,
                            onModelChange = viewModel::setAiModel,
                            onLanguageChange = viewModel::setAiLanguage,
                            onClearKey = viewModel::clearAiApiKey,
                            onTestConnection = viewModel::testAiConnection
                        )
                    }
                }
            }

            item {
                SettingsGroup(title = "Display & Exploration") {
                    ToggleRow(
                        icon = Icons.Rounded.Brightness2,
                        title = "AMOLED Black Theme",
                        subtitle = "Pure #000000 surfaces to save battery on OLED displays",
                        checked = settings.amoledTheme,
                        onCheckedChange = viewModel::setAmoledTheme
                    )
                    GroupDivider()
                    ToggleRow(
                        icon = Icons.Rounded.ScreenRotation,
                        title = "Landscape Exploration",
                        subtitle = "Lock Street View to widescreen sensor landscape",
                        checked = settings.landscapeExploration,
                        onCheckedChange = viewModel::setLandscapeExploration
                    )
                    GroupDivider()
                    ToggleRow(
                        icon = Icons.Rounded.Fullscreen,
                        title = "Start in Fullscreen",
                        subtitle = "Hide native controls automatically when opening the app",
                        checked = settings.startFullscreen,
                        onCheckedChange = viewModel::setStartFullscreen
                    )
                    GroupDivider()
                    ToggleRow(
                        icon = Icons.Rounded.LightMode,
                        title = "Keep Screen Awake",
                        subtitle = "Prevent the display from dimming while exploring",
                        checked = settings.keepScreenAwake,
                        onCheckedChange = viewModel::setKeepScreenAwake
                    )
                }
            }

            item {
                SettingsGroup(title = "Feedback") {
                    ToggleRow(
                        icon = Icons.Rounded.Vibration,
                        title = "Haptic Feedback",
                        subtitle = "Subtle tactile response on exploration actions",
                        checked = settings.hapticFeedback,
                        onCheckedChange = viewModel::setHapticFeedback
                    )
                    GroupDivider()
                    ToggleRow(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        title = "Sound Effects",
                        subtitle = "Subtle system click sound on primary buttons",
                        checked = settings.soundFeedback,
                        onCheckedChange = viewModel::setSoundFeedback
                    )
                }
            }

            item {
                SettingsGroup(title = "Storage & Privacy") {
                    ActionRow(
                        icon = Icons.Rounded.CleaningServices,
                        title = "Clear Browsing Data",
                        subtitle = "Remove WebView cache, cookies, and session storage",
                        iconTint = SoftCoral,
                        iconBg = SoftCoralContainer,
                        onClick = { confirmClearBrowsing = true }
                    )
                    GroupDivider()
                    ActionRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = "Clear Exploration History",
                        subtitle = "Delete all locally recorded visits",
                        iconTint = SoftCoral,
                        iconBg = SoftCoralContainer,
                        onClick = { confirmClearHistory = true }
                    )
                    GroupDivider()
                    ActionRow(
                        icon = Icons.Rounded.FavoriteBorder,
                        title = "Clear Favorites",
                        subtitle = "Remove all saved destinations",
                        iconTint = SoftCoral,
                        iconBg = SoftCoralContainer,
                        onClick = { confirmClearFavorites = true }
                    )
                }
            }

            item {
                SettingsGroup(title = "About & Legal") {
                    InfoRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = "Privacy",
                        subtitle = stringResource(R.string.privacy_summary)
                    )
                    GroupDivider()
                    ActionRow(
                        icon = Icons.Rounded.Info,
                        title = "About Earth Explorer",
                        subtitle = "Version ${BuildConfig.VERSION_NAME} · Credits & Terms",
                        iconTint = AuroraTeal,
                        iconBg = AuroraTealContainer,
                        trailingChevron = true,
                        onClick = onOpenAbout
                    )
                }
            }
        }
    }

    if (confirmClearBrowsing) {
        ConfirmActionDialog(
            title = "Clear browsing data?",
            message = "This clears WebView cache, cookies, and local web storage, then reloads MapCrunch.",
            confirmLabel = "Clear Data",
            onConfirm = {
                confirmClearBrowsing = false
                onClearBrowsingData()
                viewModel.notifyBrowsingDataCleared()
            },
            onDismiss = { confirmClearBrowsing = false }
        )
    }

    if (confirmClearHistory) {
        ConfirmActionDialog(
            title = "Clear exploration history?",
            message = "All locally recorded visited locations will be deleted permanently.",
            confirmLabel = "Clear History",
            onConfirm = {
                confirmClearHistory = false
                viewModel.clearHistory()
            },
            onDismiss = { confirmClearHistory = false }
        )
    }

    if (confirmClearFavorites) {
        ConfirmActionDialog(
            title = "Clear all favorites?",
            message = "All saved destinations will be deleted permanently from this device.",
            confirmLabel = "Clear Favorites",
            onConfirm = {
                confirmClearFavorites = false
                viewModel.clearFavorites()
            },
            onDismiss = { confirmClearFavorites = false }
        )
    }
}

@Composable
private fun AiConfigPanel(
    config: AiConfig,
    isTesting: Boolean,
    testResult: com.earthexplorer.app.domain.model.AiTestResult?,
    onSelectPreset: (AiProviderPreset) -> Unit,
    onBaseUrlChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onClearKey: () -> Unit,
    onTestConnection: () -> Unit
) {
    var showKey by remember { mutableStateOf(false) }
    var baseUrlDraft by remember { mutableStateOf(config.baseUrl) }
    var apiKeyDraft by remember { mutableStateOf(config.apiKey) }
    var modelDraft by remember { mutableStateOf(config.model) }

    LaunchedEffect(config.provider, config.baseUrl) {
        if (baseUrlDraft != config.baseUrl) baseUrlDraft = config.baseUrl
    }
    LaunchedEffect(config.apiKey) {
        if (apiKeyDraft != config.apiKey) apiKeyDraft = config.apiKey
    }
    LaunchedEffect(config.provider, config.model) {
        if (modelDraft != config.model) modelDraft = config.model
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AuroraTeal,
        unfocusedBorderColor = GlassBorder,
        focusedContainerColor = SurfaceElevated,
        unfocusedContainerColor = SurfaceElevated
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Provider Preset",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AiProviderPreset.entries, key = { it.id }) { preset ->
                val selected = config.provider == preset
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPreset(preset) },
                    label = { Text(preset.displayName, style = MaterialTheme.typography.labelMedium) },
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
                        selectedBorderColor = AuroraTeal.copy(alpha = 0.55f)
                    )
                )
            }
        }

        OutlinedTextField(
            value = baseUrlDraft,
            onValueChange = {
                baseUrlDraft = it
                onBaseUrlChange(it)
            },
            label = { Text("HTTPS Base URL") },
            placeholder = { Text("https://integrate.api.nvidia.com/v1", color = TextTertiary) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = apiKeyDraft,
            onValueChange = {
                apiKeyDraft = it
                onApiKeyChange(it)
            },
            label = { Text("API Key") },
            placeholder = { Text(config.provider.keyHint, color = TextTertiary) },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showKey = !showKey }) {
                    Icon(
                        imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showKey) "Hide key" else "Show key",
                        tint = TextSecondary
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = modelDraft,
            onValueChange = {
                modelDraft = it
                onModelChange(it)
            },
            label = { Text("Model ID") },
            placeholder = { Text(config.provider.defaultModel.ifBlank { "Enter model ID" }, color = TextTertiary) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        if (config.provider.suggestedModels.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(config.provider.suggestedModels) { suggestion ->
                    val selected = config.model == suggestion
                    FilterChip(
                        selected = selected,
                        onClick = {
                            modelDraft = suggestion
                            onModelChange(suggestion)
                        },
                        label = {
                            Text(
                                text = suggestion.substringAfterLast('/'),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AuroraTealContainer,
                            selectedLabelColor = AuroraTeal,
                            containerColor = SurfaceElevated,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
        }

        Text(
            text = "Response Language",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AiConfig.supportedLanguages) { lang ->
                val selected = config.language == lang
                FilterChip(
                    selected = selected,
                    onClick = { onLanguageChange(lang) },
                    label = { Text(lang, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AuroraTealContainer,
                        selectedLabelColor = AuroraTeal,
                        containerColor = SurfaceElevated,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onTestConnection,
                enabled = !isTesting && config.isConfigured,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuroraTeal,
                    contentColor = TextOnAccent
                )
            ) {
                if (isTesting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = TextOnAccent,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.NetworkCheck,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isTesting) "Testing…" else "Test Connection")
            }

            if (config.apiKey.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        apiKeyDraft = ""
                        onClearKey()
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Remove Key", color = SoftCoral)
                }
            }
        }

        testResult?.let { result ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (result.success) AuroraTealContainer else SoftCoralContainer
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = if (result.success) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = if (result.success) AuroraTeal else SoftCoral,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = result.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }

        Text(
            text = "Your API key is stored locally on this device and sent only via HTTPS to your chosen endpoint. Only text/location metadata is shared — never Street View imagery.",
            style = MaterialTheme.typography.bodySmall,
            color = TextTertiary
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = AuroraTeal,
            modifier = Modifier.padding(start = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(SurfaceObsidian)
                .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
        ) {
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(AuroraTealContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AuroraTeal,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextOnAccent,
                checkedTrackColor = AuroraTeal,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color.White.copy(alpha = 0.1f),
                uncheckedBorderColor = GlassBorder
            )
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    iconBg: Color,
    trailingChevron: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        if (trailingChevron) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = TextTertiary
            )
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(AuroraTealContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AuroraTeal,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 68.dp, end = 16.dp),
        color = HairlineDivider
    )
}
