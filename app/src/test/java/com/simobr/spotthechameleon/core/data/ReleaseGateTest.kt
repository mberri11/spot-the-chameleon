package com.simobr.spotthechameleon.core.data

import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test
import java.io.File

/**
 * Ship gate for res/values: no placeholder left (support_email holds "TODO_EMAIL" until Simo gives
 * the address). Fails while any string resource contains "TODO_".
 */
@Ignore("enable in P14")
class ReleaseGateTest {

    @Test
    fun noTodoPlaceholderInValues() {
        val values = File("src/main/res/values")
        assertTrue("missing $values (tests run from app/)", values.isDirectory)
        val hits = values.walk().filter { it.extension == "xml" }.flatMap { file ->
            file.readLines().mapIndexedNotNull { i, line -> if (PLACEHOLDER in line) "${file.name}:${i + 1}: ${line.trim()}" else null }
        }.toList()
        assertTrue("TODO_ placeholders in res/values:\n" + hits.joinToString("\n"), hits.isEmpty())
    }

    private companion object {
        const val PLACEHOLDER = "TODO_"
    }
}
