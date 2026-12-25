package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "qr_templates")
data class QRTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val primaryColorHex: String = "#2563EB",
    val secondaryColorHex: String = "#0D9488",
    val backgroundColorHex: String = "#FFFFFF",
    val isGradient: Boolean = true,
    val qrStyle: String = "ROUNDED",
    val eyeStyle: String = "ROUNDED",
    val logoType: String = "NONE",
    val frameText: String = "",
    val quietZone: Int = 4,
    val logoScale: Float = 0.22f,
    val createdAt: Long = System.currentTimeMillis()
)
