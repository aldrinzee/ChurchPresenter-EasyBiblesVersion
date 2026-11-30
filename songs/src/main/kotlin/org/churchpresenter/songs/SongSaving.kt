package org.churchpresenter.songs

import org.churchpresenter.diagnostics.Log
import java.io.File
import java.io.IOException

internal const val SONG_SAVE_LOG_TAG = "Songs"

/**
 * Where songs are written when no songs folder has been chosen in Settings: without one, Save had
 * nowhere to put a song and quietly did nothing.
 */
fun defaultSongsFolder(home: String = System.getProperty("user.home").orEmpty()): String =
    File(File(home, "Documents"), "ChurchPresenter Songs").absolutePath

/** [save], with an I/O failure logged rather than swallowed, and any failure reported as false. */
internal inline fun savingSong(save: () -> Boolean): Boolean = try {
    save()
} catch (e: IOException) {
    Log.warn(SONG_SAVE_LOG_TAG, "Song not saved: ${e.message ?: e}")
    false
} catch (e: SecurityException) {
    Log.warn(SONG_SAVE_LOG_TAG, "Song not saved: ${e.message ?: e}")
    false
} catch (_: Exception) {
    false
}
