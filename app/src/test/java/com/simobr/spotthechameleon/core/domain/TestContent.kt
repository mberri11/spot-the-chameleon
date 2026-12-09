package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.data.content.ContentJson
import com.simobr.spotthechameleon.core.domain.content.LevelsContent
import com.simobr.spotthechameleon.core.domain.content.SpeciesContent
import com.simobr.spotthechameleon.core.domain.level.LevelTable

/**
 * Test-classpath files: repo-root content/ and tools/ref/ are test resource folders
 * (app/build.gradle.kts), so tests read the live files, never copies.
 */
object TestContent {
    fun text(name: String): String =
        requireNotNull(TestContent::class.java.classLoader!!.getResourceAsStream(name)) { "$name not on the test classpath" }
            .bufferedReader(Charsets.UTF_8).use { it.readText() }

    val levels: LevelsContent by lazy { ContentJson.levels(text(ContentJson.LEVELS_FILE)) }
    val species: SpeciesContent by lazy { ContentJson.species(text(ContentJson.SPECIES_FILE)) }
    val levelTable: LevelTable by lazy { LevelTable(levels) }
}
