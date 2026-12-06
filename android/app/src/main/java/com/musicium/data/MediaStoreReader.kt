package com.musicium.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.musicium.domain.AudioClassifier
import com.musicium.domain.AudioItem
import com.musicium.domain.AudioKind

/** Device slice: reads on-device audio via MediaStore, classifies with AudioClassifier. */
object MediaStoreReader {
    fun read(ctx: Context, overrides: Map<String, AudioKind> = emptyMap()): List<AudioItem> {
        val out = mutableListOf<AudioItem>()
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val proj = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.IS_MUSIC,
            MediaStore.Audio.Media.IS_RINGTONE,
            MediaStore.Audio.Media.IS_NOTIFICATION,
            MediaStore.Audio.Media.IS_ALARM
        )
        ctx.contentResolver.query(uri, proj, null, null, null)?.use { c ->
            val idC = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleC = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistC = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumC = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durC = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val addedC = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val sizeC = c.getColumnIndex(MediaStore.Audio.Media.SIZE)
            val dataC = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val musicC = c.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_MUSIC)
            val ringC = c.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_RINGTONE)
            val notifC = c.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_NOTIFICATION)
            val alarmC = c.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_ALARM)
            val recC = c.getColumnIndex(MediaStore.Audio.Media.IS_RECORDING)
            while (c.moveToNext()) {
                val id = c.getLong(idC)
                val contentUri = ContentUris.withAppendedId(uri, id).toString()
                val path = c.getString(dataC).orEmpty()
                val title = c.getString(titleC).orEmpty()
                val isMusic = c.getInt(musicC) == 1
                val recFlag = recC >= 0 && Build.VERSION.SDK_INT >= 30 && c.getInt(recC) == 1
                val kind = AudioClassifier.classify(
                    path = path, title = title,
                    durationMs = c.getLong(durC),
                    isMusic = isMusic, isRecordingFlag = recFlag,
                    isRingtone = c.getInt(ringC) == 1,
                    isNotification = c.getInt(notifC) == 1,
                    isAlarm = c.getInt(alarmC) == 1,
                    override = overrides[contentUri]
                )
                out += AudioItem(
                    id = id, uri = contentUri, title = title.ifBlank { path.substringAfterLast('/') },
                    artist = c.getString(artistC).orEmpty().ifBlank { "Unknown artist" },
                    album = c.getString(albumC).orEmpty(),
                    durationMs = c.getLong(durC), dateAddedSec = c.getLong(addedC),
                    sizeBytes = if (sizeC >= 0) c.getLong(sizeC) else 0L,
                    path = path, isMusic = isMusic, isRecordingFlag = recFlag,
                    isRingtone = c.getInt(ringC) == 1,
                    isNotification = c.getInt(notifC) == 1,
                    isAlarm = c.getInt(alarmC) == 1, kind = kind
                )
            }
        }
        return out
    }
}
