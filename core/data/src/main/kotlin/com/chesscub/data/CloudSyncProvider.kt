package com.chesscub.data

/**
 * Abstraction for optional parent-gated cloud sync (e.g., Google Play Games Saved Games).
 * v1.0 uses [LocalOnlyCloudSyncProvider] to keep the app 100% offline and Families-Policy compliant.
 */
interface CloudSyncProvider {
    val isAvailable: Boolean
    suspend fun pushProgress(progress: AcademyProgress): Result<Unit>
    suspend fun pullProgress(): Result<AcademyProgress?>
}

object LocalOnlyCloudSyncProvider : CloudSyncProvider {
    override val isAvailable: Boolean = false
    override suspend fun pushProgress(progress: AcademyProgress): Result<Unit> = Result.success(Unit)
    override suspend fun pullProgress(): Result<AcademyProgress?> = Result.success(null)
}
