package io.github.shuretokki.momiji.navigation

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.shuretokki.momiji.appearance.StartPage
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.routes.NovelPage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationStateTest {
    @Test
    fun restore_keepsTopScreenAndBackStack() {
        val nav = NavigationState(null)
        val stack = nav.backStack(StartPage.Home)
        stack.open(Library)
        stack.open(Settings)

        val copy =
            NavigationState(nav.snapshot()).backStack(StartPage.Browse)
        assertEquals(Settings, copy.removeLastOrNull())
        assertEquals(listOf(Home, Library), copy.toList())
    }

    @Test
    fun restore_preservesReaderRouteBeforeAppearanceLoads() {
        val novel = NovelPage(
            SourceKey("https://example.org/list", "test"),
            NovelPath("/novel"),
            "Novel",
            null
        )
        val at =
            ReadingPlace(ChapterPath("/chapter-2"), "Two", 1, 300, 40)
        val route = ReadPage(novel, at, resumeFromShelf = true)
        val nav = NavigationState(null)
        val stack = nav.backStack(StartPage.Library)
        stack.open(novel)
        stack.open(route)

        val first = NavigationState(nav.snapshot())
        val copy =
            NavigationState(first.snapshot()).backStack(StartPage.Home)
        assertEquals(listOf(Home, Library, novel, route), copy.toList())
    }
}
