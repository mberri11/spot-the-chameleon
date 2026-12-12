package com.simobr.spotthechameleon.core.data

import com.simobr.spotthechameleon.core.domain.TestContent
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test

/**
 * Ship gate for content/: every fact checked against the IUCN Red List. Stays ignored: 10 species
 * are still factsChecked = false (a facts pass comes before P14).
 */
@Ignore("enable in P14")
class ReleaseContentTest {

    private val species = TestContent.species.species

    @Test
    fun everySpeciesFactIsChecked() {
        val unchecked = species.filterNot { it.factsChecked }.map { it.id }
        assertTrue("factsChecked = false: $unchecked", unchecked.isEmpty())
    }
}
