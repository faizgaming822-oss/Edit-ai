package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val sourceUri: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val editingStyleName: String,
    val captionLanguageName: String,
    val subtitleStyleName: String,
    val lutPresetName: String,
    val editPlanJson: String,
    val lastExportedUri: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
)
