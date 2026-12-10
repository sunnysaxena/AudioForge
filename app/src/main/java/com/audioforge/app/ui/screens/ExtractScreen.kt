package com.audioforge.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
    val urlInput by viewModel.urlInput.collectAsState()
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
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EmeraldDarkContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = EmeraldAccent
                )
            }
            Column {
                Text(
                    text = "AudioForge",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimaryWhite
                )
                Text(
                    text = "Local Android Audio Extractor",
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
                    value = urlInput,
                    onValueChange = { viewModel.updateUrl(it) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    placeholder = {
                        Text(
                            "https://youtube.com/watch?v=...",
                            color = TextSecondaryMuted
                        )
                    },
                    trailingIcon = {
                        if (urlInput.isNotEmpty()) {
                            IconButton(onClick = { viewModel.clearUrl() }) {
                                Icon(
                                    Icons.Rounded.Clear,
                                    contentDescription = "Clear URL",
                                    tint = TextSecondaryMuted
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimaryWhite,
                        unfocusedTextColor = TextPrimaryWhite,
                        focusedContainerColor = NavyCardSurface,
                        unfocusedContainerColor = NavyElevatedSurface,
                        focusedBorderColor = EmeraldAccent,
                        unfocusedBorderColor = BorderSubtle,
                        cursorColor = EmeraldAccent
                    )
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboardManager.getText()?.text?.let { viewModel.updateUrl(it) }
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = TextPrimaryWhite
                        )
                    ) {
                        Icon(
                            Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = EmeraldAccent
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Paste URL")
                    }

                    if (urlInput.isNotEmpty()) {
                        TextButton(
                            onClick = { viewModel.clearUrl() },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = TextSecondaryMuted
                            )
                        ) {
                            Text("Clear")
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
                Text(
                    text = "Output Format",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryWhite
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudioFormat.entries.forEach { format ->
                        FilterChip(
                            selected = selectedFormat == format,
                            onClick = { viewModel.selectFormat(format) },
                            label = { Text(format.label, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldAccent,
                                selectedLabelColor = Color.White,
                                containerColor = NavyElevatedSurface,
                                labelColor = TextPrimaryWhite
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedFormat == format,
                                borderColor = BorderSubtle,
                                selectedBorderColor = EmeraldAccent
                            )
                        )
                    }
                }

                if (selectedFormat == AudioFormat.MP3) {
                    HorizontalDivider(color = BorderSubtle)
                    Text(
                        text = "MP3 Bitrate",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimaryWhite
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AudioQuality.entries.forEach { quality ->
                            FilterChip(
                                selected = selectedQuality == quality,
                                onClick = { viewModel.selectQuality(quality) },
                                label = { Text(quality.label, fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldAccent,
                                    selectedLabelColor = Color.White,
                                    containerColor = NavyElevatedSurface,
                                    labelColor = TextPrimaryWhite
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selectedQuality == quality,
                                    borderColor = BorderSubtle,
                                    selectedBorderColor = EmeraldAccent
                                )
                            )
                        }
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
                contentColor = Color.White,
                disabledContainerColor = BorderSubtle,
                disabledContentColor = TextSecondaryMuted
            )
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (state.isRunning) "Extracting..." else "Extract Audio",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (state.isRunning) {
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
                        if (!state.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = state.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NavyElevatedSurface)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.videoTitle.ifBlank { "Fetching video details..." },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.statusText,
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldAccent
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { state.progress.coerceIn(0f, 1f) },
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
                        border = BorderStroke(1.dp, ErrorRed),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ErrorRed.copy(alpha = 0.08f),
                            contentColor = ErrorRed
                        )
                    ) {
                        Text("Cancel Extraction", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        state.errorMessage?.let { err ->
            Card(
                colors = CardDefaults.cardColors(containerColor = ErrorRed.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ErrorRed)
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ErrorRed
                    )
                }
            }
        }

        state.completedFileName?.let { fileName ->
            Card(
                colors = CardDefaults.cardColors(containerColor = EmeraldDarkContainer),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldAccent)
                    Column {
                        Text(
                            text = "Saved to Downloads/Audio",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimaryWhite
                        )
                        Text(
                            text = fileName,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondaryMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}