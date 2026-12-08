package com.audioforge.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.audioforge.app.data.AudioFormat
import com.audioforge.app.data.AudioQuality
import com.audioforge.app.ui.MainViewModel
import com.audioforge.app.ui.theme.*

@Composable
fun ExtractScreen(viewModel: MainViewModel) {
    val url by viewModel.urlInput.collectAsState()
    val selectedFormat by viewModel.selectedFormat.collectAsState()
    val selectedQuality by viewModel.selectedQuality.collectAsState()
    val state by viewModel.extractionState.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EmeraldDarkContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Audiotrack,
                    contentDescription = null,
                    tint = EmeraldAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column {
                Text(
                    text = "AudioForge",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimaryWhite
                )
                Text(
                    text = "Standalone YouTube Audio Tool",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondaryMuted
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = NavyCardSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Video URL",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryWhite
                )

                OutlinedTextField(
                    value = url,
                    onValueChange = { viewModel.updateUrl(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text("https://youtube.com/watch?v=...", color = TextSecondaryMuted)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        if (url.isNotEmpty()) {
                            IconButton(onClick = { viewModel.clearUrl() }) {
                                Icon(
                                    Icons.Rounded.Clear,
                                    contentDescription = "Clear URL",
                                    tint = TextSecondaryMuted
                                )
                            }
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboardManager.getText()?.text?.let { viewModel.updateUrl(it) }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Icon(
                            Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Paste URL", color = TextPrimaryWhite)
                    }

                    if (url.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { viewModel.clearUrl() },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Text("Clear", color = TextSecondaryMuted)
                        }
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = NavyCardSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Audio Format", style = MaterialTheme.typography.titleMedium, color = TextPrimaryWhite)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AudioFormat.entries.forEach { format ->
                        FilterChip(
                            selected = selectedFormat == format,
                            onClick = { viewModel.selectFormat(format) },
                            label = {
                                Text(
                                    format.label,
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldAccent,
                                selectedLabelColor = NavyCharcoalBg,
                                containerColor = NavyElevatedSurface,
                                labelColor = TextPrimaryWhite
                            )
                        )
                    }
                }

                Text(
                    text = selectedFormat.description,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondaryMuted
                )

                AnimatedVisibility(visible = selectedFormat == AudioFormat.MP3) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider(color = BorderSubtle)
                        Text(
                            "MP3 Bitrate",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimaryWhite
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AudioQuality.entries.forEach { quality ->
                                FilterChip(
                                    selected = selectedQuality == quality,
                                    onClick = { viewModel.selectQuality(quality) },
                                    label = { Text(quality.label) },
                                    modifier = Modifier.weight(1f),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldAccent,
                                        selectedLabelColor = NavyCharcoalBg,
                                        containerColor = NavyElevatedSurface,
                                        labelColor = TextPrimaryWhite
                                    )
                                )
                            }
                        }
                        Text(
                            text = "Note: Selecting a higher bitrate applies during encoding and does not enhance original source audio quality.",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondaryMuted
                        )
                    }
                }
            }
        }

        Button(
            onClick = { viewModel.startExtraction() },
            enabled = !state.isRunning,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldAccent,
                contentColor = NavyCharcoalBg
            )
        ) {
            Text(
                text = if (state.isRunning) "Extracting..." else "Extract Audio",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        AnimatedVisibility(visible = state.isRunning) {
            Card(
                colors = CardDefaults.cardColors(containerColor = NavyCardSurface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!state.thumbnailUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = state.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.videoTitle.ifEmpty { "Connecting..." },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOf(state.statusText, state.fileSizeText)
                                    .filter { it.isNotEmpty() }
                                    .joinToString(" â€¢ "),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondaryMuted
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = EmeraldAccent,
                        trackColor = NavyElevatedSurface
                    )

                    OutlinedButton(
                        onClick = { viewModel.cancelExtraction() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ErrorRed)
                    ) {
                        Text("Cancel Extraction", color = ErrorRed)
                    }
                }
            }
        }

        state.errorMessage?.let { errorMsg ->
            Card(
                colors = CardDefaults.cardColors(containerColor = ErrorRed.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ErrorRed)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ErrorRed)
                    Text(errorMsg, color = TextPrimaryWhite, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        state.completedFileName?.let { fileName ->
            Card(
                colors = CardDefaults.cardColors(containerColor = EmeraldDarkContainer.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, EmeraldAccent)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldAccent)
                    Column {
                        Text("Saved to Downloads/Audio", color = EmeraldAccent, fontWeight = FontWeight.Bold)
                        Text(fileName, color = TextPrimaryWhite, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}