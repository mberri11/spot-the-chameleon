package com.simobr.spotthechameleon.core.data.content

import android.content.Context
import com.simobr.spotthechameleon.core.domain.content.LevelsContent
import com.simobr.spotthechameleon.core.domain.content.SpeciesContent
import com.simobr.spotthechameleon.core.domain.level.LevelTable
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** content/ as shipped in the APK (assets/content, copied by the copyContent Gradle task). */
@Singleton
class ContentRepository @Inject constructor(@ApplicationContext private val context: Context) {

    val levels: LevelsContent by lazy { ContentJson.levels(read(ContentJson.LEVELS_FILE)) }

    val species: SpeciesContent by lazy { ContentJson.species(read(ContentJson.SPECIES_FILE)) }

    val levelTable: LevelTable by lazy { LevelTable(levels) }

    private fun read(name: String): String =
        context.assets.open("$ASSET_DIR/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }

    private companion object {
        const val ASSET_DIR = "content"
    }
}
