package com.chesscub.engine

data class RepetitionState(
    val intervalDays: Int = 0,
    val lapses: Int = 0,
    val successfulReviews: Int = 0,
)

data class RepetitionResult(
    val intervalDays: Int,
    val lapses: Int,
    val successfulReviews: Int,
    val dueAtEpochMs: Long,
)

object SpacedRepetition {
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val MINUTE_10_MS = 10L * 60L * 1000L

    fun next(
        state: RepetitionState,
        succeeded: Boolean,
        stars: Int,
        nowEpochMs: Long,
    ): RepetitionResult {
        if (!succeeded) {
            return RepetitionResult(
                intervalDays = 0,
                lapses = state.lapses + 1,
                successfulReviews = state.successfulReviews,
                dueAtEpochMs = nowEpochMs + MINUTE_10_MS,
            )
        }

        val nextInterval = if (state.successfulReviews == 0) {
            1
        } else {
            when (state.intervalDays) {
                0, 1 -> 3
                2, 3 -> 7
                in 4..7 -> 14
                else -> 30
            }
        }
        val qualityAdjusted = if (stars == 1) minOf(nextInterval, 1) else nextInterval
        return RepetitionResult(
            intervalDays = qualityAdjusted,
            lapses = state.lapses,
            successfulReviews = state.successfulReviews + 1,
            dueAtEpochMs = nowEpochMs + qualityAdjusted * DAY_MS,
        )
    }
}
