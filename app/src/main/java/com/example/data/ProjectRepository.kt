package com.example.data

import com.example.model.AiEditPlan
import com.example.model.CaptionLanguage
import com.example.model.EditingStyle
import com.example.model.LutPreset
import com.example.model.SubtitleStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ProjectRepository(private val dao: ProjectDao) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val projects: Flow<List<ProjectEntity>> = dao.observeAllProjects()

    suspend fun saveProject(
        existingId: Long = 0L,
        title: String,
        sourceUri: String,
        durationMs: Long,
        width: Int,
        height: Int,
        style: EditingStyle,
        language: CaptionLanguage,
        subtitleStyle: SubtitleStyle,
        lutPreset: LutPreset,
        editPlan: AiEditPlan,
        lastExportedUri: String? = null
    ): Long {
        val entity = ProjectEntity(
            id = existingId,
            title = title,
            sourceUri = sourceUri,
            durationMs = durationMs,
            width = width,
            height = height,
            editingStyleName = style.name,
            captionLanguageName = language.name,
            subtitleStyleName = subtitleStyle.name,
            lutPresetName = lutPreset.name,
            editPlanJson = json.encodeToString(editPlan),
            lastExportedUri = lastExportedUri,
            updatedAtMs = System.currentTimeMillis()
        )
        return dao.upsertProject(entity)
    }

    suspend fun getProject(id: Long): ProjectEntity? = dao.getProjectById(id)

    suspend fun deleteProject(id: Long) = dao.deleteProjectById(id)

    fun decodePlan(rawJson: String): AiEditPlan? = runCatching {
        json.decodeFromString<AiEditPlan>(rawJson)
    }.getOrNull()
}
