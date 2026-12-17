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

@Dao
interface ChessCubDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProfileIfMissing(profile: PlayerProfileEntity)

    @Query("SELECT * FROM quest_progress WHERE profileId = :profileId")
    fun observeQuestProgress(profileId: String): Flow<List<QuestProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestProgress(entry: QuestProgressEntity)

    @Insert
    suspend fun insertSavedGame(game: SavedGameEntity)

    @Query("SELECT * FROM saved_games WHERE profileId = :profileId ORDER BY createdAtEpochMs DESC LIMIT 25")
    fun observeRecentGames(profileId: String): Flow<List<SavedGameEntity>>
}

@Database(
    entities = [
        PlayerProfileEntity::class,
        QuestProgressEntity::class,
        SavedGameEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ChessCubDatabase : RoomDatabase() {
    abstract fun dao(): ChessCubDao

    companion object {
        fun create(context: Context): ChessCubDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                ChessCubDatabase::class.java,
                "chess_cub.db",
            ).build()
    }
}
