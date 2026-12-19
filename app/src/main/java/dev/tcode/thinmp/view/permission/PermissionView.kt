package dev.tcode.thinmp.view.permission

import android.Manifest.permission.READ_MEDIA_AUDIO
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import dev.tcode.thinmp.R
import dev.tcode.thinmp.constant.StyleConstant

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun PermissionView(content: @Composable BoxScope.() -> Unit) {
    val context = LocalContext.current
    val initialized = remember { mutableStateOf(false) }
    val audio = rememberPermissionState(READ_MEDIA_AUDIO) {
        initialized.value = true
    }

    when {
        audio.status == PermissionStatus.Granted -> {
            Box(content = content)
        }

        audio.status.shouldShowRationale -> {
            DescriptionView(R.string.permission_denied_advice, R.string.permission_request) {
                audio.launchPermissionRequest()
            }
        }

        else -> {
            LaunchedEffect(Unit) {
                audio.launchPermissionRequest()
            }
            // 要求した後もrationaleがfalseなのは、拒否が2回目に達してダイアログを出せなくなったときだ。
            // ここで要求し直してもダイアログは出ずに拒否が返るので、設定のアプリ情報を開く。
            // ダイアログを外側のタップで閉じたときも同じ状態になるが、設定からでも許可できる。
            // 設定から戻るとON_RESUMEで状態が読み直され、許可していればcontentに切り替わる。
            if (initialized.value) {
                DescriptionView(R.string.permission_settings_advice, R.string.permission_open_settings) {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    )
                }
            }
        }
    }
}

@Composable
fun DescriptionView(@StringRes advice: Int, @StringRes button: Int, callback: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.permission_audio_denied),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = StyleConstant.PADDING_LARGE.dp, end = StyleConstant.PADDING_LARGE.dp, bottom = StyleConstant.PADDING_LARGE.dp)
        )
        Text(
            stringResource(advice),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = StyleConstant.PADDING_LARGE.dp, end = StyleConstant.PADDING_LARGE.dp, bottom = StyleConstant.PADDING_LARGE.dp)
        )
        Button(colors = ButtonDefaults.buttonColors(contentColor = MaterialTheme.colorScheme.primary, containerColor = MaterialTheme.colorScheme.onSecondary), onClick = { callback() }) {
            Text(stringResource(button))
        }
    }
}
