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

internal const val DOWNLOAD_PAGE = "https://aurelbec.github.io/potiwotah-releases/"

// Une seule requête à l’ouverture de l’activité, même en changeant d’onglet ou en pivotant.
internal class UpdateViewModel : ViewModel() {
    val update = flow {
        if (!BuildConfig.DEBUG) emit(checkForUpdate(BuildConfig.VERSION_CODE, ::latestRelease))
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.Eagerly, null)
}

internal data class PublishedRelease(val tag: String, val versionCode: Int)

internal fun checkForUpdate(installedCode: Int, readRelease: () -> PublishedRelease?): String? {
    val release = try {
        readRelease()
    } catch (_: IOException) {
        null
    } catch (_: IllegalStateException) {
        // Réponse JSON inattendue.
        null
    } catch (_: SecurityException) {
        null
    } ?: return null
    if (release.versionCode <= installedCode) return null
    return release.tag.takeIf { it.matches(Regex("""v[0-9]+\.[0-9]+\.[0-9]+""")) }?.drop(1)
}

// Le premier élément est celui du bouton de téléchargement. Inutile de lire tout l’historique.
private fun latestRelease(): PublishedRelease? {
    val connection = URL("${DOWNLOAD_PAGE}versions.json").openConnection() as HttpURLConnection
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
