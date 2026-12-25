package com.earthexplorer.app.ai

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.earthexplorer.app.data.CountryCatalog
import com.earthexplorer.app.domain.model.AiChatMessage
import com.earthexplorer.app.domain.model.AiConfig
import com.earthexplorer.app.domain.model.AiGuideUiStatus
import com.earthexplorer.app.domain.model.ViewMetadata
import com.earthexplorer.app.ui.theme.AuroraTeal
import com.earthexplorer.app.ui.theme.AuroraTealContainer
import com.earthexplorer.app.ui.theme.AuroraTealDeep
import com.earthexplorer.app.ui.theme.GlassBorder
import com.earthexplorer.app.ui.theme.HorizonAmber
import com.earthexplorer.app.ui.theme.HorizonAmberContainer
import com.earthexplorer.app.ui.theme.SoftCoral
import com.earthexplorer.app.ui.theme.SoftCoralContainer
import com.earthexplorer.app.ui.theme.SurfaceElevated
import com.earthexplorer.app.ui.theme.SurfaceObsidian
import com.earthexplorer.app.ui.theme.TextOnAccent
import com.earthexplorer.app.ui.theme.TextPrimary
import com.earthexplorer.app.ui.theme.TextSecondary
import com.earthexplorer.app.ui.theme.TextTertiary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiGuideSheet(
    config: AiConfig,
    metadata: ViewMetadata,
    status: AiGuideUiStatus,
    followUps: List<AiChatMessage>,
    isAskingFollowUp: Boolean,
    onDismiss: () -> Unit,
    onRegenerate: () -> Unit,
    onAskFollowUp: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onCopied: () -> Unit,
    onErrorNotice: (String) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var followUpText by remember { mutableStateOf("") }

    val openInMaps: (() -> Unit)? = if (!metadata.isStealth && (metadata.hasCoordinates || metadata.address.isNotBlank())) {
        {
            val query = if (metadata.hasCoordinates) {
                "${metadata.latitude},${metadata.longitude}"
            } else {
                metadata.address
            }
            val uri = Uri.parse(
                "https://www.google.com/maps/search/?api=1&query=${Uri.encode(query)}"
            )
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            }.onFailure {
                onErrorNotice("No maps app available to open this location.")
            }
        }
    } else {
        null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceObsidian,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    Brush.linearGradient(listOf(AuroraTeal, AuroraTealDeep)),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = TextOnAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI Location Guide",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (config.isConfigured) {
                                    "${config.provider.displayName} · ${config.model}"
                                } else {
                                    "OpenAI-compatible API"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row {
                        if (status is AiGuideUiStatus.Success) {
                            IconButton(
                                onClick = {
                                    val shareBody = buildString {
                                        append(metadata.displayPlace)
                                        append("\n\n")
                                        append(status.response.content)
                                        if (metadata.effectiveUrl.isNotBlank()) {
                                            append("\n\n")
                                            append(metadata.effectiveUrl)
                                        }
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, metadata.displayPlace)
                                        putExtra(Intent.EXTRA_TEXT, shareBody)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(intent, "Share location guide"))
                                    }.onFailure {
                                        onErrorNotice("Unable to open share sheet.")
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share explanation",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(status.response.content))
                                    onCopied()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy explanation",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(onClick = onRegenerate) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Regenerate",
                                    tint = AuroraTeal,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                onDismiss()
                                onOpenSettings()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "AI settings",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Real extracted metadata card
            item {
                MetadataSummaryCard(
                    metadata = metadata,
                    onOpenInMaps = openInMaps,
                    onCopyCoordinates = { coords ->
                        clipboard.setText(AnnotatedString(coords))
                        onErrorNotice("Coordinates copied: $coords")
                    }
                )
            }

            // Main status content
            item {
                when (status) {
                    AiGuideUiStatus.Idle, AiGuideUiStatus.ReadingMetadata -> {
                        LoadingStateCard("Inspecting Street View metadata…")
                    }

                    AiGuideUiStatus.Generating -> {
                        LoadingStateCard("Exploring location, culture & metadata with AI…")
                    }

                    AiGuideUiStatus.NeedsConfiguration -> {
                        NeedsConfigCard(
                            onOpenSettings = {
                                onDismiss()
                                onOpenSettings()
                            }
                        )
                    }

                    is AiGuideUiStatus.Error -> {
                        AiErrorCard(
                            message = status.message,
                            onRetry = onRegenerate,
                            onOpenSettings = {
                                onDismiss()
                                onOpenSettings()
                            }
                        )
                    }

                    is AiGuideUiStatus.Success -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(SurfaceElevated)
                                .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MarkdownLiteContent(text = status.response.content)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Generated in ${status.response.latencyMs} ms · ${status.response.modelUsed} · Metadata only (no imagery sent)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary
                            )
                        }
                    }
                }
            }

            // Follow-up conversation
            if (followUps.isNotEmpty()) {
                items(followUps) { msg ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(if (msg.isUser) 0.85f else 1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (msg.isUser) AuroraTealContainer else SurfaceElevated
                                )
                                .border(
                                    1.dp,
                                    if (msg.isUser) AuroraTeal.copy(alpha = 0.4f) else GlassBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(12.dp)
                        ) {
                            if (msg.isUser) {
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AuroraTeal
                                )
                            } else {
                                MarkdownLiteContent(text = msg.content)
                            }
                        }
                    }
                }
            }

            if (isAskingFollowUp) {
                item {
                    LoadingStateCard("Thinking…")
                }
            }

            // Quick follow-up chips + input box when initial explanation succeeded
            if (status is AiGuideUiStatus.Success) {
                if (followUps.isEmpty() && !isAskingFollowUp) {
                    item {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "Local food & cafés" to "What traditional food, dishes, or café culture is this area known for?",
                                "History" to "Share a brief, fascinating history of this place.",
                                "Best season" to "When is the best time of year to visit and what is the typical climate?",
                                "Nearby gems" to "What notable landmarks or natural spots are nearby?"
                            ).forEach { (chipLabel, prompt) ->
                                AssistChip(
                                    onClick = { onAskFollowUp(prompt) },
                                    label = {
                                        Text(
                                            text = chipLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = SurfaceElevated
                                    ),
                                    border = AssistChipDefaults.assistChipBorder(
                                        enabled = true,
                                        borderColor = GlassBorder
                                    )
                                )
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = followUpText,
                            onValueChange = { followUpText = it },
                            placeholder = {
                                Text("Ask about food, history, climate…", color = TextTertiary)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AuroraTeal,
                                unfocusedBorderColor = GlassBorder,
                                focusedContainerColor = SurfaceElevated,
                                unfocusedContainerColor = SurfaceElevated
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (followUpText.isNotBlank() && !isAskingFollowUp) AuroraTeal
                                    else SurfaceElevated
                                )
                                .border(1.dp, GlassBorder, CircleShape)
                                .clickable(enabled = followUpText.isNotBlank() && !isAskingFollowUp) {
                                    val q = followUpText.trim()
                                    followUpText = ""
                                    onAskFollowUp(q)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send question",
                                tint = if (followUpText.isNotBlank() && !isAskingFollowUp) TextOnAccent else TextTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(22.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetadataSummaryCard(
    metadata: ViewMetadata,
    onOpenInMaps: (() -> Unit)?,
    onCopyCoordinates: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceElevated.copy(alpha = 0.85f))
            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = AuroraTeal,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (metadata.isStealth) "Stealth mode active" else metadata.displayPlace,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 2
                )
            }
            if (onOpenInMaps != null) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenInMaps)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = "Open in Maps",
                        tint = AuroraTeal,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Maps",
                        style = MaterialTheme.typography.labelMedium,
                        color = AuroraTeal
                    )
                }
            }
        }

        AnimatedVisibility(visible = metadata.isStealth) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = HorizonAmber,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Disable Stealth in Discover to share address & coordinates with AI.",
                    style = MaterialTheme.typography.bodySmall,
                    color = HorizonAmber
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetadataBadge(
                icon = Icons.Rounded.CalendarToday,
                label = metadata.captureDate.ifBlank { "Capture date: N/A" },
                highlight = metadata.captureDate.isNotBlank()
            )
            metadata.formattedCoordinates?.let { coords ->
                MetadataBadge(
                    icon = Icons.Rounded.MyLocation,
                    label = coords,
                    highlight = true,
                    onClick = { onCopyCoordinates(coords) }
                )
            }
            if (metadata.heading != null || metadata.pitch != null) {
                val h = metadata.heading?.let { "%.0f°".format(java.util.Locale.US, it) } ?: "–"
                val p = metadata.pitch?.let { "%.0f°".format(java.util.Locale.US, it) } ?: "–"
                MetadataBadge(
                    icon = Icons.Rounded.CameraAlt,
                    label = "POV $h / $p",
                    highlight = false
                )
            }
            if (metadata.copyright.isNotBlank()) {
                MetadataBadge(
                    icon = Icons.Rounded.Copyright,
                    label = metadata.copyright,
                    highlight = false
                )
            }
            if (metadata.isViewOfTheDay) {
                val label = buildString {
                    append("View of the Day")
                    if (metadata.viewOfTheDayDate.isNotBlank()) append(" · ${metadata.viewOfTheDayDate}")
                    if (metadata.discoveredBy.isNotBlank()) append(" · by ${metadata.discoveredBy}")
                }
                MetadataBadge(
                    icon = Icons.Rounded.Star,
                    label = label,
                    highlight = true
                )
            }
            metadata.activeCountries.singleOrNull()?.let { code ->
                CountryCatalog.findByCode(code)?.let { country ->
                    MetadataBadge(
                        icon = Icons.Rounded.LocationOn,
                        label = "${CountryCatalog.flagEmoji(code)} ${country.name}",
                        highlight = false
                    )
                }
            }
        }
    }
}

@Composable
private fun MetadataBadge(
    icon: ImageVector,
    label: String,
    highlight: Boolean,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlight) AuroraTealContainer else SurfaceObsidian)
            .border(
                1.dp,
                if (highlight) AuroraTeal.copy(alpha = 0.35f) else GlassBorder,
                RoundedCornerShape(10.dp)
            )
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlight) AuroraTeal else TextTertiary,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) TextPrimary else TextSecondary
        )
    }
}

@Composable
private fun LoadingStateCard(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceElevated)
            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = AuroraTeal,
            strokeWidth = 2.4.dp
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

@Composable
private fun NeedsConfigCard(onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(HorizonAmberContainer.copy(alpha = 0.45f))
            .border(1.dp, HorizonAmber.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Connect an OpenAI-compatible AI API",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )
        Text(
            text = "Add your NVIDIA NIM, OpenAI, OpenRouter, Groq, or custom HTTPS endpoint and API key in Settings to unlock cultural & geographic guides for every view.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Button(
            onClick = onOpenSettings,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AuroraTeal,
                contentColor = TextOnAccent
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Configure AI in Settings", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun AiErrorCard(
    message: String,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SoftCoralContainer.copy(alpha = 0.65f))
            .border(1.dp, SoftCoral.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = SoftCoral,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Could not generate explanation",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuroraTeal,
                    contentColor = TextOnAccent
                )
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry")
            }
            OutlinedButton(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("AI Settings")
            }
        }
    }
}

@Composable
private fun MarkdownLiteContent(text: String) {
    val lines = remember(text) { text.lines() }
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        lines.forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.isEmpty() -> Spacer(modifier = Modifier.height(3.dp))
                line.startsWith("### ") -> Text(
                    text = line.removePrefix("### ").trim(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = AuroraTeal,
                    modifier = Modifier.padding(top = 6.dp)
                )
                line.startsWith("## ") -> Text(
                    text = line.removePrefix("## ").trim(),
                    style = MaterialTheme.typography.titleMedium,
                    color = AuroraTeal,
                    modifier = Modifier.padding(top = 8.dp)
                )
                line.startsWith("# ") -> Text(
                    text = line.removePrefix("# ").trim(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 6.dp)
                )
                line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("•", color = AuroraTeal, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = parseInlineBold(line.drop(2).trim()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                else -> Text(
                    text = parseInlineBold(line),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        }
    }
}

private fun parseInlineBold(input: String): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    while (cursor < input.length) {
        val start = input.indexOf("**", cursor)
        if (start == -1) {
            append(input.substring(cursor))
            break
        }
        val end = input.indexOf("**", start + 2)
        if (end == -1) {
            append(input.substring(cursor))
            break
        }
        append(input.substring(cursor, start))
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = TextPrimary)) {
            append(input.substring(start + 2, end))
        }
        cursor = end + 2
    }
}
