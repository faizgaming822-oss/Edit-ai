package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ProjectEntity
import com.example.model.CaptionLanguage
import com.example.model.EditingStyle
import com.example.model.ModelAvailabilityStatus
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CarbonStudio
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.HairlineGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureGold
import com.example.ui.theme.WarmPewter
import com.example.viewmodel.DirectorUiState
import com.example.viewmodel.EditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: EditorViewModel,
    selectedVideo: com.example.model.VideoMetadataInfo?,
    selectedStyle: EditingStyle,
    selectedLanguage: CaptionLanguage,
    directorState: DirectorUiState,
    savedProjects: List<ProjectEntity>,
    modelCatalog: List<com.example.model.AiModelSpec>,
    onNavigateToStudio: () -> Unit,
    onNavigateToModels: () -> Unit
) {
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.selectVideoUri(uri)
            }
        }
    )

    val liveCount = modelCatalog.count {
        it.status == ModelAvailabilityStatus.CONNECTED_FIREBASE ||
            it.status == ModelAvailabilityStatus.ON_DEVICE_ENGINE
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
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(listOf(PureGold, ChampagneGold))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MovieCreation,
                                contentDescription = "EditorByFaiz emblem",
                                tint = ObsidianVoid,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "EditorByFaiz",
                                style = MaterialTheme.typography.titleLarge,
                                color = IvoryText
                            )
                            Text(
                                text = "AI CINEMA STUDIO",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureGold
                            )
                        }
                    }
                },
                actions = {
                    Surface(
                        color = ElevatedSlate,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, HairlineGold),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onNavigateToModels)
                            .testTag("models_hub_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Hub,
                                contentDescription = "AI Model Hub",
                                tint = PureGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$liveCount LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                        }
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Hero Upload Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(CarbonStudio)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_studio_hero,
                            contentDescription = "EditorByFaiz dark gold cinema backdrop",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            ObsidianVoid.copy(alpha = 0.94f),
                                            ObsidianVoid.copy(alpha = 0.65f),
                                            ObsidianVoid.copy(alpha = 0.25f)
                                        )
                                    )
                                )
                        )
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp)
                        ) {
                            StatusPill(
                                label = "GEMINI MULTIMODAL • MEDIA3 4K",
                                accentColor = ChampagneGold
                            )
                            Column {
                                Text(
                                    text = "Upload Raw Footage.\nDirect Cinema.",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = IvoryText
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Auto cuts, LUT color grading, Hindi/English/Hinglish captions & B-roll.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WarmPewter
                                )
                            }
                            GoldPrimaryButton(
                                text = if (selectedVideo == null) "Upload Raw Video" else "Change Raw Video",
                                icon = Icons.Filled.VideoLibrary,
                                onClick = {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                modifier = Modifier.testTag("upload_video_button")
                            )
                        }
                    }
                }

                // Selected Video Metadata
                if (selectedVideo != null) {
                    item {
                        StudioCard(highlighted = true) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(PureGold.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VideoFile,
                                            contentDescription = "Selected video",
                                            tint = PureGold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = selectedVideo.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = IvoryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${formatTimecode(selectedVideo.durationMs)} • ${selectedVideo.resolutionLabel} • ${selectedVideo.frameRate} FPS • ${formatFileSize(selectedVideo.fileSizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmPewter
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Ready",
                                    tint = EmeraldLive
                                )
                            }
                        }
                    }
                }

                // Editing Style Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "1. SELECT EDITING MODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureGold
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(EditingStyle.entries) { style ->
                                val isSelected = style == selectedStyle
                                StudioCard(
                                    highlighted = isSelected,
                                    onClick = { viewModel.selectStyle(style) },
                                    modifier = Modifier
                                        .width(210.dp)
                                        .testTag("style_card_${style.name.lowercase()}")
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        StatusPill(
                                            label = style.aspectHint,
                                            accentColor = if (isSelected) ChampagneGold else WarmPewter
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = PureGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = style.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IvoryText
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WarmPewter,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Caption Language Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Subtitles,
                                contentDescription = null,
                                tint = PureGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "2. AUTO CAPTION LANGUAGE",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureGold
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CaptionLanguage.entries.forEach { lang ->
                                val active = lang == selectedLanguage
                                FilterChip(
                                    selected = active,
                                    onClick = { viewModel.selectLanguage(lang) },
                                    label = {
                                        Text(
                                            text = lang.displayName,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = CarbonStudio,
                                        selectedContainerColor = PureGold.copy(alpha = 0.2f),
                                        labelColor = WarmPewter,
                                        selectedLabelColor = ChampagneGold
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = active,
                                        borderColor = HairlineGold,
                                        selectedBorderColor = PureGold
                                    ),
                                    modifier = Modifier.testTag("lang_chip_${lang.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // AUTO EDIT CTA + Progress / Error
                item {
                    val isProcessing = directorState is DirectorUiState.Processing
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GoldPrimaryButton(
                            text = if (isProcessing) "AI Directing Your Video..." else "AUTO EDIT WITH AI",
                            icon = Icons.Filled.AutoAwesome,
                            enabled = selectedVideo != null && !isProcessing,
                            isLoading = isProcessing,
                            onClick = { viewModel.runAutoEdit(onReadyNavigate = onNavigateToStudio) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auto_edit_button")
                        )

                        AnimatedVisibility(
                            visible = directorState is DirectorUiState.Processing,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            val proc = directorState as? DirectorUiState.Processing
                            if (proc != null) {
                                StudioCard(highlighted = true) {
                                    Text(
                                        text = proc.stageLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ChampagneGold
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { proc.fraction },
                                        color = PureGold,
                                        trackColor = ElevatedSlate,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                }
                            }
                        }

                        if (directorState is DirectorUiState.Error) {
                            Surface(
                                color = CrimsonAlert.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = directorState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryText,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }

                // Saved Projects
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "RECENT STUDIO PROJECTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureGold
                    )
                }

                if (savedProjects.isEmpty()) {
                    item {
                        StudioCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                AsyncImage(
                                    model = R.drawable.img_empty_timeline,
                                    contentDescription = "Empty studio timeline",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "No edited reels yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IvoryText
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Upload any raw clip above, pick YouTube, Reels, or Cinematic Doc, and tap AUTO EDIT.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WarmPewter
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(savedProjects, key = { it.id }) { project ->
                        StudioCard(
                            onClick = { viewModel.openSavedProject(project, onNavigateToStudio) },
                            modifier = Modifier.testTag("project_card_${project.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(PureGold.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Open project",
                                            tint = PureGold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = project.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = IvoryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${formatTimecode(project.durationMs)} • ${project.editingStyleName.replace('_', ' ')} • ${project.lutPresetName.replace('_', ' ')}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmPewter,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.deleteProject(project.id) },
                                    modifier = Modifier.testTag("delete_project_${project.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete project",
                                        tint = WarmPewter
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
