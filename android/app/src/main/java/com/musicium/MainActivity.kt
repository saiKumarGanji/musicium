package com.musicium

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.Surface
import androidx.core.content.ContextCompat
import androidx.room.Room
import com.musicium.data.db.AppDatabase
import com.musicium.ui.LibraryScreen
import com.musicium.ui.LibraryViewModel
import com.musicium.ui.SimpleMusicTheme
import com.musicium.util.AppLog

class MainActivity : ComponentActivity() {
    private val vm: LibraryViewModel by viewModels()

    private val prefs by lazy { getSharedPreferences("musicium_prefs", MODE_PRIVATE) }

    private fun hasAudioPermission(): Boolean {
        val perm = audioPermission()
        return ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
    }

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val audio = if (Build.VERSION.SDK_INT >= 33) {
            grants[Manifest.permission.READ_MEDIA_AUDIO] == true
        } else {
            grants[Manifest.permission.READ_EXTERNAL_STORAGE] == true ||
                hasAudioPermission()
        }
        vm.onPermissionResult(audio, this)
    }

    private val consentLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            AppLog.i("consent granted by user")
            vm.onConsentGranted(this)
        } else {
            AppLog.i("consent denied by user")
        }
    }

    fun launchConsent(sender: android.content.IntentSender) {
        consentLauncher.launch(IntentSenderRequest.Builder(sender).build())
    }

    private fun audioPermission(): String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    private fun requestAudio() {
        if (hasAudioPermission()) {
            AppLog.i("perm already granted")
            vm.onPermissionResult(true, this)
            return
        }
        // Remember we asked: cold starts after this stay quiet instead of
        // re-showing the rationale every launch.
        prefs.edit().putBoolean("audio_perm_requested", true).apply()
        if (Build.VERSION.SDK_INT >= 33) {
            // Audio access + notification access (for the now-playing bar).
            // Notification denial must NOT block music: the result handler
            // only looks at the audio grant.
            permLauncher.launch(
                arrayOf(audioPermission(), Manifest.permission.POST_NOTIFICATIONS)
            )
        } else {
            permLauncher.launch(arrayOf(audioPermission()))
        }
    }

    /** Rescan tap: granted -> reload; otherwise show the rationale (ask once). */
    private fun onRescanTap() {
        if (hasAudioPermission()) vm.onRescan()
        else vm.onRescanNeedsPermission()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppLog.i("app.onCreate")
        val db = Room.databaseBuilder(this, AppDatabase::class.java, "simple-music.db")
            .fallbackToDestructiveMigration()
            .build()
        vm.attachDb(db.libraryDao(), this)
        vm.attachRealPlayer(this)
        // Ask-only-once: if the OS already grants audio, load silently with
        // no dialog. Otherwise show the rationale on first launch only;
        // repeat launches stay quiet on the demo library.
        if (hasAudioPermission()) {
            AppLog.i("perm already granted at startup")
            vm.onPermissionResult(true, this)
        } else {
            val asked = prefs.getBoolean("audio_perm_requested", false)
            vm.onStartupNoPermission(firstLaunch = !asked)
        }
        setContent {
            SimpleMusicTheme {
                Surface {
                    LibraryScreen(
                        vm = vm,
                        onRequestPermission = { requestAudio() },
                        onRescan = { onRescanTap() },
                        onConsent = { sender -> launchConsent(sender) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppLog.i("app.onResume")
    }
}
