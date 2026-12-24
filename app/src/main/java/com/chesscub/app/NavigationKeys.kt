package com.chesscub.app

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Main : NavKey

@Serializable data object PassAndPlay : NavKey

@Serializable data object BotSetup : NavKey

@Serializable
data class PlayVsBot(
    val botId: String,
    val humanColorName: String,
    val handicapName: String,
    val useCustomLab: Boolean,
    val customElo: Int,
    val customDepth: Int,
    val customBlunder: Float,
    val customStyleName: String,
) : NavKey

@Serializable data object AcademyMap : NavKey

@Serializable data class AcademyQuest(val questId: String) : NavKey

@Serializable data object BoardSetupPuzzle : NavKey

@Serializable data object ReviewHistory : NavKey

@Serializable data class GameReview(val gameId: Long) : NavKey
