package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.model.AiEditPlan
import com.example.model.EditingStyle
import com.example.model.ExportFps
import com.example.model.ExportResolution
import com.example.model.LutPreset
import com.example.model.VideoMetadataInfo
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.formatFileSize
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.HairlineGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureGold
import com.example.ui.theme.WarmPewter
import com.example.viewmodel.EditorViewModel
import com.example.viewmodel.ExportUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    viewModel: EditorViewModel,
    video: VideoMetadataInfo?,
    plan: AiEditPlan?,
    selectedStyle: EditingStyle,
    selectedLut: LutPreset,
    exportState: ExportUiState,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var resolution by remember { mutableStateOf(ExportResolution.FHD_1080P) }
    var fps by remember { mutableStateOf(ExportFps.FPS_30) }
    var showFfmpeg by remember { mutableStateOf(false) }

    val keptCount = plan?.sceneCuts?.count { it.keep } ?: 1
    val ffmpegCommand = remember(plan, selectedStyle, selectedLut, resolution, fps) {
        if (plan != null) {
            viewModel.videoEngine.buildFfmpegFiltergraphCommand(
                plan = plan,
                style = selectedStyle,
                lutPreset = selectedLut,
                resolution = resolution,
                fps = fps
            )
        } else ""
    }

    Scaffold(
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianVoid,
                    titleContentColor = IvoryText
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("export_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = IvoryText
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Export Master MP4",
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText
                        )
                        Text(
                            text = "HARDWARE MEDIA3 TRANSFORMER • 720P–4K",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureGold
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Resolution Grid
                item {
                    StudioCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.HighQuality, contentDescription = null, tint = PureGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "EXPORT RESOLUTION",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureGold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ExportResolution.entries.forEach { res ->
                                val selected = res == resolution
                                FilterChip(
                                    selected = selected,
                                    onClick = { resolution = res },
                                    label = {
                                        Text(
                                            text = res.shortName,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PureGold.copy(alpha = 0.22f),
                                        selectedLabelColor = ChampagneGold
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("res_chip_${res.shortName.lowercase()}")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${resolution.label} • Target ${(resolution.bitrateBps / 1_000_000)} Mbps H.264/HEVC",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmPewter
                        )
                    }
                }

                // Frame Rate
                item {
                    StudioCard {
                        Text(
                            text = "FRAME RATE",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureGold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ExportFps.entries.forEach { f ->
                                val selected = f == fps
                                FilterChip(
                                    selected = selected,
                                    onClick = { fps = f },
                                    label = { Text(f.label, style = MaterialTheme.typography.labelLarge) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PureGold.copy(alpha = 0.22f),
                                        selectedLabelColor = ChampagneGold
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("fps_chip_${f.fps}")
                                )
                            }
                        }
                    }
                }

                // Render Pipeline Summary
                item {
                    StudioCard {
                        Text(
                            text = "RENDER PIPELINE SUMMARY",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureGold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SummaryRow("Source Clip", video?.displayName ?: "—")
                        SummaryRow("Editing Style", selectedStyle.displayName)
                        SummaryRow("Kept Scenes", "$keptCount active cuts")
                        SummaryRow("Color LUT", selectedLut.displayName)
                        SummaryRow("Output Target", "Movies/EditorByFaiz/*.mp4")
                    }
                }

                // FFmpeg Command Blueprint
                item {
                    StudioCard(onClick = { showFfmpeg = !showFfmpeg }) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Terminal, contentDescription = null, tint = PureGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "FFMPEG FILTERGRAPH BLUEPRINT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold
                                )
                            }
                            StatusPill(label = if (showFfmpeg) "HIDE" else "VIEW", accentColor = PureGold)
                        }
                        AnimatedVisibility(visible = showFfmpeg) {
                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                Text(
                                    text = "On-device rendering runs natively via Jetpack Media3 Transformer (Hardware MediaCodec + GL shaders). Use this generated FFmpeg pipeline for desktop/server rendering:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WarmPewter
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    color = ElevatedSlate,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, HairlineGold)
                                ) {
                                    Text(
                                        text = ffmpegCommand,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IvoryText,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("FFmpeg Command", ffmpegCommand))
                                        Toast.makeText(context, "FFmpeg command copied", Toast.LENGTH_SHORT).show()
                                    },
                                    border = BorderStroke(1.dp, PureGold)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = PureGold, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy FFmpeg Command", color = ChampagneGold)
                                }
                            }
                        }
                    }
                }

                // Export Action & Progress
                item {
                    val isExporting = exportState is ExportUiState.Exporting
                    GoldPrimaryButton(
                        text = if (isExporting) "Rendering ${resolution.shortName}..." else "RENDER & SAVE TO GALLERY",
                        icon = Icons.Filled.Movie,
                        enabled = video != null && plan != null && !isExporting,
                        isLoading = isExporting,
                        onClick = { viewModel.startExport(resolution, fps) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_export_button")
                    )
                }

                if (exportState is ExportUiState.Exporting) {
                    item {
                        StudioCard(highlighted = true) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = exportState.stage,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampagneGold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { viewModel.cancelExport() }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Cancel export", tint = CrimsonAlert)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { exportState.percent / 100f },
                                color = PureGold,
                                trackColor = ElevatedSlate,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }

                if (exportState is ExportUiState.Completed) {
                    item {
                        StudioCard(highlighted = true) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldLive)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Export Complete!",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = EmeraldLive
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Saved ${formatFileSize(exportState.fileSizeBytes)} MP4${if (exportState.galleryUriString != null) " to Movies/EditorByFaiz" else " to app storage"}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryText
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    val shareUri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        exportState.file
                                    )
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, shareUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Edited Video"))
                                },
                                border = BorderStroke(1.dp, PureGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, tint = PureGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Share Exported Video", color = ChampagneGold)
                            }
                        }
                    }
                }

                if (exportState is ExportUiState.Failed) {
                    item {
                        Surface(
                            color = CrimsonAlert.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CrimsonAlert)
                        ) {
                            Text(
                                text = exportState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryText,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = WarmPewter)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = IvoryText)
    }
}
