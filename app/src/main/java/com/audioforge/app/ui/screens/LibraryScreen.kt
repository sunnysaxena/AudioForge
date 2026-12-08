package com.audioforge.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.audioforge.app.data.AudioFileItem
import com.audioforge.app.ui.MainViewModel
import com.audioforge.app.ui.theme.*
import java.util.Locale

@Composable
fun LibraryScreen(viewModel: MainViewModel) {
    val files by viewModel.libraryFiles.collectAsState()
    val playingUri by viewModel.playerManager.playingUri.collectAsState()
    val isPlaying by viewModel.playerManager.isPlaying.collectAsState()
    var itemToDelete by remember { mutableStateOf<AudioFileItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Audio Library",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimaryWhite
                )
                Text(
                    "Downloads/Audio",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondaryMuted
                )
            }
            FilledTonalIconButton(
                onClick = { viewModel.openAudioFolder() },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = NavyElevatedSurface
                )
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "Open Folder", tint = EmeraldAccent)
            }
        }

        if (files.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = TextSecondaryMuted,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        "No extracted audio yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimaryWhite
                    )
                    Text(
                        "Extracted files will appear here automatically.",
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
                items(files, key = { it.id }) { item ->
                    val isThisPlaying = playingUri == item.uri && isPlaying
                    AudioItemCard(
                        item = item,
                        isPlaying = isThisPlaying,
                        onPlayPause = { viewModel.playerManager.togglePlayPause(item.uri) },
                        onShare = { viewModel.shareAudioFile(item) },
                        onDelete = { itemToDelete = item }
                    )
                }
            }
        }
    }

    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            containerColor = NavyCardSurface,
            title = { Text("Delete Audio File?", color = TextPrimaryWhite) },
            text = {
                Text(
                    "Remove \"${target.displayName}\" permanently?",
                    color = TextSecondaryMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAudioFile(target)
                    itemToDelete = null
                }) {
                    Text("Delete", color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancel", color = TextPrimaryWhite)
                }
            }
        )
    }
}

@Composable
private fun AudioItemCard(
    item: AudioFileItem,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCardSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isPlaying) EmeraldAccent else BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilledIconButton(
                onClick = onPlayPause,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = EmeraldAccent,
                    contentColor = NavyCharcoalBg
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
                Text(
                    text = "${item.format} â€¢ ${formatSize(item.sizeBytes)} â€¢ ${formatDuration(item.durationMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondaryMuted,
                    fontWeight = FontWeight.Medium
                )
            }

            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = TextPrimaryWhite)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = ErrorRed)
            }
        }
    }
}

private fun formatSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}

private fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "--:--"
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%d:%02d", min, sec)
}