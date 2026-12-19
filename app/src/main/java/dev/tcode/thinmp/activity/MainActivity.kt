package dev.tcode.thinmp.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import dagger.hilt.android.AndroidEntryPoint
import dev.tcode.thinmp.player.PlaybackController
import dev.tcode.thinmp.ui.theme.ThinMPTheme
import dev.tcode.thinmp.view.error.ErrorView
import dev.tcode.thinmp.view.nav.ThinMPNavHost
import dev.tcode.thinmp.view.permission.PermissionView
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var playbackController: PlaybackController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // edge-to-edgeはAndroid 16で強制されるが、システムバーのアイコンの色はライトとダークに合わせて自分で決める必要がある。
        enableEdgeToEdge()

        setContent {
            ThinMPTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    PermissionView {
                        ErrorView {
                            ThinMPNavHost()
                        }
                    }
                }
            }
        }
    }

    /**
     * Media3の推奨どおり、Activityが見えている間だけ接続する。
     */
    override fun onStart() {
        super.onStart()
        playbackController.connect()
    }

    override fun onStop() {
        playbackController.release()
        super.onStop()
    }
}
