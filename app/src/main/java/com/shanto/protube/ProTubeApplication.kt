package com.shanto.protube

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.shanto.protube.data.local.LibraryRepository
import com.shanto.protube.data.local.ProTubeDatabase
import com.shanto.protube.data.prefs.UserPreferencesRepository
import com.shanto.protube.data.remote.OkHttpDownloader
import com.shanto.protube.data.remote.YouTubeRepository
import com.shanto.protube.player.PlaybackController
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.Localization

class AppContainer(application: Application) {
    val database: ProTubeDatabase by lazy { ProTubeDatabase.build(application) }
    val libraryRepository: LibraryRepository by lazy { LibraryRepository(database) }
    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(application)
    }
    val youTubeRepository: YouTubeRepository by lazy { YouTubeRepository() }
    val playbackController: PlaybackController by lazy {
        PlaybackController(
            context = application,
            youTubeRepository = youTubeRepository,
            libraryRepository = libraryRepository,
            preferencesRepository = preferencesRepository,
        )
    }
}

class ProTubeApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        NewPipe.init(OkHttpDownloader.instance, Localization("en", "US"))
        container = AppContainer(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return

            val playbackChannel = NotificationChannel(
                CHANNEL_PLAYBACK,
                "Media Playback",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Background video and audio playback controls"
            }

            val downloadsChannel = NotificationChannel(
                CHANNEL_DOWNLOADS,
                "Downloads",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Offline video and audio download progress"
            }

            manager.createNotificationChannel(playbackChannel)
            manager.createNotificationChannel(downloadsChannel)
        }
    }

    companion object {
        const val CHANNEL_PLAYBACK = "pro_tube_playback"
        const val CHANNEL_DOWNLOADS = "pro_tube_downloads"
    }
}
