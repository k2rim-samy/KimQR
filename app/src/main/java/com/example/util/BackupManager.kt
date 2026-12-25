package com.example.util

import com.example.data.database.QRCodeEntity
import com.example.data.database.QRTemplateEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupPayload(
    val codes: List<QRCodeEntity>,
    val templates: List<QRTemplateEntity>
)

object BackupManager {

    private const val BACKUP_FORMAT_VERSION = 2

    fun exportToJson(
        codes: List<QRCodeEntity>,
        templates: List<QRTemplateEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "KimQR")
        root.put("version", BACKUP_FORMAT_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val codesArr = JSONArray()
        codes.forEach { c ->
            val o = JSONObject()
            o.put("content", c.content)
            o.put("type", c.type)
            o.put("title", c.title)
            o.put("timestamp", c.timestamp)
            o.put("isScanned", c.isScanned)
            o.put("isFavorite", c.isFavorite)
            o.put("isPinned", c.isPinned)
            o.put("primaryColorHex", c.primaryColorHex)
            o.put("secondaryColorHex", c.secondaryColorHex)
            o.put("isGradient", c.isGradient)
            o.put("qrStyle", c.qrStyle)
            o.put("eyeStyle", c.eyeStyle)
            o.put("logoType", c.logoType)
            o.put("note", c.note)
            o.put("tags", c.tags)
            o.put("updatedAt", c.updatedAt)
            o.put("backgroundColorHex", c.backgroundColorHex)
            o.put("frameText", c.frameText)
            o.put("quietZone", c.quietZone)
            o.put("logoScale", c.logoScale.toDouble())
            codesArr.put(o)
        }
        root.put("codes", codesArr)

        val templatesArr = JSONArray()
        templates.forEach { t ->
            val o = JSONObject()
            o.put("name", t.name)
            o.put("primaryColorHex", t.primaryColorHex)
            o.put("secondaryColorHex", t.secondaryColorHex)
            o.put("backgroundColorHex", t.backgroundColorHex)
            o.put("isGradient", t.isGradient)
            o.put("qrStyle", t.qrStyle)
            o.put("eyeStyle", t.eyeStyle)
            o.put("logoType", t.logoType)
            o.put("frameText", t.frameText)
            o.put("quietZone", t.quietZone)
            o.put("logoScale", t.logoScale.toDouble())
            o.put("createdAt", t.createdAt)
            templatesArr.put(o)
        }
        root.put("templates", templatesArr)

        return root.toString(2)
    }

    fun importFromJson(rawJson: String): BackupPayload? {
        return try {
            val root = JSONObject(rawJson)
            val codes = mutableListOf<QRCodeEntity>()
            val codesArr = root.optJSONArray("codes") ?: JSONArray()
            for (i in 0 until codesArr.length()) {
                val o = codesArr.optJSONObject(i) ?: continue
                val content = o.optString("content", "")
                if (content.isBlank()) continue
                codes.add(
                    QRCodeEntity(
                        content = content,
                        type = o.optString("type", "TEXT"),
                        title = o.optString("title", content.take(32)),
                        timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                        isScanned = o.optBoolean("isScanned", true),
                        isFavorite = o.optBoolean("isFavorite", false),
                        isPinned = o.optBoolean("isPinned", false),
                        primaryColorHex = o.optString("primaryColorHex", "#0F172A"),
                        secondaryColorHex = o.optString("secondaryColorHex", "#0D9488"),
                        isGradient = o.optBoolean("isGradient", false),
                        qrStyle = o.optString("qrStyle", "SQUARE"),
                        eyeStyle = o.optString("eyeStyle", "SQUARE"),
                        logoType = o.optString("logoType", "NONE"),
                        note = o.optString("note", ""),
                        tags = o.optString("tags", ""),
                        updatedAt = o.optLong("updatedAt", 0L),
                        backgroundColorHex = o.optString("backgroundColorHex", "#FFFFFF"),
                        frameText = o.optString("frameText", ""),
                        quietZone = o.optInt("quietZone", 4),
                        logoScale = o.optDouble("logoScale", 0.22).toFloat()
                    )
                )
            }

            val templates = mutableListOf<QRTemplateEntity>()
            val templatesArr = root.optJSONArray("templates") ?: JSONArray()
            for (i in 0 until templatesArr.length()) {
                val o = templatesArr.optJSONObject(i) ?: continue
                val name = o.optString("name", "")
                if (name.isBlank()) continue
                templates.add(
                    QRTemplateEntity(
                        name = name,
                        primaryColorHex = o.optString("primaryColorHex", "#2563EB"),
                        secondaryColorHex = o.optString("secondaryColorHex", "#0D9488"),
                        backgroundColorHex = o.optString("backgroundColorHex", "#FFFFFF"),
                        isGradient = o.optBoolean("isGradient", true),
                        qrStyle = o.optString("qrStyle", "ROUNDED"),
                        eyeStyle = o.optString("eyeStyle", "ROUNDED"),
                        logoType = o.optString("logoType", "NONE"),
                        frameText = o.optString("frameText", ""),
                        quietZone = o.optInt("quietZone", 4),
                        logoScale = o.optDouble("logoScale", 0.22).toFloat(),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            BackupPayload(codes = codes, templates = templates)
        } catch (_: Exception) {
            null
        }
    }

    fun exportToCsv(codes: List<QRCodeEntity>): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return buildString {
            appendLine("id,title,type,content,source,favorite,pinned,note,tags,timestamp")
            codes.forEach { c ->
                val fields = listOf(
                    c.id.toString(),
                    c.title,
                    c.type,
                    c.content,
                    if (c.isScanned) "SCANNED" else "CREATED",
                    c.isFavorite.toString(),
                    c.isPinned.toString(),
                    c.note,
                    c.tags,
                    sdf.format(Date(c.timestamp))
                ).joinToString(",") { csvEscape(it) }
                appendLine(fields)
            }
        }
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\r\n", " ").replace("\n", " ")
        return if (clean.contains(",") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
