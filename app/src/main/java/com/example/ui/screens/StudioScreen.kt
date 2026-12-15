package com.example.ui.screens

import android.net.Uri
import androidx.annotation.OptIn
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.BackendConfig
import com.example.model.AiEditPlan
import com.example.model.CameraEffect
import com.example.model.CaptionLanguage
import com.example.model.CaptionSegment
import com.example.model.EditingStyle
import com.example.model.LutPreset
import com.example.model.SceneCut
import com.example.model.SubtitleStyle
import com.example.model.TransitionType
import com.example.model.VideoMetadataInfo
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CarbonStudio
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.HairlineGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureGold
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmPewter
import com.example.viewmodel.BRollGenState
import com.example.viewmodel.CopyGenState
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.sin

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    viewModel: EditorViewModel,
    video: VideoMetadataInfo?,
    plan: AiEditPlan?,
    selectedStyle: EditingStyle,
    selectedLanguage: CaptionLanguage,
    subtitleStyle: SubtitleStyle,
    selectedLut: LutPreset,
    bRollStates: Map<Int, BRollGenState>,
    copyGenState: CopyGenState,
    captionStatusMessage: String?,
    isCaptionBusy: Boolean,
    backendConfig: BackendConfig,
    onBack: () -> Unit,
    onNavigateToExport: () -> Unit
) {
    if (video == null || plan == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No active AI timeline loaded.", color = IvoryText)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(onClick = onBack) {
                    Text("Return Home", color = PureGold)
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val exoPlayer = remember(video.uriString) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(video.uriString)))
            repeatMode = Player.REPEAT_MODE_ALL
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    // Apply real Media3 GL Color LUT effects into ExoPlayer live preview!
    LaunchedEffect(selectedLut, exoPlayer) {
        val effects = viewModel.videoEngine.buildColorEffects(selectedLut)
        runCatching {
            exoPlayer.setVideoEffects(effects)
        }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCutForEdit by remember { mutableStateOf<SceneCut?>(null) }

    // Poll ExoPlayer playback position for synchronized captions, speed ramps & visual transitions
    LaunchedEffect(exoPlayer, plan) {
        while (true) {
            isPlaying = exoPlayer.isPlaying
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            currentPosMs = pos

            // Apply active SceneCut playback speed dynamically during preview
            val activeCut = plan.sceneCuts.firstOrNull { pos in it.startMs..it.endMs }
            if (activeCut != null) {
                if (!activeCut.keep && exoPlayer.isPlaying && activeCut.endMs + 50L < video.durationMs) {
                    // Auto-skip trimmed boring sections during AI preview!
                    exoPlayer.seekTo(activeCut.endMs + 40L)
                } else {
                    exoPlayer.setPlaybackSpeed(activeCut.speedMultiplier.coerceIn(0.25f, 2.5f))
                }
            } else {
                exoPlayer.setPlaybackSpeed(1.0f)
            }

            delay(65L)
        }
    }

    val activeCut = remember(currentPosMs, plan.sceneCuts) {
        plan.sceneCuts.firstOrNull { currentPosMs in it.startMs..it.endMs }
    }
    val activeCaption = remember(currentPosMs, plan.captions) {
        plan.captions.firstOrNull { currentPosMs in it.startMs..it.endMs }
    }

    // Dynamic preview motion transformation matching active cut's cameraEffect
    val previewScale = when (activeCut?.cameraEffect) {
        CameraEffect.ZOOM_IN -> {
            val progress = ((currentPosMs - activeCut.startMs).toFloat() /
                (activeCut.endMs - activeCut.startMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
            1.0f + 0.12f * progress
        }
        CameraEffect.ZOOM_OUT -> {
            val progress = ((currentPosMs - activeCut.startMs).toFloat() /
                (activeCut.endMs - activeCut.startMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
            1.12f - 0.12f * progress
        }
        CameraEffect.SHAKE -> 1.05f
        else -> 1.0f
    }
    val shakeOffsetX = if (activeCut?.cameraEffect == CameraEffect.SHAKE && isPlaying) {
        sin(currentPosMs / 45f) * 6f
    } else 0f

    val lutOverlayTint = when (selectedLut) {
        LutPreset.OBSIDIAN_GOLD -> Color(0x22D4AF37)
        LutPreset.TEAL_AMBER -> Color(0x1E0099AA)
        LutPreset.DOCU_FILM -> Color(0x18554433)
        LutPreset.NOIR_CONTRAST -> Color(0x30000000)
        else -> Color.Transparent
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
                        modifier = Modifier.testTag("studio_back_button")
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
                            text = plan.title.ifBlank { video.displayName },
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${selectedStyle.displayName} • ${plan.modelUsed.ifBlank { "Gemini AI" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureGold,
                            maxLines = 1
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            exoPlayer.pause()
                            onNavigateToExport()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PureGold,
                            contentColor = ObsidianVoid
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .testTag("open_export_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Upload,
                            contentDescription = "Export",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Export",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                // Video Preview Viewport with Synchronized Animated Captions & Hook Overlay
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .aspectRatio(if (video.isPortrait) 1f else 16f / 9f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = previewScale
                                scaleY = previewScale
                                translationX = shakeOffsetX
                            }
                    )

                    if (lutOverlayTint != Color.Transparent) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(lutOverlayTint)
                        )
                    }

                    // Active Scene Badge + Hook Overlay in first 2.5 seconds
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(10.dp)
                    ) {
                        if (activeCut != null) {
                            StatusPill(
                                label = "${activeCut.transition.displayName} • ${activeCut.speedMultiplier}x",
                                accentColor = ChampagneGold
                            )
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                        StatusPill(
                            label = selectedLut.shortCode,
                            accentColor = PureGold
                        )
                    }

                    // Animated Hook Title Card during first 2.5s
                    this@Column.AnimatedVisibility(
                        visible = currentPosMs in 0L..2500L && plan.hookOverlay.isNotBlank(),
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 44.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(PureGold.copy(alpha = 0.92f), ChampagneGold.copy(alpha = 0.92f))
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = plan.hookOverlay.uppercase(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = ObsidianVoid
                            )
                        }
                    }

                    // Live Word-by-Word Highlighted Animated Caption Overlay
                    if (activeCaption != null) {
                        AnimatedWordHighlightCaption(
                            caption = activeCaption,
                            currentPosMs = currentPosMs,
                            style = subtitleStyle,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }

                // Transport Bar & Scrubber
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    val totalDur = video.durationMs.coerceAtLeast(1L).toFloat()
                    Slider(
                        value = currentPosMs.toFloat().coerceIn(0f, totalDur),
                        onValueChange = { newPos ->
                            currentPosMs = newPos.toLong()
                            exoPlayer.seekTo(newPos.toLong())
                        },
                        valueRange = 0f..totalDur,
                        colors = SliderDefaults.colors(
                            thumbColor = ChampagneGold,
                            activeTrackColor = PureGold,
                            inactiveTrackColor = CharcoalPanel
                        ),
                        modifier = Modifier.height(28.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formatTimecode(currentPosMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { exoPlayer.seekTo((currentPosMs - 5000L).coerceAtLeast(0L)) }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay5,
                                    contentDescription = "Rewind 5 seconds",
                                    tint = IvoryText
                                )
                            }
                            Surface(
                                color = PureGold,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    }
                                    .testTag("play_pause_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = ObsidianVoid,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    exoPlayer.seekTo((currentPosMs + 5000L).coerceAtMost(video.durationMs))
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Forward5,
                                    contentDescription = "Forward 5 seconds",
                                    tint = IvoryText
                                )
                            }
                        }
                        Text(
                            text = formatTimecode(video.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmPewter
                        )
                    }
                }

                // Studio Tool Tabs
                val tabs = listOf(
                    "Timeline" to Icons.Filled.ContentCut,
                    "Captions" to Icons.Filled.Subtitles,
                    "Color LUT" to Icons.Filled.ColorLens,
                    "B-Roll & SFX" to Icons.Filled.MovieFilter
                )
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = CarbonStudio,
                    contentColor = ChampagneGold,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = PureGold
                        )
                    }
                ) {
                    tabs.forEachIndexed { index, (label, icon) ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            selectedContentColor = ChampagneGold,
                            unselectedContentColor = WarmPewter,
                            modifier = Modifier.testTag("studio_tab_${index}")
                        )
                    }
                }

                // Active Tab Content
                when (selectedTab) {
                    0 -> TimelineTab(
                        cuts = plan.sceneCuts,
                        activeCutId = activeCut?.id,
                        selectedCutForEdit = selectedCutForEdit,
                        onSeekTo = { ms -> exoPlayer.seekTo(ms) },
                        onToggleKeep = { viewModel.toggleSceneCutKeep(it) },
                        onSelectForEdit = { cut ->
                            selectedCutForEdit = if (selectedCutForEdit?.id == cut.id) null else cut
                        },
                        onUpdateEffects = { id, trans, cam, spd ->
                            viewModel.updateSceneCutEffects(id, trans, cam, spd)
                            selectedCutForEdit = selectedCutForEdit?.copy(
                                transition = trans,
                                cameraEffect = cam,
                                speedMultiplier = spd
                            )
                        }
                    )

                    1 -> CaptionsTab(
                        captions = plan.captions,
                        selectedLanguage = selectedLanguage,
                        subtitleStyle = subtitleStyle,
                        isBusy = isCaptionBusy,
                        statusMessage = captionStatusMessage,
                        hasOpenAiKey = backendConfig.hasOpenAiKey,
                        currentPosMs = currentPosMs,
                        onSeekTo = { exoPlayer.seekTo(it) },
                        onStyleSelected = { viewModel.selectSubtitleStyle(it) },
                        onEditCaption = { id, txt -> viewModel.updateCaptionText(id, txt) },
                        onAddCaption = { viewModel.addManualCaption(currentPosMs) },
                        onRegenerateGemini = { lang -> viewModel.regenerateCaptionsWithGemini(lang) },
                        onRunWhisper = { viewModel.transcribeWithOpenAiWhisper() }
                    )

                    2 -> LutColorTab(
                        selectedLut = selectedLut,
                        onSelectLut = { viewModel.selectLut(it) }
                    )

                    3 -> BRollAndAudioTab(
                        plan = plan,
                        bRollStates = bRollStates,
                        copyGenState = copyGenState,
                        onGenerateBRoll = { viewModel.generateBRollFrame(it) },
                        onGenerateCopy = { viewModel.generateCreatorCopy() },
                        onSeekTo = { exoPlayer.seekTo(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedWordHighlightCaption(
    caption: CaptionSegment,
    currentPosMs: Long,
    style: SubtitleStyle,
    modifier: Modifier = Modifier
) {
    val words = remember(caption.text) {
        caption.text.split(" ").filter { it.isNotBlank() }
    }
    val span = (caption.endMs - caption.startMs).coerceAtLeast(1L)
    val fraction = ((currentPosMs - caption.startMs).toFloat() / span).coerceIn(0f, 0.999f)
    val activeWordIdx = (fraction * words.size).toInt().coerceIn(0, (words.size - 1).coerceAtLeast(0))

    val bgColor = when (style) {
        SubtitleStyle.GOLD_POP -> ObsidianVoid.copy(alpha = 0.82f)
        SubtitleStyle.MINIMAL_LUXE -> ObsidianVoid.copy(alpha = 0.65f)
        SubtitleStyle.KINETIC_NEON -> PureGold.copy(alpha = 0.92f)
        SubtitleStyle.DOCU_SERIF -> Color.Black.copy(alpha = 0.78f)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        val annotated = buildAnnotatedString {
            words.forEachIndexed { idx, word ->
                val isCurrent = idx == activeWordIdx
                val wordColor = when (style) {
                    SubtitleStyle.KINETIC_NEON -> if (isCurrent) ObsidianVoid else Color(0xFF2B2205)
                    else -> if (isCurrent) ChampagneGold else IvoryText
                }
                withStyle(
                    SpanStyle(
                        color = wordColor,
                        fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontStyle = if (style == SubtitleStyle.DOCU_SERIF) FontStyle.Italic else FontStyle.Normal
                    )
                ) {
                    append(word)
                }
                if (idx < words.lastIndex) append(" ")
            }
            if (caption.emoji.isNotBlank()) {
                append(" ${caption.emoji}")
            }
        }
        Text(
            text = annotated,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TimelineTab(
    cuts: List<SceneCut>,
    activeCutId: Int?,
    selectedCutForEdit: SceneCut?,
    onSeekTo: (Long) -> Unit,
    onToggleKeep: (Int) -> Unit,
    onSelectForEdit: (SceneCut) -> Unit,
    onUpdateEffects: (Int, TransitionType, CameraEffect, Float) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(cuts, key = { it.id }) { cut ->
            val isActive = cut.id == activeCutId
            val isExpanded = selectedCutForEdit?.id == cut.id
            StudioCard(
                highlighted = isActive || isExpanded,
                onClick = {
                    onSeekTo(cut.startMs)
                    onSelectForEdit(cut)
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = cut.label.ifBlank { "Clip ${cut.id}" },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (cut.keep) IvoryText else WarmPewter
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(
                                label = "${formatTimecode(cut.startMs)}–${formatTimecode(cut.endMs)}",
                                accentColor = if (cut.keep) PureGold else CrimsonAlert
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${cut.transition.displayName} • ${cut.cameraEffect.displayName} • ${cut.speedMultiplier}x${if (cut.reason.isNotBlank()) " — ${cut.reason}" else ""}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmPewter,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = cut.keep,
                        onCheckedChange = { onToggleKeep(cut.id) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = PureGold,
                            uncheckedThumbColor = WarmPewter,
                            uncheckedTrackColor = ElevatedSlate
                        )
                    )
                }

                AnimatedVisibility(visible = isExpanded) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 12.dp)
                    ) {
                        Text(
                            text = "TRANSITION",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureGold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(TransitionType.entries) { trans ->
                                FilterChip(
                                    selected = cut.transition == trans,
                                    onClick = {
                                        onUpdateEffects(cut.id, trans, cut.cameraEffect, cut.speedMultiplier)
                                    },
                                    label = { Text(trans.displayName, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PureGold.copy(alpha = 0.2f),
                                        selectedLabelColor = ChampagneGold
                                    )
                                )
                            }
                        }

                        Text(
                            text = "CAMERA MOTION & VFX",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureGold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CameraEffect.entries) { cam ->
                                val nextSpeed = when (cam) {
                                    CameraEffect.SLOW_MO -> 0.5f
                                    CameraEffect.SPEED_RAMP -> 1.5f
                                    else -> cut.speedMultiplier
                                }
                                FilterChip(
                                    selected = cut.cameraEffect == cam,
                                    onClick = {
                                        onUpdateEffects(cut.id, cut.transition, cam, nextSpeed)
                                    },
                                    label = { Text(cam.displayName, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PureGold.copy(alpha = 0.2f),
                                        selectedLabelColor = ChampagneGold
                                    )
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "SPEED: ${cut.speedMultiplier}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0.5f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                                    FilterChip(
                                        selected = cut.speedMultiplier == spd,
                                        onClick = {
                                            onUpdateEffects(cut.id, cut.transition, cut.cameraEffect, spd)
                                        },
                                        label = { Text("${spd}x", style = MaterialTheme.typography.labelSmall) }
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

@Composable
private fun CaptionsTab(
    captions: List<CaptionSegment>,
    selectedLanguage: CaptionLanguage,
    subtitleStyle: SubtitleStyle,
    isBusy: Boolean,
    statusMessage: String?,
    hasOpenAiKey: Boolean,
    currentPosMs: Long,
    onSeekTo: (Long) -> Unit,
    onStyleSelected: (SubtitleStyle) -> Unit,
    onEditCaption: (Int, String) -> Unit,
    onAddCaption: () -> Unit,
    onRegenerateGemini: (CaptionLanguage) -> Unit,
    onRunWhisper: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            StudioCard {
                Text(
                    text = "CAPTION LANGUAGE & ENGINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = PureGold
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CaptionLanguage.entries) { lang ->
                        FilterChip(
                            selected = lang == selectedLanguage,
                            onClick = { onRegenerateGemini(lang) },
                            enabled = !isBusy,
                            label = { Text(lang.displayName, style = MaterialTheme.typography.bodyMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PureGold.copy(alpha = 0.2f),
                                selectedLabelColor = ChampagneGold
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "SUBTITLE STYLE",
                    style = MaterialTheme.typography.labelSmall,
                    color = PureGold
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SubtitleStyle.entries) { st ->
                        FilterChip(
                            selected = st == subtitleStyle,
                            onClick = { onStyleSelected(st) },
                            label = { Text(st.displayName, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PureGold.copy(alpha = 0.2f),
                                selectedLabelColor = ChampagneGold
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onAddCaption,
                        border = BorderStroke(1.dp, HairlineGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = PureGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add @ Now", color = IvoryText, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onRunWhisper,
                        enabled = !isBusy && hasOpenAiKey,
                        border = BorderStroke(1.dp, if (hasOpenAiKey) PureGold else HairlineGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (hasOpenAiKey) "Whisper STT" else "Whisper (Key Needed)",
                            color = if (hasOpenAiKey) ChampagneGold else WarmPewter,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
                if (isBusy || !statusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = PureGold,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChampagneGold
                        )
                    }
                }
            }
        }

        items(captions, key = { it.id }) { cap ->
            val isActive = currentPosMs in cap.startMs..cap.endMs
            StudioCard(
                highlighted = isActive,
                onClick = { onSeekTo(cap.startMs) }
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatusPill(
                        label = "${formatTimecode(cap.startMs)} → ${formatTimecode(cap.endMs)}",
                        accentColor = if (isActive) ChampagneGold else WarmPewter
                    )
                    if (cap.emoji.isNotBlank()) {
                        Text(text = cap.emoji)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = cap.text,
                    onValueChange = { onEditCaption(cap.id, it) },
                    singleLine = false,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PureGold,
                        unfocusedBorderColor = HairlineGold,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun LutColorTab(
    selectedLut: LutPreset,
    onSelectLut: (LutPreset) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(LutPreset.entries) { lut ->
            val selected = lut == selectedLut
            val swatchGradient = when (lut) {
                LutPreset.OBSIDIAN_GOLD -> listOf(Color(0xFF14120E), PureGold)
                LutPreset.TEAL_AMBER -> listOf(Color(0xFF0E4A52), WarmAmber)
                LutPreset.DOCU_FILM -> listOf(Color(0xFF282520), Color(0xFFA79986))
                LutPreset.VIBRANT_CREATOR -> listOf(Color(0xFF3E245E), ChampagneGold)
                LutPreset.NOIR_CONTRAST -> listOf(Color(0xFF050505), Color(0xFFB5B2AB))
                LutPreset.ORIGINAL -> listOf(Color(0xFF242429), Color(0xFF555560))
            }

            StudioCard(
                highlighted = selected,
                onClick = { onSelectLut(lut) },
                modifier = Modifier.testTag("lut_card_${lut.name.lowercase()}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(swatchGradient))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = lut.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryText
                            )
                            Text(
                                text = "Contrast ${lut.contrast} • Saturation ${lut.saturation} • Warmth ${lut.warmth}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmPewter
                            )
                        }
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Active LUT",
                            tint = PureGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BRollAndAudioTab(
    plan: AiEditPlan,
    bRollStates: Map<Int, BRollGenState>,
    copyGenState: CopyGenState,
    onGenerateBRoll: (com.example.model.BRollSuggestion) -> Unit,
    onGenerateCopy: () -> Unit,
    onSeekTo: (Long) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Music Sync & SFX Cues
        item {
            StudioCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = PureGold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "AUDIO SYNC • ${plan.recommendedBpm} BPM • ${plan.musicGenre}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Mood: ${plan.detectedMood}. ${plan.summary}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmPewter
                )
                if (plan.sfxCues.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(plan.sfxCues) { cue ->
                            Surface(
                                color = ElevatedSlate,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HairlineGold),
                                modifier = Modifier.clickable { onSeekTo(cue.timestampMs) }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = cue.cueName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IvoryText
                                    )
                                    Text(
                                        text = "${formatTimecode(cue.timestampMs)} • ${cue.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // B-Roll Image Generation via Gemini Nano Banana 2.1
        item {
            Text(
                text = "AI B-ROLL & MOTION PLATES (GEMINI IMAGEN)",
                style = MaterialTheme.typography.labelSmall,
                color = PureGold
            )
        }

        items(plan.bRollSuggestions, key = { it.id }) { suggestion ->
            val genState = bRollStates[suggestion.id] ?: BRollGenState.Idle
            val savedPath = (genState as? BRollGenState.Ready)?.filePath ?: suggestion.generatedImagePath
            StudioCard {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatusPill(
                        label = "@ ${formatTimecode(suggestion.timestampMs)} • ${suggestion.purpose}",
                        accentColor = ChampagneGold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = suggestion.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (savedPath != null && File(savedPath).exists()) {
                    AsyncImage(
                        model = File(savedPath),
                        contentDescription = "Generated AI B-roll frame",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                when (genState) {
                    is BRollGenState.Generating -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = PureGold,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Generating B-roll frame (30–60s)...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChampagneGold
                            )
                        }
                    }
                    is BRollGenState.Error -> {
                        Text(
                            text = "Imagen error: ${genState.message}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrimsonAlert
                        )
                    }
                    else -> Unit
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onGenerateBRoll(suggestion) },
                    enabled = genState !is BRollGenState.Generating,
                    border = BorderStroke(1.dp, PureGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = PureGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (savedPath != null) "Regenerate B-Roll Frame" else "Generate B-Roll Plate",
                        color = ChampagneGold
                    )
                }
            }
        }

        // Script, Hook & Hashtag Writer
        item {
            StudioCard {
                Text(
                    text = "AI HOOKS, TITLES & POST COPY",
                    style = MaterialTheme.typography.labelSmall,
                    color = PureGold
                )
                Spacer(modifier = Modifier.height(8.dp))
                when (copyGenState) {
                    is CopyGenState.Idle -> {
                        OutlinedButton(
                            onClick = onGenerateCopy,
                            border = BorderStroke(1.dp, PureGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = PureGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate Viral Titles & Hook Script", color = ChampagneGold)
                        }
                    }
                    is CopyGenState.Generating -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = PureGold, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Writing hooks & titles with Gemini...", color = ChampagneGold)
                        }
                    }
                    is CopyGenState.Ready -> {
                        Text(
                            text = copyGenState.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryText
                        )
                    }
                    is CopyGenState.Error -> {
                        Text(text = copyGenState.message, color = CrimsonAlert)
                    }
                }
            }
        }
    }
}
