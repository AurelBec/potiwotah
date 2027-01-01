package io.github.aurelbec.potiwotah

import android.util.JsonReader
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

internal const val DOWNLOAD_PAGE = "https://aurelbec.github.io/potiwotah/"
private const val TRANSITION_PAGE = "https://aurelbec.github.io/potiwotah-releases/"

internal data class UpdateStatus(val page: String = DOWNLOAD_PAGE, val version: String? = null)

// Une seule vérification à l’ouverture de l’activité, même en changeant d’onglet ou en pivotant.
internal class UpdateViewModel : ViewModel() {
    val update = flow {
        if (!BuildConfig.DEBUG) emit(findUpdate(BuildConfig.VERSION_CODE, ::latestRelease))
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.Eagerly, UpdateStatus())
}

internal data class PublishedRelease(val tag: String, val versionCode: Int)

internal fun findUpdate(installedCode: Int, read: (String) -> PublishedRelease?): UpdateStatus {
    for (page in listOf(DOWNLOAD_PAGE, TRANSITION_PAGE)) {
        val release = readSafely { read(page) } ?: continue
        val version = release.tag.takeIf {
            release.versionCode > installedCode && it.matches(Regex("""v[0-9]+\.[0-9]+\.[0-9]+"""))
        }?.drop(1)
        return UpdateStatus(page, version)
    }
    return UpdateStatus()
}

private fun readSafely(readRelease: () -> PublishedRelease?): PublishedRelease? {
    return try {
        readRelease()
    } catch (_: IOException) {
        null
    } catch (_: IllegalStateException) {
        // Réponse JSON inattendue.
        null
    } catch (_: SecurityException) {
        null
    }
}

// Le premier élément est celui du bouton de téléchargement. Inutile de lire tout l’historique.
private fun latestRelease(page: String): PublishedRelease? {
    val connection = URL("${page}versions.json").openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 4000
        connection.readTimeout = 4000
        connection.instanceFollowRedirects = false
        connection.useCaches = false
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
        JsonReader(connection.inputStream.bufferedReader()).use { reader ->
            reader.beginArray()
            if (!reader.hasNext()) return null
            reader.beginObject()
            var tag: String? = null
            var code: Int? = null
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "tag" -> tag = reader.nextString()
                    "versionCode" -> code = reader.nextString().toIntOrNull()
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            return PublishedRelease(tag ?: return null, code ?: return null)
        }
    } finally {
        connection.disconnect()
    }
}
