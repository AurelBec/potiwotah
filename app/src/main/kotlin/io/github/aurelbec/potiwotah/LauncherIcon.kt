package io.github.aurelbec.potiwotah

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import io.github.aurelbec.potiwotah.domain.CatStyle

/** Seuls les alias du lanceur changent. Le widget et les rappels ciblent toujours MainActivity. */
internal fun Context.syncLauncherIcon(selected: CatStyle) {
    val manager = packageManager
    val enabled = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    val disabled = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    val flags = PackageManager.DONT_KILL_APP
    try {
        val changes = CatStyle.entries.mapNotNull { style ->
            val alias = ComponentName(packageName, "$packageName.launcher.${style.name}")
            val active = when (val setting = manager.getComponentEnabledSetting(alias)) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> style == CatStyle.DEFAULT
                else -> setting == enabled
            }
            val wanted = selected == style
            if (active == wanted) null else alias to if (wanted) enabled else disabled
        }
        if (changes.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            manager.setComponentEnabledSettings(changes.map { (alias, state) ->
                PackageManager.ComponentEnabledSetting(alias, state, flags)
            })
        } else {
            // Les anciens Android doivent activer le nouvel alias avant de retirer le précédent.
            changes.sortedByDescending { it.second == enabled }.forEach { (alias, state) ->
                manager.setComponentEnabledSetting(alias, state, flags)
            }
        }
    } catch (e: SecurityException) {
        Log.w("LauncherIcon", "Le lanceur refuse le changement d’icône", e)
    } catch (e: IllegalArgumentException) {
        Log.w("LauncherIcon", "Alias du lanceur indisponible", e)
    }
}

/**
 * Un écran externe (sélecteur de fichiers, réglages Android) couvre l'app dans sa propre tâche.
 * Changer d'alias à ce moment peut fermer l'écran qui attend son résultat.
 */
internal fun Context.isShowingAnotherApp(): Boolean = try {
    getSystemService(ActivityManager::class.java).appTasks
        .mapNotNull { it.taskInfo?.topActivity }
        .any { it.packageName != packageName }
} catch (_: IllegalArgumentException) {
    false // La tâche vient d'être fermée.
}
