package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calculation_history")
data class CalculationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val featureId: String,
    val featureName: String,
    val calculationType: String,
    val inputsSummary: String,
    val resultText: String,
    val timestampMillis: Long
)
