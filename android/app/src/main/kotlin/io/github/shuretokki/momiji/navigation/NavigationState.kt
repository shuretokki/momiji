package io.github.shuretokki.momiji.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.navigation3.runtime.serialization.NavKeySerializer
import io.github.shuretokki.momiji.appearance.StartPage
import kotlinx.serialization.json.Json

private val stackSerializer =
    NavBackStackSerializer(NavKeySerializer<NavKey>())

/**
 * Preserve a task's open screen and Back history before Compose starts.
 *
 * @param saved Encoded routes from Android, or null on a fresh launch.
 */
internal class NavigationState(saved: String?) {
    private var stack = saved?.let(::restoreStack)

    /**
     * Return this task's restored stack or initialize a fresh stack.
     *
     * @param start Preferred tab for a fresh launch.
     * @return Stack with Home at its base.
     */
    fun backStack(start: StartPage): NavBackStack<NavKey> =
        stack ?: when (start) {
            StartPage.Home -> NavBackStack<NavKey>(Home)
            StartPage.Browse -> NavBackStack<NavKey>(Home, Browse)
            StartPage.Library -> NavBackStack<NavKey>(Home, Library)
        }.also { stack = it }

    /**
     * Capture routes for Android to restore with this task.
     *
     * @return Encoded stack, or null before a stack exists.
     */
    fun snapshot(): String? = stack?.let {
        Json.encodeToString(stackSerializer, it)
    }
}

private fun restoreStack(saved: String): NavBackStack<NavKey>? = try {
    Json.decodeFromString(stackSerializer, saved).takeIf {
        it.firstOrNull() == Home
    }
} catch (_: IllegalArgumentException) {
    null
} catch (_: ClassNotFoundException) {
    null
}
