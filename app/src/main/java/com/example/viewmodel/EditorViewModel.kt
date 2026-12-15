package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiVideoDirectorService
import com.example.ai.ExternalAiClient
import com.example.ai.ExternalBackendCheck
import com.example.data.BackendConfig
import com.example.data.BackendSettingsStore
import com.example.data.EditorDatabase
import com.example.data.ModelRegistry
import com.example.data.ProjectEntity
import com.example.data.ProjectRepository
import com.example.model.AiEditPlan
import com.example.model.AiModelSpec
import com.example.model.BRollSuggestion
import com.example.model.CameraEffect
import com.example.model.CaptionLanguage
import com.example.model.CaptionSegment
import com.example.model.EditingStyle
import com.example.model.ExportFps
import com.example.model.ExportResolution
import com.example.model.LutPreset
import com.example.model.SubtitleStyle
import com.example.model.TransitionType
import com.example.model.VideoMetadataInfo
import com.example.video.ExportProgressEvent
import com.example.video.VideoProcessorEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "EditorViewModel"

sealed interface DirectorUiState {
    data object Idle : DirectorUiState
    data class Processing(val stageLabel: String, val fraction: Float) : DirectorUiState
    data class Ready(val plan: AiEditPlan) : DirectorUiState
    data class Error(val message: String) : DirectorUiState
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val percent: Int, val stage: String) : ExportUiState
    data class Completed(
        val file: File,
        val galleryUriString: String?,
        val fileSizeBytes: Long
    ) : ExportUiState
    data class Failed(val message: String) : ExportUiState
}

sealed interface BRollGenState {
    data object Idle : BRollGenState
    data object Generating : BRollGenState
    data class Ready(val filePath: String) : BRollGenState
    data class Error(val message: String) : BRollGenState
}

sealed interface CopyGenState {
    data object Idle : CopyGenState
    data object Generating : CopyGenState
    data class Ready(val text: String) : CopyGenState
    data class Error(val message: String) : CopyGenState
}

sealed interface BackendTestState {
    data object Idle : BackendTestState
    data object Testing : BackendTestState
    data class Result(val success: Boolean, val message: String) : BackendTestState
}

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    private val db by lazy { EditorDatabase.getInstance(application) }
    private val projectRepo by lazy { ProjectRepository(db.projectDao()) }
    private val settingsStore by lazy { BackendSettingsStore(application) }
    private val aiDirector by lazy { AiVideoDirectorService(application) }
    private val externalAi by lazy { ExternalAiClient(application) }
    val videoEngine by lazy { VideoProcessorEngine(application) }

    private var activeProjectId: Long = 0L
    private var exportJob: Job? = null

    val savedProjects: StateFlow<List<ProjectEntity>> = flow {
        emitAll(projectRepo.projects)
    }.flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backendConfig: StateFlow<BackendConfig> = flow {
        emitAll(settingsStore.configFlow)
    }.flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BackendConfig())

    val modelCatalog: StateFlow<List<AiModelSpec>> = backendConfig
        .map { ModelRegistry.buildCatalog(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            ModelRegistry.buildCatalog(BackendConfig())
        )

    private val _selectedVideo = MutableStateFlow<VideoMetadataInfo?>(null)
    val selectedVideo: StateFlow<VideoMetadataInfo?> = _selectedVideo.asStateFlow()

    private val _selectedStyle = MutableStateFlow(EditingStyle.REELS_SHORTS)
    val selectedStyle: StateFlow<EditingStyle> = _selectedStyle.asStateFlow()

    private val _selectedLanguage = MutableStateFlow(CaptionLanguage.HINGLISH)
    val selectedLanguage: StateFlow<CaptionLanguage> = _selectedLanguage.asStateFlow()

    private val _subtitleStyle = MutableStateFlow(SubtitleStyle.GOLD_POP)
    val subtitleStyle: StateFlow<SubtitleStyle> = _subtitleStyle.asStateFlow()

    private val _selectedLut = MutableStateFlow(LutPreset.OBSIDIAN_GOLD)
    val selectedLut: StateFlow<LutPreset> = _selectedLut.asStateFlow()

    private val _directorState = MutableStateFlow<DirectorUiState>(DirectorUiState.Idle)
    val directorState: StateFlow<DirectorUiState> = _directorState.asStateFlow()

    private val _editPlan = MutableStateFlow<AiEditPlan?>(null)
    val editPlan: StateFlow<AiEditPlan?> = _editPlan.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _bRollStates = MutableStateFlow<Map<Int, BRollGenState>>(emptyMap())
    val bRollStates: StateFlow<Map<Int, BRollGenState>> = _bRollStates.asStateFlow()

    private val _copyGenState = MutableStateFlow<CopyGenState>(CopyGenState.Idle)
    val copyGenState: StateFlow<CopyGenState> = _copyGenState.asStateFlow()

    private val _captionStatusMessage = MutableStateFlow<String?>(null)
    val captionStatusMessage: StateFlow<String?> = _captionStatusMessage.asStateFlow()

    private val _isCaptionBusy = MutableStateFlow(false)
    val isCaptionBusy: StateFlow<Boolean> = _isCaptionBusy.asStateFlow()

    private val _backendTestState = MutableStateFlow<BackendTestState>(BackendTestState.Idle)
    val backendTestState: StateFlow<BackendTestState> = _backendTestState.asStateFlow()

    fun selectVideoUri(uri: Uri) {
        viewModelScope.launch {
            activeProjectId = 0L
            _directorState.value = DirectorUiState.Idle
            _editPlan.value = null
            _exportState.value = ExportUiState.Idle
            _bRollStates.value = emptyMap()
            _copyGenState.value = CopyGenState.Idle
            _captionStatusMessage.value = null

            val info = videoEngine.inspectVideo(uri)
            _selectedVideo.value = info
        }
    }

    fun selectStyle(style: EditingStyle) {
        _selectedStyle.value = style
    }

    fun selectLanguage(language: CaptionLanguage) {
        _selectedLanguage.value = language
    }

    fun selectSubtitleStyle(style: SubtitleStyle) {
        _subtitleStyle.value = style
    }

    fun selectLut(lut: LutPreset) {
        _selectedLut.value = lut
        _editPlan.value = _editPlan.value?.copy(lutPreset = lut)
        persistCurrentProjectIfReady()
    }

    fun runAutoEdit(onReadyNavigate: () -> Unit) {
        val video = _selectedVideo.value ?: return
        viewModelScope.launch {
            _directorState.value = DirectorUiState.Processing("Preparing raw frames...", 0.08f)
            _exportState.value = ExportUiState.Idle
            try {
                val plan = aiDirector.generateAutoEditPlan(
                    metadata = video,
                    style = _selectedStyle.value,
                    captionLanguage = _selectedLanguage.value,
                    onProgress = { step ->
                        _directorState.value = DirectorUiState.Processing(step.label, step.fraction)
                    }
                )
                _editPlan.value = plan
                _selectedLut.value = plan.lutPreset
                _directorState.value = DirectorUiState.Ready(plan)
                persistCurrentProject(video, plan)
                onReadyNavigate()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Auto-edit timed out", e)
                _directorState.value = DirectorUiState.Error(
                    "AI analysis timed out after fallback. Check network connectivity and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Auto-edit failed", e)
                _directorState.value = DirectorUiState.Error(
                    e.localizedMessage ?: "AI video analysis failed."
                )
            }
        }
    }

    fun toggleSceneCutKeep(cutId: Int) {
        val plan = _editPlan.value ?: return
        val updatedCuts = plan.sceneCuts.map {
            if (it.id == cutId) it.copy(keep = !it.keep) else it
        }
        val updatedPlan = plan.copy(sceneCuts = updatedCuts)
        _editPlan.value = updatedPlan
        persistCurrentProjectIfReady()
    }

    fun updateSceneCutEffects(
        cutId: Int,
        transition: TransitionType,
        cameraEffect: CameraEffect,
        speedMultiplier: Float
    ) {
        val plan = _editPlan.value ?: return
        val updatedCuts = plan.sceneCuts.map {
            if (it.id == cutId) {
                it.copy(
                    transition = transition,
                    cameraEffect = cameraEffect,
                    speedMultiplier = speedMultiplier
                )
            } else {
                it
            }
        }
        _editPlan.value = plan.copy(sceneCuts = updatedCuts)
        persistCurrentProjectIfReady()
    }

    fun updateCaptionText(captionId: Int, newText: String) {
        val plan = _editPlan.value ?: return
        val updatedCaptions = plan.captions.map {
            if (it.id == captionId) it.copy(text = newText) else it
        }
        _editPlan.value = plan.copy(captions = updatedCaptions)
        persistCurrentProjectIfReady()
    }

    fun addManualCaption(atMs: Long) {
        val plan = _editPlan.value ?: return
        val duration = _selectedVideo.value?.durationMs ?: (atMs + 2500L)
        val nextId = (plan.captions.maxOfOrNull { it.id } ?: 0) + 1
        val newCap = CaptionSegment(
            id = nextId,
            startMs = atMs.coerceIn(0L, duration),
            endMs = (atMs + 2200L).coerceAtMost(duration.coerceAtLeast(atMs + 500L)),
            text = "New caption line",
            emoji = "✨"
        )
        val updated = (plan.captions + newCap).sortedBy { it.startMs }
        _editPlan.value = plan.copy(captions = updated)
        persistCurrentProjectIfReady()
    }

    fun regenerateCaptionsWithGemini(language: CaptionLanguage) {
        val plan = _editPlan.value ?: return
        val video = _selectedVideo.value ?: return
        _selectedLanguage.value = language
        viewModelScope.launch {
            _isCaptionBusy.value = true
            _captionStatusMessage.value = "Generating ${language.displayName} captions with Gemini..."
            try {
                val updatedCaptions = aiDirector.regenerateCaptions(plan, video.durationMs, language)
                _editPlan.value = plan.copy(captions = updatedCaptions)
                _captionStatusMessage.value = "Updated ${updatedCaptions.size} ${language.displayName} captions."
                persistCurrentProject(video, _editPlan.value!!)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Caption regeneration failed", e)
                _captionStatusMessage.value = "Caption error: ${e.localizedMessage ?: "Failed"}"
            } finally {
                _isCaptionBusy.value = false
            }
        }
    }

    fun transcribeWithOpenAiWhisper() {
        val video = _selectedVideo.value ?: return
        val plan = _editPlan.value ?: return
        val cfg = backendConfig.value
        viewModelScope.launch {
            _isCaptionBusy.value = true
            _captionStatusMessage.value = "Transcribing audio with OpenAI Whisper-1..."
            try {
                val whisperCaptions = externalAi.transcribeWithWhisper(
                    videoUri = Uri.parse(video.uriString),
                    language = _selectedLanguage.value,
                    config = cfg
                )
                if (whisperCaptions.isNotEmpty()) {
                    _editPlan.value = plan.copy(captions = whisperCaptions)
                    _captionStatusMessage.value = "Whisper transcribed ${whisperCaptions.size} timed segments."
                    persistCurrentProject(video, _editPlan.value!!)
                } else {
                    _captionStatusMessage.value = "Whisper returned no speech segments."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Whisper transcription failed", e)
                _captionStatusMessage.value = e.localizedMessage ?: "Whisper failed."
            } finally {
                _isCaptionBusy.value = false
            }
        }
    }

    fun generateBRollFrame(suggestion: BRollSuggestion) {
        val video = _selectedVideo.value ?: return
        val portrait = _selectedStyle.value == EditingStyle.REELS_SHORTS || video.isPortrait
        viewModelScope.launch {
            _bRollStates.value = _bRollStates.value + (suggestion.id to BRollGenState.Generating)
            try {
                val file = aiDirector.generateBRollFrame(suggestion.id, suggestion.prompt, portrait)
                val updatedBRolls = _editPlan.value?.bRollSuggestions?.map {
                    if (it.id == suggestion.id) it.copy(generatedImagePath = file.absolutePath) else it
                }.orEmpty()
                _editPlan.value = _editPlan.value?.copy(bRollSuggestions = updatedBRolls)
                _bRollStates.value = _bRollStates.value + (suggestion.id to BRollGenState.Ready(file.absolutePath))
                persistCurrentProjectIfReady()
            } catch (e: TimeoutCancellationException) {
                _bRollStates.value = _bRollStates.value + (
                    suggestion.id to BRollGenState.Error("Image generation timed out after 60 seconds.")
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "B-roll generation failed", e)
                _bRollStates.value = _bRollStates.value + (
                    suggestion.id to BRollGenState.Error(
                        e.localizedMessage ?: "Image generation requires Firebase Blaze plan or valid quota."
                    )
                )
            }
        }
    }

    fun generateCreatorCopy() {
        val plan = _editPlan.value ?: return
        viewModelScope.launch {
            _copyGenState.value = CopyGenState.Generating
            try {
                val copy = aiDirector.generateCreatorCopy(plan, _selectedStyle.value)
                _copyGenState.value = CopyGenState.Ready(copy)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Creator copy failed", e)
                _copyGenState.value = CopyGenState.Error(e.localizedMessage ?: "Failed to generate script/titles.")
            }
        }
    }

    fun startExport(resolution: ExportResolution, fps: ExportFps) {
        val video = _selectedVideo.value ?: return
        val plan = _editPlan.value ?: return

        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(0, "Starting Media3 Transformer...")
            videoEngine.exportEditedVideo(
                sourceUri = Uri.parse(video.uriString),
                totalDurationMs = video.durationMs,
                plan = plan,
                lutPreset = _selectedLut.value,
                resolution = resolution,
                fps = fps
            ).collect { event ->
                when (event) {
                    is ExportProgressEvent.Running -> {
                        _exportState.value = ExportUiState.Exporting(event.percent, event.stage)
                    }
                    is ExportProgressEvent.Completed -> {
                        _exportState.value = ExportUiState.Completed(
                            file = event.localFile,
                            galleryUriString = event.galleryUriString,
                            fileSizeBytes = event.fileSizeBytes
                        )
                        persistCurrentProject(
                            video = video,
                            plan = plan,
                            lastExportedUri = event.galleryUriString ?: event.localFile.absolutePath
                        )
                    }
                    is ExportProgressEvent.Failed -> {
                        _exportState.value = ExportUiState.Failed(event.message)
                    }
                }
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
        _exportState.value = ExportUiState.Idle
    }

    fun openSavedProject(project: ProjectEntity, onOpened: () -> Unit) {
        viewModelScope.launch {
            val decoded = projectRepo.decodePlan(project.editPlanJson) ?: return@launch
            activeProjectId = project.id
            val style = runCatching { EditingStyle.valueOf(project.editingStyleName) }
                .getOrDefault(EditingStyle.REELS_SHORTS)
            val lang = runCatching { CaptionLanguage.valueOf(project.captionLanguageName) }
                .getOrDefault(CaptionLanguage.HINGLISH)
            val subStyle = runCatching { SubtitleStyle.valueOf(project.subtitleStyleName) }
                .getOrDefault(SubtitleStyle.GOLD_POP)
            val lut = runCatching { LutPreset.valueOf(project.lutPresetName) }
                .getOrDefault(LutPreset.OBSIDIAN_GOLD)

            _selectedStyle.value = style
            _selectedLanguage.value = lang
            _subtitleStyle.value = subStyle
            _selectedLut.value = lut

            val metadata = videoEngine.inspectVideo(Uri.parse(project.sourceUri))
            _selectedVideo.value = metadata.copy(
                displayName = project.title,
                durationMs = metadata.durationMs.coerceAtLeast(project.durationMs)
            )
            _editPlan.value = decoded
            _directorState.value = DirectorUiState.Ready(decoded)
            _exportState.value = ExportUiState.Idle
            onOpened()
        }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            projectRepo.deleteProject(projectId)
        }
    }

    fun saveBackendConfig(config: BackendConfig) {
        viewModelScope.launch {
            settingsStore.saveConfig(config)
        }
    }

    fun testCustomBackend(url: String) {
        viewModelScope.launch {
            _backendTestState.value = BackendTestState.Testing
            val res = externalAi.verifyCustomBackend(url)
            _backendTestState.value = when (res) {
                is ExternalBackendCheck.Reachable -> BackendTestState.Result(true, res.message)
                is ExternalBackendCheck.Unreachable -> BackendTestState.Result(false, res.reason)
            }
        }
    }

    private fun persistCurrentProjectIfReady() {
        val video = _selectedVideo.value ?: return
        val plan = _editPlan.value ?: return
        viewModelScope.launch {
            persistCurrentProject(video, plan)
        }
    }

    private suspend fun persistCurrentProject(
        video: VideoMetadataInfo,
        plan: AiEditPlan,
        lastExportedUri: String? = null
    ) {
        val id = projectRepo.saveProject(
            existingId = activeProjectId,
            title = plan.title.ifBlank { video.displayName },
            sourceUri = video.uriString,
            durationMs = video.durationMs,
            width = video.width,
            height = video.height,
            style = _selectedStyle.value,
            language = _selectedLanguage.value,
            subtitleStyle = _subtitleStyle.value,
            lutPreset = _selectedLut.value,
            editPlan = plan,
            lastExportedUri = lastExportedUri
        )
        activeProjectId = id
    }
}
