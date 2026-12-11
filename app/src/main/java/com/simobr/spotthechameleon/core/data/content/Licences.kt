package com.simobr.spotthechameleon.core.data.content

import android.content.Context
import com.simobr.spotthechameleon.core.data.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** The SIL OFL 1.1 texts of the bundled fonts (assets/licences), shown from 23 → About. */
@Singleton
class Licences @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    /** Every licence file, in name order, as one text. */
    suspend fun fontLicences(): String = withContext(io) {
        context.assets.list(DIR).orEmpty().sorted().joinToString(SEPARATOR) { name ->
            context.assets.open("$DIR/$name").bufferedReader(Charsets.UTF_8).use { it.readText().trim() }
        }
    }

    private companion object {
        const val DIR = "licences"
        const val SEPARATOR = "\n\n\n"
    }
}
