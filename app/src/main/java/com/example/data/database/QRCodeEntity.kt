package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "qr_codes")
data class QRCodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val content: String,
    val type: String, // TEXT, URL, WIFI, PHONE, SMS, EMAIL, VCARD, LOCATION, CALENDAR, SOCIAL, BARCODE
    val title: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isScanned: Boolean,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,

    // Customization styles (v1 columns preserved)
    val primaryColorHex: String = "#000000",
    val secondaryColorHex: String = "#000000",
    val isGradient: Boolean = false,
    val qrStyle: String = "SQUARE", // SQUARE, DOTS, ROUNDED, DIAMOND (or barcode format for BARCODE)
    val eyeStyle: String = "SQUARE", // SQUARE, CIRCLE, ROUNDED, LEAF (or SHOW_TEXT/HIDE_TEXT for BARCODE)
    val logoType: String = "NONE",
    val passwordProtected: String? = null,

    // v2 columns added safely via MIGRATION_1_2
    val note: String = "",
    val tags: String = "",
    val updatedAt: Long = 0L,
    val backgroundColorHex: String = "#FFFFFF",
    val frameText: String = "",
    val quietZone: Int = 4,
    val logoScale: Float = 0.22f,
    val customLogoUri: String? = null
) : Serializable
