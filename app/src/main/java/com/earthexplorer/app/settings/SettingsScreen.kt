package com.earthexplorer.app.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.earthexplorer.app.storage.BackupCodec
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.unit.dp
import com.earthexplorer.app.BuildConfig
import com.earthexplorer.app.R
import com.earthexplorer.app.domain.model.AiConfig
import com.earthexplorer.app.domain.model.AiProviderPreset
import com.earthexplorer.app.domain.model.AiTestResult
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val aiConfig by viewModel.aiConfig.collectAsStateWithLifecycle()
    val isTestingAi by viewModel.isTestingAi.collectAsStateWithLifecycle()
    val aiTestResult by viewModel.aiTestResult.collectAsStateWithLifecycle()
    val isFetchingModels by viewModel.isFetchingModels.collectAsStateWithLifecycle()
    val fetchedModels by viewModel.fetchedModels.collectAsStateWithLifecycle()
    val modelsFetchError by viewModel.modelsFetchError.collectAsStateWithLifecycle()

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = viewModel.buildBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(StandardCharsets.UTF_8))
                    } ?: error("Could not open destination file.")
                }
            }.onSuccess {
                viewModel.notifyMessage("Backup exported (API keys excluded)")
            }.onFailure { err ->
                viewModel.notifyMessage(err.message ?: "Backup export failed.")
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val read = input.read(buf)
                            if (read == -1) break
                            total += read
                            if (total > BackupCodec.MAX_BACKUP_BYTES) {
                                error("Backup file exceeds the 2 MB limit.")
                            }
                            out.write(buf, 0, read)
                        }
                        out.toString(StandardCharsets.UTF_8.name())
                    } ?: error("Could not open backup file.")
                }
            }
            readResult.onSuccess { raw ->
                viewModel.importBackupJson(raw)
            }.onFailure { err ->
                viewModel.notifyMessage(err.message ?: "Could not read backup file.")
            }
        }
    }

    var confirmClearBrowsing by remember { mutableStateOf(false) }
    var confirmClearHistory by remember { mutableStateOf(false) }
    var confirmClearFavorites by remember { mutableStateOf(false) }
    var showModelPicker by remember { mutableStateOf(false) }

    LaunchedEffect(fetchedModels) {
        if (fetchedModels.isNotEmpty()) {
            showModelPicker = true
        }
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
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
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                bottom = 112.dp + navBarBottom
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                SettingsGroup(title = "AI Guide (OpenAI-Compatible API)") {
                    ToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Enable AI Location Guide",
                        subtitle = if (aiConfig.isConfigured) {
                            "${aiConfig.provider.displayName} · Ready"
                        } else {
                            "Explain location, culture & metadata using your API key"
                        },
                        checked = aiConfig.enabled,
                        onCheckedChange = viewModel::setAiEnabled
                    )
                    if (aiConfig.enabled) {
                        GroupDivider()
                        AiConfigPanel(
                            config = aiConfig,
                            resolvedEndpoint = viewModel.previewResolvedEndpoint(aiConfig.baseUrl),
                            isTesting = isTestingAi,
                            testResult = aiTestResult,
                            isFetchingModels = isFetchingModels,
                            fetchedModelCount = fetchedModels.size,
                            modelsFetchError = modelsFetchError,
                            onSelectPreset = viewModel::selectAiPreset,
                            onBaseUrlChange = viewModel::setAiBaseUrl,
                            onApiKeyChange = viewModel::setAiApiKey,
                            onModelChange = viewModel::setAiModel,
                            onLanguageChange = viewModel::setAiLanguage,
                            onClearKey = viewModel::clearAiApiKey,
                            onTestConnection = viewModel::testAiConnection,
                            onFetchModels = {
                                if (fetchedModels.isNotEmpty()) {
                                    showModelPicker = true
                                } else {
                                    viewModel.fetchAiModels()
                                }
                            },
                            onRefreshModels = viewModel::fetchAiModels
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
                        icon = Icons.Rounded.FileUpload,
                        title = "Export Backup (JSON)",
                        subtitle = "Save favorites & history to a file (excludes API keys)",
                        iconTint = AuroraTeal,
                        iconBg = AuroraTealContainer,
                        onClick = {
                            exportBackupLauncher.launch("earth-explorer-backup.json")
                        }
                    )
                    GroupDivider()
                    ActionRow(
                        icon = Icons.Rounded.FileDownload,
                        title = "Import Backup (JSON)",
                        subtitle = "Restore favorites & history from a saved backup",
                        iconTint = AuroraTeal,
                        iconBg = AuroraTealContainer,
                        onClick = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                        }
                    )
                    GroupDivider()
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

    if (showModelPicker && fetchedModels.isNotEmpty()) {
        ModelPickerDialog(
            models = fetchedModels,
            selectedModel = aiConfig.model,
            onSelect = { modelId ->
                viewModel.setAiModel(modelId)
                showModelPicker = false
            },
            onRefresh = {
                showModelPicker = false
                viewModel.fetchAiModels()
            },
            onDismiss = { showModelPicker = false }
        )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiConfigPanel(
    config: AiConfig,
    resolvedEndpoint: String?,
    isTesting: Boolean,
    testResult: AiTestResult?,
    isFetchingModels: Boolean,
    fetchedModelCount: Int,
    modelsFetchError: String?,
    onSelectPreset: (AiProviderPreset) -> Unit,
    onBaseUrlChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onClearKey: () -> Unit,
    onTestConnection: () -> Unit,
    onFetchModels: () -> Unit,
    onRefreshModels: () -> Unit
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
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AiProviderPreset.entries.forEach { preset ->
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
                    ),
                    modifier = Modifier.testTag("preset_${preset.id}")
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_base_url_input")
            )
            Text(
                text = if (resolvedEndpoint != null) {
                    "POST $resolvedEndpoint"
                } else {
                    "Enter a valid https:// base URL (e.g. https://integrate.api.nvidia.com/v1)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (resolvedEndpoint != null) TextTertiary else SoftCoral,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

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
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_api_key_input")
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
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_model_input")
        )

        // Fetch live models row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onFetchModels,
                enabled = !isFetchingModels && config.canFetchModels,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fetch_models_button")
            ) {
                if (isFetchingModels) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = AuroraTeal,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        tint = AuroraTeal,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        isFetchingModels -> "Loading models…"
                        fetchedModelCount > 0 -> "Browse $fetchedModelCount Models"
                        else -> "Fetch Live Models"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
            if (fetchedModelCount > 0 && !isFetchingModels) {
                TextButton(
                    onClick = onRefreshModels,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Refresh", color = AuroraTeal, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        modelsFetchError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = SoftCoral,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (config.provider.suggestedModels.isNotEmpty()) {
            Text(
                text = "Suggested Models",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                config.provider.suggestedModels.forEach { suggestion ->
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
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                            selectedBorderColor = AuroraTeal.copy(alpha = 0.55f)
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
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AiConfig.supportedLanguages.forEach { lang ->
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
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("test_ai_connection_button")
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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("remove_ai_key_button")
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
                    .border(
                        1.dp,
                        if (result.success) AuroraTeal.copy(alpha = 0.35f) else SoftCoral.copy(alpha = 0.35f),
                        RoundedCornerShape(12.dp)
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
            text = "Reasoning models (Nemotron, DeepSeek, o-series) are supported automatically. Your API key is encrypted on this device with the Android Keystore, excluded from backups, and never logged.",
            style = MaterialTheme.typography.bodySmall,
            color = TextTertiary
        )
    }
}

@Composable
private fun ModelPickerDialog(
    models: List<String>,
    selectedModel: String,
    onSelect: (String) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(models, query) {
        val q = query.trim()
        if (q.isEmpty()) models else models.filter { it.contains(q, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceObsidian,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select Model (${models.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = TextSecondary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter models…", color = TextTertiary) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AuroraTeal,
                        unfocusedBorderColor = GlassBorder,
                        focusedContainerColor = SurfaceElevated,
                        unfocusedContainerColor = SurfaceElevated
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it }) { modelId ->
                        val isSelected = modelId == selectedModel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) AuroraTealContainer else SurfaceElevated)
                                .border(
                                    1.dp,
                                    if (isSelected) AuroraTeal.copy(alpha = 0.55f) else GlassBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelect(modelId) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = modelId,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) AuroraTeal else TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = AuroraTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        },
        dismissButton = {
            TextButton(onClick = onRefresh) {
                Text("Refresh List", color = AuroraTeal)
            }
        }
    )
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
