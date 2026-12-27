package io.github.shuretokki.sonnet.browse.search

import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentSearchesTest {
    @Test
    fun record_ordersNewestFirst() {
        val terms = RecentSearches().record("First").record("Second")
        assertEquals(listOf("Second", "First"), terms.terms)
    }

    @Test
    fun record_keepsTenTerms() {
        val terms = (1..12).fold(RecentSearches()) { acc, i ->
            acc.record("Novel $i")
        }
        assertEquals((12 downTo 3).map { "Novel $it" }, terms.terms)
    }

    @Test
    fun record_movesDuplicateToFront() {
        val terms = RecentSearches(listOf("Cloud", "Moon"))
        val next = terms.record(" moon ")
        assertEquals(listOf("moon", "Cloud"), next.terms)
    }

    @Test
    fun record_ignoresBlank() {
        val terms = RecentSearches(listOf("Cloud"))
        assertEquals(terms, terms.record(" \t"))
    }

    @Test
    fun without_removesOneTerm() {
        val terms = RecentSearches(listOf("Cloud", "Moon"))
        assertEquals(listOf("Moon"), terms.without("cloud").terms)
    }

    @Test
    fun clear_removesAllTerms() {
        val terms = RecentSearches(listOf("Moon"))
        assertEquals(RecentSearches(), terms.clear())
    }

    @Test
    fun serializer_roundTripsOrderedTerms() = runBlocking {
        val terms = RecentSearches(listOf("Moon", "云"))
        val buf = ByteArrayOutputStream()
        RecentSearchesSerializer.writeTo(terms, buf)
        val read = RecentSearchesSerializer.readFrom(
            buf.toByteArray().inputStream()
        )
        assertEquals(terms, read)
    }
}
