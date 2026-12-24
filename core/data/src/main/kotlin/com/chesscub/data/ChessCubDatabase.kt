package com.chesscub.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "player_profiles")
data class PlayerProfileEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val createdAtEpochMs: Long,
)

@Entity(
    tableName = "quest_progress",
    primaryKeys = ["profileId", "questId"],
)
data class QuestProgressEntity(
    val profileId: String,
    val questId: String,
    val stars: Int,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "saved_games")
data class SavedGameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: String,
    val modeLabel: String,
    val botId: String?,
    val outcomeLabel: String,
    val totalPlies: Int,
    val turningPointHeadline: String?,
    val pgnMoves: String,
    val createdAtEpochMs: Long,
)

@Entity(
    tableName = "spaced_repetition",
    primaryKeys = ["profileId", "motifId"],
)
data class SpacedRepetitionEntity(
    val profileId: String,
    val motifId: String,
    val intervalDays: Int,
    val lapses: Int,
    val successfulReviews: Int,
    val dueAtEpochMs: Long,
    val lastResult: String,
    val updatedAtEpochMs: Long,
)

@Dao
interface ChessLabDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProfileIfMissing(profile: PlayerProfileEntity)

    @Query("SELECT * FROM quest_progress WHERE profileId = :profileId")
    fun observeQuestProgress(profileId: String): Flow<List<QuestProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestProgress(entry: QuestProgressEntity)

    @Insert
    suspend fun insertSavedGame(game: SavedGameEntity)

    @Query("SELECT * FROM saved_games WHERE profileId = :profileId ORDER BY createdAtEpochMs DESC LIMIT 200")
    fun observeRecentGames(profileId: String): Flow<List<SavedGameEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSpacedRepetition(entry: SpacedRepetitionEntity)

    @Query("SELECT * FROM spaced_repetition WHERE profileId = :profileId")
    fun observeSpacedRepetition(profileId: String): Flow<List<SpacedRepetitionEntity>>

    @Query("SELECT * FROM spaced_repetition WHERE profileId = :profileId AND dueAtEpochMs <= :nowEpochMs ORDER BY dueAtEpochMs ASC")
    fun observeDueSpacedRepetition(profileId: String, nowEpochMs: Long): Flow<List<SpacedRepetitionEntity>>
}

@Database(
    entities = [
        PlayerProfileEntity::class,
        QuestProgressEntity::class,
        SavedGameEntity::class,
        SpacedRepetitionEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class ChessLabDatabase : RoomDatabase() {
    abstract fun dao(): ChessLabDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS spaced_repetition (
                        profileId TEXT NOT NULL,
                        motifId TEXT NOT NULL,
                        intervalDays INTEGER NOT NULL,
                        lapses INTEGER NOT NULL,
                        successfulReviews INTEGER NOT NULL,
                        dueAtEpochMs INTEGER NOT NULL,
                        lastResult TEXT NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        PRIMARY KEY(profileId, motifId)
                    )
                    """.trimIndent()
                )
            }
        }

        fun create(context: Context): ChessLabDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                ChessLabDatabase::class.java,
                "chess_cub.db",
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(
                    object : RoomDatabase.Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS spaced_repetition (
                                    profileId TEXT NOT NULL,
                                    motifId TEXT NOT NULL,
                                    intervalDays INTEGER NOT NULL,
                                    lapses INTEGER NOT NULL,
                                    successfulReviews INTEGER NOT NULL,
                                    dueAtEpochMs INTEGER NOT NULL,
                                    lastResult TEXT NOT NULL,
                                    updatedAtEpochMs INTEGER NOT NULL,
                                    PRIMARY KEY(profileId, motifId)
                                )
                                """.trimIndent()
                            )
                        }
                    },
                )
                .build()
    }
}
