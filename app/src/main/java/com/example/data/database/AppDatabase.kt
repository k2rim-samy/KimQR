package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [QRCodeEntity::class, QRTemplateEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun qrCodeDao(): QRCodeDao
    abstract fun qrTemplateDao(): QRTemplateDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE qr_codes ADD COLUMN note TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE qr_codes ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE qr_codes ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE qr_codes ADD COLUMN backgroundColorHex TEXT NOT NULL DEFAULT '#FFFFFF'")
                db.execSQL("ALTER TABLE qr_codes ADD COLUMN frameText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE qr_codes ADD COLUMN quietZone INTEGER NOT NULL DEFAULT 4")
                db.execSQL("ALTER TABLE qr_codes ADD COLUMN logoScale REAL NOT NULL DEFAULT 0.22")
                db.execSQL("ALTER TABLE qr_codes ADD COLUMN customLogoUri TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS qr_templates (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        primaryColorHex TEXT NOT NULL,
                        secondaryColorHex TEXT NOT NULL,
                        backgroundColorHex TEXT NOT NULL,
                        isGradient INTEGER NOT NULL,
                        qrStyle TEXT NOT NULL,
                        eyeStyle TEXT NOT NULL,
                        logoType TEXT NOT NULL,
                        frameText TEXT NOT NULL,
                        quietZone INTEGER NOT NULL,
                        logoScale REAL NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "qr_master_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
