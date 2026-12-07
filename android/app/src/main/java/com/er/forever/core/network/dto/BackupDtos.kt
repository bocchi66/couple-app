package com.er.forever.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ExportBackupRequest(
    val modules: List<String>
)

@Serializable
data class ImportBackupResponse(
    val ok: Boolean = false,
    @SerialName("total_imported") val totalImported: Int = 0,
    @SerialName("total_skipped") val totalSkipped: Int = 0,
    val detail: String = ""
)

data class BackupPreviewSummary(
    val rawJson: String,
    val exportedAt: String,
    val moduleCounts: List<Pair<String, Int>>,
    val totalRecords: Int
)
