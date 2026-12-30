package dev.tcode.thinmp.view.util

import androidx.compose.runtime.saveable.Saver
import dev.tcode.thinmp.model.media.valueObject.SongId

/**
 * SongIdはBundleに入れられないので、rememberSaveableでは中の文字列を保存する。
 */
val SongIdSaver = Saver<SongId?, String>(save = { it?.id }, restore = { SongId(it) })
