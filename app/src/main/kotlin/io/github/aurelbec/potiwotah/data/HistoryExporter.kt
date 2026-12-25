package io.github.aurelbec.potiwotah.data

import android.content.Context
import android.net.Uri
import io.github.aurelbec.potiwotah.domain.HistoryCsv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Écrit tout l'historique en CSV dans le fichier choisi par l'utilisatrice (sélecteur Android). */
class HistoryExporter(
    private val context: Context,
    private val hydration: HydrationRepository,
) {
    /** Le nombre de prises écrites ; lève une exception si le fichier ne s'ouvre pas. */
    suspend fun exportTo(uri: Uri): Int {
        val intakes = hydration.allIntakes()
        withContext(Dispatchers.IO) {
            // « t » vide un fichier existant : sinon la fin d'un ancien export plus long peut rester.
            val stream = checkNotNull(context.contentResolver.openOutputStream(uri, "wt")) { "Fichier illisible : $uri" }
            stream.bufferedWriter().use { it.write(HistoryCsv.format(intakes)) }
        }
        return intakes.size
    }
}
