package com.musicium.ui

import android.content.pm.ApplicationInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import com.musicium.data.BodyHealth
import com.musicium.data.SampleBodySession
import com.musicium.data.db.PlayLog
import com.musicium.domain.BodyResponse
import com.musicium.domain.DayResponse
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class DayBucket(val label: String, val plays: List<PlayLog>)

private fun bucketPlays(plays: List<PlayLog>): List<DayBucket> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    return plays.filter { it.endSec > it.startSec }
        .groupBy { Instant.ofEpochSecond(it.startSec).atZone(zone).toLocalDate() }
        .toList().sortedByDescending { it.first }
        .take(7)
        .map { (date, list) ->
            val label = when (date) {
                today -> "Today"
                today.minusDays(1) -> "Yesterday"
                else -> date.format(DateTimeFormatter.ofPattern("d MMM"))
            }
            DayBucket(label, list.sortedBy { it.startSec })
        }
}

/** The Body tab: music × heart rate, real on-device data. */
@Composable
fun BodyScreen(vm: LibraryViewModel) {
    val ctx = LocalContext.current
    val plays by vm.playLogs.collectAsState()
    val scope = rememberCoroutineScope()
    val isTester = remember {
        (ctx.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    var status by remember { mutableStateOf<Int?>(null) }
    var granted by remember { mutableStateOf<Boolean?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var days by remember { mutableStateOf<List<DayResponse>?>(null) }
    var showSample by remember { mutableStateOf(false) }
    var dayIndex by remember { mutableStateOf(0) }

    fun refresh() {
        loading = true
        error = null
        scope.launch(Dispatchers.IO) {
            val st = runCatching { BodyHealth.sdkStatus(ctx) }
                .getOrDefault(HealthConnectClient.SDK_UNAVAILABLE)
            var g: Boolean? = null
            var result: List<DayResponse>? = null
            if (st == HealthConnectClient.SDK_AVAILABLE) {
                g = runCatching { BodyHealth.hasPermission(ctx) }.getOrDefault(false)
                if (g) {
                    result = try {
                        bucketPlays(plays).map { bucket ->
                            val start = bucket.plays.minOf { it.startSec }
                            val end = bucket.plays.maxOf { it.endSec }
                            val hr = BodyHealth.readHeartRate(ctx, start - 600, end)
                            val domainPlays = bucket.plays.map {
                                com.musicium.domain.PlaybackEvent(
                                    it.songId, it.title, it.artist, it.startSec, it.endSec
                                )
                            }
                            BodyResponse.daily(bucket.label, domainPlays, hr)
                        }
                    } catch (t: Throwable) {
                        error = "Couldn't load heart-rate data."
                        null
                    }
                }
            }
            withContext(Dispatchers.Main) {
                status = st
                granted = g
                days = result
                loading = false
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { refresh() }

    LaunchedEffect(plays) { refresh() }

    val shown: List<DayResponse>? = when {
        showSample -> SampleBodySession.threeDays.map {
            BodyResponse.daily(it.label, it.plays, it.samples)
        }
        else -> days
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Body", style = MaterialTheme.typography.headlineSmall, maxLines = 1)
            Text(
                "How your music lines up with your heart rate.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when {
            showSample && shown != null -> item {
                DayCard(
                    day = shown[dayIndex.coerceIn(shown.indices)],
                    days = shown,
                    dayIndex = dayIndex,
                    onDay = { dayIndex = it },
                    onCloseSample = { showSample = false; dayIndex = 0 },
                    sample = true
                )
            }
            loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            status != HealthConnectClient.SDK_AVAILABLE -> item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Health Connect isn't available", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (status == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED)
                                "Update Health Connect to connect your heart-rate data."
                            else "This device can't read heart-rate data, so the Body tab stays empty.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (status == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED) {
                            Button(onClick = { ctx.startActivity(BodyHealth.settingsIntent()) }) {
                                Text("Open Health Connect")
                            }
                        }
                    }
                }
            }
            granted == false -> item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("See what your music does", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Allow heart-rate access to match songs with your body's response. " +
                                "Reads stay on this device.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(onClick = { permLauncher.launch(BodyHealth.PERMISSIONS) }) {
                            Text("Allow heart-rate access")
                        }
                    }
                }
            }
            error != null -> item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(error!!, style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { refresh() }) { Text("Retry") }
                    }
                }
            }
            shown == null || shown.isEmpty() -> item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No sessions yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Play some music first — each song gets matched with your " +
                                "heart rate while it plays.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (isTester) {
                            TextButton(onClick = { showSample = true }) {
                                Text("Preview with sample data")
                            }
                        }
                    }
                }
            }
            else -> item {
                DayCard(
                    day = shown[dayIndex.coerceIn(shown.indices)],
                    days = shown,
                    dayIndex = dayIndex,
                    onDay = { dayIndex = it },
                    onCloseSample = null,
                    sample = false
                )
                val (calm, energy) = remember(shown) { BodyResponse.patternAcross(shown) }
                if (calm != null && energy != null && calm.songId != energy.songId) {
                    Card(Modifier.padding(top = 12.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Your pattern", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Calmest association: ${calm.title} (${deltaText(calm.meanDeltaBpm)})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                "Most energizing: ${energy.title} (${deltaText(energy.meanDeltaBpm)})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                Text(
                    "Associations only — movement, caffeine, stress and more move " +
                        "heart rate too. Not medical advice.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

private fun deltaText(d: Double): String {
    val sign = if (d <= 0) "−" else "+"
    return "$sign${kotlin.math.abs(d).toInt()} BPM"
}

@Composable
private fun DayCard(
    day: DayResponse,
    days: List<DayResponse>,
    dayIndex: Int,
    onDay: (Int) -> Unit,
    onCloseSample: (() -> Unit)?,
    sample: Boolean
) {
    if (days.size > 1) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(days.size) { i ->
                FilterChip(
                    selected = i == dayIndex,
                    onClick = { onDay(i) },
                    label = { Text(days[i].label) }
                )
            }
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                day.stateLine,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            val s = day.summary
            Text(
                "Avg ${s.avgHrBpm.toInt()} BPM (${deltaText(s.deltaBpm)} vs baseline) · " +
                    "${s.durationMin} min · ${s.songCount} songs",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
    day.summary.perSong.forEach { row ->
        Card {
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(row.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        row.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    deltaText(row.meanDeltaBpm),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (row.meanDeltaBpm <= 0) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
    if (sample && onCloseSample != null) {
        Text(
            "Sample data preview — not your measurements.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = onCloseSample) { Text("Close preview") }
    }
}
