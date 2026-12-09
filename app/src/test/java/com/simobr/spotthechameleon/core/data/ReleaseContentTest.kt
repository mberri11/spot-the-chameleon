package com.simobr.spotthechameleon.core.data

import com.simobr.spotthechameleon.core.domain.TestContent
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test

/** Ship gate for content/: no TODO slot, every fact checked against the IUCN Red List. */
@Ignore("enable in P14")
class ReleaseContentTest {

    private val species = TestContent.species.species

    @Test
    fun noTodoSpeciesSlotRemains() {
        val todo = species.filter { it.isTodo }.map { it.id }
        assertTrue("${todo.size} TODO slots in species.json: $todo", todo.isEmpty())
    }

    @Test
    fun everySpeciesFactIsChecked() {
        val unchecked = species.filterNot { it.factsChecked }.map { it.id }
        assertTrue("factsChecked = false: $unchecked", unchecked.isEmpty())
    }
}
