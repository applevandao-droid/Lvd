package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "norms")
data class NormEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String, // "Bê tông" or "Vữa xây"
    val grade: String,    // e.g. "M250", "M75"
    val cement: Double,   // in kg
    val sand: Double,     // in m3
    val stone: Double,    // in m3 (0 if mortar)
    val water: Double,    // in L
    val note: String      // e.g. "Độ sụt 10-12 cm"
)
