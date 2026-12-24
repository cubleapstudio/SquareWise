package com.chesscub.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessLabMigrationTest {
    @Test
    fun migration1To2PreservesExistingRowsAndAddsSpacedTable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_1_2_test.db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                createVersion1Schema(db)
            }

            override fun onUpgrade(
                db: androidx.sqlite.db.SupportSQLiteDatabase,
                oldVersion: Int,
                newVersion: Int,
            ) = Unit
        }

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(callback)
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        helper.writableDatabase.execSQL(
            """
            INSERT INTO quest_progress(profileId, questId, stars, updatedAtEpochMs)
            VALUES ('default', 'w1_l1', 3, 1234)
            """.trimIndent()
        )
        helper.writableDatabase.execSQL(
            """
            INSERT INTO saved_games(
                profileId, modeLabel, botId, outcomeLabel, totalPlies,
                turningPointHeadline, pgnMoves, createdAtEpochMs
            ) VALUES (
                'default', 'Pass & Play', NULL, 'Checkmate', 24,
                'Black delivered mate', 'e2e4 e7e5', 5678
            )
            """.trimIndent()
        )

        val writable = helper.writableDatabase
        ChessLabDatabase.MIGRATION_1_2.migrate(writable)

        writable.query("SELECT stars FROM quest_progress WHERE questId = 'w1_l1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(3, cursor.getInt(0))
        }
        writable.query("SELECT totalPlies FROM saved_games WHERE pgnMoves = 'e2e4 e7e5'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(24, cursor.getInt(0))
        }
        writable.execSQL(
            """
            INSERT INTO spaced_repetition(
                profileId, motifId, intervalDays, lapses, successfulReviews,
                dueAtEpochMs, lastResult, updatedAtEpochMs
            ) VALUES ('default', 'w1_l1', 1, 0, 1, 9999, 'SUCCESS_3', 5678)
            """.trimIndent()
        )
        writable.query("SELECT intervalDays FROM spaced_repetition WHERE motifId = 'w1_l1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }

        helper.close()
        context.deleteDatabase(dbName)
    }

    private fun createVersion1Schema(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS player_profiles (
                id TEXT PRIMARY KEY NOT NULL,
                displayName TEXT NOT NULL,
                createdAtEpochMs INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS quest_progress (
                profileId TEXT NOT NULL,
                questId TEXT NOT NULL,
                stars INTEGER NOT NULL,
                updatedAtEpochMs INTEGER NOT NULL,
                PRIMARY KEY(profileId, questId)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS saved_games (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                profileId TEXT NOT NULL,
                modeLabel TEXT NOT NULL,
                botId TEXT,
                outcomeLabel TEXT NOT NULL,
                totalPlies INTEGER NOT NULL,
                turningPointHeadline TEXT,
                pgnMoves TEXT NOT NULL,
                createdAtEpochMs INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}
