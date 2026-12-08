package com.attendpro.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pending_scans",
    indices = [
        Index(value = ["idempotencyKey"], unique = true),
        Index(value = ["syncStatus"])
    ]
)
data class PendingScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lectureSessionId: Long,
    val subjectLabel: String,
    val classLabel: String,
    val barcodeIdentifier: String,
    val idempotencyKey: String,
    val capturedAtIso: String,
    val syncStatus: String = STATUS_PENDING_SYNC,
    val serverMessage: String? = null
) {
    companion object {
        const val STATUS_PENDING_SYNC = "PENDING_SYNC"
        const val STATUS_SYNCED = "SYNCED"
        const val STATUS_REJECTED = "REJECTED"
    }
}
