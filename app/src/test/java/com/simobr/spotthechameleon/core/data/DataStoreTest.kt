package com.simobr.spotthechameleon.core.data

import com.simobr.spotthechameleon.core.data.di.DataModule
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.settings.Settings
import com.simobr.spotthechameleon.core.data.settings.SettingsRepository
import com.simobr.spotthechameleon.core.data.store.JsonFileSerializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

/** Typed JSON DataStores in a temp folder: defaults, ISO dates, corrupt files replaced. */
class DataStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun progressStore(file: File) =
        DataModule.jsonStore(Dispatchers.IO, JsonFileSerializer(Progress.serializer(), Progress())) { file }

    private fun settingsStore(file: File) =
        DataModule.jsonStore(Dispatchers.IO, JsonFileSerializer(Settings.serializer(), Settings())) { file }

    @Test
    fun freshFilesReadAsL10Defaults() = runBlocking {
        val progress = ProgressRepository(progressStore(tmp.newFolder().resolve(Progress.FILE))).progress.first()
        assertEquals(Progress(), progress)
        assertEquals("veiled", progress.equipped)
        assertEquals(Settings(sound = true, haptics = true, cvdFriendly = false, brightnessBoost = false), settingsStore(tmp.newFolder().resolve(Settings.FILE)).data.first())
    }

    @Test
    fun progressRoundTripsWithIsoDates() = runBlocking {
        val file = tmp.newFolder().resolve(Progress.FILE)
        val repo = ProgressRepository(progressStore(file))
        val saved = repo.update {
            it.copy(
                bestLevel = 21,
                bestEye = 2.6f,
                foundSpecies = setOf("veiled", "panther"),
                dailyLastDate = LocalDate.of(2026, 12, 9),
                dailyLastScore = 17,
                rewardedDate = LocalDate.of(2026, 12, 8),
                lastFullScreenAdAt = 123L,
            )
        }
        assertEquals(saved, repo.progress.first())
        val text = file.readText()
        assertTrue(text, "\"dailyLastDate\":\"2026-12-09\"" in text)
        assertTrue(text, "\"rewardedDate\":\"2026-12-08\"" in text)
    }

    @Test
    fun settingsRoundTrip() = runBlocking {
        val repo = SettingsRepository(settingsStore(tmp.newFolder().resolve(Settings.FILE)))
        repo.setSound(false)
        repo.setCvdFriendly(true)
        assertEquals(Settings(sound = false, haptics = true, cvdFriendly = true, brightnessBoost = false), repo.settings.first())
    }

    @Test
    fun aGarbageProgressFileIsReplacedWithDefaults() = runBlocking {
        val file = tmp.newFolder().resolve(Progress.FILE)
        file.writeBytes(byteArrayOf(0x00, 0x7f, 0x13, 0x37) + "{not json".encodeToByteArray())
        assertEquals(Progress(), progressStore(file).data.first())
        assertTrue("file rewritten as JSON", file.readText().startsWith("{\"bestLevel\":0"))
    }

    @Test
    fun aBadDateIsCorruptionToo() = runBlocking {
        val file = tmp.newFolder().resolve(Progress.FILE)
        file.writeText("""{"dailyLastDate":"2026-13-45"}""")
        assertEquals(Progress(), progressStore(file).data.first())
    }

    @Test
    fun aGarbageSettingsFileIsReplacedWithDefaults() = runBlocking {
        val file = tmp.newFolder().resolve(Settings.FILE)
        file.writeText("garbage")
        assertEquals(Settings(), settingsStore(file).data.first())
    }
}
