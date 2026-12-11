package com.audioforge.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.audioforge.app.data.AudioFileItem
import com.audioforge.app.ui.MainViewModel
import com.audioforge.app.ui.components.UiErrorCard
import com.audioforge.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FormatFilters = listOf("ALL", "MP3", "M4A", "WAV")

@Composable
fun LibraryScreen(viewModel: MainViewModel) {
    val files by viewModel.libraryFiles.collectAsState()
    val playingUri by viewModel.playerManager.playingUri.collectAsState()
    val isPlaying by viewModel.playerManager.isPlaying.collectAsState()
    val positionMs by viewModel.playerManager.positionMs.collectAsState()
    val durationMs by viewModel.playerManager.durationMs.collectAsState()
    val libraryError by viewModel.libraryError.collectAsState()
    val playbackError by viewModel.playerManager.playbackError.collectAsState()
    val activeError = playbackError ?: libraryError

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }

    val filteredFiles = remember(files, searchQuery, selectedFilter) {
        files.filter { item ->
            val matchesFormat = selectedFilter == "ALL" || item.format.equals(selectedFilter, ignoreCase = true)
            val matchesQuery = searchQuery.isBlank() || item.displayName.contains(searchQuery.trim(), ignoreCase = true)
            matchesFormat && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Audio Library",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimaryWhite
                )
                Text(
                    text = "${filteredFiles.size} of ${files.size} track${if (files.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondaryMuted
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = { viewModel.refreshLibrary() },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = NavyCardSurface,
                        contentColor = TextPrimaryWhite
                    )
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Library")
                }

                OutlinedButton(
                    onClick = { viewModel.openAudioFolder() },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = NavyCardSurface,
                        contentColor = TextPrimaryWhite
                    )
                ) {
                    Icon(
                        Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Folder")
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            placeholder = { Text("Search tracks...", color = TextSecondaryMuted) },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondaryMuted)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search", tint = TextSecondaryMuted)
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = NavyCardSurface,
                unfocusedContainerColor = NavyCardSurface,
                focusedBorderColor = EmeraldAccent,
                unfocusedBorderColor = BorderSubtle,
                focusedTextColor = TextPrimaryWhite,
                unfocusedTextColor = TextPrimaryWhite
            )
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(FormatFilters) { filter ->
                val isSelected = selectedFilter == filter
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedFilter = filter },
                    label = {
                        Text(
                            text = if (filter == "ALL") "All" else filter,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = NavyCardSurface,
                        labelColor = TextSecondaryMuted,
                        selectedContainerColor = EmeraldDarkContainer,
                        selectedLabelColor = EmeraldAccent
                    )
                )
            }
        }

        activeError?.let { err ->
            UiErrorCard(
                title = "Library / Playback Error",
                message = err,
                onDismiss = { viewModel.clearLibraryError() }
            )
        }

        if (filteredFiles.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = NavyCardSurface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = if (files.isEmpty()) "No extracted audio yet" else "No matching tracks",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimaryWhite
                    )
                    Text(
                        text = if (files.isEmpty()) {
                            "Extracted files saved to Downloads/Audio will appear here."
                        } else {
                            "Try clearing your search query or switching the format filter."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryMuted
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredFiles, key = { it.uri.toString() }) { item ->
                    val isSelectedTrack = playingUri == item.uri
                    val isTrackPlaying = isSelectedTrack && isPlaying
                    AudioTrackCard(
                        item = item,
                        isSelected = isSelectedTrack,
                        isPlaying = isTrackPlaying,
                        positionMs = if (isSelectedTrack) positionMs else 0L,
                        durationMs = if (isSelectedTrack) durationMs else 0L,
                        onPlayPause = { viewModel.playerManager.togglePlayPause(item.uri) },
                        onSeek = { targetMs -> viewModel.playerManager.seekTo(targetMs) },
                        onShare = { viewModel.shareAudioFile(item) },
                        onDelete = { viewModel.deleteAudioFile(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioTrackCard(
    item: AudioFileItem,
    isSelected: Boolean,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCardSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) EmeraldAccent else BorderSubtle
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledIconButton(
                    onClick = onPlayPause,
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isPlaying) EmeraldAccent else EmeraldDarkContainer,
                        contentColor = if (isPlaying) Color.White else EmeraldAccent
                    )
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play"
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimaryWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = NavyElevatedSurface,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = item.format.uppercase(),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = formatFileSize(item.sizeBytes),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondaryMuted
                        )
                        Text(
                            text = formatDate(item.dateAddedSec),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondaryMuted
                        )
                    }
                }

                IconButton(onClick = onShare) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = "Share",
                        tint = TextSecondaryMuted
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete",
                        tint = ErrorRed
                    )
                }
            }

            if (isSelected) {
                val safeDuration = durationMs.coerceAtLeast(1L)
                val fraction = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                Slider(
                    value = fraction,
                    onValueChange = { newFraction ->
                        onSeek((newFraction * safeDuration).toLong())
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldAccent,
                        activeTrackColor = EmeraldAccent,
                        inactiveTrackColor = NavyElevatedSurface
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(positionMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryMuted
                    )
                    Text(
                        text = if (durationMs > 0L) formatDuration(durationMs) else "--:--",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryMuted
                    )
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
    else String.format(Locale.US, "%d KB", bytes / 1024L)
}

private fun formatDate(epochSec: Long): String {
    if (epochSec <= 0L) return ""
    val sdf = SimpleDateFormat("MMM d", Locale.US)
    return sdf.format(Date(epochSec * 1000L))
}