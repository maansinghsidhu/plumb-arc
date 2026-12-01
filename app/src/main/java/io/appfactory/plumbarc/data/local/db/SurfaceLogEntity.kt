package io.appfactory.plumbarc.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "surface_logs")
data class SurfaceLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val projectTag: String,
    val rollDeg: Double,
    val pitchDeg: Double,
    val activeAngleDeg: Double,
    val unitName: String,
    val notes: String = "",
    val createdAtEpochMs: Long,
)
