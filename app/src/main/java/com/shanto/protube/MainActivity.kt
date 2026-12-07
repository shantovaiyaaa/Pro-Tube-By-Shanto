package com.shanto.protube

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.shanto.protube.player.PlaybackService
import com.shanto.protube.ui.ProTubeApp

class MainActivity : ComponentActivity() {

    private var inPictureInPicture by mutableStateOf(false)
    private var openPlayerTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (intent?.getBooleanExtra(PlaybackService.EXTRA_OPEN_PLAYER, false) == true) {
            openPlayerTrigger++
        }

        val app = application as ProTubeApplication

        setContent {
            ProTubeApp(
                container = app.container,
                inPictureInPicture = inPictureInPicture,
                openPlayerTrigger = openPlayerTrigger,
                onEnterPip = { enterPipMode() },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(PlaybackService.EXTRA_OPEN_PLAYER, false)) {
            openPlayerTrigger++
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val app = application as ProTubeApplication
        if (app.container.playbackController.isPlaying.value &&
            !app.container.playbackController.isAudioOnly.value
        ) {
            enterPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPictureInPicture = isInPictureInPictureMode
    }

    override fun onStop() {
        super.onStop()
        val app = application as ProTubeApplication
        app.container.playbackController.pauseIfBackgroundDisabled(inPictureInPicture)
    }

    private fun enterPipMode() {
        runCatching {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }
}
