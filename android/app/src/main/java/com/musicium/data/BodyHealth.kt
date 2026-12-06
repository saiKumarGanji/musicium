package com.musicium.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.musicium.domain.HrSample
import java.time.Instant

/** Health Connect gateway for the Body tab. Historical reads only, on-device. */
object BodyHealth {
    val PERMISSIONS: Set<String> = setOf(
        androidx.health.connect.client.permission.HealthPermission
            .getReadPermission(HeartRateRecord::class)
    )

    fun sdkStatus(ctx: Context): Int =
        HealthConnectClient.getSdkStatus(ctx.applicationContext)

    fun isAvailable(ctx: Context): Boolean =
        sdkStatus(ctx) == HealthConnectClient.SDK_AVAILABLE

    suspend fun hasPermission(ctx: Context): Boolean {
        if (!isAvailable(ctx)) return false
        val client = HealthConnectClient.getOrCreate(ctx.applicationContext)
        return try {
            client.permissionController.getGrantedPermissions().containsAll(PERMISSIONS)
        } catch (t: Throwable) {
            false
        }
    }

    /** Heart-rate samples in [startSec, endSec). Empty when unavailable/denied. */
    suspend fun readHeartRate(ctx: Context, startSec: Long, endSec: Long): List<HrSample> {
        if (!isAvailable(ctx)) return emptyList()
        return try {
            val client = HealthConnectClient.getOrCreate(ctx.applicationContext)
            val resp = client.readRecords(
                ReadRecordsRequest(
                    HeartRateRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(
                        Instant.ofEpochSecond(startSec),
                        Instant.ofEpochSecond(endSec)
                    )
                )
            )
            resp.records.flatMap { r ->
                r.samples.map { s -> HrSample(s.time.epochSecond, s.beatsPerMinute.toInt()) }
            }
        } catch (t: Throwable) {
            emptyList()
        }
    }

    fun settingsIntent(): android.content.Intent =
        android.content.Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
}
