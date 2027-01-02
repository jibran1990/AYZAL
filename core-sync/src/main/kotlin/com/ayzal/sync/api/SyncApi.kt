package com.ayzal.sync.api

import com.ayzal.sync.model.PlaybackPosition
import com.ayzal.sync.model.SyncDevice
import com.ayzal.sync.model.SyncExtension
import com.ayzal.sync.model.SyncProfile
import com.ayzal.sync.model.SyncResponse
import com.ayzal.sync.model.SyncResult
import com.ayzal.sync.model.SyncSettings
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import kotlinx.coroutines.flow.Flow

/**
 * Cloud sync API interface using Retrofit.
 * 
 * This interface defines the REST endpoints for syncing settings, extensions,
 * playback positions, and profiles between devices via a cloud backend.
 * 
 * The backend can be Firebase, Supabase, or any custom REST API that follows
 * this contract.
 */
interface SyncApi {

    // --- Device Registration ---

    /** Register this device with the cloud sync service. */
    @POST("sync/devices")
    suspend fun registerDevice(@Body device: SyncDevice): Response<SyncResponse>

    /** Get all registered devices for the user. */
    @GET("sync/devices")
    suspend fun getDevices(): Response<List<SyncDevice>>

    // --- Playback Position Sync ---

    /** Upload a playback position for cross-device resume. */
    @POST("sync/playback")
    suspend fun uploadPlaybackPosition(@Body position: PlaybackPosition): Response<SyncResponse>

    /** Get playback positions for a specific media item across all devices. */
    @GET("sync/playback/{mediaId}")
    suspend fun getPlaybackPositions(@Path("mediaId") mediaId: String): Response<List<PlaybackPosition>>

    /** Get all playback positions (watch history with positions). */
    @GET("sync/playback")
    suspend fun getAllPlaybackPositions(@Query("deviceId") deviceId: String): Response<List<PlaybackPosition>>

    // --- Settings Sync ---

    /** Upload settings to cloud. */
    @POST("sync/settings")
    suspend fun uploadSettings(@Body settings: SyncSettings): Response<SyncResponse>

    /** Download settings from cloud. */
    @GET("sync/settings/{deviceId}")
    suspend fun downloadSettings(@Path("deviceId") deviceId: String): Response<SyncSettings>

    // --- Extension Sync ---

    /** Upload installed extensions to cloud. */
    @POST("sync/extensions")
    suspend fun uploadExtensions(@Body extensions: List<SyncExtension>): Response<SyncResponse>

    /** Download installed extensions from cloud. */
    @GET("sync/extensions/{deviceId}")
    suspend fun downloadExtensions(@Path("deviceId") deviceId: String): Response<List<SyncExtension>>

    // --- Profile Sync ---

    /** Upload user profile to cloud. */
    @POST("sync/profiles")
    suspend fun uploadProfile(@Body profile: SyncProfile): Response<SyncResponse>

    /** Download user profile from cloud. */
    @GET("sync/profiles/{profileId}")
    suspend fun downloadProfile(@Path("profileId") profileId: String): Response<SyncProfile>

    // --- Full Sync ---

    /** Perform a full bidirectional sync of all data. */
    @POST("sync/full")
    suspend fun fullSync(@Body SyncPayload payload): Response<SyncResponse>

    /** Get sync status for all entities. */
    @GET("sync/status/{deviceId}")
    suspend fun getSyncStatus(@Path("deviceId") deviceId: String): Response<SyncResult>
}

/**
 * Payload for full sync operation.
 */
data class SyncPayload(
    val deviceId: String,
    val deviceName: String,
    val deviceType: String,
    val lastSyncTimestamp: Long,
    val playbackPositions: List<PlaybackPosition>,
    val settings: SyncSettings?,
    val extensions: List<SyncExtension>,
    val profiles: List<SyncProfile>
)