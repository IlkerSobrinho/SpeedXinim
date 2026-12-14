package com.speedxinim.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "thermal_samples")
data class ThermalSampleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val timestampMillis: Long,
    val temperatureCelsius: Float,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val foregroundPackage: String?,
    val foregroundAppName: String?
)
