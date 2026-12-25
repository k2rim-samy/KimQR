package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.database.QRTemplateEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigrationTest {

    @Test
    fun `migrating from v1 to v2 preserves existing qr_codes rows and adds qr_templates`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_qr_master.db"
        context.deleteDatabase(dbName)

        // 1. Create a realistic v1 database schema manually using FrameworkSQLiteOpenHelper
        val v1Callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `qr_codes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `content` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `isScanned` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `isPinned` INTEGER NOT NULL,
                        `primaryColorHex` TEXT NOT NULL,
                        `secondaryColorHex` TEXT NOT NULL,
                        `isGradient` INTEGER NOT NULL,
                        `qrStyle` TEXT NOT NULL,
                        `eyeStyle` TEXT NOT NULL,
                        `logoType` TEXT NOT NULL,
                        `passwordProtected` TEXT
                    )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(v1Callback)
                .build()
        )
        helper.writableDatabase.use { v1Db ->
            v1Db.execSQL(
                """
                INSERT INTO qr_codes (
                    id, content, type, title, timestamp, isScanned, isFavorite, isPinned,
                    primaryColorHex, secondaryColorHex, isGradient, qrStyle, eyeStyle, logoType, passwordProtected
                ) VALUES (
                    42, 'https://legacy.kimqr.app', 'URL', 'Legacy Saved Link', 1700000000000,
                    1, 1, 1, '#0F172A', '#2563EB', 1, 'DOTS', 'CIRCLE', 'NONE', NULL
                )
                """.trimIndent()
            )
        }
        helper.close()

        // 2. Open through Room with MIGRATION_1_2 and NO fallbackToDestructiveMigration
        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        try {
            val allCodes = migratedDb.qrCodeDao().getAllQRCodesOnce()
            assertEquals(1, allCodes.size)

            val row = allCodes.first()
            assertEquals(42, row.id)
            assertEquals("https://legacy.kimqr.app", row.content)
            assertEquals("Legacy Saved Link", row.title)
            assertEquals(true, row.isFavorite)
            assertEquals(true, row.isPinned)
            assertEquals("#FFFFFF", row.backgroundColorHex)
            assertEquals("", row.note)
            assertEquals("", row.tags)
            assertEquals(4, row.quietZone)

            // Verify new v2 qr_templates table works cleanly
            migratedDb.qrTemplateDao().insertTemplate(
                QRTemplateEntity(
                    name = "Brand Blue",
                    primaryColorHex = "#2563EB",
                    secondaryColorHex = "#0D9488",
                    backgroundColorHex = "#FFFFFF",
                    isGradient = true,
                    qrStyle = "ROUNDED",
                    eyeStyle = "CIRCLE",
                    logoType = "NONE"
                )
            )
            val templates = migratedDb.qrTemplateDao().getAllTemplatesOnce()
            assertEquals(1, templates.size)
            assertNotNull(templates.firstOrNull { it.name == "Brand Blue" })
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
