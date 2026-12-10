package com.audioforge.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.audioforge.app.BuildConfig
import com.audioforge.app.data.AudioFormat
import com.audioforge.app.data.AudioQuality
import com.audioforge.app.ui.MainViewModel
import com.audioforge.app.ui.theme.*

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val defaultFormat by viewModel.defaultFormat.collectAsState()
    val defaultQuality by viewModel.defaultQuality.collectAsState()
    val updateStatus by viewModel.ytDlpUpdateStatus.collectAsState()
    val isUpdating = updateStatus?.startsWith("Updating") == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, color = TextPrimaryWhite)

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
                    "Default Audio Format",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryWhite
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudioFormat.entries.forEach { format ->
                        FilterChip(
                            selected = defaultFormat == format,
                            onClick = { viewModel.setDefaultFormat(format) },
                            label = { Text(format.label, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldAccent,
                                selectedLabelColor = Color.White,
                                containerColor = NavyElevatedSurface,
                                labelColor = TextPrimaryWhite
                            )
                        )
                    }
                }

                HorizontalDivider(color = BorderSubtle)

                Text(
                    "Default MP3 Quality",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryWhite
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudioQuality.entries.forEach { quality ->
                        FilterChip(
                            selected = defaultQuality == quality,
                            onClick = { viewModel.setDefaultQuality(quality) },
                            label = { Text(quality.label, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldAccent,
                                selectedLabelColor = Color.White,
                                containerColor = NavyElevatedSurface,
                                labelColor = TextPrimaryWhite
                            )
                        )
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Extraction Engine (yt-dlp)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryWhite
                )
                Text(
                    "Update yt-dlp on device to adapt to source platform changes without rebuilding the APK.",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondaryMuted
                )
                OutlinedButton(
                    onClick = { viewModel.updateYtDlpEngine() },
                    enabled = !isUpdating,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldAccent)
                ) {
                    Icon(
                        Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isUpdating) "Updating yt-dlp..." else "Update yt-dlp Engine",
                        color = EmeraldAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                updateStatus?.let { status ->
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (status.startsWith("Update failed")) ErrorRed else EmeraldAccent
                    )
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
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Storage Location",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryWhite
                )
                Text(
                    "Internal Storage / Download / Audio",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmeraldAccent,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "Files are saved via Android MediaStore so they remain accessible even if the app is uninstalled.",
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "About AudioForge",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryWhite
                )
                Text(
                    "Version ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldAccent
                )
                Text(
                    "Powered by yt-dlp and FFmpeg. All processing runs locally on your Android device with no external servers or account logins.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryMuted
                )
                HorizontalDivider(color = BorderSubtle)
                Text(
                    "Copyright & Usage Notice",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryWhite
                )
                Text(
                    "Only extract audio from content you own or have explicit permission to download. You are solely responsible for complying with applicable copyright laws and YouTube's Terms of Service.",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondaryMuted
                )
            }
        }
    }
}